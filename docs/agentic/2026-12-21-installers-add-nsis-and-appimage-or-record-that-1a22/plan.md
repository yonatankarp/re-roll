# Plan: Installers: add NSIS and AppImage, or record that they are dropped

| | |
|---|---|
| Ticket | `t-mxx2q4vn-1a22` |
| State | approved |
| Checks | `PATH="$HOME/.nvm/versions/node/v26.13.0/bin:$PATH" npm run typecheck && PATH="$HOME/.nvm/versions/node/v26.13.0/bin:$PATH" npm run lint && PATH="$HOME/.nvm/versions/node/v26.13.0/bin:$PATH" npm run format:check && PATH="$HOME/.nvm/versions/node/v26.13.0/bin:$PATH" npm run check-pack:fixtures && PATH="$HOME/.nvm/versions/node/v26.13.0/bin:$PATH" npm run check-bundle && cd kotlin && ./gradlew :reroll-app:desktop:checkNotices :reroll-application:usecase:jvmTest :reroll-adapters:output:github-releases:jvmTest :reroll-adapters:output:save-json:jvmTest :reroll-adapters:output:content-yaml:jvmTest :reroll-adapters:input:ui-compose:jvmTest :reroll-app:desktop:jvmTest :reroll-app:desktop:createDistributable` |
| Versions | 1 |

## Plan

## Goal
Replace the Kotlin desktop game's DMG/MSI/DEB/RPM with one portable archive per OS, each holding the app and its bundled Java runtime. Smoke-test every archive in `kotlin-release.yml`, point the in-game update offer at the release page, record the decision on #294 and close it.

**Base branch:** the Kotlin code lives only on `claude/kotlin-rewrite`. The builder first rebases this ticket's branch onto `origin/claude/kotlin-rewrite` and merges it back there, as the owner decided. All paths below are on that branch.

## Changes

### 1. `kotlin/reroll-app/desktop/build.gradle.kts`
- In `compose.desktop.application.nativeDistributions`, replace `targetFormats(TargetFormat.Dmg, TargetFormat.Msi, TargetFormat.Deb, TargetFormat.Rpm)` with `targetFormats()`, so no installer format is built. Remove the now-unused `TargetFormat` import.
- In `windows { }`, remove `upgradeUuid`, `perUserInstall`, `menu` and `shortcut`, which only affect the MSI. Keep `iconFile`.
- In `linux { }`, remove `packageName`, `appCategory` and `menuGroup`, which only affect the DEB and RPM. Keep `iconFile`.
- Rewrite the comment above `compose.desktop`: `./gradlew :reroll-app:desktop:createDistributable` builds the app folder for this OS, with the runtime bundled (`build/compose/binaries/main/app/`). The release zips it on macOS and Windows and tars it on Linux. It is unsigned.
- In the `notices` header text, replace "installers" with "archives" (3 places). Then run `./gradlew :reroll-app:desktop:notices` and commit the rewritten `kotlin/THIRD_PARTY_LIBRARIES.md` so `checkNotices` passes.

### 2. `kotlin/reroll-app/desktop/src/jvmMain/kotlin/com/yonatankarp/reroll/desktop/Main.kt`
- Add `internal val smoke: Boolean = System.getProperty("reroll.smoke") == "true"`.
- Inside the main `Window { }` content, add `if (smoke) LaunchedEffect(Unit) { delay(5.seconds); exitApplication() }`. A start-up smoke test therefore quits with code 0 once the window has been composed.
- Remove the `ThisComputer.sweep()` call (see 4).

