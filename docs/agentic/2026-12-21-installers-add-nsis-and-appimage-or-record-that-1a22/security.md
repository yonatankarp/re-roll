# Security review: Installers: add NSIS and AppImage, or record that they are dropped

| | |
|---|---|
| Ticket | `t-mxx2q4vn-1a22` |
| Rounds | 1 |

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
