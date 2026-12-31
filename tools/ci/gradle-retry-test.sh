#!/usr/bin/env bash
set -euo pipefail
tmp=$(mktemp -d)
trap 'rm -rf "$tmp"' EXIT
export TRACE="$tmp/attempts"
printf '#!/usr/bin/env bash\nexit 0\n' >"$tmp/sleep"
chmod +x "$tmp/sleep"
export PATH="$tmp:$PATH"
cat > "$tmp/gradlew" <<'STUB'
set -eu
echo "$*" >>"$TRACE"
if [[ "$*" == *--offline* ]]; then
  [[ "$CASE" == warm || "$CASE" == build ]] && [[ "$*" != *runServer* && "$*" == *-PlootrAcceptance* ]]
  exit
fi
if [[ "$*" == *--init-script* ]]; then exit 0; fi
if [[ "$CASE" == compile ]]; then exit 17; fi
if [[ "$CASE" == started ]]; then echo '> Task :compileJava'; fi
echo 'https://repo.maven.apache.org/maven2/example.pom status code 429'
exit 1
STUB
for CASE in warm cold started server compile build mixed; do
  export CASE
  : >"$TRACE"
  task=remapJar
  if [[ "$CASE" == build ]]; then task=build; fi
  if [[ "$CASE" == server ]]; then task=runServer; fi
  extra=()
  if [[ "$CASE" == mixed ]]; then task=build; extra=(runServer); fi
  status=0
  bash "$(dirname "$0")/gradle-retry.sh" "$tmp/gradlew" "$task" "${extra[@]}" -PlootrAcceptance || status=$?
  case "$CASE" in
    warm|build) [[ "$status" == 0 && $(wc -l <"$TRACE") == 2 ]] && grep -q -- --offline "$TRACE" || exit 1 ;;
    cold) [[ "$status" == 0 && $(wc -l <"$TRACE") == 3 ]] && grep -q -- --init-script "$TRACE" || exit 1 ;;
    server|started|mixed) [[ "$status" == 0 && $(wc -l <"$TRACE") == 2 ]] && ! grep -q -- --offline "$TRACE" || exit 1 ;;
    compile) [[ "$status" == 17 && $(wc -l <"$TRACE") == 1 ]] ;;
  esac
done
# Modern matrix projects use an installed launcher and an acceptance task.
cp "$tmp/gradlew" "$tmp/gradle"
chmod +x "$tmp/gradle"
export CASE=matrix
: >"$TRACE"
bash "$(dirname "$0")/gradle-retry.sh" gradle build -PforgeBinary worldSaveAcceptance
[[ $(wc -l <"$TRACE") == 2 ]]
grep -q '^build -PforgeBinary worldSaveAcceptance --init-script ' "$TRACE"
echo CI_GRADLE_RETRY_OK
