#!/usr/bin/env bash
# Use JDK 21. Only synthetic configuration from the isolated probe crosses versions.
set -euo pipefail
root=$(cd "$(dirname "$0")/../.." && pwd)
scratch=$(mktemp -d)
trap 'rm -rf -- "$scratch"' EXIT
export SETTINGS_PROBE="$root/tools/ci/SettingsAcceptance.java"
export MCFRIEND_SETTINGS_FIXTURE="$scratch/fixture.json"
run_probe() (
  cd "$root/$1"
  export TARGET=$2 MCFRIEND_SETTINGS_PHASE=$3
  shift 3
  bash gradlew -I "$root/tools/ci/settings-acceptance.gradle" settingsAcceptance "$@"
)
run_probe loaders/fabric-1.21.1 fabric-1.21.1 write "$@"
run_probe versions/1.16.5/fabric fabric-1.16.5 edit "$@"
run_probe loaders/fabric-1.21.1 fabric-1.21.1 read "$@"
