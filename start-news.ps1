$ErrorActionPreference = 'Stop'
Push-Location $PSScriptRoot
$keys = 'NEWS_PASSWORD','NEWS_DB_PASSWORD','SPRING_DATASOURCE_URL','SPRING_DATASOURCE_USERNAME','SPRING_DATASOURCE_PASSWORD'
$saved = @{}
foreach ($key in $keys) { $saved[$key] = [Environment]::GetEnvironmentVariable($key) }
try {
    & .\use-jdk.ps1
    if (!(Test-Path news/.env)) {
        $pwdText = [guid]::NewGuid().ToString('N')
        Set-Content news/.env "NEWS_DB_PASSWORD=$pwdText" -Encoding ascii
    }
    $env:NEWS_DB_PASSWORD = $null
    docker compose --env-file news/.env -f news/compose.yaml up -d --wait news-db
    if ($LASTEXITCODE) { throw 'Start Docker Desktop and check port 3309.' }
    $npm = if ($env:OS -eq 'Windows_NT') { 'npm.cmd' } else { 'npm' }
    if (!(Test-Path news/ui/node_modules/vite)) {
        & $npm --prefix news/ui ci --no-fund --no-audit
        if ($LASTEXITCODE) { throw 'Install failed' }
    }
    & $npm --prefix news/ui run build
    if ($LASTEXITCODE) { throw 'Build failed' }
    $cfg = docker compose --env-file news/.env -f news/compose.yaml config --format json | ConvertFrom-Json
    $env:NEWS_DB_PASSWORD = $cfg.services.'news-db'.environment.MYSQL_PASSWORD
    foreach ($key in $keys) {
        if ($key.StartsWith('SPRING_')) { [Environment]::SetEnvironmentVariable($key,$null,'Process') }
    }
    if (!$env:NEWS_PASSWORD) {
        $inputPwd = Read-Host 'Website password for news (not MySQL)' -AsSecureString
        $env:NEWS_PASSWORD = [pscredential]::new('news',$inputPwd).GetNetworkCredential().Password
    }
    Write-Host 'After startup open http://127.0.0.1:8083/'
    mvn -B -ntp -f news/pom.xml spring-boot:run
    if ($LASTEXITCODE) { throw 'News startup failed' }
} finally {
    foreach ($key in $keys) { [Environment]::SetEnvironmentVariable($key,$saved[$key],'Process') }
    Pop-Location
}
