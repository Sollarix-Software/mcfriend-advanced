#!/usr/bin/env bash
# Run only in a disposable checkout. A fresh world is required for comparable samples.
set -euo pipefail
probe=$(cd "$(dirname "$0")" && pwd)
cd loaders/fabric-1.21.1
mkdir -p run
mkdir run/route-load || { echo "Use a fresh checkout for this benchmark" >&2; exit 1; }
printf 'eula=true\n' > run/route-load/eula.txt
cat >run/route-load/server.properties <<'PROPERTIES'
server-ip=127.0.0.1
server-port=0
online-mode=false
level-type=minecraft:flat
level-seed=315
generate-structures=false
view-distance=3
simulation-distance=3
spawn-protection=0
difficulty=peaceful
PROPERTIES
git rev-parse HEAD
export ROUTE_LOAD_SOURCE="$probe/java"
bash gradlew -I "$probe/route.gradle" runServer --max-workers=2 --console=plain "$@" | tee run/route-load/profile.log
grep -Fq CI_ROUTE_LOAD_OK run/route-load/profile.log
