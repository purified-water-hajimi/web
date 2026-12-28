$ErrorActionPreference = 'Stop'
Push-Location $PSScriptRoot
$keys = 'SELLER_INIT','SHOP_PASSWORD','SHOP_DB_PASSWORD','SPRING_DATASOURCE_URL','SPRING_DATASOURCE_USERNAME','SPRING_DATASOURCE_PASSWORD'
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
    $mysql = 'MYSQL_PWD=$MYSQL_PASSWORD mysql -h 127.0.0.1 -u shop -N -s course_shop'
    $check = "SELECT COUNT(*) FROM information_schema.tables WHERE table_schema=DATABASE() AND table_name='sellers'"
    $ready = $check | docker compose --env-file shop/.env -f shop/compose.yaml exec -T shop-db sh -c $mysql
    if ($LASTEXITCODE) { throw 'Cannot check shop database.' }
    if ($ready -eq '1') {
        $ready = "SELECT COUNT(*) FROM sellers WHERE login='seller' AND pass_hash IS NOT NULL" |
            docker compose --env-file shop/.env -f shop/compose.yaml exec -T shop-db sh -c $mysql
        if ($LASTEXITCODE) { throw 'Cannot check seller account.' }
    }
    if ($ready -eq '0' -and !$env:SELLER_INIT) {
        $first = Read-Host 'Set a NEW shop login password for seller' -AsSecureString
        $env:SELLER_INIT = [pscredential]::new('seller',$first).GetNetworkCredential().Password
        if ([string]::IsNullOrWhiteSpace($env:SELLER_INIT) -or [Text.Encoding]::UTF8.GetByteCount($env:SELLER_INIT) -gt 72) {
            throw 'Use a non-blank seller password of at most 72 UTF-8 bytes.'
        }
    }
    foreach ($key in $keys) {
        if ($key.StartsWith('SPRING_')) { [Environment]::SetEnvironmentVariable($key,$null,'Process') }
    }
    if (!$env:SHOP_PASSWORD) {
        $inputPwd = Read-Host 'Website password for merchant (not MySQL)' -AsSecureString
        $env:SHOP_PASSWORD = [pscredential]::new('merchant',$inputPwd).GetNetworkCredential().Password
    }
    Write-Host 'Store: http://127.0.0.1:8082/   Seller: http://127.0.0.1:8082/seller'
    mvn -B -ntp -f shop/pom.xml spring-boot:run
    if ($LASTEXITCODE) { throw 'Shop startup failed' }
} finally {
    foreach ($key in $keys) { [Environment]::SetEnvironmentVariable($key,$saved[$key],'Process') }
    Pop-Location
}
