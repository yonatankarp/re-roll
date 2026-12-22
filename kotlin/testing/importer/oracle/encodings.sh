#!/bin/sh
# Regenerates the encodings fixtures from the oracle: $1 the oracle tree, $2 the fixtures folder, $3 a scratch folder.
set -e
TS=$1; F=$2; W=$3
rm -rf $W && mkdir -p $W/shelf/books $W/clean/books
cp -R $F/plugins $W/shelf/ && cp $F/ember-spells.txt $F/ember-spells.encodings.json $W/shelf/
cd $W/shelf
node $TS/app/cli/import.ts draft --plugin ember-spells --kind spells --input ember-spells.txt --encodings ember-spells.encodings.json --requires fixture > $F/drafted.out.txt
rm -rf $F/drafted && mkdir $F/drafted && cp books/import/ember-spells/spells/* $F/drafted/
D=books/import/ember-spells/spells
sed -i.bak 's/^status: encoded/status: bogus/' $D/glow-bolt.yaml
sed -i.bak 's/^sourceHash: .*/sourceHash: 00000000/' $D/swift-mend.yaml
rm $D/*.bak
node $TS/app/cli/import.ts draft --plugin ember-spells --kind spells --input ember-spells.txt --encodings ember-spells.encodings.json --requires fixture > $F/redrafted.out.txt
cp $D/report.md $F/redrafted.report.md
cp -R $F/plugins $W/clean/ && cp $F/ember-spells.encodings.json $W/clean/ && cd $W/clean
awk '/^Swift Mend$/{p=1} /^Hissing Rebuke$/{p=0} p' $F/ember-spells.txt > one.txt
node $TS/app/cli/import.ts draft --plugin ember-spells --kind spells --input one.txt --encodings ember-spells.encodings.json --requires fixture > /dev/null
cp books/import/ember-spells/spells/report.md $F/clean.report.md
# The check: the drafts' entries as rules files, two changed, and the encodings with a key no spell has.
cd $TS && node encodings-check.ts $F
mkdir -p $W/check/books/encodings $W/check/books/sources $W/check/books/rules/ember-spells $W/check/books/rules/clean
for x in plugins engine package.json node_modules; do ln -s $TS/$x $W/check/$x; done
cp $F/check/encodings.json $W/check/books/encodings/ember-spells.json
cp $F/check/clean.encodings.json $W/check/books/encodings/clean.json
cp $F/ember-spells.txt $W/check/books/sources/ember-spells-spells.txt
awk '/^Hissing Rebuke$/{exit} {print}' $F/ember-spells.txt > $W/check/books/sources/clean-spells.txt
cp -R $F/check/rules $W/check/books/rules/ember-spells/spells
cp -R $F/check/rules $W/check/books/rules/clean/spells
cd $W/check
REROLL=$W/check node $TS/../validate-encodings.ts ember-spells > $F/check/out.txt || true
REROLL=$W/check node $TS/../validate-encodings.ts clean > $F/check/clean.out.txt
REROLL=$W/check SHOW=1 node $TS/../validate-encodings.ts ember-spells > $F/check/out.show.txt || true
REROLL=$W/check SHOW=1 node $TS/../validate-encodings.ts clean > $F/check/clean.out.show.txt
