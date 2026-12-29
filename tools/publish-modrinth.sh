#!/usr/bin/env bash
# Публикация jar уже вышедшего GitHub-релиза на Modrinth.
# Не создаёт и не изменяет релизы на GitHub.
#
# Обязательные переменные:
#   TAG  — тег релиза, например v1.0.0
#
# Необязательные:
#   DIST_DIR              каталог с jar (по умолчанию dist). Если нужного
#                         файла нет, скрипт скачает ассеты через gh.
#   CHANGELOG_FILE        готовый текст заметок; иначе тело GitHub-релиза
#   MODRINTH_PROJECT_ID   по умолчанию xRYHBcAy
#   MODRINTH_TOKEN        если пусто — предупреждение и выход 0
#   MODRINTH_API_BASE     по умолчанию https://api.modrinth.com/v2
#   GH_REPO               по умолчанию Sollarix-Software/mcfriend-advanced
#   DRY_RUN=1             только показать, что было бы загружено
#
# Зависимости: bash, python3, jq, curl, sha1sum, sha512sum, gh (если нужно скачать
# ассеты или заметки).
set -euo pipefail

# Никогда не включаем xtrace: в env может быть MODRINTH_TOKEN.
set +x

SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
# shellcheck source=tools/publish-common.sh
source "${SCRIPT_DIR}/publish-common.sh"

API_BASE="${MODRINTH_API_BASE:-https://api.modrinth.com/v2}"
PROJECT_ID="${MODRINTH_PROJECT_ID:-xRYHBcAy}"
FABRIC_API_ID="${FABRIC_API_PROJECT_ID:-P7dR8mSH}"
USER_AGENT="${MODRINTH_USER_AGENT:-Sollarix-Software/mcfriend-advanced (https://github.com/Sollarix-Software/mcfriend-advanced)}"
DIST_DIR="${DIST_DIR:-dist}"
REPO="${GH_REPO:-Sollarix-Software/mcfriend-advanced}"
DRY_RUN="${DRY_RUN:-0}"

modrinth_version_type() {
  release_channel "$1"
}

# HTTP-запрос к Modrinth.
# Не вызывать в $(...): иначе статус останется в подставляемом подшелле.
# Результат: MR_HTTP_STATUS (код) и MR_HTTP_BODY (путь к файлу тела).
modrinth_request() {
  MR_HTTP_STATUS=""
  MR_HTTP_BODY="$(mktemp)"
  local args=(-sS -A "$USER_AGENT" -o "$MR_HTTP_BODY" -w '%{http_code}')
  if [ -n "${MODRINTH_TOKEN:-}" ]; then
    args+=(-H "Authorization: Bearer ${MODRINTH_TOKEN}")
  fi
  local code
  # Сеть/DNS — отдельная ошибка, чтобы не молча проглатывать сбой curl.
  if ! code="$(request_with_rate_limit "${args[@]}" "$@")"; then
    echo "curl не смог обратиться к Modrinth." >&2
    rm -f "$MR_HTTP_BODY"
    MR_HTTP_BODY=""
    return 1
  fi
  MR_HTTP_STATUS="$code"
}

# Загружает список версий проекта в указанный файл (JSON-массив).
# При 404 с токеном или без — пустой массив и предупреждение, не падаем:
# проект может быть ещё на модерации, тогда проверяем версию по SHA-512.
load_project_versions() {
  local out="$1"
  modrinth_request -G "${API_BASE}/project/${PROJECT_ID}/version" || return 1
  case "$MR_HTTP_STATUS" in
    200)
      if jq -e 'type=="array"' "$MR_HTTP_BODY" >/dev/null 2>&1; then
        cp "$MR_HTTP_BODY" "$out"
      else
        echo "::warning::Неожиданный ответ списка версий Modrinth, считаем список пустым" >&2
        echo '[]' > "$out"
      fi
      ;;
    404)
      echo "::warning::Проект $PROJECT_ID пока не отдаёт список версий (HTTP 404). Дубли будем искать по хешу файла." >&2
      echo '[]' > "$out"
      ;;
    401|403)
      echo "Нет доступа к списку версий Modrinth (HTTP $MR_HTTP_STATUS). Проверьте MODRINTH_TOKEN и право Create versions." >&2
      cat "$MR_HTTP_BODY" >&2 || true
      rm -f "$MR_HTTP_BODY"
      return 1
      ;;
    *)
      echo "Не удалось получить список версий Modrinth (HTTP $MR_HTTP_STATUS)." >&2
      cat "$MR_HTTP_BODY" >&2 || true
      rm -f "$MR_HTTP_BODY"
      return 1
      ;;
  esac
  rm -f "$MR_HTTP_BODY"
}