### 3. Update port and use case (`kotlin/reroll-application/`)
- `port/.../input/update/Platform.kt`: replace `LINUX_X64_DEB` and `LINUX_X64_RPM` with a single `LINUX_X64`. Saves are pre-release, so no migration is needed.
- `port/.../output/ThisMachine.kt`: replace `fun handOver(update: Update, bytes: ByteArray): Result<Unit>` with `fun showRelease(update: Update): Result<Unit>`, which opens the release page of `update` in the system browser.
- `port/.../input/update/Installed.kt`: remove `Installed.Tampered`. Keep `HandedOver`, which now means "the release page was opened", and `Failed(message)`.
- `usecase/.../InstallUpdateService.kt`: `invoke(update)` no longer downloads. It returns `Installed.HandedOver` when `machine.showRelease(update)` succeeds, and `Installed.Failed(<the throwable's message, extracted as the service does today>)` otherwise.
- If `InstallUpdateService` was the only caller of `ReleaseSource.download` (check with grep), remove `download`, its `Downloaded` type, the adapter's implementation in `reroll-adapters/output/github-releases` and the fake in `usecase/src/commonTest/.../fixtures`.
- `usecase/src/commonTest/.../fixtures/Computer.kt`: replace `handedOver` with `shown: List<Update>` and `started` with `shown: Result<Unit>`.
- `InstallUpdateTest`, rewritten:
  - `the release page of the update chosen is shown`: `computer.shown == listOf(update)`.
  - `a release page shown is told as handed over`.
  - `a page the system cannot open is told with what it said`: `Result.failure(IllegalStateException("xdg-open was not found"))` → `Installed.Failed("xdg-open was not found")`.
  - `choosing an update downloads nothing`: `releases.downloads` is empty, or this test is dropped if `download` was removed.
  - Delete the tampered and download-failure tests.
- `CheckForUpdateTest`: replace `LINUX_X64_DEB` with `LINUX_X64` in `a release with no installer for this machine offers nothing`.

### 4. `kotlin/reroll-app/desktop/src/jvmMain/.../ThisComputer.kt` and `ThisComputerTest.kt`
- Drop the `debian`, `temp` and `start` constructor parameters. Add `private val open: (List<String>) -> Int? = ::opened`.
- `platformOf(system, processor)`: Linux x64 → `Platform.LINUX_X64`.
- `showRelease(update) = runCatching { val command = listOf(openerOf(system), releasePageOf(update.installer.url)); val answered = open(command); if (answered != null && answered != 0) throw IOException("${command.first()} answered $answered") }`. `openerOf` is the existing helper in `DesktopFolder.kt`. Keep the `system` value as a property.
- `internal fun releasePageOf(url: String): String`: given `https://github.com/o/r/releases/download/kotlin-v1.2.0/Re-roll-1.2.0-darwin-aarch64.zip`, return `https://github.com/o/r/releases/tag/kotlin-v1.2.0`. A url without `/releases/download/` throws `IllegalArgumentException`.
- Delete `sweep`, `handOver`, `Platform.format`, `Platform.opening` and `LEFT_FOR_THE_INSTALLER`. Fix any `Updates.kt` callers.
- Update the KDoc to the new behaviour.
- `ThisComputerTest`, rewritten:
  - `each system is told its platform`: macOS aarch64 and x86_64, Windows amd64, Linux amd64 → `LINUX_X64`, Linux aarch64 → null.
  - `the release page is opened with the system's opener`: the command recorded by `open` is `[openerOf(system), "https://github.com/o/r/releases/tag/kotlin-v1.2.0"]`.
  - `an opener that answers non-zero fails with what it answered`.
  - `an opener that cannot start fails with its message`.
  - `releasePageOf rejects a url that is not a release download`.

### 5. `reroll-adapters/output/github-releases` (main and test)
- Where `latest.json` platform keys are mapped to `Platform` (grep `linux-x86_64-deb`), map `"linux-x86_64"` to `LINUX_X64` and drop the `-deb`/`-rpm` keys. Update its tests and JSON fixtures to match.
- Update `ui-compose/src/jvmTest/.../fixtures/Updates.kt` urls to `.zip`/`.tar.gz`.

### 6. `reroll-adapters/input/ui-compose` (update offer)
- Find the update offer by grepping `Installed.HandedOver` and `Installed.Tampered`.
- Change the action label from its install wording to "Download".
- After `HandedOver`, show "The download page is open in your browser."
- Remove the `Tampered` branch.
- Update that view's tests and recorded fixtures to the new text.

### 7. `.github/scripts/latest-json.sh`
- Loop over `dist/Re-roll-*.zip dist/Re-roll-*.tar.gz`.
- Get the platform with `platform=${name#Re-roll-"$version"-}; platform=${platform%.tar.gz}; platform=${platform%.zip}`.
- Delete the `deb | rpm` case.
- Update the header comment ("archives").

