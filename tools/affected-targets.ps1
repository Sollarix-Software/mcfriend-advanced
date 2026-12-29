# Emit each build target once, including when a shared and a loader path overlap.
param([string[]] $Paths = @())
$files = @($Paths | ForEach-Object { $_.Replace('\', '/') })
$affected = New-Object System.Collections.Generic.List[string]
$registry = Get-Content -Raw (Join-Path $PSScriptRoot '../targets.json') | ConvertFrom-Json
$stable = @($registry.PSObject.Properties | Where-Object { $_.Value.status -eq 'stable' } | ForEach-Object { $_.Name })
if (@($files | Where-Object { $_ -like 'core/*' -or $_ -like 'common/gameplay/*' -or $_ -in @('targets.json', 'tools/build.py', 'tools/ci/shared_classes.py') }).Count -gt 0) {
    $affected.AddRange([string[]]$stable)
}
if (@($files | Where-Object { $_ -like 'common/shared/*' }).Count -gt 0) {
    $affected.AddRange([string[]]@($stable | Where-Object { $_ -notlike '*-1.16.5' }))
}
if (@($files | Where-Object { $_ -like 'common/legacy/*' -or $_ -eq 'tools/backport_resources.py' }).Count -gt 0) {
    $affected.AddRange([string[]]@($stable | Where-Object { $_ -notlike '*-1.21.1' }))
}
foreach ($name in $stable) {
    $variants = $registry.$name.adapters
    if (!$variants) { continue }
    foreach ($entry in $variants.PSObject.Properties) {
        $pattern = "adapters/$($entry.Name)/$($entry.Value)/*"
        if (@($files | Where-Object { $_ -like $pattern }).Count -gt 0) { $affected.Add($name) }
    }
}
if (@($files | Where-Object { $_ -like 'common/src/*' }).Count -gt 0) {
    $affected.AddRange([string[]]@('fabric-1.21.1', 'forge-1.21.1', 'neoforge-1.21.1'))
}
if (@($files | Where-Object { $_ -like 'modules/*' -or $_ -like 'common/src/main/resources/*' -or $_ -eq 'version.properties' -or $_ -like 'gradle/*' }).Count -gt 0) {
    $affected.AddRange([string[]]$stable)
}
if (@($files | Where-Object { $_ -like 'tests/companions/*' }).Count -gt 0) { $affected.AddRange([string[]]@('fabric-1.16.5','fabric-1.20.1')) }
if (@($files | Where-Object { $_ -like 'tests/nbt/*' }).Count -gt 0) { $affected.AddRange([string[]]@('fabric-1.20.1','fabric-1.21.1')) }
if (@($files | Where-Object { $_ -like 'loaders/fabric-1.20.1/*' -or $_ -like 'loaders/fabric-1.21.1/src/main/java/net/donila/friend/fabric/client/*' -or $_ -like 'adapters/bindings/v120/*' -or $_ -like 'loaders/forge-1.20.1/src/main/resources/*' }).Count -gt 0) { $affected.Add('fabric-1.20.1') }
if (@($files | Where-Object { $_ -like 'loaders/forge-1.20.1/*' -or $_ -like 'adapters/bindings/v120/*' }).Count -gt 0) { $affected.AddRange([string[]]@('forge-1.20.1','neoforge-1.20.1')) }
if (@($files | Where-Object { $_ -like 'loaders/*-1.16.5/*' -or $_ -like 'adapters/bindings/v116/*' -or $_ -like 'tools/legacy/1.16.5/*' }).Count -gt 0) { $affected.AddRange([string[]]@('fabric-1.16.5','forge-1.16.5')) }
if (@($files | Where-Object { $_ -like 'loaders/fabric-1.21.1/*' }).Count -gt 0) { $affected.Add('fabric-1.21.1') }
if (@($files | Where-Object { $_ -like 'loaders/forge-1.21.1/*' }).Count -gt 0) { $affected.Add('forge-1.21.1') }
if (@($files | Where-Object { $_ -like 'loaders/neoforge*' }).Count -gt 0) { $affected.Add('neoforge-1.21.1') }

$affected | Sort-Object -Unique
