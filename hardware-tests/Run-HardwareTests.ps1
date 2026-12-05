# Runs the on-device Paulino Desktop suite.
# Connect the Pixel first. An external monitor, USB data cable, and hardware keyboard
# are optional: tests that need them are skipped when that hardware is absent.
#
#   powershell -File hardware-tests\Run-HardwareTests.ps1

$ErrorActionPreference = "Stop"
$adb = "C:\Users\dalex\AppData\Local\Android\Sdk\platform-tools\adb.exe"
if (-not (Test-Path $adb)) { throw "adb not found at $adb" }

$devices = & $adb devices -l | Select-String "\tdevice "
if (-not $devices) {
    Write-Host "No adb device is connected. Plug in the Pixel or connect Wi-Fi debugging, then run this again."
    exit 1
}
$pixel = $devices | Where-Object { $_.Line -match "model:Pixel" } | Select-Object -First 1
$chosen = if ($pixel) { $pixel } else { $devices | Select-Object -First 1 }
$serial = ($chosen.Line -split "\s+")[0]
$env:ANDROID_SERIAL = $serial
Write-Host "Using $serial"

Write-Host "=== devices ==="
& $adb devices -l
Write-Host "=== displays ==="
& $adb shell dumpsys display | Select-String "DisplayDeviceInfo\{" | ForEach-Object { $_.Line.Trim().Substring(0, [Math]::Min(160, $_.Line.Trim().Length)) }
Write-Host "=== usb ==="
& $adb shell dumpsys usb | Select-String "connected=|configured=|host_connected=" | Select-Object -First 6 | ForEach-Object { $_.Line.Trim() }

Set-Location (Split-Path $PSScriptRoot -Parent)
if (-not (Test-Path ".\gradlew.bat")) {
    throw "gradlew.bat not found from $(Get-Location)"
}
Write-Host "=== instrumented tests ==="
& .\gradlew.bat :app:connectedDebugAndroidTest --console=plain
exit $LASTEXITCODE
