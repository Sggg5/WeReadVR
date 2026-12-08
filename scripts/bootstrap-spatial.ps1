$ErrorActionPreference = "Stop"

$root = Split-Path -Parent $PSScriptRoot
Set-Location $root

if (-not (Get-Command "pico-cli" -ErrorAction SilentlyContinue)) {
    throw "PICO CLI was not found. Install and initialize it using the official guide: https://developer.picoxr.com/document/pico-cli/"
}

if (Test-Path (Join-Path $root "settings.gradle.kts")) {
    throw "A Gradle project already exists in this directory. Refusing to overwrite it."
}

Write-Host "Generating WeRead VR Android Spatial (Stage) project..."
pico-cli project create --sdk-type spatial --template stage --dir $root --name WeReadVR --package com.sggg5.wereadvr --format json

if ($LASTEXITCODE -ne 0) {
    throw "PICO CLI project generation failed with exit code $LASTEXITCODE"
}

Write-Host "Configuring the PICO Spatial project..."
pico-cli project configure --platform spatial --project $root --agent-tool current --yes --format json

if ($LASTEXITCODE -ne 0) {
    Write-Warning "Project files were generated, but PICO CLI project configure did not complete. Review the error and run configure manually."
    exit $LASTEXITCODE
}

Write-Host ""
Write-Host "Spatial scaffold generated. Next:"
Write-Host "  .\gradlew.bat assembleDebug"
Write-Host ""
Write-Host "Note: The generated scaffold still needs WeRead VR app features implemented."
