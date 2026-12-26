<#
.SYNOPSIS
  心理健康管理系统 - 一键停止（按 PID 文件精确结束前后端进程）
#>
$ErrorActionPreference = 'SilentlyContinue'
$PidDir = Join-Path $PSScriptRoot '.pids'

foreach ($name in @('backend', 'frontend')) {
    $file = Join-Path $PidDir "$name.pid"
    if (-not (Test-Path $file)) { Write-Host "[跳过] $name 无 PID 记录"; continue }
    $id = (Get-Content $file -Raw).Trim()
    $proc = Get-Process -Id $id -ErrorAction SilentlyContinue
    if ($proc) {
        # node/npm 会派生子进程，用 taskkill /T 结束整棵进程树
        & taskkill /PID $id /T /F 2>$null | Out-Null
        Write-Host "[停止] $name PID=$id" -ForegroundColor Green
    } else {
        Write-Host "[跳过] $name PID=$id 已不存在" -ForegroundColor Yellow
    }
    Remove-Item $file -Force
}

# 兜底：PID 文件丢失但仍占用端口时，提示手动处理（不误杀其他进程）
foreach ($port in @(8080, 5173)) {
    if (Get-NetTCPConnection -State Listen -LocalPort $port -ErrorAction SilentlyContinue) {
        Write-Warning "端口 $port 仍被占用；如非本项目进程，请手动处理。"
    }
}
Write-Host '已执行停止脚本。' -ForegroundColor Green
