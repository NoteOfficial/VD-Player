#!/usr/bin/env bash
set -euo pipefail
OUT="${1:-dist}"
mkdir -p "$OUT"
DEX="$(find app/build/intermediates/dex/release -type f -name classes.dex -print -quit 2>/dev/null || true)"
if [[ -z "$DEX" || ! -s "$DEX" ]]; then echo 'No release classes.dex found' >&2; exit 1; fi
MAGIC="$(head -c 4 "$DEX" | od -An -t x1 | tr -d ' \n')"
[[ "$MAGIC" == '6465780a' ]] || { echo 'Invalid DEX magic' >&2; exit 1; }
cp "$DEX" "$OUT/classes.dex"
cat > "$OUT/access" <<'JSON'
{"name":"TK OFFICIAL Cyber Dialog","format":"config","version":"1.0.0","note":"Metadata only; no injection or hook execution."}
JSON
cat > "$OUT/hook" <<'JSON'
{"type":"ui-configuration","enabled":false,"note":"Configuration/documentation only. No executable hooking or third-party app modification."}
JSON
python3 - "$OUT" <<'PY'
import os,sys,zipfile
out=sys.argv[1]; names=['access','classes.dex','hook']
for n in names:
 p=os.path.join(out,n)
 if not os.path.isfile(p) or os.path.getsize(p)==0: raise SystemExit('Missing/empty '+n)
zpath=os.path.join(out,'TK_OFFICIAL_CYBER_DIALOG.zip')
with zipfile.ZipFile(zpath,'w',zipfile.ZIP_DEFLATED) as z:
 for n in names: z.write(os.path.join(out,n),n)
with zipfile.ZipFile(zpath) as z:
 if z.namelist()!=names: raise SystemExit('Unexpected ZIP contents: '+str(z.namelist()))
print('Created and validated',zpath)
PY
