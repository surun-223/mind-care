<#
.SYNOPSIS
  心理健康管理系统 - 一键启动（后端 8080 + 前端 5173）
.DESCRIPTION
  自动补齐缺失的 jar / node_modules，再启动前后端；幂等：端口已监听则跳过。
  依赖：JDK 17+、Node.js、Maven（PATH 或 MAVEN_HOME）、MySQL 已启动。
#>
$ErrorActionPreference = 'Stop'

# PowerShell 5.1 的 Start-Process 对环境变量大小写不敏感；
# 若同时存在 HTTPS_PROXY / https_proxy 等重复键会抛异常，这里保留首个、移除其余。
$seenEnv = @{}
foreach ($key in @([Environment]::GetEnvironmentVariables().Keys)) {
    $upper = $key.ToUpperInvariant()
    if ($seenEnv.ContainsKey($upper)) {
        [Environment]::SetEnvironmentVariable($key, $null, 'Process')
    } else {
        $seenEnv[$upper] = $true
    }
}

$Root = Split-Path -Parent $PSScriptRoot
$PidDir = Join-Path $PSScriptRoot '.pids'
$LogDir = Join-Path $PSScriptRoot 'logs'
New-Item -ItemType Directory -Force -Path $PidDir, $LogDir | Out-Null

function Test-Port([int]$Port) {
    return [bool](Get-NetTCPConnection -State Listen -LocalPort $Port -ErrorAction SilentlyContinue)
}
function Wait-Port([int]$Port, [int]$TimeoutSec = 45) {
    $deadline = (Get-Date).AddSeconds($TimeoutSec)
    while ((Get-Date) -lt $deadline) {
        if (Test-Port $Port) { return $true }
        Start-Sleep -Milliseconds 600
    }
    return $false
}
function Resolve-Maven {
    # 返回 @{ Cmd; ArgsPrefix }。优先标准 mvn.cmd；否则用 java 直接启动 Maven 核心，
    # 绕开 bash/WSL（本机 bash.exe 是 WSL 入口，未启用时不可用）。
    $cmd = Get-Command mvn.cmd -ErrorAction SilentlyContinue
    if ($cmd) { return @{ Cmd = $cmd.Source; ArgsPrefix = @() } }
    if ($env:MAVEN_HOME) {
        $candidate = Join-Path $env:MAVEN_HOME 'bin\mvn.cmd'
        if (Test-Path $candidate) { return @{ Cmd = $candidate; ArgsPrefix = @() } }
    }

    # 找 Maven 安装根目录（含 boot\plexus-classworlds*.jar 与 bin\m2.conf）
    $roots = @()
    if ($env:MAVEN_HOME) { $roots += $env:MAVEN_HOME }
    if ($env:TEMP) {
        Get-ChildItem (Join-Path $env:TEMP 'maven-dist') -Directory -ErrorAction SilentlyContinue |
            ForEach-Object { $roots += $_.FullName }
    }
    foreach ($dir in ($env:PATH -split ';' | Where-Object { $_ -and $_.Trim() })) {
        if ($dir -match 'maven') { $roots += (Split-Path $dir -Parent) }
    }
    foreach ($root in ($roots | Select-Object -Unique)) {
        if (-not $root -or -not (Test-Path $root)) { continue }
        $launcher = Get-ChildItem (Join-Path $root 'boot') -Filter 'plexus-classworlds*.jar' -ErrorAction SilentlyContinue |
                    Select-Object -First 1
        $conf = Join-Path $root 'bin\m2.conf'
        if ($launcher -and (Test-Path $conf)) {
            $java = (Get-Command java).Source
            return @{
                Cmd = $java
                ArgsPrefix = @(
                    '-classpath', "`"$($launcher.FullName)`"",
                    "`"-Dclassworlds.conf=$conf`"",
                    "`"-Dmaven.home=$root`"",
                    "`"-Dmaven.multiModuleProjectDirectory=$Root`"",
                    'org.codehaus.plexus.classworlds.launcher.Launcher'
                )
            }
        }
    }
    return $null
}

# ---- 环境（可用外部环境变量覆盖，默认本地开发值）----
if (-not $env:DB_PASSWORD) { $env:DB_PASSWORD = '123456' }
if (-not $env:JWT_SECRET)  { $env:JWT_SECRET  = 'mindcare-local-dev-secret-key-please-change-in-production-2026' }

$backendDir = Join-Path $Root 'mind-care-backend'
$backendJar = Join-Path $backendDir 'target\mind-care-backend-1.0.0.jar'
$frontendDir = Join-Path $Root 'mind-care-frontend'
$viteEntry = Join-Path $frontendDir 'node_modules\vite\bin\vite.js'

