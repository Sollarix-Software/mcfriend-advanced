#!/usr/bin/env bash
set -euo pipefail

run_dir=../../../loaders/fabric-1.21.1/run/crafting-orders
pack="$run_dir/world/datapacks/orders"
mkdir -p "$pack/data/orders/recipe"
printf 'eula=true\n' > "$run_dir/eula.txt"
cat > "$run_dir/server.properties" <<'PROPERTIES'
level-type=minecraft:flat
generate-structures=false
online-mode=false
spawn-protection=0
view-distance=3
simulation-distance=3
PROPERTIES
printf '%s\n' '{"pack":{"pack_format":48,"description":"Crafting order cycle fixture"}}' > "$pack/pack.mcmeta"
printf '%s\n' '{"type":"minecraft:crafting_shapeless","ingredients":[{"item":"minecraft:structure_void"}],"result":{"id":"minecraft:barrier"}}' > "$pack/data/orders/recipe/cycle_a.json"
printf '%s\n' '{"type":"minecraft:crafting_shapeless","ingredients":[{"item":"minecraft:barrier"}],"result":{"id":"minecraft:structure_void"}}' > "$pack/data/orders/recipe/cycle_b.json"
printf '%s\n' '{"type":"minecraft:crafting_shapeless","ingredients":[{"item":"minecraft:blaze_powder"}],"result":{"id":"minecraft:nautilus_shell"}}' > "$pack/data/orders/recipe/reload_probe.json"
