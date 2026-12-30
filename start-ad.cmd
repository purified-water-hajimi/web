@echo off
setlocal
pushd "%~dp0" || exit /b 1
set "AD_DB_PASSWORD="
set "AD_DB_ROOT_PASSWORD="
set "AD_INIT_ENABLED="
if not exist ".env" (
    echo Missing .env next to start-ad.cmd.
    goto failed
)

powershell.exe -NoLogo -NoProfile -File ".\build-ui.ps1"
if errorlevel 1 goto failed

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
    "try { & .\use-jdk.ps1 } catch { Write-Error $_; exit 1 };" ^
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
    "$count = docker compose exec -T -e MYSQL_PWD ad-platform-db mysql -N -s -h 127.0.0.1 -u $db.MYSQL_USER $db.MYSQL_DATABASE -e 'SELECT COUNT(*) FROM platform_users';" ^
    "if ($LASTEXITCODE -ne 0 -or $count -notmatch '^[0-9]+$') { throw 'Check the database. Apply 004_platform_accounts.sql before starting.' }" ^
    "Get-Content -Raw -Encoding UTF8 .\ad-platform\demo\db\005_interests.sql | docker compose exec -T -e MYSQL_PWD ad-platform-db mysql -h 127.0.0.1 -u $db.MYSQL_USER $db.MYSQL_DATABASE;" ^
    "if ($LASTEXITCODE -ne 0) { throw 'Failed to apply 005_interests.sql.' }" ^
    "Get-Content -Raw -Encoding UTF8 .\ad-platform\demo\db\006_views.sql | docker compose exec -T -e MYSQL_PWD ad-platform-db mysql -h 127.0.0.1 -u $db.MYSQL_USER $db.MYSQL_DATABASE;" ^
    "if ($LASTEXITCODE -ne 0) { throw 'Failed to apply 006_views.sql.' }" ^
    "$OutputEncoding = [Text.UTF8Encoding]::new($false);" ^
    "Get-Content -Raw -Encoding UTF8 .\ad-platform\demo\db\007_ad_category.sql | docker compose exec -T -e MYSQL_PWD ad-platform-db mysql -h 127.0.0.1 -u $db.MYSQL_USER $db.MYSQL_DATABASE;" ^
    "if ($LASTEXITCODE -ne 0) { throw 'Failed to apply 007_ad_category.sql.' }" ^
    "Get-Content -Raw -Encoding UTF8 .\ad-platform\demo\db\008_slots.sql | docker compose exec -T -e MYSQL_PWD ad-platform-db mysql -h 127.0.0.1 -u $db.MYSQL_USER $db.MYSQL_DATABASE;" ^
    "if ($LASTEXITCODE -ne 0) { throw 'Failed to apply 008_slots.sql.' }" ^
    "Get-Content -Raw -Encoding UTF8 .\ad-platform\demo\db\009_delivery.sql | docker compose exec -T -e MYSQL_PWD ad-platform-db mysql -h 127.0.0.1 -u $db.MYSQL_USER $db.MYSQL_DATABASE;" ^
    "if ($LASTEXITCODE -ne 0) { throw 'Failed to apply 009_delivery.sql.' }" ^
    "Get-Content -Raw -Encoding UTF8 .\ad-platform\demo\db\010_bills.sql | docker compose exec -T -e MYSQL_PWD ad-platform-db mysql -h 127.0.0.1 -u $db.MYSQL_USER $db.MYSQL_DATABASE;" ^
    "if ($LASTEXITCODE -ne 0) { throw 'Failed to apply 010_bills.sql.' }" ^
    "Get-Content -Raw -Encoding UTF8 .\ad-platform\demo\db\011_ad_sources.sql | docker compose exec -T -e MYSQL_PWD ad-platform-db mysql -h 127.0.0.1 -u $db.MYSQL_USER $db.MYSQL_DATABASE;" ^
    "if ($LASTEXITCODE -ne 0) { throw 'Failed to apply 011_ad_sources.sql.' }" ^
    "Get-Content -Raw -Encoding UTF8 .\ad-platform\demo\db\012_tags.sql | docker compose exec -T -e MYSQL_PWD ad-platform-db mysql -h 127.0.0.1 -u $db.MYSQL_USER $db.MYSQL_DATABASE;" ^
    "if ($LASTEXITCODE -ne 0) { throw 'Failed to apply 012_tags.sql.' }" ^
    "Get-Content -Raw -Encoding UTF8 .\ad-platform\demo\db\013_review_version.sql | docker compose exec -T -e MYSQL_PWD ad-platform-db mysql -h 127.0.0.1 -u $db.MYSQL_USER $db.MYSQL_DATABASE;" ^
    "if ($LASTEXITCODE -ne 0) { throw 'Failed to apply 013_review_version.sql.' }" ^
    "$media = @(docker compose exec -T -e MYSQL_PWD ad-platform-db mysql -N -s -h 127.0.0.1 -u $db.MYSQL_USER $db.MYSQL_DATABASE -e 'SELECT username FROM platform_users WHERE username IN (''news'',''feed'')');" ^
    "if ($LASTEXITCODE) { throw 'Cannot check publisher accounts.' }" ^
    "$env:MYSQL_PWD = $null;" ^
    "$env:AD_DB_PASSWORD = $db.MYSQL_PASSWORD;" ^
    "$url = 'http://localhost:8081/advertiser/ads';" ^
    "Write-Host '[3/3] Checking the ad platform...';" ^
    "$code = curl.exe --noproxy '*' -s -o NUL -w '%%{http_code}' --max-time 5 $url;" ^
    "if ($code -eq '401') { Write-Host 'Login required. Already running:' $url; exit 0 }" ^
    "if ($code -ne '000') { throw ('Port 8081 returned HTTP ' + $code + '. Stop the previous application first.') }" ^
    "function Read-LoginPwd($name) {" ^
    "    $inputPwd = Read-Host ('Set a website password for ' + $name) -AsSecureString;" ^
    "    $secret = [pscredential]::new($name, $inputPwd).GetNetworkCredential().Password;" ^
    "    if ([string]::IsNullOrWhiteSpace($secret) -or [Text.Encoding]::UTF8.GetByteCount($secret) -gt 72) { throw 'Use a non-blank password of at most 72 UTF-8 bytes.' }" ^
    "    return $secret;" ^
    "};" ^
    "if ($count -eq '0') {" ^
    "    Write-Host 'First run. These three website passwords will persist across restarts.';" ^
    "    if (!$env:AD_INIT_ADMIN) { $env:AD_INIT_ADMIN = Read-LoginPwd 'admin' }" ^
    "    if (!$env:AD_INIT_FIRST) { $env:AD_INIT_FIRST = Read-LoginPwd 'merchant' }" ^
    "    if (!$env:AD_INIT_SECOND) { $env:AD_INIT_SECOND = Read-LoginPwd 'merchant-b' }" ^
    "    $env:AD_INIT_ENABLED = 'true';" ^
    "};" ^
    "foreach ($name in 'news','feed') {" ^
    "    if ($media -notcontains $name) {" ^
    "        $key = 'AD_INIT_' + $name.ToUpperInvariant();" ^
    "        if (![Environment]::GetEnvironmentVariable($key)) { [Environment]::SetEnvironmentVariable($key, (Read-LoginPwd $name), 'Process') }" ^
    "        $env:AD_INIT_ENABLED = 'true';" ^
    "    }" ^
    "};" ^
    "Write-Host 'When startup finishes, open' $url;" ^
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
