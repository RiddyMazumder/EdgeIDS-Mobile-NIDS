# PowerShell Script to Push ONNX Model Weights to Connected Android Phone via ADB
param (
    [string]$SourceDir = "",
    [string]$TargetSerial = ""
)

Write-Host "==========================================================" -ForegroundColor Cyan
Write-Host "   EdgeIDS: Universal ADB Model Weight Deployer" -ForegroundColor Cyan
Write-Host "==========================================================" -ForegroundColor Cyan

# 1. Select target device
if (-not $TargetSerial) {
    $mdnsDuplicates = adb devices | Where-Object { $_ -match "\._adb-tls-connect\._tcp" }
    foreach ($dup in $mdnsDuplicates) {
        $dupSerial = ($dup -split "\s+")[0].Trim()
        if ($dupSerial) { adb disconnect $dupSerial | Out-Null }
    }

    $rawDevices = adb devices | Where-Object { $_ -match "\bdevice\b" -and $_ -notmatch "List of" }
    $targetDevice = ($rawDevices | Where-Object { $_ -match "^\d+\.\d+\.\d+\.\d+:\d+" } | Select-Object -First 1)
    if (-not $targetDevice) {
        $targetDevice = ($rawDevices | Select-Object -First 1)
    }

    if (-not $targetDevice) {
        Write-Host "[ERROR] No connected Android device found via ADB!" -ForegroundColor Red
        Write-Host "Please connect your phone via USB or Wireless ADB first." -ForegroundColor Yellow
        Exit 1
    }

    $TargetSerial = ($targetDevice -split "\s+")[0].Trim()
}

$env:ANDROID_SERIAL = $TargetSerial
Write-Host "[TARGET DEVICE] Connected to: $TargetSerial" -ForegroundColor Green

$deviceName = (adb -s $TargetSerial shell getprop ro.product.model).Trim()
$manufacturer = (adb -s $TargetSerial shell getprop ro.product.manufacturer).Trim()
Write-Host "[DEVICE INFO] Target: $manufacturer $deviceName" -ForegroundColor Green

# 2. Base directory on phone
$destBase = "/sdcard/Android/data/com.research.edgeids/files/models"
adb -s $TargetSerial shell "mkdir -p $destBase"

# 3. Locate models folder
$candidatePaths = @(
    $SourceDir,
    ".\models",
    "..\models",
    "C:\Users\riddy\Music\zeroday all dataset"
)

$resolvedBase = $null
foreach ($path in $candidatePaths) {
    if ($path -and (Test-Path $path)) {
        $resolvedBase = $path
        break
    }
}

if (-not $resolvedBase) {
    Write-Host "[WARNING] Local model directory not found in standard paths!" -ForegroundColor Yellow
    Write-Host "Usage: .\push_all_96_models.ps1 -SourceDir 'C:\path\to\your\onnx_models'" -ForegroundColor Yellow
    Write-Host "[INFO] Creating remote models folder ($destBase) on phone for direct downloads..." -ForegroundColor Cyan
    Exit 0
}

Write-Host "[SOURCE PATH] Reading models from: $resolvedBase" -ForegroundColor Green

# 4. Model dataset configurations
$datasets = @(
    @{ Name = "CIC IIoT dataset 2023"; SubDir = "CIC_IIoT_2023"; HevyDir = "Weight Hybrid Hevy"; SslDir = "weight SSL+Model+RL" },
    @{ Name = "CIC IIoT dataset 2025"; SubDir = "CIC_IIoT_2025"; HevyDir = "Weight Hybrid Hevy"; SslDir = "weight SSL+Model+RL" },
    @{ Name = "Edge-IIoTset"; SubDir = "Edge_IIoTset"; HevyDir = "Weight Hybrid Hevy"; SslDir = "egdeiot cpu weight SSL+Model+RL" },
    @{ Name = "RT_IOT2022"; SubDir = "RT_IOT2022"; HevyDir = "Weight Hybrid Hevy"; SslDir = "weight SSL+Model+RL" }
)

$count = 0

Write-Host "[STEP] Pushing ONNX Models to Android Phone..." -ForegroundColor Yellow
foreach ($ds in $datasets) {
    $dsPath = Join-Path $resolvedBase $ds.Name
    if (-not (Test-Path $dsPath)) {
        $dsPath = $resolvedBase
    }

    $dsTarget = "$destBase/$($ds.SubDir)"
    adb -s $TargetSerial shell "mkdir -p $dsTarget"

    $onnxFiles = Get-ChildItem -Path $dsPath -Filter "*.onnx" -Recurse -ErrorAction SilentlyContinue
    foreach ($m in $onnxFiles) {
        $count++
        Write-Host "[$count] Pushing: $($m.Name) ($([math]::Round($m.Length/1KB, 1)) KB)" -ForegroundColor Gray
        adb -s $TargetSerial push $m.FullName "$dsTarget/$($m.Name)" | Out-Null
    }
}

Write-Host "`n[SUCCESS] Pushed $count models to $destBase on $deviceName!" -ForegroundColor Green
$actualCount = (adb -s $TargetSerial shell "find $destBase -type f -name '*.onnx' | wc -l").Trim()
Write-Host "[VERIFICATION] Total ONNX models on phone: $actualCount" -ForegroundColor Green
