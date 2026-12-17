﻿﻿﻿# 安装并初始化 cloud-api-server 模拟医保平台
# 用法：powershell -ExecutionPolicy Bypass -File .\pc\scripts\install-medicare-api.ps1
# 安装完成后运行 third-party\cloud-api-server\CloudApiServer.exe，点击“启动”即可。
param(
    [string]$MysqlExe = "",
    [string]$MysqlHost = "",
    [string]$MysqlPort = "",
    [string]$MysqlUser = "",
    [string]$MysqlPassword = "",
    [string]$Database = "medicare_api",
    [switch]$SkipDownload,
    [switch]$Start,
    [switch]$GrantUrlAcl
)

$ErrorActionPreference = "Stop"

if ($GrantUrlAcl) {
    $principal = New-Object Security.Principal.WindowsPrincipal(
            [Security.Principal.WindowsIdentity]::GetCurrent())
    if (-not $principal.IsInRole([Security.Principal.WindowsBuiltInRole]::Administrator)) {
        Start-Process powershell "-NoProfile -ExecutionPolicy Bypass -File `"$PSCommandPath`" -GrantUrlAcl" -Verb RunAs -Wait
    } else {
        & netsh http add urlacl url=http://+:9090/ "user=$env:USERNAME" 2>$null
        Write-Host "已授予 http://+:9090/ 监听权限，可直接启动 CloudApiServer.exe"
    }
    exit
}

$root = Split-Path -Parent (Split-Path -Parent $MyInvocation.MyCommand.Path)
$target = Join-Path (Split-Path -Parent $root) "third-party\cloud-api-server"
$releaseUrl = "https://gitee.com/Heylihao/cloud-api-server/releases/download/V1.4.9267.24163/Release(20250516).zip"

function Read-DbProperties {
    $file = Join-Path $root "src\db.properties"
    $values = @{}
    if (Test-Path $file) {
        foreach ($line in Get-Content $file -Encoding UTF8) {
            if ($line -match "^\s*([^#][^=]*)=(.*)$") {
                $values[$matches[1].Trim()] = $matches[2].Trim()
            }
        }
    }
    return $values
}

function Find-MysqlExe {
    if ($MysqlExe -and (Test-Path $MysqlExe)) { return $MysqlExe }
    $command = Get-Command mysql.exe -ErrorAction SilentlyContinue
    if ($command) { return $command.Source }
    $service = Get-CimInstance Win32_Service -ErrorAction SilentlyContinue |
            Where-Object { $_.Name -match "mysql" -and $_.PathName -match "mysqld" } |
            Select-Object -First 1
    if ($service -and $service.PathName -match '^"?(.+?mysqld\.exe)') {
        $candidate = Join-Path (Split-Path -Parent $matches[1]) "mysql.exe"
        if (Test-Path $candidate) { return $candidate }
    }
    foreach ($base in @("C:\Program Files\MySQL", "C:\Program Files (x86)\MySQL", "E:\mysql", "D:\mysql")) {
        if (Test-Path $base) {
            $found = Get-ChildItem $base -Recurse -Filter mysql.exe -ErrorAction SilentlyContinue |
                    Select-Object -First 1
            if ($found) { return $found.FullName }
        }
    }
    throw "未找到 mysql.exe，请通过 -MysqlExe 指定 MySQL 客户端路径"
}

$db = Read-DbProperties
$url = $db["jdbc.url"]
if (-not $MysqlHost -and $url -match "//([^:/]+):(\d+)/([^?]+)") {
    $MysqlHost = $matches[1]
    if (-not $MysqlPort) { $MysqlPort = $matches[2] }
}
if (-not $MysqlHost) { $MysqlHost = "localhost" }
if (-not $MysqlPort) { $MysqlPort = "3306" }
if (-not $MysqlUser) { $MysqlUser = $db["jdbc.username"] }
if (-not $MysqlUser) { $MysqlUser = "root" }
if (-not $MysqlPassword) { $MysqlPassword = $db["jdbc.password"] }

$mysql = Find-MysqlExe
$env:MYSQL_PWD = $MysqlPassword
$mysqlArgs = @("--host=$MysqlHost", "--port=$MysqlPort", "--user=$MysqlUser", "--default-character-set=utf8mb4")

Write-Host "==> 模拟医保平台目录：$target"
$exe = Join-Path $target "CloudApiServer.exe"
$dataSql = Join-Path $target "data.sql"
if (-not $SkipDownload -and (-not (Test-Path $exe) -or -not (Test-Path $dataSql))) {
    $zip = Join-Path $env:TEMP "cloud-api-server-release.zip"
    $extract = Join-Path $env:TEMP "cloud-api-server-extract"
    Write-Host "==> 下载模拟医保平台：$releaseUrl"
    if (-not (Test-Path $zip)) {
        Invoke-WebRequest -Uri $releaseUrl -OutFile $zip -TimeoutSec 300
    }
    if (Test-Path $extract) { Remove-Item $extract -Recurse -Force }
    Expand-Archive -Path $zip -DestinationPath $extract -Force
    New-Item -ItemType Directory -Force $target | Out-Null
    Copy-Item (Join-Path $extract "Release\*") $target -Recurse -Force
    Copy-Item (Join-Path $extract "data.sql") $target -Force
}

if (-not (Test-Path $exe)) { throw "模拟医保平台未安装成功：$exe" }
if (-not (Test-Path $dataSql)) { throw "未找到模拟医保平台数据库脚本：$dataSql" }

Write-Host "==> 创建数据库 $Database"
& $mysql @mysqlArgs -e "CREATE DATABASE IF NOT EXISTS ``$Database`` DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci;"
if ($LASTEXITCODE -ne 0) { throw "创建数据库失败" }

Write-Host "==> 导入模拟医保平台表结构"
$dataSqlPath = $dataSql.Replace("\", "/")
& $mysql @mysqlArgs $Database -e "source $dataSqlPath"
if ($LASTEXITCODE -ne 0) { throw "导入模拟医保平台表结构失败" }

Write-Host "==> 写入演示参保人"
$seed = (Join-Path $root "sql\medicare-api-seed.sql").Replace("\", "/")
& $mysql @mysqlArgs $Database -e "source $seed"
if ($LASTEXITCODE -ne 0) { throw "写入演示参保人失败" }

Write-Host "==> 更新 config.ini"
$ini = Join-Path $target "config.ini"
$text = [System.IO.File]::ReadAllText($ini, [System.Text.Encoding]::UTF8)
$text = [regex]::Replace($text, "(?m)^mysqlUrl=.*$", "mysqlUrl=$MysqlHost")
$text = [regex]::Replace($text, "(?m)^mysqlPost=.*$", "mysqlPost=$MysqlPort")
$text = [regex]::Replace($text, "(?m)^mysqlUser=.*$", "mysqlUser=$MysqlUser")
$text = [regex]::Replace($text, "(?m)^mysqlPwd=.*$", "mysqlPwd=$MysqlPassword")
$text = [regex]::Replace($text, "(?m)^mysqlDatabase=.*$", "mysqlDatabase=$Database")
$text = [regex]::Replace($text, "(?m)^statesignon=.*$", "statesignon=true")
[System.IO.File]::WriteAllText($ini, $text, (New-Object System.Text.UTF8Encoding($true)))

$appConfig = Join-Path $root "src\insurance.properties"
if (Test-Path $appConfig) {
    $jdbcUrl = "jdbc:mysql://$MysqlHost`:$MysqlPort/$Database" +
            "?useUnicode=true&characterEncoding=UTF-8&serverTimezone=Asia/Shanghai" +
            "&useSSL=false&allowPublicKeyRetrieval=true"
    $lines = [System.IO.File]::ReadAllLines($appConfig, [System.Text.Encoding]::UTF8)
    $lines = $lines | ForEach-Object {
        if ($_ -match "^insurance\.db\.url=") { "insurance.db.url=$jdbcUrl" }
        elseif ($_ -match "^insurance\.db\.username=") { "insurance.db.username=$MysqlUser" }
        elseif ($_ -match "^insurance\.db\.password=") { "insurance.db.password=$MysqlPassword" }
        else { $_ }
    }
    [System.IO.File]::WriteAllLines($appConfig, $lines, (New-Object System.Text.UTF8Encoding($false)))
}

Write-Host ""
Write-Host "安装完成。"
Write-Host "启动方式：$exe"
Write-Host "启动后在控制台点击 启动 按钮，服务地址为 http://localhost:9090/fsi/api"
Write-Host "如已构建过项目，请重新执行 build.ps1 使医保库配置生效。"
Write-Host "如提示 HTTP 无法注册 URL，请以管理员身份运行该程序，或执行："
Write-Host "  powershell -ExecutionPolicy Bypass -File .\scripts\install-medicare-api.ps1 -GrantUrlAcl"
if ($Start) { Start-Process -FilePath $exe -WorkingDirectory $target -Verb RunAs }
