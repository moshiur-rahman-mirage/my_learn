[CmdletBinding()]
param(
  # Build and install the Metro-connected debug APK first. Needed once, and again only after you
  # add or change a native module (a new `npx expo install ...` package). JS/TS edits never need it.
  [switch]$Build,
  [string]$DeviceSerial,
  [int]$Port = 8081
)

# Hot reload: the app loads its JavaScript from Metro on this PC, so a saved edit shows on the phone
# in about a second. For a standalone APK (no PC needed) use build-install-arm64.ps1 instead.
#
#   .\dev-hot.ps1 -Build     first time (or after adding a native module): build + install + start
#   .\dev-hot.ps1            every day: just start Metro, connect the phone, open the app
#
# Phone: USB debugging on and plugged in. Press r in this window to reload, Ctrl+C to stop.

$ErrorActionPreference = 'Stop'
$mobileRoot = $PSScriptRoot
$androidRoot = Join-Path $mobileRoot 'android'
$package = 'com.mylearn.tracker'
$apkPath = Join-Path $androidRoot 'app\build\outputs\apk\debug\app-debug.apk'

function Find-Adb {
  $c = Get-Command adb -ErrorAction SilentlyContinue
  if ($c) { return $c.Source }
  foreach ($p in @((Join-Path $env:LOCALAPPDATA 'Android\Sdk\platform-tools\adb.exe'), 'C:\platform-tools\adb.exe')) {
    if (Test-Path -LiteralPath $p -PathType Leaf) { return $p }
  }
  throw 'ADB was not found.'
}

function Get-Target($adb) {
  $serials = @(& $adb devices | ForEach-Object { if ($_ -match '^\s*(\S+)\s+device(?:\s|$)') { $Matches[1] } })
  if ($DeviceSerial) {
    if ($serials -notcontains $DeviceSerial) { throw "Device '$DeviceSerial' is not connected and authorized." }
    return $DeviceSerial
  }
  if ($serials.Count -eq 0) { throw 'No authorized Android device. Plug in the phone, unlock it and accept the USB debugging prompt.' }
  if ($serials.Count -gt 1) { throw "Several devices connected ($($serials -join ', ')). Rerun with -DeviceSerial." }
  return $serials[0]
}

$adb = Find-Adb
$target = Get-Target $adb
Write-Host "Device: $target"

if ($Build) {
  $gradle = Join-Path $androidRoot 'gradlew.bat'
  $local = 'C:\gradle\gradle-9.4.1\bin\gradle.bat'
  if (Test-Path -LiteralPath $local -PathType Leaf) { $gradle = $local }
  Write-Host 'Building the hot-reload debug APK (arm64 only; JS is NOT embedded, it comes from Metro)...'
  $watch = [System.Diagnostics.Stopwatch]::StartNew()
  Push-Location $androidRoot
  try {
    $ErrorActionPreference = 'Continue'
    & $gradle 'assembleDebug' '-PreactNativeArchitectures=arm64-v8a' '--build-cache' '--parallel' '--daemon' '--console=plain'
    $code = $LASTEXITCODE
    $ErrorActionPreference = 'Stop'
    if ($code -ne 0) { throw "Gradle build failed with exit code $code." }
  }
  finally { Pop-Location }
  Write-Host ("Built in {0:N0}s. Installing..." -f $watch.Elapsed.TotalSeconds)
  & $adb -s $target install -r -t $apkPath
  if ($LASTEXITCODE -ne 0) { throw "ADB install failed with exit code $LASTEXITCODE." }
}

# the phone reaches Metro through the USB cable
& $adb -s $target reverse "tcp:$Port" "tcp:$Port" | Out-Null
Write-Host "Phone -> this PC on port $Port (adb reverse)."

# rebuild the offline book viewer whenever the reader code changes (it is an asset, not JS Metro watches)
$viewer = Start-Process -FilePath 'node' -WindowStyle Hidden -PassThru -WorkingDirectory $mobileRoot `
  -ArgumentList @('--watch-path=renderer', '--watch-path=src/domain', 'scripts/build-book-viewer.mjs')

# adb drops the reverse link whenever adb restarts or the cable is re-plugged, which shows as a red
# "Unable to load script" screen: re-assert it every few seconds while Metro runs
$keeper = Start-Process -FilePath 'powershell.exe' -WindowStyle Hidden -PassThru -ArgumentList @(
  '-NoProfile', '-Command',
  "while (`$true) { & '$adb' -s '$target' reverse tcp:$Port tcp:$Port | Out-Null; Start-Sleep -Seconds 4 }")

try {
  # a Metro from an earlier run would hold the port
  $old = Get-NetTCPConnection -LocalPort $Port -State Listen -ErrorAction SilentlyContinue
  if ($old) { Write-Host "Port $Port is already in use (Metro already running?). Close it first, or pass -Port."; return }
  & $adb -s $target shell am force-stop $package | Out-Null
  & $adb -s $target shell monkey -p $package -c android.intent.category.LAUNCHER 1 | Out-Null
  Write-Host 'Metro is starting. Edit and save: the app reloads by itself. r = reload, Ctrl+C = stop.'
  Push-Location $mobileRoot
  # run through cmd: PowerShell's npx.ps1 shim fails in some setups, and Expo needs a plain console
  try { & cmd.exe /c "npx expo start --port $Port" }
  finally { Pop-Location }
}
finally {
  if ($viewer -and -not $viewer.HasExited) { Stop-Process -Id $viewer.Id -Force -ErrorAction SilentlyContinue }
  if ($keeper -and -not $keeper.HasExited) { Stop-Process -Id $keeper.Id -Force -ErrorAction SilentlyContinue }
  & $adb -s $target reverse --remove "tcp:$Port" 2>$null | Out-Null
}
