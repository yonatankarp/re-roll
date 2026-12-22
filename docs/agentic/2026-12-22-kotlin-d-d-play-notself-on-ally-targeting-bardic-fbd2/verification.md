# Verification: Kotlin D&D: play notSelf on ally targeting (Bardic Inspiration, Divine Spark can't target their user)

No check ran for this ticket.

## CI only

Steps CI runs that the lab's checks can't:

- `npm run typecheck && npm run lint && npm run format:check && npm run check-pack:fixtures && npm test` (ci.yml / check (macos-latest); pull request, push to main, manual): other, Node 26 comes from nvm under the user's HOME and isn't available in the check sandbox's empty HOME; the repo also asks that npm test not run locally.
- `npm run typecheck && npm run lint && npm run format:check && npm run check-pack:fixtures && npm test` (ci.yml / check (ubuntu-latest); pull request, push to main, manual): different OS, Runs on Linux.
- `npm run typecheck && npm run lint && npm run format:check && npm run check-pack:fixtures && npm test` (ci.yml / check (windows-latest); pull request, push to main, manual): different OS, Runs on Windows.
- `./gradlew check --continue -Proborazzi.test.verify=true, checkPack, verifyTestCounts` (ci.yml / kotlin (ubuntu-latest); pull request, push to main, manual): different OS, Linux-only screenshot comparison and Android compile with the runner's Android SDK.
- `./gradlew check --continue -x :reroll-adapters:input:ui-compose:compileAndroidMain, checkPack, verifyTestCounts` (ci.yml / kotlin (windows-latest); pull request, push to main, manual): different OS, Runs on Windows.
- `./gradlew :reroll-app:headless:soak` (ci.yml / nightly (ubuntu-latest); nightly, manual): different OS, Nightly soak on Linux.
- `kotlin-release.yml installers` (ci.yml / installers; manual): other, Builds the game's installers on each OS only when requested, not a check of this change.
- `record-screenshots.yml` (record-screenshots.yml; manual): needs secrets, Records and commits UI pictures to a branch with a GitHub token.
