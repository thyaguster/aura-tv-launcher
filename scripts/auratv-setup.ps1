<#
.SYNOPSIS
  AuraTV Launcher — All-in-one ADB & Web API setup script for Shield TV, Fire TV Stick, and Google TV.
.EXAMPLE
  .\scripts\auratv-setup.ps1 -TvIp 192.168.10.75 -Mode full
  .\scripts\auratv-setup.ps1 -TvIp 192.168.10.75 -Mode install -ApkPath app\build\outputs\apk\debug\app-debug.apk
  .\scripts\auratv-setup.ps1 -TvIp 192.168.10.75 -Mode backup
#>
param(
    [Parameter(Mandatory = $true)]
    [string]$TvIp,

    [ValidateSet("full", "install", "permissions", "default-home", "backup", "status", "refresh-widgets", "stock-home")]
    [string]$Mode = "full",

    [int]$AdbPort = 5555,
    [int]$PanelPort = 8080,
    [string]$ApkPath = "app\build\outputs\apk\debug\AuraTV-Launcher-debug.apk",
    [string]$AdbExe = "$env:LOCALAPPDATA\Android\Sdk\platform-tools\adb.exe"
)

$ErrorActionPreference = "Stop"
if (-not (Test-Path $AdbExe)) {
    $cmd = Get-Command adb -ErrorAction SilentlyContinue
    if ($cmd) { $AdbExe = $cmd.Source } else { throw "adb.exe not found at $AdbExe or in PATH." }
}

$Target = "${TvIp}:${AdbPort}"
$BaseUrl = "http://${TvIp}:${PanelPort}"

function Connect-Tv {
    Write-Host "Connecting to $Target..." -ForegroundColor Cyan
    & $AdbExe connect $Target | Out-Host
}

function Grant-LockedDevicePermissions {
    Write-Host "Granting restricted settings, overlay, and enabling Accessibility Home Override..." -ForegroundColor Cyan
    & $AdbExe -s $Target shell appops set com.auratv.launcher ACCESS_RESTRICTED_SETTINGS allow
    & $AdbExe -s $Target shell appops set com.auratv.launcher SYSTEM_ALERT_WINDOW allow
    & $AdbExe -s $Target shell settings put secure enabled_accessibility_services com.auratv.launcher/.service.HomeRedirectAccessibilityService
    & $AdbExe -s $Target shell settings put secure accessibility_enabled 1
}

function Set-DefaultHome {
    Write-Host "Setting AuraTV as default HOME activity (if supported by firmware)..." -ForegroundColor Cyan
    & $AdbExe -s $Target shell cmd package set-home-activity com.auratv.launcher/.ui.MainActivity 2>$null
}

switch ($Mode) {
    "install" {
        Connect-Tv
        & $AdbExe -s $Target install -r $ApkPath
    }
    "permissions" {
        Connect-Tv
        Grant-LockedDevicePermissions
    }
    "default-home" {
        Connect-Tv
        Set-DefaultHome
    }
    "full" {
        Connect-Tv
        if (Test-Path $ApkPath) {
            & $AdbExe -s $Target install -r $ApkPath
        }
        Grant-LockedDevicePermissions
        Set-DefaultHome
        Write-Host "Launching AuraTV Launcher..." -ForegroundColor Green
        & $AdbExe -s $Target shell am start -n com.auratv.launcher/.ui.MainActivity
    }
    "status" {
        Invoke-RestMethod -Uri "$BaseUrl/api/status" -Method Get | ConvertTo-Json -Depth 4
    }
    "backup" {
        $out = "auratv-backup-$($TvIp)-$(Get-Date -Format 'yyyyMMdd-HHmmss').zip"
        Invoke-WebRequest -Uri "$BaseUrl/api/backup/zip" -OutFile $out
        Write-Host "Saved backup to $out" -ForegroundColor Green
    }
    "refresh-widgets" {
        Invoke-RestMethod -Uri "$BaseUrl/api/action/refresh-widgets" -Method Post | Out-Null
        Write-Host "Widgets refreshed." -ForegroundColor Green
    }
    "stock-home" {
        Invoke-RestMethod -Uri "$BaseUrl/api/action/open-stock-home" -Method Post | Out-Null
        Write-Host "Stock Home opened (override paused for 15s)." -ForegroundColor Green
    }
}
