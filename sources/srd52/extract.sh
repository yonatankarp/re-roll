#!/usr/bin/env bash
# Writes text/*.txt from the SRD 5.2.1 PDF: each page's left column, then its right, so stat blocks and spells read
# in order. The legal and contents pages (1-4) keep their layout instead. Needs pdftotext (poppler).
# Usage: sources/srd52/extract.sh path/to/SRD_CC_v5.2.1.pdf
set -euo pipefail

pdf=${1:?usage: extract.sh SRD_CC_v5.2.1.pdf}
expected=8974902d109d6e63672d7c490bde9ccf052410503d9cfa768237154fbc5e3d87
actual=$(shasum -a 256 "$pdf" | cut -d' ' -f1)
if [ "$actual" != "$expected" ]; then
  echo "SHA-256 $actual is not SRD 5.2.1's $expected" >&2
  exit 1
fi

out="$(cd "$(dirname "$0")" && pwd)/text"
rm -rf "$out"
mkdir -p "$out"

# Page width 594 pt, height 783 pt; the columns meet at 297.
page() {
  local p=$1
  printf '=== page %d ===\n' "$p"
  if [ "$p" -le 4 ]; then
    pdftotext -layout -f "$p" -l "$p" "$pdf" -
  else
    pdftotext -f "$p" -l "$p" -x 0 -y 0 -W 297 -H 783 "$pdf" -
    pdftotext -f "$p" -l "$p" -x 297 -y 0 -W 297 -H 783 "$pdf" -
  fi
}

section() {
  local name=$1 first=$2 last=$3 p
  for ((p = first; p <= last; p++)); do page "$p"; done | tr -d '\f' > "$out/$name.txt"
}

section 00-legal-and-contents 1 4
section 01-playing-the-game 5 18
section 02-character-creation 19 27
section 03-classes 28 82
section 04-character-origins 83 86
section 05-feats 87 88
section 06-equipment 89 103
section 07-spells 104 175
section 08-rules-glossary 176 191
section 09-gameplay-toolbox 192 203
section 10-magic-items 204 253
section 11-monsters-and-animals 254 364
