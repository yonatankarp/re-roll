# Review: Installers: add NSIS and AppImage, or record that they are dropped

| | |
|---|---|
| Ticket | `t-mxx2q4vn-1a22` |
| Rounds | 19 |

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

## Round 1: 4 blocking, sent back to the build

2026-12-21 15:27:28 UTC · strong (high), opus

The code, workflow and script changes do what the plan describes. Each OS now gets one zip or tar.gz, built and smoke-tested on that OS. Installer formats are gone, the update offer opens the release page, and nothing in TypeScript or Tauri changed. Two things block it: nothing shows that the #294 comment and close (AC8) were done, and the committed update screenshots weren't re-recorded after the offer's text changed. The generated class docs and parts of the hand-written docs still describe the old installer updater.

### Acceptance criteria

- ✓ **AC1**: kotlin-release.yml: every matrix entry runs createDistributable. The Archive step writes one .zip (macOS/Windows) or .tar.gz (Linux) per platform and fails unless dist/ holds exactly one such file. build.gradle.kts no longer sets targetFormats, and the uploads are archives-*. The platforms are the same four as before.
- ✓ **AC2**: The Windows smoke step unpacks with Expand-Archive and runs Re-roll/Re-roll.exe under timeout 120, with JAVA_HOME unset and Java dropped from PATH. Main.kt's reroll.smoke makes the game exit after 5s.
- ✓ **AC3**: The macOS smoke steps unpack with ditto -x -k and run Re-roll.app/Contents/MacOS/Re-roll. The app stays unsigned like the DMG, and the release notes keep the same Open Anyway steps.
- ✓ **AC4**: The ubuntu-22.04 smoke step runs tar -xzf, then xvfb-run Re-roll/bin/Re-roll. The release notes say it works on any distribution.
- ✓ **AC5**: Save and settings locations are unchanged, and the archive carries only the packs resources. The existing desktop jvmTest suite covers the save folders, as the plan intends.
- ✓ **AC6**: Archive and smoke steps run in the installers job, and publish/preview still need it, so a failure on any OS publishes nothing.
- ✓ **AC7**: The smoke step checks THIRD_PARTY_NOTICES.md and THIRD_PARTY_LIBRARIES.md under each OS's resources/common folder. The packs Sync that bundles content and narration is unchanged.
- ✗ **AC8**: Nothing in the change shows the #294 comment, the leftovers issue or the close (plan step 10), and I couldn't check them.
- ✓ **AC9**: The diff doesn't touch release.yml, app/, engine/ or any TypeScript.

### Planned tests

- ✓ **InstallUpdateTest: the release page of the update chosen is shown**: InstallUpdateTest checks that computer.shown == listOf(update).
- ✓ **InstallUpdateTest: a release page shown is told as handed over**: InstallUpdateTest
- ✓ **InstallUpdateTest: a page the system cannot open is told with what it said**: InstallUpdateTest uses Computer(opened = failure("xdg-open was not found")) and expects Installed.Failed.
- ✓ **InstallUpdateTest: choosing an update downloads nothing**: Dropped as the plan allows, because ReleaseSource.download was removed.
- ✓ **InstallUpdateTest: delete tampered and download-failure tests**: Both deleted.
- ✓ **CheckForUpdateTest: LINUX_X64 in 'a release with no installer for this machine offers nothing'**: CheckForUpdateTest updated.
- ✓ **ThisComputerTest: each system is told its platform**: Covers macOS aarch64/x86_64, Windows amd64/aarch64, Linux amd64→LINUX_X64, Linux aarch64→null and FreeBSD.
- ✓ **ThisComputerTest: the release page is opened with the system's opener**: Checks open, explorer and xdg-open each with the tag page URL.
- ✓ **ThisComputerTest: an opener that answers non-zero fails with what it answered**: Linux opener answering 3 gives "xdg-open answered 3".
- ✓ **ThisComputerTest: an opener that cannot start fails with its message**: Present.
- ✓ **ThisComputerTest: releasePageOf rejects a url that is not a release download**: assertFailsWith<IllegalArgumentException>
- ✓ **github-releases tests and JSON fixtures updated to linux-x86_64**: LatestJsonTest uses .zip/.tar.gz and LINUX_X64. GitHubReleasesTest's download tests were rewritten against latest().
- ✓ **ui-compose fixtures/Updates.kt urls to .zip/.tar.gz**: RE_ROLL_1_2 now points at a .zip.
- ≠ **Update offer view tests and recorded fixtures updated to new text**: UpdateOfferTest, UpdateHolderTest, R2ReadAloudTest and UpdatePicturesTest use the new text, but the committed baseline PNGs (update-offered/installing/refused-*) weren't re-recorded.

### Blocking

- **Update screenshot baselines not re-recorded after the offer's text changed** (`kotlin/reroll-adapters/input/ui-compose/src/jvmTest/screenshots/`): UpdatePicturesTest compares update-offered-*, update-installing-* and update-refused-* with committed PNGs when CI verifies. This change rewrites every one of those screens: the body text, the Install→Download label, "Opening the page of…", and "The download page couldn't be opened." The diff has no binary changes to those PNGs. Plan step 6 says to update the view's recorded fixtures, so CI's picture check will fail. Re-record them the CI way (on Linux) and commit them.
- **AC8 / R10 / R11 GitHub issue work not shown**: Plan step 10 has two parts. First, open or reuse an issue for the licence-field and narration-notice leftovers. Second, comment on #294 with the decision and that link, then close #294. Nothing in the change shows either was done, and I couldn't check with gh. It has to happen, and be confirmed with `gh issue view 294 --json state,comments`, before the ticket counts as done.
- **AC8 is missing**: Nothing in the change shows the #294 comment, the leftovers issue or the close (plan step 10), and I couldn't check them.
- **Update offer view tests and recorded fixtures updated to new text is changed**: UpdateOfferTest, UpdateHolderTest, R2ReadAloudTest and UpdatePicturesTest use the new text, but the committed baseline PNGs (update-offered/installing/refused-*) weren't re-recorded.

### Suggestions

