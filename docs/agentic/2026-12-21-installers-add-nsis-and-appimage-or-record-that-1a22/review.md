# Review: Installers: add NSIS and AppImage, or record that they are dropped

| | |
|---|---|
| Ticket | `t-mxx2q4vn-1a22` |
| Rounds | 5 |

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
