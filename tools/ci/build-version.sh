#!/usr/bin/env bash
set -euo pipefail
base="$(grep -E '^mod_version=' version.properties | cut -d= -f2 | tr -d '[:space:]')"
[[ "$base" =~ ^[0-9]+\.[0-9]+\.[0-9]+(-[0-9A-Za-z.]+)?$ ]] || { echo "Invalid mod_version: $base" >&2; exit 1; }
if [[ "${CANDIDATE:-false}" == true ]]; then
  echo "$base"
else
  echo "$base-dev+$(git rev-parse --short HEAD)"
fi
