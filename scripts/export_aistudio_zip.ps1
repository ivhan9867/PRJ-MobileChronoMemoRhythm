param(
    [string]$SourceDir = (Join-Path $PSScriptRoot "..\Source Code"),
    [string]$OutputZip = (Join-Path $PSScriptRoot "..\ChronoMemo_AIStudio_Ready_v2.zip"),
    [switch]$IncludeEnv
)

$ErrorActionPreference = "Stop"

$resolvedSource = (Resolve-Path $SourceDir).Path
$resolvedOutput = [System.IO.Path]::GetFullPath($OutputZip)

if (Test-Path $resolvedOutput) {
    Remove-Item $resolvedOutput -Force
}

$excludedDirs = @(
    ".gradle",
    ".idea",
    ".aistudio",
    ".git",
    "build",
    "app\build",
    "public\assets\aistudio"
)

$excludedFiles = @(
    "local.properties",
    ".DS_Store"
)
if (-not $IncludeEnv) {
    $excludedFiles += ".env"
}

Write-Host "Memaketkan proyek ChronoMemo dari: $resolvedSource" -ForegroundColor Cyan
Write-Host "Target ZIP: $resolvedOutput" -ForegroundColor Cyan

Add-Type -AssemblyName System.IO.Compression
Add-Type -AssemblyName System.IO.Compression.FileSystem

$zip = [System.IO.Compression.ZipFile]::Open($resolvedOutput, [System.IO.Compression.ZipArchiveMode]::Create)
$addedCount = 0

try {
    $allFiles = Get-ChildItem -Path $resolvedSource -Recurse -File -Force
    foreach ($file in $allFiles) {
        $relPath = $file.FullName.Substring($resolvedSource.Length).TrimStart('\', '/')
        $relNorm = $relPath -replace '/', '\'

        $skip = $false
        foreach ($dir in $excludedDirs) {
            if ($relNorm -eq $dir -or $relNorm.StartsWith("$dir\")) {
                $skip = $true
                break
            }
        }
        if ($skip) { continue }

        $fileName = [System.IO.Path]::GetFileName($relNorm)
        if ($excludedFiles -contains $fileName -or $excludedFiles -contains $relNorm) {
            continue
        }
        if ($fileName.EndsWith(".hprof") -or $fileName.EndsWith(".iml")) {
            continue
        }

        $entryName = $relNorm -replace '\\', '/'
        [System.IO.Compression.ZipFileExtensions]::CreateEntryFromFile(
            $zip,
            $file.FullName,
            $entryName,
            [System.IO.Compression.CompressionLevel]::Optimal
        ) | Out-Null
        $addedCount++
    }
} finally {
    $zip.Dispose()
}

$sizeMb = [Math]::Round((Get-Item $resolvedOutput).Length / 1MB, 2)
Write-Host "Selesai! $addedCount file dikemas ke $resolvedOutput ($sizeMb MB)." -ForegroundColor Green
if (-not (Test-Path (Join-Path $resolvedSource "app\google-services.json"))) {
    Write-Warning "Catatan: Source Code\app\google-services.json belum dipasang. Pasang google-services.json proyek Firebase baru (com.chronomemo.app) lalu jalankan ulang script ini sebelum uji di AI Studio."
}
