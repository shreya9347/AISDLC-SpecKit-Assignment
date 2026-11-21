$ErrorActionPreference = 'Stop'
Set-StrictMode -Version Latest

$projectDirectory = Split-Path -Parent $PSScriptRoot
$mavenWrapper = Join-Path $projectDirectory 'mvnw.cmd'
$evidenceRoot = Join-Path $projectDirectory 'evidence'
$runId = Get-Date -Format 'yyyyMMdd-HHmmss'
$startedAt = (Get-Date).ToString('o')
$runDirectory = Join-Path $evidenceRoot (Join-Path 'harness-runs' $runId)
$surefireSource = Join-Path $projectDirectory 'target\surefire-reports'
$checkstyleReport = Join-Path $projectDirectory 'target\checkstyle-result.xml'
$spotbugsReport = Join-Path $projectDirectory 'target\spotbugs\spotbugsXml.xml'

New-Item -ItemType Directory -Path $runDirectory -Force | Out-Null
$gates = New-Object 'System.Collections.Generic.List[object]'
$artifactWarnings = New-Object 'System.Collections.Generic.List[string]'

function Invoke-MavenGate {
    param(
        [Parameter(Mandatory = $true)][string]$Name,
        [Parameter(Mandatory = $true)][string[]]$Arguments
    )

    $stdoutPath = Join-Path $runDirectory ($Name + '.stdout.log')
    $stderrPath = Join-Path $runDirectory ($Name + '.stderr.log')
    $commandText = '.\mvnw.cmd ' + ($Arguments -join ' ')
    Write-Output ("`n=== {0}: {1} ===" -f $Name, $commandText)
    $cmdArguments = '/d /c ""' + $mavenWrapper + '" ' + ($Arguments -join ' ') + '"'
    try {
        $process = Start-Process -FilePath $env:ComSpec `
            -ArgumentList $cmdArguments `
            -WorkingDirectory $projectDirectory `
            -RedirectStandardOutput $stdoutPath `
            -RedirectStandardError $stderrPath `
            -Wait -PassThru -NoNewWindow
        $exitCode = $process.ExitCode
    }
    catch {
        $_ | Out-String | Set-Content -LiteralPath $stderrPath -Encoding UTF8
        $exitCode = 1
        Write-Output ("Harness could not run {0}: {1}" -f $Name, $_.Exception.Message)
    }

    foreach ($path in @($stdoutPath, $stderrPath)) {
        if (Test-Path -LiteralPath $path) {
            Get-Content -LiteralPath $path | ForEach-Object { Write-Output $_ }
        }
    }

    $status = if ($exitCode -eq 0) { 'PASS' } else { 'FAIL' }
    $gate = [PSCustomObject]@{
        name = $Name
        command = $commandText
        status = $status
        exitCode = $exitCode
        stdoutLog = (Split-Path -Leaf $stdoutPath)
        stderrLog = (Split-Path -Leaf $stderrPath)
    }
    $gates.Add($gate)
    Write-Output ("=== {0}: {1} (exit {2}) ===" -f $Name, $status, $exitCode)
}

function Copy-Report {
    param(
        [Parameter(Mandatory = $true)][string]$Source,
        [Parameter(Mandatory = $true)][string]$Destination,
        [Parameter(Mandatory = $true)][string]$Description
    )

    if (Test-Path -LiteralPath $Source -PathType Leaf) {
        Copy-Item -LiteralPath $Source -Destination $Destination -Force
    }
    else {
        $artifactWarnings.Add("$Description was not generated at $Source")
    }
}

Invoke-MavenGate -Name 'checkstyle' -Arguments @(
    '-B', '-ntp', 'checkstyle:checkstyle', 'checkstyle:check'
)
Invoke-MavenGate -Name 'spotbugs-findsecbugs' -Arguments @(
    '-B', '-ntp', 'compile', 'spotbugs:check'
)
Invoke-MavenGate -Name 'surefire-tests' -Arguments @(
    '-B', '-ntp', 'test'
)

Copy-Report -Source $checkstyleReport `
    -Destination (Join-Path $runDirectory 'checkstyle-result.xml') `
    -Description 'Checkstyle XML report'
Copy-Report -Source $spotbugsReport `
    -Destination (Join-Path $runDirectory 'spotbugs.xml') `
    -Description 'SpotBugs/FindSecBugs XML report'

if (Test-Path -LiteralPath $surefireSource -PathType Container) {
    $surefireDestination = Join-Path $runDirectory 'surefire-reports'
    New-Item -ItemType Directory -Path $surefireDestination -Force | Out-Null
    $surefireFiles = @(Get-ChildItem -LiteralPath $surefireSource -File)
    if ($surefireFiles.Count -gt 0) {
        $surefireFiles | Copy-Item -Destination $surefireDestination -Force
    }
    else {
        $artifactWarnings.Add("Surefire report directory is empty: $surefireSource")
    }
}
else {
    $artifactWarnings.Add("Surefire reports were not generated at $surefireSource")
}

$failedGates = @($gates | Where-Object { $_.status -ne 'PASS' }).Count
$overallStatus = if ($failedGates -eq 0 -and $artifactWarnings.Count -eq 0) {
    'PASS'
}
else {
    'FAIL'
}
$summary = [PSCustomObject]@{
    runId = $runId
    startedAt = $startedAt
    completedAt = (Get-Date).ToString('o')
    projectDirectory = $projectDirectory
    overallStatus = $overallStatus
    gates = $gates.ToArray()
    artifactWarnings = $artifactWarnings.ToArray()
}
$summary | ConvertTo-Json -Depth 6 | Set-Content `
    -LiteralPath (Join-Path $runDirectory 'harness-summary.json') -Encoding UTF8

$summaryLines = @(
    "Harness run: $runId"
    "Overall: $overallStatus"
    ''
)
foreach ($gate in $gates) {
    $summaryLines += ("{0}: {1} (exit {2}) - {3}" -f $gate.name, $gate.status, $gate.exitCode, $gate.command)
}
if ($artifactWarnings.Count -gt 0) {
    $summaryLines += ''
    $summaryLines += 'Evidence warnings:'
    foreach ($warning in $artifactWarnings) {
        $summaryLines += "- $warning"
    }
}
$summaryLines | Set-Content -LiteralPath (Join-Path $runDirectory 'harness-summary.txt') -Encoding UTF8

Write-Output "`n=== Harness summary: $overallStatus ==="
foreach ($gate in $gates) {
    Write-Output ("{0}: {1}" -f $gate.name, $gate.status)
}
Write-Output ("Evidence: {0}" -f $runDirectory)
if ($artifactWarnings.Count -gt 0) {
    Write-Output 'Evidence warnings:'
    foreach ($warning in $artifactWarnings) {
        Write-Output ("- {0}" -f $warning)
    }
}

if ($overallStatus -ne 'PASS') {
    exit 1
}
exit 0
