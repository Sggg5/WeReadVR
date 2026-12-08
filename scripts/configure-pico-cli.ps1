$ErrorActionPreference = "Stop"
$root = (Resolve-Path (Join-Path $PSScriptRoot "..")).Path

if (-not (Get-Command "pico-cli" -ErrorAction SilentlyContinue)) {
    throw "PICO CLI not found. Install it using https://developer.picoxr.com/document/pico-cli/ first."
}

Write-Host "Checking the WeRead VR Spatial project..."
pico-cli project detect --project $root --format json
if ($LASTEXITCODE -ne 0) { throw "PICO CLI project detect failed." }

Write-Host "Configuring the Spatial project plugin..."
pico-cli project configure --platform spatial --project $root --agent-tool current --yes --format json
if ($LASTEXITCODE -ne 0) { throw "PICO CLI project configure failed. Check that pico-cli setup has been completed for the current AI tool." }

Write-Host "PICO CLI project configuration completed."
