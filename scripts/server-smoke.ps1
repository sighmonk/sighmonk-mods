param(
    [string]$Module = 'sighmonk-core',
    [int]$TimeoutSeconds = 480,
    [int]$RconPort = 25575,
    [int]$ServerPort = 25570,
    [switch]$SkipBuild,
    [switch]$NoStop,
    [string]$Assert = '',
    [switch]$PackServer,
    [string]$PackRoot = '',
    [string]$ServerDir = ''
)

# Headless server smoke: starts the module's runServer task (or, with
# -PackServer, copies the built jar into the pack's .agent\server\mods and uses
# the pack's agent-server.ps1), waits for "Done (", runs "sighmonk selfcheck"
# over RCON and asserts the one-line report before stopping the server.
#
#   .\scripts\server-smoke.ps1
#   .\scripts\server-smoke.ps1 -SkipBuild -NoStop
#   .\scripts\server-smoke.ps1 -PackServer

Set-StrictMode -Version Latest
$ErrorActionPreference = 'Stop'

$repo = Split-Path -Parent $PSScriptRoot
$moduleDir = Join-Path $repo $Module
if (-not (Test-Path -LiteralPath (Join-Path $moduleDir 'gradle.properties'))) {
    throw "Unknown module '$Module': $moduleDir has no gradle.properties."
}

