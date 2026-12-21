# Review: Installers: add NSIS and AppImage, or record that they are dropped

| | |
|---|---|
| Ticket | `t-mxx2q4vn-1a22` |
| Rounds | 3 |

## Round 1: 2 blocking, sent back to the build

2026-12-21 13:19:14 UTC · strong (high), opus

The code matches the plan: the installer formats and their MSI/DEB settings are gone, and the release workflow builds, archives and smoke-tests one zip or tar.gz per platform. The update offer now opens the release page, with Platform.LINUX_X64, ThisComputer.showRelease, releasePageOf, the "Download" label and the "page is open" message. The planned tests are rewritten as named. Two things are left: the comment above compose.desktop still describes the DMG/MSI/DEB/RPM build, and the #294 comment, the new issue and closing #294 (AC8) can't be seen in the change.

### Acceptance criteria

- ✓ **AC1**: kotlin-release.yml: four matrix platforms (darwin-aarch64, darwin-x86_64, windows-x86_64, linux-x86_64), each running createDistributable only. The Archive step fails unless dist/ holds exactly one .zip or .tar.gz. The artifacts are archives-*.
- ✓ **AC2**: The Windows smoke step unpacks with Expand-Archive, unsets JAVA_HOME, strips Java from PATH and runs Re-roll/Re-roll.exe under timeout 120. Main.kt's smoke flag quits the game once its window is up.
- ✓ **AC3**: Both macOS runners unpack with ditto -x -k and launch Contents/MacOS/Re-roll. The archives are unsigned like today's DMG, and the release notes describe the Open Anyway step.
- ✓ **AC4**: The ubuntu-22.04 smoke step runs tar -xzf, then xvfb-run Re-roll/bin/Re-roll. The release notes say it works on any distribution.
- ✓ **AC5**: Saves stay in the desktop data folders, which don't depend on the install path. The archive carries only resources/common.
- ✓ **AC6**: publish and preview need the installers job. fail-fast is false, but any failed matrix job still blocks them.
- ✓ **AC7**: The smoke step checks THIRD_PARTY_NOTICES.md and THIRD_PARTY_LIBRARIES.md under each OS's resources/common. appResourcesRootDir still comes from the packs sync.
- ✗ **AC8**: Plan step 10 (the gh issue work) isn't visible in the change and couldn't be checked.
- ✓ **AC9**: The diff shown is against main, which also contains the Kotlin branch's own deletions. No change to release.yml, app/ or engine/ belongs to this ticket on top of claude/kotlin-rewrite.

### Planned tests

- ✓ **InstallUpdateTest rewritten**: InstallUpdateTest.kt: 'the release page of the update chosen is shown', 'a release page shown is told as handed over', 'a page the system cannot open is told with what it said'. The downloads-nothing test was dropped because download was removed, as the plan allows.
- ✓ **CheckForUpdateTest LINUX_X64**: CheckForUpdateTest.kt:80 uses Platform.LINUX_X64.
- ✓ **ThisComputerTest rewritten**: The platform-mapping test with Linux amd64 → LINUX_X64, 'the release page is opened with the system's opener', the non-zero and cannot-start failure tests, and 'releasePageOf rejects a url that is not a release download'.
- ✓ **github-releases LatestJson tests/fixtures**: LatestJsonTest uses LINUX_X64 and linux-x86_64.tar.gz URLs.
- ✓ **ui-compose update view tests and fixtures**: The Updates.kt fixture has DOWNLOAD and PAGE_OPENED. UpdateHolderTest and UpdatePicturesTest use the download-page wording.

### Blocking

- **AC8: the #294 comment, the new issue for the leftovers and closing #294 aren't shown**: Plan step 10 opens (or reuses) an issue for the licence field and the narration notices, comments the decision on #294 with a link to it, and closes #294. The change shows none of this, and the review couldn't check GitHub. Do these steps, and put the issue numbers in the merge commit, before the ticket counts as done.
- **AC8 is missing**: Plan step 10 (the gh issue work) isn't visible in the change and couldn't be checked.

### Suggestions

- **The comment above compose.desktop still describes the DMG/MSI/DEB/RPM build** (`kotlin/reroll-app/desktop/build.gradle.kts`): Lines 200–202 still say packageDistributionForCurrentOS builds a DMG, an MSI, a DEB and an RPM. Plan step 1 says to rewrite this comment: createDistributable builds the app folder with its runtime bundled, the release zips it (tars it on Linux), and it is unsigned. Also, targetFormats was removed entirely rather than set to targetFormats(). That is harmless because the release only runs createDistributable, but the build can still make installers by hand. The README on this branch also still points at packageDmg/packageMsi/packageDeb/packageRpm.
- **Older parts of the U6 text still describe the installer handover** (`kotlin/docs/ui-slices.md`): Around lines 2104–2110 the doc still describes `open` mounting the DMG, `msiexec` and `xdg-open` on the DEB/RPM as the update flow, while line 2054 describes the new archives. Mark that older text as replaced by #294, or rewrite it to describe opening the release page in the browser.

## Round 1: 1 blocking, sent back to the build

2026-12-21 14:44:11 UTC · strong (high), opus

