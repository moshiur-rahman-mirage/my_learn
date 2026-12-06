[CmdletBinding()]
param(
  [string]$DeviceSerial,
  # 1 = release, 2 = debug (prompted when omitted)
  [ValidateSet('1', '2', 'release', 'debug')]
  [string]$BuildType,
  # skip the "press Enter" wait at the end (for automation)
  [switch]$NoPause
)

$ErrorActionPreference = 'Stop'

$totalWatch = [System.Diagnostics.Stopwatch]::StartNew()
$buildWatch = New-Object System.Diagnostics.Stopwatch
$installWatch = New-Object System.Diagnostics.Stopwatch
$status = 'Not finished'
$detail = ''
$failed = $false
$fmt = { param($t) if ($t.TotalMinutes -ge 1) { '{0}m {1:00}s' -f [int][math]::Floor($t.TotalMinutes), $t.Seconds } else { '{0:N1}s' -f $t.TotalSeconds } }

try {

$mobileRoot = $PSScriptRoot
$androidRoot = Join-Path $mobileRoot 'android'
$gradleWrapper = Join-Path $androidRoot 'gradlew.bat'
# Gradle installed on C: (C:\gradle\gradle-9.4.1); the project's wrapper is the fallback
$localGradle = 'C:\gradle\gradle-9.4.1\bin\gradle.bat'
if (Test-Path -LiteralPath $localGradle -PathType Leaf) { $gradleWrapper = $localGradle }

if (-not $BuildType) {
  Write-Host 'Select build type:'
  Write-Host '  1) Release'
  Write-Host '  2) Debug'
  do {
    $choice = (Read-Host 'Enter 1 or 2').Trim()
  } until ($choice -in '1', '2')
  $BuildType = $choice
}
$isRelease = $BuildType -in '1', 'release'
$variant = if ($isRelease) { 'release' } else { 'debug' }
$taskSuffix = if ($isRelease) { 'Release' } else { 'Debug' }

$apkPath = Join-Path $androidRoot "app\build\outputs\apk\$variant\app-$variant.apk"
$bundlePath = Join-Path $androidRoot "app\build\generated\assets\react\$variant\index.android.bundle"

if (-not (Test-Path -LiteralPath $gradleWrapper -PathType Leaf)) {
  throw "Gradle wrapper not found: $gradleWrapper"
}

Write-Host "Building standalone $variant APK for arm64-v8a only..."
Push-Location $androidRoot
$buildWatch.Start()
try {
  # Debug: bundleDebugJs=true embeds the JS so it runs standalone. Release always embeds JS.
  # Gradle/javac print harmless notes on stderr; don't let that count as an error (the exit code decides)
  $ErrorActionPreference = 'Continue'
  $gradleArgs = @("assemble$taskSuffix", '-PreactNativeArchitectures=arm64-v8a')
  if (-not $isRelease) { $gradleArgs += '-PbundleDebugJs=true' }
  & $gradleWrapper @gradleArgs `
    '--build-cache' '--parallel' '--daemon' '--console=plain'
  $gradleExit = $LASTEXITCODE
  $ErrorActionPreference = 'Stop'
  if ($gradleExit -ne 0) {
    throw "Gradle build failed with exit code $gradleExit."
  }
}
finally {
  $buildWatch.Stop()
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
$status = 'Built, not installed'
$detail = $apk.FullName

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

$deviceLines = & $adb devices -l
if ($LASTEXITCODE -ne 0) {
  Write-Warning 'Could not query ADB devices. The APK was built but not installed.'
  return
}

$connectedDevices = @(
  foreach ($line in $deviceLines) {
    if ($line -match '^\s*(\S+)\s+device(?:\s|$)') {
      [PSCustomObject]@{
        Serial = $Matches[1]
        PhysicalSerial = $null
      }
    }
  }
)

if ($DeviceSerial) {
  if ($connectedDevices.Serial -notcontains $DeviceSerial) {
    Write-Warning "ADB device '$DeviceSerial' is not connected and authorized. The APK was built but not installed."
    return
  }
  $target = $DeviceSerial
}
else {
  # Only need to dedupe when more than one endpoint is connected
  if ($connectedDevices.Count -gt 1) {
    foreach ($device in $connectedDevices) {
      $physicalSerial = (& $adb -s $device.Serial shell getprop ro.serialno | Out-String).Trim()
      if ($LASTEXITCODE -eq 0 -and $physicalSerial) {
        $device.PhysicalSerial = $physicalSerial
      }
    }
  }

  $deviceGroups = @{}
  foreach ($device in $connectedDevices) {
    $identity = if ($device.PhysicalSerial) { "physical:$($device.PhysicalSerial)" } else { "adb:$($device.Serial)" }
    if (-not $deviceGroups.ContainsKey($identity)) {
      $deviceGroups[$identity] = @()
    }
    $deviceGroups[$identity] += $device.Serial
  }

  $uniqueDevices = @(
    foreach ($group in $deviceGroups.Values) {
      $wifiEndpoint = @($group | Where-Object { $_ -match '^\d{1,3}(?:\.\d{1,3}){3}:\d+$' } | Select-Object -First 1)
      if ($wifiEndpoint.Count -gt 0) { $wifiEndpoint[0] } else { $group[0] }
    }
  )

  if ($uniqueDevices.Count -eq 1) {
    $target = $uniqueDevices[0]
  }
  elseif ($uniqueDevices.Count -gt 1) {
    Write-Warning 'Multiple Android devices are connected. Install was skipped; rerun with -DeviceSerial.'
    $uniqueDevices | ForEach-Object { Write-Host "  $_" }
    return
  }
  else {
    Write-Host 'No authorized Android device is connected. The APK was built but not installed.'
    return
  }
}

Write-Host "Installing on $target..."
$installWatch.Start()
$installOutput = & $adb -s $target install -r -t $apk.FullName
$installExitCode = $LASTEXITCODE
$installWatch.Stop()
$installOutput | Write-Host
if ($installExitCode -ne 0) {
  throw "ADB install failed with exit code $installExitCode. The APK remains at $($apk.FullName)"
}

Write-Host 'Install complete.'
$status = "Installed on $target"
}
catch {
  $failed = $true
  $status = 'FAILED'
  $detail = $_.Exception.Message
}
finally {
  $totalWatch.Stop()
  $line = '=' * 44
  Write-Host ''
  Write-Host $line
  Write-Host " Result : $status" -ForegroundColor $(if ($failed) { 'Red' } else { 'Green' })
  if ($detail) { Write-Host " Detail : $detail" }
  Write-Host " Build  : $(& $fmt $buildWatch.Elapsed)"
  Write-Host " Install: $(& $fmt $installWatch.Elapsed)"
  Write-Host " Total  : $(& $fmt $totalWatch.Elapsed)"
  Write-Host $line
  if (-not $NoPause) { Read-Host 'Press Enter to close' | Out-Null }
}
if ($failed) { exit 1 }