- **Docs still describe the old installer updater; the ThisMachine table row lost two columns** (`kotlin/docs/architecture.md`): In the edited ThisMachine row (~line 1872), the `built | [U6 in detail][u6]` columns are gone, so the row has fewer cells than the table. The ReleaseSource row still lists `download`/`Downloaded`. These are stale too: docs/classes/* (handOver, download, Downloaded, LINUX_X64_DEB), engine-slices.md §50 (lines 11390-11394), and ui-slices.md lines 2096-2110, 2172 and 4688, which still quote "Install it now? The game closes while the installer runs." and describe msiexec/DMG hand-over. Run `:reroll-tools:architecture:generate` and fix the hand-written U6 bullets.
- **Tests for the still-used opened()/opening() helpers were deleted** (`kotlin/reroll-app/desktop/src/jvmTest/kotlin/com/yonatankarp/reroll/desktop/ThisComputerTest.kt`): `an opener that ends at once is heard answering whether it worked` and `the system's installer runs with its output let go` covered `opened` and `opening`. `showRelease` still uses both, and neither changed. The plan's list of rewritten tests doesn't name them, but nothing replaces them, so that coverage is lost. Keep both, renamed for the opener.
- **Windows non-zero exit is ignored, which differs from the plan** (`kotlin/reroll-app/desktop/src/jvmMain/kotlin/com/yonatankarp/reroll/desktop/ThisComputer.kt`): The plan said to fail on any non-zero exit. The code ignores non-zero answers on Windows, with a comment that explorer returns 1 even when the page opened. That's a reasonable, tested departure. Mention it in the merge or the plan notes so it isn't taken for a slip.
- **New HandedOver → OK → Quiet path is untested** (`kotlin/reroll-adapters/input/ui-compose/src/commonMain/kotlin/com/yonatankarp/reroll/ui/update/UpdateHolder.kt`): `later()` now puts away the HandedOver letter. No UpdateHolderTest or UpdateOfferTest checks that pressing OK on "The download page is open in your browser." brings back the shelf.
- **Leftover stale comments in the test fixtures** (`kotlin/reroll-application/usecase/src/commonTest/kotlin/com/yonatankarp/reroll/application/fixtures/Releases.kt`): Releases.kt keeps a KDoc ("The bytes of an installer that downloaded…") with nothing under it. ReleaseShelf's KDoc still mentions `[downloaded]` and the installers asked for. The UpdatePicturesTest KDoc still says "installer being fetched". Remove or reword them.

## Round 1: 5 blocking, sent back to the build

2026-12-21 15:43:07 UTC · strong (high), opus

The packaging, workflow, updater and UI changes mostly follow the plan. Per-OS archives come from createDistributable, the release smoke-tests each one, latest.json is built from zip and tar.gz, the update offer opens the release page, Tampered and download are gone, and LINUX_X64 replaces the DEB/RPM platforms. Four things block. The committed Roborazzi pictures for the update offer were not re-recorded, so Linux CI verification will fail. Two tests of code the change keeps were deleted. Nothing shows the #294 and new-issue work (R10/R11/AC8). Some docs are left stale or broken.

### Acceptance criteria

- ✓ **AC1**: kotlin-release.yml matrix runs createDistributable for darwin-aarch64, darwin-x86_64, windows-x86_64 and linux-x86_64. The Archive step writes one .zip or .tar.gz and fails on anything else. build.gradle.kts drops targetFormats, so no DMG, MSI, DEB or RPM is built.
- ✓ **AC2**: Smoke step, Windows branch: Expand-Archive, then Re-roll/Re-roll.exe under timeout 120 with JAVA_HOME unset and Java removed from PATH. Main.kt reroll.smoke makes the game quit once its window is up.
- ✓ **AC3**: ditto zip and unzip, then Re-roll.app/Contents/MacOS/Re-roll under the perl alarm. Unsigned like today's DMG, and the release notes keep the Open Anyway step.
- ✓ **AC4**: Linux: tar -czf/-xzf, then xvfb-run Re-roll/bin/Re-roll on ubuntu-22.04. The notes say 'on any distribution'.
- ✓ **AC5**: Save and settings folders are unchanged by the diff. Only the packs and notices go into the app resources.
- ✓ **AC6**: The smoke and archive checks fail the installers job, and publish and preview still need it.
- ✓ **AC7**: The smoke step checks for THIRD_PARTY_NOTICES.md and THIRD_PARTY_LIBRARIES.md under resources/common. The packs Sync, which carries content and clips, is unchanged.
- ✗ **AC8**: No sign of the #294 comment, of the issue being closed, or of the U10b follow-up issue (plan §10).
- ✓ **AC9**: The diff touches no file under release.yml, app/, engine/ or plugins/systems.

### Planned tests

- ✓ **InstallUpdateTest: the release page of the update chosen is shown**: InstallUpdateTest, computer.shown == listOf(update)
- ✓ **InstallUpdateTest: a release page shown is told as handed over**: InstallUpdateTest
- ✓ **InstallUpdateTest: a page the system cannot open is told with what it said**: InstallUpdateTest, Computer(opened = failure("xdg-open was not found"))
- ✓ **InstallUpdateTest: choosing an update downloads nothing (or dropped if download removed)**: Dropped: ReleaseSource.download was removed.
- ✓ **InstallUpdateTest: delete tampered and download-failure tests**: Removed.
- ✓ **CheckForUpdateTest: LINUX_X64 in 'a release with no installer for this machine offers nothing'**: CheckForUpdateTest
- ✓ **ThisComputerTest: each system is told its platform**: ThisComputerTest
- ✓ **ThisComputerTest: the release page is opened with the system's opener**: ThisComputerTest, open/explorer/xdg-open with the tag url
- ✓ **ThisComputerTest: an opener that answers non-zero fails with what it answered**: ThisComputerTest, 'xdg-open answered 3'
- ✓ **ThisComputerTest: an opener that cannot start fails with its message**: ThisComputerTest
- ✓ **ThisComputerTest: releasePageOf rejects a url that is not a release download**: ThisComputerTest
- ✓ **github-releases tests and JSON fixtures updated to linux-x86_64**: LatestJsonTest uses .zip/.tar.gz and LINUX_X64. GitHubReleasesTest's download tests were moved onto latest().
- ✓ **ui-compose fixtures/Updates.kt urls to .zip/.tar.gz**: RE_ROLL_1_2 url is .zip
- ≠ **Update offer view tests and recorded fixtures updated to new text**: UpdateOfferTest, UpdateHolderTest and UpdatePicturesTest code is updated, but the committed screenshots (update-offered/installing/refused PNGs) were not re-recorded.

### Blocking

- **Committed update pictures not re-recorded for the new wording** (`kotlin/reroll-adapters/input/ui-compose/src/jvmTest/screenshots/update-offered-desktop.png`): UpdatePicturesTest still compares against update-offered-*, update-installing-* and update-refused-*. The change rewords every one of these screens: the Download button, the 'Replace the game's folder…' body, 'Opening the download page' / 'Opening the page of Re-roll 1.2.0…', and 'The download page couldn't be opened.' with 'xdg-open was not found'. The diff updates none of the PNGs, and ci.yml runs the ubuntu entry with -Proborazzi.test.verify=true, so the Linux UI job will fail. Plan §6 asks for the recorded fixtures to be updated. Record them on Linux (the CI artifact ui-screenshots) and commit them.
- **Tests of the kept `opened` and `opening` helpers were deleted** (`kotlin/reroll-app/desktop/src/jvmTest/kotlin/com/yonatankarp/reroll/desktop/ThisComputerTest.kt`): `an opener that ends at once is heard answering whether it worked` and `the system's installer runs with its output let go` tested `opened()` and `opening()`. Both helpers stay in ThisComputer.kt and are still how showRelease starts the browser. The plan lists the new ThisComputerTest cases but never says to drop these two, so their removal weakens coverage of code still in use. Restore them, renamed for the opener if needed.
- **No evidence of the #294 comment and close, or of the U10b follow-up issue**: R10, R11 and AC8 need a new or existing issue for the manifest licence field and the narration notices, a decision comment on #294 linking it (and the merge), and #294 closed. None of this shows in the change. It has to happen (plan §10) before the ticket counts as done.
- **AC8 is missing**: No sign of the #294 comment, of the issue being closed, or of the U10b follow-up issue (plan §10).
- **Update offer view tests and recorded fixtures updated to new text is changed**: UpdateOfferTest, UpdateHolderTest and UpdatePicturesTest code is updated, but the committed screenshots (update-offered/installing/refused PNGs) were not re-recorded.

### Suggestions

- **ThisMachine table row lost its last two cells; ReleaseSource row is stale** (`kotlin/docs/architecture.md`): The rewritten `ThisMachine` row ends after the third column and drops 'built | [U6 in detail][u6]', which breaks the table's shape. The `ReleaseSource` row above it still lists `download` and describes installer bytes as Downloaded.Signed/Tampered, both of which this change removed.
- **U6 bullets still describe the installer flow** (`kotlin/docs/ui-slices.md`): The 'The player is asked' bullet still quotes 'Install it now? The game closes while the installer runs.' and the Install button. Other U6 text names installers and the tampered picture. Plan §9 asks for these to describe the archives and the browser-based update.
- **Leftover dangling KDoc and stale fixture comments** (`kotlin/reroll-application/usecase/src/commonTest/kotlin/com/yonatankarp/reroll/application/fixtures/Releases.kt`): The KDoc 'The bytes of an installer that downloaded…' is left with nothing under it at the end of Releases.kt. ReleaseShelf's KDoc still mentions '[downloaded]' and the installers kept. CheckForUpdateTest still imports `Installer`, which it no longer uses.
- **Build comment and smoke-test edge cases** (`.github/workflows/kotlin-release.yml`): Plan §1 asked for a comment above compose.desktop explaining that createDistributable builds build/compose/binaries/main/app and that the release zips or tars it. Only the runtime line was reworded. Two further points: latest-json.sh relies on both a .zip and a .tar.gz being present (without nullglob, a missing kind makes sha256sum fail on the literal glob), and the Windows-only rule that an exit code of 1 from explorer is no failure departs from the plan. That rule is reasonable and tested, but it should be mentioned.

## Round 1: 2 blocking, sent back to the build

2026-12-21 18:40:53 UTC · strong (high), opus

The packaging work matches the spec and plan. The release now builds `createDistributable` on each OS, zips it on macOS and Windows and tars it on Linux, unpacks and smoke-tests each archive with Java off PATH, and publishes only when every job passes. The update offer now opens the release page in the browser, and #294 is closed with the decision recorded and a link to #321. Two things will still break the branch's own Kotlin CI (`./gradlew check` and `verifyTestCounts` in ci.yml), and the agreed local checks don't run either one. The generated class docs are stale, and the deleted tests put modules below their test floors.

### Acceptance criteria

- ✓ **AC1**: kotlin-release.yml: every matrix entry runs `createDistributable`. The Archive step writes one `Re-roll-$VERSION-<platform>.zip`/`.tar.gz` and fails unless dist/ holds exactly one .zip or .tar.gz. build.gradle.kts drops `targetFormats(Dmg, Msi, Deb, Rpm)`. The four platforms are unchanged (darwin-aarch64, darwin-x86_64, windows-x86_64, linux-x86_64).
- ✓ **AC2**: 'Smoke test the archive' on windows-latest: unpacks with Expand-Archive, unsets JAVA_HOME, filters java/jdk out of PATH, runs `Re-roll/Re-roll.exe` under `timeout 120` with -Dreroll.smoke=true. Main.kt `smoke` exits once the window is up. A clean machine itself can't be simulated, as the plan's risks note.
- ✓ **AC3**: macOS smoke step: unpacks with `ditto -x -k` and runs Contents/MacOS/Re-roll under a perl alarm. The archives are unsigned, as the DMG was, and the release notes keep the same Open Anyway step (R9 allows unsigned).
- ✓ **AC4**: ubuntu-22.04 smoke step: `tar -xzf`, then `xvfb-run -a Re-roll/bin/Re-roll`. The Linux packageName 're-roll' was removed so the folder is `Re-roll`. The release notes say any distribution works.
- ✓ **AC5**: SavesFolder.kt resolves saves under the user's appData/Re-roll, not the install folder. The archive carries only the packs resources.
- ✓ **AC6**: `publish` still needs `[version, installers]`. A failure in the build, Archive check or smoke step fails the matrix job, so nothing is published.
- ✓ **AC7**: The smoke step checks for THIRD_PARTY_NOTICES.md and THIRD_PARTY_LIBRARIES.md under each OS's resources/common folder. The `packs` Sync of bundled content is unchanged, so the same content goes into the archive.
- ✓ **AC8**: On GitHub, #294 is closed (completed). The owner's comment of 2026-12-21T09:53 records the decision and links #321 for the licence-field and narration-notice items.
- ✓ **AC9**: The diff touches no file in release.yml, app/, engine/ or the TypeScript code.

### Planned tests

- ✓ **InstallUpdateTest: the release page of the update chosen is shown**: InstallUpdateTest.kt asserts `computer.shown == listOf(update)`.
- ✓ **InstallUpdateTest: a release page shown is told as handed over**: InstallUpdateTest.kt asserts `Installed.HandedOver`.
- ✓ **InstallUpdateTest: a page the system cannot open is told with what it said**: InstallUpdateTest.kt: `Computer(opened = failure("xdg-open was not found"))` gives `Installed.Failed("xdg-open was not found")`.
- ✓ **InstallUpdateTest: choosing an update downloads nothing (or dropped if download removed)**: `ReleaseSource.download` was removed, so the plan allows dropping this test. The tampered and download-failure tests were deleted as the plan says.
- ✓ **CheckForUpdateTest: LINUX_X64 in 'a release with no installer for this machine offers nothing'**: CheckForUpdateTest.kt now uses `Platform.LINUX_X64`.
- ✓ **ThisComputerTest: each system is told its platform**: Covers Mac aarch64 and x86_64, Windows amd64 and aarch64, Linux amd64 (LINUX_X64) and aarch64 (null), and FreeBSD.
- ✓ **ThisComputerTest: the release page is opened with the system's opener**: Asserts open/explorer/xdg-open with `https://github.com/o/r/releases/tag/kotlin-v1.2.0`. These are the values `openerOf` returns.
- ✓ **ThisComputerTest: an opener that answers non-zero fails with what it answered**: Asserts 'xdg-open answered 3'. A further test covers Windows explorer's exit code 1, which the code deliberately treats as success.
- ✓ **ThisComputerTest: an opener that cannot start fails with its message**: Asserts 'xdg-open was not found'.
- ✓ **ThisComputerTest: releasePageOf rejects a url that is not a release download**: Uses `assertFailsWith<IllegalArgumentException>` and checks the message.
- ✓ **github-releases tests and JSON fixtures updated to linux-x86_64 and archives**: LatestJsonTest uses `linux-x86_64` with .zip/.tar.gz urls. GitHubReleasesTest moves the redirect, stall, trickle, endless and interrupt tests onto `latest()`.
- ✓ **ui-compose update view tests and fixtures updated to the new text**: UpdateOfferTest, UpdateHolderTest, UpdatePicturesTest, R2ReadAloudTest and fixtures/Updates.kt now use DOWNLOAD, PAGE_OPENED, the 'Opening the page of…' text and .zip urls. Under the decisions, the recorded pictures are CI's to record.

### Blocking

- **Generated class docs and the architecture page are out of date, so `./gradlew check` fails** (`kotlin/docs/classes`): `kotlin/docs/architecture.md` (line 4062) says the `docs/classes` pages are written by `./gradlew :reroll-tools:architecture:generate`, and that `./gradlew check` fails when they differ from the code. ci.yml runs `./gradlew check --continue`. The pages still list members this change removes: `ThisComputer.handOver` and `sweep` (desktop.md), `ReleaseSource.download` and the whole `Downloaded` type (application.port.output.md), `Installed.Tampered`, and `LINUX_X64_DEB`/`LINUX_X64_RPM` (application.port.input.update.md), and `GitHubReleases.download` (github.release.md). `ThisMachine.showRelease` is missing from them. Fix: run `./gradlew :reroll-tools:architecture:generate` and commit what it writes. In the hand-written part of architecture.md, also fix the `ReleaseSource` row, which still names `download` and `Downloaded`, and the `ThisMachine` row, which has lost its 'built | [U6 in detail][u6]' columns.
- **Deleted tests put modules below their floors, so `verifyTestCounts` fails** (`kotlin/test-floors.properties`): ci.yml runs `./gradlew verifyTestCounts`, which fails when a module runs fewer tests than its floor in `test-floors.properties`. After this change github-releases has 31 `@Test` methods against a floor of 37, and reroll-app:desktop has 71 against 73. usecase (floor 420) and ui-compose (floor 1899) also lost tests (4 and 1) and may fall below their floors too. The tests were removed on purpose because the download path is gone. The floors need lowering in this change, with the reason, or CI on the branch fails.

### Suggestions

- **Leftover KDoc with nothing after it, and a stale fixture comment** (`kotlin/reroll-application/usecase/src/commonTest/kotlin/com/yonatankarp/reroll/application/fixtures/Releases.kt`): `SIGNED_INSTALLER` was deleted, but its KDoc ('The bytes of an installer that downloaded…') is still at the end of the file, attached to nothing. The KDoc of `ReleaseShelf` still says each installer is downloaded as [downloaded] and that the installers asked for are kept. Remove both.
- **U6 docs still describe the old installer flow** (`kotlin/docs/ui-slices.md`): In 'U6 in detail', the updater bullets still say 'Install it now? The game closes while the installer runs.', 'InstallUpdate downloads the installer…' (around line 2100), and 'the DMG carries no quarantine flag' (around line 2110). engine-slices.md section 50 (lines 11387-11409) and ui-slices.md line 535 still describe `handOver`, `Tampered`, `download` and the DEB/RPM platforms. Plan step 9 asked for every installer description in kotlin/docs to be replaced.
- **Release page URL goes to the system opener without a host check** (`kotlin/reroll-app/desktop/src/jvmMain/kotlin/com/yonatankarp/reroll/desktop/ThisComputer.kt`): `releasePageOf` checks only that the URL contains `/releases/download/`, then passes it to `open`, `explorer` or `xdg-open`. Before this change the download went through `onGitHub` (HTTPS on GitHub hosts only). latest.json is signed, so this is not exploitable as it stands. Still, checking that the page is HTTPS on github.com before opening it would keep the old defence in depth, especially for `explorer` on Windows, which also accepts paths.
- **Archive glob fails if one extension is absent** (`.github/scripts/latest-json.sh`): `for file in dist/Re-roll-*.zip dist/Re-roll-*.tar.gz` has no `nullglob`. If no file matches one of the patterns, the loop gets the literal pattern and `sha256sum` fails under `set -e`. Today `publish` and `preview` always have both kinds because they need every matrix job, so this only matters if the matrix changes. `shopt -s nullglob` and a check that at least one archive matched would make it robust.

## Round 2: passed

2026-12-21 18:56:18 UTC · strong (high), opus

The change does what the spec and plan ask. The Kotlin release builds createDistributable on each of the four existing platforms, zips it on macOS and Windows and tars it on Linux, and checks the notices in each unpacked archive. It then starts each one with its bundled runtime under a timeout, and only `preview` and `publish` (gated by `needs`) see the result. The in-game update now opens the release page, and #294 has the decision comment, links #321 and is closed. Both blocking findings from the last round are fixed: the generated docs are updated and the test floors are lowered with a reason. The four suggestions are still open.

### Acceptance criteria

- ✓ **AC1**: kotlin-release.yml: the matrix still has darwin-aarch64, darwin-x86_64, windows-x86_64 and linux-x86_64, each running `:reroll-app:desktop:createDistributable`. The Archive step writes one `Re-roll-$VERSION-<platform>.zip|.tar.gz` and fails unless dist/ holds exactly one .zip or .tar.gz. build.gradle.kts no longer sets targetFormats, so no DMG, MSI, DEB or RPM is built.
- ✓ **AC2**: Smoke step, Windows branch: Expand-Archive into RUNNER_TEMP, `unset JAVA_HOME`, Java/JDK entries filtered out of PATH, then `timeout 120 Re-roll/Re-roll.exe` with `-Dreroll.smoke=true`. Main.kt's `smoke` LaunchedEffect calls exitApplication after 5 seconds.
- ✓ **AC3**: Smoke step, macOS branch on macos-latest and macos-15-intel: `ditto -x -k`, then Re-roll.app/Contents/MacOS/Re-roll is started under perl's alarm 120. The archive is unsigned like today's DMG, and the release notes keep the same Open Anyway steps. A clean-machine open stays a manual pre-release check, as the plan says.
- ✓ **AC4**: Smoke step, Linux branch on ubuntu-22.04: `tar -xzf`, then `xvfb-run -a Re-roll/bin/Re-roll` under timeout 120, with no Java on PATH. A tarball needs no DEB or RPM tooling. The release notes say 'on any distribution'.
- ✓ **AC5**: The saves and preferences folders (savesFolder, PreferencesFile) are unchanged and don't depend on where the app is. The archive bundles only the packs resources (plugins and notices), never player data.
- ✓ **AC6**: kotlin-release.yml: `preview` and `publish` both have `needs: [version, installers]`. A failed build, archive check or smoke test in any matrix job fails `installers`, so nothing is published.
- ✓ **AC7**: The smoke step checks that THIRD_PARTY_NOTICES.md and THIRD_PARTY_LIBRARIES.md exist in each OS's resources/common folder. The `packs` Sync (plugins/adventures with narration, plugins/rules/srd52, notices) is unchanged, so the content matches the old installers. BundledContentTest and BundledNoticesTest are still in desktop jvmTest.
- ✓ **AC8**: On GitHub, #294 has the owner-account comment from 2026-12-21T09:53:39Z recording the decision and linking #321 for the licence-field and narration-notice items. The issue is closed (completed).
- ✓ **AC9**: The diff touches only .github/scripts/latest-json.sh, .github/workflows/kotlin-release.yml and files under kotlin/. release.yml, app/, engine/ and the TypeScript are untouched.

### Planned tests

- ✓ **InstallUpdateTest: the release page of the update chosen is shown**: InstallUpdateTest.kt asserts `computer.shown == listOf(update)`.
- ✓ **InstallUpdateTest: a release page shown is told as handed over**: InstallUpdateTest.kt asserts `Installed.HandedOver`.
- ✓ **InstallUpdateTest: a page the system cannot open is told with what it said**: InstallUpdateTest.kt: `Computer(opened = Result.failure(IllegalStateException("xdg-open was not found")))` gives `Installed.Failed("xdg-open was not found")`.
- ✓ **InstallUpdateTest: choosing an update downloads nothing (or dropped if download removed)**: `ReleaseSource.download` and `Downloaded` were removed, so the plan allows dropping this test. InstallUpdateService no longer takes a ReleaseSource. The tampered and download-failure tests are deleted.
- ✓ **CheckForUpdateTest: LINUX_X64 in 'a release with no installer for this machine offers nothing'**: CheckForUpdateTest.kt line 80 uses `Platform.LINUX_X64`.
- ✓ **ThisComputerTest: each system is told its platform**: ThisComputerTest covers Mac aarch64 and x86_64, Windows amd64 and aarch64 (null), Linux amd64 (LINUX_X64) and aarch64 (null), and FreeBSD (null).
- ✓ **ThisComputerTest: the release page is opened with the system's opener**: Asserts `open`, `explorer` and `xdg-open`, each with `https://github.com/o/r/releases/tag/kotlin-v1.2.0`.
- ✓ **ThisComputerTest: an opener that answers non-zero fails with what it answered**: Asserts 'xdg-open answered 3'. A further test covers Windows explorer answering 1, which the code deliberately treats as success.
- ✓ **ThisComputerTest: an opener that cannot start fails with its message**: Asserts 'xdg-open was not found'.
- ✓ **ThisComputerTest: releasePageOf rejects a url that is not a release download**: Uses `assertFailsWith<IllegalArgumentException>` and checks the message "$url isn't a release's download".
- ✓ **github-releases tests and JSON fixtures updated to linux-x86_64 and archives**: LatestJsonTest uses the `linux-x86_64` key with .zip and .tar.gz urls. GitHubReleasesTest moves the away, redirect, silent, stall, trickle, endless, loop, let-go and interrupt tests onto `latest()`.
- ✓ **ui-compose update view tests and fixtures updated to the new text**: UpdateOfferTest, UpdateHolderTest, UpdatePicturesTest, R2ReadAloudTest and fixtures/Updates.kt use DOWNLOAD, PAGE_OPENED, 'Opening the page of Re-roll 1.2.0…' and .zip urls. Under the decision, CI records the pictures.

### Previous round

- ✓ fixed: **Generated class docs and the architecture page are out of date, so `./gradlew check` fails**: desktop.md, application.port.output.md, application.port.input.update.md and github.release.md now list showRelease and LINUX_X64 and drop handOver, sweep, download, Downloaded and Tampered. The ReleaseSource row in architecture.md names only `latest`, and the ThisMachine row has its 'built | [U6 in detail][u6]' columns back. No stale member names remain in kotlin/docs/classes.
- ✓ fixed: **Deleted tests put modules below their floors, so `verifyTestCounts` fails**: The floors are lowered with a #294 comment: ui-compose 1898, github-releases 31, app:desktop 71, usecase 416. The @Test counts match: 31 in github-releases and 71 in desktop, including the new ThisComputerOpenerTest.
- ● still open (suggestion): **Leftover KDoc with nothing after it, and a stale fixture comment**: Releases.kt line 19 still ends with a KDoc ('The bytes of an installer that downloaded…') attached to nothing. ReleaseShelf.kt's KDoc still mentions [downloaded] and installers asked for, which the class no longer has. Also, Computer.kt's KDoc refers to [shown] where it means the `opened` parameter.
- ● still open (suggestion): **U6 docs still describe the old installer flow**: ui-slices.md lines 2095-2111 still describe 'Install it now? The game closes while the installer runs.', InstallUpdate downloading the installer, msiexec and xdg-open on DEB/RPM, `ThisComputer.sweep` and the DMG's quarantine flag. Lines 2117 and 2209-2213 still talk about checking installers by hash and the sweep. engine-slices.md 11387-11409 still shows Tampered, LINUX_X64_DEB/RPM, `download` and `handOver`.
- ● still open (suggestion): **Release page URL goes to the system opener without a host check**: `releasePageOf` still checks only that the URL contains '/releases/download/' before it goes to open, explorer or xdg-open. latest.json is signed, so this is defence in depth only.
- ● still open (suggestion): **Archive glob fails if one extension is absent**: The loop still runs `for file in dist/Re-roll-*.zip dist/Re-roll-*.tar.gz` without nullglob. Today's matrix always produces both kinds, so it doesn't fail now.

### Suggestions

- **Leftover KDoc with nothing after it, and a stale fixture comment** (`kotlin/reroll-application/usecase/src/commonTest/kotlin/com/yonatankarp/reroll/application/fixtures/Releases.kt`): `SIGNED_INSTALLER` was deleted, but its KDoc ('The bytes of an installer that downloaded…') is still at the end of the file, attached to nothing. The KDoc of `ReleaseShelf` still says each installer is downloaded as [downloaded] and that the installers asked for are kept. Remove both.
- **U6 docs still describe the old installer flow** (`kotlin/docs/ui-slices.md`): In 'U6 in detail', the updater bullets still say 'Install it now? The game closes while the installer runs.', 'InstallUpdate downloads the installer…' (around line 2100), and 'the DMG carries no quarantine flag' (around line 2110). engine-slices.md section 50 (lines 11387-11409) and ui-slices.md line 535 still describe `handOver`, `Tampered`, `download` and the DEB/RPM platforms. Plan step 9 asked for every installer description in kotlin/docs to be replaced.
- **Release page URL goes to the system opener without a host check** (`kotlin/reroll-app/desktop/src/jvmMain/kotlin/com/yonatankarp/reroll/desktop/ThisComputer.kt`): `releasePageOf` checks only that the URL contains `/releases/download/`, then passes it to `open`, `explorer` or `xdg-open`. Before this change the download went through `onGitHub` (HTTPS on GitHub hosts only). latest.json is signed, so this is not exploitable as it stands. Still, checking that the page is HTTPS on github.com before opening it would keep the old defence in depth, especially for `explorer` on Windows, which also accepts paths.
- **Archive glob fails if one extension is absent** (`.github/scripts/latest-json.sh`): `for file in dist/Re-roll-*.zip dist/Re-roll-*.tar.gz` has no `nullglob`. If no file matches one of the patterns, the loop gets the literal pattern and `sha256sum` fails under `set -e`. Today `publish` and `preview` always have both kinds because they need every matrix job, so this only matters if the matrix changes. `shopt -s nullglob` and a check that at least one archive matched would make it robust.

## Round 1: 1 blocking, sent back to the build

2026-12-21 22:53:35 UTC · strong (high), opus

The code and workflow do what the spec and plan ask. Each OS gets one archive (.zip, or .tar.gz on Linux) built by createDistributable. Each archive is unpacked and smoke-started on the OS that built it, with Java taken off PATH and JAVA_HOME unset, before publish. The DMG, MSI, DEB and RPM settings and the in-game download and hand-over are gone. The update offer now opens the release page, and #294 is closed with a link to #321. One part of the plan is not done: several comments and docs it said to rewrite still describe the old DMG/MSI/DEB/RPM installers and the updater that downloads and runs them.

### Acceptance criteria

- ✓ **AC1**: kotlin-release.yml: all 4 matrix entries (darwin-aarch64, darwin-x86_64, windows-x86_64, linux-x86_64) run createDistributable. The "Archive" step writes one Re-roll-$VERSION-<platform>.zip or .tar.gz and fails unless dist/ holds exactly one .zip or .tar.gz. build.gradle.kts no longer sets targetFormats; the rpm apt step is gone.
- ✓ **AC2**: The smoke step on windows-latest unpacks with Expand-Archive, unsets JAVA_HOME, filters java/jdk out of PATH and runs Re-roll/Re-roll.exe under timeout 120. Main.kt's reroll.smoke quits after 5s. A truly Java-less machine stays a manual pre-release check, as the plan says.
- ✓ **AC3**: The macOS smoke step on both Mac runners unpacks with ditto and runs Re-roll.app/Contents/MacOS/Re-roll under a perl alarm. The archive is unsigned like today's DMG, and the release notes keep the same Privacy & Security / Open Anyway step.
- ✓ **AC4**: Linux is a tarball extracted with tar -xzf and started via xvfb-run Re-roll/bin/Re-roll in the smoke step. It doesn't depend on DEB or RPM, and the release notes say "on any distribution".
- ✓ **AC5**: savesFolder(), PreferencesFile and playersFolder are unchanged and don't depend on the install path. The archive holds only the packs resources. The existing desktop jvmTest suite covers them.
- ✓ **AC6**: The Archive check and smoke step fail the installers matrix job. preview and publish still need it (needs unchanged), and they download only archives-* artifacts.
- ✓ **AC7**: appResourcesRootDir still comes from the packs Sync (plugins/adventures, plugins/rules/srd52, notices). The smoke step checks THIRD_PARTY_NOTICES.md and THIRD_PARTY_LIBRARIES.md under each OS's resources/common.
- ✓ **AC8**: #294 has an owner comment recording the decision (NSIS and AppImage dropped, per-OS archives with a bundled runtime in place of DMG/MSI/DEB/RPM) with a link to #321 for the licence-field and narration-notice items. The issue is closed (completed).
- ✓ **AC9**: The visible diff touches only .github/scripts/latest-json.sh, .github/workflows/kotlin-release.yml and files under kotlin/. release.yml, app/, engine/ and the TypeScript are untouched.

### Planned tests

- ✓ **InstallUpdateTest: the release page of the update chosen is shown**: InstallUpdateTest.kt: asserts computer.shown == listOf(update).
- ✓ **InstallUpdateTest: a release page shown is told as handed over**: InstallUpdateTest.kt asserts Installed.HandedOver.
- ✓ **InstallUpdateTest: a page the system cannot open is told with what it said**: Computer(opened = Result.failure(IllegalStateException("xdg-open was not found"))) gives Installed.Failed("xdg-open was not found").
- ✓ **InstallUpdateTest: choosing an update downloads nothing (or dropped if download removed)**: ReleaseSource.download, Downloaded and the adapter's download are removed (grep finds none), so the plan's drop condition holds.
- ✓ **InstallUpdateTest: delete tampered and download-failure tests**: Only the three new tests remain.
- ✓ **CheckForUpdateTest: LINUX_X64_DEB -> LINUX_X64**: CheckForUpdateTest.kt line 80 uses Platform.LINUX_X64.
- ✓ **ThisComputerTest: each system is told its platform**: Covers Mac aarch64/x86_64, Windows amd64/aarch64, Linux amd64 -> LINUX_X64, Linux aarch64 -> null and FreeBSD -> null.
- ✓ **ThisComputerTest: the release page is opened with the system's opener**: Expects [open|explorer|xdg-open, https://github.com/o/r/releases/tag/kotlin-v1.2.0].
- ✓ **ThisComputerTest: an opener that answers non-zero fails with what it answered**: Linux opener answers 3 and the failure says "xdg-open answered 3". A Windows explorer exception is added with its reason and its own test.
- ✓ **ThisComputerTest: an opener that cannot start fails with its message**: An IOException("xdg-open was not found") comes back as the message.
- ✓ **ThisComputerTest: releasePageOf rejects a url that is not a release download**: assertFailsWith<IllegalArgumentException> on https://github.com/o/r/archive/main.zip.
- ✓ **github-releases: LatestJson tests and fixtures for linux-x86_64**: LatestJsonTest uses linux-x86_64 -> LINUX_X64 and .zip/.tar.gz urls. LatestJson.kt maps the key.
- ✓ **ui-compose fixtures/Updates.kt urls to .zip/.tar.gz**: RE_ROLL_1_2 url ends in darwin-aarch64.zip.
- ✓ **Update offer view tests and recorded fixtures updated to new text**: UpdateOfferTest, UpdateHolderTest, R2ReadAloudTest and UpdatePicturesTest use DOWNLOAD, PAGE_OPENED and "The download page couldn't be opened.". Per the decision, CI records the pictures.

### Blocking

- **Docs the plan said to rewrite still describe DMG/MSI/DEB/RPM and the installer hand-over** (`kotlin/docs/ui-slices.md`): Plan items 1 and 9 asked for these to be rewritten, and these places were left out:
- build.gradle.kts lines 200-202: the comment above `compose.desktop` still says packageDistributionForCurrentOS builds "a DMG on macOS, an MSI on Windows, a DEB and an RPM on Linux". The plan said to rewrite it around createDistributable and the zip/tar.
- ui-slices.md "U6 in detail" lines 2066-2074: still lists `ubuntu-22.04` "for the DEB and the RPM" and latest.json platforms `linux-x86_64-deb` and `linux-x86_64-rpm`, which the script no longer writes.
- ui-slices.md lines 2095-2111: still describe the "Install" answer, "Getting Re-roll 1.2.0…", the SHA-256 check, `Re-roll-1.2.0-update.dmg`, `msiexec /i`, `ThisComputer.sweep` and the game closing. All of that has been removed.
- ui-slices.md line 2172 still mentions DEBs and RPMs.
- kotlin/CLAUDE.md line 108 still calls packageDistributionForCurrentOS "Its installer for this system".
- The Main.kt KDoc (lines 38-39) still says the game "closes once the player has chosen to install it and its installer runs".
Rewrite these to match the archives and the browser-based update, as the rest of the diff already does.

### Suggestions

- **releasePageOf does not check that the page is HTTPS on github.com** (`kotlin/reroll-app/desktop/src/jvmMain/kotlin/com/yonatankarp/reroll/desktop/ThisComputer.kt`): The old download path only fetched from trusted hosts (onGitHub). The new code passes the url from latest.json to `open`/`explorer`/`xdg-open` after checking only that it contains `/releases/download/`. latest.json is signature-checked, so the risk is low. As defence in depth, require `https://github.com/` (or reuse onGitHub's host set) before handing the address to the system opener, especially for `explorer`, which also opens local paths.
- **Leftover MSI installer fixture** (`kotlin/reroll-adapters/output/github-releases/src/jvmTest/kotlin/com/yonatankarp/reroll/github/release/GitHubReleasesTest.kt`): The test still sets up `MSI`, an `.msi` download url and its installer bytes. No test reads them now that `download` is gone. They could be dropped, or renamed to the .zip form, so the fixture doesn't suggest installers are still downloaded.

## Round 2: passed

2026-12-21 22:59:53 UTC · strong (high), opus

The change does what the spec and plan ask. Every installer format is replaced by one portable zip or tar.gz per OS with the Java runtime bundled. Each archive is unpacked and started by a smoke test on the OS that built it before anything is published. The update offer now opens the release page in the browser, and #294 has the decision comment, links #321 and is closed. Of last round's findings, the blocking one about stale docs is fixed. The two suggestions are still open, and there is one new suggestion about a slice doc that still describes the removed download path.

### Acceptance criteria

- ✓ **AC1**: kotlin-release.yml matrix: darwin-aarch64, darwin-x86_64, windows-x86_64 and linux-x86_64, all built with createDistributable. The Archive step writes Re-roll-$VERSION-<platform>.zip or .tar.gz and fails unless dist/ holds exactly one .zip or .tar.gz. build.gradle.kts has no targetFormats, so no DMG, MSI, DEB or RPM is built.
- ✓ **AC2**: Smoke step on Windows: Expand-Archive, then JAVA_HOME is unset and Java/JDK folders are removed from PATH, then Re-roll/Re-roll.exe runs under `timeout 120` with -Dreroll.smoke=true. Main.kt's smoke LaunchedEffect calls exitApplication after 5s. The plan accepts this as the nearest check to a clean machine.
- ✓ **AC3**: The macOS smoke step unpacks with ditto -x -k and starts Re-roll.app/Contents/MacOS/Re-roll under a perl alarm limit. The archives are unsigned, as the DMG was, and the release notes describe the same Open Anyway step.
- ✓ **AC4**: The Linux smoke step unpacks with tar -xzf and runs `xvfb-run -a Re-roll/bin/Re-roll`. The release notes say any distribution. Nothing in it depends on dpkg or rpm.
- ✓ **AC5**: Saves and preferences stay in savesFolder(), the system's folder for app data, which Main.kt does not change. The archive carries only the resources/common bundle. ui-slices.md says saves live outside the folder.
- ✓ **AC6**: Build, Archive and the smoke test are steps of the `installers` matrix job. `publish` and `preview` still need `installers`, so one failing OS publishes nothing.
- ✓ **AC7**: The smoke step runs `test -f` for THIRD_PARTY_NOTICES.md and THIRD_PARTY_LIBRARIES.md under each OS's resources/common folder. The bundled content (the packs Sync, appResourcesRootDir) is unchanged.
- ✓ **AC8**: #294 has the decision comment (NSIS and AppImage dropped, per-OS archives with a bundled runtime) linking #321 for the licence-field and narration-notice items, and its state is closed (completed).
- ✓ **AC9**: The diff touches .github/scripts/latest-json.sh, .github/workflows/kotlin-release.yml, README.md and kotlin/ only. release.yml, app/ and engine/ do not appear in it.

### Planned tests

- ✓ **InstallUpdateTest: the release page of the update chosen is shown**: InstallUpdateTest.kt line 18, asserting computer.shown == listOf(update).
- ✓ **InstallUpdateTest: a release page shown is told as handed over**: InstallUpdateTest.kt line 32, asserting Installed.HandedOver.
- ✓ **InstallUpdateTest: a page the system cannot open is told with what it said**: InstallUpdateTest.kt line 44: an IllegalStateException("xdg-open was not found") failure gives Installed.Failed("xdg-open was not found").
- ✓ **InstallUpdateTest: choosing an update downloads nothing (or dropped if download removed)**: A grep finds no ReleaseSource.download or Downloaded left in Kotlin code, so the plan's condition for dropping the test holds.
- ✓ **InstallUpdateTest: delete tampered and download-failure tests**: Only the three new tests remain in InstallUpdateTest.kt.
- ✓ **CheckForUpdateTest: LINUX_X64_DEB -> LINUX_X64**: CheckForUpdateTest.kt line 80 uses Platform.LINUX_X64.
- ✓ **ThisComputerTest: each system is told its platform**: ThisComputerTest.kt line 21, with Linux amd64 -> LINUX_X64 among the cases.
- ✓ **ThisComputerTest: the release page is opened with the system's opener**: ThisComputerTest.kt line 41.
- ✓ **ThisComputerTest: an opener that answers non-zero fails with what it answered**: ThisComputerTest.kt line 61. A separate test (line 74) covers Windows explorer answering 1.
- ✓ **ThisComputerTest: an opener that cannot start fails with its message**: ThisComputerTest.kt line 87.
- ✓ **ThisComputerTest: releasePageOf rejects a url that is not a release download**: ThisComputerTest.kt line 100.
- ✓ **github-releases: LatestJson tests and fixtures for linux-x86_64**: LatestJson.kt maps LINUX_X64 to "linux-x86_64". LatestJsonTest uses the linux-x86_64 key and .zip/.tar.gz urls.
- ✓ **ui-compose fixtures/Updates.kt urls to .zip/.tar.gz**: RE_ROLL_1_2's url ends in darwin-aarch64.zip.
- ✓ **Update offer view tests and recorded fixtures updated to new text**: UpdateOfferTest, UpdateHolderTest, R2ReadAloudTest and UpdatePicturesTest use DOWNLOAD, PAGE_OPENED and the new CANT_UPDATE text. Per the decision, CI records the pictures.

### Previous round

- ✓ fixed: **Docs the plan said to rewrite still describe DMG/MSI/DEB/RPM and the installer hand-over**: The build.gradle.kts comment now describes createDistributable and the zip/tar with no targetFormats. ui-slices.md U6 now describes the Linux tarball, linux-x86_64, the Download answer and the page opened in the browser. kotlin/CLAUDE.md names createDistributable and the archives. The Main.kt KDoc says the game opens its download page. A grep of kotlin/ finds no DMG/MSI/DEB/RPM, msiexec, sweep or "Getting Re-roll" left in these places.
- ● still open (suggestion): **releasePageOf does not check that the page is HTTPS on github.com**: releasePageOf still only requires "/releases/download/" in the url before the url goes to open/explorer/xdg-open. It does not require https://github.com/ or reuse onGitHub's host set.
- ● still open (suggestion): **Leftover MSI installer fixture**: GitHubReleasesTest still defines MSI = "Re-roll-1.2.0-windows-x86_64.msi" and serves `MSI to installerBytes` on the page (lines 29, 48, 305). No test downloads it now, and the comment still says "Windows installer".

### Suggestions

- **Section 50 still describes the removed download and installer hand-over** (`kotlin/docs/engine-slices.md`): Lines 11387-11425 still show `Platform { …, LINUX_X64_DEB, LINUX_X64_RPM }`, `ReleaseSource.download(installer): Downloaded`, `ThisMachine.handOver(update, bytes)`, `Installed.Tampered`, and a use case that downloads and hands over the installer. The rewritten ui-slices.md "U6 in detail" sends readers there ("engine-slices.md section 50 has the ports and use cases"). The plan's grep for `DMG|MSI` doesn't catch this section, and a slice record may stay as history. Still, a short note that #294 replaced these ports with `showRelease` and a single `LINUX_X64`, or updated signatures, would stop the cross-reference pointing at ports that no longer exist.
- **releasePageOf does not check that the page is HTTPS on github.com** (`kotlin/reroll-app/desktop/src/jvmMain/kotlin/com/yonatankarp/reroll/desktop/ThisComputer.kt`): The old download path only fetched from trusted hosts (onGitHub). The new code passes the url from latest.json to `open`/`explorer`/`xdg-open` after checking only that it contains `/releases/download/`. latest.json is signature-checked, so the risk is low. As defence in depth, require `https://github.com/` (or reuse onGitHub's host set) before handing the address to the system opener, especially for `explorer`, which also opens local paths.
- **Leftover MSI installer fixture** (`kotlin/reroll-adapters/output/github-releases/src/jvmTest/kotlin/com/yonatankarp/reroll/github/release/GitHubReleasesTest.kt`): The test still sets up `MSI`, an `.msi` download url and its installer bytes. No test reads them now that `download` is gone. They could be dropped, or renamed to the .zip form, so the fixture doesn't suggest installers are still downloaded.

## Round 1: 3 blocking, sent back to the build

2026-12-22 08:05:30 UTC · strong (high), opus

Most of the change matches the spec and plan. Each of the four platforms is built with createDistributable, zipped or tarred, checked and smoke-tested before preview or publish. The update offer now opens the release page, and #294 is closed with the decision and a link to #321. One bug blocks it: the smoke step looks for the notices under `resources/common/`, but Compose copies the contents of `common/` straight into `resources/`. So `test -f` fails on every OS, the job fails, and no release can finish.

### Acceptance criteria

- ≠ **AC1**: kotlin-release.yml has four matrix entries (darwin-aarch64, darwin-x86_64, windows-x86_64, linux-x86_64), each running createDistributable. The Archive step writes one .zip or .tar.gz and fails on anything else, and no targetFormats is set. But the smoke step's notices check looks under resources/common, which doesn't exist, so every job fails before the upload and no run can finish with archives (see the blocking finding).
- ✓ **AC2**: Smoke step, Windows: Expand-Archive, JAVA_HOME unset, Java removed from PATH, then `timeout 120 Re-roll/Re-roll.exe` with -Dreroll.smoke=true. Main.kt's `smoke` LaunchedEffect calls exitApplication after 5s. The launch logic is right, but the run never gets to it until the resources/common path is fixed.
- ✓ **AC3**: Both macOS runners: ditto -x -k, then Re-roll.app/Contents/MacOS/Re-roll under perl's alarm 120. The app is unsigned like today's DMG, and the release notes keep the Open Anyway step. The launch is never reached until the notices path is fixed.
- ✓ **AC4**: ubuntu-22.04: tar -xzf, then `timeout 120 xvfb-run -a Re-roll/bin/Re-roll`. Nothing depends on DEB or RPM, and the notes say any distribution. The launch is never reached until the notices path is fixed.
- ✓ **AC5**: savesFolder(), PreferencesFile and playersFolder in Main.kt are unchanged and live in the system's app-data folders, not the unpacked app. The archive carries only the packs resources.
- ✓ **AC6**: The Archive and smoke steps are part of the `installers` matrix job, and `preview` and `publish` still have `needs: [version, installers]`.
- ≠ **AC7**: The packs Sync is unchanged, so the archives bundle the same content as the installers did. But the smoke step's check of THIRD_PARTY_NOTICES.md and THIRD_PARTY_LIBRARIES.md looks under `resources/common`, while the built app keeps them directly in `resources/` (as the local build output shows). The check fails on every archive instead of confirming the notices.
- ✓ **AC8**: GitHub #294 is closed (completed). The comment of 2026-12-21T09:53:39Z records that NSIS and AppImage are dropped in favour of per-OS archives with a bundled runtime, and links #321 for the licence-field and narration-notice items.
- ✓ **AC9**: The diff touches .github/scripts/latest-json.sh, .github/workflows/kotlin-release.yml, README.md and files under kotlin/. release.yml (not present on the Kotlin branch), app/, engine/ and the TypeScript are not touched.

### Planned tests

- ✓ **InstallUpdateTest: the release page of the update chosen is shown**: InstallUpdateTest.kt: asserts computer.shown == listOf(update).
- ✓ **InstallUpdateTest: a release page shown is told as handed over**: InstallUpdateTest.kt asserts Installed.HandedOver.
- ✓ **InstallUpdateTest: a page the system cannot open is told with what it said**: Computer(opened = Result.failure(IllegalStateException("xdg-open was not found"))) gives Installed.Failed("xdg-open was not found").
- ✓ **InstallUpdateTest: choosing an update downloads nothing (or dropped if download removed)**: ReleaseSource.download, Downloaded and the adapter's download are gone (a grep finds none), so the plan allows dropping this test. The tampered and download-failure tests are deleted.
- ✓ **CheckForUpdateTest: LINUX_X64 in 'a release with no installer for this machine offers nothing'**: CheckForUpdateTest.kt line 80 uses Platform.LINUX_X64.
- ✓ **ThisComputerTest: each system is told its platform**: Covers Mac aarch64/x86_64, Windows amd64, Linux amd64 -> LINUX_X64 and Linux aarch64 -> null, plus Windows aarch64 and FreeBSD.
- ✓ **ThisComputerTest: the release page is opened with the system's opener**: Expects [open|explorer|xdg-open, https://github.com/o/r/releases/tag/kotlin-v1.2.0].
- ✓ **ThisComputerTest: an opener that answers non-zero fails with what it answered**: A Linux opener answering 3 fails with 'xdg-open answered 3'. A separate test covers Windows explorer answering 1, a deliberate exception.
- ✓ **ThisComputerTest: an opener that cannot start fails with its message**: An IOException("xdg-open was not found") comes back as the failure's message.
- ✓ **ThisComputerTest: releasePageOf rejects a url that is not a release download**: assertFailsWith<IllegalArgumentException> on https://github.com/o/r/archive/main.zip, with the message checked.
- ✓ **github-releases tests and JSON fixtures updated to linux-x86_64**: LatestJsonTest uses the linux-x86_64 key mapped to LINUX_X64, with .zip/.tar.gz urls. LatestJson.kt maps Platform.LINUX_X64 to "linux-x86_64".
- ✓ **ui-compose fixtures/Updates.kt urls to .zip/.tar.gz**: RE_ROLL_1_2 points at Re-roll-1.2.0-darwin-aarch64.zip.
- ✓ **Update offer view tests and recorded fixtures updated to the new text**: UpdateOfferTest, UpdateHolderTest, R2ReadAloudTest and UpdatePicturesTest use DOWNLOAD, PAGE_OPENED, 'Opening the page of Re-roll 1.2.0…' and the new CANT_UPDATE text. The update-*.png pictures are updated in the diff, which the decision lets CI record.

### Blocking

- **Smoke test checks the notices under resources/common, a folder the built app doesn't have** (`.github/workflows/kotlin-release.yml`): The smoke step sets resources to `…/Re-roll.app/Contents/app/resources/common`, `…/Re-roll/lib/app/resources/common` and `…/Re-roll/app/resources/common`, then runs `test -f` on THIRD_PARTY_NOTICES.md and THIRD_PARTY_LIBRARIES.md there. Compose's appResourcesRootDir copies the *contents* of `common/` (and of the OS folder) straight into the app's `resources/` folder; no `common` folder is kept. Main.kt shows this: it reads `compose.application.resources.dir` and resolves `plugins/…` directly under it. The local build output shows it too: `kotlin/reroll-app/desktop/build/compose/binaries/main/app/Re-roll.app/Contents/app/resources/` holds THIRD_PARTY_NOTICES.md, THIRD_PARTY_LIBRARIES.md and plugins/adventures/… with no `common/`. Under `set -e` the first `test -f` fails on every runner, before the game is launched and before the upload step. Every release run therefore fails and publishes nothing (AC1, AC7). Fix: drop `/common` from the three paths (`Contents/app/resources`, `lib/app/resources`, `app/resources`). Also check that one adventure manifest is there (e.g. `plugins/adventures/goblin-ambush/adventure.yaml`), so the AC7 check covers the bundled content too. Then dispatch kotlin-release.yml on the branch and see all four jobs pass.
- **AC1 is changed**: kotlin-release.yml has four matrix entries (darwin-aarch64, darwin-x86_64, windows-x86_64, linux-x86_64), each running createDistributable. The Archive step writes one .zip or .tar.gz and fails on anything else, and no targetFormats is set. But the smoke step's notices check looks under resources/common, which doesn't exist, so every job fails before the upload and no run can finish with archives (see the blocking finding).
- **AC7 is changed**: The packs Sync is unchanged, so the archives bundle the same content as the installers did. But the smoke step's check of THIRD_PARTY_NOTICES.md and THIRD_PARTY_LIBRARIES.md looks under `resources/common`, while the built app keeps them directly in `resources/` (as the local build output shows). The check fails on every archive instead of confirming the notices.

### Suggestions

- **docs/release.md still describes DMG, MSI, DEB and RPM and packageDmg/packageMsi/packageDeb/packageRpm** (`docs/release.md`): The README this change rewrote sends readers to docs/release.md for 'what a build holds and how a release is made'. That page still says Compose builds a DMG for each Mac, an MSI, a DEB and an RPM, and tells readers to run packageDmg and the other package tasks locally. It also still says latest.json lists 'each installer'. Rewrite it for createDistributable and the per-OS zip/tar.gz archives.
- **Section 50 still shows the removed ports (download, handOver, Tampered, LINUX_X64_DEB/RPM)** (`kotlin/docs/engine-slices.md`): Lines ~11396-11418 still list `Installed.Tampered`, `Platform { …, LINUX_X64_DEB, LINUX_X64_RPM }`, `ReleaseSource.download(installer): Downloaded` and `ThisMachine.handOver(update, bytes)`. The rewritten U6 text in ui-slices.md points readers to this section for the ports. A one-line note there that #294 replaced them with `showRelease` and `LINUX_X64` would keep the cross-reference accurate.
- **releasePageOf hands a url to the system opener after checking only for '/releases/download/'** (`kotlin/reroll-app/desktop/src/jvmMain/kotlin/com/yonatankarp/reroll/desktop/ThisComputer.kt`): Before this change, an installer url was only fetched through `onGitHub` (HTTPS on GitHub's hosts). Now the url from latest.json goes to `open`, `explorer` or `xdg-open` after checking only that it contains `/releases/download/`. latest.json is signature-checked, so this isn't exploitable as it stands. As defence in depth, require `https://github.com/` before opening the page, especially for `explorer`, which also opens local paths and programs.
- **Leftover KDoc attached to nothing** (`kotlin/reroll-application/usecase/src/commonTest/kotlin/com/yonatankarp/reroll/application/fixtures/Releases.kt`): The file ends with '/** The bytes of an installer that downloaded and matched what its release lists. */' and no declaration after it, because the constant it described was removed. Delete it.