The Kotlin side does what the plan asks. No installer formats are left in nativeDistributions, a reroll.smoke start-up exit was added, the update flow now opens the release page (LINUX_X64, showRelease, Tampered and download removed), and kotlin-release.yml builds, archives, checks and smoke-tests one archive on each of the four platforms before preview or publish runs. Some leftovers remain: a stale packaging comment in build.gradle.kts, stale docs and README text, and #294's issue work, which I can't see in the change.

### Acceptance criteria

- ✓ **AC1**: kotlin-release.yml has a four-entry matrix (darwin-aarch64, darwin-x86_64, windows-x86_64, linux-x86_64), each running createDistributable. The Archive step fails unless dist/ holds exactly one .zip or .tar.gz. build.gradle.kts has no targetFormats.
- ✓ **AC2**: The smoke step on Windows unpacks with Expand-Archive and runs Re-roll/Re-roll.exe under timeout 120, with JAVA_HOME unset and java/jdk entries removed from PATH.
- ✓ **AC3**: On macOS the smoke step unpacks with ditto -x -k and runs Re-roll.app/Contents/MacOS/Re-roll. The archive is unsigned, like the earlier DMG, and the release notes describe the Open Anyway step. A manual Gatekeeper check is listed as a pre-release step.
- ✓ **AC4**: The Linux archive is a tar.gz of the Re-roll folder. The smoke step runs xvfb-run Re-roll/bin/Re-roll. The release notes say it works on any distribution.
- ✓ **AC5**: Saves stay in the desktop data folders, which the archive does not hold (appResourcesRootDir is the packs dir). The existing desktop jvmTest suite covers this.
- ✓ **AC6**: preview and publish both `needs: [version, installers]`. The build, archive check and smoke test each fail their job.
- ✓ **AC7**: The smoke step runs test -f on THIRD_PARTY_NOTICES.md and THIRD_PARTY_LIBRARIES.md under each OS's resources/common. Packs still come from appResourcesRootDir as before.
- ✗ **AC8**: Nothing in the change shows the #294 comment, the new or linked issue, or #294 being closed. The plan does these with gh after merging, and I could not check the issue's state.
- ✓ **AC9**: The diff shown is against main, so it includes the Kotlin branch's earlier removal of the TS and Tauri files. Nothing in this ticket's Kotlin and workflow changes touches release.yml, app/ or engine/. The plan checks this with git diff against origin/claude/kotlin-rewrite.

### Planned tests

- ✓ **InstallUpdateTest (release page shown, handed over, xdg-open failure)**: InstallUpdateTest.kt uses Computer(opened = Result.failure(IllegalStateException("xdg-open was not found"))) and expects Installed.Failed. ReleaseSource.download was removed, so dropping the downloads-nothing test follows the plan.
- ✓ **CheckForUpdateTest LINUX_X64**: CheckForUpdateTest.kt line 80 uses Platform.LINUX_X64.
- ✓ **ThisComputerTest (platforms, opener command, non-zero, cannot start, releasePageOf rejects)**: ThisComputerTest.kt has the platform table with Linux amd64 mapped to LINUX_X64, showRelease command tests, the xdg-open failure, and 'releasePageOf rejects a url that is not a release download'.
- ✓ **github-releases LatestJson tests and fixtures**: LatestJsonTest uses LINUX_X64 and linux-x86_64.tar.gz. LatestJson.kt maps it to "linux-x86_64".
- ✓ **ui-compose update offer tests and fixtures**: fixtures/Updates.kt sets DOWNLOAD="Download" and PAGE_OPENED. UpdateOfferTest, UpdateHolderTest and UpdatePicturesTest use HandedOver and Failed. No Tampered branch is left.

### Blocking

- **AC8 is missing**: Nothing in the change shows the #294 comment, the new or linked issue, or #294 being closed. The plan does these with gh after merging, and I could not check the issue's state.

### Suggestions

- **Comment above compose.desktop still describes DMG/MSI/DEB/RPM via packageDistributionForCurrentOS** (`kotlin/reroll-app/desktop/build.gradle.kts`): Plan step 1 says to rewrite this comment to say that createDistributable builds the app folder with its runtime bundled (build/compose/binaries/main/app/), and that the release zips or tars it unsigned. Lines 200–202 still name packageDistributionForCurrentOS and the four installer formats, which no longer exist.
- **Docs and README still describe installers that are downloaded and hash-checked** (`kotlin/docs/architecture.md`): Lines 101 and 146 of architecture.md still say installers are downloaded and their hashes checked. The root README tells readers to run packageDmg, packageMsi, packageDeb or packageRpm. The ci.yml `installers` input text says 'installers'. Plan step 9 asks for the archives and the browser-based update to be described instead.

## Round 2: 1 blocking, sent back to the build

2026-12-21 15:16:06 UTC · strong (high), opus

The code and workflow changes do what the plan asks. The Kotlin release builds four archives with createDistributable: three zips and one tar.gz. Each is checked to be the only file in dist/, then unpacked and smoke-tested with Java removed from the environment. The update offer now opens the release page instead of downloading. Two things from last round are still open: the stale descriptions in the Gradle comment, the README and the docs, and AC8, which has nothing in the change showing the #294 comment, the follow-up issue or #294 being closed.