function Read-ModProperty {
    param([Parameter(Mandatory)][string]$Path, [Parameter(Mandatory)][string]$Key)
    foreach ($line in @(Get-Content -LiteralPath $Path)) {
        $trimmed = $line.Trim()
        if ($trimmed -match ('^' + [regex]::Escape($Key) + '=(.*)$')) {
            return $Matches[1]
        }
    }
    return $null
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

function Read-LogText {
    param([Parameter(Mandatory)][string]$Path)
    if (-not (Test-Path -LiteralPath $Path)) { return '' }
    $stream = $null
    try {
        $stream = [IO.File]::Open($Path, [IO.FileMode]::Open, [IO.FileAccess]::Read, [IO.FileShare]::ReadWrite)
        $reader = New-Object IO.StreamReader($stream, [Text.Encoding]::UTF8)
        try { return $reader.ReadToEnd() } finally { $reader.Dispose() }
    } catch {
        return ''
    } finally {
        if ($stream) { $stream.Dispose() }
    }
}

function Find-MatchLine {
    param(
        [Parameter(Mandatory)][AllowEmptyString()][string]$Text,
        [Parameter(Mandatory)][int]$Baseline,
        [Parameter(Mandatory)][string]$Pattern
    )
    if ($Text.Length -le $Baseline) { return $null }
    $match = [regex]::Match($Text.Substring($Baseline), $Pattern)
    if (-not $match.Success) { return $null }
    $index = $Baseline + $match.Index
    $lineStart = $Text.LastIndexOf("`n", [Math]::Max(0, $index - 1)) + 1
    $lineEnd = $Text.IndexOf("`n", $index)
    if ($lineEnd -lt 0) { $lineEnd = $Text.Length }
    return $Text.Substring($lineStart, $lineEnd - $lineStart).Trim()
}

function Wait-ServerLog {
    param(
        [Parameter(Mandatory)][string]$LogPath,
        [Parameter(Mandatory)][string]$Pattern,
        [Parameter(Mandatory)][int]$BaselineLength,
        [Parameter(Mandatory)][int]$Timeout,
        [Parameter(Mandatory)][int]$ProcessId
    )
    $deadline = (Get-Date).AddSeconds($Timeout)
    $baseline = $BaselineLength
    while ($true) {
        $text = Read-LogText -Path $LogPath
        if ($text.Length -lt $baseline) { $baseline = 0 }
        $hit = Find-MatchLine -Text $text -Baseline $baseline -Pattern $Pattern
        if ($hit) { return [pscustomobject]@{ Status = 'matched'; Line = $hit } }
        if (-not (Get-Process -Id $ProcessId -ErrorAction SilentlyContinue)) {
            Start-Sleep -Milliseconds 300
            $text = Read-LogText -Path $LogPath
            if ($text.Length -lt $baseline) { $baseline = 0 }
            $hit = Find-MatchLine -Text $text -Baseline $baseline -Pattern $Pattern
            if ($hit) { return [pscustomobject]@{ Status = 'matched'; Line = $hit } }
            return [pscustomobject]@{ Status = 'exited' }
        }
        if ((Get-Date) -ge $deadline) {
            return [pscustomobject]@{ Status = 'timeout' }
        }
        Start-Sleep -Milliseconds 400
    }
}

function Read-Properties {
    param([Parameter(Mandatory)][string]$Path)
    $values = [ordered]@{}
    if (-not (Test-Path -LiteralPath $Path)) { return $values }
    foreach ($line in @(Get-Content -LiteralPath $Path)) {
        $trimmed = $line.Trim()
        if (-not $trimmed -or $trimmed.StartsWith('#')) { continue }
        $eq = $trimmed.IndexOf('=')
        if ($eq -lt 1) { continue }
        $values[$trimmed.Substring(0, $eq)] = $trimmed.Substring($eq + 1)
    }
    return $values
}

function Set-Properties {
    param([Parameter(Mandatory)][string]$Path, [Parameter(Mandatory)]$Updates)
    $lines = @()
    if (Test-Path -LiteralPath $Path) { $lines = @(Get-Content -LiteralPath $Path) }
    $out = New-Object System.Collections.ArrayList
    $seen = @{}
    foreach ($line in $lines) {
        $trimmed = $line.Trim()
        $eq = $trimmed.IndexOf('=')
        if ($trimmed -and -not $trimmed.StartsWith('#') -and $eq -gt 0) {
            $key = $trimmed.Substring(0, $eq)
            if ($Updates.Contains($key)) {
                [void]$out.Add("$key=$($Updates[$key])")
                $seen[$key] = $true
                continue
            }
        }
        [void]$out.Add($line)
    }
    foreach ($key in $Updates.Keys) {
        if (-not $seen.ContainsKey($key)) { [void]$out.Add("$key=$($Updates[$key])") }
    }
    [IO.File]::WriteAllText($Path, ((@($out) -join "`r`n") + "`r`n"), [Text.UTF8Encoding]::new($false))
}

function Send-RconPacket {
    param(
        [Parameter(Mandatory)][System.IO.Stream]$Stream,
        [Parameter(Mandatory)][int]$Id,
        [Parameter(Mandatory)][int]$Type,
        [Parameter(Mandatory)][AllowEmptyString()][string]$Body
    )
    $bodyBytes = [System.Text.Encoding]::UTF8.GetBytes($Body)
    $length = 4 + 4 + $bodyBytes.Length + 2
    $buffer = New-Object byte[] ($length + 4)
    [BitConverter]::GetBytes([int]$length).CopyTo($buffer, 0)
    [BitConverter]::GetBytes([int]$Id).CopyTo($buffer, 4)
    [BitConverter]::GetBytes([int]$Type).CopyTo($buffer, 8)
    $bodyBytes.CopyTo($buffer, 12)
    $Stream.Write($buffer, 0, $buffer.Length)
    $Stream.Flush()
}

function Read-Exact {
    param([Parameter(Mandatory)][System.IO.Stream]$Stream, [Parameter(Mandatory)][int]$Count)
    $buffer = New-Object byte[] $Count
    $offset = 0
    while ($offset -lt $Count) {
        $read = $Stream.Read($buffer, $offset, $Count - $offset)
        if ($read -le 0) { throw 'RCON connection closed by the server' }
        $offset += $read
    }
    return ,$buffer
}

function Read-RconPacket {
    param([Parameter(Mandatory)][System.IO.Stream]$Stream)
    $lengthBytes = Read-Exact -Stream $Stream -Count 4
    $length = [BitConverter]::ToInt32($lengthBytes, 0)
    if ($length -lt 10 -or $length -gt 1048576) { throw "invalid RCON packet length: $length" }
    $payload = Read-Exact -Stream $Stream -Count $length
    $id = [BitConverter]::ToInt32($payload, 0)
    $type = [BitConverter]::ToInt32($payload, 4)
    $textLength = $length - 10
    if ($textLength -lt 0) { $textLength = 0 }
    $body = [System.Text.Encoding]::UTF8.GetString($payload, 8, $textLength)
    return [pscustomobject]@{ Id = $id; Type = $type; Body = $body }
}

function Invoke-Rcon {
    param(
        [Parameter(Mandatory)][int]$Port,
        [Parameter(Mandatory)][string]$Password,
        [Parameter(Mandatory)][string]$Command,
        [int]$ReadTimeoutMs = 10000
    )
    $client = New-Object System.Net.Sockets.TcpClient
    $stream = $null
    try {
        $connect = $client.BeginConnect('127.0.0.1', $Port, $null, $null)
        if (-not $connect.AsyncWaitHandle.WaitOne(5000)) { throw "RCON connection to 127.0.0.1:$Port timed out" }
        $client.EndConnect($connect)
        $client.SendTimeout = 5000
        $client.ReceiveTimeout = $ReadTimeoutMs
        $stream = $client.GetStream()
        $stream.ReadTimeout = $ReadTimeoutMs

        $authId = 1
        Send-RconPacket -Stream $stream -Id $authId -Type 3 -Body $Password
        while ($true) {
            $reply = Read-RconPacket -Stream $stream
            if ($reply.Id -eq -1) { throw 'RCON authentication failed: wrong password' }
            if ($reply.Type -eq 2) {
                if ($reply.Id -ne $authId) { throw "unexpected RCON auth response id: $($reply.Id)" }
                break
            }
            if ($reply.Type -ne 0) { throw "unexpected RCON packet type during auth: $($reply.Type)" }
        }

        $commandId = 2
        Send-RconPacket -Stream $stream -Id $commandId -Type 2 -Body $Command
        $first = Read-RconPacket -Stream $stream
        if ($first.Id -ne $commandId) { throw "RCON response id mismatch: expected $commandId, got $($first.Id)" }
        $parts = New-Object System.Collections.ArrayList
        [void]$parts.Add($first.Body)
        $stream.ReadTimeout = 250
        while ($true) {
            try {
                $packet = Read-RconPacket -Stream $stream
            } catch [System.IO.IOException] {
                break
            }
            if ($packet.Id -ne $commandId) { throw "RCON response id mismatch: expected $commandId, got $($packet.Id)" }
            [void]$parts.Add($packet.Body)
        }
        return ($parts -join '')
    } finally {
        if ($stream) { $stream.Close() }
        $client.Close()
    }
}

function Assert-Selfcheck {
    param(
        [Parameter(Mandatory)][AllowEmptyString()][string]$Output,
        [Parameter(Mandatory)][string]$Version,
        [Parameter(Mandatory)][bool]$StrictPackData
    )
    $line = @($Output -split "`r?`n" | Where-Object { $_ -match 'sighmonk selfcheck' }) | Select-Object -First 1
    if (-not $line) {
        throw "no 'sighmonk selfcheck' line in the RCON response: $Output"
    }
    $line = $line.Trim()
    Write-Output "selfcheck: $line"
    $patterns = New-Object System.Collections.ArrayList
    [void]$patterns.Add([regex]::Escape("version=$Version"))
    if ($StrictPackData) {
        [void]$patterns.Add('(\s|^)skills=[1-9]\d*(\s|$)')
        [void]$patterns.Add('(\s|^)bosses=ok\([1-9]\d*\)(\s|$)')
        [void]$patterns.Add('(\s|^)quests=ok\([1-9]\d*\)(\s|$)')
    } else {
        [void]$patterns.Add('(\s|^)skills=\d+(\s|$)')
        [void]$patterns.Add('(\s|^)bosses=\S+(\s|$)')
        [void]$patterns.Add('(\s|^)quests=\S+(\s|$)')
    }
    [void]$patterns.Add('(\s|^)skill_ids=\S+(\s|$)')
    [void]$patterns.Add('(\s|^)result=ok(\s|$)')
    if ($Assert) { [void]$patterns.Add($Assert) }
    foreach ($pattern in $patterns) {
        if (-not [regex]::IsMatch($line, $pattern)) {
            throw "selfcheck line failed /$pattern/: $line"
        }
    }
}

$coreVersion = Read-ModProperty -Path (Join-Path $repo 'sighmonk-core\gradle.properties') -Key 'mod_version'
if (-not $coreVersion) { throw 'sighmonk-core/gradle.properties has no mod_version' }

if (-not $SkipBuild) {
    $javaHome = Resolve-Java25Home
    if ($javaHome) {
        $env:JAVA_HOME = $javaHome
    } else {
        Write-Host 'Warning: no Java 25 JVM found; Gradle may fail because CurseForgeGradle needs it.'
    }
    Write-Host "Building :${Module}..."
    & (Join-Path $repo 'gradlew.bat') ":${Module}:build" '--console=plain'
    if ($LASTEXITCODE -ne 0) { throw "Gradle build failed with exit code $LASTEXITCODE." }
}

$modId = Read-ModProperty -Path (Join-Path $moduleDir 'gradle.properties') -Key 'mod_id'
$libsDir = Join-Path $moduleDir 'build\libs'
$jar = Get-ChildItem -LiteralPath $libsDir -Filter "$modId-*.jar" -ErrorAction SilentlyContinue |
    Where-Object { $_.Name -notmatch '-(sources|javadoc)\.jar$' } |
    Sort-Object LastWriteTime -Descending |
    Select-Object -First 1
if (-not $jar) { throw "No built jar found under $libsDir. Run without -SkipBuild first." }

if ($PackServer) {
    if (-not $PackRoot) { $PackRoot = Join-Path (Split-Path -Parent $repo) 'sighmonk-modpack' }
    if (-not (Test-Path -LiteralPath $PackRoot -PathType Container)) { throw "Pack checkout not found: $PackRoot" }
    $agentServer = Join-Path $PackRoot 'scripts\agent-server.ps1'
    if (-not (Test-Path -LiteralPath $agentServer -PathType Leaf)) { throw "Pack script not found: $agentServer" }
    if (-not $ServerDir) { $ServerDir = Join-Path $PackRoot '.agent\server' }
    $mods = Join-Path $ServerDir 'mods'
    if (-not (Test-Path -LiteralPath $mods -PathType Container)) {
        throw "Pack agent server is not provisioned ($mods missing). Run .\scripts\agent-server.ps1 -Action provision in $PackRoot first."
    }
    Get-ChildItem -LiteralPath $mods -Filter "$modId-*.jar" -ErrorAction SilentlyContinue |
        ForEach-Object { Remove-Item -LiteralPath $_.FullName -Force }
    Copy-Item -LiteralPath $jar.FullName -Destination (Join-Path $mods $jar.Name) -Force
    Write-Output "Installed $($jar.Name) into $mods"
    $startArgs = @{ Action = 'start'; ServerDir = $ServerDir; TimeoutSeconds = $TimeoutSeconds }
    & $agentServer @startArgs
    if ($LASTEXITCODE -ne 0) { throw 'pack agent-server start failed' }
    $output = ''
    try {
        $output = (& $agentServer -Action 'command' -ServerDir $ServerDir -Command 'sighmonk selfcheck' 2>&1) -join "`n"
        if ($LASTEXITCODE -ne 0) { throw "pack agent-server command failed: $output" }
        Assert-Selfcheck -Output $output -Version $coreVersion -StrictPackData $true
        Write-Output 'PASS server smoke (pack server)'
    } finally {
        if (-not $NoStop) {
            & $agentServer -Action 'stop' -ServerDir $ServerDir | Out-Null
        }
    }
    exit 0
}

$runDir = Join-Path $moduleDir 'run'
if (-not (Test-Path -LiteralPath $runDir)) { New-Item -ItemType Directory -Force -Path $runDir | Out-Null }
$eulaPath = Join-Path $runDir 'eula.txt'
if (-not (Test-Path -LiteralPath $eulaPath) -or -not ((Get-Content -LiteralPath $eulaPath -Raw) -match '(?m)^\s*eula\s*=\s*true\s*$')) {
    [IO.File]::WriteAllText($eulaPath, "eula=true`n", [Text.UTF8Encoding]::new($false))
}
$propsPath = Join-Path $runDir 'server.properties'
$rconPassword = [Guid]::NewGuid().ToString('N')
$existing = Read-Properties -Path $propsPath
$updates = [ordered]@{
    'enable-rcon' = 'true'
    'rcon.port'   = "$RconPort"
    'rcon.password' = $rconPassword
    'online-mode' = 'false'
    'server-port' = "$ServerPort"
}
if (-not $existing.Contains('level-name')) { $updates['level-name'] = 'smoke' }
if (-not $existing.Contains('level-type')) { $updates['level-type'] = 'minecraft\:flat' }
if (-not $existing.Contains('spawn-protection')) { $updates['spawn-protection'] = '0' }
if (-not $existing.Contains('view-distance')) { $updates['view-distance'] = '4' }
if (-not $existing.Contains('simulation-distance')) { $updates['simulation-distance'] = '4' }
Set-Properties -Path $propsPath -Updates $updates

$javaHome = Resolve-Java25Home
if ($javaHome) {
    $env:JAVA_HOME = $javaHome
} else {
    Write-Host 'Warning: no Java 25 JVM found; Gradle may fail because CurseForgeGradle needs it.'
}
$logPath = Join-Path $runDir 'logs\latest.log'
$stdoutPath = Join-Path $runDir 'smoke-stdout.log'
$stderrPath = Join-Path $runDir 'smoke-stderr.log'
$baseline = (Read-LogText -Path $logPath).Length
$gradlew = Join-Path $repo 'gradlew.bat'
$argLine = '/d /s /c ""' + $gradlew + '" :' + $Module + ':runServer --console=plain"'
$process = Start-Process -FilePath $env:ComSpec -ArgumentList $argLine -WorkingDirectory $repo -PassThru -WindowStyle Hidden -RedirectStandardOutput $stdoutPath -RedirectStandardError $stderrPath
$exitCode = 0
try {
    $result = Wait-ServerLog -LogPath $logPath -Pattern 'Done \(' -BaselineLength $baseline -Timeout $TimeoutSeconds -ProcessId ([int]$process.Id)
    if ($result.Status -eq 'matched') {
        Write-Output "server ready: $($result.Line)"
    } elseif ($result.Status -eq 'exited') {
        Write-Output "FAIL server exited before 'Done (' appeared (log $logPath)"
        foreach ($line in @(Get-Content -LiteralPath $stderrPath -Tail 10 -ErrorAction SilentlyContinue)) { Write-Output "  stderr: $line" }
        $exitCode = 1
    } else {
        Write-Output "FAIL timed out after $TimeoutSeconds s waiting for 'Done (' (log $logPath)"
        $exitCode = 1
    }
    if ($exitCode -eq 0) {
        $output = Invoke-Rcon -Port $RconPort -Password $rconPassword -Command 'sighmonk selfcheck'
        Assert-Selfcheck -Output $output -Version $coreVersion -StrictPackData $false
        Write-Output 'PASS server smoke'
    }
} catch {
    Write-Output "FAIL $($_.Exception.Message)"
    $exitCode = 1
} finally {
    if (-not $NoStop) {
        try {
            Invoke-Rcon -Port $RconPort -Password $rconPassword -Command 'stop' -ReadTimeoutMs 5000 | Out-Null
        } catch {
            if ($_.Exception.Message -notmatch 'closed by the server') {
                Write-Output "note: RCON stop failed: $($_.Exception.Message)"
            }
        }
        if (-not $process.HasExited) { [void]$process.WaitForExit(60000) }
        if (-not $process.HasExited) {
            Stop-Process -Id $process.Id -Force -ErrorAction SilentlyContinue
            Write-Output "killed runServer process $($process.Id) after the stop timeout"
        }
    }
}
exit $exitCode
