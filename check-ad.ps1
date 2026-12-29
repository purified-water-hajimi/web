param([switch]$Offline, [switch]$Browser, [switch]$Load)

$ErrorActionPreference = 'Stop'
if ($Load) {
    $Browser = $true
    $jm = $env:JMETER_HOME
    if (!$jm) { $jm = Join-Path $env:TEMP 'web-ad-jmeter-563/apache-jmeter-5.6.3' }
    if (!(Test-Path (Join-Path $jm 'bin/ApacheJMeter.jar'))) { throw 'Set JMETER_HOME to Apache JMeter 5.6.3' }
}
& (Join-Path $PSScriptRoot 'use-jdk.ps1')
$app = Join-Path $PSScriptRoot 'ad-platform/demo'
$src = Join-Path $app 'src/main'
$pkg = Join-Path $src 'java/com/example/adplatform'
$sql = Join-Path $app 'db'

function Test-AdLayers {
    $blocked = @{
        controller = 'entity|repository'
        service    = 'controller'
        repository = 'controller|service|dto'
        entity     = 'controller|service|dto|repository'
        dto        = 'controller|service|entity|repository'
        domain     = 'controller|service|dto|entity|repository'
    }
    foreach ($layer in $blocked.Keys) {
        $pattern = '^\s*import\s+(static\s+)?com\.example\.adplatform\.(' + $blocked[$layer] + ')\.'
        $files = Get-ChildItem (Join-Path $pkg $layer) -Recurse -File -Filter '*.java'
        $bad = $files | Select-String -Pattern $pattern -Encoding UTF8
        if ($bad) { throw "Invalid layer import: $($bad[0])" }
    }
}

Write-Host '[1/3] Checking Git, Java imports and JavaScript'
git -C $PSScriptRoot diff --check HEAD
if ($LASTEXITCODE -ne 0) { throw 'Git diff check failed' }
if (git -C $PSScriptRoot ls-files -- .env) { throw '.env must not be tracked' }
Test-AdLayers
foreach ($js in Get-ChildItem (Join-Path $PSScriptRoot 'ad-platform/ui/src') -File -Recurse -Filter '*.js') {
    node --check $js.FullName
    if ($LASTEXITCODE -ne 0) { throw "Invalid JavaScript: $($js.Name)" }
}

& (Join-Path $PSScriptRoot 'build-ui.ps1') -Offline:$Offline
Write-Host '[2/3] Starting an isolated MySQL database'
$saved = @{}
foreach ($key in 'MYSQL_PASSWORD','AD_DB_PASSWORD','SPRING_DATASOURCE_URL','SPRING_DATASOURCE_USERNAME','SPRING_DATASOURCE_PASSWORD') {
    $saved[$key] = [Environment]::GetEnvironmentVariable($key)
}
$id = $null
try {
    $env:MYSQL_PASSWORD = [guid]::NewGuid().ToString('N')
    $id = docker run -d --rm --publish 127.0.0.1::3306 `
        --mount "type=bind,source=$sql,target=/docker-entrypoint-initdb.d,readonly" `
        --env MYSQL_RANDOM_ROOT_PASSWORD=yes --env MYSQL_DATABASE=ad_checks `
        --env MYSQL_USER=ad_test --env MYSQL_PASSWORD `
        --health-cmd 'mysqladmin ping --protocol=tcp -h127.0.0.1 --silent' `
        --health-interval 2s --health-timeout 3s --health-retries 60 mysql:8.4
    if ($LASTEXITCODE -ne 0 -or $id -notmatch '^[a-f0-9]{64}$') { throw 'Cannot start test MySQL' }
    $deadline = (Get-Date).AddMinutes(2)
    do {
        $health = docker inspect --format '{{.State.Health.Status}}' $id
        if ($LASTEXITCODE -ne 0) { throw 'Test database exited during initialization' }
        if ($health -eq 'healthy') { break }
        Start-Sleep -Seconds 2
    } while ((Get-Date) -lt $deadline)
    if ($health -ne 'healthy') { throw 'MySQL failed to become ready in 120 seconds' }
    $addr = docker port $id 3306/tcp
    if ($LASTEXITCODE -ne 0 -or $addr -notmatch '^127\.0\.0\.1:\d+$') { throw 'Invalid test port' }
    $env:SPRING_DATASOURCE_URL = "jdbc:mysql://$addr/ad_checks"
    $env:SPRING_DATASOURCE_USERNAME = 'ad_test'
    $env:AD_DB_PASSWORD = $env:MYSQL_PASSWORD
    $env:SPRING_DATASOURCE_PASSWORD = $env:MYSQL_PASSWORD

    Write-Host "[3/3] Running Maven tests on $addr/ad_checks"
    $opts = @('-B', '-ntp', '-f', (Join-Path $app 'pom.xml'), '-DfailIfNoTests=true')
    if ($Offline) { $opts += '-o' }
    mvn @opts test
    if ($LASTEXITCODE -ne 0) { throw 'Maven tests failed' }
    if ($Browser) {
        Push-Location (Join-Path $PSScriptRoot 'ad-platform/ui')
        try {
            $npm = if ($env:OS -eq 'Windows_NT') { 'npm.cmd' } else { 'npm' }
            $oldDb = $env:REVIEW_DB
            $oldJm = $env:REVIEW_JM
            $env:REVIEW_DB = $id
            $env:REVIEW_JM = if ($Load) { $jm } else { $null }
            & $npm test
            if ($LASTEXITCODE) { throw 'Browser tests failed' }
        } finally {
            $env:REVIEW_DB = $oldDb
            $env:REVIEW_JM = $oldJm
            Pop-Location
        }
    }
} finally {
    foreach ($key in $saved.Keys) {
        [Environment]::SetEnvironmentVariable($key, $saved[$key], 'Process')
    }
    if ($id -match '^[a-f0-9]{64}$') {
        docker stop $id | Out-Null
        if ($LASTEXITCODE -ne 0) { Write-Warning "Check temporary container $id" }
    }
}
Write-Host 'Ad platform checks passed'