### 8. `.github/workflows/kotlin-release.yml`
- **Header comment:** it now describes archives.
- **Matrix:** every entry gets `tasks: :reroll-app:desktop:createDistributable`. Remove the `rpm` apt step. Keep the `checkNotices` and jvmTest tasks in the Gradle step. Change the ubuntu-22.04 comment to say the build targets older glibc.
- **"Archive" step** (bash, env VERSION). It writes `dist/Re-roll-$VERSION-${{ matrix.platform }}.<ext>`:
  - macOS: `ditto -c -k --keepParent kotlin/reroll-app/desktop/build/compose/binaries/main/app/Re-roll.app dist/…zip`.
  - Linux: `tar -czf dist/…tar.gz -C kotlin/reroll-app/desktop/build/compose/binaries/main/app Re-roll`.
  - Windows: `pwsh -c "Compress-Archive -Path kotlin/reroll-app/desktop/build/compose/binaries/main/app/Re-roll -DestinationPath dist/…zip"`.
  - The step ends with a check that fails if any file in `dist/` is not `*.zip` or `*.tar.gz`, or if there isn't exactly one file.
- **"Smoke test the archive" step** (bash, `timeout-minutes: 5`, env `JAVA_TOOL_OPTIONS=-Dreroll.smoke=true`):
  1. Unpack into `$RUNNER_TEMP/unpacked`: `ditto -x -k` on macOS, `tar -xzf` on Linux, `pwsh Expand-Archive` on Windows.
  2. Unset `JAVA_HOME` and remove setup-java's bin from PATH.
  3. Check that `THIRD_PARTY_NOTICES.md` and `THIRD_PARTY_LIBRARIES.md` exist under the app's resources folder: `Re-roll.app/Contents/app/resources/common` on macOS, `Re-roll/app/resources/common` on Windows, `Re-roll/lib/app/resources/common` on Linux.
  4. Run the launcher (`Re-roll.app/Contents/MacOS/Re-roll`, `Re-roll/Re-roll.exe`, or `xvfb-run -a Re-roll/bin/Re-roll`) under `timeout 120`. Fail on a non-zero exit or a timeout.
- **Upload:** artifact name `archives-${{ matrix.platform }}`. Change the `pattern:` in `preview` and `publish` to `archives-*`.
- **Release notes:** macOS: unzip and drag Re-roll to Applications; first open goes through Privacy & Security, Open Anyway. Windows: unzip and run `Re-roll.exe`; SmartScreen: More info, Run anyway. Linux: `tar -xzf` and run `Re-roll/bin/Re-roll`, on any distribution. Saves live outside the folder, so a new version can replace it. `latest.json` is what the game reads to offer a new release, whose page it opens.
- `publish` keeps `needs: [version, installers]`, so a failed archive or smoke test on any OS publishes nothing.

### 9. Docs on the Kotlin branch
- In `kotlin/docs/ui-slices.md` ("U6 in detail") and any doc that names the DMG/MSI/DEB/RPM (grep `DMG\|MSI` in `kotlin/docs`), replace the installer description with the archives and the browser-based update.

### 10. GitHub issues, with `gh`
- Open a new issue, "Adventure manifests: licence field; narration clips in the notices", carrying the two U10b leftovers from #294. If an open issue already tracks them (`gh issue list --search "narration notices"`), comment there instead.
- Comment on #294: NSIS and AppImage are dropped. The Kotlin desktop release ships per-OS archives with a bundled Java runtime in place of DMG/MSI/DEB/RPM (link the merge). Link the issue above. Then `gh issue close 294`, which closes parity row H1.

### Not changed
`.github/workflows/release.yml`, `app/`, `engine/` and all TypeScript (AC9).

