#!/usr/bin/env bash
# Run from the loader project. Use a disposable world, never the dev server.
set -euo pipefail
dir=run/conservation
if [[ -e "$dir" ]]; then
    echo "$dir already exists. Move it before starting a fresh check." >&2
    exit 1
fi
mkdir -p "$dir"
if [[ "${MCFRIEND_TEST_CORPSE:-}" == 1 ]]; then
    mkdir -p "$dir/mods"
    python3 ../../tools/ci/cached_download.py \
        'https://cdn.modrinth.com/data/WrpuIfhw/versions/SElnDbg1/corpse-neoforge-1.21.1-1.1.22.jar' "$dir/mods/corpse.jar"
    (cd "$dir/mods" && echo '3733d86452b9ac572e924c2946e15e6b7052cc8fc990911f1c79b36ac3651b9f  corpse.jar' | sha256sum -c -)
fi
if [[ "${MCFRIEND_TEST_BORN:-}" == 1 ]]; then
    mkdir -p "$dir/mods"
    python3 ../../tools/ci/cached_download.py \
        'https://cdn.modrinth.com/data/1kcHy4de/versions/ttcWWp3r/born_in_chaos_%5BNeoforge%5D_1.21.1_1.7.6.jar' "$dir/mods/born.jar"
    python3 ../../tools/ci/cached_download.py \
        'https://cdn.modrinth.com/data/8BmcQJ2H/versions/k7D9pAsm/geckolib-neoforge-1.21.1-4.9.6.jar' "$dir/mods/geckolib.jar"
    (cd "$dir/mods" && sha256sum -c - <<'HASHES'
a0271a24db8622434d9573c5e789d451a05c9211173885049284e1911e2499c7  born.jar
f1d8bb6beb736d566e1ef5f9cf53ffe32d820668c79ca4599c856c61f4aed9ee  geckolib.jar
HASHES
    )
fi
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
wrapper=()
if [[ "${MCFRIEND_TEST_UPDATES:-}" == 1 ]]; then
    wrapper=(python3 ../../tools/ci/conservation/updates.py)
fi
"${wrapper[@]}" bash ../../tools/ci/gradle-retry.sh ./gradlew runServer -PconservationAcceptance --console=plain "$@" 2>&1 | tee conservation.log
for marker in CI_HOUSEHOLD_GATE_OK CI_SHEARING_OK CI_TEMPORARY_BLOCKS_OK CI_REPAIR_RECOVERY_OK CI_PORTAL_OWNER_OK CI_CLIMATE_RECIPIENT_OK CI_CANCEL_PICKAXE_OK CI_MINE_TORCH_OK CI_OCCUPIED_ORE_OK CI_DEATH_DROP_ORIGIN_OK CI_SHARE_SUPPLIES_OK CI_PLAYER_HIT_RESPONSES_OK CI_BED_TRANSFER_OK CI_FURNACE_CONSERVATION_OK CI_ORDER_DEATH_OK; do
    grep -F "$marker" conservation.log
done
if [[ "${MCFRIEND_TEST_BORN:-}" == 1 ]]; then
    grep -F 'CI_BORN_MEAL_OK corpse_maggot' conservation.log
    grep -F 'CI_BORN_MEAL_OK fried_maggot' conservation.log
fi
if [[ "${MCFRIEND_TEST_UPDATES:-}" == 1 ]]; then
    grep -F 'CI_UPDATE_CHECK_OK' conservation.log
fi

if [[ "${MCFRIEND_TEST_CORPSE:-}" == 1 ]]; then
    grep -F 'CI_CORPSE_TRANSFER_OK' conservation.log
fi
