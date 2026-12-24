$ErrorActionPreference = 'Stop'
Push-Location $PSScriptRoot
$keys = 'FEED_PASSWORD','FEED_DB_PASSWORD','SPRING_DATASOURCE_URL','SPRING_DATASOURCE_USERNAME','SPRING_DATASOURCE_PASSWORD'
$saved = @{}
foreach ($key in $keys) { $saved[$key] = [Environment]::GetEnvironmentVariable($key) }
try {
    & .\use-jdk.ps1
    if (!(Test-Path feed/.env)) {
        $pwdText = [guid]::NewGuid().ToString('N')
        Set-Content feed/.env "FEED_DB_PASSWORD=$pwdText" -Encoding ascii
    }
    $env:FEED_DB_PASSWORD = $null
    docker compose --env-file feed/.env -f feed/compose.yaml up -d --wait feed-db
    if ($LASTEXITCODE) { throw 'Start Docker Desktop and check port 3310.' }
    $npm = if ($env:OS -eq 'Windows_NT') { 'npm.cmd' } else { 'npm' }
    if (!(Test-Path feed/ui/node_modules/vite)) {
        & $npm --prefix feed/ui ci --no-fund --no-audit
        if ($LASTEXITCODE) { throw 'Install failed' }
    }
    & $npm --prefix feed/ui run build
    if ($LASTEXITCODE) { throw 'Build failed' }
    $cfg = docker compose --env-file feed/.env -f feed/compose.yaml config --format json | ConvertFrom-Json
    $env:FEED_DB_PASSWORD = $cfg.services.'feed-db'.environment.MYSQL_PASSWORD
    foreach ($key in $keys) {
        if ($key.StartsWith('SPRING_')) { [Environment]::SetEnvironmentVariable($key,$null,'Process') }
    }
    if (!$env:FEED_PASSWORD) {
        $inputPwd = Read-Host 'Website password for feed (not MySQL)' -AsSecureString
        $env:FEED_PASSWORD = [pscredential]::new('feed',$inputPwd).GetNetworkCredential().Password
    }
    Write-Host 'After startup open http://127.0.0.1:8084/'
    mvn -B -ntp -f feed/pom.xml spring-boot:run
    if ($LASTEXITCODE) { throw 'Feed startup failed' }
} finally {
    foreach ($key in $keys) { [Environment]::SetEnvironmentVariable($key,$saved[$key],'Process') }
    Pop-Location
}
