# Verification: Installers: add NSIS and AppImage, or record that they are dropped

| # | Time | Check | Round | Result | Exit | Duration |
|---|---|---|---|---|---|---|
| 1 | 2026-12-21 09:55:39 UTC | full check | build | failed | 1 | 111.8s |
| 2 | 2026-12-21 10:22:04 UTC | full check | after fix 1 | failed | 1 | 68.7s |
| 3 | 2026-12-21 10:23:29 UTC | full check | after fix 2 | failed | 1 | 80.7s |

## Run 1

Command: `PATH="$HOME/.nvm/versions/node/v26.13.0/bin:$PATH" npm run typecheck && PATH="$HOME/.nvm/versions/node/v26.13.0/bin:$PATH" npm run lint && PATH="$HOME/.nvm/versions/node/v26.13.0/bin:$PATH" npm run format:check && PATH="$HOME/.nvm/versions/node/v26.13.0/bin:$PATH" npm run check-pack:fixtures && PATH="$HOME/.nvm/versions/node/v26.13.0/bin:$PATH" npm run check-bundle && cd kotlin && ./gradlew :reroll-app:desktop:checkNotices :reroll-application:usecase:jvmTest :reroll-adapters:output:github-releases:jvmTest :reroll-adapters:output:save-json:jvmTest :reroll-adapters:output:content-yaml:jvmTest :reroll-adapters:input:ui-compose:jvmTest :reroll-app:desktop:jvmTest :reroll-app:desktop:createDistributable`

End of the output:

```

> re-roll@0.1.0 typecheck
> tsc -p tsconfig.core.json && tsc -p tsconfig.tools.json && tsc -p tsconfig.test.json && tsc -p tsconfig.ui.json


> re-roll@0.1.0 lint
> eslint .


> re-roll@0.1.0 format:check
> prettier --check .

Checking formatting...
All matched files use Prettier code style!

> re-roll@0.1.0 check-pack:fixtures
> node tests/check-fixtures.ts

Checked 4 plugins: d6-base, d6-override, goblin-ambush, haunted-house
0 issues
Library coverage: no books
npm error Missing script: "check-bundle"
npm error
npm error To see a list of scripts, run:
npm error   npm run
npm error A complete log of this run can be found in: /Users/yonatankarp-rudin/.sdlcopilot/check-home/.npm/_logs/2026-12-21T09_55_38_958Z-debug-0.log

<sandbox_violations>
node(5088) deny(1) sysctl-read kern.iossupportversion
node(5088) deny(1) file-read-data /Users/yonatankarp-rudin/.CFUserTextEncoding
node(5088) deny(1) file-read-data /Users/yonatankarp-rudin/.CFUserTextEncoding
node(5088) deny(1) system-info vfs.disk-space
node(5088) deny(1) system-info vfs.disk-space
node(5088) deny(1) system-info vfs.disk-space
node(5088) deny(1) file-read-data /Users/yonatankarp-rudin/Library/Preferences/ByHost/.GlobalPreferences.773C0F8D-E125-5CC8-875D-F0BB99B08519.plist
node(5088) deny(1) file-read-data /Users/yonatankarp-rudin/Library/Preferences/.GlobalPreferences.plist
node(5088) deny(1) file-read-data /Users/yonatankarp-rudin/Library/Preferences/.GlobalPreferences_m.plist
node(5088) deny(1) system-info vfs.disk-space
node(5088) deny(1) system-info net.link.addr
node(5088) deny(1) system-info net.link.addr
sh(5187) deny(1) sysctl-read kern.iossupportversion
env(5187) deny(1) sysctl-read kern.iossupportversion
node(5187) deny(1) sysctl-read kern.iossupportversion
node(5187) deny(1) system-info vfs.disk-space
node(5187) deny(1) system-info vfs.disk-space
node(7869) deny(1) sysctl-read kern.iossupportversion
node(7869) deny(1) file-read-data /Users/yonatankarp-rudin/.CFUserTextEncoding
node(7869) deny(1) file-read-data /Users/yonatankarp-rudin/.CFUserTextEncoding
node(7869) deny(1) system-info vfs.disk-space
node(7869) deny(1) system-info vfs.disk-space
node(7869) deny(1) file-read-data /Users/yonatankarp-rudin/Library/Preferences/ByHost/.GlobalPreferences.773C0F8D-E125-5CC8-875D-F0BB99B08519.plist
node(7869) deny(1) file-read-data /Users/yonatankarp-rudin/Library/Preferences/.GlobalPreferences.plist
node(7869) deny(1) file-read-data /Users/yonatankarp-rudin/Library/Preferences/.GlobalPreferences_m.plist
node(7869) deny(1) system-info net.link.addr
node(7869) deny(1) system-info net.link.addr
sh(7979) deny(1) sysctl-read kern.iossupportversion
bash(7979) deny(1) sysctl-read kern.iossupportversion
node(7979) deny(1) sysctl-read kern.iossupportversion
node(7979) deny(1) system-info vfs.disk-space
node(8140) deny(1) sysctl-read kern.iossupportversion
node(8140) deny(1) file-read-data /Users/yonatankarp-rudin/.CFUserTextEncoding
node(8140) deny(1) file-read-data /Users/yonatankarp-rudin/.CFUserTextEncoding
node(8140) deny(1) system-info vfs.disk-space
node(8140) deny(1) system-info vfs.disk-space
node(8140) deny(1) system-info vfs.disk-space
node(8140) deny(1) system-info net.link.addr
node(8140) deny(1) system-info net.link.addr
node(8140) deny(1) system-info vfs.disk-space
</sandbox_violations>
```

