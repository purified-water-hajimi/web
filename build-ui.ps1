param([switch]$Offline)

$ErrorActionPreference = 'Stop'
$npm = if ($env:OS -eq 'Windows_NT') { 'npm.cmd' } else { 'npm' }
Push-Location (Join-Path $PSScriptRoot 'ad-platform/ui')
try {
    $hash = (Get-FileHash 'package-lock.json').Hash
    $stamp = 'node_modules/.ad-lock'
    if (!(Test-Path $stamp) -or (Get-Content $stamp -Raw).Trim() -ne $hash -or !(Test-Path 'node_modules/vite')) {
        $opts = @('ci', '--no-fund', '--no-audit')
        if ($Offline) { $opts += '--offline' }
        & $npm @opts
        if ($LASTEXITCODE) { throw 'UI install failed' }
        Set-Content -Path $stamp -Value $hash -Encoding ascii
    }
    & $npm run build
    if ($LASTEXITCODE) { throw 'UI build failed' }
} finally {
    Pop-Location
}
