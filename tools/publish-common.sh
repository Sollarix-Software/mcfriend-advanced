#!/usr/bin/env bash
# Общие хелперы публикации релизных jar на Modrinth и CurseForge.
# Подключается через source; не запускается напрямую.

TAG_RE='^v[0-9]+\.[0-9]+\.[0-9]+(-[0-9A-Za-z.]+)?$'

validate_tag() {
  local tag="$1"
  if [[ ! "$tag" =~ $TAG_RE ]]; then
    echo "Ожидался тег vX.Y.Z или vX.Y.Z-rc.1, пришёл: $tag" >&2
    return 1
  fi
}

# Канал релиза по суффиксу тега: release / beta / alpha.
release_channel() {
  local tag="$1"
  local ver="${tag#v}"
  if [[ "$ver" != *-* ]]; then
    printf '%s\n' release
    return
  fi
  local suffix="${ver#*-}"
  local s
  s="$(printf '%s' "$suffix" | tr '[:upper:]' '[:lower:]')"
  if [[ "$s" == *alpha* ]]; then
    printf '%s\n' alpha
  else
    # beta, rc и любой другой суффикс после дефиса
    printf '%s\n' beta
  fi
}

# Печатает строки: <суффикс файла> <mc> <loader> <java>
publish_targets() {
  local tag="${1:-${TAG:-}}" rows
  validate_tag "$tag" || return 1
  # Read once. A failed process substitution in a while loop looks like EOF.
  rows="$(python3 -B "$(dirname "${BASH_SOURCE[0]}")/ci/release_assets.py" --publish-targets "$tag")" || return 1
  if ! awk '
    NF != 4 || $2 !~ /^[0-9]+([.][0-9]+)+$/ || $3 !~ /^(fabric|forge|neoforge)$/ ||
    $4 !~ /^[0-9]+$/ || $1 != ($2 "-" $3) || seen[$1]++ { exit 1 }
  ' <<< "$rows"; then
    echo "Пустой или некорректный список сборок для $tag" >&2
    return 1
  fi
  printf '%s\n' "$rows"
}

# Respect a rate limit on large releases. Never replay a POST after a
# transport error or 5xx: the server may already have stored the file.
request_with_rate_limit() {
  local code headers seconds attempt
  headers="$(mktemp)" || return 1
  for attempt in 1 2 3; do
    if ! code="$(curl -D "$headers" "$@")"; then
      rm -f "$headers"
      return 1
    fi
    if [[ "$code" != 429 || "$attempt" == 3 ]]; then break; fi
    seconds="$(awk 'tolower($1) == "retry-after:" { print int($2) }' "$headers" | tail -1)"
    if [[ ! "$seconds" =~ ^[1-9][0-9]*$ ]]; then seconds=60; fi
    if (( seconds > 300 )); then break; fi
    echo "HTTP 429. Повтор через $seconds с." >&2
    sleep "$seconds"
  done
  rm -f "$headers"
  printf '%s' "$code"
}

ensure_assets() {
  local tag="$1"
  local ver="$2"
  local dist_dir="$3"
  local repo="$4"
  local target_name="$5"
  local rows="$6"
  mkdir -p "$dist_dir" || return 1

  local missing=0
  local suffix mc loader java_ver name
  while read -r suffix mc loader java_ver; do
    name="mcfriend-${ver}-${suffix}.jar"
    if [[ ! -f "${dist_dir}/${name}" || ! -s "${dist_dir}/${name}" ]]; then
      missing=1
    fi
  done <<< "$rows"

  if [ "$missing" -eq 0 ]; then
    return 0
  fi

  echo "В $dist_dir не все jar, скачиваю ассеты релиза $tag"
  if ! gh release view "$tag" --repo "$repo" >/dev/null 2>&1; then
    echo "Релиза $tag в $repo нет. Ничего не публикую и GitHub-релиз не создаю." >&2
    return 1
  fi
  local draft
  draft="$(gh release view "$tag" --repo "$repo" --json isDraft --jq '.isDraft')" || return 1
  if [ "$draft" != "false" ]; then
    echo "Не подтверждена публикация релиза $tag, на $target_name не публикуем." >&2
    return 1
  fi
  gh release download "$tag" --repo "$repo" --dir "$dist_dir" --pattern 'mcfriend-*.jar' --skip-existing || return 1
  while read -r suffix mc loader java_ver; do
    name="mcfriend-${ver}-${suffix}.jar"
    if [[ ! -f "${dist_dir}/${name}" || ! -s "${dist_dir}/${name}" ]]; then
      echo "В релизе отсутствует или пуст $name. Публикация на $target_name отменена." >&2
      return 1
    fi
  done <<< "$rows"
}

read_changelog() {
  local tag="$1"
  local repo="$2"
  if [ -n "${CHANGELOG_FILE:-}" ]; then
    cat "$CHANGELOG_FILE"
    return
  fi
  if gh release view "$tag" --repo "$repo" >/dev/null 2>&1; then
    gh release view "$tag" --repo "$repo" --json body --jq '.body // ""'
    return
  fi
  printf 'Build %s.\n' "$tag"
}

# GitHub appends a checksum table covering all builds. Keep the notes on
# each individual version and link to the original for the full listing.
load_changelog() {
  read_changelog "$1" "$2" | python3 -c '
import re, sys
body = sys.stdin.read().replace("\r\n", "\n").strip()
notes = re.split(r"(?m)^## Builds\n+\| File \| SHA-256 \| Size \|", body, 1)[0].rstrip()
if notes != body or len(notes.encode()) > 32000:
    notes = notes.encode()[:32000].decode(errors="ignore").rstrip()
    notes += "\n\n[GitHub Release](https://github.com/" + sys.argv[2] + "/releases/tag/" + sys.argv[1] + ")"
print(notes.strip() or "Build " + sys.argv[1] + ".")
' "$1" "$2"
}
