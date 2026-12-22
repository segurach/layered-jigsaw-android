param(
    [Parameter(Mandatory = $true)][string]$Master,
    [Parameter(Mandatory = $true)][string]$NoFront,
    [Parameter(Mandatory = $true)][string]$BackOnly,
    [Parameter(Mandatory = $true)][string]$OutputDir,
    [Parameter(Mandatory = $true)][string]$Prefix,
    [int]$TargetWidth = 768,
    [double]$Threshold = 28.0,
    [double]$Feather = 18.0,
    [int]$MinRegionPx = 120
)

$ErrorActionPreference = "Stop"
$scriptDir = Split-Path -Parent $MyInvocation.MyCommand.Path
$tempDir = Join-Path $OutputDir "_tmp_extract"
New-Item -ItemType Directory -Force -Path $OutputDir, $tempDir | Out-Null

Write-Host "Running JDK 25 layer extractor..."
java "$scriptDir\ExtractLayers.java" $Master $NoFront $BackOnly $tempDir $Prefix $Threshold $Feather $MinRegionPx
if ($LASTEXITCODE -ne 0) { exit $LASTEXITCODE }

Write-Host "Converting extracted PNG layers to optimized WebP (width=${TargetWidth}px)..."
$scaleFilter = "scale=${TargetWidth}:-2:flags=lanczos"
ffmpeg -y -v error -i "$tempDir\${Prefix}_back.png" -vf $scaleFilter -c:v libwebp -quality 90 "$OutputDir\${Prefix}_back.webp"
ffmpeg -y -v error -i "$tempDir\${Prefix}_middle.png" -vf $scaleFilter -c:v libwebp -quality 92 -pix_fmt yuva420p "$OutputDir\${Prefix}_middle.webp"
ffmpeg -y -v error -i "$tempDir\${Prefix}_front.png" -vf $scaleFilter -c:v libwebp -quality 92 -pix_fmt yuva420p "$OutputDir\${Prefix}_front.webp"
Copy-Item "$tempDir\${Prefix}_preview_composite.png" "$OutputDir\${Prefix}_preview_composite.png" -Force

Remove-Item -Recurse -Force $tempDir

Write-Host "Exported WebP layers:"
Get-ChildItem $OutputDir -Filter "${Prefix}_*.webp" | Select-Object Name, @{N='KB';E={[math]::Round($_.Length/1KB, 1)}} | Format-Table -AutoSize
