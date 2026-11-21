$ErrorActionPreference = 'Stop'

$script:TextExtensions = @(
    '.java', '.properties', '.yml', '.yaml', '.json', '.xml', '.md', '.txt',
    '.ps1', '.psm1', '.sh', '.cmd', '.bat', '.ini', '.toml', '.conf', '.config',
    '.csv', '.tsv', '.sql', '.py', '.js', '.ts', '.cs', '.go', '.rb', '.php',
    '.kt', '.gradle', '.groovy', '.html', '.htm'
)

$script:SecretRules = @(
    [pscustomobject]@{
        Name = 'google-api-key'
        Pattern = '(?<![A-Za-z0-9_-])AIza[0-9A-Za-z_-]{35}(?![A-Za-z0-9_-])'
    },
    [pscustomobject]@{
        Name = 'private-key'
        Pattern = '-----BEGIN (?:[A-Z0-9 ]+ )?PRIVATE KEY-----|' +
            '-----BEGIN PGP ' + 'PRIVATE KEY BLOCK-----'
    },
    [pscustomobject]@{
        Name = 'bearer-token'
        Pattern = '(?i)\bBearer\s+([A-Za-z0-9._~+/-]{20,}={0,2})'
    },
    [pscustomobject]@{
        Name = 'authorization-value'
        Pattern = '(?i)\bAuthorization\s*[:=]\s*(?:(?:Bearer|Basic)\s+)?["'']?([A-Za-z0-9._~+/-]{12,}={0,2})'
    },
    [pscustomobject]@{
        Name = 'secret-assignment'
        Pattern = '(?i)\b(?:GOOGLE_API_KEY|GEMINI_API_KEY|API[_-]?KEY|CLIENT[_-]?SECRET|SECRET(?:[_-]?KEY)?|PASSWORD|PASSWD|ACCESS[_-]?TOKEN|AUTH(?:ORIZATION)?[_-]?TOKEN)\b\s*[:=]\s*["'']?([A-Za-z0-9._~+/-]{8,})'
    },
    [pscustomobject]@{
        Name = 'jwt'
        Pattern = '(?i)\beyJ[A-Za-z0-9_-]{10,}\.[A-Za-z0-9_-]{10,}\.[A-Za-z0-9_-]{10,}\b'
    }
)

function Test-SafePlaceholder {
    param([string]$Value)

    if ([string]::IsNullOrWhiteSpace($Value)) {
        return $true
    }

    return $Value.Trim() -match '(?i)^(?:<[^>]+>|\$\{[^}]+\}|\*{3,}|x{3,}|redacted|removed|placeholder|example|sample|dummy|change[-_ ]?me|your[-_ ].*|replace[-_ ]?me|not[-_ ]?set|\.\.\.)$'
}