## Round 2: passed

2026-12-22 08:08:22 UTC · strong (high), opus

The blocking smoke-test path bug is fixed. The step now checks THIRD_PARTY_NOTICES.md, THIRD_PARTY_LIBRARIES.md and plugins/adventures/goblin-ambush/adventure.yaml directly under each app's resources/ folder, which is where Compose's appResourcesRootDir puts the contents of common/. With that fixed, the change does what the spec and plan ask: one archive per OS and architecture, each smoke-tested on its own OS; the update offer now opens the release page; and #294 has the decision comment, links #321 and is closed. Four earlier suggestions are still open: docs/release.md, the section-50 ports in engine-slices.md, the url check before the opener, and a stray KDoc in a test fixture. None of them blocks.

### Acceptance criteria

- ✓ **AC1**: kotlin-release.yml: four matrix entries (darwin-aarch64, darwin-x86_64, windows-x86_64, linux-x86_64) run createDistributable. The Archive step writes one .zip or .tar.gz and fails on anything else. build.gradle.kts sets no targetFormats, so no installer format is built. latest-json.sh reads only *.zip and *.tar.gz. The smoke step's resources paths are now correct, so a run can reach the upload.
- ✓ **AC2**: Windows: the smoke step unpacks with Expand-Archive, unsets JAVA_HOME, drops java/jdk folders from PATH and runs Re-roll/Re-roll.exe under timeout 120. Main.kt's reroll.smoke makes the game quit with code 0 once its window is up.
- ✓ **AC3**: Both macOS runners unpack with ditto -x -k and run Re-roll.app/Contents/MacOS/Re-roll under perl's alarm. The app is unsigned like today's DMG, and the release notes keep the same Open Anyway steps, so Gatekeeper shows nothing new.
- ✓ **AC4**: ubuntu-22.04: tar -xzf, then xvfb-run -a Re-roll/bin/Re-roll under timeout 120. The tarball needs no DEB or RPM tooling, and the release notes say it runs on any distribution.
- ✓ **AC5**: Saves and preferences stay in savesFolder and the player's folders, which don't depend on the install path; Main.kt doesn't change that. The archive carries only the packs' common resources. ui-slices.md says the game keeps nothing in its folder.
- ✓ **AC6**: The Archive and smoke steps run under bash with errexit, and the smoke step has timeout-minutes: 5. publish and preview still need the installers job, so one failed archive publishes nothing.
- ✓ **AC7**: The packs Sync is unchanged: plugins/adventures (narration included), plugins/rules/srd52 and both notices files. The smoke step now runs test -f on THIRD_PARTY_NOTICES.md, THIRD_PARTY_LIBRARIES.md and plugins/adventures/goblin-ambush/adventure.yaml directly under resources/ on each OS (Contents/app/resources, lib/app/resources, app/resources), and that file exists in the repository.
- ✓ **AC8**: GitHub #294 has the owner-account comment recording that NSIS and AppImage are dropped and that per-OS archives with a bundled runtime replace DMG/MSI/DEB/RPM. It links #321 for the licence-field and narration-notice items, and the issue is closed (completed).
- ✓ **AC9**: The diff touches no release.yml, app/, engine/ or other TypeScript/Tauri files. Only kotlin-release.yml, latest-json.sh, the README and the Kotlin files changed.

