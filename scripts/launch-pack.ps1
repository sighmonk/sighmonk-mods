param(
    [string]$Module = 'sighmonk-core',
    [string]$Instance = '',
    [string]$InstanceRoot = "$env:APPDATA\PrismLauncher\instances",
    [switch]$SkipBuild,
    [switch]$NoLaunch
)

# Builds one module, copies its jar into the agent Prism instance and launches
# that instance through the Prism 12 CLI. The instance comes from -Instance,
# FOURSWORN_AGENT_INSTANCE, or the default 'Foursworn Agent' instance.
#
#   .\scripts\launch-pack.ps1
#   .\scripts\launch-pack.ps1 -Module sighmonk-tokens
#   .\scripts\launch-pack.ps1 -Module sighmonk-core -SkipBuild -NoLaunch

Set-StrictMode -Version Latest
$ErrorActionPreference = 'Stop'

$repo = Split-Path -Parent $PSScriptRoot
$moduleDir = Join-Path $repo $Module
if (-not (Test-Path -LiteralPath (Join-Path $moduleDir 'gradle.properties'))) {
    throw "Unknown module '$Module': $moduleDir has no gradle.properties."
}

function Resolve-Java25Home {
    $candidates = New-Object System.Collections.ArrayList
    if ($env:JAVA_HOME) { [void]$candidates.Add($env:JAVA_HOME) }
    $javaCommand = Get-Command java.exe -ErrorAction SilentlyContinue
    if ($javaCommand -and $javaCommand.Source) {
        $bin = Split-Path -Parent $javaCommand.Source
        [void]$candidates.Add((Split-Path -Parent $bin))
    }
    foreach ($root in @(
            (Join-Path $env:ProgramFiles 'Eclipse Adoptium'),
            (Join-Path $env:ProgramFiles 'Java'),
            (Join-Path $env:LOCALAPPDATA 'Programs\Eclipse Adoptium'),
            (Join-Path $env:APPDATA 'PrismLauncher\java'))) {
        if (-not $root -or -not (Test-Path -LiteralPath $root)) { continue }
        foreach ($dir in @(Get-ChildItem -LiteralPath $root -Directory -ErrorAction SilentlyContinue |
                Where-Object { $_.Name -match '(jdk|jre|java)[-_.]?25\b|25\.' })) {
            [void]$candidates.Add($dir.FullName)
        }
    }
    foreach ($candidate in $candidates) {
        if (-not $candidate) { continue }
        $java = Join-Path $candidate 'bin\java.exe'
        if (-not (Test-Path -LiteralPath $java -PathType Leaf)) { continue }
        try {
            $firstLine = (& $java -version 2>&1 | Select-Object -First 1)
            if ("$firstLine" -match '"(\d+)' -and [int]$Matches[1] -ge 25) {
                return $candidate
            }
        } catch {
            continue
        }
    }
    return $null
}

