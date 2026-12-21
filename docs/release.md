# Releasing the desktop game

How the Kotlin desktop game's installers are built and released. `.github/workflows/kotlin-release.yml` does all of
it; its opening comment is the reference, and this page sums it up. The Tauri app this page used to describe, and its
`release.yml`, are deleted (the tag `ts-final` keeps them).

## What a build contains

Compose's packaging builds each installer on its own OS: a DMG for Apple silicon and one for Intel Macs, an MSI for
Windows, and a DEB and an RPM for Linux (built on the oldest supported Ubuntu, so the DEB runs on older systems too).
Locally, `./gradlew :reroll-app:desktop:packageDmg` (or `packageMsi`, `packageDeb`, `packageRpm`) from `kotlin/`
builds the one for your OS.

Each installer carries the shipped content, `plugins/adventures` and `plugins/rules/srd52`, and beside it
`THIRD_PARTY_NOTICES.md` and `kotlin/THIRD_PARTY_LIBRARIES.md` (`kotlin/reroll-app/desktop/build.gradle.kts`). Nothing
from `plugins/systems`, the d6 test packs or `books/` is ever bundled. The player adds their own plugins to the game's
content folder (see the README).

## Third-party notices

`THIRD_PARTY_NOTICES.md` lists the third-party work the game ships beyond its Maven libraries: fonts, art, music and
sounds, the narration voice, the SRD and Concentus, with their licence texts. `./gradlew :reroll-tools:notices:notices`
writes it (`kotlin/reroll-tools/notices`), and its `checkNotices`, part of the Kotlin `check` CI runs, fails while the
checked-in file is stale. The Maven libraries are listed in `kotlin/THIRD_PARTY_LIBRARIES.md`, which
`./gradlew :reroll-app:desktop:notices` writes and `checkNotices` keeps current. `BundledNoticesTest` checks the
installers carry both files as they stand.

## Version

`kotlin/gradle.properties`' `reroll.version` holds the one version.

## Making a release

1. Raise `reroll.version`, and merge to `main`.
2. Tag the commit `kotlin-v<version>` and push the tag. The workflow fails unless the tag matches the version.
3. The workflow builds and tests on each OS, then, in the `release` environment, signs `latest.json` with the update
   key and makes one draft release with the installers, `latest.json` and its signature.
4. Check the draft, then publish it.

Run on a branch (by hand, or through CI's `installers` input), the workflow publishes nothing and never sees the key:
the installers, `latest.json` and its signature are only that run's artifacts, signed with a throwaway key.

## Signing and updates

None of the installers is signed by Apple or Microsoft; the release notes say how to open them. `latest.json` lists
each installer's SHA-256 and size, and is signed with the game's own update key, an Ed25519 key kept as the
`RE_ROLL_UPDATE_KEY` secret of the `release` environment, into `latest.json.sig`. An installed game reads the newest
release's `latest.json` only once that signature checks (`kotlin/docs/ui-slices.md`, "U6 in detail").