### Planned tests

- ✓ **InstallUpdateTest: the release page of the update chosen is shown**: InstallUpdateTest.kt line 18: asserts computer.shown == listOf(update).
- ✓ **InstallUpdateTest: a release page shown is told as handed over**: InstallUpdateTest.kt line 32 asserts Installed.HandedOver.
- ✓ **InstallUpdateTest: a page the system cannot open is told with what it said**: InstallUpdateTest.kt line 44: Result.failure(IllegalStateException("xdg-open was not found")) gives Installed.Failed("xdg-open was not found").
- ✓ **InstallUpdateTest: choosing an update downloads nothing (or dropped if download removed)**: ReleaseSource.download, Downloaded and the adapter's download are removed, so the plan allows dropping this test. The tampered and download-failure tests are deleted.
- ✓ **CheckForUpdateTest: LINUX_X64 in 'a release with no installer for this machine offers nothing'**: CheckForUpdateTest uses Platform.LINUX_X64.
- ✓ **ThisComputerTest: each system is told its platform**: ThisComputerTest.kt line 21 covers Mac aarch64/x86_64, Windows amd64, Linux amd64 -> LINUX_X64 and Linux aarch64 -> null.
- ✓ **ThisComputerTest: the release page is opened with the system's opener**: ThisComputerTest.kt line 41: the command is [opener, https://github.com/o/r/releases/tag/kotlin-v1.2.0].
- ✓ **ThisComputerTest: an opener that answers non-zero fails with what it answered**: ThisComputerTest.kt line 61. A separate test at line 74 covers Windows' explorer answering 1, which is ignored on purpose.
- ✓ **ThisComputerTest: an opener that cannot start fails with its message**: ThisComputerTest.kt line 87.
- ✓ **ThisComputerTest: releasePageOf rejects a url that is not a release download**: ThisComputerTest.kt line 100: assertFailsWith<IllegalArgumentException>.
- ✓ **github-releases tests and JSON fixtures updated to linux-x86_64**: LatestJsonTest uses the linux-x86_64 key mapped to LINUX_X64, with .zip/.tar.gz urls. LatestJson.kt maps LINUX_X64 to "linux-x86_64".
- ✓ **ui-compose fixtures/Updates.kt urls to .zip/.tar.gz**: RE_ROLL_1_2 points at Re-roll-1.2.0-darwin-aarch64.zip.
- ✓ **Update offer view tests and recorded fixtures updated to the new text**: UpdateOfferTest, UpdateHolderTest, R2ReadAloudTest and UpdatePicturesTest use DOWNLOAD, PAGE_OPENED, 'Opening the page of Re-roll 1.2.0…' and the new CANT_UPDATE text. The update-*.png pictures are updated, which the decision leaves to CI.

### Previous round

- ✓ fixed: **Smoke test checks the notices under resources/common, a folder the built app doesn't have**: The smoke step now sets resources to Re-roll.app/Contents/app/resources, Re-roll/lib/app/resources and Re-roll/app/resources, with no /common. It also checks plugins/adventures/goblin-ambush/adventure.yaml, which exists in the repository.
- ● still open (suggestion): **docs/release.md still describes DMG, MSI, DEB and RPM and packageDmg/packageMsi/packageDeb/packageRpm**: docs/release.md lines 3-46 still describe installers: a DMG per Mac, an MSI, and the packageDmg/packageMsi/packageDeb/packageRpm tasks. The README still links there.
- ● still open (suggestion): **Section 50 still shows the removed ports (download, handOver, Tampered, LINUX_X64_DEB/RPM)**: engine-slices.md lines 11396-11418 still show Tampered, LINUX_X64_DEB/RPM and ThisMachine.handOver, with no note that #294 replaced them.
- ● still open (suggestion): **releasePageOf hands a url to the system opener after checking only for '/releases/download/'**: releasePageOf still requires only that the url contains /releases/download/, not that it starts with https://github.com/. latest.json is signature-checked, so this stays defence in depth.
- ● still open (suggestion): **Leftover KDoc attached to nothing**: Line 19 still ends the file with the KDoc about downloaded installer bytes, followed by no declaration.
- ✓ fixed: **AC1 is changed**: With the resources paths fixed, the smoke step no longer fails on every runner, so a run can upload one archive per platform.
- ✓ fixed: **AC7 is changed**: The notices check now looks directly under resources/, where Compose puts them, and also checks a bundled adventure manifest.

### Suggestions

