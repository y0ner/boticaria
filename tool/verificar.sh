#!/usr/bin/env bash
# Revisión estática de los archivos que cambió la rama (no compila: Gradle lo
# corre el jefe). La usan los agentes trabajadores y el jefe antes de cada PR.
#
# Uso: tool/verificar.sh [rama-base]     (por defecto chore/fase-0)
#      IGNORAR='<regex de rutas>' tool/verificar.sh …   salta archivos con fallas
#      heredadas que el brief solo pide arreglar para que compilen.
set -uo pipefail
cd "$(git rev-parse --show-toplevel)"
BASE="${1:-chore/fase-0}"
ORIGEN="$(git merge-base HEAD "$BASE" 2>/dev/null)" || { echo "No existe la rama base $BASE" >&2; exit 2; }

mapfile -t ARCHIVOS < <(
  { git diff --name-only --diff-filter=ACMR "$ORIGEN"
    git ls-files --others --exclude-standard; } | sort -u | grep '^app/src/' || true)

fallas=0
falla() { echo "✗ $*"; fallas=$((fallas + 1)); }
es_ilustracion() { [[ "$1" =~ /drawable[^/]*/(img_|ic_logo|ic_launcher_) || "$1" =~ /values[^/]*/colors\.xml$ ]]; }

for f in "${ARCHIVOS[@]}"; do
  [ -f "$f" ] || continue
  if [ -n "${IGNORAR:-}" ] && [[ "$f" =~ $IGNORAR ]]; then echo "· omitido: $f"; continue; fi
  en_main=0; [[ "$f" == app/src/main/* ]] && en_main=1

  if [[ "$f" == *.xml ]]; then
    xmllint --noout "$f" 2>/dev/null || falla "$f: XML mal formado ($(xmllint --noout "$f" 2>&1 | head -1))"
  fi
  grep -nE '\b(TODO|FIXME)\b' "$f" | sed "s|^|✗ $f:|" && fallas=$((fallas + 1))
  grep -nP '[\x{1F000}-\x{1FAFF}\x{2600}-\x{27BF}\x{2B50}\x{2B06}\x{2B07}]' "$f" | sed "s|^|✗ $f: emoji o símbolo usado como ícono: |" && fallas=$((fallas + 1))

  if [ "$en_main" = 1 ] && ! es_ilustracion "$f"; then
    if [[ "$f" == *.java || "$f" =~ /(layout|menu|drawable|color)[^/]*/ ]]; then
      grep -nE '#[0-9A-Fa-f]{6}([0-9A-Fa-f]{2})?\b|Color\.parseColor|Color\.rgb\(|0x[Ff]{2}[0-9A-Fa-f]{6}' "$f" \
        | sed "s|^|✗ $f: color fijo (usa ?attr/… o @color/…): |" && fallas=$((fallas + 1))
    fi
  fi

  if [ "$en_main" = 1 ] && [[ "$f" =~ /(layout|menu)[^/]*/.*\.xml$ ]]; then
    grep -nE 'android:(text|hint|contentDescription|title)="[^@?"]' "$f" \
      | sed "s|^|✗ $f: texto fijo en el layout (usa @string/…): |" && fallas=$((fallas + 1))
  fi

  if [ "$en_main" = 1 ] && [[ "$f" == *.java ]]; then
    grep -nE '(setText|setTitle|setMessage|setHint|setContentDescription)\("[^"]|Toast\.makeText\([^,]+,\s*"' "$f" \
      | sed "s|^|✗ $f: texto fijo en Java (usa R.string): |" && fallas=$((fallas + 1))
    grep -nE 'import (com\.google\.firebase|retrofit2|okhttp3|com\.google\.gson)' "$f" \
      | sed "s|^|✗ $f: dependencia de red prohibida: |" && fallas=$((fallas + 1))
    # allowMainThreadQueries solo en BoticariaDatabase.inMemory (base de las pruebas).
    patron='Thread\.sleep|printStackTrace\(\)'
    [[ "$f" == */data/local/BoticariaDatabase.java ]] || patron="allowMainThreadQueries|$patron"
    grep -nE "$patron" "$f" \
      | sed "s|^|✗ $f: prohibido en el código de la app: |" && fallas=$((fallas + 1))
  fi

  if [[ "$f" == *.java ]]; then
    grep -nE '\b(List|Map|Set)\.of\(|\.isBlank\(\)|\.strip\(\)|\.repeat\(|\.toList\(\)|java\.time\.|java\.util\.Base64|requireNonNullElse|\brecord\s+[A-Z]|case [^:]*->' "$f" \
      | sed "s|^|✗ $f: API o sintaxis que no existe en Android 7 / Java 11: |" && fallas=$((fallas + 1))
    grep -nzoP 'catch\s*\([^)]*\)\s*\{\s*\}' "$f" >/dev/null && falla "$f: catch vacío"
  fi
done

if [ -f app/src/main/AndroidManifest.xml ]; then
  grep -nE 'android\.permission\.(INTERNET|READ_MEDIA_IMAGES|READ_EXTERNAL_STORAGE|CAMERA|CALL_PHONE)' app/src/main/AndroidManifest.xml \
    | sed 's|^|· aviso (manifiesto): permiso que debe desaparecer: |'
fi

# Paridad de textos: mismas claves en inglés (values/) y español (values-es/).
for en in app/src/main/res/values/strings*.xml; do
  [ -f "$en" ] || continue
  es="app/src/main/res/values-es/$(basename "$en")"
  claves() { grep -oE '<(string|plurals|string-array) name="[^"]+"' "$1" | grep -v 'translatable="false"' | sed -E 's/.*name="([^"]+)"/\1/' | sort; }
  if [ ! -f "$es" ]; then
    [ "$(basename "$en")" = strings.xml ] || falla "$en no tiene su traducción $es"
    continue
  fi
  d="$(diff <(grep -v 'translatable="false"' "$en" | claves /dev/stdin) <(claves "$es"))"
  [ -z "$d" ] || falla "claves distintas entre $en y $es: $(echo "$d" | grep '^[<>]' | tr '\n' ' ')"
done

echo "Archivos revisados: ${#ARCHIVOS[@]} (cambios desde $BASE)"
if [ "$fallas" -gt 0 ]; then echo "✗ $fallas falla(s)"; exit 1; fi
echo "✔ Sin fallas"
