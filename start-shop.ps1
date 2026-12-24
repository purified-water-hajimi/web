$ErrorActionPreference = 'Stop'
Push-Location $PSScriptRoot
$keys = 'SHOP_PASSWORD','SHOP_DB_PASSWORD','SPRING_DATASOURCE_URL','SPRING_DATASOURCE_USERNAME','SPRING_DATASOURCE_PASSWORD'
$saved = @{}
foreach ($key in $keys) { $saved[$key] = [Environment]::GetEnvironmentVariable($key) }
try {
    & .\use-jdk.ps1
    if (!(Test-Path shop/.env)) {
        $pwdText = [guid]::NewGuid().ToString('N')
        Set-Content shop/.env "SHOP_DB_PASSWORD=$pwdText" -Encoding ascii
    }
    $env:SHOP_DB_PASSWORD = $null
    docker compose --env-file shop/.env -f shop/compose.yaml up -d --wait shop-db
    if ($LASTEXITCODE) { throw 'Start Docker Desktop and check port 3308.' }
    $npm = if ($env:OS -eq 'Windows_NT') { 'npm.cmd' } else { 'npm' }
    if (!(Test-Path shop/ui/node_modules/vite)) {
        & $npm --prefix shop/ui ci --no-fund --no-audit
        if ($LASTEXITCODE) { throw 'Install failed' }
    }
    & $npm --prefix shop/ui run build
    if ($LASTEXITCODE) { throw 'Build failed' }
    $cfg = docker compose --env-file shop/.env -f shop/compose.yaml config --format json | ConvertFrom-Json
    $env:SHOP_DB_PASSWORD = $cfg.services.'shop-db'.environment.MYSQL_PASSWORD
    foreach ($key in $keys) {
        if ($key.StartsWith('SPRING_')) { [Environment]::SetEnvironmentVariable($key,$null,'Process') }
    }
    if (!$env:SHOP_PASSWORD) {
        $inputPwd = Read-Host 'Website password for merchant (not MySQL)' -AsSecureString
        $env:SHOP_PASSWORD = [pscredential]::new('merchant',$inputPwd).GetNetworkCredential().Password
    }
    Write-Host 'After startup open http://127.0.0.1:8082/'
    mvn -B -ntp -f shop/pom.xml spring-boot:run
    if ($LASTEXITCODE) { throw 'Shop startup failed' }
} finally {
    foreach ($key in $keys) { [Environment]::SetEnvironmentVariable($key,$saved[$key],'Process') }
    Pop-Location
}
