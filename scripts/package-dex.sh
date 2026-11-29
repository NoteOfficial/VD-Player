#!/usr/bin/env bash
set -euo pipefail

OUT_DIR="${1:-dist}"
mkdir -p "$OUT_DIR"
DEX_PATH="$(find app/build/intermediates/dex/release -type f -name 'classes.dex' -print -quit 2>/dev/null || true)"
if [[ -z "$DEX_PATH" || ! -s "$DEX_PATH" ]]; then
  echo "ERROR: Release classes.dex not found or empty." >&2
  exit 1
fi
# DEX magic is 'dex\n' followed by version digits and NUL.
MAGIC="$(head -c 4 "$DEX_PATH" | od -An -t x1 | tr -d ' \n')"
if [[ "$MAGIC" != "6465780a" ]]; then
  echo "ERROR: classes.dex does not have valid DEX magic." >&2
  exit 1
fi
cp "$DEX_PATH" "$OUT_DIR/classes.dex"
cat > "$OUT_DIR/access" <<'JSON'
{
  "package": "TK OFFICIAL Cyber Dialog",
  "format": "configuration",
  "version": "1.0.0",
  "description": "Configuration metadata for the standalone dialog showcase."
}
JSON
cat > "$OUT_DIR/hook" <<'JSON'
{
  "format": "configuration-only",
  "purpose": "UI integration notes",
  "execution": "disabled",
  "note": "This file does not execute hooks, inject code, or modify third-party applications."
}
JSON
python3 - "$OUT_DIR" <<'PY'
import os, sys, zipfile
out = sys.argv[1]
files = ['access', 'classes.dex', 'hook']
for name in files:
    p = os.path.join(out, name)
    if not os.path.isfile(p) or os.path.getsize(p) == 0:
        raise SystemExit(f'Missing or empty output: {name}')
zip_path = os.path.join(out, 'TK_OFFICIAL_CYBER_DIALOG.zip')
with zipfile.ZipFile(zip_path, 'w', compression=zipfile.ZIP_DEFLATED) as z:
    for name in files:
        z.write(os.path.join(out, name), arcname=name)
with zipfile.ZipFile(zip_path) as z:
    names = z.namelist()
    if names != files:
        raise SystemExit(f'ZIP entries incorrect: {names}')
print(f'Package created: {zip_path}')
print('ZIP contents: access, classes.dex, hook')
PY