# A number collision alone cannot prove this JAR was published. Check
# responses from the project list, hash endpoint and upload identically.
matches_version() {
  jq -e --arg project "$PROJECT_ID" --arg number "$2" --arg hash "$3" --arg mc "$4" --arg loader "$5" '
    (if type == "array" then . else [.] end)
    | any(.[]; .project_id == $project and .version_number == $number
      and (.id | type == "string" and length > 0)
      and (.game_versions | index($mc) != null)
      and (.loaders | index($loader) != null)
      and any(.files[]; .hashes.sha512 == $hash))
  ' "$1" >/dev/null
}

build_data_json() {
  local name="$1"
  local number="$2"
  local changelog="$3"
  local version_type="$4"
  local mc="$5"
  local loader="$6"
  local file_part="$7"
  local featured="$8"
  local deps='[]'
  if [ "$loader" = "fabric" ]; then
    deps="$(jq -n --arg id "$FABRIC_API_ID" '[{project_id:$id, dependency_type:"required"}]')"
  fi
  jq -n \
    --arg name "$name" \
    --arg number "$number" \
    --arg changelog "$changelog" \
    --arg vtype "$version_type" \
    --arg mc "$mc" \
    --arg loader "$loader" \
    --arg project "$PROJECT_ID" \
    --arg file "$file_part" \
    --argjson featured "$featured" \
    --argjson deps "$deps" \
    '{
      name: $name,
      version_number: $number,
      changelog: $changelog,
      dependencies: $deps,
      game_versions: [$mc],
      version_type: $vtype,
      loaders: [$loader],
      featured: $featured,
      status: "listed",
      project_id: $project,
      file_parts: [$file],
      primary_file: $file,
      environment: "client_and_server"
    }'
}

# Возвращает 0, если это дубль (и печатает notice). 1 — не дубль. 2 — ошибка запроса.
is_duplicate() {
  local versions_file="$1" number="$2" sha512="$3" mc="$4" loader="$5"
  if jq -e --arg n "$number" 'any(.[]; .version_number == $n)' "$versions_file" >/dev/null; then
    if matches_version "$versions_file" "$number" "$sha512" "$mc" "$loader"; then
      echo "::notice::Пропускаем $number, совпадает SHA-512 в проекте Modrinth"
      return 0
    fi
    echo "На Modrinth номер $number уже занят другой сборкой." >&2
    return 2
  fi

  # A project may not be listed yet, or the version list may be cached.
  modrinth_request -G "${API_BASE}/version_file/${sha512}" --data-urlencode "algorithm=sha512" || return 2
  local outcome=2
  case "$MR_HTTP_STATUS" in
    200)
      if matches_version "$MR_HTTP_BODY" "$number" "$sha512" "$mc" "$loader"; then
        echo "::notice::Пропускаем $number, проект и SHA-512 на Modrinth совпадают"
        outcome=0
      else
        echo "SHA-512 сборки $number уже связан с другой версией или проектом." >&2
      fi
      ;;
    404) outcome=1 ;;
    *) echo "Не удалось проверить SHA-512 (HTTP $MR_HTTP_STATUS)." >&2 ;;
  esac
  rm -f "$MR_HTTP_BODY"
  return "$outcome"
}

upload_version() {
  local data_json="$1"
  local jar_path="$2"
  local file_part="$3" number="$4" sha512="$5" mc="$6" loader="$7"
  # Поля формы: data (JSON) и часть с именем file_part, равным имени файла.
  local data_file
  data_file="$(mktemp)"
  printf '%s' "$data_json" > "$data_file"
  if ! modrinth_request -X POST "${API_BASE}/version" \
    -F "data=@${data_file};type=application/json" \
    -F "${file_part}=@${jar_path};type=application/java-archive"; then
    rm -f "$data_file"
    return 1
  fi
  rm -f "$data_file"
  case "$MR_HTTP_STATUS" in
    200)
      if ! matches_version "$MR_HTTP_BODY" "$number" "$sha512" "$mc" "$loader"; then
        echo "Modrinth не подтвердил содержимое $file_part. Проверьте релиз перед повтором." >&2
        rm -f "$MR_HTTP_BODY"
        return 1
      fi
      echo "Загружено: $number (id $(jq -r '.id' "$MR_HTTP_BODY"))"
      rm -f "$MR_HTTP_BODY"
      return 0
      ;;
    400)
      if jq -e '.error == "limit_reached"' "$MR_HTTP_BODY" >/dev/null 2>&1; then
        echo "Modrinth исчерпал квоту публикаций. После восстановления квоты повторите тот же тег." >&2
        cat "$MR_HTTP_BODY" >&2
        rm -f "$MR_HTTP_BODY"
        return 2
      fi
      # Modrinth also rejects files uploaded to a different project as
      # duplicates. Only the verified hash check above can count a skip.
      echo "Modrinth отклонил ${file_part} (HTTP 400)." >&2
      cat "$MR_HTTP_BODY" >&2 || true
      rm -f "$MR_HTTP_BODY"
      return 1
      ;;
    *)
      echo "Не удалось загрузить ${file_part} (HTTP $MR_HTTP_STATUS)." >&2
      cat "$MR_HTTP_BODY" >&2 || true
      rm -f "$MR_HTTP_BODY"
      return 1
      ;;
  esac
}