- **docs/release.md still describes DMG, MSI, DEB and RPM and packageDmg/packageMsi/packageDeb/packageRpm** (`docs/release.md`): The README this change rewrote sends readers to docs/release.md for 'what a build holds and how a release is made'. That page still says Compose builds a DMG for each Mac, an MSI, a DEB and an RPM, and tells readers to run packageDmg and the other package tasks locally. It also still says latest.json lists 'each installer'. Rewrite it for createDistributable and the per-OS zip/tar.gz archives.
- **Section 50 still shows the removed ports (download, handOver, Tampered, LINUX_X64_DEB/RPM)** (`kotlin/docs/engine-slices.md`): Lines ~11396-11418 still list `Installed.Tampered`, `Platform { …, LINUX_X64_DEB, LINUX_X64_RPM }`, `ReleaseSource.download(installer): Downloaded` and `ThisMachine.handOver(update, bytes)`. The rewritten U6 text in ui-slices.md points readers to this section for the ports. A one-line note there that #294 replaced them with `showRelease` and `LINUX_X64` would keep the cross-reference accurate.
- **releasePageOf hands a url to the system opener after checking only for '/releases/download/'** (`kotlin/reroll-app/desktop/src/jvmMain/kotlin/com/yonatankarp/reroll/desktop/ThisComputer.kt`): Before this change, an installer url was only fetched through `onGitHub` (HTTPS on GitHub's hosts). Now the url from latest.json goes to `open`, `explorer` or `xdg-open` after checking only that it contains `/releases/download/`. latest.json is signature-checked, so this isn't exploitable as it stands. As defence in depth, require `https://github.com/` before opening the page, especially for `explorer`, which also opens local paths and programs.
- **Leftover KDoc attached to nothing** (`kotlin/reroll-application/usecase/src/commonTest/kotlin/com/yonatankarp/reroll/application/fixtures/Releases.kt`): The file ends with '/** The bytes of an installer that downloaded and matched what its release lists. */' and no declaration after it, because the constant it described was removed. Delete it.

## Round 1: 2 blocking, sent back to the build

2026-12-22 10:05:36 UTC · strong (high), opus

The code does what the spec and plan ask. The Kotlin release now builds one archive per platform with `createDistributable`: zips for darwin-aarch64, darwin-x86_64 and windows-x86_64, and a tar.gz for linux-x86_64. Each archive is unpacked and started on the OS that built it, with Java taken off the path, and no installer formats are left. The in-game update now opens the release page instead of downloading. Two things are open. AC8 isn't met on GitHub: #294 has the decision comment and the link to #321, but it is open again. And docs/release.md, which the README links to, still describes the DMG, MSI, DEB and RPM.

### Acceptance criteria

- ✓ **AC1**: kotlin-release.yml: all four matrix entries (macos-latest, macos-15-intel, windows-latest, ubuntu-22.04, the same platforms as before) run `createDistributable`. The Archive step writes one `.zip` or `.tar.gz` and fails unless dist/ holds exactly one such file. The rpm apt step and the dmg/msi/deb/rpm copy loop are removed, build.gradle.kts sets no targetFormats, and latest-json.sh reads only zip and tar.gz. A real release run's assets can't be seen from here.
- ✓ **AC2**: Smoke step, Windows branch: unpacks with pwsh Expand-Archive, unsets JAVA_HOME, removes java/jdk entries from PATH, and runs Re-roll/Re-roll.exe under `timeout 120` with -Dreroll.smoke=true. Main.kt quits 5 s after the window is composed.
- ✓ **AC3**: The macOS branches on both Mac runners unpack with `ditto -x -k` and run Re-roll.app/Contents/MacOS/Re-roll under a perl alarm. The archives are unsigned, as the DMG was (R9 allows this), and the release notes keep the same Privacy & Security, Open Anyway step.
- ✓ **AC4**: Linux branch: `tar -xzf`, then `xvfb-run -a Re-roll/bin/Re-roll` under `timeout 120`. A tarball needs no DEB or RPM tooling, and the release notes say 'on any distribution'.
- ✓ **AC5**: savesFolder, PreferencesFile and playersFolder in Main.kt are unchanged and live in the system's app-data folders, not the install folder. The release notes say saves are kept outside the folder.
- ✓ **AC6**: The build, Archive check and smoke test all run inside the `installers` matrix job with fail-fast false. `preview` and `publish` still depend on it through `needs`, so one failed OS publishes nothing.
- ✓ **AC7**: The smoke step checks that THIRD_PARTY_NOTICES.md, THIRD_PARTY_LIBRARIES.md and plugins/adventures/goblin-ambush/adventure.yaml are in each OS's app/resources folder. It uses the real flattened path, not the plan's `resources/common`, which Compose doesn't produce. The bundled content still comes from the unchanged `packs` Sync, so the narration clips ship as before.
- ≠ **AC8**: Per the GitHub snapshot, #294 has the decision comment (NSIS and AppImage dropped, per-OS archives with a bundled runtime) and links #321, but its state is open (reopened), not closed.
- ✓ **AC9**: The visible diff touches no release.yml, app/, engine/, plugins/systems or tests/ TypeScript files. Only kotlin-release.yml, latest-json.sh, Kotlin code and docs change. The diff shown was truncated, so this rests on the visible portion and the files read.

### Planned tests

- ✓ **InstallUpdateTest: the release page of the update chosen is shown**: InstallUpdateTest.kt: asserts computer.shown == listOf(update)
- ✓ **InstallUpdateTest: a release page shown is told as handed over**: InstallUpdateTest.kt
- ✓ **InstallUpdateTest: a page the system cannot open is told with what it said**: InstallUpdateTest.kt: IllegalStateException("xdg-open was not found") gives Installed.Failed with the same message
- ✓ **InstallUpdateTest: choosing an update downloads nothing (or dropped if download removed)**: Dropped as the plan allows: ReleaseSource.download, Downloaded, the adapter's download and the fake were all removed (no `download(` left in the update code)
- ✓ **InstallUpdateTest: delete tampered and download-failure tests**: Neither test remains
- ✓ **Computer.kt fixture: shown list and shown result**: usecase commonTest fixtures/Computer.kt: `shown: MutableList<Update>` and an `opened: Result<Unit>` parameter
- ✓ **CheckForUpdateTest: LINUX_X64 in 'a release with no installer for this machine offers nothing'**: CheckForUpdateTest.kt line 80 uses Platform.LINUX_X64
- ✓ **ThisComputerTest: each system is told its platform**: ThisComputerTest.kt: macOS aarch64/x86_64, Windows amd64, Linux amd64 → LINUX_X64, Linux aarch64 → null, plus Windows aarch64 and FreeBSD
- ✓ **ThisComputerTest: the release page is opened with the system's opener**: ThisComputerTest.kt: open, explorer and xdg-open, each with https://github.com/o/r/releases/tag/kotlin-v1.2.0
- ✓ **ThisComputerTest: an opener that answers non-zero fails with what it answered**: ThisComputerTest.kt, Linux: 'xdg-open answered 3'. A further test covers the reasoned exception that Windows explorer's exit 1 is not a failure.
- ✓ **ThisComputerTest: an opener that cannot start fails with its message**: ThisComputerTest.kt
- ✓ **ThisComputerTest: releasePageOf rejects a url that is not a release download**: ThisComputerTest.kt: assertFailsWith<IllegalArgumentException>
- ✓ **github-releases tests and JSON fixtures: linux-x86_64 key, -deb/-rpm dropped**: LatestJsonTest.kt uses linux-x86_64 → LINUX_X64 with .zip/.tar.gz urls. The download tests in GitHubReleasesTest went with download().
- ✓ **ui-compose fixtures/Updates.kt urls to .zip/.tar.gz**: RE_ROLL_1_2 url ends in .zip
- ✓ **Update offer view tests and recorded fixtures updated to new text**: UpdateOfferTest, UpdateHolderTest, UpdatePicturesTest and R2ReadAloudTest now use DOWNLOAD and PAGE_OPENED and have no Tampered. The screenshot PNGs changed; per the decision, CI records the pictures.

### Blocking

- **#294 is open again, so AC8 (issue closed) is not met**: The 2026-12-21 comment on #294 records the decision and links #321, but the issue is open (it was reopened) and the comment says the branch isn't merged yet. AC8 and plan step 10 require #294 to be closed, which also closes parity row H1. Close it once the work lands, or make sure PR #326's description says `Closes #294` so the merge closes it.
- **AC8 is changed**: Per the GitHub snapshot, #294 has the decision comment (NSIS and AppImage dropped, per-OS archives with a bundled runtime) and links #321, but its state is open (reopened), not closed.

### Suggestions

- **docs/release.md still describes DMG, MSI, DEB and RPM and the package* tasks** (`docs/release.md`): Lines 3–14 still say Compose builds a DMG, MSI, DEB and RPM, that you run `packageDmg`/`packageMsi`/`packageDeb`/`packageRpm` locally, and that 'each installer carries' the content. The updated README now sends readers to this page for 'what a build holds and how a release is made', so it says the opposite of what ships. Rewrite it for `createDistributable` and the per-OS archives.
- **The address handed to the system opener is no longer checked to be https on github.com** (`kotlin/reroll-app/desktop/src/jvmMain/kotlin/com/yonatankarp/reroll/desktop/ThisComputer.kt`): Before, the installer URL from latest.json was only fetched when `onGitHub` (https, GitHub hosts) passed. Now `releasePageOf` only checks that the URL contains `/releases/download/` and then passes it to `open`, `explorer` or `xdg-open`. latest.json is signed, so an attacker would need the key, but a single `require(url.startsWith("https://github.com/"))` (or reusing the host check) would keep the old safeguard on what reaches a system opener. The KDoc in LatestJson.kt line 17 ('Where an installer may be downloaded from is the adapter's to say ([GitHubReleases])') is now stale too.
- **U6 test counts and a few comments still describe the old download path** (`kotlin/docs/ui-slices.md`): 'Tests now: … InstallUpdateTest (6) … GitHubReleasesTest (25) … ThisComputerTest' no longer matches: InstallUpdateTest has 3 tests and the download tests are gone. Smaller leftovers: the KDoc of UpdatePicturesTest ('installer being fetched'), the `UPDATE_INSTALLING` fixture comment, and the ui-compose `update` line in kotlin/CLAUDE.md ('installed only when the player says so').

## Round 1: 2 blocking, sent back to the build

2026-12-22 11:19:00 UTC · strong (high), opus

The code does what the spec and plan ask. `createDistributable` replaces every installer format. Each OS gets one archive named `Re-roll-<version>-<platform>.zip`/`.tar.gz`, which is unpacked, checked for the notices and bundled content, and started with Java off PATH on the OS that built it, before `preview` or `publish` can run. The update path now opens the release page instead of downloading, with the use cases, adapters, UI, tests and most docs brought in line. One thing is left: #294 holds the decision comment and links #321, but it is open (reopened) rather than closed, so AC8 isn't met yet.

### Acceptance criteria

- ✓ **AC1**: kotlin-release.yml: all four matrix entries (darwin-aarch64, darwin-x86_64, windows-x86_64, linux-x86_64) run createDistributable. The Archive step writes one .zip (macOS/Windows) or .tar.gz (Linux) and fails unless dist/ holds exactly one such file. build.gradle.kts has no targetFormats. latest-json.sh reads only the zip and tar.gz files.
- ✓ **AC2**: The Smoke test step on windows-latest unpacks with Expand-Archive into RUNNER_TEMP, unsets JAVA_HOME, filters java/jdk out of PATH and runs Re-roll/Re-roll.exe under `timeout 120` with -Dreroll.smoke=true. Main.kt exits after 5 s in smoke mode. A truly Java-free machine stays a manual check, as the plan's risks note.
- ✓ **AC3**: The macOS smoke runs unpack with ditto -x -k and start Re-roll.app/Contents/MacOS/Re-roll under perl's alarm. The build is unsigned, as the DMG was, and the release notes keep the same Privacy & Security, Open Anyway step.
- ✓ **AC4**: The ubuntu-22.04 smoke unpacks with tar -xzf and runs xvfb-run Re-roll/bin/Re-roll. A plain tarball depends on no DEB or RPM tooling. The release notes say 'on any distribution'.
- ✓ **AC5**: savesFolder/PreferencesFile are unchanged and live in the system's app-data folders, not the install folder. The packs Sync bundles only common/ resources. The release notes and the Offered letter say saves are kept.
- ✓ **AC6**: `preview` and `publish` both keep `needs: [version, installers]`. A failed build, Archive check or smoke step on any matrix entry fails `installers`, so nothing is published.
- ✓ **AC7**: The smoke step checks THIRD_PARTY_NOTICES.md, THIRD_PARTY_LIBRARIES.md and plugins/adventures/goblin-ambush/adventure.yaml in each OS's app resources folder. The packs Sync is unchanged, so the same content and narration go in, and BundledContentTest and BundledNoticesTest still check them.
- ≠ **AC8**: #294 has the decision comment (2026-12-21 09:53) linking #321 for the licence-field and narration-notice items, but the issue is 'open (reopened)', not closed.
- ✓ **AC9**: The diff touches no `.github/workflows/release.yml` (absent on this branch), `app/`, `engine/`, `plugins/systems` or TypeScript files. Workflow changes are limited to kotlin-release.yml and latest-json.sh.

### Planned tests

- ✓ **InstallUpdateTest: the release page of the update chosen is shown**: InstallUpdateTest.kt asserts `computer.shown == listOf(update)`.
- ✓ **InstallUpdateTest: a release page shown is told as handed over**: InstallUpdateTest.kt asserts Installed.HandedOver.
- ✓ **InstallUpdateTest: a page the system cannot open is told with what it said**: InstallUpdateTest.kt: Computer(opened = Result.failure(IllegalStateException("xdg-open was not found"))) gives Installed.Failed("xdg-open was not found").
- ✓ **InstallUpdateTest: choosing an update downloads nothing**: Dropped, as the plan allows: ReleaseSource.download, Downloaded and the adapter's download are gone (grep finds no download/Downloaded).
- ✓ **InstallUpdateTest: delete tampered and download-failure tests**: Neither is in InstallUpdateTest.kt. Tampered appears nowhere in kotlin/.
- ✓ **Computer fixture: shown list and result**: The Computer fixture records `shown` and takes the result as `opened` (renamed so it doesn't clash with `shown`).
- ✓ **CheckForUpdateTest: LINUX_X64 in a release with no installer for this machine offers nothing**: CheckForUpdateTest.kt:80 uses Platform.LINUX_X64.
- ✓ **ThisComputerTest: each system is told its platform**: ThisComputerTest.kt covers Mac aarch64/x86_64, Windows amd64, Linux amd64 → LINUX_X64, and Linux aarch64 → null, plus Windows aarch64 and FreeBSD.
- ✓ **ThisComputerTest: the release page is opened with the system's opener**: ThisComputerTest.kt records [open|explorer|xdg-open, https://github.com/o/r/releases/tag/kotlin-v1.2.0].
- ✓ **ThisComputerTest: an opener that answers non-zero fails with what it answered**: ThisComputerTest.kt: 'xdg-open answered 3'. An added test covers Windows explorer answering 1, which is justified.
- ✓ **ThisComputerTest: an opener that cannot start fails with its message**: ThisComputerTest.kt: an IOException from open becomes its message.
- ✓ **ThisComputerTest: releasePageOf rejects a url that is not a release download**: ThisComputerTest.kt: assertFailsWith<IllegalArgumentException> with its message.
- ✓ **github-releases tests and JSON fixtures mapped to linux-x86_64**: LatestJsonTest uses the linux-x86_64 key, .zip/.tar.gz urls and LINUX_X64. GitHubReleasesTest's download tests are gone with download.
- ✓ **ui-compose fixtures/Updates.kt urls to .zip/.tar.gz**: RE_ROLL_1_2's url is …darwin-aarch64.zip. UPDATE_INSTALLING, DOWNLOAD and PAGE_OPENED were updated.
- ✓ **Update offer view tests and recorded fixtures to the new text**: UpdateOfferTest, UpdateHolderTest, UpdatePicturesTest and R2ReadAloudTest were changed to Download, PAGE_OPENED and the new CANT_UPDATE text, with no Tampered. The update-*.png screenshots were re-recorded, which decision 1 leaves to CI.

### Blocking

- **#294 is open, so AC8 and the plan's step 10 (close it, closing parity row H1) are not done**: GitHub shows #294 as 'open (reopened)'. The 09:53 comment records the decision (NSIS and AppImage dropped, per-OS archives with a bundled runtime) and links #321 for the licence-field and narration-notice items. But AC8 and R10 need the issue closed. Close #294 once the change merges, for example with a `Closes #294` line in PR #326. If the owner's 'edit the body' decision meant the decision should live in the issue body, check that the body says so too: I can't see the body from here.
- **AC8 is changed**: #294 has the decision comment (2026-12-21 09:53) linking #321 for the licence-field and narration-notice items, but the issue is 'open (reopened)', not closed.

### Suggestions

- **The release guide README points to still describes DMG/MSI/DEB/RPM** (`docs/release.md`): README.md was rewritten to say `docs/release.md` explains what a build holds and how a release is made. That page still says Compose builds a DMG, MSI, DEB and RPM, and tells you to run `packageDmg`/`packageMsi`/`packageDeb`/`packageRpm` locally. Its release steps and signing section talk about installers and their SHA-256 checks. The ports block in section 50 of `kotlin/docs/engine-slices.md` (lines 11396-11418) still shows `LINUX_X64_DEB`/`LINUX_X64_RPM`, `Tampered`, `ReleaseSource.download` and `ThisMachine.handOver`, and ui-slices.md points readers to that section. The plan's grep was limited to `kotlin/docs` and `DMG\|MSI`, so it missed both. Update both to the archives and `showRelease`.
- **releasePageOf hands the system opener any URL that contains /releases/download/** (`kotlin/reroll-app/desktop/src/jvmMain/kotlin/com/yonatankarp/reroll/desktop/ThisComputer.kt`): The old download path only fetched HTTPS URLs on GitHub's hosts. Now `releasePageOf` only checks for the substring `/releases/download/`, and `latestOf` doesn't check the url either. Whatever the signed `latest.json` lists is passed to `open`/`explorer`/`xdg-open`. The signature limits the risk to someone holding the release key. Still, requiring `https://github.com/` in `releasePageOf` (the existing `onGitHub` rule) would keep the old defence in depth, matters most on Windows where `explorer` accepts more than URLs, and would make true again the ui-slices.md mutation note that 'an http archive' is refused.
- **Nothing tests that OK puts away the new 'download page is open' letter** (`kotlin/reroll-adapters/input/ui-compose/src/jvmTest/kotlin/com/yonatankarp/reroll/ui/update/UpdateHolderTest.kt`): `UpdateHolder.later()` now moves `HandedOver` to `Quiet`, and `UpdateOffer` draws a new HandedOver letter with OK. No test presses OK on that letter or calls `later()` from `HandedOver`, so dropping `HandedOver` from `later()` would go unnoticed and leave the letter stuck over the shelf. A one-line holder test would cover it.

## Round 2: 2 blocking, sent back to the build

2026-12-22 11:21:09 UTC · strong (high), opus

Nothing has changed since the last round, so the earlier findings stand. The packaging, the workflow (archive, smoke test, publish gating), the update path and the tests still match the spec and plan. AC8 is still not met: GitHub shows #294 as open (reopened), and the spec requires it closed. The three suggestions (docs/release.md and engine-slices.md section 50 still describing installers, the missing github.com check on the release-page URL, and no test for putting away the HandedOver letter) are all unaddressed.

### Acceptance criteria

- ✓ **AC1**: kotlin-release.yml: the four matrix entries (darwin-aarch64, darwin-x86_64, windows-x86_64, linux-x86_64) all run createDistributable. The Archive step writes one .zip or .tar.gz and fails if dist/ holds anything else. The upload artifact is archives-*. No package* tasks remain.
- ✓ **AC2**: The smoke step on windows-latest unpacks with Expand-Archive, unsets JAVA_HOME, takes Java off PATH and runs Re-roll/Re-roll.exe under timeout 120 with -Dreroll.smoke=true.
- ✓ **AC3**: The smoke step on macOS unpacks with ditto -x -k and starts Re-roll.app/Contents/MacOS/Re-roll under perl's alarm. The build is unsigned, as the DMG was, and the release notes keep the same Open Anyway step.
- ✓ **AC4**: The Linux smoke step on ubuntu-22.04 unpacks with tar -xzf and runs xvfb-run Re-roll/bin/Re-roll. A tarball needs no DEB or RPM tooling.
- ✓ **AC5**: Saves and settings still live in savesFolder and playersFolder, which don't depend on the install path. The archive carries only bundled resources.
- ✓ **AC6**: publish and preview need the installers matrix job. A failed build, archive check or smoke test therefore publishes nothing.
- ✓ **AC7**: The smoke step checks that THIRD_PARTY_NOTICES.md, THIRD_PARTY_LIBRARIES.md and plugins/adventures/goblin-ambush/adventure.yaml exist under the app's resources. The packs Sync in build.gradle.kts and BundledContentTest are unchanged.
- ≠ **AC8**: #294 has the decision comment (2026-12-21 09:53) linking #321, but GitHub still shows it as 'open (reopened)', not closed.
- ✓ **AC9**: The diff touches no file under release.yml, app/, engine/ or the TypeScript.

### Planned tests

- ✓ **InstallUpdateTest: the release page of the update chosen is shown**: InstallUpdateTest.kt asserts computer.shown == listOf(update).
- ✓ **InstallUpdateTest: a release page shown is told as handed over**: InstallUpdateTest.kt asserts Installed.HandedOver.
- ✓ **InstallUpdateTest: a page the system cannot open is told with what it said**: InstallUpdateTest.kt: a failure IllegalStateException("xdg-open was not found") gives Installed.Failed("xdg-open was not found").
- ✓ **InstallUpdateTest: choosing an update downloads nothing**: Dropped, which the plan allows: ReleaseSource.download and Downloaded are gone (grep finds no download in the update ports or adapters).
- ✓ **InstallUpdateTest: delete tampered and download-failure tests**: Both tests are gone. Tampered appears in kotlin/ only in the stale docs block of engine-slices.md.
- ✓ **Computer fixture: shown list and result**: The Computer fixture records shown and takes its result as opened.
- ✓ **CheckForUpdateTest: LINUX_X64 in a release with no installer for this machine offers nothing**: CheckForUpdateTest.kt uses Platform.LINUX_X64.
- ✓ **ThisComputerTest: each system is told its platform**: ThisComputerTest.kt covers Mac aarch64 and x86_64, Windows amd64, Linux amd64 → LINUX_X64 and Linux aarch64 → null, plus more cases.
- ✓ **ThisComputerTest: the release page is opened with the system's opener**: ThisComputerTest.kt records [opener, https://github.com/o/r/releases/tag/kotlin-v1.2.0].
- ✓ **ThisComputerTest: an opener that answers non-zero fails with what it answered**: ThisComputerTest.kt expects 'xdg-open answered 3'. A further test checks that Windows explorer answering 1 is ignored.
- ✓ **ThisComputerTest: an opener that cannot start fails with its message**: ThisComputerTest.kt: an IOException from open becomes the failure's message.
- ✓ **ThisComputerTest: releasePageOf rejects a url that is not a release download**: ThisComputerTest.kt: assertFailsWith<IllegalArgumentException>, checking its message.
- ✓ **github-releases tests and JSON fixtures mapped to linux-x86_64**: LatestJsonTest uses the linux-x86_64 key, .zip and .tar.gz urls, and LINUX_X64.
- ✓ **ui-compose fixtures/Updates.kt urls to .zip/.tar.gz**: RE_ROLL_1_2's url is …darwin-aarch64.zip. UPDATE_INSTALLING, DOWNLOAD and PAGE_OPENED are updated.
- ✓ **Update offer view tests and recorded fixtures to the new text**: UpdateOfferTest, UpdateHolderTest, UpdatePicturesTest and R2ReadAloudTest use Download, PAGE_OPENED and the new CANT_UPDATE text. The screenshots were re-recorded, which decision 1 leaves to CI.

### Previous round

- ● still open (blocking): **#294 is open, so AC8 and the plan's step 10 (close it, closing parity row H1) are not done**
- ● still open (suggestion): **The release guide README points to still describes DMG/MSI/DEB/RPM**: docs/release.md lines 9 and 11 still describe a DMG and an MSI and tell readers to run packageDmg/packageMsi/packageDeb/packageRpm. engine-slices.md lines 11396-11418 still show LINUX_X64_DEB/RPM, Tampered, ReleaseSource.download and ThisMachine.handOver.
- ● still open (suggestion): **releasePageOf hands the system opener any URL that contains /releases/download/**: releasePageOf still only checks for the '/releases/download/' substring. It has no https://github.com/ check.
- ● still open (suggestion): **Nothing tests that OK puts away the new 'download page is open' letter**: UpdateHolderTest still calls later() only from Offered, Refused and Installing, never from HandedOver.
- ● still open (blocking): **AC8 is changed**: GitHub still shows #294 as 'open (reopened)'.

### Blocking

- **#294 is open, so AC8 and the plan's step 10 (close it, closing parity row H1) are not done**: GitHub shows #294 as 'open (reopened)'. The 09:53 comment records the decision (NSIS and AppImage dropped, per-OS archives with a bundled runtime) and links #321 for the licence-field and narration-notice items. But AC8 and R10 need the issue closed. Close #294 once the change merges, for example with a `Closes #294` line in PR #326. If the owner's 'edit the body' decision meant the decision should live in the issue body, check that the body says so too: I can't see the body from here.
- **AC8 is changed**: #294 has the decision comment (2026-12-21 09:53) linking #321 for the licence-field and narration-notice items, but the issue is 'open (reopened)', not closed.

### Suggestions

- **The release guide README points to still describes DMG/MSI/DEB/RPM** (`docs/release.md`): README.md was rewritten to say `docs/release.md` explains what a build holds and how a release is made. That page still says Compose builds a DMG, MSI, DEB and RPM, and tells you to run `packageDmg`/`packageMsi`/`packageDeb`/`packageRpm` locally. Its release steps and signing section talk about installers and their SHA-256 checks. The ports block in section 50 of `kotlin/docs/engine-slices.md` (lines 11396-11418) still shows `LINUX_X64_DEB`/`LINUX_X64_RPM`, `Tampered`, `ReleaseSource.download` and `ThisMachine.handOver`, and ui-slices.md points readers to that section. The plan's grep was limited to `kotlin/docs` and `DMG\|MSI`, so it missed both. Update both to the archives and `showRelease`.
- **releasePageOf hands the system opener any URL that contains /releases/download/** (`kotlin/reroll-app/desktop/src/jvmMain/kotlin/com/yonatankarp/reroll/desktop/ThisComputer.kt`): The old download path only fetched HTTPS URLs on GitHub's hosts. Now `releasePageOf` only checks for the substring `/releases/download/`, and `latestOf` doesn't check the url either. Whatever the signed `latest.json` lists is passed to `open`/`explorer`/`xdg-open`. The signature limits the risk to someone holding the release key. Still, requiring `https://github.com/` in `releasePageOf` (the existing `onGitHub` rule) would keep the old defence in depth, matters most on Windows where `explorer` accepts more than URLs, and would make true again the ui-slices.md mutation note that 'an http archive' is refused.
- **Nothing tests that OK puts away the new 'download page is open' letter** (`kotlin/reroll-adapters/input/ui-compose/src/jvmTest/kotlin/com/yonatankarp/reroll/ui/update/UpdateHolderTest.kt`): `UpdateHolder.later()` now moves `HandedOver` to `Quiet`, and `UpdateOffer` draws a new HandedOver letter with OK. No test presses OK on that letter or calls `later()` from `HandedOver`, so dropping `HandedOver` from `later()` would go unnoticed and leave the letter stuck over the shelf. A one-line holder test would cover it.

## Round 3: 2 blocking, sent back to the build

2026-12-22 11:50:55 UTC · strong (high), opus

The packaging, release workflow, update port and UI changes do what the spec and plan say: one zip or tarball per OS and architecture, each smoke-tested on its own runner, and the update offer opens the release page. #294 is still open, so AC8 and plan step 10 are not done. None of the previous round's suggestions (stale docs, the https://github.com/ check, a test for putting away the HandedOver letter) has been fixed.

### Acceptance criteria

- ✓ **AC1**: kotlin-release.yml: all four matrix entries run :reroll-app:desktop:createDistributable. The Archive step makes one .zip or .tar.gz each and fails unless dist/ holds exactly one such file. The artifacts are archives-*. build.gradle.kts has no targetFormats.
- ✓ **AC2**: kotlin-release.yml 'Smoke test the archive', Windows branch: Expand-Archive, then Re-roll/Re-roll.exe under timeout 120, with JAVA_HOME unset and Java off PATH. Main.kt's smoke flag quits once the window is up.
- ✓ **AC3**: macOS smoke step: ditto -x -k, then Re-roll.app/Contents/MacOS/Re-roll under perl's alarm. Unsigned like the DMG was, and the release notes give the same Open Anyway step.
- ✓ **AC4**: Linux smoke step: tar -xzf, then xvfb-run Re-roll/bin/Re-roll on ubuntu-22.04. A tarball needs no DEB or RPM tooling.
- ✓ **AC5**: Saves and settings stay in savesFolder and the preferences file, which don't depend on where the app is. The archive holds only the bundled resources. The release notes and ui-slices.md say saves live outside the folder.
- ✓ **AC6**: The installers job's build, archive check or smoke step failing blocks publish and preview through needs.
- ✓ **AC7**: The smoke step checks THIRD_PARTY_NOTICES.md, THIRD_PARTY_LIBRARIES.md and plugins/adventures/goblin-ambush/adventure.yaml under resources/. appResourcesRootDir is unchanged (the packs Sync).
- ≠ **AC8**: #294 has the decision comment (2026-12-21 09:53) and links #321, but it is 'open (reopened)', not closed.
- ✓ **AC9**: No change to release.yml, app/, engine/ or any TypeScript appears in the diff.

### Planned tests

- ✓ **InstallUpdateTest: the release page of the update chosen is shown**: InstallUpdateTest.kt line 18 asserts computer.shown == listOf(update).
- ✓ **InstallUpdateTest: a release page shown is told as handed over**: InstallUpdateTest.kt line 32 asserts Installed.HandedOver.
- ✓ **InstallUpdateTest: a page the system cannot open is told with what it said**: InstallUpdateTest.kt line 44: the failure IllegalStateException("xdg-open was not found") gives Installed.Failed("xdg-open was not found").
- ✓ **InstallUpdateTest: choosing an update downloads nothing**: Dropped, which the plan allows once download is removed. ReleaseSource.download and Downloaded are gone from the code.
- ✓ **InstallUpdateTest: delete tampered and download-failure tests**: Both tests are gone. Tampered remains in kotlin/ only in the stale docs block of engine-slices.md.
- ✓ **Computer fixture: shown list and result**: The Computer fixture records shown and takes its result as opened.
- ✓ **CheckForUpdateTest: LINUX_X64 in a release with no installer for this machine offers nothing**: CheckForUpdateTest.kt uses Platform.LINUX_X64.
- ✓ **ThisComputerTest: each system is told its platform**: ThisComputerTest.kt covers macOS aarch64 and x86_64, Windows amd64, Linux amd64 giving LINUX_X64, and Linux aarch64 giving null.
- ✓ **ThisComputerTest: the release page is opened with the system's opener**: ThisComputerTest.kt line 50 expects [open|explorer|xdg-open, https://github.com/o/r/releases/tag/kotlin-v1.2.0].
- ✓ **ThisComputerTest: an opener that answers non-zero fails with what it answered**: ThisComputerTest.kt expects 'xdg-open answered 3'. A further test checks that Windows explorer answering 1 is ignored.
- ✓ **ThisComputerTest: an opener that cannot start fails with its message**: ThisComputerTest.kt: an IOException from open becomes the failure's message.
- ✓ **ThisComputerTest: releasePageOf rejects a url that is not a release download**: ThisComputerTest.kt line 100: assertFailsWith<IllegalArgumentException>, checking its message.
- ✓ **github-releases tests and JSON fixtures mapped to linux-x86_64**: LatestJsonTest uses the linux-x86_64 key, .zip and .tar.gz urls, and Platform.LINUX_X64.
- ✓ **ui-compose fixtures/Updates.kt urls to .zip/.tar.gz**: RE_ROLL_1_2's url is …darwin-aarch64.zip. UPDATE_INSTALLING, DOWNLOAD and PAGE_OPENED are updated.
- ✓ **Update offer view tests and recorded fixtures to the new text**: UpdateOfferTest, UpdateHolderTest, UpdatePicturesTest and R2ReadAloudTest use DOWNLOAD, PAGE_OPENED and the new CANT_UPDATE text. Re-recording the screenshots is left to CI (decision 1).

### Previous round

- ● still open (blocking): **#294 is open, so AC8 and the plan's step 10 (close it, closing parity row H1) are not done**: GitHub still shows #294 as 'open (reopened)'.
- ● still open (suggestion): **The release guide README points to still describes DMG/MSI/DEB/RPM**: docs/release.md lines 3-46 still describe DMG/MSI/DEB/RPM and packageDmg/packageMsi/packageDeb/packageRpm. engine-slices.md lines 11396-11418 still show LINUX_X64_DEB/RPM, Tampered, ReleaseSource.download and handOver.
- ● still open (suggestion): **releasePageOf hands the system opener any URL that contains /releases/download/**: ThisComputer.kt line 33 still only checks `DOWNLOADS in url`, with no https://github.com/ prefix check.
- ● still open (suggestion): **Nothing tests that OK puts away the new 'download page is open' letter**: UpdateHolderTest calls later() only from Offered, Refused and Installing. No test calls it from HandedOver or presses OK on the PAGE_OPENED letter.
- ● still open (blocking): **AC8 is changed**: #294 is still 'open (reopened)'. The decision comment and the link to #321 are there, but the issue is not closed.

### Blocking

- **#294 is open, so AC8 and the plan's step 10 (close it, closing parity row H1) are not done**: GitHub shows #294 as 'open (reopened)'. The 09:53 comment records the decision (NSIS and AppImage dropped, per-OS archives with a bundled runtime) and links #321 for the licence-field and narration-notice items. But AC8 and R10 need the issue closed. Close #294 once the change merges, for example with a `Closes #294` line in PR #326. If the owner's 'edit the body' decision meant the decision should live in the issue body, check that the body says so too: I can't see the body from here.
- **AC8 is changed**: #294 has the decision comment (2026-12-21 09:53) linking #321 for the licence-field and narration-notice items, but the issue is 'open (reopened)', not closed.

### Suggestions

- **The release guide README points to still describes DMG/MSI/DEB/RPM** (`docs/release.md`): README.md was rewritten to say `docs/release.md` explains what a build holds and how a release is made. That page still says Compose builds a DMG, MSI, DEB and RPM, and tells you to run `packageDmg`/`packageMsi`/`packageDeb`/`packageRpm` locally. Its release steps and signing section talk about installers and their SHA-256 checks. The ports block in section 50 of `kotlin/docs/engine-slices.md` (lines 11396-11418) still shows `LINUX_X64_DEB`/`LINUX_X64_RPM`, `Tampered`, `ReleaseSource.download` and `ThisMachine.handOver`, and ui-slices.md points readers to that section. The plan's grep was limited to `kotlin/docs` and `DMG\|MSI`, so it missed both. Update both to the archives and `showRelease`.
- **releasePageOf hands the system opener any URL that contains /releases/download/** (`kotlin/reroll-app/desktop/src/jvmMain/kotlin/com/yonatankarp/reroll/desktop/ThisComputer.kt`): The old download path only fetched HTTPS URLs on GitHub's hosts. Now `releasePageOf` only checks for the substring `/releases/download/`, and `latestOf` doesn't check the url either. Whatever the signed `latest.json` lists is passed to `open`/`explorer`/`xdg-open`. The signature limits the risk to someone holding the release key. Still, requiring `https://github.com/` in `releasePageOf` (the existing `onGitHub` rule) would keep the old defence in depth, matters most on Windows where `explorer` accepts more than URLs, and would make true again the ui-slices.md mutation note that 'an http archive' is refused.
- **Nothing tests that OK puts away the new 'download page is open' letter** (`kotlin/reroll-adapters/input/ui-compose/src/jvmTest/kotlin/com/yonatankarp/reroll/ui/update/UpdateHolderTest.kt`): `UpdateHolder.later()` now moves `HandedOver` to `Quiet`, and `UpdateOffer` draws a new HandedOver letter with OK. No test presses OK on that letter or calls `later()` from `HandedOver`, so dropping `HandedOver` from `later()` would go unnoticed and leave the letter stuck over the shelf. A one-line holder test would cover it.

## Round 1: 2 blocking, sent back to the build

2026-12-22 13:26:02 UTC · strong (high), opus

The code, workflow and script changes do what the spec and plan ask. Compose builds no installers now; `kotlin-release.yml` builds, archives and smoke-tests one zip or tar.gz per OS and architecture, with Java unset; `publish` and `preview` need every matrix job to pass; the updater now opens the release page instead of downloading; and the docs, notices and tests are updated. One thing is open: AC8 needs #294 closed, and it is open (reopened) with its decision comment already posted. A few docs outside `kotlin/docs` still describe the old installers.

### Acceptance criteria

- ✓ **AC1**: kotlin-release.yml: every matrix entry (darwin-aarch64, darwin-x86_64, windows-x86_64, linux-x86_64; the same four as before) runs createDistributable. The Archive step writes one .zip or .tar.gz and fails if dist/ holds anything else. build.gradle.kts has no targetFormats, so no DMG, MSI, DEB or RPM is built. latest-json.sh reads only *.zip and *.tar.gz.
- ✓ **AC2**: The smoke step on windows-latest unpacks with pwsh Expand-Archive, unsets JAVA_HOME, takes Java out of PATH, checks the resources and runs Re-roll/Re-roll.exe under timeout 120. A clean machine stays a manual pre-release check, as the plan says.
- ✓ **AC3**: Archived with `ditto -c -k --keepParent` and unsigned, the same as today's DMG. The smoke step on macOS unpacks with `ditto -x -k` and runs Contents/MacOS/Re-roll under a perl alarm. The release notes describe the same Open Anyway step.
- ✓ **AC4**: The ubuntu-22.04 job tars Re-roll/, then the smoke step runs `tar -xzf` and `xvfb-run -a Re-roll/bin/Re-roll`. A tarball needs neither DEB nor RPM tooling.
- ✓ **AC5**: savesFolder and playersFolder are unchanged and live in the system's data folders, outside the app. The update letter tells the player to replace the folder, saves kept. The archive holds only common/ resources.
- ✓ **AC6**: `publish` and `preview` both have `needs: [version, installers]`. A failed Gradle, Archive or smoke step on any matrix entry fails installers, so nothing is published (fail-fast false only lets the other OSes finish).
- ✓ **AC7**: The smoke step checks for THIRD_PARTY_NOTICES.md, THIRD_PARTY_LIBRARIES.md and plugins/adventures/goblin-ambush/adventure.yaml under each OS's app resources folder. The packs Sync, appResourcesRootDir and BundledContentTest are unchanged, so the content and narration clips bundled are the same as before.
- ≠ **AC8**: #294 has the decision comment, linking #321 for the licence-field and narration-notice items, but its state is open (reopened), not closed.
- ✓ **AC9**: The diff's file list has no .github/workflows/release.yml and nothing under app/, engine/, plugins/systems/ or tests/. The changes are in .github/scripts, kotlin-release.yml, README.md and kotlin/ only.

### Planned tests

- ✓ **InstallUpdateTest: the release page of the update chosen is shown**: InstallUpdateTest.kt asserts computer.shown == listOf(update)
- ✓ **InstallUpdateTest: a release page shown is told as handed over**: InstallUpdateTest.kt
- ✓ **InstallUpdateTest: a page the system cannot open is told with what it said**: InstallUpdateTest.kt: Result.failure(IllegalStateException("xdg-open was not found")) → Installed.Failed("xdg-open was not found")
- ✓ **InstallUpdateTest: choosing an update downloads nothing**: Dropped as the plan allows: ReleaseSource.download and Downloaded were removed, and a grep finds no `download(` in the update code.
- ✓ **InstallUpdateTest: delete tampered and download-failure tests**: Neither test is left in InstallUpdateTest.kt
- ✓ **CheckForUpdateTest: LINUX_X64 in 'a release with no installer for this machine offers nothing'**: CheckForUpdateTest.kt:80
- ✓ **ThisComputerTest: each system is told its platform**: ThisComputerTest.kt: macOS aarch64 and x86_64, Windows amd64, Linux amd64 → LINUX_X64, Linux aarch64 → null, plus Windows aarch64 and FreeBSD
- ✓ **ThisComputerTest: the release page is opened with the system's opener**: ThisComputerTest.kt checks open, explorer and xdg-open with the tag page URL
- ✓ **ThisComputerTest: an opener that answers non-zero fails with what it answered**: ThisComputerTest.kt: "xdg-open answered 3". An extra Windows explorer-answers-1 test covers the documented exception.
- ✓ **ThisComputerTest: an opener that cannot start fails with its message**: ThisComputerTest.kt
- ✓ **ThisComputerTest: releasePageOf rejects a url that is not a release download**: ThisComputerTest.kt: assertFailsWith<IllegalArgumentException>
- ✓ **github-releases tests and JSON fixtures updated for linux-x86_64**: LatestJsonTest uses linux-x86_64 and the .zip/.tar.gz URLs, and LINUX_X64 in the some-platforms test. GitHubReleasesTest keeps one .msi asset name (see suggestion).
- ✓ **ui-compose Updates.kt fixture urls and update view tests/fixtures**: Updates.kt uses a .zip URL. UpdateOfferTest, UpdateHolderTest, UpdatePicturesTest and R2ReadAloudTest use Download, PAGE_OPENED and the new texts, with the Tampered tests removed. The screenshots were re-recorded; decision 1 leaves recording them to CI.

### Blocking

- **Issue #294 is open, so AC8 is not met**: #294 has the decision comment, and it links #321 for the licence-field and narration-notice items (R10, R11). But GitHub shows its state as "open (reopened)", and AC8 needs it closed so that parity row H1 closes. Close it when the change lands, for example with "Closes #294" in PR #326 or `gh issue close 294` after the merge, and keep a note of which one.
- **AC8 is changed**: #294 has the decision comment, linking #321 for the licence-field and narration-notice items, but its state is open (reopened), not closed.

### Suggestions

- **docs/release.md still describes DMG, MSI, DEB and RPM installers** (`docs/release.md`): The README, changed in this diff, sends readers to docs/release.md for "what a build holds and how a release is made". That file still says Compose builds a DMG, an MSI, a DEB and an RPM, says the DEB runs on older systems, and says the release carries "installers". It describes the Kotlin release, not the Tauri one, so changing it doesn't touch AC9. Change it to describe the archives, the smoke test and the browser-based update.
- **Section 50 still lists the old update ports** (`kotlin/docs/engine-slices.md`): Lines 11396 to 11418 still show `Installed.Tampered`, `ReleaseSource.download`, `Downloaded` and `ThisMachine.handOver`. ui-slices.md's U6 section sends readers here for "the ports and use cases". Change these lines to the new `showRelease` port and the use case with no download.
- **Test fixture still uses an .msi asset name** (`kotlin/reroll-adapters/output/github-releases/src/jvmTest/kotlin/com/yonatankarp/reroll/github/release/GitHubReleasesTest.kt`): `MSI = "Re-roll-1.2.0-windows-x86_64.msi"` is still the asset served in the latest.json tests. Plan step 5 says to change the tests and fixtures to the archive names. The behaviour is the same, but renaming it to a `.zip` would keep the fixtures in line with what the release ships.
- **The URL handed to the system opener has no host or scheme check** (`kotlin/reroll-app/desktop/src/jvmMain/kotlin/com/yonatankarp/reroll/desktop/ThisComputer.kt`): Before this change, a download was only taken over HTTPS from GitHub's hosts. Now `releasePageOf` checks only that `/releases/download/` appears somewhere in the URL, then hands the result to `open`, `explorer` or `xdg-open`. latest.json is signed, so this is defence in depth. Still, checking that the URL is `https://github.com/` and doesn't start with `-` (which an opener could read as an option) would keep the guard the old download path had.

## Round 2: 2 blocking, sent back to the build

2026-12-22 13:28:24 UTC · strong (high), opus

The code matches the spec and plan: the release builds one archive per OS and architecture with createDistributable, smoke-tests each archive on its own runner, and blocks publishing if any one fails. The update offer now opens the release page and downloads nothing. The only blocker is still AC8: #294 has the decision comment and links #321, but it is still open (reopened). None of the four earlier suggestions has been addressed yet.

### Acceptance criteria

- ✓ **AC1**: kotlin-release.yml: every matrix entry runs :reroll-app:desktop:createDistributable. The Archive step writes one .zip (macOS ×2, Windows) or .tar.gz (Linux) and fails unless dist/ holds exactly one such file. build.gradle.kts has no targetFormats. latest-json.sh reads only .zip and .tar.gz.
- ✓ **AC2**: Smoke step, Windows branch: Expand-Archive, then Re-roll/Re-roll.exe under timeout 120, with JAVA_HOME unset and java/jdk removed from PATH. Main.kt's smoke flag makes the game quit with code 0 once its window is up.
- ✓ **AC3**: Smoke step, macOS branch: ditto -x -k, then Contents/MacOS/Re-roll under a perl alarm. The archives are unsigned like today's DMG, and the release notes describe the same Open Anyway step.
- ✓ **AC4**: Smoke step, Linux branch: tar -xzf, then xvfb-run Re-roll/bin/Re-roll on ubuntu-22.04. The tarball needs no DEB or RPM tooling, and the release notes say it works on any distribution.
- ✓ **AC5**: Saves and settings stay in savesFolder and playersFolder, which don't depend on the install path, so the packaging change doesn't touch them. The archive carries only resources.
- ✓ **AC6**: The Archive and Smoke steps are in the installers matrix job. publish and preview need that job, so one OS failing publishes nothing.
- ✓ **AC7**: The smoke step checks for THIRD_PARTY_NOTICES.md, THIRD_PARTY_LIBRARIES.md and plugins/adventures/goblin-ambush/adventure.yaml under the unpacked resources. The bundled resources (the packs Sync) are unchanged.
- ≠ **AC8**: #294 has the decision comment, linking #321 for the licence-field and narration-notice items, but its state is open (reopened), not closed.
- ✓ **AC9**: The diff touches only kotlin-release.yml, latest-json.sh, README.md and kotlin/. It doesn't touch release.yml, app/, engine/ or any TypeScript.

### Planned tests

- ✓ **InstallUpdateTest: the release page of the update chosen is shown**: InstallUpdateTest.kt:18
- ✓ **InstallUpdateTest: a release page shown is told as handed over**: InstallUpdateTest.kt:32
- ✓ **InstallUpdateTest: a page the system cannot open is told with what it said**: InstallUpdateTest.kt:44
- ✓ **InstallUpdateTest: choosing an update downloads nothing**: Dropped, as the plan allows: ReleaseSource.download and Downloaded were removed (the class docs show only latest()).
- ✓ **InstallUpdateTest: delete tampered and download-failure tests**: InstallUpdateTest.kt holds only the three tests above.
- ✓ **CheckForUpdateTest: LINUX_X64 in 'a release with no installer for this machine offers nothing'**: CheckForUpdateTest.kt:80 uses Platform.LINUX_X64.
- ✓ **ThisComputerTest: each system is told its platform**: ThisComputerTest.kt:21
- ✓ **ThisComputerTest: the release page is opened with the system's opener**: ThisComputerTest.kt:41
- ✓ **ThisComputerTest: an opener that answers non-zero fails with what it answered**: ThisComputerTest.kt:61, plus the Windows explorer test at :74
- ✓ **ThisComputerTest: an opener that cannot start fails with its message**: ThisComputerTest.kt:87
- ✓ **ThisComputerTest: releasePageOf rejects a url that is not a release download**: ThisComputerTest.kt:100
- ✓ **github-releases tests and JSON fixtures updated for linux-x86_64**: LatestJsonTest uses linux-x86_64 with .zip and .tar.gz URLs, and LINUX_X64 in the some-platforms test. GitHubReleasesTest.kt:305 still has one .msi asset name (see suggestion).
- ✓ **ui-compose Updates.kt fixture urls and update view tests/fixtures**: Updates.kt uses a .zip URL. UpdateOfferTest, UpdateHolderTest, UpdatePicturesTest and R2ReadAloudTest use DOWNLOAD, PAGE_OPENED and the new texts, and the Tampered tests are gone. Decision 1 leaves recording the screenshots to CI.

### Previous round

- ● still open (blocking): **Issue #294 is open, so AC8 is not met**
- ● still open (suggestion): **docs/release.md still describes DMG, MSI, DEB and RPM installers**
- ● still open (suggestion): **Section 50 still lists the old update ports**
- ● still open (suggestion): **Test fixture still uses an .msi asset name**
- ● still open (suggestion): **The URL handed to the system opener has no host or scheme check**
- ● still open (blocking): **AC8 is changed**

### Blocking

- **Issue #294 is open, so AC8 is not met**: #294 has the decision comment, and it links #321 for the licence-field and narration-notice items (R10, R11). But GitHub shows its state as "open (reopened)", and AC8 needs it closed so that parity row H1 closes. Close it when the change lands, for example with "Closes #294" in PR #326 or `gh issue close 294` after the merge, and keep a note of which one.
- **AC8 is changed**: #294 has the decision comment, linking #321 for the licence-field and narration-notice items, but its state is open (reopened), not closed.

### Suggestions

- **docs/release.md still describes DMG, MSI, DEB and RPM installers** (`docs/release.md`): The README, changed in this diff, sends readers to docs/release.md for "what a build holds and how a release is made". That file still says Compose builds a DMG, an MSI, a DEB and an RPM, says the DEB runs on older systems, and says the release carries "installers". It describes the Kotlin release, not the Tauri one, so changing it doesn't touch AC9. Change it to describe the archives, the smoke test and the browser-based update.
- **Section 50 still lists the old update ports** (`kotlin/docs/engine-slices.md`): Lines 11396 to 11418 still show `Installed.Tampered`, `ReleaseSource.download`, `Downloaded` and `ThisMachine.handOver`. ui-slices.md's U6 section sends readers here for "the ports and use cases". Change these lines to the new `showRelease` port and the use case with no download.
- **Test fixture still uses an .msi asset name** (`kotlin/reroll-adapters/output/github-releases/src/jvmTest/kotlin/com/yonatankarp/reroll/github/release/GitHubReleasesTest.kt`): `MSI = "Re-roll-1.2.0-windows-x86_64.msi"` is still the asset served in the latest.json tests. Plan step 5 says to change the tests and fixtures to the archive names. The behaviour is the same, but renaming it to a `.zip` would keep the fixtures in line with what the release ships.
- **The URL handed to the system opener has no host or scheme check** (`kotlin/reroll-app/desktop/src/jvmMain/kotlin/com/yonatankarp/reroll/desktop/ThisComputer.kt`): Before this change, a download was only taken over HTTPS from GitHub's hosts. Now `releasePageOf` checks only that `/releases/download/` appears somewhere in the URL, then hands the result to `open`, `explorer` or `xdg-open`. latest.json is signed, so this is defence in depth. Still, checking that the URL is `https://github.com/` and doesn't start with `-` (which an opener could read as an option) would keep the guard the old download path had.

## Round 3: 2 blocking, sent back to the build

2026-12-22 13:30:34 UTC · strong (high), opus

The code, workflow and docs do what the spec and plan ask. The release now builds createDistributable on each OS, zips the Mac and Windows builds and tars the Linux one, and smoke-tests each unpacked archive with Java removed from the environment. The update offer now opens the release page. AC8 is still not met: GitHub shows #294 as open (reopened). None of the four suggestions from the last round has been dealt with: docs/release.md, engine-slices.md section 50, the .msi fixture name, and the guard on the opener URL.

### Acceptance criteria

- ✓ **AC1**: kotlin-release.yml: every matrix entry runs :reroll-app:desktop:createDistributable for the four existing platforms. The Archive step writes one Re-roll-$VERSION-<platform>.zip or .tar.gz and fails if dist/ holds anything else. build.gradle.kts sets no targetFormats, so no installer is built.
- ✓ **AC2**: The Smoke test step on windows-latest unpacks with Expand-Archive, unsets JAVA_HOME, takes Java off PATH and runs Re-roll/Re-roll.exe under timeout 120. Main.kt's reroll.smoke makes the game exit after 5s.
- ✓ **AC3**: On the macos-latest and macos-15-intel jobs, ditto -x -k unpacks the archive and Re-roll.app/Contents/MacOS/Re-roll is started under perl alarm 120. The archive is unsigned like the old DMG, and the release notes keep the same Open Anyway steps.
- ✓ **AC4**: On ubuntu-22.04, tar -xzf unpacks the archive and xvfb-run -a Re-roll/bin/Re-roll starts it. The notes say it works on any distribution, and no DEB or RPM tooling is used.
- ✓ **AC5**: Saves and settings stay in the system's app-data folders (savesFolder/playersFolder are unchanged), and the archive carries only the bundled resources.
- ✓ **AC6**: Build, archive and smoke steps all run inside the installers matrix job, and publish/preview need that job, so a failure on any OS publishes nothing.
- ✓ **AC7**: The smoke step checks for THIRD_PARTY_NOTICES.md, THIRD_PARTY_LIBRARIES.md and plugins/adventures/goblin-ambush/adventure.yaml under the app's resources. The packs/appResourcesRootDir bundling is unchanged.
- ≠ **AC8**: #294 has the decision comment, which links #321 for the licence-field and narration-notice items, but GitHub shows it as open (reopened), not closed.
- ✓ **AC9**: The diff has no changes to release.yml, app/, engine/ or any TypeScript or Tauri files.

### Planned tests

- ✓ **InstallUpdateTest: the release page of the update chosen is shown**: InstallUpdateTest.kt:18
- ✓ **InstallUpdateTest: a release page shown is told as handed over**: InstallUpdateTest.kt:32
- ✓ **InstallUpdateTest: a page the system cannot open is told with what it said**: InstallUpdateTest.kt:44
- ✓ **InstallUpdateTest: choosing an update downloads nothing**: Dropped, which the plan allows once ReleaseSource.download is removed. It and Downloaded are removed, and the class docs show only latest().
- ✓ **InstallUpdateTest: delete tampered and download-failure tests**: InstallUpdateTest.kt holds only the three tests above.
- ✓ **CheckForUpdateTest: LINUX_X64 in 'a release with no installer for this machine offers nothing'**: CheckForUpdateTest.kt:78. No LINUX_X64_DEB or LINUX_X64_RPM is left in the Kotlin sources.
- ✓ **ThisComputerTest: each system is told its platform**: ThisComputerTest.kt:21
- ✓ **ThisComputerTest: the release page is opened with the system's opener**: ThisComputerTest.kt:41
- ✓ **ThisComputerTest: an opener that answers non-zero fails with what it answered**: ThisComputerTest.kt:61, plus the Windows explorer test at :74
- ✓ **ThisComputerTest: an opener that cannot start fails with its message**: ThisComputerTest.kt:87
- ✓ **ThisComputerTest: releasePageOf rejects a url that is not a release download**: ThisComputerTest.kt:100
- ✓ **github-releases tests and JSON fixtures updated for linux-x86_64**: LatestJsonTest uses linux-x86_64 with .zip and .tar.gz URLs, and LINUX_X64 in the some-platforms test. GitHubReleasesTest.kt:305 still has one .msi asset name (a suggestion still open).
- ✓ **ui-compose Updates.kt fixture urls and update view tests/fixtures**: Updates.kt uses a .zip URL. UpdateOfferTest, UpdateHolderTest, UpdatePicturesTest and R2ReadAloudTest use DOWNLOAD, PAGE_OPENED and the new texts, and the Tampered tests are gone. Decision 1 leaves recording the screenshots to CI.

### Previous round

- ● still open (blocking): **Issue #294 is open, so AC8 is not met**: GitHub still shows #294 as open (reopened). Close it when the change lands, by 'Closes #294' in PR #326 or by gh issue close 294 after the merge.
- ● still open (suggestion): **docs/release.md still describes DMG, MSI, DEB and RPM installers**: docs/release.md lines 3-46 still say Compose builds a DMG, an MSI, a DEB and an RPM, and talk about installers and their SHA-256 checks.
- ● still open (suggestion): **Section 50 still lists the old update ports**: kotlin/docs/engine-slices.md lines 11396-11418 still show Tampered, ReleaseSource.download, Downloaded and ThisMachine.handOver.
- ● still open (suggestion): **Test fixture still uses an .msi asset name**: GitHubReleasesTest.kt:305 still has MSI = "Re-roll-1.2.0-windows-x86_64.msi", and it is used at lines 29 and 48.
- ● still open (suggestion): **The URL handed to the system opener has no host or scheme check**: releasePageOf in ThisComputer.kt still checks only that '/releases/download/' appears in the URL. It has no https://github.com/ prefix check and no guard against a leading '-'.
- ● still open (blocking): **AC8 is changed**: #294 is still open (reopened) on GitHub, and AC8 needs it closed.

### Blocking

- **Issue #294 is open, so AC8 is not met**: #294 has the decision comment, and it links #321 for the licence-field and narration-notice items (R10, R11). But GitHub shows its state as "open (reopened)", and AC8 needs it closed so that parity row H1 closes. Close it when the change lands, for example with "Closes #294" in PR #326 or `gh issue close 294` after the merge, and keep a note of which one.
- **AC8 is changed**: #294 has the decision comment, linking #321 for the licence-field and narration-notice items, but its state is open (reopened), not closed.

### Suggestions

- **docs/release.md still describes DMG, MSI, DEB and RPM installers** (`docs/release.md`): The README, changed in this diff, sends readers to docs/release.md for "what a build holds and how a release is made". That file still says Compose builds a DMG, an MSI, a DEB and an RPM, says the DEB runs on older systems, and says the release carries "installers". It describes the Kotlin release, not the Tauri one, so changing it doesn't touch AC9. Change it to describe the archives, the smoke test and the browser-based update.
- **Section 50 still lists the old update ports** (`kotlin/docs/engine-slices.md`): Lines 11396 to 11418 still show `Installed.Tampered`, `ReleaseSource.download`, `Downloaded` and `ThisMachine.handOver`. ui-slices.md's U6 section sends readers here for "the ports and use cases". Change these lines to the new `showRelease` port and the use case with no download.
- **Test fixture still uses an .msi asset name** (`kotlin/reroll-adapters/output/github-releases/src/jvmTest/kotlin/com/yonatankarp/reroll/github/release/GitHubReleasesTest.kt`): `MSI = "Re-roll-1.2.0-windows-x86_64.msi"` is still the asset served in the latest.json tests. Plan step 5 says to change the tests and fixtures to the archive names. The behaviour is the same, but renaming it to a `.zip` would keep the fixtures in line with what the release ships.
- **The URL handed to the system opener has no host or scheme check** (`kotlin/reroll-app/desktop/src/jvmMain/kotlin/com/yonatankarp/reroll/desktop/ThisComputer.kt`): Before this change, a download was only taken over HTTPS from GitHub's hosts. Now `releasePageOf` checks only that `/releases/download/` appears somewhere in the URL, then hands the result to `open`, `explorer` or `xdg-open`. latest.json is signed, so this is defence in depth. Still, checking that the URL is `https://github.com/` and doesn't start with `-` (which an opener could read as an option) would keep the guard the old download path had.

## Round 1: passed

2026-12-22 14:05:14 UTC · strong (high), opus

The change does what the spec and plan ask. Compose now builds only the app folder (`createDistributable`). The release workflow zips it on macOS and Windows and tars it on Linux, for the same four platforms as before. Each archive is unpacked, its notices and a bundled adventure are checked, and the game is started from the archive's own runtime with `JAVA_HOME` unset and Java taken off PATH; if any OS fails, `publish` and `preview` don't run. The update offer now opens the release page, `download`, `Tampered` and the DEB/RPM platforms are gone, and #294 has the decision, links #321 and is closed. All I found are suggestions: some docs and comments still describe the old installers and downloads, and the page the game opens is no longer checked against GitHub's hosts.

### Acceptance criteria

- ✓ **AC1**: kotlin-release.yml: the matrix keeps the same four platforms (darwin-aarch64, darwin-x86_64, windows-x86_64, linux-x86_64), and every entry runs `createDistributable`. The Archive step writes one `.zip` (macOS, Windows) or `.tar.gz` (Linux) and fails unless dist/ holds exactly one such file. build.gradle.kts has no targetFormats, the rpm apt step is gone, and artifacts are named `archives-*`.
- ✓ **AC2**: Smoke step, Windows branch: unpacks with pwsh Expand-Archive, checks the notices, unsets JAVA_HOME, takes java/jdk entries off PATH, and runs `Re-roll/Re-roll.exe` under `timeout 120`. With `-Dreroll.smoke=true`, Main.kt quits after 5 s via `exitApplication`. The plan accepts that runners always have Java installed and leaves a clean-machine run as a manual pre-release check.
- ✓ **AC3**: macOS smoke on macos-latest and macos-15-intel: unpacked with `ditto -x -k`, then `Re-roll.app/Contents/MacOS/Re-roll` run under a perl alarm. The app is unsigned, like today's DMG, so Gatekeeper behaves as before, and the release notes keep the same Open Anyway steps.
- ✓ **AC4**: Linux smoke on ubuntu-22.04: `tar -xzf`, then `xvfb-run -a Re-roll/bin/Re-roll` under `timeout 120`. A plain tarball needs no DEB or RPM tooling, and the release notes say it runs on any distribution.
- ✓ **AC5**: `savesFolder` and `PreferencesFile` (Main.kt) are unchanged and live in the system's app-data folder, not the install path. The archive carries only the `packs` resources. The release notes and `UpdateOffer` say saves are kept outside the folder.
- ✓ **AC6**: `preview` and `publish` both have `needs: [version, installers]`. A failed build, archive check or smoke step in any matrix entry fails `installers`, so nothing is published. `fail-fast: false` only lets the other OSes finish.
- ✓ **AC7**: The smoke step checks for `THIRD_PARTY_NOTICES.md`, `THIRD_PARTY_LIBRARIES.md` and `plugins/adventures/goblin-ambush/adventure.yaml` under the unpacked app's resources. Compose flattens `common/`, so the step correctly uses `resources/` rather than the plan's `resources/common`. The `packs` Sync, and with it the bundled content and narration, is unchanged, and `BundledContentTest` still covers it.
- ✓ **AC8**: On GitHub, #294 has the 2026-12-21 comment recording the decision (NSIS and AppImage dropped; per-OS archives with a bundled runtime replace DMG/MSI/DEB/RPM). It links #321 for the licence-field and narration-notice items, and the issue is closed (completed).
- ✓ **AC9**: The diff touches only `.github/scripts/latest-json.sh`, `kotlin-release.yml`, `README.md` and files under `kotlin/`. `release.yml`, `app/`, `engine/` and the TypeScript aren't in it.

### Planned tests

- ✓ **InstallUpdateTest: the release page of the update chosen is shown**: InstallUpdateTest.kt asserts `computer.shown == listOf(update)`.
- ✓ **InstallUpdateTest: a release page shown is told as handed over**: InstallUpdateTest.kt asserts `Installed.HandedOver`.
- ✓ **InstallUpdateTest: a page the system cannot open is told with what it said**: InstallUpdateTest.kt: `Result.failure(IllegalStateException("xdg-open was not found"))` gives `Installed.Failed("xdg-open was not found")`.
- ✓ **InstallUpdateTest: choosing an update downloads nothing (or dropped if download removed)**: `ReleaseSource.download`, `Downloaded` and the adapter's download are removed (ReleaseSource.kt, GitHubReleases.kt), so the plan lets this test go, and it is gone. The tampered and download-failure tests are deleted.
- ✓ **Computer fixture: shown list and shown Result**: fixtures/Computer.kt has `shown: MutableList<Update>` and `opened: Result<Unit>`. The plan named both `shown`, so the Result needed a different name.
- ✓ **CheckForUpdateTest: LINUX_X64 in a release with no installer for this machine offers nothing**: CheckForUpdateTest.kt line 80 uses `Platform.LINUX_X64`.
- ✓ **ThisComputerTest: each system is told its platform**: Covers Mac aarch64 and x86_64, Windows amd64, Linux amd64 → LINUX_X64 and Linux aarch64 → null, plus Windows aarch64 and FreeBSD → null.
- ✓ **ThisComputerTest: the release page is opened with the system's opener**: Records `[open|explorer|xdg-open, https://github.com/o/r/releases/tag/kotlin-v1.2.0]` for each OS.
- ✓ **ThisComputerTest: an opener that answers non-zero fails with what it answered**: Linux opener answering 3 gives "xdg-open answered 3". An added test covers Windows' explorer answering 1, which ui-slices.md documents.
- ✓ **ThisComputerTest: an opener that cannot start fails with its message**: An IOException from the opener comes back as its message.
- ✓ **ThisComputerTest: releasePageOf rejects a url that is not a release download**: `assertFailsWith<IllegalArgumentException>` on `https://github.com/o/r/archive/main.zip`.
- ✓ **github-releases tests and JSON fixtures updated to linux-x86_64**: LatestJsonTest uses `.zip`/`.tar.gz` urls and `LINUX_X64`, with the `-deb`/`-rpm` keys gone. GitHubReleasesTest still has a leftover `.msi` fixture url (see suggestion).
- ✓ **ui-compose fixtures/Updates.kt urls to .zip/.tar.gz**: `RE_ROLL_1_2`'s url is `Re-roll-1.2.0-darwin-aarch64.zip`.
- ✓ **Update offer view tests and recorded fixtures updated to the new text**: UpdateOfferTest, UpdateHolderTest, UpdatePicturesTest and R2ReadAloudTest now use DOWNLOAD, PAGE_OPENED and the new wording, and the Tampered tests are replaced with Failed. The update screenshots were re-recorded (decision 1 leaves pictures to CI).

### Suggestions

- **The release doc the README points to still describes DMG, MSI, DEB and RPM installers** (`docs/release.md`): The README now says `docs/release.md` "says what a build holds and how a release is made". That file still says Compose builds a DMG for each Mac, an MSI, a DEB and an RPM, and that `latest.json` lists each installer. Plan step 9 only grepped `kotlin/docs`, so this was missed. Rewrite it the way `ui-slices.md`'s U6 section was rewritten.
- **Comments still describe the removed download path** (`kotlin/reroll-application/port/src/commonMain/kotlin/com/yonatankarp/reroll/application/port/input/update/InstallUpdate.kt`): These comments still describe the removed download:
- `InstallUpdate`'s KDoc still says the installer is downloaded, checked against the release key and handed to the system's installer.
- `ReleaseShelf`'s KDoc still mentions `[downloaded]` and the installers asked for, neither of which exists now.
- `fixtures/Releases.kt` ends with a comment ("The bytes of an installer that downloaded…") with nothing under it.
- `LatestJson.kt`'s KDoc still says "Where an installer may be downloaded from".
- In `kotlin/CLAUDE.md`, the ui-compose `update` package is still described as "installed only when the player says so".
Update them to say the release page is opened.
- **The GitHubReleases test fixture still lists an MSI and serves its bytes** (`kotlin/reroll-adapters/output/github-releases/src/jvmTest/kotlin/com/yonatankarp/reroll/github/release/GitHubReleasesTest.kt`): `listed` still points at `Re-roll-1.2.0-windows-x86_64.msi`, and the page still serves `MSI to installerBytes`, though nothing downloads now. Plan step 5 asked for the fixtures to match the archives. A `.zip` url, without the unused bytes, would keep the test honest about what a release lists.
- **The page handed to the system's opener is no longer checked to be on GitHub** (`kotlin/reroll-app/desktop/src/jvmMain/kotlin/com/yonatankarp/reroll/desktop/ThisComputer.kt`): Before, the installer's url went through `onGitHub` (HTTPS, GitHub's hosts) before anything used it. Now `releasePageOf` only checks that `/releases/download/` appears in the url, then passes the result to `open`, `explorer` or `xdg-open`. The url comes from the signed `latest.json`, so this isn't exploitable without the release key. Still, also requiring `https://github.com/` in `releasePageOf`, with a test, would keep the old check as a second line of defence for what goes to a system command.