## Run 2

Command: `PATH="$HOME/.nvm/versions/node/v26.13.0/bin:$PATH" npm run typecheck && PATH="$HOME/.nvm/versions/node/v26.13.0/bin:$PATH" npm run lint && PATH="$HOME/.nvm/versions/node/v26.13.0/bin:$PATH" npm run format:check && PATH="$HOME/.nvm/versions/node/v26.13.0/bin:$PATH" npm run check-pack:fixtures && PATH="$HOME/.nvm/versions/node/v26.13.0/bin:$PATH" npm run check-bundle && cd kotlin && ./gradlew :reroll-app:desktop:checkNotices :reroll-application:usecase:jvmTest :reroll-adapters:output:github-releases:jvmTest :reroll-adapters:output:save-json:jvmTest :reroll-adapters:output:content-yaml:jvmTest :reroll-adapters:input:ui-compose:jvmTest :reroll-app:desktop:jvmTest :reroll-app:desktop:createDistributable`

End of the output:

```

> re-roll@0.1.0 typecheck
> tsc -p tsconfig.core.json && tsc -p tsconfig.tools.json && tsc -p tsconfig.test.json && tsc -p tsconfig.ui.json


> re-roll@0.1.0 lint
> eslint .


> re-roll@0.1.0 format:check
> prettier --check .

Checking formatting...
All matched files use Prettier code style!

> re-roll@0.1.0 check-pack:fixtures
> node tests/check-fixtures.ts

Checked 4 plugins: d6-base, d6-override, goblin-ambush, haunted-house
0 issues
Library coverage: no books
npm error Missing script: "check-bundle"
npm error
npm error To see a list of scripts, run:
npm error   npm run
npm error A complete log of this run can be found in: /Users/yonatankarp-rudin/.sdlcopilot/check-home/.npm/_logs/2026-12-21T10_22_03_945Z-debug-0.log

<sandbox_violations>
bash(59625) deny(1) sysctl-read kern.iossupportversion
env(59969) deny(1) sysctl-read kern.iossupportversion
node(59969) deny(1) sysctl-read kern.iossupportversion
node(59969) deny(1) system-info vfs.disk-space
node(59969) deny(1) system-info vfs.disk-space
env(60048) deny(1) sysctl-read kern.iossupportversion
node(60048) deny(1) sysctl-read kern.iossupportversion
node(60048) deny(1) system-info vfs.disk-space
node(60048) deny(1) system-info vfs.disk-space
env(60219) deny(1) sysctl-read kern.iossupportversion
node(60219) deny(1) sysctl-read kern.iossupportversion
node(60219) deny(1) system-info vfs.disk-space
node(60219) deny(1) system-info vfs.disk-space
env(60230) deny(1) sysctl-read kern.iossupportversion
node(60230) deny(1) sysctl-read kern.iossupportversion
node(60230) deny(1) file-read-data /Users/yonatankarp-rudin/.CFUserTextEncoding
node(60230) deny(1) file-read-data /Users/yonatankarp-rudin/.CFUserTextEncoding
node(60230) deny(1) system-info vfs.disk-space
node(60230) deny(1) system-info vfs.disk-space
node(60230) deny(1) file-read-data /Users/yonatankarp-rudin/Library/Preferences/ByHost/.GlobalPreferences.773C0F8D-E125-5CC8-875D-F0BB99B08519.plist
node(60230) deny(1) file-read-data /Users/yonatankarp-rudin/Library/Preferences/.GlobalPreferences.plist
node(60230) deny(1) file-read-data /Users/yonatankarp-rudin/Library/Preferences/.GlobalPreferences_m.plist
node(60230) deny(1) system-info net.link.addr
node(60230) deny(1) system-info net.link.addr
sh(60260) deny(1) sysctl-read kern.iossupportversion
bash(60260) deny(1) sysctl-read kern.iossupportversion
env(60260) deny(1) sysctl-read kern.iossupportversion
node(60260) deny(1) sysctl-read kern.iossupportversion
node(60260) deny(1) system-info vfs.disk-space
node(60260) deny(1) system-info vfs.disk-space
node(60260) deny(1) system-info vfs.disk-space
node(60260) deny(1) system-info vfs.disk-space
node(60260) deny(1) system-info vfs.disk-space
node(60260) deny(1) system-info vfs.disk-space
node(60260) deny(1) system-info vfs.disk-space
node(60260) deny(1) system-info vfs.disk-space
node(60260) deny(1) system-info vfs.disk-space
node(60260) deny(1) system-info vfs.disk-space
node(60260) deny(1) system-info vfs.disk-space
node(60260) deny(1) system-info vfs.disk-space
node(60260) deny(1) system-info vfs.disk-space
env(61284) deny(1) sysctl-read kern.iossupportversion
node(61284) deny(1) file-read-data /Users/yonatankarp-rudin/.CFUserTextEncoding
node(61284) deny(1) system-info vfs.disk-space
node(61284) deny(1) file-read-data /Users/yonatankarp-rudin/Library/Preferences/.GlobalPreferences.plist
node(61284) deny(1) file-read-data /Users/yonatankarp-rudin/Library/Preferences/.GlobalPreferences_m.plist
node(61284) deny(1) system-info net.link.addr
node(61284) deny(1) system-info net.link.addr
sh(61312) deny(1) sysctl-read kern.iossupportversion
bash(61312) deny(1) sysctl-read kern.iossupportversion
env(61312) deny(1) sysctl-read kern.iossupportversion
node(61312) deny(1) sysctl-read kern.iossupportversion
node(61312) deny(1) system-info vfs.disk-space
node(61312) deny(1) system-info vfs.disk-space
env(61497) deny(1) sysctl-read kern.iossupportversion
node(61497) deny(1) sysctl-read kern.iossupportversion
node(61497) deny(1) file-read-data /Users/yonatankarp-rudin/.CFUserTextEncoding
node(61497) deny(1) file-read-data /Users/yonatankarp-rudin/.CFUserTextEncoding
node(61497) deny(1) system-info vfs.disk-space
node(61497) deny(1) system-info vfs.disk-space
node(61497) deny(1) file-read-data /Users/yonatankarp-rudin/Library/Preferences/.GlobalPreferences.plist
node(61497) deny(1) file-read-data /Users/yonatankarp-rudin/Library/Preferences/.GlobalPreferences_m.plist
node(61497) deny(1) system-info net.link.addr
node(61497) deny(1) system-info net.link.addr
node(61497) deny(1) system-info vfs.disk-space
sh(61537) deny(1) sysctl-read kern.iossupportversion
bash(61537) deny(1) sysctl-read kern.iossupportversion
node(61537) deny(1) sysctl-read kern.iossupportversion
node(61537) deny(1) system-info vfs.disk-space
node(61537) deny(1) system-info vfs.disk-space
node(61537) deny(1) system-info vfs.disk-space
node(61538) deny(1) sysctl-read kern.iossupportversion
node(61538) deny(1) file-read-data /Users/yonatankarp-rudin/.CFUserTextEncoding
node(61538) deny(1) file-read-data /Users/yonatankarp-rudin/.CFUserTextEncoding
node(61538) deny(1) system-info vfs.disk-space
node(61538) deny(1) file-read-data /Users/yonatankarp-rudin/Library/Preferences/.GlobalPreferences.plist
node(61538) deny(1) file-read-data /Users/yonatankarp-rudin/Library/Preferences/.GlobalPreferences_m.plist
node(61538) deny(1) system-info net.link.addr
node(61538) deny(1) system-info net.link.addr
</sandbox_violations>
```