### Acceptance criteria

- ✓ **AC1**: kotlin-release.yml installers matrix has four entries: darwin-aarch64, darwin-x86_64, windows-x86_64 and linux-x86_64. Each runs createDistributable. The Archive step fails unless dist/ holds exactly one .zip or .tar.gz. preview and publish download the archives-* artifacts.
- ✓ **AC2**: The Windows smoke step unpacks with Expand-Archive and runs Re-roll/Re-roll.exe under timeout 120, with JAVA_HOME unset and Java dropped from PATH.
- ✓ **AC3**: The macOS smoke steps unpack with ditto -x -k and run Re-roll.app/Contents/MacOS/Re-roll. The archives are unsigned like today's DMG, and the release notes describe the same Open Anyway step.
- ✓ **AC4**: The ubuntu-22.04 smoke step unpacks with tar -xzf and runs xvfb-run on Re-roll/bin/Re-roll. It needs no DEB or RPM tooling.
- ✓ **AC5**: Saves stay in the desktop data folders, which don't depend on where the app is unpacked. The archive carries only the resources/common content. Covered by :reroll-app:desktop:jvmTest.
- ✓ **AC6**: publish and preview both have needs: [version, installers], so a failed build, archive check or smoke test on any OS blocks them.
- ✓ **AC7**: The smoke step runs test -f on THIRD_PARTY_NOTICES.md and THIRD_PARTY_LIBRARIES.md in each OS's resources/common folder. appResourcesRootDir still comes from the packs Sync.
- ✗ **AC8**: Nothing in the change shows the comment on #294, the new or linked issue for the licence-field and narration-notice items, or #294 being closed. The plan does these with gh, and I could not check the issue's state from here.
- ✓ **AC9**: The diff shows release.yml and the Tauri files deleted only because it is taken against main. The Kotlin branch, which is this ticket's base, already lacks release.yml (the worktree has only ci.yml and kotlin-release.yml). This ticket's own changes touch no TypeScript or Tauri files.

### Planned tests

- ✓ **InstallUpdateTest (release page shown, handed over, xdg-open failure)**: InstallUpdateTest.kt with the Computer fixture: the page shown, HandedOver, and an xdg-open failure told as Installed.Failed. The downloads-nothing test was dropped because ReleaseSource.download was removed, as the plan allows.
- ✓ **CheckForUpdateTest LINUX_X64**: CheckForUpdateTest.kt uses Platform.LINUX_X64.
- ✓ **ThisComputerTest (platforms, opener command, non-zero, cannot start, releasePageOf rejects)**: ThisComputerTest.kt has the platform table (Linux amd64 → LINUX_X64), the showRelease opener command, the non-zero and cannot-start failures, and the releasePageOf rejection test.
- ✓ **github-releases LatestJson tests and fixtures**: LatestJsonTest and LatestJson.kt map linux-x86_64 to LINUX_X64.
- ✓ **ui-compose update offer tests and fixtures**: fixtures/Updates.kt uses the Download label and the page-opened message. UpdateOfferTest, UpdateHolderTest and UpdatePicturesTest use HandedOver and Failed. No Tampered branch is left.

### Previous round

- ● still open (suggestion): **Comment above compose.desktop still describes DMG/MSI/DEB/RPM via packageDistributionForCurrentOS**: Lines 200–202 of build.gradle.kts still name packageDistributionForCurrentOS and a DMG, MSI, DEB and RPM.
- ● still open (suggestion): **Docs and README still describe installers that are downloaded and hash-checked**: Three places still describe installers. kotlin/docs/architecture.md lines 146 and 1783 say an installer is downloaded and its hash checked. README.md line 19 and docs/release.md lines 9–11 still name packageDmg, packageMsi, packageDeb and packageRpm. ci.yml's installers input and comments still say 'installers'.
- ● still open (blocking): **AC8 is missing**: Still nothing showing the #294 comment, the linked issue for the licence-field and narration-notice items, or #294 being closed.

### Blocking

- **AC8 is missing**: Nothing in the change shows the #294 comment, the new or linked issue, or #294 being closed. The plan does these with gh after merging, and I could not check the issue's state.

### Suggestions

- **Comment above compose.desktop still describes DMG/MSI/DEB/RPM via packageDistributionForCurrentOS** (`kotlin/reroll-app/desktop/build.gradle.kts`): Plan step 1 says to rewrite this comment to say that createDistributable builds the app folder with its runtime bundled (build/compose/binaries/main/app/), and that the release zips or tars it unsigned. Lines 200–202 still name packageDistributionForCurrentOS and the four installer formats, which no longer exist.
- **Docs and README still describe installers that are downloaded and hash-checked** (`kotlin/docs/architecture.md`): Lines 101 and 146 of architecture.md still say installers are downloaded and their hashes checked. The root README tells readers to run packageDmg, packageMsi, packageDeb or packageRpm. The ci.yml `installers` input text says 'installers'. Plan step 9 asks for the archives and the browser-based update to be described instead.
