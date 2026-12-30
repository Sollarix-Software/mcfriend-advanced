# Keep the stable build selection in sync with tools/ci/changes.py::affected.
# Local review on Windows also works without a Python installation.
param([string[]] $Paths = @())

$registry = Get-Content -Raw (Join-Path $PSScriptRoot '../targets.json') | ConvertFrom-Json
$stable = @($registry.PSObject.Properties | Where-Object { $_.Value.status -eq 'stable' } | ForEach-Object { $_.Name })
$legacy = @($stable | Where-Object { $_ -like '*-1.16.5' })
$backport = @($stable | Where-Object { $_ -like '*-1.20.1' })
$current = @($stable | Where-Object { $_ -notin ($legacy + $backport) })
$fabric = @($stable | Where-Object { $_ -like 'fabric-*' })

function Get-ReviewTargetsForPath([string] $Path) {
    if ($Path -match '^(docs/|\.github/ISSUE_TEMPLATE/|[^/]+\.md$)' -or
        $Path -in @('LICENSE','.gitignore','.gitattributes','.github/CODEOWNERS')) { return }
    if ($Path -like 'common/legacy/*' -or
        $Path -in @('gradle/backport-resources.gradle','tools/backport_resources.py')) { return $legacy + $backport }
    if ($Path -like 'common/shared/*') { return $current + $backport }
    if ($Path -match '^common/(gameplay|src/main/resources)/') { return $stable }
    if ($Path -like 'common/*') { return $current }
    if ($Path -like 'tests/companions/fabric-1.16.5/*') { return 'fabric-1.16.5' }
    if ($Path -like 'tests/companions/fabric-1.20.1/*' -or
        $Path -eq 'tests/companions/ModernMiningAcceptance.java') { return 'fabric-1.20.1' }
    if ($Path -like 'tests/companions/*') { return 'fabric-1.16.5','fabric-1.20.1' }
    if ($Path -like 'tests/nbt/*') {
        return $fabric | Where-Object { $registry.$_.adapters.nbt }
    }
    if ($Path -like 'adapters/bindings/v116/*' -or $Path -like 'loaders/fabric-1.16.5/*') { return $legacy }
    if ($Path -like 'adapters/bindings/v120/*') { return $backport }
    if ($Path -like 'adapters/*') {
        foreach ($name in $stable) {
            foreach ($entry in $registry.$name.adapters.PSObject.Properties) {
                if ($Path -like "adapters/$($entry.Name)/$($entry.Value)/*") { $name; break }
            }
        }
        return
    }
    if ($Path -like 'tools/legacy/1.16.5/*' -or $Path -like 'loaders/forge-1.16.5/*') { return 'forge-1.16.5' }
    if ($Path -like 'loaders/forge-1.20.1/src/forge/*') { return 'forge-1.20.1' }
    if ($Path -like 'loaders/forge-1.20.1/src/neoforge/*') { return 'neoforge-1.20.1' }
    if ($Path -like 'loaders/forge-1.20.1/*') { return $backport }
    if ($Path -like 'loaders/fabric-1.20.1/*') { return 'fabric-1.20.1' }
    if ($Path -match '^(loaders/(fabric-26\.4\.1|ports)|tools/ports|tests/ports)/') { return }
    if ($Path -like 'loaders/*') {
        foreach ($prefix in $registry.'fabric-1.20.1'.inputs) {
            if ($Path.StartsWith($prefix)) { return 'fabric-1.20.1','fabric-1.21.1' }
        }
        foreach ($name in $current) {
            if ($Path -like "loaders/$name/*") { return $name }
        }
        return $current
    }
    if ($Path -like 'modules/*/legacy/*') { return $legacy }
    if ($Path -like 'modules/*/modern/*' -or $Path -match '^modules/[^/]+/java/') { return $current + $backport }
    if ($Path -eq '.github/actions/upload-evidence/action.yml') { return }
    if ($Path -like '.github/actions/fabric-gradle/*') { return $fabric }
    if ($Path -like '.github/actions/forge-gradle/*') { return 'forge-1.21.1' }
    if ($Path -in @('.github/workflows/ci.yml','tools/ci/changes.py','tools/ci/shared_classes.py',
                    'tools/ci/client_assets.py','tools/ci/release_assets.py',
                    'tools/ci/gradle-retry.sh','tools/ci/central-retry.gradle')) { return $stable }
    if ($Path -in @('tools/ci/SettingsAcceptance.java','tools/ci/settings-acceptance.gradle',
                    'tools/ci/LlmAcceptance.java','tools/ci/llm-acceptance.gradle')) { return $fabric + 'forge-1.20.1' }
    if ($Path -match '^(\.github/workflows/|tools/(ci/|review|affected-targets))') { return }
    # New inputs must not silently skip all builds.
    return $stable
}

$Paths | ForEach-Object { Get-ReviewTargetsForPath $_.Replace('\', '/') } | Sort-Object -Unique
