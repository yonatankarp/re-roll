# Verification: Installers: add NSIS and AppImage, or record that they are dropped

No check ran for this ticket.

## CI only

Steps CI runs that the lab's checks can't:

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
