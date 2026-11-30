# Builds ONE executable JAR containing the API and the Vue UI:
#   backend\target\learning-tracker.jar
# Requirements: JDK 21+, Maven 3.9+, Node 20+.
$ErrorActionPreference = 'Stop'
Set-Location (Join-Path $PSScriptRoot '..')

# Use a JDK 21+ even when JAVA_HOME points to an older one (e.g. JDK 17 kept for Android builds).
# The choice applies to this PowerShell session only (Maven here, jpackage in build-installer.ps1).
function Get-JdkMajor([string]$jdkHome) {
    $release = Join-Path $jdkHome 'release'
    if (-not $jdkHome -or -not (Test-Path $release)) { return 0 }
    $m = Select-String -Path $release -Pattern '^JAVA_VERSION="(\d+)' | Select-Object -First 1
    if ($m) { return [int]$m.Matches[0].Groups[1].Value }
    return 0
}
if ((Get-JdkMajor $env:JAVA_HOME) -lt 21) {
    $jdk = @(
        "$env:ProgramFiles\Java\*", "$env:ProgramFiles\Eclipse Adoptium\*", "$env:ProgramFiles\Microsoft\jdk-*",
        "$env:LOCALAPPDATA\Programs\Eclipse Adoptium\*"
    ) | ForEach-Object { Get-ChildItem $_ -Directory -ErrorAction SilentlyContinue } |
        ForEach-Object { [pscustomobject]@{ Path = $_.FullName; Major = (Get-JdkMajor $_.FullName) } } |
        Where-Object { $_.Major -ge 21 } | Sort-Object Major | Select-Object -First 1
    if (-not $jdk) { throw "JDK 21+ not found (JAVA_HOME is '$env:JAVA_HOME'). Install JDK 21 or set JAVA_HOME to it." }
    Write-Host "==> Using JDK $($jdk.Major): $($jdk.Path) (JAVA_HOME was '$env:JAVA_HOME')"
    $env:JAVA_HOME = $jdk.Path
    $env:PATH = "$($jdk.Path)\bin;$env:PATH"
}

Write-Host '==> Building frontend'
Push-Location frontend
npm ci; if ($LASTEXITCODE) { throw 'npm ci failed' }
npm run build; if ($LASTEXITCODE) { throw 'frontend build failed' }
Pop-Location

Write-Host '==> Building backend (with UI bundled)'
Push-Location backend
mvn -B -Pui clean package; if ($LASTEXITCODE) { throw 'maven build failed' }
Pop-Location

Write-Host '==> Done: backend\target\learning-tracker.jar'
