# Security review: Installers: add NSIS and AppImage, or record that they are dropped

| | |
|---|---|
| Ticket | `t-mxx2q4vn-1a22` |
| Rounds | 3 |

## Round 1: passed

2026-12-21 18:57:13 UTC · strong (high), opus

From a security standpoint, this change is safe to ship. The update key is still used only in the tag-gated release environment, and branch runs still use a throwaway key. The new archive and smoke-test steps only interpolate matrix values and the version from gradle.properties, and the game no longer downloads or runs an installer. The only thing I'd tighten is that the release-page URL from the signed latest.json goes to the system opener without a check that it points to GitHub over HTTPS.

### Trigger

- .github/workflows/kotlin-release.yml: -# with the game's own update key, an Ed25519 key kept as the RE_ROLL_UPDATE_KEY secret of the release environment, into
- .github/workflows/kotlin-release.yml: +# own update key, an Ed25519 key kept as the RE_ROLL_UPDATE_KEY secret of the release environment, into
- .github/workflows/kotlin-release.yml: +      # keeps what the app needs: ditto a Mac bundle's links and permissions, tar Linux's executable bits.
- kotlin/reroll-app/desktop/src/jvmTest/kotlin/com/yonatankarp/reroll/desktop/ThisComputerTest.kt: -import java.nio.file.attribute.PosixFilePermission
- kotlin/reroll-app/desktop/src/jvmTest/kotlin/com/yonatankarp/reroll/desktop/ThisComputerTest.kt: -        Files.getPosixFilePermissions(folder) == setOf(PosixFilePermission.OWNER_READ, PosixFilePermission.OWNER_WRITE,
- reviewer: The change adds a shell smoke step to the release workflow, changes latest-json.sh, and has the desktop app start the system opener (open, explorer, xdg-open) on a URL taken from signed latest.json.

### Suggestions

- **Release-page URL from latest.json goes to open/explorer/xdg-open without a scheme or host check** (`kotlin/reroll-app/desktop/src/jvmMain/kotlin/com/yonatankarp/reroll/desktop/ThisComputer.kt:24`): `showRelease` builds the command `[open|explorer|xdg-open, releasePageOf(installer.url)]`. `releasePageOf` only checks that the URL contains "/releases/download/". Before this change the URL passed through `GitHubReleases.fetched`, which rejects anything that isn't HTTPS on github.com or a GitHub download host (`onGitHub`). Now nothing checks it before the system opener gets it. Someone holding the release key could therefore sign a latest.json whose url is, for example, `file:///Applications/X.app/releases/download/a` or a non-HTTPS, non-GitHub address, and the player's click on Download would open that local file, app or foreign page through the OS opener. This needs the signing key, so it is defence in depth, not a reachable exploit today. — Fix: In `releasePageOf` (or in `showRelease`), parse the URL with `java.net.URI` and require `onGitHub`-style trust (scheme https, host github.com) before handing it to the opener. A failed check should become `Installed.Failed`.

## Round 1: passed

2026-12-21 23:00:44 UTC · strong (high), opus

I found nothing blocking, so this is safe to ship from a security view. The workflow changes keep the signing key in the tag-only `publish` job, and the shell steps only expand values the repository controls. The one weak spot is defence in depth: the archive URL from the signed latest.json now goes to the system opener after only a substring check. Exploiting that needs the release signing key.

### Trigger

- .github/workflows/kotlin-release.yml: -# with the game's own update key, an Ed25519 key kept as the RE_ROLL_UPDATE_KEY secret of the release environment, into
- .github/workflows/kotlin-release.yml: +# own update key, an Ed25519 key kept as the RE_ROLL_UPDATE_KEY secret of the release environment, into
- .github/workflows/kotlin-release.yml: +      # keeps what the app needs: ditto a Mac bundle's links and permissions, tar Linux's executable bits.
- kotlin/docs/ui-slices.md: -credentials. Its mutation pass planted 14 defects, each alone, and each was killed by the test written for it: the
- kotlin/docs/ui-slices.md: +a body given up let go of so the line stops sending), and one that a redirect's wait keeps within the deadline; `publis
- reviewer: It changes the release workflow (shell steps, PATH handling, artifacts going to signing) and hands a URL from latest.json to the system opener (open/explorer/xdg-open).

