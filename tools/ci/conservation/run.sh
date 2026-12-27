#!/usr/bin/env bash
# Run from the loader project. Use a disposable world, never the dev server.
set -euo pipefail
dir=run/conservation
if [[ -e "$dir" ]]; then
    echo "$dir already exists. Move it before starting a fresh check." >&2
    exit 1
fi
mkdir -p "$dir"
printf '%s\n' 'eula=true' > "$dir/eula.txt"
cat > "$dir/server.properties" <<'PROPERTIES'
server-ip=127.0.0.1
server-port=0
online-mode=false
level-type=minecraft:flat
generate-structures=false
view-distance=3
simulation-distance=3
PROPERTIES
bash ../../tools/ci/gradle-retry.sh ./gradlew runServer -PconservationAcceptance --console=plain "$@" 2>&1 | tee conservation.log
for marker in CI_BED_TRANSFER_OK CI_FURNACE_CONSERVATION_OK CI_ORDER_DEATH_OK; do
    grep -F "$marker" conservation.log
done
