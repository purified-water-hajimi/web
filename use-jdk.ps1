if ($env:OS -ne 'Windows_NT') { return }

$pom = [xml](Get-Content -Raw -Encoding UTF8 (Join-Path $PSScriptRoot 'ad-platform/demo/pom.xml'))
$target = [int]$pom.project.properties.'java.version'
$javac = Get-Item "$env:JAVA_HOME\bin\javac.exe" -ErrorAction SilentlyContinue
if ($javac -and $javac.VersionInfo.ProductMajorPart -ge $target) { return }

$root = Join-Path $env:ProgramFiles 'Eclipse Adoptium'
$jdk = Get-ChildItem -Path "$root\jdk-$target.*\bin\javac.exe" -ErrorAction SilentlyContinue |
    Sort-Object { [version]$_.VersionInfo.ProductVersion } -Descending |
    Select-Object -First 1
if ($jdk) {
    $env:JAVA_HOME = $jdk.Directory.Parent.FullName
    $env:Path = "$env:JAVA_HOME\bin;$env:Path"
    Write-Host "Using JDK $target for this process."
}
