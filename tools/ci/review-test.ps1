# Exercise -Branch in a disposable repository with a different checkout.
$ErrorActionPreference = 'Stop'
$root = Join-Path ([System.IO.Path]::GetTempPath()) ("mcfriend-review-" + [guid]::NewGuid())
$source = Join-Path $PSScriptRoot '../..'
function Invoke-ReviewGit {
    & git -C $root -c commit.gpgSign=false @args
    if ($LASTEXITCODE -ne 0) { throw "Git command failed: $args" }
}
New-Item -ItemType Directory -Path $root | Out-Null
try {
    foreach ($dir in 'tools', 'common') {
        New-Item -ItemType Directory -Path (Join-Path $root $dir) | Out-Null
    }
    foreach ($file in 'targets.json', 'tools/review.ps1', 'tools/affected-targets.ps1') {
        Copy-Item (Join-Path $source $file) (Join-Path $root $file)
    }
    Invoke-ReviewGit init -q
    $sample = Join-Path $root 'common/Example.java'
    Set-Content -Path $sample -Value 'class Example {}' -Encoding Ascii
    Invoke-ReviewGit add .
    Invoke-ReviewGit -c user.email=test@example.invalid -c user.name=Test commit -qm base
    $base = Invoke-ReviewGit rev-parse HEAD
    Set-Content -Path $sample -Value 'import net.fabricmc.api.EnvType;' -Encoding Ascii
    Invoke-ReviewGit add .
    Invoke-ReviewGit -c user.email=test@example.invalid -c user.name=Test commit -qm change
    Invoke-ReviewGit branch candidate
    Invoke-ReviewGit checkout -q --detach $base
    $script = Join-Path $root 'tools/review.ps1'
    $report = & $script -Base $base -Branch candidate
    if (-not ($report -match 'Example\.java:1.*net\.fabricmc')) {
        throw 'Missing loader import from the selected branch'
    }
    $rejected = $false
    try { & $script -Base $base -Branch candidate -Build | Out-Null }
    catch {
        if ($_.Exception.Message -notmatch 'HEAD') { throw }
        $rejected = $true
    }
    if (!$rejected) { throw 'Build was allowed for a different revision' }
    Write-Output 'CI_REVIEW_REVISION_OK'
} finally {
    Remove-Item -LiteralPath $root -Recurse -Force
}