### Suggestions

- **URL from latest.json reaches open/explorer/xdg-open with no scheme or host check now that download() and its onGitHub check are gone** (`kotlin/reroll-app/desktop/src/jvmMain/kotlin/com/yonatankarp/reroll/desktop/ThisComputer.kt:33`): Before this change, each installer URL was fetched only if `trusted(url)` passed (HTTPS on github.com or GitHub's asset hosts). Now `showRelease` hands `releasePageOf(update.installer.url)` straight to the system opener as its argument, and `releasePageOf` only checks that the string contains "/releases/download/". A latest.json signed with the release key could list a URL like `smb://host/releases/download/x` or `file:///…/releases/download/x`. A value starting with `-` could also be read by `open` or `xdg-open` as an option. Pressing Download would then mount a remote share, open a local file or app, or pass options to the opener, not open a GitHub page. Signing latest.json needs the Ed25519 release key, and anyone holding it could ship a malicious archive anyway, so this hardens against a narrow case rather than fixing a reachable hole. — Fix: Before building the command, parse the URL with java.net.URI. Require `scheme == "https"`, host `github.com` and a path of the form `/<owner>/<repo>/releases/download/<tag>/<file>`, ideally the game's own repository. Build the page URL from those parsed parts, so the opener only ever gets an `https://github.com/.../releases/tag/<tag>` address. The checks could also run when latest.json is parsed (reusing `onGitHub`).

## Round 1: passed

2026-12-22 08:08:53 UTC · strong (high), opus

This change is safe to ship. The release workflow only gives the signing key to the `publish` job. The new archive and smoke-test steps use only fixed matrix values and the committed version, and the game reads nothing in `latest.json` until its signature checks against the built-in key. One suggestion: since the download path was removed, the address read from `latest.json` reaches the system's opener without the HTTPS-and-GitHub check that the old path had.

### Trigger

- .github/workflows/kotlin-release.yml: -# with the game's own update key, an Ed25519 key kept as the RE_ROLL_UPDATE_KEY secret of the release environment, into
- .github/workflows/kotlin-release.yml: +# own update key, an Ed25519 key kept as the RE_ROLL_UPDATE_KEY secret of the release environment, into
- .github/workflows/kotlin-release.yml: +      # keeps what the app needs: ditto a Mac bundle's links and permissions, tar Linux's executable bits.
- kotlin/docs/ui-slices.md: -credentials. Its mutation pass planted 14 defects, each alone, and each was killed by the test written for it: the
- kotlin/docs/ui-slices.md: +a body given up let go of so the line stops sending), and one that a redirect's wait keeps within the deadline; `publis
- reviewer: It changes release CI shell steps (archive, unpack, PATH editing) and passes a url from latest.json to the system opener (open, explorer, xdg-open) as a process argument.

### Suggestions

- **Address from latest.json reaches open/explorer/xdg-open without the HTTPS/GitHub host check** (`kotlin/reroll-app/desktop/src/jvmMain/kotlin/com/yonatankarp/reroll/desktop/ThisComputer.kt:32`): `showRelease` passes `releasePageOf(update.installer.url)` straight to `open`, `explorer` or `xdg-open`. `releasePageOf` only requires the text `/releases/download/` somewhere in the address, and `installerOf` in LatestJson.kt accepts any non-blank url. The removed download path ran every address through `GitHubReleases.onGitHub` (HTTPS on github.com or GitHub's download hosts), and nothing runs it now. An attacker would first need a `latest.json` signed with the release key, so there is no direct exploit today. But a leaked key or a signing mistake could make the game open, for example, `file:///…/releases/download/x/evil.exe`, `\\attacker\share\releases\download\…` (`explorer` opens or runs it) or a custom URL scheme handler. Before this change the same key could only point to addresses on GitHub. — Fix: In `releasePageOf` (or in `installerOf`), parse the address as a URI and require the https scheme, the host github.com, and a path of the form /<owner>/<repo>/releases/download/<tag>/<file>. You could also require the owner/repo to be this game's. Then rebuild the page address from those parsed parts instead of editing the string.