## Verification
- AC1: a `gh workflow run kotlin-release.yml --ref <branch>` run's artifacts are four `archives-*` artifacts holding only `.zip`/`.tar.gz` (three zips, one tar.gz). The Archive step's own check fails if anything else appears.
- AC2: the windows-latest smoke step unpacks with Expand-Archive and starts `Re-roll.exe`, with no `JAVA_HOME` and Java off PATH.
- AC3: the macos-latest and macos-15-intel smoke steps (ditto unpack, start the app). The archives are unsigned, like today's DMG, so Gatekeeper behaves as before, and the release notes describe the same Open Anyway step. A manual open on a Mac is listed as a pre-release check.
- AC4: the ubuntu-22.04 smoke step (tar unpack, start). A tarball has no dependency on DEB or RPM tooling.
- AC5: saves and settings live in the desktop folders, which don't depend on the install path; the existing `:reroll-app:desktop:jvmTest` suite covers them. The archive carries only `common/` resources, never saves.
- AC6: any failed `installers` job (build, smoke or archive check) blocks `publish` and `preview` through `needs`.
- AC7: the smoke step's notices check, plus the existing desktop tests that read `reroll.bundled` (the `packs` Sync, unchanged).
- AC8: `gh issue view 294 --json state,comments` shows the comment and that it's closed.
- AC9: `git diff --exit-code origin/claude/kotlin-rewrite -- .github/workflows/release.yml app engine` prints nothing.
- Locally: run the `checkCommand`. Then run `JAVA_TOOL_OPTIONS=-Dreroll.smoke=true kotlin/reroll-app/desktop/build/compose/binaries/main/app/Re-roll.app/Contents/MacOS/Re-roll` and check it exits 0.

### CI notes
- CI configs read: `ci.yml` and `release.yml` in this worktree, and `kotlin-release.yml` from the Kotlin checkout. The Kotlin branch's own `ci.yml` could not be seen here, so any Kotlin CI jobs it has are not in `ciOnly`.
- `npm test` is left to CI, as CLAUDE.md says.

## Risks and open questions
- **Smoke test vs. a clean machine:** the smoke test proves the game starts from the unpacked folder with its bundled runtime. It can't prove "a machine without Java", because runners always have Java installed. Unsetting `JAVA_HOME` and dropping Java from PATH is the nearest check. A manual run on a clean machine is still a pre-release check.
- **Empty format list:** `targetFormats()` with no arguments must leave `createDistributable` working. If Compose then builds every format, the builder keeps the empty set and relies on the workflow never calling `package*` tasks.
- **macOS quarantine:** Finder marks unzipped apps as downloaded, the same as a DMG's contents, so players see the same warning as today and nothing new.
- **Check command environment:** the `checkCommand` assumes Node from nvm at the CLAUDE.md path and a JDK 21 that Gradle finds without downloading a toolchain.

### CI only

- `npm run typecheck, lint, format:check, check-pack, check-pack:fixtures, check-bundle, npm test` (ci.yml / check (ubuntu-latest); pull request, push to main, manual): different OS, Linux matrix entry
- `npm run typecheck, lint, format:check, check-pack, check-pack:fixtures, check-bundle, npm test` (ci.yml / check (windows-latest); pull request, push to main, manual): different OS, Windows matrix entry
- `npm test` (ci.yml / check (macos-latest); pull request, push to main, manual): other, CLAUDE.md says the test suites run only in GitHub CI, never locally
- `npm run check-pack` (ci.yml / check (macos-latest); pull request, push to main, manual): other, check-pack reads books/, which a worktree doesn't have and the sandbox can't provide
- `npm run test:coverage` (ci.yml / coverage; pull request, push to main, manual): different OS, pinned to ubuntu-latest
- `npm run notices -- --check, ui:build, cargo clippy, cargo test` (ci.yml / tauri (ubuntu-latest, windows-latest); pull request, push to main, manual): different OS, Linux and Windows matrix entries
- `npm run ui:build, cargo clippy, cargo test` (ci.yml / tauri (macos-latest); pull request, push to main, manual): network, cargo fetches crates from crates.io, which isn't allowed
- `npm run test:ui -- --project=chromium|webkit` (ci.yml / ui (chromium, webkit); pull request, push to main, manual): different OS, pinned to ubuntu-latest; also a test suite CLAUDE.md keeps in CI
- `npm run test:soak, npm run bot:check` (ci.yml / nightly; nightly, manual): different OS, pinned to ubuntu-latest
- `npx tauri build --debug` (ci.yml / bundle (ubuntu-latest, windows-latest, macos-latest); weekly, manual): network, Rust crates come from crates.io; Linux and Windows entries are also other OSes
- `tauri-action build and upload` (release.yml / draft, build (macos, windows, ubuntu-22.04); tag push v*, manual): needs secrets, uses GITHUB_TOKEN and Apple/Windows signing secrets
- `gradlew checkNotices, jvmTests, createDistributable, archive check and smoke test` (kotlin-release.yml / installers (macos-15-intel, windows-latest, ubuntu-22.04); tag push kotlin-v*, manual, workflow_call from CI): different OS, Intel macOS, Windows and Linux runners
- `archive with ditto and smoke-test the unpacked app` (kotlin-release.yml / installers (macos-latest); tag push kotlin-v*, manual, workflow_call from CI): other, launches the GUI app from an unpacked release archive, which needs the runner's window session
- `latest-json.sh with a throwaway key` (kotlin-release.yml / preview; manual, workflow_call from CI): different OS, pinned to ubuntu-latest and needs the other jobs' artifacts
- `sign latest.json and draft the release` (kotlin-release.yml / publish; tag push kotlin-v*): needs secrets, uses RE_ROLL_UPDATE_KEY and the GitHub token

