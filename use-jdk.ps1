if ($env:OS -ne 'Windows_NT') { return }

$pom = [xml](Get-Content -Raw -Encoding UTF8 (Join-Path $PSScriptRoot 'ad-platform/demo/pom.xml'))
$target = [int]$pom.project.properties.'java.version'
$root = Join-Path $env:ProgramFiles 'Eclipse Adoptium'
$paths = @(
    "$env:JAVA_HOME\bin\javac.exe"
    (Get-Command javac.exe -ErrorAction SilentlyContinue).Source
    "$root\jdk-$target.*\bin\javac.exe"
)
foreach ($path in $paths) {
    if (!$path) { continue }
    $jdk = Get-Item -Path $path -ErrorAction SilentlyContinue |
        Where-Object { $_.VersionInfo.ProductMajorPart -eq $target } |
        Sort-Object { [version]$_.VersionInfo.ProductVersion } -Descending |
        Select-Object -First 1
    if ($jdk) { break }
}
if (!$jdk) { throw "Install JDK $target and set JAVA_HOME to its directory." }

$env:JAVA_HOME = $jdk.Directory.Parent.FullName
$bin = $jdk.Directory.FullName
if (($env:Path -split ';', 2)[0] -ne $bin) { $env:Path = "$bin;$env:Path" }
Write-Host "Using JDK $target for this process."