self_test() {
  local failed=0
  expect_type() {
    local tag="$1"
    local want="$2"
    local got
    got="$(modrinth_version_type "$tag")"
    if [ "$got" != "$want" ]; then
      echo "FAIL version_type $tag: ожидалось $want, получили $got" >&2
      failed=1
    else
      echo "ok version_type $tag -> $got"
    fi
  }
  expect_type v1.1.0 release
  expect_type v1.1.0-beta.1 beta
  expect_type v1.1.0-rc.1 beta
  expect_type v1.1.0-alpha.1 alpha
  expect_type v1.1.0-preview beta
  expect_type v1.1.0-ALPHA.1 alpha
  expect_type v1.2.0-rc.2 beta

  validate_tag v1.0.0
  validate_tag v1.1.0-rc.1
  validate_tag v1.1.0-alpha.1
  if validate_tag v1.2 >/dev/null 2>&1; then
    echo "FAIL: v1.2 должен быть отвергнут" >&2
    failed=1
  else
    echo "ok reject v1.2"
  fi
  if validate_tag v1.2.0.1 >/dev/null 2>&1; then
    echo "FAIL: v1.2.0.1 должен быть отвергнут" >&2
    failed=1
  else
    echo "ok reject v1.2.0.1"
  fi

  local metadata
  metadata="$(build_data_json "rc" "1.1.0-rc.2+26.4.1-neoforge" "notes" beta "26.4.1" neoforge "mod.jar" false)"
  if ! jq -e '.loaders == ["neoforge"] and .game_versions == ["26.4.1"] and .dependencies == [] and (.featured | not)' <<< "$metadata" >/dev/null; then
    echo "FAIL metadata for 26.4.1 NeoForge" >&2
    failed=1
  fi
  if (python3() { :; }; publish_targets v1.1.0-rc.2) 2>/dev/null; then
    echo "FAIL empty matrix accepted" >&2
    failed=1
  fi
  if (python3() { echo "26.1-fabric 26.1 fabric 25"; return 1; }; publish_targets v1.1.0-rc.2) 2>/dev/null; then
    echo "FAIL partial matrix accepted" >&2
    failed=1
  fi
  local retry_result
  retry_result="$(
    curl() {
      if [[ ! -s "$2" ]]; then
        printf 'Retry-After: 2\r\n' > "$2"
        printf 429
      else
        printf 200
      fi
    }
    sleep() { printf 'wait%s-' "$1"; }
    request_with_rate_limit
  )"
  if [[ "$retry_result" != wait2-200 ]]; then
    echo "FAIL Retry-After: $retry_result" >&2
    failed=1
  fi
  local tmp
  tmp="$(mktemp)"
  jq -n --arg project "$PROJECT_ID" '[{project_id:$project,id:"abc",version_number:"1.0.0+1.21.1-fabric",
     game_versions:["1.21.1"],loaders:["fabric"],files:[{hashes:{sha512:"abc"}}]}]' > "$tmp"
  is_duplicate "$tmp" "1.0.0+1.21.1-fabric" abc 1.21.1 fabric || failed=1
  local rc=0
  is_duplicate "$tmp" "1.0.0+1.21.1-fabric" other 1.21.1 fabric 2>/dev/null || rc=$?
  if [[ "$rc" != 2 ]] || (PROJECT_ID=other; matches_version "$tmp" "1.0.0+1.21.1-fabric" abc 1.21.1 fabric); then
    echo "FAIL number collision or foreign file treated as a successful upload" >&2
    failed=1
  fi
  # The limit is a 400 response, unlike a transient HTTP 429. Do not retry
  # every remaining file against the same daily or project quota.
  rc=0
  (
    modrinth_request() {
      MR_HTTP_BODY="$(mktemp)"
      MR_HTTP_STATUS=400
      echo '{"error":"limit_reached"}' > "$MR_HTTP_BODY"
    }
    upload_version "{}" "$tmp" "mod.jar" "version" abc 1.21.1 fabric
  ) 2>/dev/null || rc=$?
  if [[ "$rc" != 2 ]]; then
    echo "FAIL hard quota not detected" >&2
    failed=1
  fi
  rm -f "$tmp"

  if [ "$failed" -ne 0 ]; then
    echo "self-test: есть ошибки" >&2
    return 1
  fi
  echo "self-test: ок"
}

