[CmdletBinding()]
param(
  # debug (default): installs as com.mylearn.tracker.kt, beside the working React Native app.
  # release: com.mylearn.tracker, which REPLACES the installed app; refused unless -ReplaceInstalledApp.
  [ValidateSet('debug', 'release')]
  [string]$BuildType = 'debug',
  [string]$DeviceSerial,
  # skip ktlint, unit tests and Android lint (build and install only)
  [switch]$SkipChecks,
  # build and check only
  [switch]$NoInstall,
  [switch]$ReplaceInstalledApp
)

# One command for the Kotlin app (plan P0.3): style check, unit tests, lint, build, install, launch.
#   .\build-install.ps1                   checks + debug build + install beside the RN app
#   .\build-install.ps1 -SkipChecks       just build and install
#   .\build-install.ps1 -NoInstall        checks + build (what CI would run)

$ErrorActionPreference = 'Stop'
$root = $PSScriptRoot
$watch = [System.Diagnostics.Stopwatch]::StartNew()
$suffix = if ($BuildType -eq 'release') { 'Release' } else { 'Debug' }
$package = if ($BuildType -eq 'release') { 'com.mylearn.tracker' } else { 'com.mylearn.tracker.kt' }
$apk = Join-Path $root "app\build\outputs\apk\$BuildType\app-$BuildType.apk"

if ($BuildType -eq 'release' -and -not $NoInstall -and -not $ReplaceInstalledApp) {
  throw 'A release build replaces the installed Tomo app (com.mylearn.tracker). Back up its data first, then pass -ReplaceInstalledApp, or use -NoInstall.'
}

$tasks = @("assemble$suffix")
if (-not $SkipChecks) { $tasks = @('ktlintCheck', 'test', "lint$suffix") + $tasks }

Push-Location $root
try {
  # Gradle prints notes on stderr; the exit code decides
  $ErrorActionPreference = 'Continue'
  & (Join-Path $root 'gradlew.bat') @tasks '--console=plain'
  $exit = $LASTEXITCODE
  $ErrorActionPreference = 'Stop'
  if ($exit -ne 0) { throw "Gradle failed with exit code $exit." }
}
finally { Pop-Location }

Write-Host ("APK: {0} ({1:N1} MB)" -f $apk, ((Get-Item -LiteralPath $apk).Length / 1MB))
if ($NoInstall) { Write-Host ("Done in {0:N0}s" -f $watch.Elapsed.TotalSeconds); return }

$adb = (Get-Command adb -ErrorAction SilentlyContinue).Source
if (-not $adb) { $adb = Join-Path $env:LOCALAPPDATA 'Android\Sdk\platform-tools\adb.exe' }
$devices = @(& $adb devices | Select-String '^(\S+)\s+device$' | ForEach-Object { $_.Matches[0].Groups[1].Value })
if ($DeviceSerial) { $devices = @($devices | Where-Object { $_ -eq $DeviceSerial }) }
if ($devices.Count -ne 1) {
  Write-Warning "Need exactly one connected device (found $($devices.Count)); pass -DeviceSerial. The APK is built."
  return
}

& $adb -s $devices[0] install -r -t $apk
if ($LASTEXITCODE -ne 0) { throw "adb install failed ($LASTEXITCODE)." }
& $adb -s $devices[0] shell am start -n "$package/com.mylearn.tracker.MainActivity" | Out-Null
Write-Host ("Installed and opened $package on $($devices[0]) in {0:N0}s" -f $watch.Elapsed.TotalSeconds) -ForegroundColor Green