# ---- 前置检查与自动构建 ----
foreach ($tool in @('java', 'node')) {
    if (-not (Get-Command $tool -ErrorAction SilentlyContinue)) {
        Write-Error "未找到 $tool，请先安装并加入 PATH。"; return
    }
}
if (-not (Test-Port 3306)) {
    Write-Warning 'MySQL(3306) 未监听，后端可能无法连接数据库，请先启动 MySQL。'
}

# 后端 jar：缺失则自动 Maven 打包
if (-not (Test-Path $backendJar) -and -not (Test-Port 8080)) {
    $mvn = Resolve-Maven
    if (-not $mvn) {
        Write-Error "后端 jar 不存在且未找到 Maven。`n请安装 Maven 并加入 PATH 或设置 MAVEN_HOME，然后执行：mvn -f mind-care-backend\pom.xml -DskipTests package"; return
    }
    Write-Host "[构建] 后端 jar 缺失，使用 Maven 打包（首次约 1 分钟）..." -ForegroundColor Cyan
    Push-Location $backendDir
    try {
        & $mvn.Cmd @($mvn.ArgsPrefix + @('-q', '-DskipTests', 'package'))
        if ($LASTEXITCODE -ne 0) { Write-Error 'Maven 打包失败，请检查上方错误。'; return }
    } finally { Pop-Location }
    if (-not (Test-Path $backendJar)) { Write-Error 'Maven 执行完成但 jar 未生成。'; return }
    Write-Host '[构建] 后端打包完成' -ForegroundColor Green
}

# 前端依赖：缺失则自动 npm install
if (-not (Test-Path $viteEntry) -and -not (Test-Port 5173)) {
    $npmCmd = Get-Command npm.cmd -ErrorAction SilentlyContinue
    if (-not $npmCmd) { Write-Error '未找到 npm.cmd，请确认 Node.js 已安装并加入 PATH。'; return }
    Write-Host "[构建] 前端依赖缺失，执行 npm install（首次约 1 分钟）..." -ForegroundColor Cyan
    Push-Location $frontendDir
    try {
        & $npmCmd.Source install --no-audit --no-fund
        if ($LASTEXITCODE -ne 0) { Write-Error 'npm install 失败，请检查上方错误。'; return }
    } finally { Pop-Location }
    if (-not (Test-Path $viteEntry)) { Write-Error 'npm install 完成但 vite 未找到。'; return }
    Write-Host '[构建] 前端依赖安装完成' -ForegroundColor Green
}

# ---- 启动后端 ----
if (Test-Port 8080) {
    Write-Host '[跳过] 后端 8080 已在监听' -ForegroundColor Yellow
} else {
    $p = Start-Process -FilePath 'java' `
        -ArgumentList @('-jar', "`"$backendJar`"") `
        -WorkingDirectory $Root `
        -RedirectStandardOutput (Join-Path $LogDir 'backend.log') `
        -RedirectStandardError  (Join-Path $LogDir 'backend.err.log') `
        -PassThru -WindowStyle Hidden
    Set-Content -Path (Join-Path $PidDir 'backend.pid') -Value $p.Id -Encoding ASCII
    Write-Host "[启动] 后端 PID=$($p.Id)，等待 8080..." -ForegroundColor Cyan
    if (-not (Wait-Port 8080)) { Write-Error '后端启动超时，请查看 scripts\logs\backend.err.log'; return }
    Write-Host '[就绪] 后端 http://localhost:8080/api  文档 http://localhost:8080/api/doc.html' -ForegroundColor Green
}

# ---- 启动前端 ----
if (Test-Port 5173) {
    Write-Host '[跳过] 前端 5173 已在监听' -ForegroundColor Yellow
} else {
    $node = (Get-Command node).Source
    $p = Start-Process -FilePath $node `
        -ArgumentList @("`"$viteEntry`"", '--host') `
        -WorkingDirectory $frontendDir `
        -RedirectStandardOutput (Join-Path $LogDir 'frontend.log') `
        -RedirectStandardError  (Join-Path $LogDir 'frontend.err.log') `
        -PassThru -WindowStyle Hidden
    Set-Content -Path (Join-Path $PidDir 'frontend.pid') -Value $p.Id -Encoding ASCII
    Write-Host "[启动] 前端 PID=$($p.Id)，等待 5173..." -ForegroundColor Cyan
    if (-not (Wait-Port 5173)) { Write-Error '前端启动超时，请查看 scripts\logs\frontend.err.log'; return }
    Write-Host '[就绪] 前端 http://localhost:5173' -ForegroundColor Green
}

Write-Host "`n全部就绪。停止请按 Ctrl+Shift+B 选择「停止项目」或运行 scripts\stop.ps1" -ForegroundColor Green