function Resolve-InstancePath {
    $value = $Instance
    if (-not $value) { $value = $env:FOURSWORN_AGENT_INSTANCE }
    if (-not $value) { $value = 'Foursworn Agent' }
    if ([IO.Path]::IsPathRooted($value) -or $value.Contains('\') -or $value.Contains('/')) {
        return [IO.Path]::GetFullPath($value).TrimEnd('\', '/')
    }
    return (Join-Path $InstanceRoot $value)
}

function Resolve-PrismLauncher {
    $candidates = New-Object System.Collections.ArrayList
    if ($env:FOURSWORN_PRISM) { [void]$candidates.Add($env:FOURSWORN_PRISM) }
    foreach ($proc in @(Get-Process -Name 'prismlauncher' -ErrorAction SilentlyContinue)) {
        if ($proc.Path) { [void]$candidates.Add($proc.Path) }
    }
    [void]$candidates.Add('C:\PrismLauncher\prismlauncher.exe')
    if ($env:LOCALAPPDATA) {
        [void]$candidates.Add((Join-Path $env:LOCALAPPDATA 'Programs\PrismLauncher\prismlauncher.exe'))
        [void]$candidates.Add((Join-Path $env:LOCALAPPDATA 'PrismLauncher\prismlauncher.exe'))
    }
    if ($env:ProgramFiles) {
        [void]$candidates.Add((Join-Path $env:ProgramFiles 'PrismLauncher\prismlauncher.exe'))
    }
    if (${env:ProgramFiles(x86)}) {
        [void]$candidates.Add((Join-Path ${env:ProgramFiles(x86)} 'PrismLauncher\prismlauncher.exe'))
    }
    foreach ($candidate in $candidates) {
        if ($candidate -and (Test-Path -LiteralPath $candidate -PathType Leaf)) {
            return (Resolve-Path -LiteralPath $candidate).Path
        }
    }
    throw 'Prism Launcher not found. Set FOURSWORN_PRISM or install Prism Launcher in a standard location.'
}

$instancePath = Resolve-InstancePath
if (-not (Test-Path -LiteralPath $instancePath -PathType Container)) {
    throw "Instance not found at $instancePath. Run the pack's scripts\agent-game.ps1 -Action provision first."
}
$instanceId = Split-Path -Leaf $instancePath
$minecraftDir = Join-Path $instancePath 'minecraft'
$mods = Join-Path $minecraftDir 'mods'
if (-not (Test-Path -LiteralPath $mods -PathType Container)) {
    throw "The instance has no mods folder: $mods"
}

$props = @{}
foreach ($line in @(Get-Content -LiteralPath (Join-Path $moduleDir 'gradle.properties'))) {
    $trimmed = $line.Trim()
    if (-not $trimmed -or $trimmed.StartsWith('#')) { continue }
    $eq = $trimmed.IndexOf('=')
    if ($eq -gt 0) { $props[$trimmed.Substring(0, $eq)] = $trimmed.Substring($eq + 1) }
}
if (-not $props.ContainsKey('mod_id')) {
    throw "No mod_id in $moduleDir\gradle.properties."
}
$modId = $props['mod_id']

if (-not $SkipBuild) {
    $javaHome = Resolve-Java25Home
    if ($javaHome) {
        $env:JAVA_HOME = $javaHome
    } else {
        Write-Host 'Warning: no Java 25 JVM found; Gradle may fail because CurseForgeGradle needs it.'
    }
    Write-Host "Building :${Module}..."
    & (Join-Path $repo 'gradlew.bat') ":${Module}:build" '--console=plain'
    if ($LASTEXITCODE -ne 0) {
        throw "Gradle build failed with exit code $LASTEXITCODE."
    }
}

$libsDir = Join-Path $moduleDir 'build\libs'
$jar = Get-ChildItem -LiteralPath $libsDir -Filter "$modId-*.jar" -ErrorAction SilentlyContinue |
    Where-Object { $_.Name -notmatch '-(sources|javadoc)\.jar$' } |
    Sort-Object LastWriteTime -Descending |
    Select-Object -First 1
if (-not $jar) {
    throw "No built jar found under $libsDir. Run without -SkipBuild first."
}

Get-ChildItem -LiteralPath $mods -Filter "$modId-*.jar" -ErrorAction SilentlyContinue | ForEach-Object {
    Remove-Item -LiteralPath $_.FullName -Force
}
$installed = Join-Path $mods $jar.Name
Copy-Item -LiteralPath $jar.FullName -Destination $installed -Force
Write-Host "Built:   $($jar.FullName)"
Write-Host "Install: $installed"

if (-not $NoLaunch) {
    $prism = Resolve-PrismLauncher
    $arguments = '-l "' + $instanceId + '"'
    Start-Process -FilePath $prism -ArgumentList $arguments | Out-Null
    Write-Host "Launching Prism instance '$instanceId'..."
} else {
    Write-Host 'NoLaunch set; the instance was updated but not started.'
}
