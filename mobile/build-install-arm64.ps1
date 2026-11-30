[CmdletBinding()]
param(
  [string]$DeviceSerial
)

$ErrorActionPreference = 'Stop'

$mobileRoot = $PSScriptRoot
$androidRoot = Join-Path $mobileRoot 'android'
$gradleWrapper = Join-Path $androidRoot 'gradlew.bat'
$apkPath = Join-Path $androidRoot 'app\build\outputs\apk\release\app-release.apk'
$bundlePath = Join-Path $androidRoot 'app\build\generated\assets\react\release\index.android.bundle'

if (-not (Test-Path -LiteralPath $gradleWrapper -PathType Leaf)) {
  throw "Gradle wrapper not found: $gradleWrapper"
}

Write-Host 'Building standalone debug APK for arm64-v8a only...'
Push-Location $androidRoot
try {
  & $gradleWrapper 'assembleRelease' '-PreactNativeArchitectures=arm64-v8a' '-PbundleDebugJs=true' '--console=plain'
  if ($LASTEXITCODE -ne 0) {
    throw "Gradle build failed with exit code $LASTEXITCODE."
  }
}
finally {
  Pop-Location
}

if (-not (Test-Path -LiteralPath $apkPath -PathType Leaf)) {
  throw "Build finished without producing the expected APK: $apkPath"
}

if (-not (Test-Path -LiteralPath $bundlePath -PathType Leaf)) {
  throw "Build finished without producing the bundled JavaScript: $bundlePath"
}

$apk = Get-Item -LiteralPath $apkPath
Write-Host "APK ready: $($apk.FullName)"
Write-Host ("Size: {0:N1} MB" -f ($apk.Length / 1MB))

$adbCommand = Get-Command adb -ErrorAction SilentlyContinue
$adb = if ($adbCommand) { $adbCommand.Source } else { $null }

if (-not $adb) {
  $candidates = @(
    (Join-Path $env:LOCALAPPDATA 'Android\Sdk\platform-tools\adb.exe'),
    'C:\platform-tools\adb.exe'
  )
  foreach ($candidate in $candidates) {
    if (Test-Path -LiteralPath $candidate -PathType Leaf) {
      $adb = $candidate
      break
    }
  }
}

if (-not $adb) {
  Write-Warning 'ADB was not found. The APK was built but not installed.'
  return
}

$deviceLines = & $adb devices
if ($LASTEXITCODE -ne 0) {
  Write-Warning 'Could not query ADB devices. The APK was built but not installed.'
  return
}

$connectedDevices = @(
  foreach ($line in $deviceLines) {
    if ($line -match '^\s*(\S+)\s+device\s*$') {
      $Matches[1]
    }
  }
)

if ($DeviceSerial) {
  if ($connectedDevices -notcontains $DeviceSerial) {
    Write-Warning "ADB device '$DeviceSerial' is not connected and authorized. The APK was built but not installed."
    return
  }
  $target = $DeviceSerial
}
elseif ($connectedDevices.Count -eq 1) {
  $target = $connectedDevices[0]
}
elseif ($connectedDevices.Count -gt 1) {
  Write-Warning 'Multiple ADB devices are connected. Install was skipped; rerun with -DeviceSerial.'
  $connectedDevices | ForEach-Object { Write-Host "  $_" }
  return
}
else {
  Write-Host 'No authorized Android device is connected. The APK was built but not installed.'
  return
}

Write-Host "Installing on $target..."
$installOutput = & $adb -s $target install -r -t $apk.FullName
$installExitCode = $LASTEXITCODE
$installOutput | Write-Host
if ($installExitCode -ne 0) {
  throw "ADB install failed with exit code $installExitCode. The APK remains at $($apk.FullName)"
}

Write-Host 'Install complete.'
