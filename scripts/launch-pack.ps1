param(
    [string]$Instance = 'Sighmonk Modpack 1.21.1',
    [string]$InstanceRoot = "$env:APPDATA\PrismLauncher\instances",
    [string]$World = '',
    [switch]$SkipBuild,
    [switch]$ShowLauncher,
    [switch]$NoLaunch
)

Set-StrictMode -Version Latest
$ErrorActionPreference = 'Stop'

$repo = Split-Path -Parent $PSScriptRoot
$module = 'sighmonk-summons'

$prismCandidates = @(
    "$env:LOCALAPPDATA\Programs\PrismLauncher\prismlauncher.exe",
    "$env:ProgramFiles\PrismLauncher\prismlauncher.exe",
    "${env:ProgramFiles(x86)}\PrismLauncher\prismlauncher.exe",
    "$env:LOCALAPPDATA\PrismLauncher\prismlauncher.exe"
)
$prism = $prismCandidates | Where-Object { Test-Path $_ } | Select-Object -First 1
if (-not $prism) {
    throw 'Prism Launcher not found. Install Prism Launcher or launch the instance manually.'
}

$instancePath = Join-Path (Join-Path $InstanceRoot $Instance) 'minecraft'
if (-not (Test-Path $instancePath)) {
    throw "Instance '$Instance' not found at $instancePath."
}
$mods = Join-Path $instancePath 'mods'
if (-not (Test-Path $mods)) {
    throw "The instance has no mods folder: $mods"
}

if (-not $SkipBuild) {
    Write-Host "Building :$module..."
    & (Join-Path $repo 'gradlew.bat') ":$module:build" '--console=plain'
    if ($LASTEXITCODE -ne 0) {
        throw "Gradle build failed with exit code $LASTEXITCODE."
    }
}

$jar = Get-ChildItem (Join-Path $repo "$module\build\libs") -Filter '*.jar' |
    Where-Object { $_.Name -notmatch '-(sources|javadoc)\.jar$' } |
    Sort-Object LastWriteTime -Descending |
    Select-Object -First 1
if (-not $jar) {
    throw "No built jar found under $module\build\libs. Run the build without -SkipBuild first."
}

$installed = Join-Path $mods $jar.Name
Get-ChildItem $mods -Filter 'sighmonk_summons-*.jar' -ErrorAction SilentlyContinue | Remove-Item -Force
Copy-Item $jar.FullName $installed -Force

$disabled = 0
Get-ChildItem $mods -Filter 'summon_guard-*.jar' -ErrorAction SilentlyContinue | ForEach-Object {
    $target = "$($_.FullName).disabled"
    if (Test-Path $target) {
        Remove-Item $target -Force
    }
    Rename-Item $_.FullName $target
    $disabled++
    Write-Host "Disabled $($_.Name): it overrides summon targets every tick."
}

Write-Host "Built:   $($jar.FullName)"
Write-Host "Install: $installed"
if ($disabled -eq 0 -and -not (Get-ChildItem $mods -Filter 'summon_guard-*.jar.disabled' -ErrorAction SilentlyContinue)) {
    Write-Host 'Warning: Summon Guard is not present in this instance; nothing to disable.'
}

if (-not $NoLaunch) {
    $arguments = "--launch `"$Instance`""
    if ($World) {
        $arguments += " --world `"$World`""
    }
    if ($ShowLauncher) {
        $arguments += ' --show-window'
    }
    Start-Process -FilePath $prism -ArgumentList $arguments
    Write-Host "Launching Prism instance '$Instance'..."
} else {
    Write-Host 'NoLaunch set; the instance was updated but not started.'
}
