#!/usr/bin/env bash
# Retry a Gradle invocation when Maven Central answers HTTP 429.
set -euo pipefail

if [[ $# -lt 1 ]]; then
  echo "usage: gradle-retry.sh <gradlew> [gradle args...]" >&2
  exit 2
fi

gradlew="$1"
if [[ "$gradlew" != */* && ! -f "$gradlew" ]]; then
  gradlew="$(type -P "$gradlew")"
fi
shift
retry_args=()
cache_candidate=false
case "${1:-}" in
  build|classes|remapJar)
    cache_candidate=true
    for arg in "${@:2}"; do
      [[ "$arg" == -* ]] || cache_candidate=false
    done ;;
esac
attempt=1
max=4
delay=15
log="$(mktemp)"
trap 'rm -f "$log"' EXIT

while true; do
  set +e
  bash "$gradlew" "$@" "${retry_args[@]}" 2>&1 | tee "$log"
  status=${PIPESTATUS[0]}
  set -e
  if [[ "$status" -eq 0 ]]; then
    exit 0
  fi
  if [[ "$attempt" -ge "$max" ]] || ! grep -Eq 'status code 429|Too Many Requests' "$log"; then
    exit "$status"
  fi
  # A restored Gradle cache can be usable even if an online metadata check fails.
  # Restrict the extra invocation to compilation/packaging before any tasks ran.
  if [[ "$attempt" -eq 1 && "$cache_candidate" == true ]] &&
      ! grep -q '^> Task ' "$log" && grep -Eq 'repo(1\.maven\.org|\.maven\.apache\.org)/maven2/' "$log"; then
    echo "Maven Central rate limited configuration, checking the restored Gradle cache" >&2
    if bash "$gradlew" "$@" --offline; then
      exit 0
    fi
  fi
  echo "Gradle got HTTP 429, retry ${attempt}/${max} after ${delay}s" >&2
  if grep -Fq 'repo.maven.apache.org/maven2/' "$log"; then
    retry_args=(--init-script "$(dirname "$0")/central-retry.gradle" --max-workers=2)
  else
    retry_args=()
  fi
  sleep "$delay"
  attempt=$((attempt + 1))
  delay=$((delay * 2))
done