## Run 3

Command: `PATH="$HOME/.nvm/versions/node/v26.13.0/bin:$PATH" npm run typecheck && PATH="$HOME/.nvm/versions/node/v26.13.0/bin:$PATH" npm run lint && PATH="$HOME/.nvm/versions/node/v26.13.0/bin:$PATH" npm run format:check && PATH="$HOME/.nvm/versions/node/v26.13.0/bin:$PATH" npm run check-pack:fixtures && PATH="$HOME/.nvm/versions/node/v26.13.0/bin:$PATH" npm run check-bundle && cd kotlin && ./gradlew :reroll-app:desktop:checkNotices :reroll-application:usecase:jvmTest :reroll-adapters:output:github-releases:jvmTest :reroll-adapters:output:save-json:jvmTest :reroll-adapters:output:content-yaml:jvmTest :reroll-adapters:input:ui-compose:jvmTest :reroll-app:desktop:jvmTest :reroll-app:desktop:createDistributable`

End of the output:

```

> re-roll@0.1.0 typecheck
> tsc -p tsconfig.core.json && tsc -p tsconfig.tools.json && tsc -p tsconfig.test.json && tsc -p tsconfig.ui.json


> re-roll@0.1.0 lint
> eslint .


> re-roll@0.1.0 format:check
> prettier --check .

Checking formatting...
All matched files use Prettier code style!

> re-roll@0.1.0 check-pack:fixtures
> node tests/check-fixtures.ts

Checked 4 plugins: d6-base, d6-override, goblin-ambush, haunted-house
0 issues
Library coverage: no books
npm error Missing script: "check-bundle"
npm error
npm error To see a list of scripts, run:
npm error   npm run
npm error A complete log of this run can be found in: /Users/yonatankarp-rudin/.sdlcopilot/check-home/.npm/_logs/2026-12-21T10_23_28_992Z-debug-0.log

<sandbox_violations>
env(74732) deny(1) sysctl-read kern.iossupportversion
node(74732) deny(1) sysctl-read kern.iossupportversion
node(74732) deny(1) system-info vfs.disk-space
node(74732) deny(1) system-info vfs.disk-space
env(75358) deny(1) sysctl-read kern.iossupportversion
node(75358) deny(1) sysctl-read kern.iossupportversion
node(75358) deny(1) file-read-data /Users/yonatankarp-rudin/.CFUserTextEncoding
node(75358) deny(1) file-read-data /Users/yonatankarp-rudin/.CFUserTextEncoding
node(75358) deny(1) system-info vfs.disk-space
node(75358) deny(1) system-info vfs.disk-space
node(75358) deny(1) system-info vfs.disk-space
node(75358) deny(1) file-read-data /Users/yonatankarp-rudin/Library/Preferences/ByHost/.GlobalPreferences.773C0F8D-E125-5CC8-875D-F0BB99B08519.plist
node(75358) deny(1) file-read-data /Users/yonatankarp-rudin/Library/Preferences/.GlobalPreferences.plist
node(75358) deny(1) file-read-data /Users/yonatankarp-rudin/Library/Preferences/.GlobalPreferences_m.plist
node(75358) deny(1) system-info vfs.disk-space
node(75358) deny(1) system-info net.link.addr
node(75358) deny(1) system-info net.link.addr
node(75358) deny(1) system-info vfs.disk-space
sh(75456) deny(1) sysctl-read kern.iossupportversion
bash(75456) deny(1) sysctl-read kern.iossupportversion
env(75456) deny(1) sysctl-read kern.iossupportversion
node(75456) deny(1) sysctl-read kern.iossupportversion
node(75456) deny(1) system-info vfs.disk-space
node(75456) deny(1) system-info vfs.disk-space
node(75456) deny(1) system-info vfs.disk-space
node(75456) deny(1) system-info vfs.disk-space
node(75456) deny(1) system-info vfs.disk-space
env(90240) deny(1) sysctl-read kern.iossupportversion
node(90240) deny(1) sysctl-read kern.iossupportversion
node(90240) deny(1) file-read-data /Users/yonatankarp-rudin/.CFUserTextEncoding
node(90240) deny(1) file-read-data /Users/yonatankarp-rudin/.CFUserTextEncoding
node(90240) deny(1) system-info vfs.disk-space
node(90240) deny(1) file-read-data /Users/yonatankarp-rudin/Library/Preferences/ByHost/.GlobalPreferences.773C0F8D-E125-5CC8-875D-F0BB99B08519.plist
node(90240) deny(1) file-read-data /Users/yonatankarp-rudin/Library/Preferences/.GlobalPreferences.plist
node(90240) deny(1) file-read-data /Users/yonatankarp-rudin/Library/Preferences/.GlobalPreferences_m.plist
node(90240) deny(1) system-info net.link.addr
node(90240) deny(1) system-info net.link.addr
node(90240) deny(1) system-info vfs.disk-space
sh(90332) deny(1) sysctl-read kern.iossupportversion
bash(90332) deny(1) sysctl-read kern.iossupportversion
env(90332) deny(1) sysctl-read kern.iossupportversion
node(90332) deny(1) sysctl-read kern.iossupportversion
node(90332) deny(1) system-info vfs.disk-space
node(90332) deny(1) system-info vfs.disk-space
env(93519) deny(1) sysctl-read kern.iossupportversion
node(93519) deny(1) sysctl-read kern.iossupportversion
node(93519) deny(1) file-read-data /Users/yonatankarp-rudin/.CFUserTextEncoding
node(93519) deny(1) file-read-data /Users/yonatankarp-rudin/.CFUserTextEncoding
node(93519) deny(1) system-info vfs.disk-space
node(93519) deny(1) system-info vfs.disk-space
node(93519) deny(1) system-info vfs.disk-space
node(93519) deny(1) file-read-data /Users/yonatankarp-rudin/Library/Preferences/ByHost/.GlobalPreferences.773C0F8D-E125-5CC8-875D-F0BB99B08519.plist
node(93519) deny(1) file-read-data /Users/yonatankarp-rudin/Library/Preferences/.GlobalPreferences.plist
node(93519) deny(1) system-info vfs.disk-space
node(93519) deny(1) system-info net.link.addr
node(93519) deny(1) system-info net.link.addr
sh(93666) deny(1) sysctl-read kern.iossupportversion
bash(93666) deny(1) sysctl-read kern.iossupportversion
node(93666) deny(1) sysctl-read kern.iossupportversion
node(93666) deny(1) system-info vfs.disk-space
node(93666) deny(1) system-info vfs.disk-space
env(93854) deny(1) sysctl-read kern.iossupportversion
node(93854) deny(1) sysctl-read kern.iossupportversion
node(93854) deny(1) file-read-data /Users/yonatankarp-rudin/.CFUserTextEncoding
node(93854) deny(1) file-read-data /Users/yonatankarp-rudin/.CFUserTextEncoding
node(93854) deny(1) system-info vfs.disk-space
node(93854) deny(1) system-info vfs.disk-space
node(93854) deny(1) system-info vfs.disk-space
node(93854) deny(1) file-read-data /Users/yonatankarp-rudin/Library/Preferences/ByHost/.GlobalPreferences.773C0F8D-E125-5CC8-875D-F0BB99B08519.plist
node(93854) deny(1) file-read-data /Users/yonatankarp-rudin/Library/Preferences/.GlobalPreferences.plist
node(93854) deny(1) file-read-data /Users/yonatankarp-rudin/Library/Preferences/.GlobalPreferences_m.plist
node(93854) deny(1) system-info vfs.disk-space
node(93854) deny(1) system-info net.link.addr
node(93854) deny(1) system-info net.link.addr
node(93854) deny(1) system-info vfs.disk-space
</sandbox_violations>
```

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