## Visual check

Skipped: The only UI change is the update offer's label and message, which appear only when GitHub has a newer release than the running build, so there is no way to show it on demand. The rest is packaging and CI.

## Task list

1. **Rebase onto claude/kotlin-rewrite; build the app folder, not installers**: Rebase the branch onto origin/claude/kotlin-rewrite. Changes 1 and 2: empty targetFormats, drop MSI/DEB/RPM-only options, new comment and notices wording, regenerate THIRD_PARTY_LIBRARIES.md, add the reroll.smoke quit and remove the sweep call in Main.kt. (AC1, AC7) Check: `cd kotlin && ./gradlew :reroll-app:desktop:checkNotices :reroll-app:desktop:createDistributable`
2. **Update offer opens the release page**: Changes 3–6: Platform.LINUX_X64, ThisMachine.showRelease, InstallUpdateService without download, Installed.Tampered removed, ThisComputer and releasePageOf, the github-releases key mapping, the UI label and message, with the tests named in the plan. (AC5) Check: `cd kotlin && ./gradlew :reroll-application:usecase:jvmTest :reroll-adapters:output:github-releases:jvmTest :reroll-adapters:input:ui-compose:jvmTest :reroll-app:desktop:jvmTest`
3. **Release workflow builds, checks and smoke-tests archives**: Changes 7–9: latest-json.sh platform parsing, kotlin-release.yml archive, format check and smoke-test steps, artifact names, release notes, Kotlin docs. (AC1, AC2, AC3, AC4, AC6, AC7, AC9) Check: `bash -n .github/scripts/latest-json.sh && git diff --exit-code origin/claude/kotlin-rewrite -- .github/workflows/release.yml app engine`
4. **Record the decision on GitHub**: Change 10: open or route the issue for the licence field and narration notices, comment the decision on #294 with links, and close #294. (AC8) Check: `gh issue view 294 --json state -q .state | grep -qx CLOSED`

## Plan check: handed to you

I couldn't confirm the Kotlin paths: they live only on claude/kotlin-rewrite, and this worktree has no kotlin/ folder. Even so, the plan can't be built as is. Several steps act outside the worktree and need the person's approval: merging into claude/kotlin-rewrite, dispatching kotlin-release.yml, and the gh issue work. AC5 and the content and narration half of AC7 have no check. Most of AC1–AC4 and AC6 is proven only by that dispatched workflow run.

