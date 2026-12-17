# Build and deploy script for clinic registration system (PC side).
# Usage: powershell -ExecutionPolicy Bypass -File .\pc\build.ps1
$ErrorActionPreference = "Stop"

$root = Split-Path -Parent $MyInvocation.MyCommand.Path
$tomcat = $env:CATALINA_HOME
if ([string]::IsNullOrWhiteSpace($tomcat)) {
    $tomcat = "E:\jsp\apache-tomcat-10.1.5-windows-x64\apache-tomcat-10.1.5"
}

$build = Join-Path $root "build\clinic"
$classes = Join-Path $build "WEB-INF\classes"

Write-Host "==> Clean build dir"
if (Test-Path $build) { Remove-Item -Recurse -Force $build }
New-Item -ItemType Directory -Force $classes | Out-Null

Write-Host "==> Compile Java sources"
$classpath = (Join-Path $tomcat "lib\servlet-api.jar") + ";" +
             (Join-Path $tomcat "lib\jsp-api.jar") + ";" +
             (Join-Path $root "lib\mysql-connector-j-8.0.33.jar") + ";" +
             (Join-Path $root "lib\pinyin4j-2.5.1.jar") + ";" +
             (Join-Path $root "lib\gson-2.11.0.jar")
$sources = Get-ChildItem (Join-Path $root "src") -Recurse -Filter *.java | ForEach-Object { $_.FullName }
& javac --release 11 -encoding UTF-8 -cp $classpath -d $classes $sources
if ($LASTEXITCODE -ne 0) { throw "Java compile failed" }

Write-Host "==> Copy web resources"
Copy-Item (Join-Path $root "src\db.properties") $classes
Copy-Item (Join-Path $root "src\insurance.properties") $classes
Copy-Item (Join-Path $root "web\*") $build -Recurse -Force

Write-Host "==> Copy dependency jars"
$libDir = Join-Path $build "WEB-INF\lib"
New-Item -ItemType Directory -Force $libDir | Out-Null
Copy-Item (Join-Path $root "lib\*.jar") $libDir -Force

Write-Host "==> Deploy to Tomcat"
$deploy = Join-Path $tomcat "webapps\clinic"
if (Test-Path $deploy) { Remove-Item -Recurse -Force $deploy }
Copy-Item $build $deploy -Recurse -Force

Write-Host ""
Write-Host "Build done: $build"
Write-Host "Deployed to: $deploy"
Write-Host "Start Tomcat, then open: http://localhost:8080/clinic/"
