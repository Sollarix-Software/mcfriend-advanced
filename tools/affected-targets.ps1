# Emit each build target once, including when a shared and a loader path overlap.
param([string[]] $Paths = @())
$files = @($Paths | ForEach-Object { $_.Replace('\', '/') })
$affected = New-Object System.Collections.Generic.List[string]
if (@($files | Where-Object { $_ -like 'common/*' }).Count -gt 0) {
    $affected.AddRange([string[]]@('fabric-1.21.1', 'forge-1.21.1', 'neoforge-1.21.1'))
}
if (@($files | Where-Object { $_ -like 'modules/*' -or $_ -like 'common/src/main/resources/*' -or $_ -eq 'version.properties' -or $_ -like 'gradle/*' }).Count -gt 0) {
    $affected.AddRange([string[]]@('fabric-1.21.1', 'forge-1.21.1', 'neoforge-1.21.1', 'forge-1.20.1', 'neoforge-1.20.1', 'fabric-1.16.5', 'forge-1.16.5'))
}
if (@($files | Where-Object { $_ -like 'versions/forge-1.20.1/*' }).Count -gt 0) { $affected.AddRange([string[]]@('forge-1.20.1','neoforge-1.20.1')) }
if (@($files | Where-Object { $_ -like 'versions/1.16.5/*' }).Count -gt 0) { $affected.AddRange([string[]]@('fabric-1.16.5','forge-1.16.5')) }
if (@($files | Where-Object { $_ -like 'loaders/fabric*' }).Count -gt 0) { $affected.Add('fabric-1.21.1') }
if (@($files | Where-Object { $_ -like 'loaders/forge*' }).Count -gt 0) { $affected.Add('forge-1.21.1') }
if (@($files | Where-Object { $_ -like 'loaders/neoforge*' }).Count -gt 0) { $affected.Add('neoforge-1.21.1') }

$affected | Sort-Object -Unique
