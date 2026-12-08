#!/usr/bin/env bash
# Writes dist/latest.json for the Kotlin game's installers in dist/ (Re-roll-<version>-<platform>.<format>): each
# one's download link on the <tag> release, its SHA-256 and its size. Then signs the file's exact bytes with the
# Ed25519 key in <key.pem> into dist/latest.json.sig (raw, 64 bytes) and checks that signature back. An installed game
# reads nothing in latest.json until latest.json.sig checks against the public key built into it, and runs an
# installer only once its SHA-256 and size are the ones listed (kotlin/docs/ui-slices.md, "U6 in detail").
#
#   latest-json.sh <key.pem> <version> <tag>
set -euo pipefail
key=$1
version=$2
tag=$3

platforms='{}'
for file in dist/Re-roll-*; do
  name=${file##*/}
  format=${name##*.}
  platform=${name#Re-roll-"$version"-}
  platform=${platform%.*}
  case $format in deb | rpm) platform=$platform-$format ;; esac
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
