# Verification: Kotlin UI: rulings beside a section, chapter title pages, shortcuts named beside controls

No check ran for this ticket.

## CI only

Steps CI runs that the lab's checks can't:

- `npm run typecheck, lint, format:check, check-pack:fixtures, npm test` (ci.yml / check (ubuntu-latest, windows-latest, macos-latest); pull request, push to main, manual): other, TypeScript job; this ticket changes only Kotlin (TS changes are banned), and Node 26 lives under the real HOME's nvm, which the empty-HOME sandbox lacks
- `./gradlew check -Proborazzi.test.verify=true (with Android compile), checkPack, verifyTestCounts` (ci.yml / kotlin (ubuntu-latest); pull request, push to main, manual): different OS, Picture baselines are made and verified on Linux only, with the runner's Android SDK
- `./gradlew check, checkPack, verifyTestCounts` (ci.yml / kotlin (windows-latest); pull request, push to main, manual): different OS, Windows runner
- `./gradlew :reroll-app:headless:soak` (ci.yml / nightly; nightly, manual): different OS, ubuntu-latest only, long soak
- `Installer builds and signed latest.json` (kotlin-release.yml (macos-latest, macos-15-intel, windows-latest, ubuntu-22.04); tag, manual via ci.yml installers): needs secrets, Signing keys and the release environment; other OSes
