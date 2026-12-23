@echo off
setlocal
pushd "%~dp0" || exit /b 1
set "AD_DB_PASSWORD="
set "AD_DB_ROOT_PASSWORD="
set "AD_EDIT_MODE="
if /i "%~1"=="merchant" set "AD_EDIT_MODE=1"
if /i "%~1"=="merchants" set "AD_EDIT_MODE=2"
if not exist ".env" (
    echo Missing .env next to start-ad.cmd.
    goto failed
)

echo [1/3] Checking Docker Desktop...
docker info >nul 2>&1
if errorlevel 1 (
    docker desktop start --timeout 120
    if errorlevel 1 goto failed
)

echo [2/3] Starting MySQL and checking the application login...
docker compose up -d --no-recreate ad-platform-db
if errorlevel 1 goto failed

powershell.exe -NoLogo -NoProfile -Command ^
    "$cfg = docker compose config --format json | ConvertFrom-Json;" ^
    "$db = $cfg.services.'ad-platform-db'.environment;" ^
    "if (!$db.MYSQL_PASSWORD) { throw 'Check AD_DB_PASSWORD in .env' }" ^
    "$env:MYSQL_PWD = $db.MYSQL_PASSWORD;" ^
    "for ($i = 0; $i -lt 30; $i++) {" ^
    "    docker compose exec -T -e MYSQL_PWD ad-platform-db mysql --connect-timeout=2 -h 127.0.0.1 -u $db.MYSQL_USER $db.MYSQL_DATABASE -e 'SELECT 1' >$null 2>$null;" ^
    "    if ($LASTEXITCODE -eq 0) { break }" ^
    "    Start-Sleep -Seconds 2;" ^
    "}" ^
    "if ($i -eq 30) { throw 'MySQL login failed. Check .env and docker compose logs ad-platform-db.' }" ^
    "$env:MYSQL_PWD = $null;" ^
    "$env:AD_DB_PASSWORD = $db.MYSQL_PASSWORD;" ^
    "$url = 'http://localhost:8081/advertiser/ads';" ^
    "Write-Host '[3/3] Checking the ad platform...';" ^
    "$code = curl.exe --noproxy '*' -s -o NUL -w '%%{http_code}' --max-time 5 $url;" ^
    "if ($code -eq '200') { Write-Host 'Already running:' $url; if ($env:AD_EDIT_MODE) { Write-Host 'To enable editing or change the password, stop the running app first.' }; exit 0 }" ^
    "if ($code -ne '000') { throw ('Port 8081 returned HTTP ' + $code + '. Check the running application.') }" ^
    "function Read-MerchantPassword($name) {" ^
    "    $pwdInput = Read-Host ('Choose a password for ' + $name + ' (this run only)') -AsSecureString;" ^
    "    $secret = [pscredential]::new($name, $pwdInput).GetNetworkCredential().Password;" ^
    "    if ([string]::IsNullOrWhiteSpace($secret)) { throw 'Merchant password cannot be empty.' }" ^
    "    return $secret;" ^
    "};" ^
    "if ($env:AD_EDIT_MODE -and !$env:AD_MERCHANT_PASSWORD) { $env:AD_MERCHANT_PASSWORD = Read-MerchantPassword 'merchant' }" ^
    "if ($env:AD_EDIT_MODE -eq '2' -and !$env:AD_SECOND_PASSWORD) { $env:AD_SECOND_PASSWORD = Read-MerchantPassword 'merchant-b' }" ^
    "Write-Host 'After Started DemoApplication, open' $url;" ^
    "Write-Host 'Keep this window open. Press Ctrl+C to stop.';" ^
    "mvn.cmd -f .\ad-platform\demo\pom.xml spring-boot:run;" ^
    "exit $LASTEXITCODE"
if errorlevel 1 goto failed
popd
pause
exit /b 0

:failed
echo Startup failed. Check the messages above.
popd
pause
exit /b 1