- ✓ **AC1**: Changes 1, 7 and 8 set an empty targetFormats, use createDistributable, and add an Archive step that fails unless dist/ holds exactly one .zip or .tar.gz. The only proof is a dispatched `gh workflow run kotlin-release.yml` run (Verification). That is an action outside the worktree, and task 3's check (bash -n plus git diff) doesn't exercise it.
- ✓ **AC2**: Change 8 adds a windows-latest smoke step: Expand-Archive, then Re-roll.exe with JAVA_HOME unset and Java off PATH, quitting through the reroll.smoke flag from change 2. It runs only in the dispatched kotlin-release run.
- ✓ **AC3**: The macOS smoke steps (ditto unpack, launch Contents/MacOS/Re-roll) prove the app starts. The archive stays unsigned like today's DMG, which R9 allows. Gatekeeper behaviour itself is left to a manual pre-release check, and the run needs the CI dispatch.
- ✓ **AC4**: The ubuntu-22.04 smoke step extracts the tar.gz and runs Re-roll/bin/Re-roll under xvfb-run. It runs only in the dispatched kotlin-release run.
- ✗ **AC5**: Nothing in the plan changes or tests where saves live. Task 2 lists AC5, but its changes are about the update offer. Verification points at the existing desktop jvmTest suite, which would pass with or without this work. No test shows a save surviving when the unpacked folder is deleted and replaced, or that the save path is independent of the app folder.
- ✓ **AC6**: `publish` keeps `needs: [version, installers]`, so a failed smoke or archive check on any matrix entry blocks publishing. Nothing tests that failure path, and it relies on the dispatched workflow run.
- ✗ **AC7**: The smoke step checks only that THIRD_PARTY_NOTICES.md and THIRD_PARTY_LIBRARIES.md are present. Nothing checks that the archive holds the bundled content packs and narration clips, or that they match the previous installer. Verification leans on existing desktop tests of the `packs` Sync, which don't look inside the archive.
- ✓ **AC8**: Task 4 opens or routes the issue for the licence field and narration notices, comments the decision on #294 with links, and closes it. The check is `gh issue view 294 ... CLOSED`. This acts on GitHub and needs the person's approval.
- ✓ **AC9**: The plan's 'Not changed' list, plus `git diff --exit-code origin/claude/kotlin-rewrite -- .github/workflows/release.yml app engine` in task 3.

### Problems

- Base branch / merge step: the plan rebases onto origin/claude/kotlin-rewrite and then 'merges it back there'. Merging and pushing into claude/kotlin-rewrite acts outside the worktree, so the person must approve it now or the plan drops it.
- Verification (AC1–AC4, AC6): `gh workflow run kotlin-release.yml --ref <branch>` needs a pushed branch and dispatches CI, both outside the worktree. Without it, AC1–AC4 and AC6 have no check the build can run, because task 3's check is only `bash -n` and a git diff.
- Task 4 / change 10: `gh issue create` or comment, the comment on #294, and `gh issue close 294` act on GitHub outside the worktree and need the person's approval. Closing #294 (parity row H1) before any kotlin-release run has passed would also record the decision as done while it is still untested.
- AC5: task 2 lists AC5, but none of its changes touch save locations, and no test is named that would fail if saves lived inside the app folder. The plan leans on existing tests.
- AC7: only the licence notices are checked inside the unpacked archive. Bundled content and narration clips are never checked against the previous installer, as R5 and AC7 require.
- Change 8 release notes: 'unzip and drag Re-roll to Applications' contradicts R3, which says the player starts the game from the unpacked folder and nothing is installed system-wide. The notes should tell the player to open the app where it was unpacked.
- CI-only list: the plan says it couldn't see the Kotlin branch's own ci.yml. So any Kotlin CI jobs there (for example lint, detekt or other modules' jvmTest) are neither in the check command nor in the 'CI only' list. They could run locally on macOS and were never looked at.
- CI-only entry 'kotlin-release.yml / installers (macos-latest): other, needs the runner's window session': this check runs on macOS, and the plan's own local Verification already launches the smoke build here. The ditto archive plus smoke test could run locally on this Mac, so the reason doesn't hold.
- Task 2 (AC5) and change 3 also rework the in-game update flow. ThisMachine.handOver becomes showRelease, the download is removed, and Installed.Tampered is dropped, which removes the signature check from the update flow. The spec doesn't ask for this. I couldn't confirm the named files, fixtures and grep targets (`linux-x86_64-deb`, Updates.kt, Computer.kt) because the Kotlin code isn't in this worktree.
- Change 8 hard-codes the app folder names `Re-roll.app` and `Re-roll/` under build/compose/binaries/main/app. They depend on nativeDistributions.packageName, which the plan doesn't confirm. Removing linux.packageName could also change the Linux launcher name from what `Re-roll/bin/Re-roll` assumes.
