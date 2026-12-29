$ErrorActionPreference = 'Stop'
Push-Location (Split-Path $PSScriptRoot)
try {
    $OutputEncoding = [Text.UTF8Encoding]::new($false)
    $mysql = 'export MYSQL_PWD="$MYSQL_PASSWORD"; mysql -N -s --default-character-set=utf8mb4 -u "$MYSQL_USER" "$MYSQL_DATABASE"'
    $query = "SELECT COUNT(DISTINCT member_id) FROM platform_users WHERE username IN ('news','feed','merchant','merchant-b');"
    $count = $query | docker compose exec -T ad-platform-db sh -c $mysql
    if ($LASTEXITCODE -ne 0 -or $count -ne 4) {
        throw 'Start start-ad.cmd and finish platform account setup first.'
    }
    Get-Content -Raw -Encoding UTF8 ./demo/preview.sql | docker compose exec -T ad-platform-db sh -c $mysql
    if ($LASTEXITCODE -ne 0) { throw 'Demo import failed. Check your platform schema.' }
    Write-Host 'Demo import complete. Start the shop on port 8082 to serve images.'
} finally {
    Pop-Location
}
