#!/usr/bin/env bash
# Identical compile flags and pipe fixtures in both repositories. Only the BL trace goes to stdout.
set -euo pipefail
probe=$(dirname "$0")
worker=${1:?expected absolute worker path}
cc -std=c17 -O2 -Wall -Wextra -Werror -Wl,-z,now,-z,noexecstack \
  "$probe/worker.c" "$probe/frames.c" -o "$worker" \
  $(pkg-config --cflags --libs lua5.4 libseccomp jansson)
dpkg-query -W liblua5.4-dev libseccomp-dev libjansson-dev >&2
uname -sm >&2
sha256sum "$worker" >&2
timeout 30s python3 "$probe/frames_test.py" "$worker"