publish_all() {
  local tag="$1"
  validate_tag "$tag"
  local ver="${tag#v}"
  local vtype
  vtype="$(modrinth_version_type "$tag")"
  local featured=true
  if [ "$vtype" != "release" ]; then
    featured=false
  fi

  echo "Тег: $tag  версия: $ver  version_type: $vtype  featured: $featured  dry_run: $DRY_RUN"

  if [ -z "${MODRINTH_TOKEN:-}" ] && [ "$DRY_RUN" != "1" ]; then
    echo "::warning::MODRINTH_TOKEN не задан, публикацию на Modrinth пропускаем"
    return 0
  fi

  local rows suffix mc loader java_ver name
  rows="$(publish_targets "$tag")" || return 1
  while read -r suffix mc loader java_ver; do
    if (( ${#ver} + 1 + ${#suffix} > 32 )); then
      echo "Номер ${ver}+${suffix} превышает 32 символа Modrinth." >&2
      return 1
    fi
  done <<< "$rows"
  ensure_assets "$tag" "$ver" "$DIST_DIR" "$REPO" "Modrinth" "$rows" || return 1

  local changelog
  changelog="$(load_changelog "$tag" "$REPO")"

  local versions_file
  versions_file="$(mktemp)"
  echo '[]' > "$versions_file"
  # A dry run without a token works even for private projects.
  if [ -n "${MODRINTH_TOKEN:-}" ] && ! load_project_versions "$versions_file"; then
    rm -f "$versions_file"
    return 1
  fi

  local upload_rc uploaded=0
  local skipped=0
  local failed=0

  while read -r suffix mc loader java_ver; do
    name="mcfriend-${ver}-${suffix}.jar"
    local path="${DIST_DIR}/${name}"
    local number="${ver}+${suffix}"
    local sha1 sha512
    sha1="$(sha1sum "$path" | awk '{print $1}')"
    sha512="$(sha512sum "$path" | awk '{print $1}')"
    echo "---- $name"
    echo "version_number: $number"
    echo "loaders: $loader  game_versions: $mc"
    echo "sha1: $sha1"
    echo "sha512: $sha512"

    local dup_rc=1
    if [ -n "${MODRINTH_TOKEN:-}" ]; then
      is_duplicate "$versions_file" "$number" "$sha512" "$mc" "$loader" && dup_rc=0 || dup_rc=$?
      if [ "$dup_rc" -eq 2 ]; then
        echo "Проверка дубля для $number завершилась ошибкой." >&2
        failed=$((failed + 1))
        continue
      fi
      if [ "$dup_rc" -eq 0 ]; then
        skipped=$((skipped + 1))
        continue
      fi
    fi

    local data
    data="$(build_data_json "$number" "$number" "$changelog" "$vtype" "$mc" "$loader" "$name" "$featured")"

    if [ "$DRY_RUN" = "1" ]; then
      echo "dry-run: загрузили бы $name как $number ($vtype)"
      echo "$data" | jq '{name,version_number,version_type,game_versions,loaders,featured,dependencies,environment,project_id,file_parts}'
      uploaded=$((uploaded + 1))
      continue
    fi

    if upload_version "$data" "$path" "$name" "$number" "$sha512" "$mc" "$loader"; then
      uploaded=$((uploaded + 1))
    else
      upload_rc=$?
      failed=$((failed + 1))
      if [[ "$upload_rc" == 2 ]]; then break; fi
    fi
  done <<< "$rows"

  rm -f "$versions_file"
  echo "Итого: загружено $uploaded, пропущено $skipped, ошибок $failed"
  if [ "$failed" -ne 0 ]; then
    return 1
  fi
}

if [[ "${1:-}" == "--self-test" ]]; then
  self_test
  exit
fi
if [[ "${1:-}" == "--version-type" ]]; then
  validate_tag "${2:?нужен тег}"
  modrinth_version_type "$2"
  exit
fi

if [ -z "${TAG:-}" ]; then
  echo "Задайте TAG, например TAG=v1.0.0" >&2
  exit 1
fi
publish_all "$TAG"
