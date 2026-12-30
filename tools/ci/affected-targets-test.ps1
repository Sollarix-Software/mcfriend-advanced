$ErrorActionPreference = 'Stop'
$script = Join-Path $PSScriptRoot '../affected-targets.ps1'
$modern = @('fabric-1.21.1', 'forge-1.21.1', 'neoforge-1.21.1')
$backport = @('fabric-1.20.1', 'forge-1.20.1', 'neoforge-1.20.1')
$legacy = @('fabric-1.16.5', 'forge-1.16.5')
$all = $modern + $backport + $legacy

function Assert-BuildTargets([string[]] $Paths, [string[]] $Expected) {
    $result = @(& $script -Paths $Paths)
    if (($result -join ',') -ne (($Expected | Sort-Object) -join ',')) {
        throw "For [$Paths] expected [$Expected], got [$result]"
    }
}

Assert-BuildTargets @() @()
Assert-BuildTargets @('loaders/fabric-1.20.1/build.gradle') @('fabric-1.20.1')
Assert-BuildTargets @('tests/companions/TaskAcceptance.java') @('fabric-1.16.5','fabric-1.20.1')
Assert-BuildTargets @('core/Example.java') $all
Assert-BuildTargets @('common/gameplay/Example.java') $all
Assert-BuildTargets @('adapters/game/v121/GameCompat.java') $modern
Assert-BuildTargets @('adapters/minecraft/v120/FurnaceData.java') $backport
Assert-BuildTargets @('adapters/minecraft/v26/ResourceIds.java') @()
Assert-BuildTargets @('common/shared/Example.java') ($modern + $backport)
Assert-BuildTargets @('README.md', 'docs/SCARVES.md') @()
Assert-BuildTargets @('common/src/main/java/Example.java') $modern
Assert-BuildTargets @('adapters/bindings/v120/src/main/java/Example.java') $backport
Assert-BuildTargets @('adapters\bindings\v116\src\main\java\Example.java') $legacy
Assert-BuildTargets @('modules/api/src/main/java/Example.java') $all
Assert-BuildTargets @('common/src/main/resources/assets/example.png', 'loaders/forge-1.21.1/build.gradle') $all
Assert-BuildTargets @('version.properties') $all
Assert-BuildTargets @('gradle/mod-version.gradle') $all
foreach ($target in $modern) {
    Assert-BuildTargets @("loaders/$target/build.gradle") @($target)
}
$fabric = @('fabric-1.16.5','fabric-1.20.1','fabric-1.21.1')
Assert-BuildTargets @('tools/ci/SettingsAcceptance.java') ($fabric + 'forge-1.20.1')
Assert-BuildTargets @('tools/ci/llm-acceptance.gradle') ($fabric + 'forge-1.20.1')
Assert-BuildTargets @('tools/ci/release_assets.py') $all
Assert-BuildTargets @('.github/workflows/ci.yml') $all
Assert-BuildTargets @('.github/actions/fabric-gradle/action.yml') $fabric
Assert-BuildTargets @('.github/actions/forge-gradle/action.yml') @('forge-1.21.1')
Assert-BuildTargets @('tools/ci/affected-targets-test.ps1','tools/review.ps1') @()
Assert-BuildTargets @('tests/companions/fabric-1.16.5/RouteProbe.java') @('fabric-1.16.5')
Assert-BuildTargets @('tests/companions/ModernMiningAcceptance.java') @('fabric-1.20.1')
Assert-BuildTargets @('modules/boats/modern/java/Boat.java') ($modern + $backport)
Assert-BuildTargets @('modules/boats/legacy/java/Boat.java') $legacy
Assert-BuildTargets @('gradle/backport-resources.gradle') ($legacy + $backport)
Assert-BuildTargets @('loaders/forge-1.20.1/src/neoforge/java/Example.java') @('neoforge-1.20.1')
Assert-BuildTargets @('loaders/forge-1.20.1/src/forge/java/Example.java') @('forge-1.20.1')
Assert-BuildTargets @('loaders/forge-1.20.1/src/main/resources/a.json') $backport
Assert-BuildTargets @('loaders/forge-1.16.5/build.gradle') @('forge-1.16.5')
Assert-BuildTargets @('loaders/fabric-1.16.5/build.gradle') $legacy
Assert-BuildTargets @('loaders/fabric-26.4.1/build.gradle') @()
Write-Output 'CI_AFFECTED_TARGETS_OK'

& (Join-Path $PSScriptRoot 'review-test.ps1')
