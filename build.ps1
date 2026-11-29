param(
    [switch]$Deploy
)

$srcDir = $PSScriptRoot
$outDir = Join-Path $srcDir "build"
$distDir = Join-Path $srcDir "dist"
$libsDir = "E:\red-network\red-lobby-01\libraries"
$distJar = Join-Path $distDir "RedHolograms.jar"
$targets = @(
    "E:\red-network\red-lobby-01\plugins\RedHolograms.jar",
    "E:\red-network\red-lobby-02\plugins\RedHolograms.jar"
)

if (Test-Path $outDir) { Remove-Item $outDir -Recurse -Force }
New-Item -ItemType Directory -Path $outDir | Out-Null
if (-not (Test-Path $distDir)) { New-Item -ItemType Directory -Path $distDir | Out-Null }

$classpath = (Get-ChildItem -Path $libsDir -Recurse -Filter "*.jar" | ForEach-Object { $_.FullName }) -join ";"
$javaFiles = @(Get-ChildItem -Path (Join-Path $srcDir "java") -Recurse -Filter "*.java" | ForEach-Object { $_.FullName })

javac --release 21 -encoding UTF-8 -cp $classpath -d $outDir @javaFiles
if ($LASTEXITCODE -ne 0) { exit $LASTEXITCODE }

Copy-Item (Join-Path $srcDir "resources\plugin.yml") (Join-Path $outDir "plugin.yml") -Force
Copy-Item (Join-Path $srcDir "resources\config.yml") (Join-Path $outDir "config.yml") -Force

Add-Type -AssemblyName System.IO.Compression
Add-Type -AssemblyName System.IO.Compression.FileSystem

if (Test-Path $distJar) { Remove-Item $distJar -Force }

$zip = [System.IO.Compression.ZipFile]::Open($distJar, [System.IO.Compression.ZipArchiveMode]::Create)
try {
    $baseLen = $outDir.Length + 1
    Get-ChildItem -Path $outDir -Recurse -File | ForEach-Object {
        $entryName = $_.FullName.Substring($baseLen).Replace('\', '/')
        [System.IO.Compression.ZipFileExtensions]::CreateEntryFromFile($zip, $_.FullName, $entryName) | Out-Null
    }
} finally {
    $zip.Dispose()
}

Write-Host "RedHolograms compilado com sucesso em: $distJar"

if ($Deploy) {
    foreach ($target in $targets) {
        $destDir = Split-Path $target -Parent
        if (-not (Test-Path $destDir)) { New-Item -ItemType Directory -Path $destDir -Force | Out-Null }
        Copy-Item $distJar $target -Force
    }
    Write-Host "Instalado nos servidores:"
    $targets | ForEach-Object { Write-Host " - $_" }
} else {
    Write-Host "Use -Deploy para instalar nos lobbies."
}
