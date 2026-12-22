#!/usr/bin/env bash
# Writes dist/latest.json for the Kotlin game's archives in dist/ (Re-roll-<version>-<platform>.zip or .tar.gz): each
# one's download link on the <tag> release, its SHA-256 and its size. Then signs the file's exact bytes with the
# Ed25519 key in <key.pem> into dist/latest.json.sig (raw, 64 bytes) and checks that signature back. An installed game
# reads nothing in latest.json until latest.json.sig checks against the public key built into it, and offers a
# release only as that signed file lists it (kotlin/docs/ui-slices.md, "U6 in detail").
#
#   latest-json.sh <key.pem> <version> <tag>
set -euo pipefail
key=$1
version=$2
tag=$3

platforms='{}'
for file in dist/Re-roll-*.zip dist/Re-roll-*.tar.gz; do
  name=${file##*/}
  platform=${name#Re-roll-"$version"-}
  platform=${platform%.tar.gz}
  platform=${platform%.zip}
  sha256=$(sha256sum "$file" | cut -d' ' -f1)
  size=$(stat -c %s "$file")
  url="https://github.com/$GITHUB_REPOSITORY/releases/download/$tag/$name"
  platforms=$(jq -c --arg p "$platform" --arg u "$url" --arg h "$sha256" --argjson s "$size" \
    '. + {($p): {url: $u, sha256: $h, size: $s}}' <<< "$platforms")
done
jq -n --arg v "$version" --argjson p "$platforms" '{version: $v, platforms: $p}' > dist/latest.json

openssl pkeyutl -sign -rawin -inkey "$key" -in dist/latest.json -out dist/latest.json.sig
openssl pkey -in "$key" -pubout -out "$RUNNER_TEMP/update-key.pub"
openssl pkeyutl -verify -rawin -pubin -inkey "$RUNNER_TEMP/update-key.pub" -in dist/latest.json -sigfile dist/latest.json.sig
cat dist/latest.json
