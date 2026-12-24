param([switch]$Browser, [switch]$Offline)
$ErrorActionPreference = 'Stop'
Push-Location $PSScriptRoot
$keys = 'MYSQL_PASSWORD','FEED_TEST_URL','FEED_TEST_PWD','MAVEN_ARGS'
$saved = @{}
foreach ($key in $keys) { $saved[$key] = [Environment]::GetEnvironmentVariable($key) }
$id = $null
try {
    & .\use-jdk.ps1
    $env:MYSQL_PASSWORD = [guid]::NewGuid().ToString('N')
    $id = docker run --rm -d -p 127.0.0.1::3306 -e MYSQL_RANDOM_ROOT_PASSWORD=yes -e MYSQL_DATABASE=feed_checks -e MYSQL_USER=feed -e MYSQL_PASSWORD mysql:8.4
    if ($id -notmatch '^[a-f0-9]{64}$') { throw 'Feed test database failed' }
    $addr = docker port $id 3306/tcp
    if ($addr -notmatch '^127\.0\.0\.1:\d+$') { throw 'Unexpected port' }
    $env:FEED_TEST_URL = "jdbc:mysql://$addr/feed_checks"
    $env:FEED_TEST_PWD = $env:MYSQL_PASSWORD
    $npm = if ($env:OS -eq 'Windows_NT') { 'npm.cmd' } else { 'npm' }
    $opts = @('ci','--no-fund','--no-audit')
    if ($Offline) { $opts += '--offline'; $env:MAVEN_ARGS = '-o' }
    & $npm --prefix feed/ui @opts
    if ($LASTEXITCODE) { throw 'Install failed' }
    & $npm --prefix feed/ui run build
    if ($LASTEXITCODE) { throw 'Build failed' }
    for ($i=0; $i -lt 60; $i++) {
        docker exec $id mysqladmin ping -h 127.0.0.1 --silent | Out-Null
        if (!$LASTEXITCODE) { break }
        Start-Sleep 2
    }
    if ($i -eq 60) { throw 'Feed DB not ready' }
    mvn -B -ntp -f feed/pom.xml test
    if ($LASTEXITCODE) { throw 'Feed tests failed' }
    if ($Browser) {
        & .\check-news.ps1 -Browser -Offline:$Offline
    }
} finally {
    if ($id -match '^[a-f0-9]{64}$') { docker stop $id | Out-Null }
    foreach ($key in $keys) { [Environment]::SetEnvironmentVariable($key,$saved[$key],'Process') }
    Pop-Location
}