function Find-SecretMatches {
    param([Parameter(Mandatory = $true)][string]$ScanRoot)

    $resolvedRoot = (Resolve-Path -LiteralPath $ScanRoot).Path
    $findings = New-Object 'System.Collections.Generic.List[object]'
    $files = Get-ChildItem -LiteralPath $resolvedRoot -Recurse -File -Force

    foreach ($file in $files) {
        $relativePath = $file.FullName.Substring($resolvedRoot.Length).TrimStart('\', '/')
        if ($relativePath -match '(^|[\\/])(?:target|build|out|bin|\.git)(?:[\\/]|$)') {
            continue
        }

        $extension = [System.IO.Path]::GetExtension($file.Name).ToLowerInvariant()
        $isEnvironmentFile = $file.Name -match '^\.env(?:\.|$)'
        $isTextExtension = $script:TextExtensions -contains $extension
        $isExtensionlessFile = [string]::IsNullOrEmpty($extension)
        $isKnownConfigFile = $file.Name -in @('.gitignore', '.dockerignore', '.editorconfig')
        if (-not ($isTextExtension -or $isExtensionlessFile -or $isEnvironmentFile -or $isKnownConfigFile)) {
            continue
        }

        try {
            $lines = [System.IO.File]::ReadAllLines($file.FullName)
        } catch {
            throw "Unable to scan text file: $relativePath"
        }

        for ($lineIndex = 0; $lineIndex -lt $lines.Length; $lineIndex++) {
            $line = $lines[$lineIndex]
            $isEnvironmentReference = $line -match '(?i)\b(?:System\.getenv|Environment\.GetEnvironmentVariable)\s*\(\s*["''](?:GOOGLE_API_KEY|GEMINI_API_KEY)["'']\s*\)'

            foreach ($rule in $script:SecretRules) {
                if ($rule.Name -eq 'secret-assignment' -and $isEnvironmentReference) {
                    continue
                }

                $matches = [System.Text.RegularExpressions.Regex]::Matches(
                    $line,
                    $rule.Pattern)
                foreach ($match in $matches) {
                    if ($rule.Name -eq 'private-key' -and $line -match '(?i)redacted|placeholder|<[^>]+>|\*{3,}') {
                        continue
                    }

                    $candidate = $match.Value
                    if ($match.Groups.Count -gt 1 -and $match.Groups[1].Success) {
                        $candidate = $match.Groups[1].Value
                    }
                    if (Test-SafePlaceholder $candidate) {
                        continue
                    }

                    [void]$findings.Add([pscustomobject]@{
                        Path = $relativePath
                        Line = $lineIndex + 1
                        Rule = $rule.Name
                    })
                }
            }
        }
    }

    return $findings.ToArray()
}

function Invoke-ScannerSelfTests {
    $testRoot = Join-Path ([System.IO.Path]::GetTempPath()) (
        'part1b-secret-scan-' + [guid]::NewGuid().ToString('N'))
    $dummyKey = 'AIza' + ('A' * 35)

    try {
        New-Item -ItemType Directory -Path $testRoot | Out-Null
        $unsafeFile = Join-Path $testRoot 'unsafe.java'
        [System.IO.File]::WriteAllText(
            $unsafeFile,
            ('String key = "' + $dummyKey + '";'))
        $unsafeFindings = @(Find-SecretMatches -ScanRoot $testRoot)
        if ($unsafeFindings.Count -eq 0) {
            throw 'Secret scanner self-test failed to reject a dummy API key.'
        }
        if (($unsafeFindings | ConvertTo-Json -Compress) -match [regex]::Escape($dummyKey)) {
            throw 'Secret scanner self-test found secret material in its diagnostics.'
        }

        Remove-Item -LiteralPath $unsafeFile -Force
        $safeFile = Join-Path $testRoot 'safe.java'
        $apiKeyName = 'GOOGLE_' + 'API_KEY'
        $safeText = 'String configuredValue = System.getenv("' + $apiKeyName + '");' +
            "`nAuthorization: Bearer <redacted>`n" +
            $apiKeyName + '=<your-api-key>'
        [System.IO.File]::WriteAllText(
            $safeFile,
            $safeText)
        $safeFindings = @(Find-SecretMatches -ScanRoot $testRoot)
        if ($safeFindings.Count -ne 0) {
            $details = @($safeFindings | ForEach-Object {
                '{0}:{1} [{2}]' -f $_.Path, $_.Line, $_.Rule
            }) -join ', '
            throw "Secret scanner self-test rejected a safe reference or placeholder: $details"
        }

        Write-Output 'Secret scanner self-tests passed.'
    } finally {
        if (Test-Path -LiteralPath $testRoot) {
            Remove-Item -LiteralPath $testRoot -Recurse -Force
        }
    }
}

$projectRoot = (Resolve-Path -LiteralPath (Join-Path $PSScriptRoot '..')).Path
Invoke-ScannerSelfTests
$projectFindings = @(Find-SecretMatches -ScanRoot $projectRoot)

if ($projectFindings.Count -gt 0) {
    foreach ($finding in $projectFindings) {
        Write-Output ("Secret-like value detected: {0}:{1} [{2}]" -f `
                $finding.Path, $finding.Line, $finding.Rule)
    }
    exit 1
}

Write-Output 'Secret scan passed; no secret-like values detected.'
exit 0
