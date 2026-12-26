<#
.SYNOPSIS
  心理健康管理系统 - 运行环境体检（只读检查，不改动任何东西）
.DESCRIPTION
  检测 JDK / Node / npm / Maven / MySQL / 端口，输出结论与修复建议。
#>
$ErrorActionPreference = 'SilentlyContinue'
$results = @()

function Add-Row([string]$item, [bool]$ok, [string]$detail, [string]$advice) {
    $script:results += [pscustomobject]@{ Item = $item; Ok = $ok; Detail = $detail; Advice = $advice }
}

# ---- JDK ----
$javaCmd = Get-Command java -ErrorAction SilentlyContinue
$jdkMajor = 0
$jdkDetail = '未找到 java'
if ($javaCmd) {
    # java --version 输出到 stdout；java -version 输出到 stderr（会被 SilentlyContinue 吞掉）
    $line = (& java --version 2>&1 | Select-Object -First 1).ToString()
    if (-not $line) { $line = (& java -version 2>&1 | Select-Object -First 1).ToString() }
    $jdkDetail = $line
    if ($line -match '(?:version\s+)?["'']?(\d+)\.(\d+)') {
        $jdkMajor = [int]$matches[1]
        if ($jdkMajor -eq 1) { $jdkMajor = [int]$matches[2] }
    }
}
Add-Row 'JDK 17+' ($jdkMajor -ge 17) $jdkDetail '安装 JDK 17+（推荐 Temurin/OpenJDK），并把 bin 加入 PATH'

# ---- Node ----
$nodeCmd = Get-Command node -ErrorAction SilentlyContinue
$nodeMajor = 0
$nodeDetail = '未找到 node'
if ($nodeCmd) {
    $nodeDetail = (& node -v).ToString().Trim()
    if ($nodeDetail -match '^v?(\d+)') { $nodeMajor = [int]$matches[1] }
}
Add-Row 'Node.js 18+' ($nodeMajor -ge 18) $nodeDetail '安装 Node.js 18+（https://nodejs.org），安装器会自动加入 PATH'

# ---- npm ----
$npmCmd = Get-Command npm.cmd -ErrorAction SilentlyContinue
Add-Row 'npm' ([bool]$npmCmd) $(if ($npmCmd) { '已找到 npm.cmd' } else { '未找到 npm.cmd' }) '随 Node.js 一起安装；若缺失请重装 Node.js 并勾选 npm'

# ---- Maven（标准安装 or 本机 TEMP 内置版，启动脚本均可处理）----
$mvnOk = $false
$mvnDetail = '未找到 Maven'
$mvnCmd = Get-Command mvn.cmd -ErrorAction SilentlyContinue
if ($mvnCmd) {
    $mvnDetail = (& $mvnCmd.Source -v 2>&1 | Select-Object -First 1).ToString()
    $mvnOk = $true
} elseif ($env:MAVEN_HOME -and (Test-Path (Join-Path $env:MAVEN_HOME 'bin\mvn.cmd'))) {
    $mvnDetail = "MAVEN_HOME: $env:MAVEN_HOME"
    $mvnOk = $true
} elseif ($env:TEMP -and (Test-Path (Join-Path $env:TEMP 'maven-dist'))) {
    $mvnDetail = "TEMP 内置 Maven: $env:TEMP\maven-dist（启动脚本用 java 直启）"
    $mvnOk = $true
}
Add-Row 'Maven 3.8+' $mvnOk $mvnDetail '安装 Maven 3.8+（https://maven.apache.org），解压后把 bin 加入 PATH 或设置 MAVEN_HOME'

# ---- MySQL ----
$mysqlListen = [bool](Get-NetTCPConnection -State Listen -LocalPort 3306 -ErrorAction SilentlyContinue)
$mysqlCli = Get-Command mysql.exe -ErrorAction SilentlyContinue
$mysqlDetail = if ($mysqlListen) { '3306 端口正在监听' } else { '3306 端口未监听' }
if ($mysqlCli) { $mysqlDetail += '；mysql 客户端已找到' } else { $mysqlDetail += '；mysql 客户端未在 PATH（不影响启动，仅影响命令行导库）' }
Add-Row 'MySQL 8（3306）' $mysqlListen $mysqlDetail '安装并启动 MySQL 8.0，确认 3306 端口监听；导入 sql/init.sql'

# ---- 端口占用 ----
foreach ($port in @(8080, 5173)) {
    $occupied = [bool](Get-NetTCPConnection -State Listen -LocalPort $port -ErrorAction SilentlyContinue)
    Add-Row "端口 $port 空闲" (-not $occupied) $(if ($occupied) { '已被占用（可能是上次启动的残留）' } else { '空闲' }) '若被占用，先双击「停止项目.bat」或在任务管理器结束对应进程'
}

# ---- 输出 ----
Write-Host "`n===== 心理健康管理系统 · 运行环境体检 =====`n" -ForegroundColor Cyan
foreach ($r in $results) {
    if ($r.Ok) {
        Write-Host ("  [OK]   {0,-16} {1}" -f $r.Item, $r.Detail) -ForegroundColor Green
    } else {
        Write-Host ("  [FAIL] {0,-16} {1}" -f $r.Item, $r.Detail) -ForegroundColor Red
        Write-Host ("         -> {0}" -f $r.Advice) -ForegroundColor Yellow
    }
}

$missing = @($results | Where-Object { -not $_.Ok })
Write-Host ''
if ($missing.Count -eq 0) {
    Write-Host '  结论：环境齐全，可以双击「启动项目.bat」一键启动。' -ForegroundColor Green
} else {
    Write-Host ("  结论：有 {0} 项需要处理，按上面的 -> 提示安装/启动后再试。" -f $missing.Count) -ForegroundColor Red
}
if (-not $env:DB_PASSWORD) {
    Write-Host '  提示：未设置 DB_PASSWORD，启动脚本将使用默认密码 123456；若你的 MySQL 密码不同，请先设置该环境变量。' -ForegroundColor DarkYellow
}
Write-Host ''
