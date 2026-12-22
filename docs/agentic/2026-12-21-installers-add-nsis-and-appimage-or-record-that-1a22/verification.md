# Verification: Installers: add NSIS and AppImage, or record that they are dropped

| # | Time | Check | Round | Result | Exit | Duration |
|---|---|---|---|---|---|---|
| 1 | 2026-12-21 09:55:39 UTC | full check | build | failed | 1 | 111.8s |
| 2 | 2026-12-21 10:22:04 UTC | full check | after fix 1 | failed | 1 | 68.7s |
| 3 | 2026-12-21 10:23:29 UTC | full check | after fix 2 | failed | 1 | 80.7s |
| 4 | 2026-12-21 10:53:01 UTC | full check | after fix 3 | failed | 1 | 63.9s |
| 5 | 2026-12-21 11:12:26 UTC | full check | after fix 3 | failed | 1 | 68.1s |
| 6 | 2026-12-21 11:55:31 UTC | full check | after fix 3 | failed | 1 | 90.7s |
| 7 | 2026-12-21 13:03:31 UTC | full check | after fix 3 | failed | 1 | 532.1s |
| 8 | 2026-12-21 13:18:29 UTC | full check | build | passed | 0 | 89.9s |
| 9 | 2026-12-21 14:43:16 UTC | full check | build | passed | 0 | 173.8s |
| 10 | 2026-12-21 15:15:33 UTC | full check | build | passed | 0 | 110.1s |
| 11 | 2026-12-21 15:25:16 UTC | full check | build | passed | 0 | 75.0s |
| 12 | 2026-12-21 15:41:45 UTC | full check | build | passed | 0 | 72.9s |
| 13 | 2026-12-21 18:37:32 UTC | full check | build | passed | 0 | 72.2s |
| 14 | 2026-12-21 18:55:05 UTC | full check | build | passed | 0 | 68.9s |
| 15 | 2026-12-21 22:51:48 UTC | full check | build | passed | 0 | 97.8s |
| 16 | 2026-12-21 22:58:28 UTC | full check | build | passed | 0 | 94.2s |
| 17 | 2026-12-22 08:03:13 UTC | full check | build | passed | 0 | 529.6s |
| 18 | 2026-12-22 08:07:32 UTC | full check | build | passed | 0 | 81.0s |
| 19 | 2026-12-22 10:03:20 UTC | full check | build | passed | 0 | 70.3s |
| 20 | 2026-12-22 11:16:03 UTC | full check | build | passed | 0 | 137.2s |
| 21 | 2026-12-22 11:20:27 UTC | full check | build | passed | 0 | 72.8s |
| 22 | 2026-12-22 11:49:54 UTC | full check | build | passed | 0 | 73.0s |
| 23 | 2026-12-22 13:23:51 UTC | full check | build | passed | 0 | 71.1s |
| 24 | 2026-12-22 13:27:47 UTC | full check | build | passed | 0 | 73.6s |
| 25 | 2026-12-22 13:29:46 UTC | full check | build | passed | 0 | 67.0s |
| 26 | 2026-12-22 14:02:16 UTC | full check | build | passed | 0 | 73.9s |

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

## Run 4

Command: `PATH="$HOME/.nvm/versions/node/v26.13.0/bin:$PATH" npm run typecheck && PATH="$HOME/.nvm/versions/node/v26.13.0/bin:$PATH" npm run lint && PATH="$HOME/.nvm/versions/node/v26.13.0/bin:$PATH" npm run format:check && PATH="$HOME/.nvm/versions/node/v26.13.0/bin:$PATH" npm run check-pack:fixtures && cd kotlin && ./gradlew :reroll-app:desktop:checkNotices :reroll-application:usecase:jvmTest :reroll-adapters:output:github-releases:jvmTest :reroll-adapters:output:save-json:jvmTest :reroll-adapters:output:content-yaml:jvmTest :reroll-adapters:input:ui-compose:jvmTest :reroll-app:desktop:jvmTest :reroll-app:desktop:createDistributable`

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
NOTE: Picked up JDK_JAVA_OPTIONS: -Duser.home=/Users/yonatankarp-rudin/.sdlcopilot/check-home -Djava.io.tmpdir=/Users/yonatankarp-rudin/.sdlcopilot/check-home/tmp
Picked up JAVA_TOOL_OPTIONS: -javaagent:/Users/yonatankarp-rudin/Projects/SDLCopilot/node_modules/@anthropic-ai/sandbox-runtime/vendor/java-proxy-agent/srt-proxy-agent.jar -Djava.net.preferIPv4Stack=true

FAILURE: Build failed with an exception.

* What went wrong:
Directory '/Users/yonatankarp-rudin/.sdlcopilot/worktrees/t-mxx2q4vn-1a22/kotlin' does not contain a Gradle build.

A Gradle build's root directory should contain one of the possible settings files: settings.gradle, settings.gradle.kts, settings.gradle.dcl. It may also contain one of the possible build files: build.gradle, build.gradle.kts, build.gradle.dcl.

To create a new Gradle build in this directory run 'gradlew init'

For more information about the 'init' task, please refer to https://docs.gradle.org/9.9.4/userguide/build_init_plugin.html in the Gradle documentation.

For more details on creating a Gradle build, please refer to https://docs.gradle.org/9.9.4/userguide/tutorial_using_tasks.html in the Gradle documentation.

* Try:
> Run gradlew init to create a new Gradle build in this directory.
> Run with --stacktrace option to get the stack trace.
> Run with --info or --debug option to get more log output.
> Get more help at https://help.gradle.org.

BUILD FAILED in 420ms
```

## Run 5

Command: `PATH="$HOME/.nvm/versions/node/v26.13.0/bin:$PATH" npm run typecheck && PATH="$HOME/.nvm/versions/node/v26.13.0/bin:$PATH" npm run lint && PATH="$HOME/.nvm/versions/node/v26.13.0/bin:$PATH" npm run format:check && PATH="$HOME/.nvm/versions/node/v26.13.0/bin:$PATH" npm run check-pack:fixtures && cd kotlin && ./gradlew :reroll-app:desktop:checkNotices :reroll-application:usecase:jvmTest :reroll-adapters:output:github-releases:jvmTest :reroll-adapters:output:save-json:jvmTest :reroll-adapters:output:content-yaml:jvmTest :reroll-adapters:input:ui-compose:jvmTest :reroll-app:desktop:jvmTest :reroll-app:desktop:createDistributable`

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
NOTE: Picked up JDK_JAVA_OPTIONS: -Duser.home=/Users/yonatankarp-rudin/.sdlcopilot/check-home -Djava.io.tmpdir=/Users/yonatankarp-rudin/.sdlcopilot/check-home/tmp
Picked up JAVA_TOOL_OPTIONS: -javaagent:/Users/yonatankarp-rudin/Projects/SDLCopilot/node_modules/@anthropic-ai/sandbox-runtime/vendor/java-proxy-agent/srt-proxy-agent.jar -Djava.net.preferIPv4Stack=true

FAILURE: Build failed with an exception.

* What went wrong:
Directory '/Users/yonatankarp-rudin/.sdlcopilot/worktrees/t-mxx2q4vn-1a22/kotlin' does not contain a Gradle build.

A Gradle build's root directory should contain one of the possible settings files: settings.gradle, settings.gradle.kts, settings.gradle.dcl. It may also contain one of the possible build files: build.gradle, build.gradle.kts, build.gradle.dcl.

To create a new Gradle build in this directory run 'gradlew init'

For more information about the 'init' task, please refer to https://docs.gradle.org/9.9.4/userguide/build_init_plugin.html in the Gradle documentation.

For more details on creating a Gradle build, please refer to https://docs.gradle.org/9.9.4/userguide/tutorial_using_tasks.html in the Gradle documentation.

* Try:
> Run gradlew init to create a new Gradle build in this directory.
> Run with --stacktrace option to get the stack trace.
> Run with --info or --debug option to get more log output.
> Get more help at https://help.gradle.org.

BUILD FAILED in 805ms
```

## Run 6

Command: `PATH="$HOME/.nvm/versions/node/v26.13.0/bin:$PATH" npm run typecheck && PATH="$HOME/.nvm/versions/node/v26.13.0/bin:$PATH" npm run lint && PATH="$HOME/.nvm/versions/node/v26.13.0/bin:$PATH" npm run format:check && PATH="$HOME/.nvm/versions/node/v26.13.0/bin:$PATH" npm run check-pack:fixtures && cd kotlin && ./gradlew :reroll-app:desktop:checkNotices :reroll-application:usecase:jvmTest :reroll-adapters:output:github-releases:jvmTest :reroll-adapters:output:save-json:jvmTest :reroll-adapters:output:content-yaml:jvmTest :reroll-adapters:input:ui-compose:jvmTest :reroll-app:desktop:jvmTest :reroll-app:desktop:createDistributable`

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
NOTE: Picked up JDK_JAVA_OPTIONS: -Duser.home=/Users/yonatankarp-rudin/.sdlcopilot/check-home -Djava.io.tmpdir=/Users/yonatankarp-rudin/.sdlcopilot/check-home/tmp
Picked up JAVA_TOOL_OPTIONS: -javaagent:/Users/yonatankarp-rudin/Projects/SDLCopilot/node_modules/@anthropic-ai/sandbox-runtime/vendor/java-proxy-agent/srt-proxy-agent.jar -Djava.net.preferIPv4Stack=true
To honour the JVM settings for this build a single-use Daemon process will be forked. For more on this, please refer to https://docs.gradle.org/9.9.4/userguide/gradle_daemon.html#sec:disabling_the_daemon in the Gradle documentation.
Daemon will be stopped at the end of the build 
> Task :build-logic:checkKotlinCompilerVersion
> Task :build-logic:checkKotlinGradlePluginConfigurationErrors SKIPPED

> Task :build-logic:generateExternalPluginSpecBuilders UP-TO-DATE
Caught exception: Could not start the FSEvents stream: /Users/yonatankarp-rudin/.sdlcopilot/worktrees/t-mxx2q4vn-1a22/kotlin

> Task :build-logic:extractPrecompiledScriptPluginPlugins UP-TO-DATE
> Task :build-logic:compilePluginsBlocks UP-TO-DATE
> Task :build-logic:generatePrecompiledScriptPluginAccessors UP-TO-DATE
> Task :build-logic:generateScriptPluginAdapters UP-TO-DATE
> Task :build-logic:compileKotlin UP-TO-DATE
> Task :build-logic:compileJava NO-SOURCE
> Task :build-logic:pluginDescriptors UP-TO-DATE
> Task :build-logic:processResources UP-TO-DATE
> Task :build-logic:classes UP-TO-DATE
> Task :build-logic:jar UP-TO-DATE
> Task :reroll-application:port:kmpPartiallyResolvedDependenciesChecker
> Task :reroll-domain:story:kmpPartiallyResolvedDependenciesChecker
> Task :reroll-adapters:output:github-releases:kmpPartiallyResolvedDependenciesChecker
> Task :reroll-fixtures:test-kit:kmpPartiallyResolvedDependenciesChecker
> Task :reroll-domain:run:kmpPartiallyResolvedDependenciesChecker
> Task :reroll-fixtures:system-d6:kmpPartiallyResolvedDependenciesChecker
> Task :reroll-adapters:output:save:kmpPartiallyResolvedDependenciesChecker
> Task :reroll-domain:kernel:kmpPartiallyResolvedDependenciesChecker
> Task :reroll-application:usecase:kmpPartiallyResolvedDependenciesChecker
> Task :reroll-fixtures:system-d6:checkKotlinGradlePluginConfigurationErrors SKIPPED
> Task :reroll-adapters:output:content-yaml:kmpPartiallyResolvedDependenciesChecker
> Task :reroll-fixtures:test-kit:checkKotlinGradlePluginConfigurationErrors SKIPPED
> Task :reroll-adapters:output:save-json:kmpPartiallyResolvedDependenciesChecker
> Task :reroll-application:port:checkKotlinGradlePluginConfigurationErrors SKIPPED
> Task :reroll-domain:run:checkKotlinGradlePluginConfigurationErrors SKIPPED
> Task :reroll-application:usecase:checkKotlinGradlePluginConfigurationErrors SKIPPED
> Task :reroll-domain:story:checkKotlinGradlePluginConfigurationErrors SKIPPED
> Task :reroll-adapters:output:github-releases:checkKotlinGradlePluginConfigurationErrors SKIPPED
> Task :reroll-domain:kernel:checkKotlinGradlePluginConfigurationErrors SKIPPED
> Task :reroll-adapters:output:save:checkKotlinGradlePluginConfigurationErrors SKIPPED
> Task :reroll-adapters:output:save-json:checkKotlinGradlePluginConfigurationErrors SKIPPED
> Task :reroll-adapters:output:content-yaml:checkKotlinGradlePluginConfigurationErrors SKIPPED
> Task :reroll-adapters:output:save-json:jvmProcessResources NO-SOURCE
> Task :reroll-fixtures:test-kit:jvmProcessResources NO-SOURCE
> Task :reroll-domain:run:jvmProcessResources NO-SOURCE
> Task :reroll-application:usecase:jvmProcessResources NO-SOURCE
> Task :reroll-fixtures:test-kit:processJvmMainResources SKIPPED
> Task :reroll-application:port:jvmProcessResources NO-SOURCE
> Task :reroll-adapters:output:save-json:processJvmMainResources SKIPPED
> Task :reroll-domain:run:processJvmMainResources SKIPPED
> Task :reroll-fixtures:system-d6:jvmProcessResources NO-SOURCE
> Task :reroll-adapters:output:content-yaml:jvmProcessResources NO-SOURCE
> Task :reroll-adapters:output:github-releases:jvmProcessResources NO-SOURCE
> Task :reroll-adapters:output:save:jvmProcessResources NO-SOURCE
> Task :reroll-application:usecase:processJvmMainResources SKIPPED
> Task :reroll-domain:story:jvmProcessResources NO-SOURCE
> Task :reroll-application:port:processJvmMainResources SKIPPED
> Task :reroll-application:usecase:jvmTestProcessResources NO-SOURCE
> Task :reroll-application:usecase:processJvmTestResources SKIPPED
> Task :reroll-adapters:output:content-yaml:processJvmMainResources SKIPPED
> Task :reroll-adapters:output:save:processJvmMainResources SKIPPED
> Task :reroll-domain:story:processJvmMainResources SKIPPED
> Task :reroll-fixtures:system-d6:processJvmMainResources SKIPPED
> Task :reroll-adapters:output:save-json:jvmTestProcessResources NO-SOURCE
> Task :reroll-app:installed:kmpPartiallyResolvedDependenciesChecker
> Task :reroll-adapters:output:github-releases:processJvmMainResources SKIPPED
> Task :reroll-adapters:output:content-yaml:jvmTestProcessResources NO-SOURCE
> Task :reroll-adapters:output:dnd-files:kmpPartiallyResolvedDependenciesChecker
> Task :reroll-app:installed:checkKotlinGradlePluginConfigurationErrors SKIPPED
> Task :reroll-adapters:output:dnd-view:kmpPartiallyResolvedDependenciesChecker
> Task :reroll-adapters:output:save-json:processJvmTestResources SKIPPED
> Task :reroll-plugins:dnd:kmpPartiallyResolvedDependenciesChecker
> Task :reroll-adapters:output:content-yaml:processJvmTestResources SKIPPED
> Task :reroll-adapters:output:dnd-view:checkKotlinGradlePluginConfigurationErrors SKIPPED
> Task :reroll-adapters:output:github-releases:jvmTestProcessResources NO-SOURCE
> Task :reroll-adapters:output:dnd-files:checkKotlinGradlePluginConfigurationErrors SKIPPED
> Task :reroll-plugins:dnd:checkKotlinGradlePluginConfigurationErrors SKIPPED
> Task :reroll-app:installed:jvmProcessResources NO-SOURCE
> Task :reroll-adapters:output:dnd-view:jvmProcessResources NO-SOURCE
> Task :reroll-adapters:output:github-releases:processJvmTestResources SKIPPED
> Task :reroll-adapters:output:dnd-files:jvmProcessResources NO-SOURCE
> Task :reroll-app:installed:processJvmMainResources SKIPPED
> Task :reroll-adapters:output:dnd-files:processJvmMainResources SKIPPED
> Task :reroll-adapters:output:dnd-view:processJvmMainResources SKIPPED
> Task :reroll-plugins:dnd:jvmProcessResources NO-SOURCE
> Task :reroll-plugins:dnd:processJvmMainResources SKIPPED
> Task :third-party:concentus:compileJava UP-TO-DATE
> Task :third-party:concentus:processResources NO-SOURCE
> Task :third-party:concentus:classes UP-TO-DATE
> Task :third-party:concentus:jar UP-TO-DATE
> Task :reroll-adapters:input:ui-compose:checkJvmMainComposeLibrariesCompatibility
> Task :reroll-adapters:input:ui-compose:kmpPartiallyResolvedDependenciesChecker
> Task :reroll-adapters:input:ui-compose:checkKotlinGradlePluginConfigurationErrors SKIPPED
> Task :reroll-adapters:input:ui-compose:convertXmlValueResourcesForCommonMain NO-SOURCE
> Task :reroll-adapters:input:ui-compose:copyNonXmlValueResourcesForCommonMain UP-TO-DATE
> Task :reroll-adapters:input:ui-compose:prepareComposeResourcesTaskForCommonMain UP-TO-DATE
> Task :reroll-adapters:input:ui-compose:generateResourceAccessorsForCommonMain UP-TO-DATE
> Task :reroll-adapters:input:ui-compose:convertXmlValueResourcesForJvmMain NO-SOURCE
> Task :reroll-adapters:input:ui-compose:copyNonXmlValueResourcesForJvmMain NO-SOURCE
> Task :reroll-adapters:input:ui-compose:prepareComposeResourcesTaskForJvmMain NO-SOURCE
> Task :reroll-adapters:input:ui-compose:generateResourceAccessorsForJvmMain NO-SOURCE
> Task :reroll-adapters:input:ui-compose:generateActualResourceCollectorsForJvmMain UP-TO-DATE
> Task :reroll-adapters:input:ui-compose:generateComposeResClass UP-TO-DATE
> Task :reroll-adapters:input:ui-compose:generateExpectResourceCollectorsForCommonMain UP-TO-DATE
> Task :reroll-adapters:input:ui-compose:checkJvmTestComposeLibrariesCompatibility
> Task :reroll-adapters:input:ui-compose:convertXmlValueResourcesForCommonTest NO-SOURCE
> Task :reroll-adapters:input:ui-compose:copyNonXmlValueResourcesForCommonTest NO-SOURCE
> Task :reroll-adapters:input:ui-compose:prepareComposeResourcesTaskForCommonTest NO-SOURCE
> Task :reroll-adapters:input:ui-compose:generateResourceAccessorsForCommonTest NO-SOURCE
> Task :reroll-adapters:input:ui-compose:convertXmlValueResourcesForJvmTest NO-SOURCE
> Task :reroll-adapters:input:ui-compose:copyNonXmlValueResourcesForJvmTest NO-SOURCE
> Task :reroll-adapters:input:ui-compose:prepareComposeResourcesTaskForJvmTest NO-SOURCE
> Task :reroll-adapters:input:ui-compose:generateResourceAccessorsForJvmTest NO-SOURCE
> Task :reroll-adapters:input:ui-compose:assembleJvmMainResources UP-TO-DATE
> Task :reroll-adapters:input:ui-compose:jvmProcessResources UP-TO-DATE
> Task :reroll-adapters:input:ui-compose:processJvmMainResources SKIPPED
> Task :reroll-adapters:input:ui-compose:assembleJvmTestResources UP-TO-DATE
> Task :reroll-adapters:input:ui-compose:jvmTestProcessResources UP-TO-DATE
> Task :reroll-adapters:input:ui-compose:processJvmTestResources SKIPPED
> Task :reroll-domain:kernel:compileKotlinJvm FROM-CACHE
> Task :reroll-app:desktop:checkNotices
> Task :reroll-app:desktop:checkJvmMainComposeLibrariesCompatibility
> Task :reroll-domain:kernel:compileJvmMainJava NO-SOURCE
> Task :reroll-app:desktop:kmpPartiallyResolvedDependenciesChecker
> Task :reroll-app:desktop:checkKotlinGradlePluginConfigurationErrors SKIPPED
> Task :reroll-domain:kernel:jvmProcessResources NO-SOURCE
> Task :reroll-domain:kernel:processJvmMainResources SKIPPED
> Task :reroll-app:desktop:convertXmlValueResourcesForCommonMain NO-SOURCE
> Task :reroll-domain:kernel:jvmMainClasses UP-TO-DATE
> Task :reroll-app:desktop:copyNonXmlValueResourcesForCommonMain NO-SOURCE
> Task :reroll-app:desktop:prepareComposeResourcesTaskForCommonMain NO-SOURCE
> Task :reroll-app:desktop:generateResourceAccessorsForCommonMain SKIPPED
> Task :reroll-domain:kernel:jvmJar UP-TO-DATE
> Task :reroll-app:desktop:convertXmlValueResourcesForJvmMain NO-SOURCE
> Task :reroll-app:desktop:copyNonXmlValueResourcesForJvmMain NO-SOURCE
> Task :reroll-app:desktop:prepareComposeResourcesTaskForJvmMain NO-SOURCE
> Task :reroll-app:desktop:generateResourceAccessorsForJvmMain SKIPPED
> Task :reroll-app:desktop:generateActualResourceCollectorsForJvmMain SKIPPED
> Task :reroll-app:desktop:generateComposeResClass SKIPPED
> Task :reroll-app:desktop:generateExpectResourceCollectorsForCommonMain SKIPPED
> Task :reroll-app:desktop:checkJvmTestComposeLibrariesCompatibility
> Task :reroll-app:desktop:convertXmlValueResourcesForCommonTest NO-SOURCE
> Task :reroll-app:desktop:copyNonXmlValueResourcesForCommonTest NO-SOURCE
> Task :reroll-app:desktop:prepareComposeResourcesTaskForCommonTest NO-SOURCE
> Task :reroll-app:desktop:generateResourceAccessorsForCommonTest SKIPPED
> Task :reroll-app:desktop:convertXmlValueResourcesForJvmTest NO-SOURCE
> Task :reroll-app:desktop:copyNonXmlValueResourcesForJvmTest NO-SOURCE
> Task :reroll-app:desktop:prepareComposeResourcesTaskForJvmTest NO-SOURCE
> Task :reroll-app:desktop:generateResourceAccessorsForJvmTest SKIPPED
> Task :reroll-app:desktop:assembleJvmMainResources UP-TO-DATE
> Task :reroll-app:desktop:jvmProcessResources UP-TO-DATE
> Task :reroll-app:desktop:processJvmMainResources SKIPPED
> Task :reroll-app:desktop:assembleJvmTestResources UP-TO-DATE
> Task :reroll-app:desktop:jvmTestProcessResources UP-TO-DATE
> Task :reroll-app:desktop:processJvmTestResources SKIPPED
> Task :reroll-fixtures:system-d6:compileKotlinJvm FROM-CACHE
> Task :reroll-fixtures:system-d6:compileJvmMainJava NO-SOURCE
> Task :reroll-fixtures:system-d6:jvmMainClasses UP-TO-DATE
> Task :reroll-fixtures:system-d6:jvmJar UP-TO-DATE
> Task :reroll-domain:story:compileKotlinJvm FROM-CACHE
> Task :reroll-app:desktop:packs UP-TO-DATE
> Task :reroll-domain:story:compileJvmMainJava NO-SOURCE
> Task :reroll-domain:story:jvmMainClasses UP-TO-DATE
> Task :reroll-domain:story:jvmJar UP-TO-DATE
> Task :reroll-domain:run:compileKotlinJvm FROM-CACHE
> Task :reroll-domain:run:compileJvmMainJava NO-SOURCE
> Task :reroll-domain:run:jvmMainClasses UP-TO-DATE
> Task :reroll-domain:run:jvmJar UP-TO-DATE
> Task :reroll-app:desktop:checkRuntime FAILED
> Task :reroll-plugins:dnd:compileKotlinJvm FROM-CACHE
> Task :reroll-application:port:compileKotlinJvm

FAILURE: Build failed with an exception.

* What went wrong:
Execution failed for task ':reroll-app:desktop:checkRuntime' (registered by plugin 'org.jetbrains.compose').
> Could not resolve all files for configuration ':reroll-app:desktop:detachedConfiguration10'.
   > Could not resolve org.jetbrains.compose:gradle-plugin-internal-jdk-version-probe:1.13.0.
     Required by:
         project ':reroll-app:desktop'
      > Could not resolve org.jetbrains.compose:gradle-plugin-internal-jdk-version-probe:1.13.0.
         > Could not get resource 'https://repo.maven.apache.org/maven2/org/jetbrains/compose/gradle-plugin-internal-jdk-version-probe/1.13.0/gradle-plugin-internal-jdk-version-probe-1.13.0.pom'.
            > Could not GET 'https://repo.maven.apache.org/maven2/org/jetbrains/compose/gradle-plugin-internal-jdk-version-probe/1.13.0/gradle-plugin-internal-jdk-version-probe-1.13.0.pom'.
               > Received status code 403 from server: host is not on the allow list
      > Could not resolve org.jetbrains.compose:gradle-plugin-internal-jdk-version-probe:1.13.0.
         > Could not get resource 'https://dl.google.com/dl/android/maven2/org/jetbrains/compose/gradle-plugin-internal-jdk-version-probe/1.13.0/gradle-plugin-internal-jdk-version-probe-1.13.0.pom'.
            > Could not GET 'https://dl.google.com/dl/android/maven2/org/jetbrains/compose/gradle-plugin-internal-jdk-version-probe/1.13.0/gradle-plugin-internal-jdk-version-probe-1.13.0.pom'.
               > Received status code 403 from server: host is not on the allow list

* Try:
> Run with --stacktrace option to get the stack trace.
> Run with --info or --debug option to get more log output.
> Run with --scan to get full insights from a Build Scan (powered by Develocity).
> Get more help at https://help.gradle.org.

BUILD FAILED in 19s
60 actionable tasks: 25 executed, 5 from cache, 30 up-to-date
```

## Run 7

Command: `PATH="$HOME/.nvm/versions/node/v26.13.0/bin:$PATH" npm run typecheck && PATH="$HOME/.nvm/versions/node/v26.13.0/bin:$PATH" npm run lint && PATH="$HOME/.nvm/versions/node/v26.13.0/bin:$PATH" npm run format:check && PATH="$HOME/.nvm/versions/node/v26.13.0/bin:$PATH" npm run check-pack:fixtures && cd kotlin && ./gradlew :reroll-app:desktop:checkNotices :reroll-application:usecase:jvmTest :reroll-adapters:output:github-releases:jvmTest :reroll-adapters:output:save-json:jvmTest :reroll-adapters:output:content-yaml:jvmTest :reroll-adapters:input:ui-compose:jvmTest :reroll-app:desktop:jvmTest :reroll-app:desktop:createDistributable`

End of the output:

```
vmMainResources SKIPPED
> Task :reroll-application:usecase:processJvmMainResources SKIPPED
> Task :reroll-fixtures:test-kit:jvmProcessResources NO-SOURCE
> Task :reroll-adapters:output:save:processJvmMainResources SKIPPED
> Task :reroll-domain:story:jvmProcessResources NO-SOURCE
> Task :reroll-domain:run:jvmProcessResources NO-SOURCE
> Task :reroll-adapters:output:github-releases:jvmProcessResources NO-SOURCE
> Task :reroll-application:port:jvmProcessResources NO-SOURCE
> Task :reroll-adapters:output:save-json:jvmProcessResources NO-SOURCE
> Task :reroll-adapters:output:content-yaml:jvmProcessResources NO-SOURCE
> Task :reroll-application:usecase:jvmTestProcessResources NO-SOURCE
> Task :reroll-domain:run:processJvmMainResources SKIPPED
> Task :reroll-fixtures:test-kit:processJvmMainResources SKIPPED
> Task :reroll-adapters:output:github-releases:processJvmMainResources SKIPPED
> Task :reroll-application:port:processJvmMainResources SKIPPED
> Task :reroll-adapters:output:save-json:processJvmMainResources SKIPPED
> Task :reroll-domain:story:processJvmMainResources SKIPPED
> Task :reroll-adapters:output:content-yaml:processJvmMainResources SKIPPED
> Task :reroll-application:usecase:processJvmTestResources SKIPPED
> Task :reroll-adapters:output:dnd-view:kmpPartiallyResolvedDependenciesChecker
> Task :reroll-app:installed:kmpPartiallyResolvedDependenciesChecker
> Task :reroll-plugins:dnd:kmpPartiallyResolvedDependenciesChecker
> Task :reroll-adapters:output:dnd-files:kmpPartiallyResolvedDependenciesChecker
> Task :reroll-adapters:output:dnd-view:checkKotlinGradlePluginConfigurationErrors SKIPPED
> Task :reroll-plugins:dnd:checkKotlinGradlePluginConfigurationErrors SKIPPED
> Task :reroll-adapters:output:dnd-files:checkKotlinGradlePluginConfigurationErrors SKIPPED
> Task :reroll-adapters:output:content-yaml:jvmTestProcessResources NO-SOURCE
> Task :reroll-adapters:output:github-releases:jvmTestProcessResources NO-SOURCE
> Task :reroll-app:installed:checkKotlinGradlePluginConfigurationErrors SKIPPED
> Task :reroll-adapters:output:content-yaml:processJvmTestResources SKIPPED
> Task :reroll-adapters:output:dnd-view:jvmProcessResources NO-SOURCE
> Task :reroll-adapters:output:github-releases:processJvmTestResources SKIPPED
> Task :reroll-adapters:output:dnd-files:jvmProcessResources NO-SOURCE
> Task :reroll-plugins:dnd:jvmProcessResources NO-SOURCE
> Task :reroll-adapters:output:dnd-files:processJvmMainResources SKIPPED
> Task :reroll-adapters:output:dnd-view:processJvmMainResources SKIPPED
> Task :reroll-plugins:dnd:processJvmMainResources SKIPPED
> Task :reroll-app:installed:jvmProcessResources NO-SOURCE
> Task :reroll-app:installed:processJvmMainResources SKIPPED
> Task :reroll-adapters:output:save-json:jvmTestProcessResources NO-SOURCE
> Task :reroll-adapters:output:save-json:processJvmTestResources SKIPPED
> Task :third-party:concentus:compileJava UP-TO-DATE
> Task :third-party:concentus:processResources NO-SOURCE
> Task :third-party:concentus:classes UP-TO-DATE
> Task :third-party:concentus:jar UP-TO-DATE
> Task :reroll-adapters:input:ui-compose:checkJvmMainComposeLibrariesCompatibility
> Task :reroll-adapters:input:ui-compose:kmpPartiallyResolvedDependenciesChecker
> Task :reroll-adapters:input:ui-compose:checkKotlinGradlePluginConfigurationErrors SKIPPED
> Task :reroll-adapters:input:ui-compose:convertXmlValueResourcesForCommonMain NO-SOURCE
> Task :reroll-adapters:input:ui-compose:copyNonXmlValueResourcesForCommonMain UP-TO-DATE
> Task :reroll-domain:kernel:compileKotlinJvm UP-TO-DATE
> Task :reroll-domain:kernel:compileJvmMainJava NO-SOURCE
> Task :reroll-adapters:input:ui-compose:prepareComposeResourcesTaskForCommonMain UP-TO-DATE
> Task :reroll-domain:kernel:jvmProcessResources NO-SOURCE
> Task :reroll-domain:kernel:processJvmMainResources SKIPPED
> Task :reroll-adapters:input:ui-compose:generateResourceAccessorsForCommonMain UP-TO-DATE
> Task :reroll-domain:kernel:jvmMainClasses UP-TO-DATE
> Task :reroll-adapters:input:ui-compose:convertXmlValueResourcesForJvmMain NO-SOURCE
> Task :reroll-adapters:input:ui-compose:copyNonXmlValueResourcesForJvmMain NO-SOURCE
> Task :reroll-adapters:input:ui-compose:prepareComposeResourcesTaskForJvmMain NO-SOURCE
> Task :reroll-domain:kernel:jvmJar UP-TO-DATE
> Task :reroll-adapters:input:ui-compose:generateResourceAccessorsForJvmMain NO-SOURCE
> Task :reroll-adapters:input:ui-compose:generateActualResourceCollectorsForJvmMain UP-TO-DATE
> Task :reroll-adapters:input:ui-compose:generateComposeResClass UP-TO-DATE
> Task :reroll-adapters:input:ui-compose:generateExpectResourceCollectorsForCommonMain UP-TO-DATE
> Task :reroll-adapters:input:ui-compose:checkJvmTestComposeLibrariesCompatibility
> Task :reroll-adapters:input:ui-compose:convertXmlValueResourcesForCommonTest NO-SOURCE
> Task :reroll-adapters:input:ui-compose:copyNonXmlValueResourcesForCommonTest NO-SOURCE
> Task :reroll-adapters:input:ui-compose:prepareComposeResourcesTaskForCommonTest NO-SOURCE
> Task :reroll-adapters:input:ui-compose:generateResourceAccessorsForCommonTest NO-SOURCE
> Task :reroll-adapters:input:ui-compose:convertXmlValueResourcesForJvmTest NO-SOURCE
> Task :reroll-adapters:input:ui-compose:copyNonXmlValueResourcesForJvmTest NO-SOURCE
> Task :reroll-adapters:input:ui-compose:prepareComposeResourcesTaskForJvmTest NO-SOURCE
> Task :reroll-adapters:input:ui-compose:generateResourceAccessorsForJvmTest NO-SOURCE
> Task :reroll-adapters:input:ui-compose:assembleJvmMainResources UP-TO-DATE
> Task :reroll-app:desktop:checkNotices
> Task :reroll-adapters:input:ui-compose:jvmProcessResources UP-TO-DATE
> Task :reroll-adapters:input:ui-compose:processJvmMainResources SKIPPED
> Task :reroll-app:desktop:checkJvmMainComposeLibrariesCompatibility
> Task :reroll-app:desktop:kmpPartiallyResolvedDependenciesChecker
> Task :reroll-app:desktop:checkKotlinGradlePluginConfigurationErrors SKIPPED
> Task :reroll-app:desktop:convertXmlValueResourcesForCommonMain NO-SOURCE
> Task :reroll-app:desktop:copyNonXmlValueResourcesForCommonMain NO-SOURCE
> Task :reroll-app:desktop:prepareComposeResourcesTaskForCommonMain NO-SOURCE
> Task :reroll-app:desktop:generateResourceAccessorsForCommonMain SKIPPED
> Task :reroll-app:desktop:convertXmlValueResourcesForJvmMain NO-SOURCE
> Task :reroll-app:desktop:copyNonXmlValueResourcesForJvmMain NO-SOURCE
> Task :reroll-app:desktop:prepareComposeResourcesTaskForJvmMain NO-SOURCE
> Task :reroll-app:desktop:generateResourceAccessorsForJvmMain SKIPPED
> Task :reroll-app:desktop:generateActualResourceCollectorsForJvmMain SKIPPED
> Task :reroll-app:desktop:generateComposeResClass SKIPPED
> Task :reroll-app:desktop:generateExpectResourceCollectorsForCommonMain SKIPPED
> Task :reroll-adapters:input:ui-compose:assembleJvmTestResources UP-TO-DATE
> Task :reroll-adapters:input:ui-compose:jvmTestProcessResources UP-TO-DATE
> Task :reroll-adapters:input:ui-compose:processJvmTestResources SKIPPED
> Task :reroll-app:desktop:checkJvmTestComposeLibrariesCompatibility
> Task :reroll-fixtures:system-d6:compileKotlinJvm UP-TO-DATE
> Task :reroll-app:desktop:convertXmlValueResourcesForCommonTest NO-SOURCE
> Task :reroll-fixtures:system-d6:compileJvmMainJava NO-SOURCE
> Task :reroll-app:desktop:copyNonXmlValueResourcesForCommonTest NO-SOURCE
> Task :reroll-fixtures:system-d6:jvmMainClasses UP-TO-DATE
> Task :reroll-app:desktop:prepareComposeResourcesTaskForCommonTest NO-SOURCE
> Task :reroll-fixtures:system-d6:jvmJar UP-TO-DATE
> Task :reroll-app:desktop:generateResourceAccessorsForCommonTest SKIPPED
> Task :reroll-app:desktop:convertXmlValueResourcesForJvmTest NO-SOURCE
> Task :reroll-app:desktop:copyNonXmlValueResourcesForJvmTest NO-SOURCE
> Task :reroll-app:desktop:prepareComposeResourcesTaskForJvmTest NO-SOURCE
> Task :reroll-app:desktop:generateResourceAccessorsForJvmTest SKIPPED
> Task :reroll-app:desktop:assembleJvmMainResources UP-TO-DATE
> Task :reroll-app:desktop:jvmProcessResources UP-TO-DATE
> Task :reroll-app:desktop:processJvmMainResources SKIPPED
> Task :reroll-app:desktop:assembleJvmTestResources UP-TO-DATE
> Task :reroll-app:desktop:jvmTestProcessResources UP-TO-DATE
> Task :reroll-app:desktop:processJvmTestResources SKIPPED
> Task :reroll-domain:story:compileKotlinJvm UP-TO-DATE
> Task :reroll-domain:story:compileJvmMainJava NO-SOURCE
> Task :reroll-domain:story:jvmMainClasses UP-TO-DATE
> Task :reroll-domain:story:jvmJar UP-TO-DATE
> Task :reroll-domain:run:compileKotlinJvm UP-TO-DATE
> Task :reroll-domain:run:compileJvmMainJava NO-SOURCE
> Task :reroll-domain:run:jvmMainClasses UP-TO-DATE
> Task :reroll-domain:run:jvmJar UP-TO-DATE
> Task :reroll-application:port:compileKotlinJvm UP-TO-DATE
> Task :reroll-application:port:compileJvmMainJava NO-SOURCE
> Task :reroll-application:port:jvmMainClasses UP-TO-DATE
> Task :reroll-application:port:jvmJar UP-TO-DATE
> Task :reroll-app:desktop:packs UP-TO-DATE
> Task :reroll-app:desktop:checkRuntime UP-TO-DATE
> Task :reroll-plugins:dnd:compileKotlinJvm UP-TO-DATE
> Task :reroll-plugins:dnd:compileJvmMainJava NO-SOURCE
> Task :reroll-plugins:dnd:jvmMainClasses UP-TO-DATE
> Task :reroll-plugins:dnd:jvmJar UP-TO-DATE
> Task :reroll-app:desktop:createRuntimeImage
> Task :reroll-app:desktop:prepareAppResources UP-TO-DATE
> Task :reroll-app:desktop:unpackDefaultComposeDesktopJvmApplicationResources UP-TO-DATE
> Task :reroll-adapters:output:github-releases:compileKotlinJvm
> Task :reroll-fixtures:test-kit:compileKotlinJvm
> Task :reroll-adapters:output:github-releases:compileJvmMainJava NO-SOURCE
> Task :reroll-fixtures:test-kit:compileJvmMainJava NO-SOURCE
> Task :reroll-adapters:output:github-releases:jvmMainClasses
> Task :reroll-fixtures:test-kit:jvmMainClasses
> Task :reroll-adapters:output:github-releases:jvmJar UP-TO-DATE
> Task :reroll-fixtures:test-kit:jvmJar UP-TO-DATE
> Task :reroll-application:usecase:compileKotlinJvm
> Task :reroll-application:usecase:compileJvmMainJava NO-SOURCE
> Task :reroll-application:usecase:jvmMainClasses
> Task :reroll-application:usecase:jvmJar UP-TO-DATE
> Task :reroll-adapters:output:save:compileKotlinJvm
> Task :reroll-adapters:output:save:compileJvmMainJava NO-SOURCE
> Task :reroll-adapters:output:save:jvmMainClasses
> Task :reroll-adapters:output:save:jvmJar UP-TO-DATE
> Task :reroll-adapters:output:github-releases:compileTestKotlinJvm
> Task :reroll-adapters:output:github-releases:compileJvmTestJava NO-SOURCE
> Task :reroll-adapters:output:github-releases:jvmTestClasses
> Task :reroll-adapters:output:github-releases:jvmTest UP-TO-DATE
> Task :reroll-adapters:output:save-json:compileKotlinJvm
> Task :reroll-adapters:output:save-json:compileJvmMainJava NO-SOURCE
> Task :reroll-adapters:output:save-json:jvmMainClasses
> Task :reroll-adapters:output:save-json:jvmJar UP-TO-DATE
> Task :reroll-adapters:output:dnd-view:compileKotlinJvm
> Task :reroll-adapters:output:dnd-view:compileJvmMainJava NO-SOURCE
> Task :reroll-adapters:output:dnd-view:jvmMainClasses
> Task :reroll-adapters:output:dnd-view:jvmJar UP-TO-DATE
> Task :reroll-adapters:output:save-json:compileTestKotlinJvm
> Task :reroll-adapters:output:save-json:compileJvmTestJava NO-SOURCE
> Task :reroll-adapters:output:save-json:jvmTestClasses
> Task :reroll-adapters:output:save-json:jvmTest UP-TO-DATE
> Task :reroll-application:usecase:compileTestKotlinJvm
> Task :reroll-application:usecase:compileJvmTestJava NO-SOURCE
> Task :reroll-application:usecase:jvmTestClasses
> Task :reroll-application:usecase:jvmTest UP-TO-DATE
> Task :reroll-adapters:output:content-yaml:compileKotlinJvm
> Task :reroll-adapters:output:content-yaml:compileJvmMainJava NO-SOURCE
> Task :reroll-adapters:output:content-yaml:jvmMainClasses
> Task :reroll-adapters:output:content-yaml:jvmJar UP-TO-DATE
> Task :reroll-adapters:output:content-yaml:compileTestKotlinJvm
> Task :reroll-adapters:output:content-yaml:compileJvmTestJava NO-SOURCE
> Task :reroll-adapters:output:content-yaml:jvmTestClasses
> Task :reroll-adapters:output:content-yaml:jvmTest UP-TO-DATE
> Task :reroll-adapters:input:ui-compose:compileKotlinJvm
> Task :reroll-adapters:input:ui-compose:compileJvmMainJava NO-SOURCE
> Task :reroll-adapters:input:ui-compose:jvmMainClasses
> Task :reroll-adapters:input:ui-compose:jvmJar UP-TO-DATE
> Task :reroll-adapters:output:dnd-files:compileKotlinJvm
> Task :reroll-adapters:output:dnd-files:compileJvmMainJava NO-SOURCE
> Task :reroll-adapters:output:dnd-files:jvmMainClasses
> Task :reroll-adapters:output:dnd-files:jvmJar UP-TO-DATE
> Task :reroll-app:installed:compileKotlinJvm
> Task :reroll-app:installed:compileJvmMainJava NO-SOURCE
> Task :reroll-app:installed:jvmMainClasses
> Task :reroll-app:installed:jvmJar UP-TO-DATE
> Task :reroll-app:desktop:compileKotlinJvm
> Task :reroll-app:desktop:compileJvmMainJava NO-SOURCE
> Task :reroll-app:desktop:jvmMainClasses
> Task :reroll-app:desktop:jvmJar UP-TO-DATE
> Task :reroll-app:desktop:compileTestKotlinJvm

> Task :reroll-app:desktop:createDistributableImpl
The distribution is written to /Users/yonatankarp-rudin/.sdlcopilot/worktrees/t-mxx2q4vn-1a22/kotlin/reroll-app/desktop/build/compose/binaries/main/app

> Task :reroll-app:desktop:compileJvmTestJava NO-SOURCE
> Task :reroll-app:desktop:jvmTestClasses
> Task :reroll-adapters:input:ui-compose:compileTestKotlinJvm
> Task :reroll-adapters:input:ui-compose:compileJvmTestJava NO-SOURCE
> Task :reroll-adapters:input:ui-compose:jvmTestClasses

> Task :reroll-app:desktop:jvmTest
NOTE: Picked up JDK_JAVA_OPTIONS: -Duser.home=/Users/yonatankarp-rudin/.sdlcopilot/check-home -Djava.io.tmpdir=/Users/yonatankarp-rudin/.sdlcopilot/check-home/tmp -Djava.awt.headless=true
Picked up JAVA_TOOL_OPTIONS: -javaagent:/Users/yonatankarp-rudin/Projects/SDLCopilot/node_modules/@anthropic-ai/sandbox-runtime/vendor/java-proxy-agent/srt-proxy-agent.jar -Djava.net.preferIPv4Stack=true

UpdatesTest[jvm] > an installed game deletes at launch the installers earlier launches handed over()[jvm] FAILED
    org.opentest4j.AssertionFailedError at UpdatesTest.kt:73

70 tests completed, 1 failed

> Task :reroll-app:desktop:jvmTest FAILED

> Task :reroll-adapters:input:ui-compose:jvmTest
NOTE: Picked up JDK_JAVA_OPTIONS: -Duser.home=/Users/yonatankarp-rudin/.sdlcopilot/check-home -Djava.io.tmpdir=/Users/yonatankarp-rudin/.sdlcopilot/check-home/tmp -Djava.awt.headless=true
Picked up JAVA_TOOL_OPTIONS: -javaagent:/Users/yonatankarp-rudin/Projects/SDLCopilot/node_modules/@anthropic-ai/sandbox-runtime/vendor/java-proxy-agent/srt-proxy-agent.jar -Djava.net.preferIPv4Stack=true

R2ReadAloudTest[jvm] > the update being fetched is told when the reader is free()[jvm] FAILED
    java.lang.AssertionError at R2ReadAloudTest.kt:112
        Caused by: java.lang.AssertionError at R2ReadAloudTest.kt:112

1898 tests completed, 1 failed

> Task :reroll-adapters:input:ui-compose:jvmTest FAILED
> Task :reroll-adapters:input:ui-compose:finalizeTestRoborazziJvm SKIPPED

FAILURE: Build completed with 2 failures.

1: Task failed with an exception.
-----------
* What went wrong:
Execution failed for task ':reroll-app:desktop:jvmTest'.
> There were failing tests. See the report at: file:///Users/yonatankarp-rudin/.sdlcopilot/worktrees/t-mxx2q4vn-1a22/kotlin/reroll-app/desktop/build/reports/tests/jvmTest/index.html

* Try:
> Run with --scan to get full insights from a Build Scan (powered by Develocity).
==============================================================================

2: Task failed with an exception.
-----------
* What went wrong:
Execution failed for task ':reroll-adapters:input:ui-compose:jvmTest'.
> There were failing tests. See the report at: file:///Users/yonatankarp-rudin/.sdlcopilot/worktrees/t-mxx2q4vn-1a22/kotlin/reroll-adapters/input/ui-compose/build/reports/tests/jvmTest/index.html

* Try:
> Run with --scan to get full insights from a Build Scan (powered by Develocity).
==============================================================================

BUILD FAILED in 7m 44s
100 actionable tasks: 44 executed, 56 up-to-date
```

## Run 8

Command: `PATH="$HOME/.nvm/versions/node/v26.13.0/bin:$PATH" npm run typecheck && PATH="$HOME/.nvm/versions/node/v26.13.0/bin:$PATH" npm run lint && PATH="$HOME/.nvm/versions/node/v26.13.0/bin:$PATH" npm run format:check && PATH="$HOME/.nvm/versions/node/v26.13.0/bin:$PATH" npm run check-pack:fixtures && cd kotlin && ./gradlew :reroll-app:desktop:checkNotices :reroll-application:usecase:jvmTest :reroll-adapters:output:github-releases:jvmTest :reroll-adapters:output:save-json:jvmTest :reroll-adapters:output:content-yaml:jvmTest :reroll-adapters:input:ui-compose:jvmTest :reroll-app:desktop:jvmTest :reroll-app:desktop:createDistributable`

End of the output:

```
sk :reroll-fixtures:system-d6:kmpPartiallyResolvedDependenciesChecker
> Task :reroll-fixtures:system-d6:checkKotlinGradlePluginConfigurationErrors SKIPPED
> Task :reroll-adapters:output:content-yaml:kmpPartiallyResolvedDependenciesChecker
> Task :reroll-adapters:output:content-yaml:checkKotlinGradlePluginConfigurationErrors SKIPPED
> Task :reroll-application:usecase:kmpPartiallyResolvedDependenciesChecker
> Task :reroll-application:port:checkKotlinGradlePluginConfigurationErrors SKIPPED
> Task :reroll-domain:run:kmpPartiallyResolvedDependenciesChecker
> Task :reroll-domain:kernel:kmpPartiallyResolvedDependenciesChecker
> Task :reroll-domain:run:checkKotlinGradlePluginConfigurationErrors SKIPPED
> Task :reroll-domain:story:kmpPartiallyResolvedDependenciesChecker
> Task :reroll-domain:story:checkKotlinGradlePluginConfigurationErrors SKIPPED
> Task :reroll-fixtures:test-kit:kmpPartiallyResolvedDependenciesChecker
> Task :reroll-adapters:output:github-releases:kmpPartiallyResolvedDependenciesChecker
> Task :reroll-application:usecase:checkKotlinGradlePluginConfigurationErrors SKIPPED
> Task :reroll-fixtures:test-kit:checkKotlinGradlePluginConfigurationErrors SKIPPED
> Task :reroll-domain:kernel:checkKotlinGradlePluginConfigurationErrors SKIPPED
> Task :reroll-adapters:output:save:kmpPartiallyResolvedDependenciesChecker
> Task :reroll-adapters:output:save-json:kmpPartiallyResolvedDependenciesChecker
> Task :reroll-adapters:output:github-releases:checkKotlinGradlePluginConfigurationErrors SKIPPED
> Task :reroll-adapters:output:save-json:checkKotlinGradlePluginConfigurationErrors SKIPPED
> Task :reroll-adapters:output:save:checkKotlinGradlePluginConfigurationErrors SKIPPED
> Task :reroll-application:port:jvmProcessResources NO-SOURCE
> Task :reroll-fixtures:system-d6:jvmProcessResources NO-SOURCE
> Task :reroll-application:port:processJvmMainResources SKIPPED
> Task :reroll-fixtures:system-d6:processJvmMainResources SKIPPED
> Task :reroll-adapters:output:github-releases:jvmProcessResources NO-SOURCE
> Task :reroll-application:usecase:jvmProcessResources NO-SOURCE
> Task :reroll-adapters:output:github-releases:processJvmMainResources SKIPPED
> Task :reroll-adapters:output:save-json:jvmProcessResources NO-SOURCE
> Task :reroll-fixtures:test-kit:jvmProcessResources NO-SOURCE
> Task :reroll-domain:run:jvmProcessResources NO-SOURCE
> Task :reroll-fixtures:test-kit:processJvmMainResources SKIPPED
> Task :reroll-domain:run:processJvmMainResources SKIPPED
> Task :reroll-adapters:output:content-yaml:jvmProcessResources NO-SOURCE
> Task :reroll-domain:story:jvmProcessResources NO-SOURCE
> Task :reroll-adapters:output:save-json:processJvmMainResources SKIPPED
> Task :reroll-adapters:output:save:jvmProcessResources NO-SOURCE
> Task :reroll-adapters:output:content-yaml:processJvmMainResources SKIPPED
> Task :reroll-application:usecase:processJvmMainResources SKIPPED
> Task :reroll-adapters:output:save:processJvmMainResources SKIPPED
> Task :reroll-adapters:output:github-releases:jvmTestProcessResources NO-SOURCE
> Task :reroll-adapters:output:github-releases:processJvmTestResources SKIPPED
> Task :reroll-plugins:dnd:kmpPartiallyResolvedDependenciesChecker
> Task :reroll-plugins:dnd:checkKotlinGradlePluginConfigurationErrors SKIPPED
> Task :reroll-app:installed:kmpPartiallyResolvedDependenciesChecker
> Task :reroll-adapters:output:dnd-view:kmpPartiallyResolvedDependenciesChecker
> Task :reroll-adapters:output:dnd-view:checkKotlinGradlePluginConfigurationErrors SKIPPED
> Task :reroll-domain:story:processJvmMainResources SKIPPED
> Task :reroll-adapters:output:content-yaml:jvmTestProcessResources NO-SOURCE
> Task :reroll-adapters:output:content-yaml:processJvmTestResources SKIPPED
> Task :reroll-adapters:output:dnd-files:kmpPartiallyResolvedDependenciesChecker
> Task :reroll-adapters:output:dnd-files:checkKotlinGradlePluginConfigurationErrors SKIPPED
> Task :reroll-application:usecase:jvmTestProcessResources NO-SOURCE
> Task :reroll-app:installed:checkKotlinGradlePluginConfigurationErrors SKIPPED
> Task :reroll-application:usecase:processJvmTestResources SKIPPED
> Task :reroll-adapters:output:dnd-view:jvmProcessResources NO-SOURCE
> Task :reroll-adapters:output:dnd-view:processJvmMainResources SKIPPED
> Task :reroll-plugins:dnd:jvmProcessResources NO-SOURCE
> Task :reroll-plugins:dnd:processJvmMainResources SKIPPED
> Task :reroll-adapters:output:dnd-files:jvmProcessResources NO-SOURCE
> Task :reroll-adapters:output:dnd-files:processJvmMainResources SKIPPED
> Task :reroll-app:installed:jvmProcessResources NO-SOURCE
> Task :reroll-app:installed:processJvmMainResources SKIPPED
> Task :reroll-adapters:output:save-json:jvmTestProcessResources NO-SOURCE
> Task :reroll-adapters:output:save-json:processJvmTestResources SKIPPED
> Task :third-party:concentus:compileJava UP-TO-DATE
> Task :third-party:concentus:processResources NO-SOURCE
> Task :third-party:concentus:classes UP-TO-DATE
> Task :third-party:concentus:jar UP-TO-DATE
> Task :reroll-adapters:input:ui-compose:checkJvmMainComposeLibrariesCompatibility
> Task :reroll-adapters:input:ui-compose:kmpPartiallyResolvedDependenciesChecker
> Task :reroll-adapters:input:ui-compose:checkKotlinGradlePluginConfigurationErrors SKIPPED
> Task :reroll-adapters:input:ui-compose:convertXmlValueResourcesForCommonMain NO-SOURCE
> Task :reroll-adapters:input:ui-compose:copyNonXmlValueResourcesForCommonMain UP-TO-DATE
> Task :reroll-adapters:input:ui-compose:prepareComposeResourcesTaskForCommonMain UP-TO-DATE
> Task :reroll-adapters:input:ui-compose:generateResourceAccessorsForCommonMain UP-TO-DATE
> Task :reroll-adapters:input:ui-compose:convertXmlValueResourcesForJvmMain NO-SOURCE
> Task :reroll-adapters:input:ui-compose:copyNonXmlValueResourcesForJvmMain NO-SOURCE
> Task :reroll-adapters:input:ui-compose:prepareComposeResourcesTaskForJvmMain NO-SOURCE
> Task :reroll-adapters:input:ui-compose:generateResourceAccessorsForJvmMain NO-SOURCE
> Task :reroll-adapters:input:ui-compose:generateActualResourceCollectorsForJvmMain UP-TO-DATE
> Task :reroll-adapters:input:ui-compose:generateComposeResClass UP-TO-DATE
> Task :reroll-adapters:input:ui-compose:generateExpectResourceCollectorsForCommonMain UP-TO-DATE
> Task :reroll-adapters:input:ui-compose:checkJvmTestComposeLibrariesCompatibility
> Task :reroll-adapters:input:ui-compose:convertXmlValueResourcesForCommonTest NO-SOURCE
> Task :reroll-adapters:input:ui-compose:copyNonXmlValueResourcesForCommonTest NO-SOURCE
> Task :reroll-adapters:input:ui-compose:prepareComposeResourcesTaskForCommonTest NO-SOURCE
> Task :reroll-adapters:input:ui-compose:generateResourceAccessorsForCommonTest NO-SOURCE
> Task :reroll-adapters:input:ui-compose:convertXmlValueResourcesForJvmTest NO-SOURCE
> Task :reroll-adapters:input:ui-compose:copyNonXmlValueResourcesForJvmTest NO-SOURCE
> Task :reroll-adapters:input:ui-compose:prepareComposeResourcesTaskForJvmTest NO-SOURCE
> Task :reroll-adapters:input:ui-compose:generateResourceAccessorsForJvmTest NO-SOURCE
> Task :reroll-adapters:input:ui-compose:assembleJvmMainResources UP-TO-DATE
> Task :reroll-adapters:input:ui-compose:jvmProcessResources UP-TO-DATE
> Task :reroll-adapters:input:ui-compose:processJvmMainResources SKIPPED
> Task :reroll-adapters:input:ui-compose:assembleJvmTestResources UP-TO-DATE
> Task :reroll-adapters:input:ui-compose:jvmTestProcessResources UP-TO-DATE
> Task :reroll-adapters:input:ui-compose:processJvmTestResources SKIPPED
> Task :reroll-domain:kernel:compileKotlinJvm FROM-CACHE
> Task :reroll-domain:kernel:compileJvmMainJava NO-SOURCE
> Task :reroll-domain:kernel:jvmProcessResources NO-SOURCE
> Task :reroll-domain:kernel:processJvmMainResources SKIPPED
> Task :reroll-domain:kernel:jvmMainClasses UP-TO-DATE
> Task :reroll-domain:kernel:jvmJar UP-TO-DATE
> Task :reroll-app:desktop:checkNotices
> Task :reroll-app:desktop:checkJvmMainComposeLibrariesCompatibility
> Task :reroll-app:desktop:kmpPartiallyResolvedDependenciesChecker
> Task :reroll-app:desktop:checkKotlinGradlePluginConfigurationErrors SKIPPED
> Task :reroll-app:desktop:convertXmlValueResourcesForCommonMain NO-SOURCE
> Task :reroll-app:desktop:copyNonXmlValueResourcesForCommonMain NO-SOURCE
> Task :reroll-app:desktop:prepareComposeResourcesTaskForCommonMain NO-SOURCE
> Task :reroll-app:desktop:generateResourceAccessorsForCommonMain SKIPPED
> Task :reroll-app:desktop:convertXmlValueResourcesForJvmMain NO-SOURCE
> Task :reroll-app:desktop:copyNonXmlValueResourcesForJvmMain NO-SOURCE
> Task :reroll-app:desktop:prepareComposeResourcesTaskForJvmMain NO-SOURCE
> Task :reroll-app:desktop:generateResourceAccessorsForJvmMain SKIPPED
> Task :reroll-app:desktop:generateActualResourceCollectorsForJvmMain SKIPPED
> Task :reroll-app:desktop:generateComposeResClass SKIPPED
> Task :reroll-app:desktop:generateExpectResourceCollectorsForCommonMain SKIPPED
> Task :reroll-app:desktop:checkJvmTestComposeLibrariesCompatibility
> Task :reroll-app:desktop:convertXmlValueResourcesForCommonTest NO-SOURCE
> Task :reroll-app:desktop:copyNonXmlValueResourcesForCommonTest NO-SOURCE
> Task :reroll-app:desktop:prepareComposeResourcesTaskForCommonTest NO-SOURCE
> Task :reroll-app:desktop:generateResourceAccessorsForCommonTest SKIPPED
> Task :reroll-app:desktop:convertXmlValueResourcesForJvmTest NO-SOURCE
> Task :reroll-app:desktop:copyNonXmlValueResourcesForJvmTest NO-SOURCE
> Task :reroll-app:desktop:prepareComposeResourcesTaskForJvmTest NO-SOURCE
> Task :reroll-app:desktop:generateResourceAccessorsForJvmTest SKIPPED
> Task :reroll-app:desktop:assembleJvmMainResources UP-TO-DATE
> Task :reroll-app:desktop:jvmProcessResources UP-TO-DATE
> Task :reroll-app:desktop:processJvmMainResources SKIPPED
> Task :reroll-app:desktop:assembleJvmTestResources UP-TO-DATE
> Task :reroll-app:desktop:jvmTestProcessResources UP-TO-DATE
> Task :reroll-app:desktop:processJvmTestResources SKIPPED
> Task :reroll-fixtures:system-d6:compileKotlinJvm FROM-CACHE
> Task :reroll-fixtures:system-d6:compileJvmMainJava NO-SOURCE
> Task :reroll-fixtures:system-d6:jvmMainClasses UP-TO-DATE
> Task :reroll-fixtures:system-d6:jvmJar UP-TO-DATE
> Task :reroll-domain:story:compileKotlinJvm FROM-CACHE
> Task :reroll-domain:story:compileJvmMainJava NO-SOURCE
> Task :reroll-domain:story:jvmMainClasses UP-TO-DATE
> Task :reroll-domain:story:jvmJar UP-TO-DATE
> Task :reroll-domain:run:compileKotlinJvm FROM-CACHE
> Task :reroll-domain:run:compileJvmMainJava NO-SOURCE
> Task :reroll-domain:run:jvmMainClasses UP-TO-DATE
> Task :reroll-domain:run:jvmJar UP-TO-DATE
> Task :reroll-app:desktop:packs UP-TO-DATE
> Task :reroll-app:desktop:checkRuntime UP-TO-DATE
> Task :reroll-app:desktop:createRuntimeImage UP-TO-DATE
> Task :reroll-app:desktop:prepareAppResources UP-TO-DATE
> Task :reroll-app:desktop:unpackDefaultComposeDesktopJvmApplicationResources UP-TO-DATE
> Task :reroll-application:port:compileKotlinJvm FROM-CACHE
> Task :reroll-application:port:compileJvmMainJava NO-SOURCE
> Task :reroll-application:port:jvmMainClasses UP-TO-DATE
> Task :reroll-application:port:jvmJar UP-TO-DATE
> Task :reroll-application:usecase:compileKotlinJvm FROM-CACHE
> Task :reroll-application:usecase:compileJvmMainJava NO-SOURCE
> Task :reroll-application:usecase:jvmMainClasses UP-TO-DATE
> Task :reroll-application:usecase:jvmJar UP-TO-DATE
> Task :reroll-adapters:output:github-releases:compileKotlinJvm FROM-CACHE
> Task :reroll-fixtures:test-kit:compileKotlinJvm FROM-CACHE
> Task :reroll-adapters:output:github-releases:compileJvmMainJava NO-SOURCE
> Task :reroll-adapters:output:github-releases:jvmMainClasses UP-TO-DATE
> Task :reroll-fixtures:test-kit:compileJvmMainJava NO-SOURCE
> Task :reroll-fixtures:test-kit:jvmMainClasses UP-TO-DATE
> Task :reroll-fixtures:test-kit:jvmJar UP-TO-DATE
> Task :reroll-adapters:output:github-releases:jvmJar UP-TO-DATE
> Task :reroll-adapters:output:save:compileKotlinJvm FROM-CACHE
> Task :reroll-adapters:output:save:compileJvmMainJava NO-SOURCE
> Task :reroll-adapters:output:save:jvmMainClasses UP-TO-DATE
> Task :reroll-adapters:output:save:jvmJar UP-TO-DATE
> Task :reroll-adapters:output:github-releases:compileTestKotlinJvm FROM-CACHE
> Task :reroll-adapters:output:github-releases:compileJvmTestJava NO-SOURCE
> Task :reroll-adapters:output:github-releases:jvmTestClasses UP-TO-DATE
> Task :reroll-adapters:output:github-releases:jvmTest UP-TO-DATE
> Task :reroll-adapters:output:save-json:compileKotlinJvm FROM-CACHE
> Task :reroll-adapters:output:save-json:compileJvmMainJava NO-SOURCE
> Task :reroll-adapters:output:save-json:jvmMainClasses UP-TO-DATE
> Task :reroll-adapters:output:save-json:jvmJar UP-TO-DATE
> Task :reroll-application:usecase:compileTestKotlinJvm FROM-CACHE
> Task :reroll-application:usecase:compileJvmTestJava NO-SOURCE
> Task :reroll-application:usecase:jvmTestClasses UP-TO-DATE
> Task :reroll-application:usecase:jvmTest UP-TO-DATE
> Task :reroll-plugins:dnd:compileKotlinJvm FROM-CACHE
> Task :reroll-plugins:dnd:compileJvmMainJava NO-SOURCE
> Task :reroll-plugins:dnd:jvmMainClasses UP-TO-DATE
> Task :reroll-plugins:dnd:jvmJar UP-TO-DATE
> Task :reroll-adapters:output:content-yaml:compileKotlinJvm FROM-CACHE
> Task :reroll-adapters:output:content-yaml:compileJvmMainJava NO-SOURCE
> Task :reroll-adapters:output:content-yaml:jvmMainClasses UP-TO-DATE
> Task :reroll-adapters:output:content-yaml:jvmJar UP-TO-DATE
> Task :reroll-adapters:output:save-json:compileTestKotlinJvm FROM-CACHE
> Task :reroll-adapters:output:save-json:compileJvmTestJava NO-SOURCE
> Task :reroll-adapters:output:save-json:jvmTestClasses UP-TO-DATE
> Task :reroll-adapters:output:save-json:jvmTest UP-TO-DATE
> Task :reroll-adapters:input:ui-compose:compileKotlinJvm FROM-CACHE
> Task :reroll-adapters:input:ui-compose:compileJvmMainJava NO-SOURCE
> Task :reroll-adapters:input:ui-compose:jvmMainClasses UP-TO-DATE
> Task :reroll-adapters:input:ui-compose:jvmJar UP-TO-DATE
> Task :reroll-adapters:output:dnd-view:compileKotlinJvm FROM-CACHE
> Task :reroll-adapters:output:dnd-view:compileJvmMainJava NO-SOURCE
> Task :reroll-adapters:output:dnd-view:jvmMainClasses UP-TO-DATE
> Task :reroll-adapters:output:dnd-view:jvmJar UP-TO-DATE
> Task :reroll-adapters:output:content-yaml:compileTestKotlinJvm FROM-CACHE
> Task :reroll-adapters:output:content-yaml:compileJvmTestJava NO-SOURCE
> Task :reroll-adapters:output:content-yaml:jvmTestClasses UP-TO-DATE
> Task :reroll-adapters:output:content-yaml:jvmTest UP-TO-DATE
> Task :reroll-adapters:output:dnd-files:compileKotlinJvm FROM-CACHE
> Task :reroll-adapters:output:dnd-files:compileJvmMainJava NO-SOURCE
> Task :reroll-adapters:output:dnd-files:jvmMainClasses UP-TO-DATE
> Task :reroll-adapters:output:dnd-files:jvmJar UP-TO-DATE
> Task :reroll-app:installed:compileKotlinJvm FROM-CACHE
> Task :reroll-app:installed:compileJvmMainJava NO-SOURCE
> Task :reroll-app:installed:jvmMainClasses UP-TO-DATE
> Task :reroll-app:installed:jvmJar UP-TO-DATE
> Task :reroll-app:desktop:compileKotlinJvm FROM-CACHE
> Task :reroll-app:desktop:compileJvmMainJava NO-SOURCE
> Task :reroll-app:desktop:jvmMainClasses UP-TO-DATE
> Task :reroll-app:desktop:jvmJar UP-TO-DATE
> Task :reroll-app:desktop:createDistributableImpl UP-TO-DATE
> Task :reroll-app:desktop:createDistributable UP-TO-DATE
> Task :reroll-app:desktop:compileTestKotlinJvm
> Task :reroll-app:desktop:compileJvmTestJava NO-SOURCE
> Task :reroll-app:desktop:jvmTestClasses
> Task :reroll-app:desktop:jvmTest UP-TO-DATE
> Task :reroll-adapters:input:ui-compose:compileTestKotlinJvm
> Task :reroll-adapters:input:ui-compose:compileJvmTestJava NO-SOURCE
> Task :reroll-adapters:input:ui-compose:jvmTestClasses
> Task :reroll-adapters:input:ui-compose:jvmTest UP-TO-DATE
> Task :reroll-adapters:input:ui-compose:finalizeTestRoborazziJvm SKIPPED

BUILD SUCCESSFUL in 26s
100 actionable tasks: 25 executed, 21 from cache, 54 up-to-date
Consider enabling configuration cache to speed up this build: https://docs.gradle.org/9.9.4/userguide/configuration_cache_enabling.html
```

## Run 9

Command: `PATH="$HOME/.nvm/versions/node/v26.13.0/bin:$PATH" npm run typecheck && PATH="$HOME/.nvm/versions/node/v26.13.0/bin:$PATH" npm run lint && PATH="$HOME/.nvm/versions/node/v26.13.0/bin:$PATH" npm run format:check && PATH="$HOME/.nvm/versions/node/v26.13.0/bin:$PATH" npm run check-pack:fixtures && cd kotlin && ./gradlew :reroll-app:desktop:checkNotices :reroll-application:usecase:jvmTest :reroll-adapters:output:github-releases:jvmTest :reroll-adapters:output:save-json:jvmTest :reroll-adapters:output:content-yaml:jvmTest :reroll-adapters:input:ui-compose:jvmTest :reroll-app:desktop:jvmTest :reroll-app:desktop:createDistributable`

End of the output:

```
nt-yaml:kmpPartiallyResolvedDependenciesChecker
> Task :reroll-fixtures:test-kit:kmpPartiallyResolvedDependenciesChecker
> Task :reroll-application:usecase:kmpPartiallyResolvedDependenciesChecker
> Task :reroll-adapters:output:save-json:kmpPartiallyResolvedDependenciesChecker
> Task :reroll-fixtures:system-d6:kmpPartiallyResolvedDependenciesChecker
> Task :reroll-application:port:kmpPartiallyResolvedDependenciesChecker
> Task :reroll-adapters:output:save:kmpPartiallyResolvedDependenciesChecker
> Task :reroll-domain:run:kmpPartiallyResolvedDependenciesChecker
> Task :reroll-domain:story:kmpPartiallyResolvedDependenciesChecker
> Task :reroll-adapters:output:github-releases:kmpPartiallyResolvedDependenciesChecker
> Task :reroll-domain:story:checkKotlinGradlePluginConfigurationErrors SKIPPED
> Task :reroll-application:port:checkKotlinGradlePluginConfigurationErrors SKIPPED
> Task :reroll-adapters:output:save:checkKotlinGradlePluginConfigurationErrors SKIPPED
> Task :reroll-domain:kernel:checkKotlinGradlePluginConfigurationErrors SKIPPED
> Task :reroll-domain:run:checkKotlinGradlePluginConfigurationErrors SKIPPED
> Task :reroll-adapters:output:github-releases:checkKotlinGradlePluginConfigurationErrors SKIPPED
> Task :reroll-adapters:output:content-yaml:checkKotlinGradlePluginConfigurationErrors SKIPPED
> Task :reroll-application:usecase:checkKotlinGradlePluginConfigurationErrors SKIPPED
> Task :reroll-fixtures:test-kit:checkKotlinGradlePluginConfigurationErrors SKIPPED
> Task :reroll-adapters:output:save-json:checkKotlinGradlePluginConfigurationErrors SKIPPED
> Task :reroll-fixtures:system-d6:checkKotlinGradlePluginConfigurationErrors SKIPPED
> Task :reroll-fixtures:system-d6:jvmProcessResources NO-SOURCE
> Task :reroll-adapters:output:save:jvmProcessResources NO-SOURCE
> Task :reroll-fixtures:test-kit:jvmProcessResources NO-SOURCE
> Task :reroll-domain:run:jvmProcessResources NO-SOURCE
> Task :reroll-fixtures:system-d6:processJvmMainResources SKIPPED
> Task :reroll-domain:run:processJvmMainResources SKIPPED
> Task :reroll-application:port:jvmProcessResources NO-SOURCE
> Task :reroll-domain:story:jvmProcessResources NO-SOURCE
> Task :reroll-adapters:output:save-json:jvmProcessResources NO-SOURCE
> Task :reroll-application:usecase:jvmProcessResources NO-SOURCE
> Task :reroll-adapters:output:content-yaml:jvmProcessResources NO-SOURCE
> Task :reroll-adapters:output:github-releases:jvmProcessResources NO-SOURCE
> Task :reroll-fixtures:test-kit:processJvmMainResources SKIPPED
> Task :reroll-application:port:processJvmMainResources SKIPPED
> Task :reroll-adapters:output:save-json:processJvmMainResources SKIPPED
> Task :reroll-application:usecase:processJvmMainResources SKIPPED
> Task :reroll-adapters:output:save:processJvmMainResources SKIPPED
> Task :reroll-adapters:output:github-releases:processJvmMainResources SKIPPED
> Task :reroll-domain:story:processJvmMainResources SKIPPED
> Task :reroll-adapters:output:content-yaml:processJvmMainResources SKIPPED
> Task :reroll-plugins:dnd:kmpPartiallyResolvedDependenciesChecker
> Task :reroll-application:usecase:jvmTestProcessResources NO-SOURCE
> Task :reroll-app:installed:kmpPartiallyResolvedDependenciesChecker
> Task :reroll-plugins:dnd:checkKotlinGradlePluginConfigurationErrors SKIPPED
> Task :reroll-adapters:output:dnd-files:kmpPartiallyResolvedDependenciesChecker
> Task :reroll-app:installed:checkKotlinGradlePluginConfigurationErrors SKIPPED
> Task :reroll-adapters:output:content-yaml:jvmTestProcessResources NO-SOURCE
> Task :reroll-application:usecase:processJvmTestResources SKIPPED
> Task :reroll-adapters:output:dnd-view:kmpPartiallyResolvedDependenciesChecker
> Task :reroll-adapters:output:dnd-files:checkKotlinGradlePluginConfigurationErrors SKIPPED
> Task :reroll-adapters:output:github-releases:jvmTestProcessResources NO-SOURCE
> Task :reroll-adapters:output:content-yaml:processJvmTestResources SKIPPED
> Task :reroll-plugins:dnd:jvmProcessResources NO-SOURCE
> Task :reroll-adapters:output:dnd-view:checkKotlinGradlePluginConfigurationErrors SKIPPED
> Task :reroll-adapters:output:github-releases:processJvmTestResources SKIPPED
> Task :reroll-plugins:dnd:processJvmMainResources SKIPPED
> Task :reroll-adapters:output:dnd-view:jvmProcessResources NO-SOURCE
> Task :reroll-adapters:output:dnd-files:jvmProcessResources NO-SOURCE
> Task :reroll-app:installed:jvmProcessResources NO-SOURCE
> Task :reroll-adapters:output:dnd-view:processJvmMainResources SKIPPED
> Task :reroll-adapters:output:dnd-files:processJvmMainResources SKIPPED
> Task :reroll-app:installed:processJvmMainResources SKIPPED
> Task :reroll-adapters:output:save-json:jvmTestProcessResources NO-SOURCE
> Task :reroll-adapters:output:save-json:processJvmTestResources SKIPPED
> Task :third-party:concentus:compileJava UP-TO-DATE
> Task :third-party:concentus:processResources NO-SOURCE
> Task :third-party:concentus:classes UP-TO-DATE
> Task :third-party:concentus:jar UP-TO-DATE
> Task :reroll-adapters:input:ui-compose:checkJvmMainComposeLibrariesCompatibility
> Task :reroll-adapters:input:ui-compose:kmpPartiallyResolvedDependenciesChecker
> Task :reroll-adapters:input:ui-compose:checkKotlinGradlePluginConfigurationErrors SKIPPED
> Task :reroll-adapters:input:ui-compose:convertXmlValueResourcesForCommonMain NO-SOURCE
> Task :reroll-domain:kernel:compileKotlinJvm UP-TO-DATE
> Task :reroll-domain:kernel:compileJvmMainJava NO-SOURCE
> Task :reroll-domain:kernel:jvmProcessResources NO-SOURCE
> Task :reroll-domain:kernel:processJvmMainResources SKIPPED
> Task :reroll-domain:kernel:jvmMainClasses UP-TO-DATE
> Task :reroll-domain:kernel:jvmJar UP-TO-DATE
> Task :reroll-adapters:input:ui-compose:copyNonXmlValueResourcesForCommonMain UP-TO-DATE
> Task :reroll-adapters:input:ui-compose:prepareComposeResourcesTaskForCommonMain UP-TO-DATE
> Task :reroll-fixtures:system-d6:compileKotlinJvm UP-TO-DATE
> Task :reroll-fixtures:system-d6:compileJvmMainJava NO-SOURCE
> Task :reroll-fixtures:system-d6:jvmMainClasses UP-TO-DATE
> Task :reroll-fixtures:system-d6:jvmJar UP-TO-DATE
> Task :reroll-adapters:input:ui-compose:generateResourceAccessorsForCommonMain UP-TO-DATE
> Task :reroll-adapters:input:ui-compose:convertXmlValueResourcesForJvmMain NO-SOURCE
> Task :reroll-adapters:input:ui-compose:copyNonXmlValueResourcesForJvmMain NO-SOURCE
> Task :reroll-adapters:input:ui-compose:prepareComposeResourcesTaskForJvmMain NO-SOURCE
> Task :reroll-adapters:input:ui-compose:generateResourceAccessorsForJvmMain NO-SOURCE
> Task :reroll-adapters:input:ui-compose:generateActualResourceCollectorsForJvmMain UP-TO-DATE
> Task :reroll-adapters:input:ui-compose:generateComposeResClass UP-TO-DATE
> Task :reroll-adapters:input:ui-compose:generateExpectResourceCollectorsForCommonMain UP-TO-DATE
> Task :reroll-domain:story:compileKotlinJvm UP-TO-DATE
> Task :reroll-domain:story:compileJvmMainJava NO-SOURCE
> Task :reroll-domain:story:jvmMainClasses UP-TO-DATE
> Task :reroll-domain:story:jvmJar UP-TO-DATE
> Task :reroll-adapters:input:ui-compose:checkJvmTestComposeLibrariesCompatibility
> Task :reroll-adapters:input:ui-compose:convertXmlValueResourcesForCommonTest NO-SOURCE
> Task :reroll-adapters:input:ui-compose:copyNonXmlValueResourcesForCommonTest NO-SOURCE
> Task :reroll-adapters:input:ui-compose:prepareComposeResourcesTaskForCommonTest NO-SOURCE
> Task :reroll-adapters:input:ui-compose:generateResourceAccessorsForCommonTest NO-SOURCE
> Task :reroll-adapters:input:ui-compose:convertXmlValueResourcesForJvmTest NO-SOURCE
> Task :reroll-adapters:input:ui-compose:copyNonXmlValueResourcesForJvmTest NO-SOURCE
> Task :reroll-adapters:input:ui-compose:prepareComposeResourcesTaskForJvmTest NO-SOURCE
> Task :reroll-adapters:input:ui-compose:generateResourceAccessorsForJvmTest NO-SOURCE
> Task :reroll-domain:run:compileKotlinJvm UP-TO-DATE
> Task :reroll-adapters:input:ui-compose:assembleJvmMainResources UP-TO-DATE
> Task :reroll-domain:run:compileJvmMainJava NO-SOURCE
> Task :reroll-domain:run:jvmMainClasses UP-TO-DATE
> Task :reroll-domain:run:jvmJar UP-TO-DATE
> Task :reroll-adapters:input:ui-compose:jvmProcessResources UP-TO-DATE
> Task :reroll-adapters:input:ui-compose:processJvmMainResources SKIPPED
> Task :reroll-adapters:input:ui-compose:assembleJvmTestResources UP-TO-DATE
> Task :reroll-adapters:input:ui-compose:jvmTestProcessResources UP-TO-DATE
> Task :reroll-adapters:input:ui-compose:processJvmTestResources SKIPPED
> Task :reroll-plugins:dnd:compileKotlinJvm UP-TO-DATE
> Task :reroll-plugins:dnd:compileJvmMainJava NO-SOURCE
> Task :reroll-plugins:dnd:jvmMainClasses UP-TO-DATE
> Task :reroll-plugins:dnd:jvmJar UP-TO-DATE
> Task :reroll-application:port:compileKotlinJvm UP-TO-DATE
> Task :reroll-application:port:compileJvmMainJava NO-SOURCE
> Task :reroll-application:port:jvmMainClasses UP-TO-DATE
> Task :reroll-application:port:jvmJar UP-TO-DATE
> Task :reroll-adapters:output:github-releases:compileKotlinJvm UP-TO-DATE
> Task :reroll-adapters:output:github-releases:compileJvmMainJava NO-SOURCE
> Task :reroll-adapters:output:github-releases:jvmMainClasses UP-TO-DATE
> Task :reroll-adapters:output:github-releases:jvmJar UP-TO-DATE
> Task :reroll-fixtures:test-kit:compileKotlinJvm UP-TO-DATE
> Task :reroll-fixtures:test-kit:compileJvmMainJava NO-SOURCE
> Task :reroll-fixtures:test-kit:jvmMainClasses UP-TO-DATE
> Task :reroll-adapters:output:save:compileKotlinJvm UP-TO-DATE
> Task :reroll-adapters:output:save:compileJvmMainJava NO-SOURCE
> Task :reroll-adapters:output:save:jvmMainClasses UP-TO-DATE
> Task :reroll-app:desktop:checkNotices
> Task :reroll-app:desktop:checkJvmMainComposeLibrariesCompatibility
> Task :reroll-app:desktop:kmpPartiallyResolvedDependenciesChecker
> Task :reroll-app:desktop:checkKotlinGradlePluginConfigurationErrors SKIPPED
> Task :reroll-app:desktop:convertXmlValueResourcesForCommonMain NO-SOURCE
> Task :reroll-app:desktop:copyNonXmlValueResourcesForCommonMain NO-SOURCE
> Task :reroll-app:desktop:prepareComposeResourcesTaskForCommonMain NO-SOURCE
> Task :reroll-app:desktop:generateResourceAccessorsForCommonMain SKIPPED
> Task :reroll-app:desktop:convertXmlValueResourcesForJvmMain NO-SOURCE
> Task :reroll-app:desktop:copyNonXmlValueResourcesForJvmMain NO-SOURCE
> Task :reroll-app:desktop:prepareComposeResourcesTaskForJvmMain NO-SOURCE
> Task :reroll-app:desktop:generateResourceAccessorsForJvmMain SKIPPED
> Task :reroll-app:desktop:generateActualResourceCollectorsForJvmMain SKIPPED
> Task :reroll-app:desktop:generateComposeResClass SKIPPED
> Task :reroll-app:desktop:generateExpectResourceCollectorsForCommonMain SKIPPED
> Task :reroll-adapters:output:dnd-view:compileKotlinJvm UP-TO-DATE
> Task :reroll-adapters:output:dnd-view:compileJvmMainJava NO-SOURCE
> Task :reroll-adapters:output:dnd-view:jvmMainClasses UP-TO-DATE
> Task :reroll-fixtures:test-kit:jvmJar UP-TO-DATE
> Task :reroll-adapters:output:save:jvmJar UP-TO-DATE
> Task :reroll-adapters:output:dnd-view:jvmJar UP-TO-DATE
> Task :reroll-app:desktop:checkJvmTestComposeLibrariesCompatibility
> Task :reroll-app:desktop:convertXmlValueResourcesForCommonTest NO-SOURCE
> Task :reroll-application:usecase:compileKotlinJvm UP-TO-DATE
> Task :reroll-application:usecase:compileJvmMainJava NO-SOURCE
> Task :reroll-application:usecase:jvmMainClasses UP-TO-DATE
> Task :reroll-application:usecase:jvmJar UP-TO-DATE
> Task :reroll-app:desktop:copyNonXmlValueResourcesForCommonTest NO-SOURCE
> Task :reroll-app:desktop:prepareComposeResourcesTaskForCommonTest NO-SOURCE
> Task :reroll-app:desktop:generateResourceAccessorsForCommonTest SKIPPED
> Task :reroll-app:desktop:convertXmlValueResourcesForJvmTest NO-SOURCE
> Task :reroll-app:desktop:copyNonXmlValueResourcesForJvmTest NO-SOURCE
> Task :reroll-app:desktop:prepareComposeResourcesTaskForJvmTest NO-SOURCE
> Task :reroll-app:desktop:generateResourceAccessorsForJvmTest SKIPPED
> Task :reroll-adapters:output:save-json:compileKotlinJvm UP-TO-DATE
> Task :reroll-adapters:output:save-json:compileJvmMainJava NO-SOURCE
> Task :reroll-adapters:output:save-json:jvmMainClasses UP-TO-DATE
> Task :reroll-adapters:output:save-json:jvmJar UP-TO-DATE
> Task :reroll-app:desktop:assembleJvmMainResources UP-TO-DATE
> Task :reroll-app:desktop:jvmProcessResources UP-TO-DATE
> Task :reroll-app:desktop:processJvmMainResources SKIPPED
> Task :reroll-app:desktop:assembleJvmTestResources UP-TO-DATE
> Task :reroll-adapters:output:content-yaml:compileKotlinJvm UP-TO-DATE
> Task :reroll-adapters:output:content-yaml:compileJvmMainJava NO-SOURCE
> Task :reroll-adapters:output:content-yaml:jvmMainClasses UP-TO-DATE
> Task :reroll-adapters:output:content-yaml:jvmJar UP-TO-DATE
> Task :reroll-app:desktop:jvmTestProcessResources UP-TO-DATE
> Task :reroll-app:desktop:processJvmTestResources SKIPPED
> Task :reroll-adapters:output:github-releases:compileTestKotlinJvm UP-TO-DATE
> Task :reroll-application:usecase:compileTestKotlinJvm UP-TO-DATE
> Task :reroll-adapters:output:github-releases:compileJvmTestJava NO-SOURCE
> Task :reroll-adapters:output:github-releases:jvmTestClasses UP-TO-DATE
> Task :reroll-application:usecase:compileJvmTestJava NO-SOURCE
> Task :reroll-application:usecase:jvmTestClasses UP-TO-DATE
> Task :reroll-adapters:output:save-json:compileTestKotlinJvm UP-TO-DATE
> Task :reroll-adapters:output:save-json:compileJvmTestJava NO-SOURCE
> Task :reroll-adapters:output:save-json:jvmTestClasses UP-TO-DATE
> Task :reroll-adapters:output:save-json:jvmTest UP-TO-DATE
> Task :reroll-adapters:output:github-releases:jvmTest UP-TO-DATE
> Task :reroll-app:desktop:packs UP-TO-DATE
> Task :reroll-application:usecase:jvmTest UP-TO-DATE
> Task :reroll-adapters:output:content-yaml:compileTestKotlinJvm UP-TO-DATE
> Task :reroll-adapters:output:content-yaml:compileJvmTestJava NO-SOURCE
> Task :reroll-adapters:output:content-yaml:jvmTestClasses UP-TO-DATE
> Task :reroll-app:desktop:checkRuntime UP-TO-DATE
> Task :reroll-app:desktop:createRuntimeImage UP-TO-DATE
> Task :reroll-app:desktop:prepareAppResources UP-TO-DATE
> Task :reroll-app:desktop:unpackDefaultComposeDesktopJvmApplicationResources UP-TO-DATE
> Task :reroll-adapters:output:content-yaml:jvmTest UP-TO-DATE
> Task :reroll-adapters:input:ui-compose:compileKotlinJvm UP-TO-DATE
> Task :reroll-adapters:input:ui-compose:compileJvmMainJava NO-SOURCE
> Task :reroll-adapters:input:ui-compose:jvmMainClasses UP-TO-DATE
> Task :reroll-adapters:output:dnd-files:compileKotlinJvm UP-TO-DATE
> Task :reroll-adapters:input:ui-compose:jvmJar UP-TO-DATE
> Task :reroll-adapters:output:dnd-files:compileJvmMainJava NO-SOURCE
> Task :reroll-adapters:output:dnd-files:jvmMainClasses UP-TO-DATE
> Task :reroll-adapters:output:dnd-files:jvmJar UP-TO-DATE
> Task :reroll-app:installed:compileKotlinJvm UP-TO-DATE
> Task :reroll-app:installed:compileJvmMainJava NO-SOURCE
> Task :reroll-app:installed:jvmMainClasses UP-TO-DATE
> Task :reroll-app:installed:jvmJar UP-TO-DATE
> Task :reroll-adapters:input:ui-compose:compileTestKotlinJvm UP-TO-DATE
> Task :reroll-adapters:input:ui-compose:compileJvmTestJava NO-SOURCE
> Task :reroll-adapters:input:ui-compose:jvmTestClasses UP-TO-DATE
> Task :reroll-app:desktop:compileKotlinJvm UP-TO-DATE
> Task :reroll-app:desktop:compileJvmMainJava NO-SOURCE
> Task :reroll-app:desktop:jvmMainClasses UP-TO-DATE
> Task :reroll-app:desktop:jvmJar UP-TO-DATE
> Task :reroll-app:desktop:compileTestKotlinJvm UP-TO-DATE
> Task :reroll-app:desktop:compileJvmTestJava NO-SOURCE
> Task :reroll-app:desktop:jvmTestClasses UP-TO-DATE
> Task :reroll-app:desktop:jvmTest UP-TO-DATE
> Task :reroll-adapters:input:ui-compose:jvmTest UP-TO-DATE
> Task :reroll-adapters:input:ui-compose:finalizeTestRoborazziJvm SKIPPED
> Task :reroll-app:desktop:createDistributableImpl UP-TO-DATE
> Task :reroll-app:desktop:createDistributable UP-TO-DATE

BUILD SUCCESSFUL in 25s
100 actionable tasks: 23 executed, 77 up-to-date
Consider enabling configuration cache to speed up this build: https://docs.gradle.org/9.9.4/userguide/configuration_cache_enabling.html
```

## Run 10

Command: `PATH="$HOME/.nvm/versions/node/v26.13.0/bin:$PATH" npm run typecheck && PATH="$HOME/.nvm/versions/node/v26.13.0/bin:$PATH" npm run lint && PATH="$HOME/.nvm/versions/node/v26.13.0/bin:$PATH" npm run format:check && PATH="$HOME/.nvm/versions/node/v26.13.0/bin:$PATH" npm run check-pack:fixtures && cd kotlin && ./gradlew :reroll-app:desktop:checkNotices :reroll-application:usecase:jvmTest :reroll-adapters:output:github-releases:jvmTest :reroll-adapters:output:save-json:jvmTest :reroll-adapters:output:content-yaml:jvmTest :reroll-adapters:input:ui-compose:jvmTest :reroll-app:desktop:jvmTest :reroll-app:desktop:createDistributable`

End of the output:

```
lyResolvedDependenciesChecker
> Task :reroll-domain:run:checkKotlinGradlePluginConfigurationErrors SKIPPED
> Task :reroll-adapters:output:github-releases:kmpPartiallyResolvedDependenciesChecker
> Task :reroll-adapters:output:content-yaml:kmpPartiallyResolvedDependenciesChecker
> Task :reroll-application:usecase:kmpPartiallyResolvedDependenciesChecker
> Task :reroll-application:port:kmpPartiallyResolvedDependenciesChecker
> Task :reroll-fixtures:system-d6:kmpPartiallyResolvedDependenciesChecker
> Task :reroll-domain:story:kmpPartiallyResolvedDependenciesChecker
> Task :reroll-adapters:output:save:kmpPartiallyResolvedDependenciesChecker
> Task :reroll-adapters:output:save-json:kmpPartiallyResolvedDependenciesChecker
> Task :reroll-fixtures:test-kit:kmpPartiallyResolvedDependenciesChecker
> Task :reroll-domain:kernel:checkKotlinGradlePluginConfigurationErrors SKIPPED
> Task :reroll-application:usecase:checkKotlinGradlePluginConfigurationErrors SKIPPED
> Task :reroll-adapters:output:github-releases:checkKotlinGradlePluginConfigurationErrors SKIPPED
> Task :reroll-application:port:checkKotlinGradlePluginConfigurationErrors SKIPPED
> Task :reroll-adapters:output:save:checkKotlinGradlePluginConfigurationErrors SKIPPED
> Task :reroll-fixtures:system-d6:checkKotlinGradlePluginConfigurationErrors SKIPPED
> Task :reroll-domain:story:checkKotlinGradlePluginConfigurationErrors SKIPPED
> Task :reroll-fixtures:test-kit:checkKotlinGradlePluginConfigurationErrors SKIPPED
> Task :reroll-adapters:output:content-yaml:checkKotlinGradlePluginConfigurationErrors SKIPPED
> Task :reroll-adapters:output:save-json:checkKotlinGradlePluginConfigurationErrors SKIPPED
> Task :reroll-domain:run:jvmProcessResources NO-SOURCE
> Task :reroll-application:port:jvmProcessResources NO-SOURCE
> Task :reroll-adapters:output:content-yaml:jvmProcessResources NO-SOURCE
> Task :reroll-fixtures:test-kit:jvmProcessResources NO-SOURCE
> Task :reroll-adapters:output:github-releases:jvmProcessResources NO-SOURCE
> Task :reroll-adapters:output:github-releases:processJvmMainResources SKIPPED
> Task :reroll-fixtures:test-kit:processJvmMainResources SKIPPED
> Task :reroll-adapters:output:save:jvmProcessResources NO-SOURCE
> Task :reroll-fixtures:system-d6:jvmProcessResources NO-SOURCE
> Task :reroll-adapters:output:save-json:jvmProcessResources NO-SOURCE
> Task :reroll-domain:run:processJvmMainResources SKIPPED
> Task :reroll-application:usecase:jvmProcessResources NO-SOURCE
> Task :reroll-domain:story:jvmProcessResources NO-SOURCE
> Task :reroll-application:port:processJvmMainResources SKIPPED
> Task :reroll-adapters:output:content-yaml:processJvmMainResources SKIPPED
> Task :reroll-adapters:output:save:processJvmMainResources SKIPPED
> Task :reroll-adapters:output:save-json:processJvmMainResources SKIPPED
> Task :reroll-adapters:output:github-releases:jvmTestProcessResources NO-SOURCE
> Task :reroll-adapters:output:github-releases:processJvmTestResources SKIPPED
> Task :reroll-app:installed:kmpPartiallyResolvedDependenciesChecker
> Task :reroll-fixtures:system-d6:processJvmMainResources SKIPPED
> Task :reroll-app:installed:checkKotlinGradlePluginConfigurationErrors SKIPPED
> Task :reroll-application:usecase:processJvmMainResources SKIPPED
> Task :reroll-plugins:dnd:kmpPartiallyResolvedDependenciesChecker
> Task :reroll-plugins:dnd:checkKotlinGradlePluginConfigurationErrors SKIPPED
> Task :reroll-adapters:output:dnd-view:kmpPartiallyResolvedDependenciesChecker
> Task :reroll-adapters:output:dnd-view:checkKotlinGradlePluginConfigurationErrors SKIPPED
> Task :reroll-adapters:output:dnd-files:kmpPartiallyResolvedDependenciesChecker
> Task :reroll-domain:story:processJvmMainResources SKIPPED
> Task :reroll-adapters:output:dnd-files:checkKotlinGradlePluginConfigurationErrors SKIPPED
> Task :reroll-adapters:output:content-yaml:jvmTestProcessResources NO-SOURCE
> Task :reroll-adapters:output:dnd-view:jvmProcessResources NO-SOURCE
> Task :reroll-app:installed:jvmProcessResources NO-SOURCE
> Task :reroll-application:usecase:jvmTestProcessResources NO-SOURCE
> Task :reroll-adapters:output:content-yaml:processJvmTestResources SKIPPED
> Task :reroll-adapters:output:dnd-view:processJvmMainResources SKIPPED
> Task :reroll-plugins:dnd:jvmProcessResources NO-SOURCE
> Task :reroll-application:usecase:processJvmTestResources SKIPPED
> Task :reroll-app:installed:processJvmMainResources SKIPPED
> Task :reroll-plugins:dnd:processJvmMainResources SKIPPED
> Task :reroll-adapters:output:dnd-files:jvmProcessResources NO-SOURCE
> Task :reroll-adapters:output:dnd-files:processJvmMainResources SKIPPED
> Task :reroll-adapters:output:save-json:jvmTestProcessResources NO-SOURCE
> Task :reroll-adapters:output:save-json:processJvmTestResources SKIPPED
> Task :third-party:concentus:compileJava UP-TO-DATE
> Task :third-party:concentus:processResources NO-SOURCE
> Task :third-party:concentus:classes UP-TO-DATE
> Task :third-party:concentus:jar UP-TO-DATE
> Task :reroll-domain:kernel:compileKotlinJvm UP-TO-DATE
> Task :reroll-domain:kernel:compileJvmMainJava NO-SOURCE
> Task :reroll-domain:kernel:jvmProcessResources NO-SOURCE
> Task :reroll-domain:kernel:processJvmMainResources SKIPPED
> Task :reroll-domain:kernel:jvmMainClasses UP-TO-DATE
> Task :reroll-domain:kernel:jvmJar UP-TO-DATE
> Task :reroll-adapters:input:ui-compose:checkJvmMainComposeLibrariesCompatibility
> Task :reroll-adapters:input:ui-compose:kmpPartiallyResolvedDependenciesChecker
> Task :reroll-adapters:input:ui-compose:checkKotlinGradlePluginConfigurationErrors SKIPPED
> Task :reroll-adapters:input:ui-compose:convertXmlValueResourcesForCommonMain NO-SOURCE
> Task :reroll-adapters:input:ui-compose:copyNonXmlValueResourcesForCommonMain UP-TO-DATE
> Task :reroll-adapters:input:ui-compose:prepareComposeResourcesTaskForCommonMain UP-TO-DATE
> Task :reroll-adapters:input:ui-compose:generateResourceAccessorsForCommonMain UP-TO-DATE
> Task :reroll-adapters:input:ui-compose:convertXmlValueResourcesForJvmMain NO-SOURCE
> Task :reroll-adapters:input:ui-compose:copyNonXmlValueResourcesForJvmMain NO-SOURCE
> Task :reroll-adapters:input:ui-compose:prepareComposeResourcesTaskForJvmMain NO-SOURCE
> Task :reroll-adapters:input:ui-compose:generateResourceAccessorsForJvmMain NO-SOURCE
> Task :reroll-fixtures:system-d6:compileKotlinJvm UP-TO-DATE
> Task :reroll-fixtures:system-d6:compileJvmMainJava NO-SOURCE
> Task :reroll-fixtures:system-d6:jvmMainClasses UP-TO-DATE
> Task :reroll-fixtures:system-d6:jvmJar UP-TO-DATE
> Task :reroll-adapters:input:ui-compose:generateActualResourceCollectorsForJvmMain UP-TO-DATE
> Task :reroll-adapters:input:ui-compose:generateComposeResClass UP-TO-DATE
> Task :reroll-adapters:input:ui-compose:generateExpectResourceCollectorsForCommonMain UP-TO-DATE
> Task :reroll-domain:story:compileKotlinJvm UP-TO-DATE
> Task :reroll-domain:story:compileJvmMainJava NO-SOURCE
> Task :reroll-domain:story:jvmMainClasses UP-TO-DATE
> Task :reroll-domain:story:jvmJar UP-TO-DATE
> Task :reroll-adapters:input:ui-compose:checkJvmTestComposeLibrariesCompatibility
> Task :reroll-adapters:input:ui-compose:convertXmlValueResourcesForCommonTest NO-SOURCE
> Task :reroll-adapters:input:ui-compose:copyNonXmlValueResourcesForCommonTest NO-SOURCE
> Task :reroll-adapters:input:ui-compose:prepareComposeResourcesTaskForCommonTest NO-SOURCE
> Task :reroll-adapters:input:ui-compose:generateResourceAccessorsForCommonTest NO-SOURCE
> Task :reroll-adapters:input:ui-compose:convertXmlValueResourcesForJvmTest NO-SOURCE
> Task :reroll-adapters:input:ui-compose:copyNonXmlValueResourcesForJvmTest NO-SOURCE
> Task :reroll-adapters:input:ui-compose:prepareComposeResourcesTaskForJvmTest NO-SOURCE
> Task :reroll-adapters:input:ui-compose:generateResourceAccessorsForJvmTest NO-SOURCE
> Task :reroll-domain:run:compileKotlinJvm UP-TO-DATE
> Task :reroll-domain:run:compileJvmMainJava NO-SOURCE
> Task :reroll-domain:run:jvmMainClasses UP-TO-DATE
> Task :reroll-adapters:input:ui-compose:assembleJvmMainResources UP-TO-DATE
> Task :reroll-domain:run:jvmJar UP-TO-DATE
> Task :reroll-adapters:input:ui-compose:jvmProcessResources UP-TO-DATE
> Task :reroll-adapters:input:ui-compose:processJvmMainResources SKIPPED
> Task :reroll-adapters:input:ui-compose:assembleJvmTestResources UP-TO-DATE
> Task :reroll-adapters:input:ui-compose:jvmTestProcessResources UP-TO-DATE
> Task :reroll-adapters:input:ui-compose:processJvmTestResources SKIPPED
> Task :reroll-app:desktop:checkNotices
> Task :reroll-app:desktop:checkJvmMainComposeLibrariesCompatibility
> Task :reroll-app:desktop:kmpPartiallyResolvedDependenciesChecker
> Task :reroll-app:desktop:checkKotlinGradlePluginConfigurationErrors SKIPPED
> Task :reroll-plugins:dnd:compileKotlinJvm UP-TO-DATE
> Task :reroll-app:desktop:convertXmlValueResourcesForCommonMain NO-SOURCE
> Task :reroll-app:desktop:copyNonXmlValueResourcesForCommonMain NO-SOURCE
> Task :reroll-plugins:dnd:compileJvmMainJava NO-SOURCE
> Task :reroll-app:desktop:prepareComposeResourcesTaskForCommonMain NO-SOURCE
> Task :reroll-plugins:dnd:jvmMainClasses UP-TO-DATE
> Task :reroll-app:desktop:generateResourceAccessorsForCommonMain SKIPPED
> Task :reroll-app:desktop:convertXmlValueResourcesForJvmMain NO-SOURCE
> Task :reroll-app:desktop:copyNonXmlValueResourcesForJvmMain NO-SOURCE
> Task :reroll-application:port:compileKotlinJvm UP-TO-DATE
> Task :reroll-app:desktop:prepareComposeResourcesTaskForJvmMain NO-SOURCE
> Task :reroll-plugins:dnd:jvmJar UP-TO-DATE
> Task :reroll-app:desktop:generateResourceAccessorsForJvmMain SKIPPED
> Task :reroll-app:desktop:generateActualResourceCollectorsForJvmMain SKIPPED
> Task :reroll-application:port:compileJvmMainJava NO-SOURCE
> Task :reroll-app:desktop:generateComposeResClass SKIPPED
> Task :reroll-application:port:jvmMainClasses UP-TO-DATE
> Task :reroll-app:desktop:generateExpectResourceCollectorsForCommonMain SKIPPED
> Task :reroll-application:port:jvmJar UP-TO-DATE
> Task :reroll-app:desktop:checkJvmTestComposeLibrariesCompatibility
> Task :reroll-app:desktop:convertXmlValueResourcesForCommonTest NO-SOURCE
> Task :reroll-app:desktop:copyNonXmlValueResourcesForCommonTest NO-SOURCE
> Task :reroll-app:desktop:prepareComposeResourcesTaskForCommonTest NO-SOURCE
> Task :reroll-app:desktop:generateResourceAccessorsForCommonTest SKIPPED
> Task :reroll-app:desktop:convertXmlValueResourcesForJvmTest NO-SOURCE
> Task :reroll-app:desktop:copyNonXmlValueResourcesForJvmTest NO-SOURCE
> Task :reroll-app:desktop:prepareComposeResourcesTaskForJvmTest NO-SOURCE
> Task :reroll-app:desktop:generateResourceAccessorsForJvmTest SKIPPED
> Task :reroll-adapters:output:github-releases:compileKotlinJvm UP-TO-DATE
> Task :reroll-adapters:output:github-releases:compileJvmMainJava NO-SOURCE
> Task :reroll-adapters:output:github-releases:jvmMainClasses UP-TO-DATE
> Task :reroll-adapters:output:save:compileKotlinJvm UP-TO-DATE
> Task :reroll-adapters:output:github-releases:jvmJar UP-TO-DATE
> Task :reroll-adapters:output:save:compileJvmMainJava NO-SOURCE
> Task :reroll-adapters:output:save:jvmMainClasses UP-TO-DATE
> Task :reroll-fixtures:test-kit:compileKotlinJvm UP-TO-DATE
> Task :reroll-adapters:output:save:jvmJar UP-TO-DATE
> Task :reroll-fixtures:test-kit:compileJvmMainJava NO-SOURCE
> Task :reroll-fixtures:test-kit:jvmMainClasses UP-TO-DATE
> Task :reroll-adapters:output:dnd-view:compileKotlinJvm UP-TO-DATE
> Task :reroll-adapters:output:dnd-view:compileJvmMainJava NO-SOURCE
> Task :reroll-adapters:output:dnd-view:jvmMainClasses UP-TO-DATE
> Task :reroll-fixtures:test-kit:jvmJar UP-TO-DATE
> Task :reroll-application:usecase:compileKotlinJvm UP-TO-DATE
> Task :reroll-application:usecase:compileJvmMainJava NO-SOURCE
> Task :reroll-application:usecase:jvmMainClasses UP-TO-DATE
> Task :reroll-adapters:output:dnd-view:jvmJar UP-TO-DATE
> Task :reroll-application:usecase:jvmJar UP-TO-DATE
> Task :reroll-app:desktop:assembleJvmMainResources UP-TO-DATE
> Task :reroll-app:desktop:jvmProcessResources UP-TO-DATE
> Task :reroll-adapters:output:save-json:compileKotlinJvm UP-TO-DATE
> Task :reroll-app:desktop:processJvmMainResources SKIPPED
> Task :reroll-app:desktop:assembleJvmTestResources UP-TO-DATE
> Task :reroll-adapters:output:save-json:compileJvmMainJava NO-SOURCE
> Task :reroll-adapters:output:save-json:jvmMainClasses UP-TO-DATE
> Task :reroll-adapters:output:save-json:jvmJar UP-TO-DATE
> Task :reroll-adapters:output:content-yaml:compileKotlinJvm UP-TO-DATE
> Task :reroll-app:desktop:jvmTestProcessResources UP-TO-DATE
> Task :reroll-app:desktop:processJvmTestResources SKIPPED
> Task :reroll-adapters:output:content-yaml:compileJvmMainJava NO-SOURCE
> Task :reroll-adapters:output:content-yaml:jvmMainClasses UP-TO-DATE
> Task :reroll-adapters:output:content-yaml:jvmJar UP-TO-DATE
> Task :reroll-adapters:output:save-json:compileTestKotlinJvm UP-TO-DATE
> Task :reroll-application:usecase:compileTestKotlinJvm UP-TO-DATE
> Task :reroll-adapters:output:save-json:compileJvmTestJava NO-SOURCE
> Task :reroll-adapters:output:save-json:jvmTestClasses UP-TO-DATE
> Task :reroll-application:usecase:compileJvmTestJava NO-SOURCE
> Task :reroll-application:usecase:jvmTestClasses UP-TO-DATE
> Task :reroll-adapters:output:github-releases:compileTestKotlinJvm UP-TO-DATE
> Task :reroll-adapters:output:github-releases:compileJvmTestJava NO-SOURCE
> Task :reroll-adapters:output:github-releases:jvmTestClasses UP-TO-DATE
> Task :reroll-app:desktop:packs UP-TO-DATE
> Task :reroll-adapters:output:save-json:jvmTest UP-TO-DATE
> Task :reroll-adapters:output:github-releases:jvmTest UP-TO-DATE
> Task :reroll-application:usecase:jvmTest UP-TO-DATE
> Task :reroll-adapters:output:content-yaml:compileTestKotlinJvm UP-TO-DATE
> Task :reroll-adapters:output:content-yaml:compileJvmTestJava NO-SOURCE
> Task :reroll-adapters:output:content-yaml:jvmTestClasses UP-TO-DATE
> Task :reroll-adapters:input:ui-compose:compileKotlinJvm UP-TO-DATE
> Task :reroll-adapters:input:ui-compose:compileJvmMainJava NO-SOURCE
> Task :reroll-adapters:input:ui-compose:jvmMainClasses UP-TO-DATE
> Task :reroll-app:desktop:checkRuntime UP-TO-DATE
> Task :reroll-adapters:input:ui-compose:jvmJar UP-TO-DATE
> Task :reroll-app:desktop:createRuntimeImage UP-TO-DATE
> Task :reroll-adapters:output:dnd-files:compileKotlinJvm UP-TO-DATE
> Task :reroll-app:desktop:prepareAppResources UP-TO-DATE
> Task :reroll-adapters:output:dnd-files:compileJvmMainJava NO-SOURCE
> Task :reroll-adapters:output:dnd-files:jvmMainClasses UP-TO-DATE
> Task :reroll-app:desktop:unpackDefaultComposeDesktopJvmApplicationResources UP-TO-DATE
> Task :reroll-adapters:output:dnd-files:jvmJar UP-TO-DATE
> Task :reroll-adapters:output:content-yaml:jvmTest UP-TO-DATE
> Task :reroll-app:installed:compileKotlinJvm UP-TO-DATE
> Task :reroll-app:installed:compileJvmMainJava NO-SOURCE
> Task :reroll-app:installed:jvmMainClasses UP-TO-DATE
> Task :reroll-app:installed:jvmJar UP-TO-DATE
> Task :reroll-app:desktop:compileKotlinJvm UP-TO-DATE
> Task :reroll-app:desktop:compileJvmMainJava NO-SOURCE
> Task :reroll-adapters:input:ui-compose:compileTestKotlinJvm UP-TO-DATE
> Task :reroll-app:desktop:jvmMainClasses UP-TO-DATE
> Task :reroll-adapters:input:ui-compose:compileJvmTestJava NO-SOURCE
> Task :reroll-adapters:input:ui-compose:jvmTestClasses UP-TO-DATE
> Task :reroll-app:desktop:jvmJar UP-TO-DATE
> Task :reroll-app:desktop:compileTestKotlinJvm UP-TO-DATE
> Task :reroll-app:desktop:compileJvmTestJava NO-SOURCE
> Task :reroll-app:desktop:jvmTestClasses UP-TO-DATE
> Task :reroll-app:desktop:jvmTest UP-TO-DATE
> Task :reroll-adapters:input:ui-compose:jvmTest UP-TO-DATE
> Task :reroll-app:desktop:createDistributableImpl UP-TO-DATE
> Task :reroll-app:desktop:createDistributable UP-TO-DATE
> Task :reroll-adapters:input:ui-compose:finalizeTestRoborazziJvm SKIPPED

BUILD SUCCESSFUL in 11s
100 actionable tasks: 23 executed, 77 up-to-date
Consider enabling configuration cache to speed up this build: https://docs.gradle.org/9.9.4/userguide/configuration_cache_enabling.html
```

## Run 11

Command: `PATH="$HOME/.nvm/versions/node/v26.13.0/bin:$PATH" npm run typecheck && PATH="$HOME/.nvm/versions/node/v26.13.0/bin:$PATH" npm run lint && PATH="$HOME/.nvm/versions/node/v26.13.0/bin:$PATH" npm run format:check && PATH="$HOME/.nvm/versions/node/v26.13.0/bin:$PATH" npm run check-pack:fixtures && cd kotlin && ./gradlew :reroll-app:desktop:checkNotices :reroll-application:usecase:jvmTest :reroll-adapters:output:github-releases:jvmTest :reroll-adapters:output:save-json:jvmTest :reroll-adapters:output:content-yaml:jvmTest :reroll-adapters:input:ui-compose:jvmTest :reroll-app:desktop:jvmTest :reroll-app:desktop:createDistributable`

End of the output:

```
PartiallyResolvedDependenciesChecker
> Task :reroll-domain:kernel:checkKotlinGradlePluginConfigurationErrors SKIPPED
> Task :reroll-adapters:output:save:kmpPartiallyResolvedDependenciesChecker
> Task :reroll-adapters:output:save:checkKotlinGradlePluginConfigurationErrors SKIPPED
> Task :reroll-application:port:kmpPartiallyResolvedDependenciesChecker
> Task :reroll-adapters:output:save-json:kmpPartiallyResolvedDependenciesChecker
> Task :reroll-fixtures:test-kit:checkKotlinGradlePluginConfigurationErrors SKIPPED
> Task :reroll-domain:run:kmpPartiallyResolvedDependenciesChecker
> Task :reroll-application:port:checkKotlinGradlePluginConfigurationErrors SKIPPED
> Task :reroll-fixtures:system-d6:kmpPartiallyResolvedDependenciesChecker
> Task :reroll-domain:run:checkKotlinGradlePluginConfigurationErrors SKIPPED
> Task :reroll-fixtures:system-d6:checkKotlinGradlePluginConfigurationErrors SKIPPED
> Task :reroll-application:usecase:kmpPartiallyResolvedDependenciesChecker
> Task :reroll-application:usecase:checkKotlinGradlePluginConfigurationErrors SKIPPED
> Task :reroll-adapters:output:content-yaml:kmpPartiallyResolvedDependenciesChecker
> Task :reroll-domain:story:kmpPartiallyResolvedDependenciesChecker
> Task :reroll-adapters:output:github-releases:kmpPartiallyResolvedDependenciesChecker
> Task :reroll-adapters:output:content-yaml:checkKotlinGradlePluginConfigurationErrors SKIPPED
> Task :reroll-adapters:output:save-json:checkKotlinGradlePluginConfigurationErrors SKIPPED
> Task :reroll-domain:story:checkKotlinGradlePluginConfigurationErrors SKIPPED
> Task :reroll-adapters:output:github-releases:checkKotlinGradlePluginConfigurationErrors SKIPPED
> Task :reroll-domain:run:jvmProcessResources NO-SOURCE
> Task :reroll-application:usecase:jvmProcessResources NO-SOURCE
> Task :reroll-fixtures:system-d6:jvmProcessResources NO-SOURCE
> Task :reroll-adapters:output:save:jvmProcessResources NO-SOURCE
> Task :reroll-adapters:output:content-yaml:jvmProcessResources NO-SOURCE
> Task :reroll-adapters:output:github-releases:jvmProcessResources NO-SOURCE
> Task :reroll-application:usecase:processJvmMainResources SKIPPED
> Task :reroll-application:port:jvmProcessResources NO-SOURCE
> Task :reroll-fixtures:test-kit:jvmProcessResources NO-SOURCE
> Task :reroll-domain:run:processJvmMainResources SKIPPED
> Task :reroll-domain:story:jvmProcessResources NO-SOURCE
> Task :reroll-fixtures:system-d6:processJvmMainResources SKIPPED
> Task :reroll-adapters:output:save-json:jvmProcessResources NO-SOURCE
> Task :reroll-adapters:output:save:processJvmMainResources SKIPPED
> Task :reroll-adapters:output:content-yaml:processJvmMainResources SKIPPED
> Task :reroll-adapters:output:github-releases:processJvmMainResources SKIPPED
> Task :reroll-fixtures:test-kit:processJvmMainResources SKIPPED
> Task :reroll-domain:story:processJvmMainResources SKIPPED
> Task :reroll-application:port:processJvmMainResources SKIPPED
> Task :reroll-application:usecase:jvmTestProcessResources NO-SOURCE
> Task :reroll-adapters:output:content-yaml:jvmTestProcessResources NO-SOURCE
> Task :reroll-adapters:output:content-yaml:processJvmTestResources SKIPPED
> Task :reroll-app:installed:kmpPartiallyResolvedDependenciesChecker
> Task :reroll-adapters:output:save-json:processJvmMainResources SKIPPED
> Task :reroll-plugins:dnd:kmpPartiallyResolvedDependenciesChecker
> Task :reroll-adapters:output:github-releases:jvmTestProcessResources NO-SOURCE
> Task :reroll-adapters:output:save-json:jvmTestProcessResources NO-SOURCE
> Task :reroll-app:installed:checkKotlinGradlePluginConfigurationErrors SKIPPED
> Task :reroll-application:usecase:processJvmTestResources SKIPPED
> Task :reroll-adapters:output:dnd-files:kmpPartiallyResolvedDependenciesChecker
> Task :reroll-plugins:dnd:checkKotlinGradlePluginConfigurationErrors SKIPPED
> Task :reroll-adapters:output:save-json:processJvmTestResources SKIPPED
> Task :reroll-adapters:output:dnd-view:kmpPartiallyResolvedDependenciesChecker
> Task :reroll-adapters:output:github-releases:processJvmTestResources SKIPPED
> Task :reroll-adapters:output:dnd-view:checkKotlinGradlePluginConfigurationErrors SKIPPED
> Task :reroll-adapters:output:dnd-files:checkKotlinGradlePluginConfigurationErrors SKIPPED
> Task :reroll-plugins:dnd:jvmProcessResources NO-SOURCE
> Task :reroll-app:installed:jvmProcessResources NO-SOURCE
> Task :reroll-adapters:output:dnd-files:jvmProcessResources NO-SOURCE
> Task :reroll-app:installed:processJvmMainResources SKIPPED
> Task :reroll-plugins:dnd:processJvmMainResources SKIPPED
> Task :reroll-adapters:output:dnd-files:processJvmMainResources SKIPPED
> Task :reroll-adapters:output:dnd-view:jvmProcessResources NO-SOURCE
> Task :reroll-adapters:output:dnd-view:processJvmMainResources SKIPPED
> Task :third-party:concentus:compileJava UP-TO-DATE
> Task :third-party:concentus:processResources NO-SOURCE
> Task :third-party:concentus:classes UP-TO-DATE
> Task :third-party:concentus:jar UP-TO-DATE
> Task :reroll-domain:kernel:compileKotlinJvm UP-TO-DATE
> Task :reroll-domain:kernel:compileJvmMainJava NO-SOURCE
> Task :reroll-domain:kernel:jvmProcessResources NO-SOURCE
> Task :reroll-domain:kernel:processJvmMainResources SKIPPED
> Task :reroll-domain:kernel:jvmMainClasses UP-TO-DATE
> Task :reroll-domain:kernel:jvmJar UP-TO-DATE
> Task :reroll-adapters:input:ui-compose:checkJvmMainComposeLibrariesCompatibility
> Task :reroll-adapters:input:ui-compose:kmpPartiallyResolvedDependenciesChecker
> Task :reroll-adapters:input:ui-compose:checkKotlinGradlePluginConfigurationErrors SKIPPED
> Task :reroll-adapters:input:ui-compose:convertXmlValueResourcesForCommonMain NO-SOURCE
> Task :reroll-fixtures:system-d6:compileKotlinJvm UP-TO-DATE
> Task :reroll-fixtures:system-d6:compileJvmMainJava NO-SOURCE
> Task :reroll-fixtures:system-d6:jvmMainClasses UP-TO-DATE
> Task :reroll-fixtures:system-d6:jvmJar UP-TO-DATE
> Task :reroll-adapters:input:ui-compose:copyNonXmlValueResourcesForCommonMain UP-TO-DATE
> Task :reroll-domain:story:compileKotlinJvm UP-TO-DATE
> Task :reroll-domain:story:compileJvmMainJava NO-SOURCE
> Task :reroll-domain:story:jvmMainClasses UP-TO-DATE
> Task :reroll-domain:story:jvmJar UP-TO-DATE
> Task :reroll-adapters:input:ui-compose:prepareComposeResourcesTaskForCommonMain UP-TO-DATE
> Task :reroll-adapters:input:ui-compose:generateResourceAccessorsForCommonMain UP-TO-DATE
> Task :reroll-adapters:input:ui-compose:convertXmlValueResourcesForJvmMain NO-SOURCE
> Task :reroll-adapters:input:ui-compose:copyNonXmlValueResourcesForJvmMain NO-SOURCE
> Task :reroll-adapters:input:ui-compose:prepareComposeResourcesTaskForJvmMain NO-SOURCE
> Task :reroll-adapters:input:ui-compose:generateResourceAccessorsForJvmMain NO-SOURCE
> Task :reroll-adapters:input:ui-compose:generateActualResourceCollectorsForJvmMain UP-TO-DATE
> Task :reroll-adapters:input:ui-compose:generateComposeResClass UP-TO-DATE
> Task :reroll-adapters:input:ui-compose:generateExpectResourceCollectorsForCommonMain UP-TO-DATE
> Task :reroll-domain:run:compileKotlinJvm UP-TO-DATE
> Task :reroll-domain:run:compileJvmMainJava NO-SOURCE
> Task :reroll-domain:run:jvmMainClasses UP-TO-DATE
> Task :reroll-domain:run:jvmJar UP-TO-DATE
> Task :reroll-application:port:compileKotlinJvm UP-TO-DATE
> Task :reroll-plugins:dnd:compileKotlinJvm UP-TO-DATE
> Task :reroll-application:port:compileJvmMainJava NO-SOURCE
> Task :reroll-application:port:jvmMainClasses UP-TO-DATE
> Task :reroll-plugins:dnd:compileJvmMainJava NO-SOURCE
> Task :reroll-plugins:dnd:jvmMainClasses UP-TO-DATE
> Task :reroll-application:port:jvmJar UP-TO-DATE
> Task :reroll-plugins:dnd:jvmJar UP-TO-DATE
> Task :reroll-adapters:output:github-releases:compileKotlinJvm UP-TO-DATE
> Task :reroll-adapters:output:github-releases:compileJvmMainJava NO-SOURCE
> Task :reroll-adapters:output:github-releases:jvmMainClasses UP-TO-DATE
> Task :reroll-application:usecase:compileKotlinJvm UP-TO-DATE
> Task :reroll-fixtures:test-kit:compileKotlinJvm UP-TO-DATE
> Task :reroll-application:usecase:compileJvmMainJava NO-SOURCE
> Task :reroll-adapters:output:github-releases:jvmJar UP-TO-DATE
> Task :reroll-application:usecase:jvmMainClasses UP-TO-DATE
> Task :reroll-adapters:output:save:compileKotlinJvm UP-TO-DATE
> Task :reroll-application:usecase:jvmJar UP-TO-DATE
> Task :reroll-adapters:output:save:compileJvmMainJava NO-SOURCE
> Task :reroll-adapters:output:save:jvmMainClasses UP-TO-DATE
> Task :reroll-fixtures:test-kit:compileJvmMainJava NO-SOURCE
> Task :reroll-fixtures:test-kit:jvmMainClasses UP-TO-DATE
> Task :reroll-adapters:output:save:jvmJar UP-TO-DATE
> Task :reroll-fixtures:test-kit:jvmJar UP-TO-DATE
> Task :reroll-adapters:input:ui-compose:checkJvmTestComposeLibrariesCompatibility
> Task :reroll-adapters:output:github-releases:compileTestKotlinJvm UP-TO-DATE
> Task :reroll-adapters:output:github-releases:compileJvmTestJava NO-SOURCE
> Task :reroll-adapters:output:github-releases:jvmTestClasses UP-TO-DATE
> Task :reroll-adapters:output:save-json:compileKotlinJvm UP-TO-DATE
> Task :reroll-adapters:output:save-json:compileJvmMainJava NO-SOURCE
> Task :reroll-adapters:output:save-json:jvmMainClasses UP-TO-DATE
> Task :reroll-adapters:output:content-yaml:compileKotlinJvm UP-TO-DATE
> Task :reroll-adapters:output:save-json:jvmJar UP-TO-DATE
> Task :reroll-adapters:output:content-yaml:compileJvmMainJava NO-SOURCE
> Task :reroll-adapters:output:content-yaml:jvmMainClasses UP-TO-DATE
> Task :reroll-adapters:output:content-yaml:jvmJar UP-TO-DATE
> Task :reroll-adapters:output:github-releases:jvmTest UP-TO-DATE
> Task :reroll-adapters:output:dnd-view:compileKotlinJvm UP-TO-DATE
> Task :reroll-adapters:output:dnd-view:compileJvmMainJava NO-SOURCE
> Task :reroll-adapters:output:dnd-view:jvmMainClasses UP-TO-DATE
> Task :reroll-adapters:output:dnd-view:jvmJar UP-TO-DATE
> Task :reroll-app:desktop:checkNotices
> Task :reroll-app:desktop:checkJvmMainComposeLibrariesCompatibility
> Task :reroll-app:desktop:kmpPartiallyResolvedDependenciesChecker
> Task :reroll-app:desktop:checkKotlinGradlePluginConfigurationErrors SKIPPED
> Task :reroll-application:usecase:compileTestKotlinJvm UP-TO-DATE
> Task :reroll-app:desktop:convertXmlValueResourcesForCommonMain NO-SOURCE
> Task :reroll-adapters:output:save-json:compileTestKotlinJvm UP-TO-DATE
> Task :reroll-app:desktop:copyNonXmlValueResourcesForCommonMain NO-SOURCE
> Task :reroll-application:usecase:compileJvmTestJava NO-SOURCE
> Task :reroll-application:usecase:jvmTestClasses UP-TO-DATE
> Task :reroll-app:desktop:prepareComposeResourcesTaskForCommonMain NO-SOURCE
> Task :reroll-app:desktop:generateResourceAccessorsForCommonMain SKIPPED
> Task :reroll-adapters:output:save-json:compileJvmTestJava NO-SOURCE
> Task :reroll-adapters:output:save-json:jvmTestClasses UP-TO-DATE
> Task :reroll-app:desktop:convertXmlValueResourcesForJvmMain NO-SOURCE
> Task :reroll-app:desktop:copyNonXmlValueResourcesForJvmMain NO-SOURCE
> Task :reroll-app:desktop:prepareComposeResourcesTaskForJvmMain NO-SOURCE
> Task :reroll-app:desktop:generateResourceAccessorsForJvmMain SKIPPED
> Task :reroll-app:desktop:generateActualResourceCollectorsForJvmMain SKIPPED
> Task :reroll-app:desktop:generateComposeResClass SKIPPED
> Task :reroll-app:desktop:generateExpectResourceCollectorsForCommonMain SKIPPED
> Task :reroll-app:desktop:checkJvmTestComposeLibrariesCompatibility
> Task :reroll-app:desktop:convertXmlValueResourcesForCommonTest NO-SOURCE
> Task :reroll-app:desktop:copyNonXmlValueResourcesForCommonTest NO-SOURCE
> Task :reroll-app:desktop:prepareComposeResourcesTaskForCommonTest NO-SOURCE
> Task :reroll-adapters:output:content-yaml:compileTestKotlinJvm UP-TO-DATE
> Task :reroll-app:desktop:generateResourceAccessorsForCommonTest SKIPPED
> Task :reroll-adapters:output:content-yaml:compileJvmTestJava NO-SOURCE
> Task :reroll-adapters:output:content-yaml:jvmTestClasses UP-TO-DATE
> Task :reroll-app:desktop:convertXmlValueResourcesForJvmTest NO-SOURCE
> Task :reroll-app:desktop:copyNonXmlValueResourcesForJvmTest NO-SOURCE
> Task :reroll-app:desktop:prepareComposeResourcesTaskForJvmTest NO-SOURCE
> Task :reroll-app:desktop:generateResourceAccessorsForJvmTest SKIPPED
> Task :reroll-application:usecase:jvmTest UP-TO-DATE
> Task :reroll-adapters:output:save-json:jvmTest UP-TO-DATE
> Task :reroll-app:desktop:assembleJvmMainResources UP-TO-DATE
> Task :reroll-app:desktop:jvmProcessResources UP-TO-DATE
> Task :reroll-app:desktop:processJvmMainResources SKIPPED
> Task :reroll-app:desktop:assembleJvmTestResources UP-TO-DATE
> Task :reroll-app:desktop:jvmTestProcessResources UP-TO-DATE
> Task :reroll-app:desktop:processJvmTestResources SKIPPED
> Task :reroll-adapters:output:dnd-files:compileKotlinJvm UP-TO-DATE
> Task :reroll-adapters:output:content-yaml:jvmTest UP-TO-DATE
> Task :reroll-adapters:output:dnd-files:compileJvmMainJava NO-SOURCE
> Task :reroll-adapters:output:dnd-files:jvmMainClasses UP-TO-DATE
> Task :reroll-app:desktop:packs UP-TO-DATE
> Task :reroll-adapters:output:dnd-files:jvmJar UP-TO-DATE
> Task :reroll-adapters:input:ui-compose:compileKotlinJvm UP-TO-DATE
> Task :reroll-app:installed:compileKotlinJvm UP-TO-DATE
> Task :reroll-app:installed:compileJvmMainJava NO-SOURCE
> Task :reroll-adapters:input:ui-compose:compileJvmMainJava NO-SOURCE
> Task :reroll-app:installed:jvmMainClasses UP-TO-DATE
> Task :reroll-adapters:input:ui-compose:convertXmlValueResourcesForCommonTest NO-SOURCE
> Task :reroll-adapters:input:ui-compose:copyNonXmlValueResourcesForCommonTest NO-SOURCE
> Task :reroll-adapters:input:ui-compose:prepareComposeResourcesTaskForCommonTest NO-SOURCE
> Task :reroll-adapters:input:ui-compose:generateResourceAccessorsForCommonTest NO-SOURCE
> Task :reroll-app:installed:jvmJar UP-TO-DATE
> Task :reroll-adapters:input:ui-compose:convertXmlValueResourcesForJvmTest NO-SOURCE
> Task :reroll-adapters:input:ui-compose:copyNonXmlValueResourcesForJvmTest NO-SOURCE
> Task :reroll-adapters:input:ui-compose:prepareComposeResourcesTaskForJvmTest NO-SOURCE
> Task :reroll-adapters:input:ui-compose:generateResourceAccessorsForJvmTest NO-SOURCE
> Task :reroll-adapters:input:ui-compose:assembleJvmMainResources UP-TO-DATE
> Task :reroll-adapters:input:ui-compose:jvmProcessResources UP-TO-DATE
> Task :reroll-adapters:input:ui-compose:processJvmMainResources SKIPPED
> Task :reroll-adapters:input:ui-compose:jvmMainClasses UP-TO-DATE
> Task :reroll-app:desktop:checkRuntime UP-TO-DATE
> Task :reroll-adapters:input:ui-compose:jvmJar UP-TO-DATE
> Task :reroll-app:desktop:createRuntimeImage UP-TO-DATE
> Task :reroll-app:desktop:compileKotlinJvm UP-TO-DATE
> Task :reroll-app:desktop:compileJvmMainJava NO-SOURCE
> Task :reroll-app:desktop:jvmMainClasses UP-TO-DATE
> Task :reroll-app:desktop:jvmJar UP-TO-DATE
> Task :reroll-app:desktop:compileTestKotlinJvm UP-TO-DATE
> Task :reroll-app:desktop:compileJvmTestJava NO-SOURCE
> Task :reroll-adapters:input:ui-compose:compileTestKotlinJvm UP-TO-DATE
> Task :reroll-app:desktop:jvmTestClasses UP-TO-DATE
> Task :reroll-adapters:input:ui-compose:compileJvmTestJava NO-SOURCE
> Task :reroll-adapters:input:ui-compose:assembleJvmTestResources UP-TO-DATE
> Task :reroll-adapters:input:ui-compose:jvmTestProcessResources UP-TO-DATE
> Task :reroll-adapters:input:ui-compose:processJvmTestResources SKIPPED
> Task :reroll-adapters:input:ui-compose:jvmTestClasses UP-TO-DATE
> Task :reroll-app:desktop:jvmTest UP-TO-DATE
> Task :reroll-app:desktop:prepareAppResources UP-TO-DATE
> Task :reroll-app:desktop:unpackDefaultComposeDesktopJvmApplicationResources UP-TO-DATE
> Task :reroll-app:desktop:createDistributableImpl UP-TO-DATE
> Task :reroll-app:desktop:createDistributable UP-TO-DATE
> Task :reroll-adapters:input:ui-compose:jvmTest UP-TO-DATE
> Task :reroll-adapters:input:ui-compose:finalizeTestRoborazziJvm SKIPPED

BUILD SUCCESSFUL in 13s
100 actionable tasks: 23 executed, 77 up-to-date
Consider enabling configuration cache to speed up this build: https://docs.gradle.org/9.9.4/userguide/configuration_cache_enabling.html
```

## Run 12

Command: `PATH="$HOME/.nvm/versions/node/v26.13.0/bin:$PATH" npm run typecheck && PATH="$HOME/.nvm/versions/node/v26.13.0/bin:$PATH" npm run lint && PATH="$HOME/.nvm/versions/node/v26.13.0/bin:$PATH" npm run format:check && PATH="$HOME/.nvm/versions/node/v26.13.0/bin:$PATH" npm run check-pack:fixtures && cd kotlin && ./gradlew :reroll-app:desktop:checkNotices :reroll-application:usecase:jvmTest :reroll-adapters:output:github-releases:jvmTest :reroll-adapters:output:save-json:jvmTest :reroll-adapters:output:content-yaml:jvmTest :reroll-adapters:input:ui-compose:jvmTest :reroll-app:desktop:jvmTest :reroll-app:desktop:createDistributable`

End of the output:

```
t:kmpPartiallyResolvedDependenciesChecker
> Task :reroll-domain:kernel:kmpPartiallyResolvedDependenciesChecker
> Task :reroll-adapters:output:github-releases:kmpPartiallyResolvedDependenciesChecker
> Task :reroll-application:port:kmpPartiallyResolvedDependenciesChecker
> Task :reroll-adapters:output:save:kmpPartiallyResolvedDependenciesChecker
> Task :reroll-domain:story:kmpPartiallyResolvedDependenciesChecker
> Task :reroll-application:usecase:kmpPartiallyResolvedDependenciesChecker
> Task :reroll-domain:run:kmpPartiallyResolvedDependenciesChecker
> Task :reroll-adapters:output:content-yaml:kmpPartiallyResolvedDependenciesChecker
> Task :reroll-adapters:output:save-json:kmpPartiallyResolvedDependenciesChecker
> Task :reroll-fixtures:system-d6:checkKotlinGradlePluginConfigurationErrors SKIPPED
> Task :reroll-application:usecase:checkKotlinGradlePluginConfigurationErrors SKIPPED
> Task :reroll-domain:kernel:checkKotlinGradlePluginConfigurationErrors SKIPPED
> Task :reroll-adapters:output:github-releases:checkKotlinGradlePluginConfigurationErrors SKIPPED
> Task :reroll-fixtures:test-kit:checkKotlinGradlePluginConfigurationErrors SKIPPED
> Task :reroll-adapters:output:save-json:checkKotlinGradlePluginConfigurationErrors SKIPPED
> Task :reroll-application:port:checkKotlinGradlePluginConfigurationErrors SKIPPED
> Task :reroll-adapters:output:save:checkKotlinGradlePluginConfigurationErrors SKIPPED
> Task :reroll-domain:story:checkKotlinGradlePluginConfigurationErrors SKIPPED
> Task :reroll-domain:run:checkKotlinGradlePluginConfigurationErrors SKIPPED
> Task :reroll-adapters:output:content-yaml:checkKotlinGradlePluginConfigurationErrors SKIPPED
> Task :reroll-application:port:jvmProcessResources NO-SOURCE
> Task :reroll-adapters:output:save-json:jvmProcessResources NO-SOURCE
> Task :reroll-application:usecase:jvmProcessResources NO-SOURCE
> Task :reroll-adapters:output:github-releases:jvmProcessResources NO-SOURCE
> Task :reroll-adapters:output:content-yaml:jvmProcessResources NO-SOURCE
> Task :reroll-domain:story:jvmProcessResources NO-SOURCE
> Task :reroll-application:port:processJvmMainResources SKIPPED
> Task :reroll-domain:run:jvmProcessResources NO-SOURCE
> Task :reroll-fixtures:system-d6:jvmProcessResources NO-SOURCE
> Task :reroll-adapters:output:save:jvmProcessResources NO-SOURCE
> Task :reroll-fixtures:test-kit:jvmProcessResources NO-SOURCE
> Task :reroll-application:usecase:processJvmMainResources SKIPPED
> Task :reroll-adapters:output:content-yaml:processJvmMainResources SKIPPED
> Task :reroll-adapters:output:github-releases:processJvmMainResources SKIPPED
> Task :reroll-adapters:output:save-json:processJvmMainResources SKIPPED
> Task :reroll-domain:story:processJvmMainResources SKIPPED
> Task :reroll-domain:run:processJvmMainResources SKIPPED
> Task :reroll-adapters:output:save:processJvmMainResources SKIPPED
> Task :reroll-fixtures:system-d6:processJvmMainResources SKIPPED
> Task :reroll-adapters:output:save-json:jvmTestProcessResources NO-SOURCE
> Task :reroll-application:usecase:jvmTestProcessResources NO-SOURCE
> Task :reroll-adapters:output:save-json:processJvmTestResources SKIPPED
> Task :reroll-fixtures:test-kit:processJvmMainResources SKIPPED
> Task :reroll-app:installed:kmpPartiallyResolvedDependenciesChecker
> Task :reroll-adapters:output:github-releases:jvmTestProcessResources NO-SOURCE
> Task :reroll-adapters:output:content-yaml:jvmTestProcessResources NO-SOURCE
> Task :reroll-adapters:output:github-releases:processJvmTestResources SKIPPED
> Task :reroll-plugins:dnd:kmpPartiallyResolvedDependenciesChecker
> Task :reroll-application:usecase:processJvmTestResources SKIPPED
> Task :reroll-adapters:output:dnd-files:kmpPartiallyResolvedDependenciesChecker
> Task :reroll-app:installed:checkKotlinGradlePluginConfigurationErrors SKIPPED
> Task :reroll-adapters:output:content-yaml:processJvmTestResources SKIPPED
> Task :reroll-adapters:output:dnd-view:kmpPartiallyResolvedDependenciesChecker
> Task :reroll-adapters:output:dnd-view:checkKotlinGradlePluginConfigurationErrors SKIPPED
> Task :reroll-plugins:dnd:checkKotlinGradlePluginConfigurationErrors SKIPPED
> Task :reroll-adapters:output:dnd-files:checkKotlinGradlePluginConfigurationErrors SKIPPED
> Task :reroll-app:installed:jvmProcessResources NO-SOURCE
> Task :reroll-app:installed:processJvmMainResources SKIPPED
> Task :reroll-adapters:output:dnd-view:jvmProcessResources NO-SOURCE
> Task :reroll-plugins:dnd:jvmProcessResources NO-SOURCE
> Task :reroll-adapters:output:dnd-view:processJvmMainResources SKIPPED
> Task :reroll-plugins:dnd:processJvmMainResources SKIPPED
> Task :reroll-adapters:output:dnd-files:jvmProcessResources NO-SOURCE
> Task :reroll-adapters:output:dnd-files:processJvmMainResources SKIPPED
> Task :third-party:concentus:compileJava UP-TO-DATE
> Task :third-party:concentus:processResources NO-SOURCE
> Task :third-party:concentus:classes UP-TO-DATE
> Task :third-party:concentus:jar UP-TO-DATE
> Task :reroll-domain:kernel:compileKotlinJvm UP-TO-DATE
> Task :reroll-domain:kernel:compileJvmMainJava NO-SOURCE
> Task :reroll-domain:kernel:jvmProcessResources NO-SOURCE
> Task :reroll-domain:kernel:processJvmMainResources SKIPPED
> Task :reroll-domain:kernel:jvmMainClasses UP-TO-DATE
> Task :reroll-domain:kernel:jvmJar UP-TO-DATE
> Task :reroll-adapters:input:ui-compose:checkJvmMainComposeLibrariesCompatibility
> Task :reroll-adapters:input:ui-compose:kmpPartiallyResolvedDependenciesChecker
> Task :reroll-adapters:input:ui-compose:checkKotlinGradlePluginConfigurationErrors SKIPPED
> Task :reroll-adapters:input:ui-compose:convertXmlValueResourcesForCommonMain NO-SOURCE
> Task :reroll-adapters:input:ui-compose:copyNonXmlValueResourcesForCommonMain UP-TO-DATE
> Task :reroll-fixtures:system-d6:compileKotlinJvm UP-TO-DATE
> Task :reroll-fixtures:system-d6:compileJvmMainJava NO-SOURCE
> Task :reroll-fixtures:system-d6:jvmMainClasses UP-TO-DATE
> Task :reroll-fixtures:system-d6:jvmJar UP-TO-DATE
> Task :reroll-adapters:input:ui-compose:prepareComposeResourcesTaskForCommonMain UP-TO-DATE
> Task :reroll-adapters:input:ui-compose:generateResourceAccessorsForCommonMain UP-TO-DATE
> Task :reroll-adapters:input:ui-compose:convertXmlValueResourcesForJvmMain NO-SOURCE
> Task :reroll-adapters:input:ui-compose:copyNonXmlValueResourcesForJvmMain NO-SOURCE
> Task :reroll-adapters:input:ui-compose:prepareComposeResourcesTaskForJvmMain NO-SOURCE
> Task :reroll-adapters:input:ui-compose:generateResourceAccessorsForJvmMain NO-SOURCE
> Task :reroll-adapters:input:ui-compose:generateActualResourceCollectorsForJvmMain UP-TO-DATE
> Task :reroll-adapters:input:ui-compose:generateComposeResClass UP-TO-DATE
> Task :reroll-adapters:input:ui-compose:generateExpectResourceCollectorsForCommonMain UP-TO-DATE
> Task :reroll-domain:story:compileKotlinJvm UP-TO-DATE
> Task :reroll-domain:story:compileJvmMainJava NO-SOURCE
> Task :reroll-domain:story:jvmMainClasses UP-TO-DATE
> Task :reroll-domain:story:jvmJar UP-TO-DATE
> Task :reroll-adapters:input:ui-compose:checkJvmTestComposeLibrariesCompatibility
> Task :reroll-adapters:input:ui-compose:convertXmlValueResourcesForCommonTest NO-SOURCE
> Task :reroll-adapters:input:ui-compose:copyNonXmlValueResourcesForCommonTest NO-SOURCE
> Task :reroll-adapters:input:ui-compose:prepareComposeResourcesTaskForCommonTest NO-SOURCE
> Task :reroll-adapters:input:ui-compose:generateResourceAccessorsForCommonTest NO-SOURCE
> Task :reroll-domain:run:compileKotlinJvm UP-TO-DATE
> Task :reroll-adapters:input:ui-compose:convertXmlValueResourcesForJvmTest NO-SOURCE
> Task :reroll-adapters:input:ui-compose:copyNonXmlValueResourcesForJvmTest NO-SOURCE
> Task :reroll-adapters:input:ui-compose:prepareComposeResourcesTaskForJvmTest NO-SOURCE
> Task :reroll-adapters:input:ui-compose:generateResourceAccessorsForJvmTest NO-SOURCE
> Task :reroll-domain:run:compileJvmMainJava NO-SOURCE
> Task :reroll-domain:run:jvmMainClasses UP-TO-DATE
> Task :reroll-domain:run:jvmJar UP-TO-DATE
> Task :reroll-adapters:input:ui-compose:assembleJvmMainResources UP-TO-DATE
> Task :reroll-adapters:input:ui-compose:jvmProcessResources UP-TO-DATE
> Task :reroll-adapters:input:ui-compose:processJvmMainResources SKIPPED
> Task :reroll-adapters:input:ui-compose:assembleJvmTestResources UP-TO-DATE
> Task :reroll-adapters:input:ui-compose:jvmTestProcessResources UP-TO-DATE
> Task :reroll-adapters:input:ui-compose:processJvmTestResources SKIPPED
> Task :reroll-application:port:compileKotlinJvm UP-TO-DATE
> Task :reroll-plugins:dnd:compileKotlinJvm UP-TO-DATE
> Task :reroll-application:port:compileJvmMainJava NO-SOURCE
> Task :reroll-plugins:dnd:compileJvmMainJava NO-SOURCE
> Task :reroll-application:port:jvmMainClasses UP-TO-DATE
> Task :reroll-plugins:dnd:jvmMainClasses UP-TO-DATE
> Task :reroll-application:port:jvmJar UP-TO-DATE
> Task :reroll-plugins:dnd:jvmJar UP-TO-DATE
> Task :reroll-app:desktop:checkNotices
> Task :reroll-app:desktop:checkJvmMainComposeLibrariesCompatibility
> Task :reroll-app:desktop:kmpPartiallyResolvedDependenciesChecker
> Task :reroll-app:desktop:checkKotlinGradlePluginConfigurationErrors SKIPPED
> Task :reroll-app:desktop:convertXmlValueResourcesForCommonMain NO-SOURCE
> Task :reroll-app:desktop:copyNonXmlValueResourcesForCommonMain NO-SOURCE
> Task :reroll-app:desktop:prepareComposeResourcesTaskForCommonMain NO-SOURCE
> Task :reroll-app:desktop:generateResourceAccessorsForCommonMain SKIPPED
> Task :reroll-app:desktop:convertXmlValueResourcesForJvmMain NO-SOURCE
> Task :reroll-app:desktop:copyNonXmlValueResourcesForJvmMain NO-SOURCE
> Task :reroll-app:desktop:prepareComposeResourcesTaskForJvmMain NO-SOURCE
> Task :reroll-app:desktop:generateResourceAccessorsForJvmMain SKIPPED
> Task :reroll-app:desktop:generateActualResourceCollectorsForJvmMain SKIPPED
> Task :reroll-app:desktop:generateComposeResClass SKIPPED
> Task :reroll-app:desktop:generateExpectResourceCollectorsForCommonMain SKIPPED
> Task :reroll-adapters:output:github-releases:compileKotlinJvm UP-TO-DATE
> Task :reroll-adapters:output:github-releases:compileJvmMainJava NO-SOURCE
> Task :reroll-adapters:output:github-releases:jvmMainClasses UP-TO-DATE
> Task :reroll-adapters:output:github-releases:jvmJar UP-TO-DATE
> Task :reroll-adapters:output:save:compileKotlinJvm UP-TO-DATE
> Task :reroll-app:desktop:checkJvmTestComposeLibrariesCompatibility
> Task :reroll-adapters:output:save:compileJvmMainJava NO-SOURCE
> Task :reroll-adapters:output:save:jvmMainClasses UP-TO-DATE
> Task :reroll-app:desktop:convertXmlValueResourcesForCommonTest NO-SOURCE
> Task :reroll-app:desktop:copyNonXmlValueResourcesForCommonTest NO-SOURCE
> Task :reroll-app:desktop:prepareComposeResourcesTaskForCommonTest NO-SOURCE
> Task :reroll-app:desktop:generateResourceAccessorsForCommonTest SKIPPED
> Task :reroll-app:desktop:convertXmlValueResourcesForJvmTest NO-SOURCE
> Task :reroll-app:desktop:copyNonXmlValueResourcesForJvmTest NO-SOURCE
> Task :reroll-adapters:output:save:jvmJar UP-TO-DATE
> Task :reroll-app:desktop:prepareComposeResourcesTaskForJvmTest NO-SOURCE
> Task :reroll-app:desktop:generateResourceAccessorsForJvmTest SKIPPED
> Task :reroll-application:usecase:compileKotlinJvm UP-TO-DATE
> Task :reroll-fixtures:test-kit:compileKotlinJvm UP-TO-DATE
> Task :reroll-adapters:output:dnd-view:compileKotlinJvm UP-TO-DATE
> Task :reroll-application:usecase:compileJvmMainJava NO-SOURCE
> Task :reroll-application:usecase:jvmMainClasses UP-TO-DATE
> Task :reroll-adapters:output:dnd-view:compileJvmMainJava NO-SOURCE
> Task :reroll-adapters:output:dnd-view:jvmMainClasses UP-TO-DATE
> Task :reroll-fixtures:test-kit:compileJvmMainJava NO-SOURCE
> Task :reroll-fixtures:test-kit:jvmMainClasses UP-TO-DATE
> Task :reroll-application:usecase:jvmJar UP-TO-DATE
> Task :reroll-adapters:output:dnd-view:jvmJar UP-TO-DATE
> Task :reroll-app:desktop:assembleJvmMainResources UP-TO-DATE
> Task :reroll-app:desktop:jvmProcessResources UP-TO-DATE
> Task :reroll-app:desktop:processJvmMainResources SKIPPED
> Task :reroll-app:desktop:assembleJvmTestResources UP-TO-DATE
> Task :reroll-fixtures:test-kit:jvmJar UP-TO-DATE
> Task :reroll-adapters:output:save-json:compileKotlinJvm UP-TO-DATE
> Task :reroll-adapters:output:save-json:compileJvmMainJava NO-SOURCE
> Task :reroll-adapters:output:save-json:jvmMainClasses UP-TO-DATE
> Task :reroll-adapters:output:content-yaml:compileKotlinJvm UP-TO-DATE
> Task :reroll-adapters:output:save-json:jvmJar UP-TO-DATE
> Task :reroll-adapters:output:content-yaml:compileJvmMainJava NO-SOURCE
> Task :reroll-adapters:output:content-yaml:jvmMainClasses UP-TO-DATE
> Task :reroll-adapters:output:content-yaml:jvmJar UP-TO-DATE
> Task :reroll-app:desktop:jvmTestProcessResources UP-TO-DATE
> Task :reroll-app:desktop:processJvmTestResources SKIPPED
> Task :reroll-adapters:output:github-releases:compileTestKotlinJvm UP-TO-DATE
> Task :reroll-adapters:output:save-json:compileTestKotlinJvm UP-TO-DATE
> Task :reroll-application:usecase:compileTestKotlinJvm UP-TO-DATE
> Task :reroll-adapters:output:github-releases:compileJvmTestJava NO-SOURCE
> Task :reroll-adapters:output:github-releases:jvmTestClasses UP-TO-DATE
> Task :reroll-adapters:output:save-json:compileJvmTestJava NO-SOURCE
> Task :reroll-application:usecase:compileJvmTestJava NO-SOURCE
> Task :reroll-application:usecase:jvmTestClasses UP-TO-DATE
> Task :reroll-adapters:output:save-json:jvmTestClasses UP-TO-DATE
> Task :reroll-adapters:output:github-releases:jvmTest UP-TO-DATE
> Task :reroll-adapters:output:save-json:jvmTest UP-TO-DATE
> Task :reroll-app:desktop:packs UP-TO-DATE
> Task :reroll-adapters:output:content-yaml:compileTestKotlinJvm UP-TO-DATE
> Task :reroll-adapters:output:content-yaml:compileJvmTestJava NO-SOURCE
> Task :reroll-adapters:output:content-yaml:jvmTestClasses UP-TO-DATE
> Task :reroll-application:usecase:jvmTest UP-TO-DATE
> Task :reroll-adapters:input:ui-compose:compileKotlinJvm UP-TO-DATE
> Task :reroll-adapters:input:ui-compose:compileJvmMainJava NO-SOURCE
> Task :reroll-adapters:input:ui-compose:jvmMainClasses UP-TO-DATE
> Task :reroll-adapters:input:ui-compose:jvmJar UP-TO-DATE
> Task :reroll-app:desktop:checkRuntime UP-TO-DATE
> Task :reroll-app:desktop:createRuntimeImage UP-TO-DATE
> Task :reroll-adapters:output:dnd-files:compileKotlinJvm UP-TO-DATE
> Task :reroll-adapters:output:dnd-files:compileJvmMainJava NO-SOURCE
> Task :reroll-adapters:output:dnd-files:jvmMainClasses UP-TO-DATE
> Task :reroll-adapters:output:dnd-files:jvmJar UP-TO-DATE
> Task :reroll-adapters:output:content-yaml:jvmTest UP-TO-DATE
> Task :reroll-app:desktop:prepareAppResources UP-TO-DATE
> Task :reroll-app:desktop:unpackDefaultComposeDesktopJvmApplicationResources UP-TO-DATE
> Task :reroll-app:installed:compileKotlinJvm UP-TO-DATE
> Task :reroll-app:installed:compileJvmMainJava NO-SOURCE
> Task :reroll-app:installed:jvmMainClasses UP-TO-DATE
> Task :reroll-app:installed:jvmJar UP-TO-DATE
> Task :reroll-app:desktop:compileKotlinJvm UP-TO-DATE
> Task :reroll-app:desktop:compileJvmMainJava NO-SOURCE
> Task :reroll-app:desktop:jvmMainClasses UP-TO-DATE
> Task :reroll-app:desktop:jvmJar UP-TO-DATE
> Task :reroll-adapters:input:ui-compose:compileTestKotlinJvm UP-TO-DATE
> Task :reroll-adapters:input:ui-compose:compileJvmTestJava NO-SOURCE
> Task :reroll-adapters:input:ui-compose:jvmTestClasses UP-TO-DATE
> Task :reroll-app:desktop:compileTestKotlinJvm UP-TO-DATE
> Task :reroll-app:desktop:compileJvmTestJava NO-SOURCE
> Task :reroll-app:desktop:jvmTestClasses UP-TO-DATE
> Task :reroll-app:desktop:jvmTest UP-TO-DATE
> Task :reroll-app:desktop:createDistributableImpl UP-TO-DATE
> Task :reroll-app:desktop:createDistributable UP-TO-DATE
> Task :reroll-adapters:input:ui-compose:jvmTest UP-TO-DATE
> Task :reroll-adapters:input:ui-compose:finalizeTestRoborazziJvm SKIPPED

BUILD SUCCESSFUL in 12s
100 actionable tasks: 23 executed, 77 up-to-date
Consider enabling configuration cache to speed up this build: https://docs.gradle.org/9.9.4/userguide/configuration_cache_enabling.html
```

## Run 13

Command: `PATH="$HOME/.nvm/versions/node/v26.13.0/bin:$PATH" npm run typecheck && PATH="$HOME/.nvm/versions/node/v26.13.0/bin:$PATH" npm run lint && PATH="$HOME/.nvm/versions/node/v26.13.0/bin:$PATH" npm run format:check && PATH="$HOME/.nvm/versions/node/v26.13.0/bin:$PATH" npm run check-pack:fixtures && cd kotlin && ./gradlew :reroll-app:desktop:checkNotices :reroll-application:usecase:jvmTest :reroll-adapters:output:github-releases:jvmTest :reroll-adapters:output:save-json:jvmTest :reroll-adapters:output:content-yaml:jvmTest :reroll-adapters:input:ui-compose:jvmTest :reroll-app:desktop:jvmTest :reroll-app:desktop:createDistributable`

End of the output:

```
m-d6:kmpPartiallyResolvedDependenciesChecker
> Task :reroll-application:port:kmpPartiallyResolvedDependenciesChecker
> Task :reroll-domain:story:kmpPartiallyResolvedDependenciesChecker
> Task :reroll-adapters:output:content-yaml:kmpPartiallyResolvedDependenciesChecker
> Task :reroll-domain:run:kmpPartiallyResolvedDependenciesChecker
> Task :reroll-fixtures:test-kit:kmpPartiallyResolvedDependenciesChecker
> Task :reroll-adapters:output:github-releases:kmpPartiallyResolvedDependenciesChecker
> Task :reroll-adapters:output:save:kmpPartiallyResolvedDependenciesChecker
> Task :reroll-application:usecase:kmpPartiallyResolvedDependenciesChecker
> Task :reroll-adapters:output:save-json:kmpPartiallyResolvedDependenciesChecker
> Task :reroll-domain:kernel:checkKotlinGradlePluginConfigurationErrors SKIPPED
> Task :reroll-fixtures:system-d6:checkKotlinGradlePluginConfigurationErrors SKIPPED
> Task :reroll-adapters:output:save-json:checkKotlinGradlePluginConfigurationErrors SKIPPED
> Task :reroll-application:port:checkKotlinGradlePluginConfigurationErrors SKIPPED
> Task :reroll-domain:story:checkKotlinGradlePluginConfigurationErrors SKIPPED
> Task :reroll-adapters:output:content-yaml:checkKotlinGradlePluginConfigurationErrors SKIPPED
> Task :reroll-domain:run:checkKotlinGradlePluginConfigurationErrors SKIPPED
> Task :reroll-adapters:output:github-releases:checkKotlinGradlePluginConfigurationErrors SKIPPED
> Task :reroll-fixtures:test-kit:checkKotlinGradlePluginConfigurationErrors SKIPPED
> Task :reroll-adapters:output:save:checkKotlinGradlePluginConfigurationErrors SKIPPED
> Task :reroll-application:usecase:checkKotlinGradlePluginConfigurationErrors SKIPPED
> Task :reroll-domain:run:jvmProcessResources NO-SOURCE
> Task :reroll-domain:story:jvmProcessResources NO-SOURCE
> Task :reroll-adapters:output:content-yaml:jvmProcessResources NO-SOURCE
> Task :reroll-fixtures:system-d6:jvmProcessResources NO-SOURCE
> Task :reroll-domain:story:processJvmMainResources SKIPPED
> Task :reroll-adapters:output:content-yaml:processJvmMainResources SKIPPED
> Task :reroll-application:port:jvmProcessResources NO-SOURCE
> Task :reroll-fixtures:test-kit:jvmProcessResources NO-SOURCE
> Task :reroll-adapters:output:github-releases:jvmProcessResources NO-SOURCE
> Task :reroll-adapters:output:save-json:jvmProcessResources NO-SOURCE
> Task :reroll-adapters:output:save-json:processJvmMainResources SKIPPED
> Task :reroll-application:usecase:jvmProcessResources NO-SOURCE
> Task :reroll-adapters:output:save:jvmProcessResources NO-SOURCE
> Task :reroll-domain:run:processJvmMainResources SKIPPED
> Task :reroll-application:port:processJvmMainResources SKIPPED
> Task :reroll-adapters:output:github-releases:processJvmMainResources SKIPPED
> Task :reroll-fixtures:system-d6:processJvmMainResources SKIPPED
> Task :reroll-adapters:output:save-json:jvmTestProcessResources NO-SOURCE
> Task :reroll-application:usecase:processJvmMainResources SKIPPED
> Task :reroll-app:installed:kmpPartiallyResolvedDependenciesChecker
> Task :reroll-fixtures:test-kit:processJvmMainResources SKIPPED
> Task :reroll-plugins:dnd:kmpPartiallyResolvedDependenciesChecker
> Task :reroll-plugins:dnd:checkKotlinGradlePluginConfigurationErrors SKIPPED
> Task :reroll-app:installed:checkKotlinGradlePluginConfigurationErrors SKIPPED
> Task :reroll-adapters:output:content-yaml:jvmTestProcessResources NO-SOURCE
> Task :reroll-adapters:output:save:processJvmMainResources SKIPPED
> Task :reroll-application:usecase:jvmTestProcessResources NO-SOURCE
> Task :reroll-application:usecase:processJvmTestResources SKIPPED
> Task :reroll-adapters:output:github-releases:jvmTestProcessResources NO-SOURCE
> Task :reroll-adapters:output:dnd-view:kmpPartiallyResolvedDependenciesChecker
> Task :reroll-adapters:output:save-json:processJvmTestResources SKIPPED
> Task :reroll-adapters:output:github-releases:processJvmTestResources SKIPPED
> Task :reroll-adapters:output:content-yaml:processJvmTestResources SKIPPED
> Task :reroll-adapters:output:dnd-files:kmpPartiallyResolvedDependenciesChecker
> Task :reroll-adapters:output:dnd-files:checkKotlinGradlePluginConfigurationErrors SKIPPED
> Task :reroll-adapters:output:dnd-view:checkKotlinGradlePluginConfigurationErrors SKIPPED
> Task :reroll-plugins:dnd:jvmProcessResources NO-SOURCE
> Task :reroll-app:installed:jvmProcessResources NO-SOURCE
> Task :reroll-plugins:dnd:processJvmMainResources SKIPPED
> Task :reroll-app:installed:processJvmMainResources SKIPPED
> Task :reroll-adapters:output:dnd-files:jvmProcessResources NO-SOURCE
> Task :reroll-adapters:output:dnd-view:jvmProcessResources NO-SOURCE
> Task :reroll-adapters:output:dnd-files:processJvmMainResources SKIPPED
> Task :reroll-adapters:output:dnd-view:processJvmMainResources SKIPPED
> Task :third-party:concentus:compileJava UP-TO-DATE
> Task :third-party:concentus:processResources NO-SOURCE
> Task :third-party:concentus:classes UP-TO-DATE
> Task :third-party:concentus:jar UP-TO-DATE
> Task :reroll-adapters:input:ui-compose:checkJvmMainComposeLibrariesCompatibility
> Task :reroll-adapters:input:ui-compose:kmpPartiallyResolvedDependenciesChecker
> Task :reroll-adapters:input:ui-compose:checkKotlinGradlePluginConfigurationErrors SKIPPED
> Task :reroll-adapters:input:ui-compose:convertXmlValueResourcesForCommonMain NO-SOURCE
> Task :reroll-adapters:input:ui-compose:copyNonXmlValueResourcesForCommonMain UP-TO-DATE
> Task :reroll-adapters:input:ui-compose:prepareComposeResourcesTaskForCommonMain UP-TO-DATE
> Task :reroll-adapters:input:ui-compose:generateResourceAccessorsForCommonMain UP-TO-DATE
> Task :reroll-adapters:input:ui-compose:convertXmlValueResourcesForJvmMain NO-SOURCE
> Task :reroll-adapters:input:ui-compose:copyNonXmlValueResourcesForJvmMain NO-SOURCE
> Task :reroll-adapters:input:ui-compose:prepareComposeResourcesTaskForJvmMain NO-SOURCE
> Task :reroll-adapters:input:ui-compose:generateResourceAccessorsForJvmMain NO-SOURCE
> Task :reroll-adapters:input:ui-compose:generateActualResourceCollectorsForJvmMain UP-TO-DATE
> Task :reroll-adapters:input:ui-compose:generateComposeResClass UP-TO-DATE
> Task :reroll-adapters:input:ui-compose:generateExpectResourceCollectorsForCommonMain UP-TO-DATE
> Task :reroll-adapters:input:ui-compose:checkJvmTestComposeLibrariesCompatibility
> Task :reroll-adapters:input:ui-compose:convertXmlValueResourcesForCommonTest NO-SOURCE
> Task :reroll-adapters:input:ui-compose:copyNonXmlValueResourcesForCommonTest NO-SOURCE
> Task :reroll-adapters:input:ui-compose:prepareComposeResourcesTaskForCommonTest NO-SOURCE
> Task :reroll-adapters:input:ui-compose:generateResourceAccessorsForCommonTest NO-SOURCE
> Task :reroll-adapters:input:ui-compose:convertXmlValueResourcesForJvmTest NO-SOURCE
> Task :reroll-adapters:input:ui-compose:copyNonXmlValueResourcesForJvmTest NO-SOURCE
> Task :reroll-adapters:input:ui-compose:prepareComposeResourcesTaskForJvmTest NO-SOURCE
> Task :reroll-adapters:input:ui-compose:generateResourceAccessorsForJvmTest NO-SOURCE
> Task :reroll-adapters:input:ui-compose:assembleJvmMainResources UP-TO-DATE
> Task :reroll-adapters:input:ui-compose:jvmProcessResources UP-TO-DATE
> Task :reroll-adapters:input:ui-compose:processJvmMainResources SKIPPED
> Task :reroll-adapters:input:ui-compose:assembleJvmTestResources UP-TO-DATE
> Task :reroll-adapters:input:ui-compose:jvmTestProcessResources UP-TO-DATE
> Task :reroll-adapters:input:ui-compose:processJvmTestResources SKIPPED
> Task :reroll-app:desktop:checkNotices
> Task :reroll-app:desktop:checkJvmMainComposeLibrariesCompatibility
> Task :reroll-app:desktop:kmpPartiallyResolvedDependenciesChecker
> Task :reroll-app:desktop:checkKotlinGradlePluginConfigurationErrors SKIPPED
> Task :reroll-app:desktop:convertXmlValueResourcesForCommonMain NO-SOURCE
> Task :reroll-app:desktop:copyNonXmlValueResourcesForCommonMain NO-SOURCE
> Task :reroll-app:desktop:prepareComposeResourcesTaskForCommonMain NO-SOURCE
> Task :reroll-app:desktop:generateResourceAccessorsForCommonMain SKIPPED
> Task :reroll-app:desktop:convertXmlValueResourcesForJvmMain NO-SOURCE
> Task :reroll-app:desktop:copyNonXmlValueResourcesForJvmMain NO-SOURCE
> Task :reroll-app:desktop:prepareComposeResourcesTaskForJvmMain NO-SOURCE
> Task :reroll-app:desktop:generateResourceAccessorsForJvmMain SKIPPED
> Task :reroll-app:desktop:generateActualResourceCollectorsForJvmMain SKIPPED
> Task :reroll-app:desktop:generateComposeResClass SKIPPED
> Task :reroll-app:desktop:generateExpectResourceCollectorsForCommonMain SKIPPED
> Task :reroll-app:desktop:checkJvmTestComposeLibrariesCompatibility
> Task :reroll-app:desktop:convertXmlValueResourcesForCommonTest NO-SOURCE
> Task :reroll-app:desktop:copyNonXmlValueResourcesForCommonTest NO-SOURCE
> Task :reroll-app:desktop:prepareComposeResourcesTaskForCommonTest NO-SOURCE
> Task :reroll-app:desktop:generateResourceAccessorsForCommonTest SKIPPED
> Task :reroll-app:desktop:convertXmlValueResourcesForJvmTest NO-SOURCE
> Task :reroll-app:desktop:copyNonXmlValueResourcesForJvmTest NO-SOURCE
> Task :reroll-app:desktop:prepareComposeResourcesTaskForJvmTest NO-SOURCE
> Task :reroll-app:desktop:generateResourceAccessorsForJvmTest SKIPPED
> Task :reroll-app:desktop:assembleJvmMainResources UP-TO-DATE
> Task :reroll-app:desktop:jvmProcessResources UP-TO-DATE
> Task :reroll-app:desktop:processJvmMainResources SKIPPED
> Task :reroll-app:desktop:assembleJvmTestResources UP-TO-DATE
> Task :reroll-app:desktop:jvmTestProcessResources UP-TO-DATE
> Task :reroll-app:desktop:processJvmTestResources SKIPPED
> Task :reroll-domain:kernel:compileKotlinJvm FROM-CACHE
> Task :reroll-domain:kernel:compileJvmMainJava NO-SOURCE
> Task :reroll-domain:kernel:jvmProcessResources NO-SOURCE
> Task :reroll-domain:kernel:processJvmMainResources SKIPPED
> Task :reroll-domain:kernel:jvmMainClasses UP-TO-DATE
> Task :reroll-domain:kernel:jvmJar UP-TO-DATE
> Task :reroll-app:desktop:packs UP-TO-DATE
> Task :reroll-fixtures:system-d6:compileKotlinJvm UP-TO-DATE
> Task :reroll-fixtures:system-d6:compileJvmMainJava NO-SOURCE
> Task :reroll-fixtures:system-d6:jvmMainClasses UP-TO-DATE
> Task :reroll-fixtures:system-d6:jvmJar UP-TO-DATE
> Task :reroll-app:desktop:checkRuntime UP-TO-DATE
> Task :reroll-app:desktop:createRuntimeImage UP-TO-DATE
> Task :reroll-app:desktop:prepareAppResources UP-TO-DATE
> Task :reroll-app:desktop:unpackDefaultComposeDesktopJvmApplicationResources UP-TO-DATE
> Task :reroll-domain:story:compileKotlinJvm FROM-CACHE
> Task :reroll-domain:story:compileJvmMainJava NO-SOURCE
> Task :reroll-domain:story:jvmMainClasses UP-TO-DATE
> Task :reroll-domain:story:jvmJar UP-TO-DATE
> Task :reroll-domain:run:compileKotlinJvm FROM-CACHE
> Task :reroll-domain:run:compileJvmMainJava NO-SOURCE
> Task :reroll-domain:run:jvmMainClasses UP-TO-DATE
> Task :reroll-domain:run:jvmJar UP-TO-DATE
> Task :reroll-application:port:compileKotlinJvm FROM-CACHE
> Task :reroll-application:port:compileJvmMainJava NO-SOURCE
> Task :reroll-application:port:jvmMainClasses UP-TO-DATE
> Task :reroll-application:port:jvmJar UP-TO-DATE
> Task :reroll-fixtures:test-kit:compileKotlinJvm UP-TO-DATE
> Task :reroll-fixtures:test-kit:compileJvmMainJava NO-SOURCE
> Task :reroll-fixtures:test-kit:jvmMainClasses UP-TO-DATE
> Task :reroll-fixtures:test-kit:jvmJar UP-TO-DATE
> Task :reroll-adapters:output:github-releases:compileKotlinJvm FROM-CACHE
> Task :reroll-adapters:output:github-releases:compileJvmMainJava NO-SOURCE
> Task :reroll-adapters:output:github-releases:jvmMainClasses UP-TO-DATE
> Task :reroll-adapters:output:github-releases:jvmJar UP-TO-DATE
> Task :reroll-application:usecase:compileKotlinJvm FROM-CACHE
> Task :reroll-application:usecase:compileJvmMainJava NO-SOURCE
> Task :reroll-application:usecase:jvmMainClasses UP-TO-DATE
> Task :reroll-application:usecase:jvmJar UP-TO-DATE
> Task :reroll-adapters:output:save:compileKotlinJvm FROM-CACHE
> Task :reroll-adapters:output:save:compileJvmMainJava NO-SOURCE
> Task :reroll-adapters:output:save:jvmMainClasses UP-TO-DATE
> Task :reroll-adapters:output:save:jvmJar UP-TO-DATE
> Task :reroll-plugins:dnd:compileKotlinJvm FROM-CACHE
> Task :reroll-plugins:dnd:compileJvmMainJava NO-SOURCE
> Task :reroll-plugins:dnd:jvmMainClasses UP-TO-DATE
> Task :reroll-plugins:dnd:jvmJar UP-TO-DATE
> Task :reroll-application:usecase:compileTestKotlinJvm UP-TO-DATE
> Task :reroll-application:usecase:compileJvmTestJava NO-SOURCE
> Task :reroll-application:usecase:jvmTestClasses UP-TO-DATE
> Task :reroll-adapters:output:github-releases:compileTestKotlinJvm UP-TO-DATE
> Task :reroll-adapters:output:github-releases:compileJvmTestJava NO-SOURCE
> Task :reroll-adapters:output:github-releases:jvmTestClasses UP-TO-DATE
> Task :reroll-adapters:output:save-json:compileKotlinJvm FROM-CACHE
> Task :reroll-adapters:output:save-json:compileJvmMainJava NO-SOURCE
> Task :reroll-adapters:output:save-json:jvmMainClasses UP-TO-DATE
> Task :reroll-application:usecase:jvmTest UP-TO-DATE
> Task :reroll-adapters:output:save-json:jvmJar UP-TO-DATE
> Task :reroll-adapters:output:github-releases:jvmTest UP-TO-DATE
> Task :reroll-adapters:output:save-json:compileTestKotlinJvm UP-TO-DATE
> Task :reroll-adapters:output:save-json:compileJvmTestJava NO-SOURCE
> Task :reroll-adapters:output:save-json:jvmTestClasses UP-TO-DATE
> Task :reroll-adapters:output:save-json:jvmTest UP-TO-DATE
> Task :reroll-adapters:output:content-yaml:compileKotlinJvm FROM-CACHE
> Task :reroll-adapters:output:content-yaml:compileJvmMainJava NO-SOURCE
> Task :reroll-adapters:output:content-yaml:jvmMainClasses UP-TO-DATE
> Task :reroll-adapters:output:content-yaml:jvmJar UP-TO-DATE
> Task :reroll-adapters:output:dnd-view:compileKotlinJvm FROM-CACHE
> Task :reroll-adapters:output:dnd-view:compileJvmMainJava NO-SOURCE
> Task :reroll-adapters:output:dnd-view:jvmMainClasses UP-TO-DATE
> Task :reroll-adapters:output:dnd-view:jvmJar UP-TO-DATE
> Task :reroll-adapters:output:content-yaml:compileTestKotlinJvm UP-TO-DATE
> Task :reroll-adapters:output:content-yaml:compileJvmTestJava NO-SOURCE
> Task :reroll-adapters:output:content-yaml:jvmTestClasses UP-TO-DATE
> Task :reroll-adapters:output:content-yaml:jvmTest UP-TO-DATE
> Task :reroll-adapters:input:ui-compose:compileKotlinJvm FROM-CACHE
> Task :reroll-adapters:input:ui-compose:compileJvmMainJava NO-SOURCE
> Task :reroll-adapters:input:ui-compose:jvmMainClasses UP-TO-DATE
> Task :reroll-adapters:input:ui-compose:jvmJar UP-TO-DATE
> Task :reroll-adapters:input:ui-compose:compileTestKotlinJvm UP-TO-DATE
> Task :reroll-adapters:input:ui-compose:compileJvmTestJava NO-SOURCE
> Task :reroll-adapters:input:ui-compose:jvmTestClasses UP-TO-DATE
> Task :reroll-adapters:output:dnd-files:compileKotlinJvm FROM-CACHE
> Task :reroll-adapters:output:dnd-files:compileJvmMainJava NO-SOURCE
> Task :reroll-adapters:output:dnd-files:jvmMainClasses UP-TO-DATE
> Task :reroll-adapters:output:dnd-files:jvmJar UP-TO-DATE
> Task :reroll-adapters:input:ui-compose:jvmTest UP-TO-DATE
> Task :reroll-adapters:input:ui-compose:finalizeTestRoborazziJvm SKIPPED
> Task :reroll-app:installed:compileKotlinJvm FROM-CACHE
> Task :reroll-app:installed:compileJvmMainJava NO-SOURCE
> Task :reroll-app:installed:jvmMainClasses UP-TO-DATE
> Task :reroll-app:installed:jvmJar UP-TO-DATE
> Task :reroll-app:desktop:compileKotlinJvm FROM-CACHE
> Task :reroll-app:desktop:compileJvmMainJava NO-SOURCE
> Task :reroll-app:desktop:jvmMainClasses UP-TO-DATE
> Task :reroll-app:desktop:jvmJar UP-TO-DATE
> Task :reroll-app:desktop:createDistributableImpl UP-TO-DATE
> Task :reroll-app:desktop:createDistributable UP-TO-DATE
> Task :reroll-app:desktop:compileTestKotlinJvm
> Task :reroll-app:desktop:compileJvmTestJava NO-SOURCE
> Task :reroll-app:desktop:jvmTestClasses
> Task :reroll-app:desktop:jvmTest UP-TO-DATE

BUILD SUCCESSFUL in 13s
100 actionable tasks: 24 executed, 15 from cache, 61 up-to-date
Consider enabling configuration cache to speed up this build: https://docs.gradle.org/9.9.4/userguide/configuration_cache_enabling.html
```

## Run 14

Command: `PATH="$HOME/.nvm/versions/node/v26.13.0/bin:$PATH" npm run typecheck && PATH="$HOME/.nvm/versions/node/v26.13.0/bin:$PATH" npm run lint && PATH="$HOME/.nvm/versions/node/v26.13.0/bin:$PATH" npm run format:check && PATH="$HOME/.nvm/versions/node/v26.13.0/bin:$PATH" npm run check-pack:fixtures && cd kotlin && ./gradlew :reroll-app:desktop:checkNotices :reroll-application:usecase:jvmTest :reroll-adapters:output:github-releases:jvmTest :reroll-adapters:output:save-json:jvmTest :reroll-adapters:output:content-yaml:jvmTest :reroll-adapters:input:ui-compose:jvmTest :reroll-app:desktop:jvmTest :reroll-app:desktop:createDistributable`

End of the output:

```
iallyResolvedDependenciesChecker
> Task :reroll-fixtures:system-d6:kmpPartiallyResolvedDependenciesChecker
> Task :reroll-domain:kernel:kmpPartiallyResolvedDependenciesChecker
> Task :reroll-domain:story:kmpPartiallyResolvedDependenciesChecker
> Task :reroll-application:port:kmpPartiallyResolvedDependenciesChecker
> Task :reroll-application:usecase:kmpPartiallyResolvedDependenciesChecker
> Task :reroll-fixtures:test-kit:kmpPartiallyResolvedDependenciesChecker
> Task :reroll-adapters:output:github-releases:checkKotlinGradlePluginConfigurationErrors SKIPPED
> Task :reroll-adapters:output:save:kmpPartiallyResolvedDependenciesChecker
> Task :reroll-adapters:output:save-json:kmpPartiallyResolvedDependenciesChecker
> Task :reroll-adapters:output:content-yaml:kmpPartiallyResolvedDependenciesChecker
> Task :reroll-domain:story:checkKotlinGradlePluginConfigurationErrors SKIPPED
> Task :reroll-fixtures:test-kit:checkKotlinGradlePluginConfigurationErrors SKIPPED
> Task :reroll-adapters:output:save:checkKotlinGradlePluginConfigurationErrors SKIPPED
> Task :reroll-domain:run:checkKotlinGradlePluginConfigurationErrors SKIPPED
> Task :reroll-domain:kernel:checkKotlinGradlePluginConfigurationErrors SKIPPED
> Task :reroll-adapters:output:save-json:checkKotlinGradlePluginConfigurationErrors SKIPPED
> Task :reroll-fixtures:system-d6:checkKotlinGradlePluginConfigurationErrors SKIPPED
> Task :reroll-application:port:checkKotlinGradlePluginConfigurationErrors SKIPPED
> Task :reroll-application:usecase:checkKotlinGradlePluginConfigurationErrors SKIPPED
> Task :reroll-adapters:output:content-yaml:checkKotlinGradlePluginConfigurationErrors SKIPPED
> Task :reroll-adapters:output:save:jvmProcessResources NO-SOURCE
> Task :reroll-fixtures:system-d6:jvmProcessResources NO-SOURCE
> Task :reroll-application:usecase:jvmProcessResources NO-SOURCE
> Task :reroll-adapters:output:github-releases:jvmProcessResources NO-SOURCE
> Task :reroll-domain:story:jvmProcessResources NO-SOURCE
> Task :reroll-adapters:output:content-yaml:jvmProcessResources NO-SOURCE
> Task :reroll-domain:run:jvmProcessResources NO-SOURCE
> Task :reroll-fixtures:test-kit:jvmProcessResources NO-SOURCE
> Task :reroll-application:port:jvmProcessResources NO-SOURCE
> Task :reroll-application:usecase:processJvmMainResources SKIPPED
> Task :reroll-adapters:output:save-json:jvmProcessResources NO-SOURCE
> Task :reroll-domain:run:processJvmMainResources SKIPPED
> Task :reroll-fixtures:system-d6:processJvmMainResources SKIPPED
> Task :reroll-domain:story:processJvmMainResources SKIPPED
> Task :reroll-adapters:output:save:processJvmMainResources SKIPPED
> Task :reroll-fixtures:test-kit:processJvmMainResources SKIPPED
> Task :reroll-application:port:processJvmMainResources SKIPPED
> Task :reroll-adapters:output:github-releases:processJvmMainResources SKIPPED
> Task :reroll-adapters:output:save-json:processJvmMainResources SKIPPED
> Task :reroll-adapters:output:content-yaml:processJvmMainResources SKIPPED
> Task :reroll-app:installed:kmpPartiallyResolvedDependenciesChecker
> Task :reroll-app:installed:checkKotlinGradlePluginConfigurationErrors SKIPPED
> Task :reroll-application:usecase:jvmTestProcessResources NO-SOURCE
> Task :reroll-plugins:dnd:kmpPartiallyResolvedDependenciesChecker
> Task :reroll-adapters:output:save-json:jvmTestProcessResources NO-SOURCE
> Task :reroll-plugins:dnd:checkKotlinGradlePluginConfigurationErrors SKIPPED
> Task :reroll-adapters:output:dnd-view:kmpPartiallyResolvedDependenciesChecker
> Task :reroll-adapters:output:github-releases:jvmTestProcessResources NO-SOURCE
> Task :reroll-adapters:output:github-releases:processJvmTestResources SKIPPED
> Task :reroll-adapters:output:dnd-files:kmpPartiallyResolvedDependenciesChecker
> Task :reroll-adapters:output:save-json:processJvmTestResources SKIPPED
> Task :reroll-application:usecase:processJvmTestResources SKIPPED
> Task :reroll-adapters:output:content-yaml:jvmTestProcessResources NO-SOURCE
> Task :reroll-adapters:output:dnd-files:checkKotlinGradlePluginConfigurationErrors SKIPPED
> Task :reroll-adapters:output:dnd-view:checkKotlinGradlePluginConfigurationErrors SKIPPED
> Task :reroll-adapters:output:content-yaml:processJvmTestResources SKIPPED
> Task :reroll-app:installed:jvmProcessResources NO-SOURCE
> Task :reroll-plugins:dnd:jvmProcessResources NO-SOURCE
> Task :reroll-adapters:output:dnd-view:jvmProcessResources NO-SOURCE
> Task :reroll-plugins:dnd:processJvmMainResources SKIPPED
> Task :reroll-app:installed:processJvmMainResources SKIPPED
> Task :reroll-adapters:output:dnd-files:jvmProcessResources NO-SOURCE
> Task :reroll-adapters:output:dnd-view:processJvmMainResources SKIPPED
> Task :reroll-adapters:output:dnd-files:processJvmMainResources SKIPPED
> Task :third-party:concentus:compileJava UP-TO-DATE
> Task :third-party:concentus:processResources NO-SOURCE
> Task :third-party:concentus:classes UP-TO-DATE
> Task :third-party:concentus:jar UP-TO-DATE
> Task :reroll-adapters:input:ui-compose:checkJvmMainComposeLibrariesCompatibility
> Task :reroll-adapters:input:ui-compose:kmpPartiallyResolvedDependenciesChecker
> Task :reroll-adapters:input:ui-compose:checkKotlinGradlePluginConfigurationErrors SKIPPED
> Task :reroll-adapters:input:ui-compose:convertXmlValueResourcesForCommonMain NO-SOURCE
> Task :reroll-adapters:input:ui-compose:copyNonXmlValueResourcesForCommonMain UP-TO-DATE
> Task :reroll-adapters:input:ui-compose:prepareComposeResourcesTaskForCommonMain UP-TO-DATE
> Task :reroll-adapters:input:ui-compose:generateResourceAccessorsForCommonMain UP-TO-DATE
> Task :reroll-adapters:input:ui-compose:convertXmlValueResourcesForJvmMain NO-SOURCE
> Task :reroll-adapters:input:ui-compose:copyNonXmlValueResourcesForJvmMain NO-SOURCE
> Task :reroll-adapters:input:ui-compose:prepareComposeResourcesTaskForJvmMain NO-SOURCE
> Task :reroll-adapters:input:ui-compose:generateResourceAccessorsForJvmMain NO-SOURCE
> Task :reroll-adapters:input:ui-compose:generateActualResourceCollectorsForJvmMain UP-TO-DATE
> Task :reroll-adapters:input:ui-compose:generateComposeResClass UP-TO-DATE
> Task :reroll-adapters:input:ui-compose:generateExpectResourceCollectorsForCommonMain UP-TO-DATE
> Task :reroll-domain:kernel:compileKotlinJvm FROM-CACHE
> Task :reroll-domain:kernel:compileJvmMainJava NO-SOURCE
> Task :reroll-domain:kernel:jvmProcessResources NO-SOURCE
> Task :reroll-domain:kernel:processJvmMainResources SKIPPED
> Task :reroll-domain:kernel:jvmMainClasses UP-TO-DATE
> Task :reroll-domain:kernel:jvmJar UP-TO-DATE
> Task :reroll-adapters:input:ui-compose:checkJvmTestComposeLibrariesCompatibility
> Task :reroll-adapters:input:ui-compose:convertXmlValueResourcesForCommonTest NO-SOURCE
> Task :reroll-adapters:input:ui-compose:copyNonXmlValueResourcesForCommonTest NO-SOURCE
> Task :reroll-adapters:input:ui-compose:prepareComposeResourcesTaskForCommonTest NO-SOURCE
> Task :reroll-adapters:input:ui-compose:generateResourceAccessorsForCommonTest NO-SOURCE
> Task :reroll-adapters:input:ui-compose:convertXmlValueResourcesForJvmTest NO-SOURCE
> Task :reroll-adapters:input:ui-compose:copyNonXmlValueResourcesForJvmTest NO-SOURCE
> Task :reroll-adapters:input:ui-compose:prepareComposeResourcesTaskForJvmTest NO-SOURCE
> Task :reroll-adapters:input:ui-compose:generateResourceAccessorsForJvmTest NO-SOURCE
> Task :reroll-adapters:input:ui-compose:assembleJvmMainResources UP-TO-DATE
> Task :reroll-adapters:input:ui-compose:jvmProcessResources UP-TO-DATE
> Task :reroll-adapters:input:ui-compose:processJvmMainResources SKIPPED
> Task :reroll-adapters:input:ui-compose:assembleJvmTestResources UP-TO-DATE
> Task :reroll-adapters:input:ui-compose:jvmTestProcessResources UP-TO-DATE
> Task :reroll-adapters:input:ui-compose:processJvmTestResources SKIPPED
> Task :reroll-app:desktop:checkNotices
> Task :reroll-app:desktop:checkJvmMainComposeLibrariesCompatibility
> Task :reroll-app:desktop:kmpPartiallyResolvedDependenciesChecker
> Task :reroll-app:desktop:checkKotlinGradlePluginConfigurationErrors SKIPPED
> Task :reroll-app:desktop:convertXmlValueResourcesForCommonMain NO-SOURCE
> Task :reroll-app:desktop:copyNonXmlValueResourcesForCommonMain NO-SOURCE
> Task :reroll-app:desktop:prepareComposeResourcesTaskForCommonMain NO-SOURCE
> Task :reroll-app:desktop:generateResourceAccessorsForCommonMain SKIPPED
> Task :reroll-app:desktop:convertXmlValueResourcesForJvmMain NO-SOURCE
> Task :reroll-app:desktop:copyNonXmlValueResourcesForJvmMain NO-SOURCE
> Task :reroll-app:desktop:prepareComposeResourcesTaskForJvmMain NO-SOURCE
> Task :reroll-app:desktop:generateResourceAccessorsForJvmMain SKIPPED
> Task :reroll-app:desktop:generateActualResourceCollectorsForJvmMain SKIPPED
> Task :reroll-app:desktop:generateComposeResClass SKIPPED
> Task :reroll-app:desktop:generateExpectResourceCollectorsForCommonMain SKIPPED
> Task :reroll-fixtures:system-d6:compileKotlinJvm FROM-CACHE
> Task :reroll-fixtures:system-d6:compileJvmMainJava NO-SOURCE
> Task :reroll-fixtures:system-d6:jvmMainClasses UP-TO-DATE
> Task :reroll-app:desktop:checkJvmTestComposeLibrariesCompatibility
> Task :reroll-app:desktop:convertXmlValueResourcesForCommonTest NO-SOURCE
> Task :reroll-app:desktop:copyNonXmlValueResourcesForCommonTest NO-SOURCE
> Task :reroll-fixtures:system-d6:jvmJar UP-TO-DATE
> Task :reroll-app:desktop:prepareComposeResourcesTaskForCommonTest NO-SOURCE
> Task :reroll-app:desktop:generateResourceAccessorsForCommonTest SKIPPED
> Task :reroll-app:desktop:convertXmlValueResourcesForJvmTest NO-SOURCE
> Task :reroll-app:desktop:copyNonXmlValueResourcesForJvmTest NO-SOURCE
> Task :reroll-app:desktop:prepareComposeResourcesTaskForJvmTest NO-SOURCE
> Task :reroll-app:desktop:generateResourceAccessorsForJvmTest SKIPPED
> Task :reroll-app:desktop:assembleJvmMainResources UP-TO-DATE
> Task :reroll-app:desktop:jvmProcessResources UP-TO-DATE
> Task :reroll-app:desktop:processJvmMainResources SKIPPED
> Task :reroll-app:desktop:assembleJvmTestResources UP-TO-DATE
> Task :reroll-app:desktop:jvmTestProcessResources UP-TO-DATE
> Task :reroll-app:desktop:processJvmTestResources SKIPPED
> Task :reroll-domain:story:compileKotlinJvm FROM-CACHE
> Task :reroll-domain:story:compileJvmMainJava NO-SOURCE
> Task :reroll-domain:story:jvmMainClasses UP-TO-DATE
> Task :reroll-domain:story:jvmJar UP-TO-DATE
> Task :reroll-app:desktop:packs UP-TO-DATE
> Task :reroll-app:desktop:checkRuntime UP-TO-DATE
> Task :reroll-domain:run:compileKotlinJvm FROM-CACHE
> Task :reroll-app:desktop:createRuntimeImage UP-TO-DATE
> Task :reroll-domain:run:compileJvmMainJava NO-SOURCE
> Task :reroll-domain:run:jvmMainClasses UP-TO-DATE
> Task :reroll-domain:run:jvmJar UP-TO-DATE
> Task :reroll-app:desktop:prepareAppResources UP-TO-DATE
> Task :reroll-app:desktop:unpackDefaultComposeDesktopJvmApplicationResources UP-TO-DATE
> Task :reroll-application:port:compileKotlinJvm FROM-CACHE
> Task :reroll-application:port:compileJvmMainJava NO-SOURCE
> Task :reroll-application:port:jvmMainClasses UP-TO-DATE
> Task :reroll-application:port:jvmJar UP-TO-DATE
> Task :reroll-fixtures:test-kit:compileKotlinJvm FROM-CACHE
> Task :reroll-adapters:output:github-releases:compileKotlinJvm FROM-CACHE
> Task :reroll-fixtures:test-kit:compileJvmMainJava NO-SOURCE
> Task :reroll-fixtures:test-kit:jvmMainClasses UP-TO-DATE
> Task :reroll-adapters:output:github-releases:compileJvmMainJava NO-SOURCE
> Task :reroll-adapters:output:github-releases:jvmMainClasses UP-TO-DATE
> Task :reroll-plugins:dnd:compileKotlinJvm FROM-CACHE
> Task :reroll-fixtures:test-kit:jvmJar UP-TO-DATE
> Task :reroll-plugins:dnd:compileJvmMainJava NO-SOURCE
> Task :reroll-plugins:dnd:jvmMainClasses UP-TO-DATE
> Task :reroll-adapters:output:github-releases:jvmJar UP-TO-DATE
> Task :reroll-plugins:dnd:jvmJar UP-TO-DATE
> Task :reroll-application:usecase:compileKotlinJvm FROM-CACHE
> Task :reroll-application:usecase:compileJvmMainJava NO-SOURCE
> Task :reroll-application:usecase:jvmMainClasses UP-TO-DATE
> Task :reroll-application:usecase:jvmJar UP-TO-DATE
> Task :reroll-adapters:output:save:compileKotlinJvm FROM-CACHE
> Task :reroll-adapters:output:save:compileJvmMainJava NO-SOURCE
> Task :reroll-adapters:output:save:jvmMainClasses UP-TO-DATE
> Task :reroll-adapters:output:save:jvmJar UP-TO-DATE
> Task :reroll-adapters:output:github-releases:compileTestKotlinJvm FROM-CACHE
> Task :reroll-adapters:output:github-releases:compileJvmTestJava NO-SOURCE
> Task :reroll-adapters:output:github-releases:jvmTestClasses UP-TO-DATE
> Task :reroll-adapters:output:github-releases:jvmTest UP-TO-DATE
> Task :reroll-adapters:output:save-json:compileKotlinJvm FROM-CACHE
> Task :reroll-adapters:output:save-json:compileJvmMainJava NO-SOURCE
> Task :reroll-adapters:output:save-json:jvmMainClasses UP-TO-DATE
> Task :reroll-adapters:output:save-json:jvmJar UP-TO-DATE
> Task :reroll-adapters:output:dnd-view:compileKotlinJvm FROM-CACHE
> Task :reroll-adapters:output:dnd-view:compileJvmMainJava NO-SOURCE
> Task :reroll-adapters:output:dnd-view:jvmMainClasses UP-TO-DATE
> Task :reroll-adapters:output:dnd-view:jvmJar UP-TO-DATE
> Task :reroll-adapters:output:content-yaml:compileKotlinJvm FROM-CACHE
> Task :reroll-adapters:output:content-yaml:compileJvmMainJava NO-SOURCE
> Task :reroll-adapters:output:content-yaml:jvmMainClasses UP-TO-DATE
> Task :reroll-adapters:output:content-yaml:jvmJar UP-TO-DATE
> Task :reroll-application:usecase:compileTestKotlinJvm FROM-CACHE
> Task :reroll-application:usecase:compileJvmTestJava NO-SOURCE
> Task :reroll-application:usecase:jvmTestClasses UP-TO-DATE
> Task :reroll-adapters:output:save-json:compileTestKotlinJvm FROM-CACHE
> Task :reroll-adapters:output:save-json:compileJvmTestJava NO-SOURCE
> Task :reroll-adapters:output:save-json:jvmTestClasses UP-TO-DATE
> Task :reroll-application:usecase:jvmTest UP-TO-DATE
> Task :reroll-adapters:output:save-json:jvmTest UP-TO-DATE
> Task :reroll-adapters:output:content-yaml:compileTestKotlinJvm FROM-CACHE
> Task :reroll-adapters:output:content-yaml:compileJvmTestJava NO-SOURCE
> Task :reroll-adapters:output:content-yaml:jvmTestClasses UP-TO-DATE
> Task :reroll-adapters:output:content-yaml:jvmTest UP-TO-DATE
> Task :reroll-adapters:input:ui-compose:compileKotlinJvm FROM-CACHE
> Task :reroll-adapters:input:ui-compose:compileJvmMainJava NO-SOURCE
> Task :reroll-adapters:input:ui-compose:jvmMainClasses UP-TO-DATE
> Task :reroll-adapters:input:ui-compose:jvmJar UP-TO-DATE
> Task :reroll-adapters:output:dnd-files:compileKotlinJvm FROM-CACHE
> Task :reroll-adapters:output:dnd-files:compileJvmMainJava NO-SOURCE
> Task :reroll-adapters:output:dnd-files:jvmMainClasses UP-TO-DATE
> Task :reroll-adapters:output:dnd-files:jvmJar UP-TO-DATE
> Task :reroll-app:installed:compileKotlinJvm FROM-CACHE
> Task :reroll-app:installed:compileJvmMainJava NO-SOURCE
> Task :reroll-app:installed:jvmMainClasses UP-TO-DATE
> Task :reroll-app:installed:jvmJar UP-TO-DATE
> Task :reroll-app:desktop:compileKotlinJvm FROM-CACHE
> Task :reroll-app:desktop:compileJvmMainJava NO-SOURCE
> Task :reroll-app:desktop:jvmMainClasses UP-TO-DATE
> Task :reroll-app:desktop:jvmJar UP-TO-DATE
> Task :reroll-app:desktop:compileTestKotlinJvm FROM-CACHE
> Task :reroll-app:desktop:compileJvmTestJava NO-SOURCE
> Task :reroll-app:desktop:jvmTestClasses UP-TO-DATE
> Task :reroll-app:desktop:jvmTest UP-TO-DATE
> Task :reroll-app:desktop:createDistributableImpl UP-TO-DATE
> Task :reroll-app:desktop:createDistributable UP-TO-DATE
> Task :reroll-adapters:input:ui-compose:compileTestKotlinJvm FROM-CACHE
> Task :reroll-adapters:input:ui-compose:compileJvmTestJava NO-SOURCE
> Task :reroll-adapters:input:ui-compose:jvmTestClasses UP-TO-DATE
> Task :reroll-adapters:input:ui-compose:jvmTest UP-TO-DATE
> Task :reroll-adapters:input:ui-compose:finalizeTestRoborazziJvm SKIPPED

BUILD SUCCESSFUL in 10s
100 actionable tasks: 23 executed, 23 from cache, 54 up-to-date
Consider enabling configuration cache to speed up this build: https://docs.gradle.org/9.9.4/userguide/configuration_cache_enabling.html
```

## Run 15

Command: `PATH="$HOME/.nvm/versions/node/v26.13.0/bin:$PATH" npm run typecheck && PATH="$HOME/.nvm/versions/node/v26.13.0/bin:$PATH" npm run lint && PATH="$HOME/.nvm/versions/node/v26.13.0/bin:$PATH" npm run format:check && PATH="$HOME/.nvm/versions/node/v26.13.0/bin:$PATH" npm run check-pack:fixtures && cd kotlin && ./gradlew :reroll-app:desktop:checkNotices :reroll-application:usecase:jvmTest :reroll-adapters:output:github-releases:jvmTest :reroll-adapters:output:save-json:jvmTest :reroll-adapters:output:content-yaml:jvmTest :reroll-adapters:input:ui-compose:jvmTest :reroll-app:desktop:jvmTest :reroll-app:desktop:createDistributable`

End of the output:

```
mpPartiallyResolvedDependenciesChecker
> Task :reroll-fixtures:system-d6:kmpPartiallyResolvedDependenciesChecker
> Task :reroll-domain:run:kmpPartiallyResolvedDependenciesChecker
> Task :reroll-adapters:output:save:kmpPartiallyResolvedDependenciesChecker
> Task :reroll-adapters:output:content-yaml:kmpPartiallyResolvedDependenciesChecker
> Task :reroll-application:port:kmpPartiallyResolvedDependenciesChecker
> Task :reroll-domain:story:kmpPartiallyResolvedDependenciesChecker
> Task :reroll-adapters:output:save-json:kmpPartiallyResolvedDependenciesChecker
> Task :reroll-fixtures:test-kit:kmpPartiallyResolvedDependenciesChecker
> Task :reroll-adapters:output:github-releases:kmpPartiallyResolvedDependenciesChecker
> Task :reroll-domain:run:checkKotlinGradlePluginConfigurationErrors SKIPPED
> Task :reroll-fixtures:system-d6:checkKotlinGradlePluginConfigurationErrors SKIPPED
> Task :reroll-adapters:output:save:checkKotlinGradlePluginConfigurationErrors SKIPPED
> Task :reroll-application:usecase:checkKotlinGradlePluginConfigurationErrors SKIPPED
> Task :reroll-application:port:checkKotlinGradlePluginConfigurationErrors SKIPPED
> Task :reroll-adapters:output:content-yaml:checkKotlinGradlePluginConfigurationErrors SKIPPED
> Task :reroll-domain:kernel:checkKotlinGradlePluginConfigurationErrors SKIPPED
> Task :reroll-domain:story:checkKotlinGradlePluginConfigurationErrors SKIPPED
> Task :reroll-adapters:output:save-json:checkKotlinGradlePluginConfigurationErrors SKIPPED
> Task :reroll-fixtures:test-kit:checkKotlinGradlePluginConfigurationErrors SKIPPED
> Task :reroll-adapters:output:github-releases:checkKotlinGradlePluginConfigurationErrors SKIPPED
> Task :reroll-application:usecase:jvmProcessResources NO-SOURCE
> Task :reroll-adapters:output:content-yaml:jvmProcessResources NO-SOURCE
> Task :reroll-fixtures:system-d6:jvmProcessResources NO-SOURCE
> Task :reroll-adapters:output:github-releases:jvmProcessResources NO-SOURCE
> Task :reroll-adapters:output:save:jvmProcessResources NO-SOURCE
> Task :reroll-application:port:jvmProcessResources NO-SOURCE
> Task :reroll-domain:run:jvmProcessResources NO-SOURCE
> Task :reroll-domain:story:jvmProcessResources NO-SOURCE
> Task :reroll-fixtures:test-kit:jvmProcessResources NO-SOURCE
> Task :reroll-application:usecase:processJvmMainResources SKIPPED
> Task :reroll-fixtures:test-kit:processJvmMainResources SKIPPED
> Task :reroll-fixtures:system-d6:processJvmMainResources SKIPPED
> Task :reroll-adapters:output:save-json:jvmProcessResources NO-SOURCE
> Task :reroll-adapters:output:github-releases:processJvmMainResources SKIPPED
> Task :reroll-adapters:output:save-json:processJvmMainResources SKIPPED
> Task :reroll-domain:run:processJvmMainResources SKIPPED
> Task :reroll-domain:story:processJvmMainResources SKIPPED
> Task :reroll-adapters:output:content-yaml:processJvmMainResources SKIPPED
> Task :reroll-adapters:output:save:processJvmMainResources SKIPPED
> Task :reroll-application:port:processJvmMainResources SKIPPED
> Task :reroll-application:usecase:jvmTestProcessResources NO-SOURCE
> Task :reroll-adapters:output:save-json:jvmTestProcessResources NO-SOURCE
> Task :reroll-app:installed:kmpPartiallyResolvedDependenciesChecker
> Task :reroll-adapters:output:github-releases:jvmTestProcessResources NO-SOURCE
> Task :reroll-application:usecase:processJvmTestResources SKIPPED
> Task :reroll-adapters:output:dnd-view:kmpPartiallyResolvedDependenciesChecker
> Task :reroll-adapters:output:content-yaml:jvmTestProcessResources NO-SOURCE
> Task :reroll-plugins:dnd:kmpPartiallyResolvedDependenciesChecker
> Task :reroll-adapters:output:save-json:processJvmTestResources SKIPPED
> Task :reroll-adapters:output:dnd-files:kmpPartiallyResolvedDependenciesChecker
> Task :reroll-app:installed:checkKotlinGradlePluginConfigurationErrors SKIPPED
> Task :reroll-adapters:output:github-releases:processJvmTestResources SKIPPED
> Task :reroll-adapters:output:dnd-view:checkKotlinGradlePluginConfigurationErrors SKIPPED
> Task :reroll-plugins:dnd:checkKotlinGradlePluginConfigurationErrors SKIPPED
> Task :reroll-adapters:output:content-yaml:processJvmTestResources SKIPPED
> Task :reroll-adapters:output:dnd-files:checkKotlinGradlePluginConfigurationErrors SKIPPED
> Task :reroll-adapters:output:dnd-files:jvmProcessResources NO-SOURCE
> Task :reroll-app:installed:jvmProcessResources NO-SOURCE
> Task :reroll-plugins:dnd:jvmProcessResources NO-SOURCE
> Task :reroll-adapters:output:dnd-files:processJvmMainResources SKIPPED
> Task :reroll-plugins:dnd:processJvmMainResources SKIPPED
> Task :reroll-app:installed:processJvmMainResources SKIPPED
> Task :reroll-adapters:output:dnd-view:jvmProcessResources NO-SOURCE
> Task :reroll-adapters:output:dnd-view:processJvmMainResources SKIPPED
> Task :third-party:concentus:compileJava UP-TO-DATE
> Task :third-party:concentus:processResources NO-SOURCE
> Task :third-party:concentus:classes UP-TO-DATE
> Task :third-party:concentus:jar UP-TO-DATE
> Task :reroll-domain:kernel:compileKotlinJvm UP-TO-DATE
> Task :reroll-domain:kernel:compileJvmMainJava NO-SOURCE
> Task :reroll-domain:kernel:jvmProcessResources NO-SOURCE
> Task :reroll-domain:kernel:processJvmMainResources SKIPPED
> Task :reroll-domain:kernel:jvmMainClasses UP-TO-DATE
> Task :reroll-domain:kernel:jvmJar UP-TO-DATE
> Task :reroll-adapters:input:ui-compose:checkJvmMainComposeLibrariesCompatibility
> Task :reroll-adapters:input:ui-compose:kmpPartiallyResolvedDependenciesChecker
> Task :reroll-adapters:input:ui-compose:checkKotlinGradlePluginConfigurationErrors SKIPPED
> Task :reroll-adapters:input:ui-compose:convertXmlValueResourcesForCommonMain NO-SOURCE
> Task :reroll-adapters:input:ui-compose:copyNonXmlValueResourcesForCommonMain UP-TO-DATE
> Task :reroll-adapters:input:ui-compose:prepareComposeResourcesTaskForCommonMain UP-TO-DATE
> Task :reroll-adapters:input:ui-compose:generateResourceAccessorsForCommonMain UP-TO-DATE
> Task :reroll-adapters:input:ui-compose:convertXmlValueResourcesForJvmMain NO-SOURCE
> Task :reroll-adapters:input:ui-compose:copyNonXmlValueResourcesForJvmMain NO-SOURCE
> Task :reroll-adapters:input:ui-compose:prepareComposeResourcesTaskForJvmMain NO-SOURCE
> Task :reroll-adapters:input:ui-compose:generateResourceAccessorsForJvmMain NO-SOURCE
> Task :reroll-adapters:input:ui-compose:generateActualResourceCollectorsForJvmMain UP-TO-DATE
> Task :reroll-adapters:input:ui-compose:generateComposeResClass UP-TO-DATE
> Task :reroll-adapters:input:ui-compose:generateExpectResourceCollectorsForCommonMain UP-TO-DATE
> Task :reroll-fixtures:system-d6:compileKotlinJvm UP-TO-DATE
> Task :reroll-fixtures:system-d6:compileJvmMainJava NO-SOURCE
> Task :reroll-fixtures:system-d6:jvmMainClasses UP-TO-DATE
> Task :reroll-fixtures:system-d6:jvmJar UP-TO-DATE
> Task :reroll-adapters:input:ui-compose:checkJvmTestComposeLibrariesCompatibility
> Task :reroll-adapters:input:ui-compose:convertXmlValueResourcesForCommonTest NO-SOURCE
> Task :reroll-adapters:input:ui-compose:copyNonXmlValueResourcesForCommonTest NO-SOURCE
> Task :reroll-domain:story:compileKotlinJvm UP-TO-DATE
> Task :reroll-adapters:input:ui-compose:prepareComposeResourcesTaskForCommonTest NO-SOURCE
> Task :reroll-adapters:input:ui-compose:generateResourceAccessorsForCommonTest NO-SOURCE
> Task :reroll-adapters:input:ui-compose:convertXmlValueResourcesForJvmTest NO-SOURCE
> Task :reroll-domain:story:compileJvmMainJava NO-SOURCE
> Task :reroll-adapters:input:ui-compose:copyNonXmlValueResourcesForJvmTest NO-SOURCE
> Task :reroll-domain:story:jvmMainClasses UP-TO-DATE
> Task :reroll-adapters:input:ui-compose:prepareComposeResourcesTaskForJvmTest NO-SOURCE
> Task :reroll-domain:story:jvmJar UP-TO-DATE
> Task :reroll-adapters:input:ui-compose:generateResourceAccessorsForJvmTest NO-SOURCE
> Task :reroll-adapters:input:ui-compose:assembleJvmMainResources UP-TO-DATE
> Task :reroll-adapters:input:ui-compose:jvmProcessResources UP-TO-DATE
> Task :reroll-adapters:input:ui-compose:processJvmMainResources SKIPPED
> Task :reroll-adapters:input:ui-compose:assembleJvmTestResources UP-TO-DATE
> Task :reroll-adapters:input:ui-compose:jvmTestProcessResources UP-TO-DATE
> Task :reroll-adapters:input:ui-compose:processJvmTestResources SKIPPED
> Task :reroll-domain:run:compileKotlinJvm UP-TO-DATE
> Task :reroll-domain:run:compileJvmMainJava NO-SOURCE
> Task :reroll-domain:run:jvmMainClasses UP-TO-DATE
> Task :reroll-domain:run:jvmJar UP-TO-DATE
> Task :reroll-app:desktop:checkNotices
> Task :reroll-app:desktop:checkJvmMainComposeLibrariesCompatibility
> Task :reroll-app:desktop:kmpPartiallyResolvedDependenciesChecker
> Task :reroll-app:desktop:checkKotlinGradlePluginConfigurationErrors SKIPPED
> Task :reroll-app:desktop:convertXmlValueResourcesForCommonMain NO-SOURCE
> Task :reroll-app:desktop:copyNonXmlValueResourcesForCommonMain NO-SOURCE
> Task :reroll-app:desktop:prepareComposeResourcesTaskForCommonMain NO-SOURCE
> Task :reroll-app:desktop:generateResourceAccessorsForCommonMain SKIPPED
> Task :reroll-app:desktop:convertXmlValueResourcesForJvmMain NO-SOURCE
> Task :reroll-app:desktop:copyNonXmlValueResourcesForJvmMain NO-SOURCE
> Task :reroll-app:desktop:prepareComposeResourcesTaskForJvmMain NO-SOURCE
> Task :reroll-app:desktop:generateResourceAccessorsForJvmMain SKIPPED
> Task :reroll-app:desktop:generateActualResourceCollectorsForJvmMain SKIPPED
> Task :reroll-app:desktop:generateComposeResClass SKIPPED
> Task :reroll-app:desktop:generateExpectResourceCollectorsForCommonMain SKIPPED
> Task :reroll-app:desktop:checkJvmTestComposeLibrariesCompatibility
> Task :reroll-app:desktop:convertXmlValueResourcesForCommonTest NO-SOURCE
> Task :reroll-app:desktop:copyNonXmlValueResourcesForCommonTest NO-SOURCE
> Task :reroll-app:desktop:prepareComposeResourcesTaskForCommonTest NO-SOURCE
> Task :reroll-app:desktop:generateResourceAccessorsForCommonTest SKIPPED
> Task :reroll-app:desktop:convertXmlValueResourcesForJvmTest NO-SOURCE
> Task :reroll-app:desktop:copyNonXmlValueResourcesForJvmTest NO-SOURCE
> Task :reroll-app:desktop:prepareComposeResourcesTaskForJvmTest NO-SOURCE
> Task :reroll-app:desktop:generateResourceAccessorsForJvmTest SKIPPED
> Task :reroll-app:desktop:assembleJvmMainResources UP-TO-DATE
> Task :reroll-app:desktop:jvmProcessResources UP-TO-DATE
> Task :reroll-app:desktop:processJvmMainResources SKIPPED
> Task :reroll-app:desktop:assembleJvmTestResources UP-TO-DATE
> Task :reroll-app:desktop:jvmTestProcessResources UP-TO-DATE
> Task :reroll-app:desktop:processJvmTestResources SKIPPED
> Task :reroll-application:port:compileKotlinJvm UP-TO-DATE
> Task :reroll-application:port:compileJvmMainJava NO-SOURCE
> Task :reroll-application:port:jvmMainClasses UP-TO-DATE
> Task :reroll-application:port:jvmJar UP-TO-DATE
> Task :reroll-app:desktop:packs UP-TO-DATE
> Task :reroll-adapters:output:github-releases:compileKotlinJvm UP-TO-DATE
> Task :reroll-adapters:output:github-releases:compileJvmMainJava NO-SOURCE
> Task :reroll-adapters:output:github-releases:jvmMainClasses UP-TO-DATE
> Task :reroll-adapters:output:github-releases:jvmJar UP-TO-DATE
> Task :reroll-adapters:output:save:compileKotlinJvm UP-TO-DATE
> Task :reroll-adapters:output:save:compileJvmMainJava NO-SOURCE
> Task :reroll-adapters:output:save:jvmMainClasses UP-TO-DATE
> Task :reroll-adapters:output:save:jvmJar UP-TO-DATE
> Task :reroll-application:usecase:compileKotlinJvm UP-TO-DATE
> Task :reroll-application:usecase:compileJvmMainJava NO-SOURCE
> Task :reroll-plugins:dnd:compileKotlinJvm UP-TO-DATE
> Task :reroll-application:usecase:jvmMainClasses UP-TO-DATE
> Task :reroll-plugins:dnd:compileJvmMainJava NO-SOURCE
> Task :reroll-plugins:dnd:jvmMainClasses UP-TO-DATE
> Task :reroll-app:desktop:checkRuntime UP-TO-DATE
> Task :reroll-application:usecase:jvmJar UP-TO-DATE
> Task :reroll-plugins:dnd:jvmJar UP-TO-DATE
> Task :reroll-app:desktop:createRuntimeImage UP-TO-DATE
> Task :reroll-app:desktop:prepareAppResources UP-TO-DATE
> Task :reroll-app:desktop:unpackDefaultComposeDesktopJvmApplicationResources UP-TO-DATE
> Task :reroll-adapters:output:save-json:compileKotlinJvm UP-TO-DATE
> Task :reroll-adapters:output:save-json:compileJvmMainJava NO-SOURCE
> Task :reroll-adapters:output:save-json:jvmMainClasses UP-TO-DATE
> Task :reroll-adapters:output:save-json:jvmJar UP-TO-DATE
> Task :reroll-fixtures:test-kit:compileKotlinJvm UP-TO-DATE
> Task :reroll-fixtures:test-kit:compileJvmMainJava NO-SOURCE
> Task :reroll-fixtures:test-kit:jvmMainClasses UP-TO-DATE
> Task :reroll-fixtures:test-kit:jvmJar UP-TO-DATE
> Task :reroll-adapters:output:content-yaml:compileKotlinJvm UP-TO-DATE
> Task :reroll-adapters:output:content-yaml:compileJvmMainJava NO-SOURCE
> Task :reroll-adapters:output:content-yaml:jvmMainClasses UP-TO-DATE
> Task :reroll-adapters:output:content-yaml:jvmJar UP-TO-DATE
> Task :reroll-adapters:output:dnd-view:compileKotlinJvm UP-TO-DATE
> Task :reroll-adapters:output:dnd-view:compileJvmMainJava NO-SOURCE
> Task :reroll-adapters:output:dnd-view:jvmMainClasses UP-TO-DATE
> Task :reroll-adapters:output:dnd-view:jvmJar UP-TO-DATE
> Task :reroll-adapters:output:save-json:compileTestKotlinJvm UP-TO-DATE
> Task :reroll-adapters:output:save-json:compileJvmTestJava NO-SOURCE
> Task :reroll-adapters:output:save-json:jvmTestClasses UP-TO-DATE
> Task :reroll-adapters:output:save-json:jvmTest UP-TO-DATE
> Task :reroll-adapters:output:github-releases:compileTestKotlinJvm UP-TO-DATE
> Task :reroll-adapters:output:github-releases:compileJvmTestJava NO-SOURCE
> Task :reroll-adapters:output:github-releases:jvmTestClasses UP-TO-DATE
> Task :reroll-application:usecase:compileTestKotlinJvm UP-TO-DATE
> Task :reroll-application:usecase:compileJvmTestJava NO-SOURCE
> Task :reroll-application:usecase:jvmTestClasses UP-TO-DATE
> Task :reroll-adapters:output:content-yaml:compileTestKotlinJvm UP-TO-DATE
> Task :reroll-adapters:output:content-yaml:compileJvmTestJava NO-SOURCE
> Task :reroll-adapters:output:content-yaml:jvmTestClasses UP-TO-DATE
> Task :reroll-adapters:output:github-releases:jvmTest UP-TO-DATE
> Task :reroll-application:usecase:jvmTest UP-TO-DATE
> Task :reroll-adapters:output:content-yaml:jvmTest UP-TO-DATE
> Task :reroll-adapters:input:ui-compose:compileKotlinJvm UP-TO-DATE
> Task :reroll-adapters:input:ui-compose:compileJvmMainJava NO-SOURCE
> Task :reroll-adapters:output:dnd-files:compileKotlinJvm UP-TO-DATE
> Task :reroll-adapters:input:ui-compose:jvmMainClasses UP-TO-DATE
> Task :reroll-adapters:output:dnd-files:compileJvmMainJava NO-SOURCE
> Task :reroll-adapters:output:dnd-files:jvmMainClasses UP-TO-DATE
> Task :reroll-adapters:input:ui-compose:jvmJar UP-TO-DATE
> Task :reroll-adapters:output:dnd-files:jvmJar UP-TO-DATE
> Task :reroll-app:installed:compileKotlinJvm UP-TO-DATE
> Task :reroll-app:installed:compileJvmMainJava NO-SOURCE
> Task :reroll-app:installed:jvmMainClasses UP-TO-DATE
> Task :reroll-app:installed:jvmJar UP-TO-DATE
> Task :reroll-app:desktop:compileKotlinJvm UP-TO-DATE
> Task :reroll-app:desktop:compileJvmMainJava NO-SOURCE
> Task :reroll-app:desktop:jvmMainClasses UP-TO-DATE
> Task :reroll-app:desktop:jvmJar UP-TO-DATE
> Task :reroll-adapters:input:ui-compose:compileTestKotlinJvm UP-TO-DATE
> Task :reroll-adapters:input:ui-compose:compileJvmTestJava NO-SOURCE
> Task :reroll-adapters:input:ui-compose:jvmTestClasses UP-TO-DATE
> Task :reroll-app:desktop:compileTestKotlinJvm UP-TO-DATE
> Task :reroll-app:desktop:compileJvmTestJava NO-SOURCE
> Task :reroll-app:desktop:jvmTestClasses UP-TO-DATE
> Task :reroll-app:desktop:jvmTest UP-TO-DATE
> Task :reroll-app:desktop:createDistributableImpl UP-TO-DATE
> Task :reroll-app:desktop:createDistributable UP-TO-DATE
> Task :reroll-adapters:input:ui-compose:jvmTest UP-TO-DATE
> Task :reroll-adapters:input:ui-compose:finalizeTestRoborazziJvm SKIPPED

BUILD SUCCESSFUL in 13s
100 actionable tasks: 23 executed, 77 up-to-date
Consider enabling configuration cache to speed up this build: https://docs.gradle.org/9.9.4/userguide/configuration_cache_enabling.html
```

## Run 16

Command: `PATH="$HOME/.nvm/versions/node/v26.13.0/bin:$PATH" npm run typecheck && PATH="$HOME/.nvm/versions/node/v26.13.0/bin:$PATH" npm run lint && PATH="$HOME/.nvm/versions/node/v26.13.0/bin:$PATH" npm run format:check && PATH="$HOME/.nvm/versions/node/v26.13.0/bin:$PATH" npm run check-pack:fixtures && cd kotlin && ./gradlew :reroll-app:desktop:checkNotices :reroll-application:usecase:jvmTest :reroll-adapters:output:github-releases:jvmTest :reroll-adapters:output:save-json:jvmTest :reroll-adapters:output:content-yaml:jvmTest :reroll-adapters:input:ui-compose:jvmTest :reroll-app:desktop:jvmTest :reroll-app:desktop:createDistributable`

End of the output:

```
esolvedDependenciesChecker
> Task :reroll-adapters:output:save:checkKotlinGradlePluginConfigurationErrors SKIPPED
> Task :reroll-fixtures:system-d6:kmpPartiallyResolvedDependenciesChecker
> Task :reroll-application:port:kmpPartiallyResolvedDependenciesChecker
> Task :reroll-adapters:output:content-yaml:kmpPartiallyResolvedDependenciesChecker
> Task :reroll-adapters:output:content-yaml:checkKotlinGradlePluginConfigurationErrors SKIPPED
> Task :reroll-domain:run:checkKotlinGradlePluginConfigurationErrors SKIPPED
> Task :reroll-fixtures:test-kit:checkKotlinGradlePluginConfigurationErrors SKIPPED
> Task :reroll-fixtures:system-d6:checkKotlinGradlePluginConfigurationErrors SKIPPED
> Task :reroll-domain:kernel:checkKotlinGradlePluginConfigurationErrors SKIPPED
> Task :reroll-application:usecase:checkKotlinGradlePluginConfigurationErrors SKIPPED
> Task :reroll-domain:story:checkKotlinGradlePluginConfigurationErrors SKIPPED
> Task :reroll-adapters:output:save-json:checkKotlinGradlePluginConfigurationErrors SKIPPED
> Task :reroll-adapters:output:github-releases:checkKotlinGradlePluginConfigurationErrors SKIPPED
> Task :reroll-application:port:checkKotlinGradlePluginConfigurationErrors SKIPPED
> Task :reroll-fixtures:test-kit:jvmProcessResources NO-SOURCE
> Task :reroll-domain:run:jvmProcessResources NO-SOURCE
> Task :reroll-fixtures:test-kit:processJvmMainResources SKIPPED
> Task :reroll-application:usecase:jvmProcessResources NO-SOURCE
> Task :reroll-adapters:output:save:jvmProcessResources NO-SOURCE
> Task :reroll-application:usecase:processJvmMainResources SKIPPED
> Task :reroll-adapters:output:save-json:jvmProcessResources NO-SOURCE
> Task :reroll-adapters:output:save-json:processJvmMainResources SKIPPED
> Task :reroll-application:port:jvmProcessResources NO-SOURCE
> Task :reroll-adapters:output:content-yaml:jvmProcessResources NO-SOURCE
> Task :reroll-domain:run:processJvmMainResources SKIPPED
> Task :reroll-adapters:output:github-releases:jvmProcessResources NO-SOURCE
> Task :reroll-application:port:processJvmMainResources SKIPPED
> Task :reroll-fixtures:system-d6:jvmProcessResources NO-SOURCE
> Task :reroll-domain:story:jvmProcessResources NO-SOURCE
> Task :reroll-adapters:output:save:processJvmMainResources SKIPPED
> Task :reroll-adapters:output:content-yaml:processJvmMainResources SKIPPED
> Task :reroll-adapters:output:github-releases:processJvmMainResources SKIPPED
> Task :reroll-fixtures:system-d6:processJvmMainResources SKIPPED
> Task :reroll-plugins:dnd:kmpPartiallyResolvedDependenciesChecker
> Task :reroll-plugins:dnd:checkKotlinGradlePluginConfigurationErrors SKIPPED
> Task :reroll-application:usecase:jvmTestProcessResources NO-SOURCE
> Task :reroll-adapters:output:save-json:jvmTestProcessResources NO-SOURCE
> Task :reroll-adapters:output:save-json:processJvmTestResources SKIPPED
> Task :reroll-application:usecase:processJvmTestResources SKIPPED
> Task :reroll-domain:story:processJvmMainResources SKIPPED
> Task :reroll-adapters:output:content-yaml:jvmTestProcessResources NO-SOURCE
> Task :reroll-app:installed:kmpPartiallyResolvedDependenciesChecker
> Task :reroll-app:installed:checkKotlinGradlePluginConfigurationErrors SKIPPED
> Task :reroll-adapters:output:github-releases:jvmTestProcessResources NO-SOURCE
> Task :reroll-adapters:output:github-releases:processJvmTestResources SKIPPED
> Task :reroll-adapters:output:dnd-view:kmpPartiallyResolvedDependenciesChecker
> Task :reroll-adapters:output:dnd-view:checkKotlinGradlePluginConfigurationErrors SKIPPED
> Task :reroll-adapters:output:dnd-files:kmpPartiallyResolvedDependenciesChecker
> Task :reroll-adapters:output:dnd-files:checkKotlinGradlePluginConfigurationErrors SKIPPED
> Task :reroll-adapters:output:content-yaml:processJvmTestResources SKIPPED
> Task :reroll-adapters:output:dnd-view:jvmProcessResources NO-SOURCE
> Task :reroll-adapters:output:dnd-view:processJvmMainResources SKIPPED
> Task :reroll-plugins:dnd:jvmProcessResources NO-SOURCE
> Task :reroll-plugins:dnd:processJvmMainResources SKIPPED
> Task :reroll-app:installed:jvmProcessResources NO-SOURCE
> Task :reroll-app:installed:processJvmMainResources SKIPPED
> Task :reroll-adapters:output:dnd-files:jvmProcessResources NO-SOURCE
> Task :reroll-adapters:output:dnd-files:processJvmMainResources SKIPPED
> Task :reroll-adapters:input:ui-compose:checkJvmMainComposeLibrariesCompatibility
> Task :reroll-adapters:input:ui-compose:kmpPartiallyResolvedDependenciesChecker
> Task :reroll-adapters:input:ui-compose:checkKotlinGradlePluginConfigurationErrors SKIPPED
> Task :reroll-adapters:input:ui-compose:convertXmlValueResourcesForCommonMain NO-SOURCE
> Task :third-party:concentus:compileJava UP-TO-DATE
> Task :third-party:concentus:processResources NO-SOURCE
> Task :third-party:concentus:classes UP-TO-DATE
> Task :third-party:concentus:jar UP-TO-DATE
> Task :reroll-adapters:input:ui-compose:copyNonXmlValueResourcesForCommonMain UP-TO-DATE
> Task :reroll-adapters:input:ui-compose:prepareComposeResourcesTaskForCommonMain UP-TO-DATE
> Task :reroll-adapters:input:ui-compose:generateResourceAccessorsForCommonMain UP-TO-DATE
> Task :reroll-adapters:input:ui-compose:convertXmlValueResourcesForJvmMain NO-SOURCE
> Task :reroll-adapters:input:ui-compose:copyNonXmlValueResourcesForJvmMain NO-SOURCE
> Task :reroll-adapters:input:ui-compose:prepareComposeResourcesTaskForJvmMain NO-SOURCE
> Task :reroll-adapters:input:ui-compose:generateResourceAccessorsForJvmMain NO-SOURCE
> Task :reroll-adapters:input:ui-compose:generateActualResourceCollectorsForJvmMain UP-TO-DATE
> Task :reroll-adapters:input:ui-compose:generateComposeResClass UP-TO-DATE
> Task :reroll-adapters:input:ui-compose:generateExpectResourceCollectorsForCommonMain UP-TO-DATE
> Task :reroll-adapters:input:ui-compose:checkJvmTestComposeLibrariesCompatibility
> Task :reroll-adapters:input:ui-compose:convertXmlValueResourcesForCommonTest NO-SOURCE
> Task :reroll-adapters:input:ui-compose:copyNonXmlValueResourcesForCommonTest NO-SOURCE
> Task :reroll-adapters:input:ui-compose:prepareComposeResourcesTaskForCommonTest NO-SOURCE
> Task :reroll-adapters:input:ui-compose:generateResourceAccessorsForCommonTest NO-SOURCE
> Task :reroll-adapters:input:ui-compose:convertXmlValueResourcesForJvmTest NO-SOURCE
> Task :reroll-adapters:input:ui-compose:copyNonXmlValueResourcesForJvmTest NO-SOURCE
> Task :reroll-adapters:input:ui-compose:prepareComposeResourcesTaskForJvmTest NO-SOURCE
> Task :reroll-adapters:input:ui-compose:generateResourceAccessorsForJvmTest NO-SOURCE
> Task :reroll-adapters:input:ui-compose:assembleJvmMainResources UP-TO-DATE
> Task :reroll-adapters:input:ui-compose:jvmProcessResources UP-TO-DATE
> Task :reroll-adapters:input:ui-compose:processJvmMainResources SKIPPED
> Task :reroll-adapters:input:ui-compose:assembleJvmTestResources UP-TO-DATE
> Task :reroll-adapters:input:ui-compose:jvmTestProcessResources UP-TO-DATE
> Task :reroll-adapters:input:ui-compose:processJvmTestResources SKIPPED
> Task :reroll-app:desktop:checkNotices
> Task :reroll-app:desktop:checkJvmMainComposeLibrariesCompatibility
> Task :reroll-app:desktop:kmpPartiallyResolvedDependenciesChecker
> Task :reroll-app:desktop:checkKotlinGradlePluginConfigurationErrors SKIPPED
> Task :reroll-app:desktop:convertXmlValueResourcesForCommonMain NO-SOURCE
> Task :reroll-app:desktop:copyNonXmlValueResourcesForCommonMain NO-SOURCE
> Task :reroll-app:desktop:prepareComposeResourcesTaskForCommonMain NO-SOURCE
> Task :reroll-app:desktop:generateResourceAccessorsForCommonMain SKIPPED
> Task :reroll-app:desktop:convertXmlValueResourcesForJvmMain NO-SOURCE
> Task :reroll-app:desktop:copyNonXmlValueResourcesForJvmMain NO-SOURCE
> Task :reroll-app:desktop:prepareComposeResourcesTaskForJvmMain NO-SOURCE
> Task :reroll-app:desktop:generateResourceAccessorsForJvmMain SKIPPED
> Task :reroll-app:desktop:generateActualResourceCollectorsForJvmMain SKIPPED
> Task :reroll-app:desktop:generateComposeResClass SKIPPED
> Task :reroll-app:desktop:generateExpectResourceCollectorsForCommonMain SKIPPED
> Task :reroll-app:desktop:checkJvmTestComposeLibrariesCompatibility
> Task :reroll-app:desktop:convertXmlValueResourcesForCommonTest NO-SOURCE
> Task :reroll-app:desktop:copyNonXmlValueResourcesForCommonTest NO-SOURCE
> Task :reroll-app:desktop:prepareComposeResourcesTaskForCommonTest NO-SOURCE
> Task :reroll-app:desktop:generateResourceAccessorsForCommonTest SKIPPED
> Task :reroll-domain:kernel:compileKotlinJvm FROM-CACHE
> Task :reroll-domain:kernel:compileJvmMainJava NO-SOURCE
> Task :reroll-app:desktop:convertXmlValueResourcesForJvmTest NO-SOURCE
> Task :reroll-app:desktop:copyNonXmlValueResourcesForJvmTest NO-SOURCE
> Task :reroll-domain:kernel:jvmProcessResources NO-SOURCE
> Task :reroll-domain:kernel:processJvmMainResources SKIPPED
> Task :reroll-app:desktop:prepareComposeResourcesTaskForJvmTest NO-SOURCE
> Task :reroll-domain:kernel:jvmMainClasses UP-TO-DATE
> Task :reroll-app:desktop:generateResourceAccessorsForJvmTest SKIPPED
> Task :reroll-app:desktop:assembleJvmMainResources UP-TO-DATE
> Task :reroll-domain:kernel:jvmJar UP-TO-DATE
> Task :reroll-app:desktop:jvmProcessResources UP-TO-DATE
> Task :reroll-app:desktop:processJvmMainResources SKIPPED
> Task :reroll-app:desktop:assembleJvmTestResources UP-TO-DATE
> Task :reroll-app:desktop:jvmTestProcessResources UP-TO-DATE
> Task :reroll-app:desktop:processJvmTestResources SKIPPED
> Task :reroll-app:desktop:packs UP-TO-DATE
> Task :reroll-fixtures:system-d6:compileKotlinJvm FROM-CACHE
> Task :reroll-fixtures:system-d6:compileJvmMainJava NO-SOURCE
> Task :reroll-fixtures:system-d6:jvmMainClasses UP-TO-DATE
> Task :reroll-fixtures:system-d6:jvmJar UP-TO-DATE
> Task :reroll-app:desktop:checkRuntime UP-TO-DATE
> Task :reroll-app:desktop:createRuntimeImage UP-TO-DATE
> Task :reroll-domain:story:compileKotlinJvm FROM-CACHE
> Task :reroll-domain:story:compileJvmMainJava NO-SOURCE
> Task :reroll-domain:story:jvmMainClasses UP-TO-DATE
> Task :reroll-domain:story:jvmJar UP-TO-DATE
> Task :reroll-app:desktop:prepareAppResources UP-TO-DATE
> Task :reroll-app:desktop:unpackDefaultComposeDesktopJvmApplicationResources UP-TO-DATE
> Task :reroll-domain:run:compileKotlinJvm FROM-CACHE
> Task :reroll-domain:run:compileJvmMainJava NO-SOURCE
> Task :reroll-domain:run:jvmMainClasses UP-TO-DATE
> Task :reroll-domain:run:jvmJar UP-TO-DATE
> Task :reroll-plugins:dnd:compileKotlinJvm FROM-CACHE
> Task :reroll-plugins:dnd:compileJvmMainJava NO-SOURCE
> Task :reroll-plugins:dnd:jvmMainClasses UP-TO-DATE
> Task :reroll-plugins:dnd:jvmJar UP-TO-DATE
> Task :reroll-application:port:compileKotlinJvm
> Task :reroll-application:port:compileJvmMainJava NO-SOURCE
> Task :reroll-application:port:jvmMainClasses
> Task :reroll-application:port:jvmJar UP-TO-DATE
> Task :reroll-fixtures:test-kit:compileKotlinJvm FROM-CACHE
> Task :reroll-fixtures:test-kit:compileJvmMainJava NO-SOURCE
> Task :reroll-fixtures:test-kit:jvmMainClasses UP-TO-DATE
> Task :reroll-application:usecase:compileKotlinJvm FROM-CACHE
> Task :reroll-fixtures:test-kit:jvmJar UP-TO-DATE
> Task :reroll-application:usecase:compileJvmMainJava NO-SOURCE
> Task :reroll-application:usecase:jvmMainClasses UP-TO-DATE
> Task :reroll-application:usecase:jvmJar UP-TO-DATE
> Task :reroll-adapters:output:save:compileKotlinJvm FROM-CACHE
> Task :reroll-adapters:output:save:compileJvmMainJava NO-SOURCE
> Task :reroll-adapters:output:save:jvmMainClasses UP-TO-DATE
> Task :reroll-adapters:output:save:jvmJar UP-TO-DATE
> Task :reroll-adapters:output:dnd-view:compileKotlinJvm FROM-CACHE
> Task :reroll-adapters:output:dnd-view:compileJvmMainJava NO-SOURCE
> Task :reroll-adapters:output:dnd-view:jvmMainClasses UP-TO-DATE
> Task :reroll-adapters:output:dnd-view:jvmJar UP-TO-DATE
> Task :reroll-application:usecase:compileTestKotlinJvm UP-TO-DATE
> Task :reroll-application:usecase:compileJvmTestJava NO-SOURCE
> Task :reroll-application:usecase:jvmTestClasses UP-TO-DATE
> Task :reroll-application:usecase:jvmTest UP-TO-DATE
> Task :reroll-adapters:output:save-json:compileKotlinJvm FROM-CACHE
> Task :reroll-adapters:output:save-json:compileJvmMainJava NO-SOURCE
> Task :reroll-adapters:output:save-json:jvmMainClasses UP-TO-DATE
> Task :reroll-adapters:output:save-json:jvmJar UP-TO-DATE
> Task :reroll-adapters:output:save-json:compileTestKotlinJvm UP-TO-DATE
> Task :reroll-adapters:output:save-json:compileJvmTestJava NO-SOURCE
> Task :reroll-adapters:output:save-json:jvmTestClasses UP-TO-DATE
> Task :reroll-adapters:output:save-json:jvmTest UP-TO-DATE
> Task :reroll-adapters:output:content-yaml:compileKotlinJvm FROM-CACHE
> Task :reroll-adapters:output:content-yaml:compileJvmMainJava NO-SOURCE
> Task :reroll-adapters:output:content-yaml:jvmMainClasses UP-TO-DATE
> Task :reroll-adapters:output:content-yaml:jvmJar UP-TO-DATE
> Task :reroll-adapters:output:content-yaml:compileTestKotlinJvm UP-TO-DATE
> Task :reroll-adapters:output:content-yaml:compileJvmTestJava NO-SOURCE
> Task :reroll-adapters:output:content-yaml:jvmTestClasses UP-TO-DATE
> Task :reroll-adapters:output:content-yaml:jvmTest UP-TO-DATE
> Task :reroll-adapters:input:ui-compose:compileKotlinJvm FROM-CACHE
> Task :reroll-adapters:input:ui-compose:compileJvmMainJava NO-SOURCE
> Task :reroll-adapters:input:ui-compose:jvmMainClasses UP-TO-DATE
> Task :reroll-adapters:input:ui-compose:jvmJar UP-TO-DATE
> Task :reroll-adapters:output:dnd-files:compileKotlinJvm FROM-CACHE
> Task :reroll-adapters:output:dnd-files:compileJvmMainJava NO-SOURCE
> Task :reroll-adapters:output:dnd-files:jvmMainClasses UP-TO-DATE
> Task :reroll-adapters:output:dnd-files:jvmJar UP-TO-DATE
> Task :reroll-adapters:input:ui-compose:compileTestKotlinJvm UP-TO-DATE
> Task :reroll-adapters:input:ui-compose:compileJvmTestJava NO-SOURCE
> Task :reroll-adapters:input:ui-compose:jvmTestClasses UP-TO-DATE
> Task :reroll-app:installed:compileKotlinJvm FROM-CACHE
> Task :reroll-app:installed:compileJvmMainJava NO-SOURCE
> Task :reroll-app:installed:jvmMainClasses UP-TO-DATE
> Task :reroll-app:installed:jvmJar UP-TO-DATE
> Task :reroll-adapters:input:ui-compose:jvmTest UP-TO-DATE
> Task :reroll-adapters:input:ui-compose:finalizeTestRoborazziJvm SKIPPED
> Task :reroll-adapters:output:github-releases:compileKotlinJvm
> Task :reroll-adapters:output:github-releases:compileJvmMainJava NO-SOURCE
> Task :reroll-adapters:output:github-releases:jvmMainClasses
> Task :reroll-adapters:output:github-releases:jvmJar UP-TO-DATE
> Task :reroll-adapters:output:github-releases:compileTestKotlinJvm FROM-CACHE
> Task :reroll-adapters:output:github-releases:compileJvmTestJava NO-SOURCE
> Task :reroll-adapters:output:github-releases:jvmTestClasses UP-TO-DATE
> Task :reroll-adapters:output:github-releases:jvmTest UP-TO-DATE
> Task :reroll-app:desktop:compileKotlinJvm
> Task :reroll-app:desktop:compileJvmMainJava NO-SOURCE
> Task :reroll-app:desktop:jvmMainClasses
> Task :reroll-app:desktop:jvmJar UP-TO-DATE
> Task :reroll-app:desktop:compileTestKotlinJvm UP-TO-DATE
> Task :reroll-app:desktop:compileJvmTestJava NO-SOURCE
> Task :reroll-app:desktop:jvmTestClasses UP-TO-DATE

> Task :reroll-app:desktop:jvmTest
NOTE: Picked up JDK_JAVA_OPTIONS: -Duser.home=/Users/yonatankarp-rudin/.sdlcopilot/check-home -Djava.io.tmpdir=/Users/yonatankarp-rudin/.sdlcopilot/check-home/tmp -Djava.awt.headless=true
Picked up JAVA_TOOL_OPTIONS: -javaagent:/Users/yonatankarp-rudin/Projects/SDLCopilot/node_modules/@anthropic-ai/sandbox-runtime/vendor/java-proxy-agent/srt-proxy-agent.jar -Djava.net.preferIPv4Stack=true

> Task :reroll-app:desktop:createDistributableImpl
The distribution is written to /Users/yonatankarp-rudin/.sdlcopilot/worktrees/t-mxx2q4vn-1a22/kotlin/reroll-app/desktop/build/compose/binaries/main/app

> Task :reroll-app:desktop:createDistributable

BUILD SUCCESSFUL in 36s
100 actionable tasks: 28 executed, 15 from cache, 57 up-to-date
Consider enabling configuration cache to speed up this build: https://docs.gradle.org/9.9.4/userguide/configuration_cache_enabling.html
```

## Run 17

Command: `PATH="$HOME/.nvm/versions/node/v26.13.0/bin:$PATH" npm run typecheck && PATH="$HOME/.nvm/versions/node/v26.13.0/bin:$PATH" npm run lint && PATH="$HOME/.nvm/versions/node/v26.13.0/bin:$PATH" npm run format:check && PATH="$HOME/.nvm/versions/node/v26.13.0/bin:$PATH" npm run check-pack:fixtures && cd kotlin && ./gradlew :reroll-app:desktop:checkNotices :reroll-application:usecase:jvmTest :reroll-adapters:output:github-releases:jvmTest :reroll-adapters:output:save-json:jvmTest :reroll-adapters:output:content-yaml:jvmTest :reroll-adapters:input:ui-compose:jvmTest :reroll-app:desktop:jvmTest :reroll-app:desktop:createDistributable`

End of the output:

```

> Task :reroll-adapters:output:content-yaml:jvmProcessResources NO-SOURCE
> Task :reroll-application:port:jvmProcessResources NO-SOURCE
> Task :reroll-domain:story:jvmProcessResources NO-SOURCE
> Task :reroll-fixtures:test-kit:jvmProcessResources NO-SOURCE
> Task :reroll-adapters:output:save-json:jvmProcessResources NO-SOURCE
> Task :reroll-domain:run:jvmProcessResources NO-SOURCE
> Task :reroll-application:usecase:jvmProcessResources NO-SOURCE
> Task :reroll-adapters:output:save:processJvmMainResources SKIPPED
> Task :reroll-fixtures:system-d6:processJvmMainResources SKIPPED
> Task :reroll-adapters:output:save-json:processJvmMainResources SKIPPED
> Task :reroll-adapters:output:content-yaml:processJvmMainResources SKIPPED
> Task :reroll-domain:run:processJvmMainResources SKIPPED
> Task :reroll-application:port:processJvmMainResources SKIPPED
> Task :reroll-domain:story:processJvmMainResources SKIPPED
> Task :reroll-fixtures:test-kit:processJvmMainResources SKIPPED
> Task :reroll-application:usecase:processJvmMainResources SKIPPED
> Task :reroll-adapters:output:github-releases:jvmTestProcessResources NO-SOURCE
> Task :reroll-plugins:dnd:kmpPartiallyResolvedDependenciesChecker
> Task :reroll-plugins:dnd:checkKotlinGradlePluginConfigurationErrors SKIPPED
> Task :reroll-adapters:output:save-json:jvmTestProcessResources NO-SOURCE
> Task :reroll-app:installed:kmpPartiallyResolvedDependenciesChecker
> Task :reroll-adapters:output:content-yaml:jvmTestProcessResources NO-SOURCE
> Task :reroll-adapters:output:github-releases:processJvmTestResources SKIPPED
> Task :reroll-adapters:output:dnd-view:kmpPartiallyResolvedDependenciesChecker
> Task :reroll-adapters:output:dnd-files:kmpPartiallyResolvedDependenciesChecker
> Task :reroll-adapters:output:content-yaml:processJvmTestResources SKIPPED
> Task :reroll-app:installed:checkKotlinGradlePluginConfigurationErrors SKIPPED
> Task :reroll-application:usecase:jvmTestProcessResources NO-SOURCE
> Task :reroll-adapters:output:save-json:processJvmTestResources SKIPPED
> Task :reroll-adapters:output:dnd-view:checkKotlinGradlePluginConfigurationErrors SKIPPED
> Task :reroll-adapters:output:dnd-files:checkKotlinGradlePluginConfigurationErrors SKIPPED
> Task :reroll-application:usecase:processJvmTestResources SKIPPED
> Task :reroll-plugins:dnd:jvmProcessResources NO-SOURCE
> Task :reroll-app:installed:jvmProcessResources NO-SOURCE
> Task :reroll-plugins:dnd:processJvmMainResources SKIPPED
> Task :reroll-app:installed:processJvmMainResources SKIPPED
> Task :reroll-adapters:output:dnd-view:jvmProcessResources NO-SOURCE
> Task :reroll-adapters:output:dnd-files:jvmProcessResources NO-SOURCE
> Task :reroll-adapters:output:dnd-view:processJvmMainResources SKIPPED
> Task :reroll-adapters:output:dnd-files:processJvmMainResources SKIPPED
> Task :third-party:concentus:compileJava UP-TO-DATE
> Task :third-party:concentus:processResources NO-SOURCE
> Task :third-party:concentus:classes UP-TO-DATE
> Task :third-party:concentus:jar UP-TO-DATE
> Task :reroll-adapters:input:ui-compose:checkJvmMainComposeLibrariesCompatibility
> Task :reroll-adapters:input:ui-compose:kmpPartiallyResolvedDependenciesChecker
> Task :reroll-adapters:input:ui-compose:checkKotlinGradlePluginConfigurationErrors SKIPPED
> Task :reroll-adapters:input:ui-compose:convertXmlValueResourcesForCommonMain NO-SOURCE
> Task :reroll-adapters:input:ui-compose:copyNonXmlValueResourcesForCommonMain UP-TO-DATE
> Task :reroll-adapters:input:ui-compose:prepareComposeResourcesTaskForCommonMain UP-TO-DATE
> Task :reroll-adapters:input:ui-compose:generateResourceAccessorsForCommonMain UP-TO-DATE
> Task :reroll-adapters:input:ui-compose:convertXmlValueResourcesForJvmMain NO-SOURCE
> Task :reroll-adapters:input:ui-compose:copyNonXmlValueResourcesForJvmMain NO-SOURCE
> Task :reroll-adapters:input:ui-compose:prepareComposeResourcesTaskForJvmMain NO-SOURCE
> Task :reroll-adapters:input:ui-compose:generateResourceAccessorsForJvmMain NO-SOURCE
> Task :reroll-adapters:input:ui-compose:generateActualResourceCollectorsForJvmMain UP-TO-DATE
> Task :reroll-adapters:input:ui-compose:generateComposeResClass UP-TO-DATE
> Task :reroll-adapters:input:ui-compose:generateExpectResourceCollectorsForCommonMain UP-TO-DATE
> Task :reroll-adapters:input:ui-compose:checkJvmTestComposeLibrariesCompatibility
> Task :reroll-adapters:input:ui-compose:convertXmlValueResourcesForCommonTest NO-SOURCE
> Task :reroll-adapters:input:ui-compose:copyNonXmlValueResourcesForCommonTest NO-SOURCE
> Task :reroll-adapters:input:ui-compose:prepareComposeResourcesTaskForCommonTest NO-SOURCE
> Task :reroll-adapters:input:ui-compose:generateResourceAccessorsForCommonTest NO-SOURCE
> Task :reroll-adapters:input:ui-compose:convertXmlValueResourcesForJvmTest NO-SOURCE
> Task :reroll-adapters:input:ui-compose:copyNonXmlValueResourcesForJvmTest NO-SOURCE
> Task :reroll-adapters:input:ui-compose:prepareComposeResourcesTaskForJvmTest NO-SOURCE
> Task :reroll-adapters:input:ui-compose:generateResourceAccessorsForJvmTest NO-SOURCE
> Task :reroll-adapters:input:ui-compose:assembleJvmMainResources UP-TO-DATE
> Task :reroll-adapters:input:ui-compose:jvmProcessResources UP-TO-DATE
> Task :reroll-adapters:input:ui-compose:processJvmMainResources SKIPPED
> Task :reroll-adapters:input:ui-compose:assembleJvmTestResources
> Task :reroll-adapters:input:ui-compose:jvmTestProcessResources UP-TO-DATE
> Task :reroll-adapters:input:ui-compose:processJvmTestResources SKIPPED
> Task :reroll-domain:kernel:compileKotlinJvm FROM-CACHE
> Task :reroll-domain:kernel:compileJvmMainJava NO-SOURCE
> Task :reroll-domain:kernel:jvmProcessResources NO-SOURCE
> Task :reroll-domain:kernel:processJvmMainResources SKIPPED
> Task :reroll-domain:kernel:jvmMainClasses UP-TO-DATE
> Task :reroll-domain:kernel:jvmJar UP-TO-DATE
> Task :reroll-app:desktop:checkNotices
> Task :reroll-app:desktop:checkJvmMainComposeLibrariesCompatibility
> Task :reroll-app:desktop:kmpPartiallyResolvedDependenciesChecker
> Task :reroll-app:desktop:checkKotlinGradlePluginConfigurationErrors SKIPPED
> Task :reroll-app:desktop:convertXmlValueResourcesForCommonMain NO-SOURCE
> Task :reroll-app:desktop:copyNonXmlValueResourcesForCommonMain NO-SOURCE
> Task :reroll-app:desktop:prepareComposeResourcesTaskForCommonMain NO-SOURCE
> Task :reroll-app:desktop:generateResourceAccessorsForCommonMain SKIPPED
> Task :reroll-app:desktop:convertXmlValueResourcesForJvmMain NO-SOURCE
> Task :reroll-app:desktop:copyNonXmlValueResourcesForJvmMain NO-SOURCE
> Task :reroll-app:desktop:prepareComposeResourcesTaskForJvmMain NO-SOURCE
> Task :reroll-app:desktop:generateResourceAccessorsForJvmMain SKIPPED
> Task :reroll-app:desktop:generateActualResourceCollectorsForJvmMain SKIPPED
> Task :reroll-app:desktop:generateComposeResClass SKIPPED
> Task :reroll-app:desktop:generateExpectResourceCollectorsForCommonMain SKIPPED
> Task :reroll-app:desktop:checkJvmTestComposeLibrariesCompatibility
> Task :reroll-app:desktop:convertXmlValueResourcesForCommonTest NO-SOURCE
> Task :reroll-app:desktop:copyNonXmlValueResourcesForCommonTest NO-SOURCE
> Task :reroll-app:desktop:prepareComposeResourcesTaskForCommonTest NO-SOURCE
> Task :reroll-app:desktop:generateResourceAccessorsForCommonTest SKIPPED
> Task :reroll-app:desktop:convertXmlValueResourcesForJvmTest NO-SOURCE
> Task :reroll-app:desktop:copyNonXmlValueResourcesForJvmTest NO-SOURCE
> Task :reroll-app:desktop:prepareComposeResourcesTaskForJvmTest NO-SOURCE
> Task :reroll-app:desktop:generateResourceAccessorsForJvmTest SKIPPED
> Task :reroll-app:desktop:assembleJvmMainResources UP-TO-DATE
> Task :reroll-app:desktop:jvmProcessResources UP-TO-DATE
> Task :reroll-app:desktop:processJvmMainResources SKIPPED
> Task :reroll-app:desktop:assembleJvmTestResources
> Task :reroll-app:desktop:jvmTestProcessResources UP-TO-DATE
> Task :reroll-app:desktop:processJvmTestResources SKIPPED
> Task :reroll-fixtures:system-d6:compileKotlinJvm FROM-CACHE
> Task :reroll-fixtures:system-d6:compileJvmMainJava NO-SOURCE
> Task :reroll-fixtures:system-d6:jvmMainClasses UP-TO-DATE
> Task :reroll-fixtures:system-d6:jvmJar UP-TO-DATE
> Task :reroll-domain:story:compileKotlinJvm FROM-CACHE
> Task :reroll-domain:story:compileJvmMainJava NO-SOURCE
> Task :reroll-domain:story:jvmMainClasses UP-TO-DATE
> Task :reroll-domain:story:jvmJar UP-TO-DATE
> Task :reroll-app:desktop:packs
> Task :reroll-domain:run:compileKotlinJvm FROM-CACHE
> Task :reroll-domain:run:compileJvmMainJava NO-SOURCE
> Task :reroll-domain:run:jvmMainClasses UP-TO-DATE
> Task :reroll-domain:run:jvmJar UP-TO-DATE
> Task :reroll-app:desktop:checkRuntime
> Task :reroll-app:desktop:createRuntimeImage
> Task :reroll-app:desktop:prepareAppResources
> Task :reroll-app:desktop:unpackDefaultComposeDesktopJvmApplicationResources
> Task :reroll-application:port:compileKotlinJvm
> Task :reroll-application:port:compileJvmMainJava NO-SOURCE
> Task :reroll-application:port:jvmMainClasses
> Task :reroll-application:port:jvmJar UP-TO-DATE
> Task :reroll-fixtures:test-kit:compileKotlinJvm
> Task :reroll-fixtures:test-kit:compileJvmMainJava NO-SOURCE
> Task :reroll-fixtures:test-kit:jvmMainClasses
> Task :reroll-fixtures:test-kit:jvmJar UP-TO-DATE
> Task :reroll-adapters:output:github-releases:compileKotlinJvm
> Task :reroll-adapters:output:github-releases:compileJvmMainJava NO-SOURCE
> Task :reroll-adapters:output:github-releases:jvmMainClasses
> Task :reroll-adapters:output:github-releases:jvmJar UP-TO-DATE
> Task :reroll-application:usecase:compileKotlinJvm
> Task :reroll-application:usecase:compileJvmMainJava NO-SOURCE
> Task :reroll-application:usecase:jvmMainClasses
> Task :reroll-application:usecase:jvmJar UP-TO-DATE
> Task :reroll-adapters:output:save:compileKotlinJvm
> Task :reroll-adapters:output:save:compileJvmMainJava NO-SOURCE
> Task :reroll-adapters:output:save:jvmMainClasses
> Task :reroll-adapters:output:save:jvmJar UP-TO-DATE
> Task :reroll-adapters:output:github-releases:compileTestKotlinJvm
> Task :reroll-adapters:output:github-releases:compileJvmTestJava NO-SOURCE
> Task :reroll-adapters:output:github-releases:jvmTestClasses
> Task :reroll-adapters:output:save-json:compileKotlinJvm
> Task :reroll-adapters:output:save-json:compileJvmMainJava NO-SOURCE
> Task :reroll-adapters:output:save-json:jvmMainClasses
> Task :reroll-adapters:output:save-json:jvmJar UP-TO-DATE

> Task :reroll-adapters:output:github-releases:jvmTest
NOTE: Picked up JDK_JAVA_OPTIONS: -Duser.home=/Users/yonatankarp-rudin/.sdlcopilot/check-home -Djava.io.tmpdir=/Users/yonatankarp-rudin/.sdlcopilot/check-home/tmp -Djava.awt.headless=true
Picked up JAVA_TOOL_OPTIONS: -javaagent:/Users/yonatankarp-rudin/Projects/SDLCopilot/node_modules/@anthropic-ai/sandbox-runtime/vendor/java-proxy-agent/srt-proxy-agent.jar -Djava.net.preferIPv4Stack=true

> Task :reroll-adapters:output:save-json:compileTestKotlinJvm
> Task :reroll-adapters:output:save-json:compileJvmTestJava NO-SOURCE
> Task :reroll-adapters:output:save-json:jvmTestClasses
> Task :reroll-application:usecase:compileTestKotlinJvm
> Task :reroll-application:usecase:compileJvmTestJava NO-SOURCE
> Task :reroll-application:usecase:jvmTestClasses

> Task :reroll-adapters:output:save-json:jvmTest
NOTE: Picked up JDK_JAVA_OPTIONS: -Duser.home=/Users/yonatankarp-rudin/.sdlcopilot/check-home -Djava.io.tmpdir=/Users/yonatankarp-rudin/.sdlcopilot/check-home/tmp -Djava.awt.headless=true
Picked up JAVA_TOOL_OPTIONS: -javaagent:/Users/yonatankarp-rudin/Projects/SDLCopilot/node_modules/@anthropic-ai/sandbox-runtime/vendor/java-proxy-agent/srt-proxy-agent.jar -Djava.net.preferIPv4Stack=true

> Task :reroll-adapters:output:content-yaml:compileKotlinJvm
> Task :reroll-adapters:output:content-yaml:compileJvmMainJava NO-SOURCE
> Task :reroll-adapters:output:content-yaml:jvmMainClasses
> Task :reroll-adapters:output:content-yaml:jvmJar UP-TO-DATE

> Task :reroll-application:usecase:jvmTest
NOTE: Picked up JDK_JAVA_OPTIONS: -Duser.home=/Users/yonatankarp-rudin/.sdlcopilot/check-home -Djava.io.tmpdir=/Users/yonatankarp-rudin/.sdlcopilot/check-home/tmp -Djava.awt.headless=true
Picked up JAVA_TOOL_OPTIONS: -javaagent:/Users/yonatankarp-rudin/Projects/SDLCopilot/node_modules/@anthropic-ai/sandbox-runtime/vendor/java-proxy-agent/srt-proxy-agent.jar -Djava.net.preferIPv4Stack=true

> Task :reroll-plugins:dnd:compileKotlinJvm
> Task :reroll-plugins:dnd:compileJvmMainJava NO-SOURCE
> Task :reroll-plugins:dnd:jvmMainClasses
> Task :reroll-plugins:dnd:jvmJar UP-TO-DATE
> Task :reroll-adapters:output:content-yaml:compileTestKotlinJvm
> Task :reroll-adapters:output:content-yaml:compileJvmTestJava NO-SOURCE
> Task :reroll-adapters:output:content-yaml:jvmTestClasses
> Task :reroll-adapters:output:dnd-view:compileKotlinJvm
> Task :reroll-adapters:output:dnd-view:compileJvmMainJava NO-SOURCE
> Task :reroll-adapters:output:dnd-view:jvmMainClasses
> Task :reroll-adapters:output:dnd-view:jvmJar UP-TO-DATE
> Task :reroll-adapters:input:ui-compose:compileKotlinJvm
> Task :reroll-adapters:input:ui-compose:compileJvmMainJava NO-SOURCE
> Task :reroll-adapters:input:ui-compose:jvmMainClasses
> Task :reroll-adapters:input:ui-compose:jvmJar UP-TO-DATE

> Task :reroll-adapters:output:content-yaml:jvmTest
NOTE: Picked up JDK_JAVA_OPTIONS: -Duser.home=/Users/yonatankarp-rudin/.sdlcopilot/check-home -Djava.io.tmpdir=/Users/yonatankarp-rudin/.sdlcopilot/check-home/tmp -Djava.awt.headless=true
Picked up JAVA_TOOL_OPTIONS: -javaagent:/Users/yonatankarp-rudin/Projects/SDLCopilot/node_modules/@anthropic-ai/sandbox-runtime/vendor/java-proxy-agent/srt-proxy-agent.jar -Djava.net.preferIPv4Stack=true

> Task :reroll-adapters:output:dnd-files:compileKotlinJvm
> Task :reroll-adapters:output:dnd-files:compileJvmMainJava NO-SOURCE
> Task :reroll-adapters:output:dnd-files:jvmMainClasses
> Task :reroll-adapters:output:dnd-files:jvmJar UP-TO-DATE
> Task :reroll-app:installed:compileKotlinJvm
> Task :reroll-app:installed:compileJvmMainJava NO-SOURCE
> Task :reroll-app:installed:jvmMainClasses
> Task :reroll-app:installed:jvmJar UP-TO-DATE
> Task :reroll-app:desktop:compileKotlinJvm
> Task :reroll-app:desktop:compileJvmMainJava NO-SOURCE
> Task :reroll-app:desktop:jvmMainClasses
> Task :reroll-app:desktop:jvmJar UP-TO-DATE
> Task :reroll-app:desktop:compileTestKotlinJvm
> Task :reroll-adapters:input:ui-compose:compileTestKotlinJvm
> Task :reroll-adapters:input:ui-compose:compileJvmTestJava NO-SOURCE
> Task :reroll-adapters:input:ui-compose:jvmTestClasses

> Task :reroll-app:desktop:createDistributableImpl
The distribution is written to /Users/yonatankarp-rudin/.sdlcopilot/worktrees/t-mxx2q4vn-1a22/kotlin/reroll-app/desktop/build/compose/binaries/main/app

> Task :reroll-app:desktop:compileJvmTestJava NO-SOURCE
> Task :reroll-app:desktop:jvmTestClasses

> Task :reroll-adapters:input:ui-compose:jvmTest
NOTE: Picked up JDK_JAVA_OPTIONS: -Duser.home=/Users/yonatankarp-rudin/.sdlcopilot/check-home -Djava.io.tmpdir=/Users/yonatankarp-rudin/.sdlcopilot/check-home/tmp -Djava.awt.headless=true
Picked up JAVA_TOOL_OPTIONS: -javaagent:/Users/yonatankarp-rudin/Projects/SDLCopilot/node_modules/@anthropic-ai/sandbox-runtime/vendor/java-proxy-agent/srt-proxy-agent.jar -Djava.net.preferIPv4Stack=true

> Task :reroll-app:desktop:jvmTest
NOTE: Picked up JDK_JAVA_OPTIONS: -Duser.home=/Users/yonatankarp-rudin/.sdlcopilot/check-home -Djava.io.tmpdir=/Users/yonatankarp-rudin/.sdlcopilot/check-home/tmp -Djava.awt.headless=true
Picked up JAVA_TOOL_OPTIONS: -javaagent:/Users/yonatankarp-rudin/Projects/SDLCopilot/node_modules/@anthropic-ai/sandbox-runtime/vendor/java-proxy-agent/srt-proxy-agent.jar -Djava.net.preferIPv4Stack=true

> Task :reroll-app:desktop:createDistributable
> Task :reroll-adapters:input:ui-compose:finalizeTestRoborazziJvm SKIPPED

BUILD SUCCESSFUL in 7m 52s
100 actionable tasks: 56 executed, 4 from cache, 40 up-to-date
Consider enabling configuration cache to speed up this build: https://docs.gradle.org/9.9.4/userguide/configuration_cache_enabling.html
```

## Run 18

Command: `PATH="$HOME/.nvm/versions/node/v26.13.0/bin:$PATH" npm run typecheck && PATH="$HOME/.nvm/versions/node/v26.13.0/bin:$PATH" npm run lint && PATH="$HOME/.nvm/versions/node/v26.13.0/bin:$PATH" npm run format:check && PATH="$HOME/.nvm/versions/node/v26.13.0/bin:$PATH" npm run check-pack:fixtures && cd kotlin && ./gradlew :reroll-app:desktop:checkNotices :reroll-application:usecase:jvmTest :reroll-adapters:output:github-releases:jvmTest :reroll-adapters:output:save-json:jvmTest :reroll-adapters:output:content-yaml:jvmTest :reroll-adapters:input:ui-compose:jvmTest :reroll-app:desktop:jvmTest :reroll-app:desktop:createDistributable`

End of the output:

```
heckKotlinGradlePluginConfigurationErrors SKIPPED
> Task :reroll-domain:kernel:kmpPartiallyResolvedDependenciesChecker
> Task :reroll-adapters:output:save-json:kmpPartiallyResolvedDependenciesChecker
> Task :reroll-domain:run:kmpPartiallyResolvedDependenciesChecker
> Task :reroll-domain:story:kmpPartiallyResolvedDependenciesChecker
> Task :reroll-adapters:output:save-json:checkKotlinGradlePluginConfigurationErrors SKIPPED
> Task :reroll-fixtures:system-d6:kmpPartiallyResolvedDependenciesChecker
> Task :reroll-adapters:output:content-yaml:kmpPartiallyResolvedDependenciesChecker
> Task :reroll-fixtures:system-d6:checkKotlinGradlePluginConfigurationErrors SKIPPED
> Task :reroll-adapters:output:content-yaml:checkKotlinGradlePluginConfigurationErrors SKIPPED
> Task :reroll-application:usecase:kmpPartiallyResolvedDependenciesChecker
> Task :reroll-domain:story:checkKotlinGradlePluginConfigurationErrors SKIPPED
> Task :reroll-application:usecase:checkKotlinGradlePluginConfigurationErrors SKIPPED
> Task :reroll-adapters:output:github-releases:kmpPartiallyResolvedDependenciesChecker
> Task :reroll-fixtures:test-kit:kmpPartiallyResolvedDependenciesChecker
> Task :reroll-adapters:output:save:kmpPartiallyResolvedDependenciesChecker
> Task :reroll-domain:kernel:checkKotlinGradlePluginConfigurationErrors SKIPPED
> Task :reroll-fixtures:test-kit:checkKotlinGradlePluginConfigurationErrors SKIPPED
> Task :reroll-domain:run:checkKotlinGradlePluginConfigurationErrors SKIPPED
> Task :reroll-adapters:output:save:checkKotlinGradlePluginConfigurationErrors SKIPPED
> Task :reroll-adapters:output:github-releases:checkKotlinGradlePluginConfigurationErrors SKIPPED
> Task :reroll-adapters:output:content-yaml:jvmProcessResources NO-SOURCE
> Task :reroll-application:usecase:jvmProcessResources NO-SOURCE
> Task :reroll-fixtures:test-kit:jvmProcessResources NO-SOURCE
> Task :reroll-adapters:output:content-yaml:processJvmMainResources SKIPPED
> Task :reroll-domain:run:jvmProcessResources NO-SOURCE
> Task :reroll-adapters:output:save-json:jvmProcessResources NO-SOURCE
> Task :reroll-fixtures:test-kit:processJvmMainResources SKIPPED
> Task :reroll-application:usecase:processJvmMainResources SKIPPED
> Task :reroll-adapters:output:save:jvmProcessResources NO-SOURCE
> Task :reroll-application:port:jvmProcessResources NO-SOURCE
> Task :reroll-adapters:output:save-json:processJvmMainResources SKIPPED
> Task :reroll-domain:story:jvmProcessResources NO-SOURCE
> Task :reroll-adapters:output:github-releases:jvmProcessResources NO-SOURCE
> Task :reroll-domain:run:processJvmMainResources SKIPPED
> Task :reroll-fixtures:system-d6:jvmProcessResources NO-SOURCE
> Task :reroll-application:port:processJvmMainResources SKIPPED
> Task :reroll-application:usecase:jvmTestProcessResources NO-SOURCE
> Task :reroll-adapters:output:github-releases:processJvmMainResources SKIPPED
> Task :reroll-adapters:output:save:processJvmMainResources SKIPPED
> Task :reroll-adapters:output:content-yaml:jvmTestProcessResources NO-SOURCE
> Task :reroll-app:installed:kmpPartiallyResolvedDependenciesChecker
> Task :reroll-fixtures:system-d6:processJvmMainResources SKIPPED
> Task :reroll-domain:story:processJvmMainResources SKIPPED
> Task :reroll-adapters:output:content-yaml:processJvmTestResources SKIPPED
> Task :reroll-app:installed:checkKotlinGradlePluginConfigurationErrors SKIPPED
> Task :reroll-plugins:dnd:kmpPartiallyResolvedDependenciesChecker
> Task :reroll-adapters:output:dnd-files:kmpPartiallyResolvedDependenciesChecker
> Task :reroll-plugins:dnd:checkKotlinGradlePluginConfigurationErrors SKIPPED
> Task :reroll-application:usecase:processJvmTestResources SKIPPED
> Task :reroll-adapters:output:dnd-view:kmpPartiallyResolvedDependenciesChecker
> Task :reroll-adapters:output:dnd-view:checkKotlinGradlePluginConfigurationErrors SKIPPED
> Task :reroll-adapters:output:save-json:jvmTestProcessResources NO-SOURCE
> Task :reroll-adapters:output:dnd-files:checkKotlinGradlePluginConfigurationErrors SKIPPED
> Task :reroll-adapters:output:github-releases:jvmTestProcessResources NO-SOURCE
> Task :reroll-adapters:output:save-json:processJvmTestResources SKIPPED
> Task :reroll-adapters:output:github-releases:processJvmTestResources SKIPPED
> Task :reroll-app:installed:jvmProcessResources NO-SOURCE
> Task :reroll-plugins:dnd:jvmProcessResources NO-SOURCE
> Task :reroll-adapters:output:dnd-files:jvmProcessResources NO-SOURCE
> Task :reroll-app:installed:processJvmMainResources SKIPPED
> Task :reroll-adapters:output:dnd-view:jvmProcessResources NO-SOURCE
> Task :reroll-adapters:output:dnd-files:processJvmMainResources SKIPPED
> Task :reroll-plugins:dnd:processJvmMainResources SKIPPED
> Task :reroll-adapters:output:dnd-view:processJvmMainResources SKIPPED
> Task :third-party:concentus:compileJava UP-TO-DATE
> Task :third-party:concentus:processResources NO-SOURCE
> Task :third-party:concentus:classes UP-TO-DATE
> Task :third-party:concentus:jar UP-TO-DATE
> Task :reroll-adapters:input:ui-compose:checkJvmMainComposeLibrariesCompatibility
> Task :reroll-adapters:input:ui-compose:kmpPartiallyResolvedDependenciesChecker
> Task :reroll-adapters:input:ui-compose:checkKotlinGradlePluginConfigurationErrors SKIPPED
> Task :reroll-adapters:input:ui-compose:convertXmlValueResourcesForCommonMain NO-SOURCE
> Task :reroll-domain:kernel:compileKotlinJvm UP-TO-DATE
> Task :reroll-domain:kernel:compileJvmMainJava NO-SOURCE
> Task :reroll-domain:kernel:jvmProcessResources NO-SOURCE
> Task :reroll-domain:kernel:processJvmMainResources SKIPPED
> Task :reroll-domain:kernel:jvmMainClasses UP-TO-DATE
> Task :reroll-adapters:input:ui-compose:copyNonXmlValueResourcesForCommonMain UP-TO-DATE
> Task :reroll-domain:kernel:jvmJar UP-TO-DATE
> Task :reroll-adapters:input:ui-compose:prepareComposeResourcesTaskForCommonMain UP-TO-DATE
> Task :reroll-adapters:input:ui-compose:generateResourceAccessorsForCommonMain UP-TO-DATE
> Task :reroll-adapters:input:ui-compose:convertXmlValueResourcesForJvmMain NO-SOURCE
> Task :reroll-adapters:input:ui-compose:copyNonXmlValueResourcesForJvmMain NO-SOURCE
> Task :reroll-adapters:input:ui-compose:prepareComposeResourcesTaskForJvmMain NO-SOURCE
> Task :reroll-adapters:input:ui-compose:generateResourceAccessorsForJvmMain NO-SOURCE
> Task :reroll-adapters:input:ui-compose:generateActualResourceCollectorsForJvmMain UP-TO-DATE
> Task :reroll-adapters:input:ui-compose:generateComposeResClass UP-TO-DATE
> Task :reroll-adapters:input:ui-compose:generateExpectResourceCollectorsForCommonMain UP-TO-DATE
> Task :reroll-fixtures:system-d6:compileKotlinJvm UP-TO-DATE
> Task :reroll-fixtures:system-d6:compileJvmMainJava NO-SOURCE
> Task :reroll-fixtures:system-d6:jvmMainClasses UP-TO-DATE
> Task :reroll-fixtures:system-d6:jvmJar UP-TO-DATE
> Task :reroll-adapters:input:ui-compose:checkJvmTestComposeLibrariesCompatibility
> Task :reroll-adapters:input:ui-compose:convertXmlValueResourcesForCommonTest NO-SOURCE
> Task :reroll-adapters:input:ui-compose:copyNonXmlValueResourcesForCommonTest NO-SOURCE
> Task :reroll-adapters:input:ui-compose:prepareComposeResourcesTaskForCommonTest NO-SOURCE
> Task :reroll-adapters:input:ui-compose:generateResourceAccessorsForCommonTest NO-SOURCE
> Task :reroll-adapters:input:ui-compose:convertXmlValueResourcesForJvmTest NO-SOURCE
> Task :reroll-adapters:input:ui-compose:copyNonXmlValueResourcesForJvmTest NO-SOURCE
> Task :reroll-adapters:input:ui-compose:prepareComposeResourcesTaskForJvmTest NO-SOURCE
> Task :reroll-adapters:input:ui-compose:generateResourceAccessorsForJvmTest NO-SOURCE
> Task :reroll-adapters:input:ui-compose:assembleJvmMainResources UP-TO-DATE
> Task :reroll-adapters:input:ui-compose:jvmProcessResources UP-TO-DATE
> Task :reroll-adapters:input:ui-compose:processJvmMainResources SKIPPED
> Task :reroll-domain:story:compileKotlinJvm UP-TO-DATE
> Task :reroll-adapters:input:ui-compose:assembleJvmTestResources UP-TO-DATE
> Task :reroll-domain:story:compileJvmMainJava NO-SOURCE
> Task :reroll-domain:story:jvmMainClasses UP-TO-DATE
> Task :reroll-adapters:input:ui-compose:jvmTestProcessResources UP-TO-DATE
> Task :reroll-adapters:input:ui-compose:processJvmTestResources SKIPPED
> Task :reroll-domain:story:jvmJar UP-TO-DATE
> Task :reroll-plugins:dnd:compileKotlinJvm UP-TO-DATE
> Task :reroll-plugins:dnd:compileJvmMainJava NO-SOURCE
> Task :reroll-plugins:dnd:jvmMainClasses UP-TO-DATE
> Task :reroll-plugins:dnd:jvmJar UP-TO-DATE
> Task :reroll-domain:run:compileKotlinJvm UP-TO-DATE
> Task :reroll-domain:run:compileJvmMainJava NO-SOURCE
> Task :reroll-domain:run:jvmMainClasses UP-TO-DATE
> Task :reroll-domain:run:jvmJar UP-TO-DATE
> Task :reroll-app:desktop:checkNotices
> Task :reroll-app:desktop:checkJvmMainComposeLibrariesCompatibility
> Task :reroll-app:desktop:kmpPartiallyResolvedDependenciesChecker
> Task :reroll-app:desktop:checkKotlinGradlePluginConfigurationErrors SKIPPED
> Task :reroll-app:desktop:convertXmlValueResourcesForCommonMain NO-SOURCE
> Task :reroll-app:desktop:copyNonXmlValueResourcesForCommonMain NO-SOURCE
> Task :reroll-app:desktop:prepareComposeResourcesTaskForCommonMain NO-SOURCE
> Task :reroll-app:desktop:generateResourceAccessorsForCommonMain SKIPPED
> Task :reroll-app:desktop:convertXmlValueResourcesForJvmMain NO-SOURCE
> Task :reroll-app:desktop:copyNonXmlValueResourcesForJvmMain NO-SOURCE
> Task :reroll-app:desktop:prepareComposeResourcesTaskForJvmMain NO-SOURCE
> Task :reroll-app:desktop:generateResourceAccessorsForJvmMain SKIPPED
> Task :reroll-app:desktop:generateActualResourceCollectorsForJvmMain SKIPPED
> Task :reroll-app:desktop:generateComposeResClass SKIPPED
> Task :reroll-app:desktop:generateExpectResourceCollectorsForCommonMain SKIPPED
> Task :reroll-app:desktop:checkJvmTestComposeLibrariesCompatibility
> Task :reroll-app:desktop:convertXmlValueResourcesForCommonTest NO-SOURCE
> Task :reroll-app:desktop:copyNonXmlValueResourcesForCommonTest NO-SOURCE
> Task :reroll-app:desktop:prepareComposeResourcesTaskForCommonTest NO-SOURCE
> Task :reroll-app:desktop:generateResourceAccessorsForCommonTest SKIPPED
> Task :reroll-app:desktop:convertXmlValueResourcesForJvmTest NO-SOURCE
> Task :reroll-app:desktop:copyNonXmlValueResourcesForJvmTest NO-SOURCE
> Task :reroll-app:desktop:prepareComposeResourcesTaskForJvmTest NO-SOURCE
> Task :reroll-app:desktop:generateResourceAccessorsForJvmTest SKIPPED
> Task :reroll-app:desktop:assembleJvmMainResources UP-TO-DATE
> Task :reroll-app:desktop:jvmProcessResources UP-TO-DATE
> Task :reroll-app:desktop:processJvmMainResources SKIPPED
> Task :reroll-app:desktop:assembleJvmTestResources UP-TO-DATE
> Task :reroll-application:port:compileKotlinJvm UP-TO-DATE
> Task :reroll-app:desktop:jvmTestProcessResources UP-TO-DATE
> Task :reroll-application:port:compileJvmMainJava NO-SOURCE
> Task :reroll-application:port:jvmMainClasses UP-TO-DATE
> Task :reroll-app:desktop:processJvmTestResources SKIPPED
> Task :reroll-application:port:jvmJar UP-TO-DATE
> Task :reroll-adapters:output:github-releases:compileKotlinJvm UP-TO-DATE
> Task :reroll-fixtures:test-kit:compileKotlinJvm UP-TO-DATE
> Task :reroll-adapters:output:github-releases:compileJvmMainJava NO-SOURCE
> Task :reroll-adapters:output:github-releases:jvmMainClasses UP-TO-DATE
> Task :reroll-fixtures:test-kit:compileJvmMainJava NO-SOURCE
> Task :reroll-fixtures:test-kit:jvmMainClasses UP-TO-DATE
> Task :reroll-adapters:output:github-releases:jvmJar UP-TO-DATE
> Task :reroll-fixtures:test-kit:jvmJar UP-TO-DATE
> Task :reroll-app:desktop:packs UP-TO-DATE
> Task :reroll-application:usecase:compileKotlinJvm UP-TO-DATE
> Task :reroll-application:usecase:compileJvmMainJava NO-SOURCE
> Task :reroll-application:usecase:jvmMainClasses UP-TO-DATE
> Task :reroll-application:usecase:jvmJar UP-TO-DATE
> Task :reroll-adapters:output:save:compileKotlinJvm UP-TO-DATE
> Task :reroll-adapters:output:save:compileJvmMainJava NO-SOURCE
> Task :reroll-adapters:output:dnd-view:compileKotlinJvm UP-TO-DATE
> Task :reroll-adapters:output:save:jvmMainClasses UP-TO-DATE
> Task :reroll-adapters:output:dnd-view:compileJvmMainJava NO-SOURCE
> Task :reroll-adapters:output:dnd-view:jvmMainClasses UP-TO-DATE
> Task :reroll-adapters:output:save:jvmJar UP-TO-DATE
> Task :reroll-adapters:output:github-releases:compileTestKotlinJvm UP-TO-DATE
> Task :reroll-adapters:output:github-releases:compileJvmTestJava NO-SOURCE
> Task :reroll-adapters:output:github-releases:jvmTestClasses UP-TO-DATE
> Task :reroll-adapters:output:dnd-view:jvmJar UP-TO-DATE
> Task :reroll-adapters:output:github-releases:jvmTest UP-TO-DATE
> Task :reroll-adapters:output:save-json:compileKotlinJvm UP-TO-DATE
> Task :reroll-adapters:output:save-json:compileJvmMainJava NO-SOURCE
> Task :reroll-adapters:output:save-json:jvmMainClasses UP-TO-DATE
> Task :reroll-adapters:output:save-json:jvmJar UP-TO-DATE
> Task :reroll-app:desktop:checkRuntime UP-TO-DATE
> Task :reroll-application:usecase:compileTestKotlinJvm UP-TO-DATE
> Task :reroll-application:usecase:compileJvmTestJava NO-SOURCE
> Task :reroll-application:usecase:jvmTestClasses UP-TO-DATE
> Task :reroll-app:desktop:createRuntimeImage UP-TO-DATE
> Task :reroll-adapters:output:content-yaml:compileKotlinJvm UP-TO-DATE
> Task :reroll-adapters:output:content-yaml:compileJvmMainJava NO-SOURCE
> Task :reroll-adapters:output:content-yaml:jvmMainClasses UP-TO-DATE
> Task :reroll-app:desktop:prepareAppResources UP-TO-DATE
> Task :reroll-app:desktop:unpackDefaultComposeDesktopJvmApplicationResources UP-TO-DATE
> Task :reroll-adapters:output:content-yaml:jvmJar UP-TO-DATE
> Task :reroll-application:usecase:jvmTest UP-TO-DATE
> Task :reroll-adapters:input:ui-compose:compileKotlinJvm UP-TO-DATE
> Task :reroll-adapters:input:ui-compose:compileJvmMainJava NO-SOURCE
> Task :reroll-adapters:input:ui-compose:jvmMainClasses UP-TO-DATE
> Task :reroll-adapters:output:save-json:compileTestKotlinJvm UP-TO-DATE
> Task :reroll-adapters:output:save-json:compileJvmTestJava NO-SOURCE
> Task :reroll-adapters:output:save-json:jvmTestClasses UP-TO-DATE
> Task :reroll-adapters:input:ui-compose:jvmJar UP-TO-DATE
> Task :reroll-adapters:output:save-json:jvmTest UP-TO-DATE
> Task :reroll-adapters:output:content-yaml:compileTestKotlinJvm UP-TO-DATE
> Task :reroll-adapters:output:content-yaml:compileJvmTestJava NO-SOURCE
> Task :reroll-adapters:output:content-yaml:jvmTestClasses UP-TO-DATE
> Task :reroll-adapters:output:dnd-files:compileKotlinJvm UP-TO-DATE
> Task :reroll-adapters:output:dnd-files:compileJvmMainJava NO-SOURCE
> Task :reroll-adapters:output:dnd-files:jvmMainClasses UP-TO-DATE
> Task :reroll-adapters:output:dnd-files:jvmJar UP-TO-DATE
> Task :reroll-adapters:output:content-yaml:jvmTest UP-TO-DATE
> Task :reroll-app:installed:compileKotlinJvm UP-TO-DATE
> Task :reroll-app:installed:compileJvmMainJava NO-SOURCE
> Task :reroll-app:installed:jvmMainClasses UP-TO-DATE
> Task :reroll-app:installed:jvmJar UP-TO-DATE
> Task :reroll-adapters:input:ui-compose:compileTestKotlinJvm UP-TO-DATE
> Task :reroll-adapters:input:ui-compose:compileJvmTestJava NO-SOURCE
> Task :reroll-adapters:input:ui-compose:jvmTestClasses UP-TO-DATE
> Task :reroll-app:desktop:compileKotlinJvm UP-TO-DATE
> Task :reroll-app:desktop:compileJvmMainJava NO-SOURCE
> Task :reroll-app:desktop:jvmMainClasses UP-TO-DATE
> Task :reroll-app:desktop:jvmJar UP-TO-DATE
> Task :reroll-app:desktop:compileTestKotlinJvm UP-TO-DATE
> Task :reroll-app:desktop:compileJvmTestJava NO-SOURCE
> Task :reroll-app:desktop:jvmTestClasses UP-TO-DATE
> Task :reroll-adapters:input:ui-compose:jvmTest UP-TO-DATE
> Task :reroll-adapters:input:ui-compose:finalizeTestRoborazziJvm SKIPPED
> Task :reroll-app:desktop:jvmTest UP-TO-DATE
> Task :reroll-app:desktop:createDistributableImpl UP-TO-DATE
> Task :reroll-app:desktop:createDistributable UP-TO-DATE

BUILD SUCCESSFUL in 16s
100 actionable tasks: 23 executed, 77 up-to-date
Consider enabling configuration cache to speed up this build: https://docs.gradle.org/9.9.4/userguide/configuration_cache_enabling.html
```

## Run 19

Command: `PATH="$HOME/.nvm/versions/node/v26.13.0/bin:$PATH" npm run typecheck && PATH="$HOME/.nvm/versions/node/v26.13.0/bin:$PATH" npm run lint && PATH="$HOME/.nvm/versions/node/v26.13.0/bin:$PATH" npm run format:check && PATH="$HOME/.nvm/versions/node/v26.13.0/bin:$PATH" npm run check-pack:fixtures && cd kotlin && ./gradlew :reroll-app:desktop:checkNotices :reroll-application:usecase:jvmTest :reroll-adapters:output:github-releases:jvmTest :reroll-adapters:output:save-json:jvmTest :reroll-adapters:output:content-yaml:jvmTest :reroll-adapters:input:ui-compose:jvmTest :reroll-app:desktop:jvmTest :reroll-app:desktop:createDistributable`

End of the output:

```
pters:output:save:kmpPartiallyResolvedDependenciesChecker
> Task :reroll-application:port:kmpPartiallyResolvedDependenciesChecker
> Task :reroll-adapters:output:save-json:kmpPartiallyResolvedDependenciesChecker
> Task :reroll-fixtures:system-d6:kmpPartiallyResolvedDependenciesChecker
> Task :reroll-domain:run:kmpPartiallyResolvedDependenciesChecker
> Task :reroll-fixtures:test-kit:kmpPartiallyResolvedDependenciesChecker
> Task :reroll-domain:story:kmpPartiallyResolvedDependenciesChecker
> Task :reroll-application:usecase:kmpPartiallyResolvedDependenciesChecker
> Task :reroll-adapters:output:content-yaml:kmpPartiallyResolvedDependenciesChecker
> Task :reroll-domain:kernel:kmpPartiallyResolvedDependenciesChecker
> Task :reroll-adapters:output:github-releases:checkKotlinGradlePluginConfigurationErrors SKIPPED
> Task :reroll-application:usecase:checkKotlinGradlePluginConfigurationErrors SKIPPED
> Task :reroll-application:port:checkKotlinGradlePluginConfigurationErrors SKIPPED
> Task :reroll-adapters:output:save:checkKotlinGradlePluginConfigurationErrors SKIPPED
> Task :reroll-adapters:output:content-yaml:checkKotlinGradlePluginConfigurationErrors SKIPPED
> Task :reroll-adapters:output:save-json:checkKotlinGradlePluginConfigurationErrors SKIPPED
> Task :reroll-fixtures:system-d6:checkKotlinGradlePluginConfigurationErrors SKIPPED
> Task :reroll-domain:run:checkKotlinGradlePluginConfigurationErrors SKIPPED
> Task :reroll-domain:story:checkKotlinGradlePluginConfigurationErrors SKIPPED
> Task :reroll-domain:kernel:checkKotlinGradlePluginConfigurationErrors SKIPPED
> Task :reroll-fixtures:test-kit:checkKotlinGradlePluginConfigurationErrors SKIPPED
> Task :reroll-application:port:jvmProcessResources NO-SOURCE
> Task :reroll-adapters:output:save:jvmProcessResources NO-SOURCE
> Task :reroll-adapters:output:save-json:jvmProcessResources NO-SOURCE
> Task :reroll-fixtures:test-kit:jvmProcessResources NO-SOURCE
> Task :reroll-adapters:output:github-releases:jvmProcessResources NO-SOURCE
> Task :reroll-application:usecase:jvmProcessResources NO-SOURCE
> Task :reroll-adapters:output:content-yaml:jvmProcessResources NO-SOURCE
> Task :reroll-fixtures:system-d6:jvmProcessResources NO-SOURCE
> Task :reroll-domain:run:jvmProcessResources NO-SOURCE
> Task :reroll-domain:story:jvmProcessResources NO-SOURCE
> Task :reroll-application:port:processJvmMainResources SKIPPED
> Task :reroll-domain:run:processJvmMainResources SKIPPED
> Task :reroll-fixtures:system-d6:processJvmMainResources SKIPPED
> Task :reroll-domain:story:processJvmMainResources SKIPPED
> Task :reroll-adapters:output:save:processJvmMainResources SKIPPED
> Task :reroll-fixtures:test-kit:processJvmMainResources SKIPPED
> Task :reroll-adapters:output:content-yaml:processJvmMainResources SKIPPED
> Task :reroll-adapters:output:github-releases:processJvmMainResources SKIPPED
> Task :reroll-adapters:output:save-json:processJvmMainResources SKIPPED
> Task :reroll-application:usecase:processJvmMainResources SKIPPED
> Task :reroll-plugins:dnd:kmpPartiallyResolvedDependenciesChecker
> Task :reroll-plugins:dnd:checkKotlinGradlePluginConfigurationErrors SKIPPED
> Task :reroll-application:usecase:jvmTestProcessResources NO-SOURCE
> Task :reroll-adapters:output:dnd-files:kmpPartiallyResolvedDependenciesChecker
> Task :reroll-app:installed:kmpPartiallyResolvedDependenciesChecker
> Task :reroll-adapters:output:dnd-view:kmpPartiallyResolvedDependenciesChecker
> Task :reroll-adapters:output:github-releases:jvmTestProcessResources NO-SOURCE
> Task :reroll-adapters:output:dnd-files:checkKotlinGradlePluginConfigurationErrors SKIPPED
> Task :reroll-application:usecase:processJvmTestResources SKIPPED
> Task :reroll-app:installed:checkKotlinGradlePluginConfigurationErrors SKIPPED
> Task :reroll-adapters:output:save-json:jvmTestProcessResources NO-SOURCE
> Task :reroll-adapters:output:dnd-view:checkKotlinGradlePluginConfigurationErrors SKIPPED
> Task :reroll-adapters:output:github-releases:processJvmTestResources SKIPPED
> Task :reroll-adapters:output:save-json:processJvmTestResources SKIPPED
> Task :reroll-adapters:output:content-yaml:jvmTestProcessResources NO-SOURCE
> Task :reroll-adapters:output:content-yaml:processJvmTestResources SKIPPED
> Task :reroll-plugins:dnd:jvmProcessResources NO-SOURCE
> Task :reroll-adapters:output:dnd-view:jvmProcessResources NO-SOURCE
> Task :reroll-plugins:dnd:processJvmMainResources SKIPPED
> Task :reroll-adapters:output:dnd-files:jvmProcessResources NO-SOURCE
> Task :reroll-app:installed:jvmProcessResources NO-SOURCE
> Task :reroll-adapters:output:dnd-view:processJvmMainResources SKIPPED
> Task :reroll-adapters:output:dnd-files:processJvmMainResources SKIPPED
> Task :reroll-app:installed:processJvmMainResources SKIPPED
> Task :third-party:concentus:compileJava UP-TO-DATE
> Task :third-party:concentus:processResources NO-SOURCE
> Task :third-party:concentus:classes UP-TO-DATE
> Task :third-party:concentus:jar UP-TO-DATE
> Task :reroll-domain:kernel:compileKotlinJvm UP-TO-DATE
> Task :reroll-domain:kernel:compileJvmMainJava NO-SOURCE
> Task :reroll-domain:kernel:jvmProcessResources NO-SOURCE
> Task :reroll-domain:kernel:processJvmMainResources SKIPPED
> Task :reroll-domain:kernel:jvmMainClasses UP-TO-DATE
> Task :reroll-domain:kernel:jvmJar UP-TO-DATE
> Task :reroll-fixtures:system-d6:compileKotlinJvm UP-TO-DATE
> Task :reroll-fixtures:system-d6:compileJvmMainJava NO-SOURCE
> Task :reroll-fixtures:system-d6:jvmMainClasses UP-TO-DATE
> Task :reroll-fixtures:system-d6:jvmJar UP-TO-DATE
> Task :reroll-adapters:input:ui-compose:checkJvmMainComposeLibrariesCompatibility
> Task :reroll-adapters:input:ui-compose:kmpPartiallyResolvedDependenciesChecker
> Task :reroll-adapters:input:ui-compose:checkKotlinGradlePluginConfigurationErrors SKIPPED
> Task :reroll-adapters:input:ui-compose:convertXmlValueResourcesForCommonMain NO-SOURCE
> Task :reroll-domain:story:compileKotlinJvm UP-TO-DATE
> Task :reroll-domain:story:compileJvmMainJava NO-SOURCE
> Task :reroll-domain:story:jvmMainClasses UP-TO-DATE
> Task :reroll-domain:story:jvmJar UP-TO-DATE
> Task :reroll-adapters:input:ui-compose:copyNonXmlValueResourcesForCommonMain UP-TO-DATE
> Task :reroll-adapters:input:ui-compose:prepareComposeResourcesTaskForCommonMain UP-TO-DATE
> Task :reroll-adapters:input:ui-compose:generateResourceAccessorsForCommonMain UP-TO-DATE
> Task :reroll-adapters:input:ui-compose:convertXmlValueResourcesForJvmMain NO-SOURCE
> Task :reroll-adapters:input:ui-compose:copyNonXmlValueResourcesForJvmMain NO-SOURCE
> Task :reroll-adapters:input:ui-compose:prepareComposeResourcesTaskForJvmMain NO-SOURCE
> Task :reroll-adapters:input:ui-compose:generateResourceAccessorsForJvmMain NO-SOURCE
> Task :reroll-adapters:input:ui-compose:generateActualResourceCollectorsForJvmMain UP-TO-DATE
> Task :reroll-adapters:input:ui-compose:generateComposeResClass UP-TO-DATE
> Task :reroll-adapters:input:ui-compose:generateExpectResourceCollectorsForCommonMain UP-TO-DATE
> Task :reroll-domain:run:compileKotlinJvm UP-TO-DATE
> Task :reroll-domain:run:compileJvmMainJava NO-SOURCE
> Task :reroll-domain:run:jvmMainClasses UP-TO-DATE
> Task :reroll-domain:run:jvmJar UP-TO-DATE
> Task :reroll-adapters:input:ui-compose:checkJvmTestComposeLibrariesCompatibility
> Task :reroll-adapters:input:ui-compose:convertXmlValueResourcesForCommonTest NO-SOURCE
> Task :reroll-adapters:input:ui-compose:copyNonXmlValueResourcesForCommonTest NO-SOURCE
> Task :reroll-adapters:input:ui-compose:prepareComposeResourcesTaskForCommonTest NO-SOURCE
> Task :reroll-adapters:input:ui-compose:generateResourceAccessorsForCommonTest NO-SOURCE
> Task :reroll-adapters:input:ui-compose:convertXmlValueResourcesForJvmTest NO-SOURCE
> Task :reroll-adapters:input:ui-compose:copyNonXmlValueResourcesForJvmTest NO-SOURCE
> Task :reroll-adapters:input:ui-compose:prepareComposeResourcesTaskForJvmTest NO-SOURCE
> Task :reroll-adapters:input:ui-compose:generateResourceAccessorsForJvmTest NO-SOURCE
> Task :reroll-adapters:input:ui-compose:assembleJvmMainResources UP-TO-DATE
> Task :reroll-adapters:input:ui-compose:jvmProcessResources UP-TO-DATE
> Task :reroll-adapters:input:ui-compose:processJvmMainResources SKIPPED
> Task :reroll-adapters:input:ui-compose:assembleJvmTestResources UP-TO-DATE
> Task :reroll-application:port:compileKotlinJvm UP-TO-DATE
> Task :reroll-application:port:compileJvmMainJava NO-SOURCE
> Task :reroll-application:port:jvmMainClasses UP-TO-DATE
> Task :reroll-adapters:input:ui-compose:jvmTestProcessResources UP-TO-DATE
> Task :reroll-adapters:input:ui-compose:processJvmTestResources SKIPPED
> Task :reroll-application:port:jvmJar UP-TO-DATE
> Task :reroll-plugins:dnd:compileKotlinJvm UP-TO-DATE
> Task :reroll-plugins:dnd:compileJvmMainJava NO-SOURCE
> Task :reroll-plugins:dnd:jvmMainClasses UP-TO-DATE
> Task :reroll-plugins:dnd:jvmJar UP-TO-DATE
> Task :reroll-adapters:output:github-releases:compileKotlinJvm UP-TO-DATE
> Task :reroll-fixtures:test-kit:compileKotlinJvm UP-TO-DATE
> Task :reroll-adapters:output:github-releases:compileJvmMainJava NO-SOURCE
> Task :reroll-fixtures:test-kit:compileJvmMainJava NO-SOURCE
> Task :reroll-adapters:output:github-releases:jvmMainClasses UP-TO-DATE
> Task :reroll-fixtures:test-kit:jvmMainClasses UP-TO-DATE
> Task :reroll-application:usecase:compileKotlinJvm UP-TO-DATE
> Task :reroll-fixtures:test-kit:jvmJar UP-TO-DATE
> Task :reroll-application:usecase:compileJvmMainJava NO-SOURCE
> Task :reroll-adapters:output:github-releases:jvmJar UP-TO-DATE
> Task :reroll-application:usecase:jvmMainClasses UP-TO-DATE
> Task :reroll-application:usecase:jvmJar UP-TO-DATE
> Task :reroll-adapters:output:save:compileKotlinJvm UP-TO-DATE
> Task :reroll-adapters:output:save:compileJvmMainJava NO-SOURCE
> Task :reroll-adapters:output:save:jvmMainClasses UP-TO-DATE
> Task :reroll-adapters:output:save:jvmJar UP-TO-DATE
> Task :reroll-adapters:output:dnd-view:compileKotlinJvm UP-TO-DATE
> Task :reroll-adapters:output:github-releases:compileTestKotlinJvm UP-TO-DATE
> Task :reroll-adapters:output:dnd-view:compileJvmMainJava NO-SOURCE
> Task :reroll-adapters:output:dnd-view:jvmMainClasses UP-TO-DATE
> Task :reroll-adapters:output:github-releases:compileJvmTestJava NO-SOURCE
> Task :reroll-adapters:output:github-releases:jvmTestClasses UP-TO-DATE
> Task :reroll-adapters:output:dnd-view:jvmJar UP-TO-DATE
> Task :reroll-adapters:output:save-json:compileKotlinJvm UP-TO-DATE
> Task :reroll-adapters:output:github-releases:jvmTest UP-TO-DATE
> Task :reroll-adapters:output:save-json:compileJvmMainJava NO-SOURCE
> Task :reroll-adapters:output:save-json:jvmMainClasses UP-TO-DATE
> Task :reroll-adapters:output:save-json:jvmJar UP-TO-DATE
> Task :reroll-adapters:output:content-yaml:compileKotlinJvm UP-TO-DATE
> Task :reroll-adapters:output:content-yaml:compileJvmMainJava NO-SOURCE
> Task :reroll-adapters:output:content-yaml:jvmMainClasses UP-TO-DATE
> Task :reroll-adapters:output:content-yaml:jvmJar UP-TO-DATE
> Task :reroll-application:usecase:compileTestKotlinJvm UP-TO-DATE
> Task :reroll-application:usecase:compileJvmTestJava NO-SOURCE
> Task :reroll-application:usecase:jvmTestClasses UP-TO-DATE
> Task :reroll-adapters:output:save-json:compileTestKotlinJvm UP-TO-DATE
> Task :reroll-adapters:output:save-json:compileJvmTestJava NO-SOURCE
> Task :reroll-adapters:output:save-json:jvmTestClasses UP-TO-DATE
> Task :reroll-adapters:output:save-json:jvmTest UP-TO-DATE
> Task :reroll-application:usecase:jvmTest UP-TO-DATE
> Task :reroll-adapters:output:content-yaml:compileTestKotlinJvm UP-TO-DATE
> Task :reroll-adapters:output:content-yaml:compileJvmTestJava NO-SOURCE
> Task :reroll-adapters:output:content-yaml:jvmTestClasses UP-TO-DATE
> Task :reroll-adapters:input:ui-compose:compileKotlinJvm UP-TO-DATE
> Task :reroll-adapters:input:ui-compose:compileJvmMainJava NO-SOURCE
> Task :reroll-adapters:input:ui-compose:jvmMainClasses UP-TO-DATE
> Task :reroll-app:desktop:checkNotices
> Task :reroll-adapters:input:ui-compose:jvmJar UP-TO-DATE
> Task :reroll-app:desktop:checkJvmMainComposeLibrariesCompatibility
> Task :reroll-app:desktop:kmpPartiallyResolvedDependenciesChecker
> Task :reroll-app:desktop:checkKotlinGradlePluginConfigurationErrors SKIPPED
> Task :reroll-adapters:output:dnd-files:compileKotlinJvm UP-TO-DATE
> Task :reroll-app:desktop:convertXmlValueResourcesForCommonMain NO-SOURCE
> Task :reroll-adapters:output:dnd-files:compileJvmMainJava NO-SOURCE
> Task :reroll-app:desktop:copyNonXmlValueResourcesForCommonMain NO-SOURCE
> Task :reroll-adapters:output:dnd-files:jvmMainClasses UP-TO-DATE
> Task :reroll-app:desktop:prepareComposeResourcesTaskForCommonMain NO-SOURCE
> Task :reroll-app:desktop:generateResourceAccessorsForCommonMain SKIPPED
> Task :reroll-app:desktop:convertXmlValueResourcesForJvmMain NO-SOURCE
> Task :reroll-app:desktop:copyNonXmlValueResourcesForJvmMain NO-SOURCE
> Task :reroll-app:desktop:prepareComposeResourcesTaskForJvmMain NO-SOURCE
> Task :reroll-app:desktop:generateResourceAccessorsForJvmMain SKIPPED
> Task :reroll-adapters:output:dnd-files:jvmJar UP-TO-DATE
> Task :reroll-app:desktop:generateActualResourceCollectorsForJvmMain SKIPPED
> Task :reroll-app:desktop:generateComposeResClass SKIPPED
> Task :reroll-app:desktop:generateExpectResourceCollectorsForCommonMain SKIPPED
> Task :reroll-app:desktop:checkJvmTestComposeLibrariesCompatibility
> Task :reroll-app:desktop:convertXmlValueResourcesForCommonTest NO-SOURCE
> Task :reroll-app:desktop:copyNonXmlValueResourcesForCommonTest NO-SOURCE
> Task :reroll-app:desktop:prepareComposeResourcesTaskForCommonTest NO-SOURCE
> Task :reroll-app:desktop:generateResourceAccessorsForCommonTest SKIPPED
> Task :reroll-app:desktop:convertXmlValueResourcesForJvmTest NO-SOURCE
> Task :reroll-app:desktop:copyNonXmlValueResourcesForJvmTest NO-SOURCE
> Task :reroll-app:desktop:prepareComposeResourcesTaskForJvmTest NO-SOURCE
> Task :reroll-app:desktop:generateResourceAccessorsForJvmTest SKIPPED
> Task :reroll-app:desktop:assembleJvmMainResources UP-TO-DATE
> Task :reroll-adapters:output:content-yaml:jvmTest UP-TO-DATE
> Task :reroll-app:desktop:jvmProcessResources UP-TO-DATE
> Task :reroll-app:desktop:processJvmMainResources SKIPPED
> Task :reroll-app:desktop:assembleJvmTestResources UP-TO-DATE
> Task :reroll-app:installed:compileKotlinJvm UP-TO-DATE
> Task :reroll-app:installed:compileJvmMainJava NO-SOURCE
> Task :reroll-app:installed:jvmMainClasses UP-TO-DATE
> Task :reroll-app:desktop:jvmTestProcessResources UP-TO-DATE
> Task :reroll-app:desktop:processJvmTestResources SKIPPED
> Task :reroll-app:installed:jvmJar UP-TO-DATE
> Task :reroll-app:desktop:compileKotlinJvm UP-TO-DATE
> Task :reroll-app:desktop:compileJvmMainJava NO-SOURCE
> Task :reroll-app:desktop:jvmMainClasses UP-TO-DATE
> Task :reroll-app:desktop:jvmJar UP-TO-DATE
> Task :reroll-adapters:input:ui-compose:compileTestKotlinJvm UP-TO-DATE
> Task :reroll-adapters:input:ui-compose:compileJvmTestJava NO-SOURCE
> Task :reroll-adapters:input:ui-compose:jvmTestClasses UP-TO-DATE
> Task :reroll-app:desktop:compileTestKotlinJvm UP-TO-DATE
> Task :reroll-app:desktop:compileJvmTestJava NO-SOURCE
> Task :reroll-app:desktop:jvmTestClasses UP-TO-DATE
> Task :reroll-app:desktop:packs UP-TO-DATE
> Task :reroll-app:desktop:jvmTest UP-TO-DATE
> Task :reroll-app:desktop:checkRuntime UP-TO-DATE
> Task :reroll-app:desktop:createRuntimeImage UP-TO-DATE
> Task :reroll-adapters:input:ui-compose:jvmTest UP-TO-DATE
> Task :reroll-adapters:input:ui-compose:finalizeTestRoborazziJvm SKIPPED
> Task :reroll-app:desktop:prepareAppResources UP-TO-DATE
> Task :reroll-app:desktop:unpackDefaultComposeDesktopJvmApplicationResources UP-TO-DATE
> Task :reroll-app:desktop:createDistributableImpl UP-TO-DATE
> Task :reroll-app:desktop:createDistributable UP-TO-DATE

BUILD SUCCESSFUL in 10s
100 actionable tasks: 23 executed, 77 up-to-date
Consider enabling configuration cache to speed up this build: https://docs.gradle.org/9.9.4/userguide/configuration_cache_enabling.html
```

## Run 20

Command: `PATH="$HOME/.nvm/versions/node/v26.13.0/bin:$PATH" npm run typecheck && PATH="$HOME/.nvm/versions/node/v26.13.0/bin:$PATH" npm run lint && PATH="$HOME/.nvm/versions/node/v26.13.0/bin:$PATH" npm run format:check && PATH="$HOME/.nvm/versions/node/v26.13.0/bin:$PATH" npm run check-pack:fixtures && cd kotlin && ./gradlew :reroll-app:desktop:checkNotices :reroll-application:usecase:jvmTest :reroll-adapters:output:github-releases:jvmTest :reroll-adapters:output:save-json:jvmTest :reroll-adapters:output:content-yaml:jvmTest :reroll-adapters:input:ui-compose:jvmTest :reroll-app:desktop:jvmTest :reroll-app:desktop:createDistributable`

End of the output:

```
:github-releases:kmpPartiallyResolvedDependenciesChecker
> Task :reroll-fixtures:test-kit:kmpPartiallyResolvedDependenciesChecker
> Task :reroll-adapters:output:save:kmpPartiallyResolvedDependenciesChecker
> Task :reroll-fixtures:system-d6:kmpPartiallyResolvedDependenciesChecker
> Task :reroll-domain:kernel:kmpPartiallyResolvedDependenciesChecker
> Task :reroll-domain:story:kmpPartiallyResolvedDependenciesChecker
> Task :reroll-application:port:kmpPartiallyResolvedDependenciesChecker
> Task :reroll-application:port:checkKotlinGradlePluginConfigurationErrors SKIPPED
> Task :reroll-domain:run:kmpPartiallyResolvedDependenciesChecker
> Task :reroll-adapters:output:save-json:kmpPartiallyResolvedDependenciesChecker
> Task :reroll-adapters:output:github-releases:checkKotlinGradlePluginConfigurationErrors SKIPPED
> Task :reroll-fixtures:test-kit:checkKotlinGradlePluginConfigurationErrors SKIPPED
> Task :reroll-fixtures:system-d6:checkKotlinGradlePluginConfigurationErrors SKIPPED
> Task :reroll-adapters:output:save:checkKotlinGradlePluginConfigurationErrors SKIPPED
> Task :reroll-application:usecase:checkKotlinGradlePluginConfigurationErrors SKIPPED
> Task :reroll-adapters:output:save-json:checkKotlinGradlePluginConfigurationErrors SKIPPED
> Task :reroll-adapters:output:content-yaml:kmpPartiallyResolvedDependenciesChecker
> Task :reroll-domain:kernel:checkKotlinGradlePluginConfigurationErrors SKIPPED
> Task :reroll-domain:story:checkKotlinGradlePluginConfigurationErrors SKIPPED
> Task :reroll-domain:run:checkKotlinGradlePluginConfigurationErrors SKIPPED
> Task :reroll-adapters:output:content-yaml:checkKotlinGradlePluginConfigurationErrors SKIPPED
> Task :reroll-fixtures:system-d6:jvmProcessResources NO-SOURCE
> Task :reroll-adapters:output:github-releases:jvmProcessResources NO-SOURCE
> Task :reroll-fixtures:test-kit:jvmProcessResources NO-SOURCE
> Task :reroll-fixtures:system-d6:processJvmMainResources SKIPPED
> Task :reroll-fixtures:test-kit:processJvmMainResources SKIPPED
> Task :reroll-adapters:output:github-releases:processJvmMainResources SKIPPED
> Task :reroll-adapters:output:save-json:jvmProcessResources NO-SOURCE
> Task :reroll-adapters:output:save-json:processJvmMainResources SKIPPED
> Task :reroll-adapters:output:content-yaml:jvmProcessResources NO-SOURCE
> Task :reroll-application:port:jvmProcessResources NO-SOURCE
> Task :reroll-domain:story:jvmProcessResources NO-SOURCE
> Task :reroll-application:usecase:jvmProcessResources NO-SOURCE
> Task :reroll-domain:run:jvmProcessResources NO-SOURCE
> Task :reroll-domain:story:processJvmMainResources SKIPPED
> Task :reroll-adapters:output:save:jvmProcessResources NO-SOURCE
> Task :reroll-adapters:output:content-yaml:processJvmMainResources SKIPPED
> Task :reroll-adapters:output:save-json:jvmTestProcessResources NO-SOURCE
> Task :reroll-application:port:processJvmMainResources SKIPPED
> Task :reroll-adapters:output:github-releases:jvmTestProcessResources NO-SOURCE
> Task :reroll-domain:run:processJvmMainResources SKIPPED
> Task :reroll-application:usecase:processJvmMainResources SKIPPED
> Task :reroll-adapters:output:save:processJvmMainResources SKIPPED
> Task :reroll-adapters:output:save-json:processJvmTestResources SKIPPED
> Task :reroll-plugins:dnd:kmpPartiallyResolvedDependenciesChecker
> Task :reroll-adapters:output:dnd-files:kmpPartiallyResolvedDependenciesChecker
> Task :reroll-app:installed:kmpPartiallyResolvedDependenciesChecker
> Task :reroll-adapters:output:content-yaml:jvmTestProcessResources NO-SOURCE
> Task :reroll-adapters:output:dnd-view:kmpPartiallyResolvedDependenciesChecker
> Task :reroll-adapters:output:github-releases:processJvmTestResources SKIPPED
> Task :reroll-app:installed:checkKotlinGradlePluginConfigurationErrors SKIPPED
> Task :reroll-adapters:output:dnd-files:checkKotlinGradlePluginConfigurationErrors SKIPPED
> Task :reroll-adapters:output:content-yaml:processJvmTestResources SKIPPED
> Task :reroll-application:usecase:jvmTestProcessResources NO-SOURCE
> Task :reroll-plugins:dnd:checkKotlinGradlePluginConfigurationErrors SKIPPED
> Task :reroll-adapters:output:dnd-view:checkKotlinGradlePluginConfigurationErrors SKIPPED
> Task :reroll-application:usecase:processJvmTestResources SKIPPED
> Task :reroll-app:installed:jvmProcessResources NO-SOURCE
> Task :reroll-adapters:output:dnd-files:jvmProcessResources NO-SOURCE
> Task :reroll-adapters:output:dnd-view:jvmProcessResources NO-SOURCE
> Task :reroll-plugins:dnd:jvmProcessResources NO-SOURCE
> Task :reroll-adapters:output:dnd-files:processJvmMainResources SKIPPED
> Task :reroll-app:installed:processJvmMainResources SKIPPED
> Task :reroll-adapters:output:dnd-view:processJvmMainResources SKIPPED
> Task :reroll-plugins:dnd:processJvmMainResources SKIPPED
> Task :third-party:concentus:compileJava UP-TO-DATE
> Task :third-party:concentus:processResources NO-SOURCE
> Task :third-party:concentus:classes UP-TO-DATE
> Task :third-party:concentus:jar UP-TO-DATE
> Task :reroll-domain:kernel:compileKotlinJvm UP-TO-DATE
> Task :reroll-domain:kernel:compileJvmMainJava NO-SOURCE
> Task :reroll-domain:kernel:jvmProcessResources NO-SOURCE
> Task :reroll-domain:kernel:processJvmMainResources SKIPPED
> Task :reroll-domain:kernel:jvmMainClasses UP-TO-DATE
> Task :reroll-domain:kernel:jvmJar UP-TO-DATE
> Task :reroll-fixtures:system-d6:compileKotlinJvm UP-TO-DATE
> Task :reroll-fixtures:system-d6:compileJvmMainJava NO-SOURCE
> Task :reroll-fixtures:system-d6:jvmMainClasses UP-TO-DATE
> Task :reroll-fixtures:system-d6:jvmJar UP-TO-DATE
> Task :reroll-domain:story:compileKotlinJvm UP-TO-DATE
> Task :reroll-domain:story:compileJvmMainJava NO-SOURCE
> Task :reroll-domain:story:jvmMainClasses UP-TO-DATE
> Task :reroll-domain:story:jvmJar UP-TO-DATE
> Task :reroll-adapters:input:ui-compose:checkJvmMainComposeLibrariesCompatibility
> Task :reroll-adapters:input:ui-compose:kmpPartiallyResolvedDependenciesChecker
> Task :reroll-adapters:input:ui-compose:checkKotlinGradlePluginConfigurationErrors SKIPPED
> Task :reroll-adapters:input:ui-compose:convertXmlValueResourcesForCommonMain NO-SOURCE
> Task :reroll-adapters:input:ui-compose:copyNonXmlValueResourcesForCommonMain UP-TO-DATE
> Task :reroll-adapters:input:ui-compose:prepareComposeResourcesTaskForCommonMain UP-TO-DATE
> Task :reroll-domain:run:compileKotlinJvm UP-TO-DATE
> Task :reroll-adapters:input:ui-compose:generateResourceAccessorsForCommonMain UP-TO-DATE
> Task :reroll-domain:run:compileJvmMainJava NO-SOURCE
> Task :reroll-adapters:input:ui-compose:convertXmlValueResourcesForJvmMain NO-SOURCE
> Task :reroll-domain:run:jvmMainClasses UP-TO-DATE
> Task :reroll-adapters:input:ui-compose:copyNonXmlValueResourcesForJvmMain NO-SOURCE
> Task :reroll-adapters:input:ui-compose:prepareComposeResourcesTaskForJvmMain NO-SOURCE
> Task :reroll-adapters:input:ui-compose:generateResourceAccessorsForJvmMain NO-SOURCE
> Task :reroll-domain:run:jvmJar UP-TO-DATE
> Task :reroll-adapters:input:ui-compose:generateActualResourceCollectorsForJvmMain UP-TO-DATE
> Task :reroll-adapters:input:ui-compose:generateComposeResClass UP-TO-DATE
> Task :reroll-adapters:input:ui-compose:generateExpectResourceCollectorsForCommonMain UP-TO-DATE
> Task :reroll-plugins:dnd:compileKotlinJvm UP-TO-DATE
> Task :reroll-adapters:input:ui-compose:checkJvmTestComposeLibrariesCompatibility
> Task :reroll-plugins:dnd:compileJvmMainJava NO-SOURCE
> Task :reroll-plugins:dnd:jvmMainClasses UP-TO-DATE
> Task :reroll-adapters:input:ui-compose:convertXmlValueResourcesForCommonTest NO-SOURCE
> Task :reroll-adapters:input:ui-compose:copyNonXmlValueResourcesForCommonTest NO-SOURCE
> Task :reroll-adapters:input:ui-compose:prepareComposeResourcesTaskForCommonTest NO-SOURCE
> Task :reroll-plugins:dnd:jvmJar UP-TO-DATE
> Task :reroll-adapters:input:ui-compose:generateResourceAccessorsForCommonTest NO-SOURCE
> Task :reroll-adapters:input:ui-compose:convertXmlValueResourcesForJvmTest NO-SOURCE
> Task :reroll-adapters:input:ui-compose:copyNonXmlValueResourcesForJvmTest NO-SOURCE
> Task :reroll-adapters:input:ui-compose:prepareComposeResourcesTaskForJvmTest NO-SOURCE
> Task :reroll-adapters:input:ui-compose:generateResourceAccessorsForJvmTest NO-SOURCE
> Task :reroll-adapters:input:ui-compose:assembleJvmMainResources UP-TO-DATE
> Task :reroll-adapters:input:ui-compose:jvmProcessResources UP-TO-DATE
> Task :reroll-adapters:input:ui-compose:processJvmMainResources SKIPPED
> Task :reroll-adapters:input:ui-compose:assembleJvmTestResources UP-TO-DATE
> Task :reroll-application:port:compileKotlinJvm UP-TO-DATE
> Task :reroll-adapters:input:ui-compose:jvmTestProcessResources UP-TO-DATE
> Task :reroll-adapters:input:ui-compose:processJvmTestResources SKIPPED
> Task :reroll-application:port:compileJvmMainJava NO-SOURCE
> Task :reroll-application:port:jvmMainClasses UP-TO-DATE
> Task :reroll-application:port:jvmJar UP-TO-DATE
> Task :reroll-fixtures:test-kit:compileKotlinJvm UP-TO-DATE
> Task :reroll-app:desktop:checkNotices
> Task :reroll-fixtures:test-kit:compileJvmMainJava NO-SOURCE
> Task :reroll-application:usecase:compileKotlinJvm UP-TO-DATE
> Task :reroll-fixtures:test-kit:jvmMainClasses UP-TO-DATE
> Task :reroll-app:desktop:checkJvmMainComposeLibrariesCompatibility
> Task :reroll-application:usecase:compileJvmMainJava NO-SOURCE
> Task :reroll-app:desktop:kmpPartiallyResolvedDependenciesChecker
> Task :reroll-app:desktop:checkKotlinGradlePluginConfigurationErrors SKIPPED
> Task :reroll-application:usecase:jvmMainClasses UP-TO-DATE
> Task :reroll-adapters:output:github-releases:compileKotlinJvm UP-TO-DATE
> Task :reroll-app:desktop:convertXmlValueResourcesForCommonMain NO-SOURCE
> Task :reroll-app:desktop:copyNonXmlValueResourcesForCommonMain NO-SOURCE
> Task :reroll-app:desktop:prepareComposeResourcesTaskForCommonMain NO-SOURCE
> Task :reroll-adapters:output:github-releases:compileJvmMainJava NO-SOURCE
> Task :reroll-adapters:output:github-releases:jvmMainClasses UP-TO-DATE
> Task :reroll-app:desktop:generateResourceAccessorsForCommonMain SKIPPED
> Task :reroll-fixtures:test-kit:jvmJar UP-TO-DATE
> Task :reroll-application:usecase:jvmJar UP-TO-DATE
> Task :reroll-app:desktop:convertXmlValueResourcesForJvmMain NO-SOURCE
> Task :reroll-app:desktop:copyNonXmlValueResourcesForJvmMain NO-SOURCE
> Task :reroll-adapters:output:github-releases:jvmJar UP-TO-DATE
> Task :reroll-app:desktop:prepareComposeResourcesTaskForJvmMain NO-SOURCE
> Task :reroll-app:desktop:generateResourceAccessorsForJvmMain SKIPPED
> Task :reroll-app:desktop:generateActualResourceCollectorsForJvmMain SKIPPED
> Task :reroll-app:desktop:generateComposeResClass SKIPPED
> Task :reroll-app:desktop:generateExpectResourceCollectorsForCommonMain SKIPPED
> Task :reroll-adapters:output:dnd-view:compileKotlinJvm UP-TO-DATE
> Task :reroll-adapters:output:save:compileKotlinJvm UP-TO-DATE
> Task :reroll-adapters:output:dnd-view:compileJvmMainJava NO-SOURCE
> Task :reroll-adapters:output:dnd-view:jvmMainClasses UP-TO-DATE
> Task :reroll-adapters:output:save:compileJvmMainJava NO-SOURCE
> Task :reroll-adapters:output:save:jvmMainClasses UP-TO-DATE
> Task :reroll-adapters:output:dnd-view:jvmJar UP-TO-DATE
> Task :reroll-adapters:output:save:jvmJar UP-TO-DATE
> Task :reroll-app:desktop:checkJvmTestComposeLibrariesCompatibility
> Task :reroll-app:desktop:convertXmlValueResourcesForCommonTest NO-SOURCE
> Task :reroll-app:desktop:copyNonXmlValueResourcesForCommonTest NO-SOURCE
> Task :reroll-app:desktop:prepareComposeResourcesTaskForCommonTest NO-SOURCE
> Task :reroll-app:desktop:generateResourceAccessorsForCommonTest SKIPPED
> Task :reroll-app:desktop:convertXmlValueResourcesForJvmTest NO-SOURCE
> Task :reroll-app:desktop:copyNonXmlValueResourcesForJvmTest NO-SOURCE
> Task :reroll-app:desktop:prepareComposeResourcesTaskForJvmTest NO-SOURCE
> Task :reroll-app:desktop:generateResourceAccessorsForJvmTest SKIPPED
> Task :reroll-app:desktop:assembleJvmMainResources UP-TO-DATE
> Task :reroll-app:desktop:jvmProcessResources UP-TO-DATE
> Task :reroll-app:desktop:processJvmMainResources SKIPPED
> Task :reroll-app:desktop:assembleJvmTestResources UP-TO-DATE
> Task :reroll-adapters:output:content-yaml:compileKotlinJvm UP-TO-DATE
> Task :reroll-adapters:output:save-json:compileKotlinJvm UP-TO-DATE
> Task :reroll-adapters:output:save-json:compileJvmMainJava NO-SOURCE
> Task :reroll-adapters:output:content-yaml:compileJvmMainJava NO-SOURCE
> Task :reroll-adapters:output:save-json:jvmMainClasses UP-TO-DATE
> Task :reroll-adapters:output:content-yaml:jvmMainClasses UP-TO-DATE
> Task :reroll-adapters:output:save-json:jvmJar UP-TO-DATE
> Task :reroll-adapters:output:content-yaml:jvmJar UP-TO-DATE
> Task :reroll-app:desktop:jvmTestProcessResources UP-TO-DATE
> Task :reroll-app:desktop:processJvmTestResources SKIPPED
> Task :reroll-adapters:output:github-releases:compileTestKotlinJvm UP-TO-DATE
> Task :reroll-app:desktop:packs UP-TO-DATE
> Task :reroll-adapters:output:github-releases:compileJvmTestJava NO-SOURCE
> Task :reroll-adapters:output:github-releases:jvmTestClasses UP-TO-DATE
> Task :reroll-adapters:output:save-json:compileTestKotlinJvm UP-TO-DATE
> Task :reroll-adapters:output:save-json:compileJvmTestJava NO-SOURCE
> Task :reroll-adapters:output:save-json:jvmTestClasses UP-TO-DATE
> Task :reroll-adapters:output:content-yaml:compileTestKotlinJvm UP-TO-DATE
> Task :reroll-adapters:output:content-yaml:compileJvmTestJava NO-SOURCE
> Task :reroll-adapters:output:content-yaml:jvmTestClasses UP-TO-DATE
> Task :reroll-adapters:output:github-releases:jvmTest UP-TO-DATE
> Task :reroll-adapters:output:save-json:jvmTest UP-TO-DATE
> Task :reroll-adapters:input:ui-compose:compileKotlinJvm UP-TO-DATE
> Task :reroll-adapters:input:ui-compose:compileJvmMainJava NO-SOURCE
> Task :reroll-adapters:input:ui-compose:jvmMainClasses UP-TO-DATE
> Task :reroll-adapters:input:ui-compose:jvmJar UP-TO-DATE
> Task :reroll-application:usecase:compileTestKotlinJvm UP-TO-DATE
> Task :reroll-application:usecase:compileJvmTestJava NO-SOURCE
> Task :reroll-application:usecase:jvmTestClasses UP-TO-DATE
> Task :reroll-adapters:output:dnd-files:compileKotlinJvm UP-TO-DATE
> Task :reroll-adapters:output:dnd-files:compileJvmMainJava NO-SOURCE
> Task :reroll-adapters:output:dnd-files:jvmMainClasses UP-TO-DATE
> Task :reroll-adapters:output:dnd-files:jvmJar UP-TO-DATE
> Task :reroll-app:desktop:checkRuntime UP-TO-DATE
> Task :reroll-application:usecase:jvmTest UP-TO-DATE
> Task :reroll-app:desktop:createRuntimeImage UP-TO-DATE
> Task :reroll-app:installed:compileKotlinJvm UP-TO-DATE
> Task :reroll-app:installed:compileJvmMainJava NO-SOURCE
> Task :reroll-app:installed:jvmMainClasses UP-TO-DATE
> Task :reroll-app:installed:jvmJar UP-TO-DATE
> Task :reroll-adapters:output:content-yaml:jvmTest UP-TO-DATE
> Task :reroll-app:desktop:prepareAppResources UP-TO-DATE
> Task :reroll-app:desktop:compileKotlinJvm UP-TO-DATE
> Task :reroll-app:desktop:compileJvmMainJava NO-SOURCE
> Task :reroll-app:desktop:jvmMainClasses UP-TO-DATE
> Task :reroll-app:desktop:jvmJar UP-TO-DATE
> Task :reroll-adapters:input:ui-compose:compileTestKotlinJvm UP-TO-DATE
> Task :reroll-adapters:input:ui-compose:compileJvmTestJava NO-SOURCE
> Task :reroll-adapters:input:ui-compose:jvmTestClasses UP-TO-DATE
> Task :reroll-app:desktop:compileTestKotlinJvm UP-TO-DATE
> Task :reroll-app:desktop:compileJvmTestJava NO-SOURCE
> Task :reroll-app:desktop:jvmTestClasses UP-TO-DATE
> Task :reroll-app:desktop:jvmTest UP-TO-DATE
> Task :reroll-app:desktop:unpackDefaultComposeDesktopJvmApplicationResources UP-TO-DATE
> Task :reroll-app:desktop:createDistributableImpl UP-TO-DATE
> Task :reroll-app:desktop:createDistributable UP-TO-DATE
> Task :reroll-adapters:input:ui-compose:jvmTest UP-TO-DATE
> Task :reroll-adapters:input:ui-compose:finalizeTestRoborazziJvm SKIPPED

BUILD SUCCESSFUL in 12s
100 actionable tasks: 23 executed, 77 up-to-date
Consider enabling configuration cache to speed up this build: https://docs.gradle.org/9.9.4/userguide/configuration_cache_enabling.html
```

## Run 21

Command: `PATH="$HOME/.nvm/versions/node/v26.13.0/bin:$PATH" npm run typecheck && PATH="$HOME/.nvm/versions/node/v26.13.0/bin:$PATH" npm run lint && PATH="$HOME/.nvm/versions/node/v26.13.0/bin:$PATH" npm run format:check && PATH="$HOME/.nvm/versions/node/v26.13.0/bin:$PATH" npm run check-pack:fixtures && cd kotlin && ./gradlew :reroll-app:desktop:checkNotices :reroll-application:usecase:jvmTest :reroll-adapters:output:github-releases:jvmTest :reroll-adapters:output:save-json:jvmTest :reroll-adapters:output:content-yaml:jvmTest :reroll-adapters:input:ui-compose:jvmTest :reroll-app:desktop:jvmTest :reroll-app:desktop:createDistributable`

End of the output:

```
un:kmpPartiallyResolvedDependenciesChecker
> Task :reroll-fixtures:system-d6:kmpPartiallyResolvedDependenciesChecker
> Task :reroll-adapters:output:content-yaml:kmpPartiallyResolvedDependenciesChecker
> Task :reroll-domain:story:kmpPartiallyResolvedDependenciesChecker
> Task :reroll-fixtures:test-kit:kmpPartiallyResolvedDependenciesChecker
> Task :reroll-domain:kernel:kmpPartiallyResolvedDependenciesChecker
> Task :reroll-adapters:output:save:kmpPartiallyResolvedDependenciesChecker
> Task :reroll-application:port:kmpPartiallyResolvedDependenciesChecker
> Task :reroll-adapters:output:save-json:checkKotlinGradlePluginConfigurationErrors SKIPPED
> Task :reroll-application:usecase:kmpPartiallyResolvedDependenciesChecker
> Task :reroll-adapters:output:github-releases:kmpPartiallyResolvedDependenciesChecker
> Task :reroll-domain:run:checkKotlinGradlePluginConfigurationErrors SKIPPED
> Task :reroll-fixtures:system-d6:checkKotlinGradlePluginConfigurationErrors SKIPPED
> Task :reroll-domain:story:checkKotlinGradlePluginConfigurationErrors SKIPPED
> Task :reroll-application:port:checkKotlinGradlePluginConfigurationErrors SKIPPED
> Task :reroll-adapters:output:github-releases:checkKotlinGradlePluginConfigurationErrors SKIPPED
> Task :reroll-adapters:output:save:checkKotlinGradlePluginConfigurationErrors SKIPPED
> Task :reroll-fixtures:test-kit:checkKotlinGradlePluginConfigurationErrors SKIPPED
> Task :reroll-domain:kernel:checkKotlinGradlePluginConfigurationErrors SKIPPED
> Task :reroll-application:usecase:checkKotlinGradlePluginConfigurationErrors SKIPPED
> Task :reroll-adapters:output:content-yaml:checkKotlinGradlePluginConfigurationErrors SKIPPED
> Task :reroll-adapters:output:save-json:jvmProcessResources NO-SOURCE
> Task :reroll-adapters:output:github-releases:jvmProcessResources NO-SOURCE
> Task :reroll-adapters:output:save-json:processJvmMainResources SKIPPED
> Task :reroll-application:port:jvmProcessResources NO-SOURCE
> Task :reroll-domain:run:jvmProcessResources NO-SOURCE
> Task :reroll-adapters:output:github-releases:processJvmMainResources SKIPPED
> Task :reroll-fixtures:test-kit:jvmProcessResources NO-SOURCE
> Task :reroll-adapters:output:content-yaml:jvmProcessResources NO-SOURCE
> Task :reroll-adapters:output:save:jvmProcessResources NO-SOURCE
> Task :reroll-domain:story:jvmProcessResources NO-SOURCE
> Task :reroll-adapters:output:content-yaml:processJvmMainResources SKIPPED
> Task :reroll-application:usecase:jvmProcessResources NO-SOURCE
> Task :reroll-application:port:processJvmMainResources SKIPPED
> Task :reroll-fixtures:system-d6:jvmProcessResources NO-SOURCE
> Task :reroll-fixtures:test-kit:processJvmMainResources SKIPPED
> Task :reroll-domain:run:processJvmMainResources SKIPPED
> Task :reroll-adapters:output:save:processJvmMainResources SKIPPED
> Task :reroll-adapters:output:save-json:jvmTestProcessResources NO-SOURCE
> Task :reroll-application:usecase:processJvmMainResources SKIPPED
> Task :reroll-adapters:output:github-releases:jvmTestProcessResources NO-SOURCE
> Task :reroll-domain:story:processJvmMainResources SKIPPED
> Task :reroll-adapters:output:content-yaml:jvmTestProcessResources NO-SOURCE
> Task :reroll-app:installed:kmpPartiallyResolvedDependenciesChecker
> Task :reroll-fixtures:system-d6:processJvmMainResources SKIPPED
> Task :reroll-adapters:output:save-json:processJvmTestResources SKIPPED
> Task :reroll-adapters:output:github-releases:processJvmTestResources SKIPPED
> Task :reroll-adapters:output:content-yaml:processJvmTestResources SKIPPED
> Task :reroll-plugins:dnd:kmpPartiallyResolvedDependenciesChecker
> Task :reroll-app:installed:checkKotlinGradlePluginConfigurationErrors SKIPPED
> Task :reroll-application:usecase:jvmTestProcessResources NO-SOURCE
> Task :reroll-adapters:output:dnd-files:kmpPartiallyResolvedDependenciesChecker
> Task :reroll-plugins:dnd:checkKotlinGradlePluginConfigurationErrors SKIPPED
> Task :reroll-adapters:output:dnd-view:kmpPartiallyResolvedDependenciesChecker
> Task :reroll-adapters:output:dnd-files:checkKotlinGradlePluginConfigurationErrors SKIPPED
> Task :reroll-adapters:output:dnd-view:checkKotlinGradlePluginConfigurationErrors SKIPPED
> Task :reroll-application:usecase:processJvmTestResources SKIPPED
> Task :reroll-app:installed:jvmProcessResources NO-SOURCE
> Task :reroll-app:installed:processJvmMainResources SKIPPED
> Task :reroll-adapters:output:dnd-files:jvmProcessResources NO-SOURCE
> Task :reroll-plugins:dnd:jvmProcessResources NO-SOURCE
> Task :reroll-adapters:output:dnd-files:processJvmMainResources SKIPPED
> Task :reroll-adapters:output:dnd-view:jvmProcessResources NO-SOURCE
> Task :reroll-plugins:dnd:processJvmMainResources SKIPPED
> Task :reroll-adapters:output:dnd-view:processJvmMainResources SKIPPED
> Task :third-party:concentus:compileJava UP-TO-DATE
> Task :third-party:concentus:processResources NO-SOURCE
> Task :third-party:concentus:classes UP-TO-DATE
> Task :third-party:concentus:jar UP-TO-DATE
> Task :reroll-domain:kernel:compileKotlinJvm UP-TO-DATE
> Task :reroll-domain:kernel:compileJvmMainJava NO-SOURCE
> Task :reroll-domain:kernel:jvmProcessResources NO-SOURCE
> Task :reroll-domain:kernel:processJvmMainResources SKIPPED
> Task :reroll-domain:kernel:jvmMainClasses UP-TO-DATE
> Task :reroll-domain:kernel:jvmJar UP-TO-DATE
> Task :reroll-fixtures:system-d6:compileKotlinJvm UP-TO-DATE
> Task :reroll-fixtures:system-d6:compileJvmMainJava NO-SOURCE
> Task :reroll-fixtures:system-d6:jvmMainClasses UP-TO-DATE
> Task :reroll-fixtures:system-d6:jvmJar UP-TO-DATE
> Task :reroll-adapters:input:ui-compose:checkJvmMainComposeLibrariesCompatibility
> Task :reroll-adapters:input:ui-compose:kmpPartiallyResolvedDependenciesChecker
> Task :reroll-adapters:input:ui-compose:checkKotlinGradlePluginConfigurationErrors SKIPPED
> Task :reroll-domain:story:compileKotlinJvm UP-TO-DATE
> Task :reroll-domain:story:compileJvmMainJava NO-SOURCE
> Task :reroll-adapters:input:ui-compose:convertXmlValueResourcesForCommonMain NO-SOURCE
> Task :reroll-domain:story:jvmMainClasses UP-TO-DATE
> Task :reroll-domain:story:jvmJar UP-TO-DATE
> Task :reroll-adapters:input:ui-compose:copyNonXmlValueResourcesForCommonMain UP-TO-DATE
> Task :reroll-adapters:input:ui-compose:prepareComposeResourcesTaskForCommonMain UP-TO-DATE
> Task :reroll-adapters:input:ui-compose:generateResourceAccessorsForCommonMain UP-TO-DATE
> Task :reroll-adapters:input:ui-compose:convertXmlValueResourcesForJvmMain NO-SOURCE
> Task :reroll-adapters:input:ui-compose:copyNonXmlValueResourcesForJvmMain NO-SOURCE
> Task :reroll-adapters:input:ui-compose:prepareComposeResourcesTaskForJvmMain NO-SOURCE
> Task :reroll-adapters:input:ui-compose:generateResourceAccessorsForJvmMain NO-SOURCE
> Task :reroll-adapters:input:ui-compose:generateActualResourceCollectorsForJvmMain UP-TO-DATE
> Task :reroll-adapters:input:ui-compose:generateComposeResClass UP-TO-DATE
> Task :reroll-adapters:input:ui-compose:generateExpectResourceCollectorsForCommonMain UP-TO-DATE
> Task :reroll-domain:run:compileKotlinJvm UP-TO-DATE
> Task :reroll-domain:run:compileJvmMainJava NO-SOURCE
> Task :reroll-domain:run:jvmMainClasses UP-TO-DATE
> Task :reroll-domain:run:jvmJar UP-TO-DATE
> Task :reroll-adapters:input:ui-compose:checkJvmTestComposeLibrariesCompatibility
> Task :reroll-adapters:input:ui-compose:convertXmlValueResourcesForCommonTest NO-SOURCE
> Task :reroll-adapters:input:ui-compose:copyNonXmlValueResourcesForCommonTest NO-SOURCE
> Task :reroll-adapters:input:ui-compose:prepareComposeResourcesTaskForCommonTest NO-SOURCE
> Task :reroll-adapters:input:ui-compose:generateResourceAccessorsForCommonTest NO-SOURCE
> Task :reroll-adapters:input:ui-compose:convertXmlValueResourcesForJvmTest NO-SOURCE
> Task :reroll-adapters:input:ui-compose:copyNonXmlValueResourcesForJvmTest NO-SOURCE
> Task :reroll-adapters:input:ui-compose:prepareComposeResourcesTaskForJvmTest NO-SOURCE
> Task :reroll-adapters:input:ui-compose:generateResourceAccessorsForJvmTest NO-SOURCE
> Task :reroll-adapters:input:ui-compose:assembleJvmMainResources UP-TO-DATE
> Task :reroll-application:port:compileKotlinJvm UP-TO-DATE
> Task :reroll-application:port:compileJvmMainJava NO-SOURCE
> Task :reroll-application:port:jvmMainClasses UP-TO-DATE
> Task :reroll-adapters:input:ui-compose:jvmProcessResources UP-TO-DATE
> Task :reroll-adapters:input:ui-compose:processJvmMainResources SKIPPED
> Task :reroll-adapters:input:ui-compose:assembleJvmTestResources UP-TO-DATE
> Task :reroll-application:port:jvmJar UP-TO-DATE
> Task :reroll-plugins:dnd:compileKotlinJvm UP-TO-DATE
> Task :reroll-plugins:dnd:compileJvmMainJava NO-SOURCE
> Task :reroll-plugins:dnd:jvmMainClasses UP-TO-DATE
> Task :reroll-plugins:dnd:jvmJar UP-TO-DATE
> Task :reroll-adapters:input:ui-compose:jvmTestProcessResources UP-TO-DATE
> Task :reroll-app:desktop:checkNotices
> Task :reroll-app:desktop:checkJvmMainComposeLibrariesCompatibility
> Task :reroll-app:desktop:kmpPartiallyResolvedDependenciesChecker
> Task :reroll-app:desktop:checkKotlinGradlePluginConfigurationErrors SKIPPED
> Task :reroll-app:desktop:convertXmlValueResourcesForCommonMain NO-SOURCE
> Task :reroll-app:desktop:copyNonXmlValueResourcesForCommonMain NO-SOURCE
> Task :reroll-app:desktop:prepareComposeResourcesTaskForCommonMain NO-SOURCE
> Task :reroll-app:desktop:generateResourceAccessorsForCommonMain SKIPPED
> Task :reroll-app:desktop:convertXmlValueResourcesForJvmMain NO-SOURCE
> Task :reroll-app:desktop:copyNonXmlValueResourcesForJvmMain NO-SOURCE
> Task :reroll-app:desktop:prepareComposeResourcesTaskForJvmMain NO-SOURCE
> Task :reroll-app:desktop:generateResourceAccessorsForJvmMain SKIPPED
> Task :reroll-app:desktop:generateActualResourceCollectorsForJvmMain SKIPPED
> Task :reroll-app:desktop:generateComposeResClass SKIPPED
> Task :reroll-app:desktop:generateExpectResourceCollectorsForCommonMain SKIPPED
> Task :reroll-app:desktop:checkJvmTestComposeLibrariesCompatibility
> Task :reroll-app:desktop:convertXmlValueResourcesForCommonTest NO-SOURCE
> Task :reroll-app:desktop:copyNonXmlValueResourcesForCommonTest NO-SOURCE
> Task :reroll-app:desktop:prepareComposeResourcesTaskForCommonTest NO-SOURCE
> Task :reroll-app:desktop:generateResourceAccessorsForCommonTest SKIPPED
> Task :reroll-app:desktop:convertXmlValueResourcesForJvmTest NO-SOURCE
> Task :reroll-app:desktop:copyNonXmlValueResourcesForJvmTest NO-SOURCE
> Task :reroll-app:desktop:prepareComposeResourcesTaskForJvmTest NO-SOURCE
> Task :reroll-app:desktop:generateResourceAccessorsForJvmTest SKIPPED
> Task :reroll-fixtures:test-kit:compileKotlinJvm UP-TO-DATE
> Task :reroll-adapters:output:github-releases:compileKotlinJvm UP-TO-DATE
> Task :reroll-adapters:output:github-releases:compileJvmMainJava NO-SOURCE
> Task :reroll-adapters:output:github-releases:jvmMainClasses UP-TO-DATE
> Task :reroll-fixtures:test-kit:compileJvmMainJava NO-SOURCE
> Task :reroll-fixtures:test-kit:jvmMainClasses UP-TO-DATE
> Task :reroll-application:usecase:compileKotlinJvm UP-TO-DATE
> Task :reroll-application:usecase:compileJvmMainJava NO-SOURCE
> Task :reroll-application:usecase:jvmMainClasses UP-TO-DATE
> Task :reroll-fixtures:test-kit:jvmJar UP-TO-DATE
> Task :reroll-adapters:output:github-releases:jvmJar UP-TO-DATE
> Task :reroll-application:usecase:jvmJar UP-TO-DATE
> Task :reroll-adapters:output:save:compileKotlinJvm UP-TO-DATE
> Task :reroll-adapters:output:save:compileJvmMainJava NO-SOURCE
> Task :reroll-adapters:output:save:jvmMainClasses UP-TO-DATE
> Task :reroll-adapters:output:dnd-view:compileKotlinJvm UP-TO-DATE
> Task :reroll-adapters:output:save:jvmJar UP-TO-DATE
> Task :reroll-adapters:output:dnd-view:compileJvmMainJava NO-SOURCE
> Task :reroll-adapters:output:dnd-view:jvmMainClasses UP-TO-DATE
> Task :reroll-adapters:output:dnd-view:jvmJar UP-TO-DATE
> Task :reroll-app:desktop:assembleJvmMainResources UP-TO-DATE
> Task :reroll-app:desktop:jvmProcessResources UP-TO-DATE
> Task :reroll-app:desktop:processJvmMainResources SKIPPED
> Task :reroll-app:desktop:assembleJvmTestResources UP-TO-DATE
> Task :reroll-adapters:output:save-json:compileKotlinJvm UP-TO-DATE
> Task :reroll-adapters:output:save-json:compileJvmMainJava NO-SOURCE
> Task :reroll-adapters:output:save-json:jvmMainClasses UP-TO-DATE
> Task :reroll-adapters:output:save-json:jvmJar UP-TO-DATE
> Task :reroll-adapters:output:content-yaml:compileKotlinJvm UP-TO-DATE
> Task :reroll-adapters:output:content-yaml:compileJvmMainJava NO-SOURCE
> Task :reroll-adapters:output:content-yaml:jvmMainClasses UP-TO-DATE
> Task :reroll-adapters:output:content-yaml:jvmJar UP-TO-DATE
> Task :reroll-app:desktop:jvmTestProcessResources UP-TO-DATE
> Task :reroll-app:desktop:processJvmTestResources SKIPPED
> Task :reroll-application:usecase:compileTestKotlinJvm UP-TO-DATE
> Task :reroll-application:usecase:compileJvmTestJava NO-SOURCE
> Task :reroll-application:usecase:jvmTestClasses UP-TO-DATE
> Task :reroll-adapters:output:github-releases:compileTestKotlinJvm UP-TO-DATE
> Task :reroll-adapters:output:save-json:compileTestKotlinJvm UP-TO-DATE
> Task :reroll-adapters:output:github-releases:compileJvmTestJava NO-SOURCE
> Task :reroll-adapters:output:github-releases:jvmTestClasses UP-TO-DATE
> Task :reroll-adapters:output:save-json:compileJvmTestJava NO-SOURCE
> Task :reroll-adapters:output:save-json:jvmTestClasses UP-TO-DATE
> Task :reroll-app:desktop:packs UP-TO-DATE
> Task :reroll-adapters:output:github-releases:jvmTest UP-TO-DATE
> Task :reroll-adapters:output:save-json:jvmTest UP-TO-DATE
> Task :reroll-adapters:output:content-yaml:compileTestKotlinJvm UP-TO-DATE
> Task :reroll-adapters:output:content-yaml:compileJvmTestJava NO-SOURCE
> Task :reroll-adapters:output:content-yaml:jvmTestClasses UP-TO-DATE
> Task :reroll-application:usecase:jvmTest UP-TO-DATE
> Task :reroll-adapters:input:ui-compose:compileKotlinJvm UP-TO-DATE
> Task :reroll-adapters:input:ui-compose:compileJvmMainJava NO-SOURCE
> Task :reroll-adapters:input:ui-compose:jvmMainClasses UP-TO-DATE
> Task :reroll-adapters:input:ui-compose:jvmJar UP-TO-DATE
> Task :reroll-app:desktop:checkRuntime UP-TO-DATE
> Task :reroll-adapters:output:dnd-files:compileKotlinJvm UP-TO-DATE
> Task :reroll-adapters:output:dnd-files:compileJvmMainJava NO-SOURCE
> Task :reroll-adapters:output:dnd-files:jvmMainClasses UP-TO-DATE
> Task :reroll-adapters:output:dnd-files:jvmJar UP-TO-DATE
> Task :reroll-app:desktop:createRuntimeImage UP-TO-DATE
> Task :reroll-app:desktop:prepareAppResources UP-TO-DATE
> Task :reroll-adapters:output:content-yaml:jvmTest UP-TO-DATE
> Task :reroll-app:desktop:unpackDefaultComposeDesktopJvmApplicationResources UP-TO-DATE
> Task :reroll-app:installed:compileKotlinJvm UP-TO-DATE
> Task :reroll-app:installed:compileJvmMainJava NO-SOURCE
> Task :reroll-app:installed:jvmMainClasses UP-TO-DATE
> Task :reroll-app:installed:jvmJar UP-TO-DATE
> Task :reroll-app:desktop:compileKotlinJvm UP-TO-DATE
> Task :reroll-app:desktop:compileJvmMainJava NO-SOURCE
> Task :reroll-app:desktop:jvmMainClasses UP-TO-DATE
> Task :reroll-app:desktop:jvmJar UP-TO-DATE
> Task :reroll-adapters:input:ui-compose:compileTestKotlinJvm UP-TO-DATE
> Task :reroll-adapters:input:ui-compose:compileJvmTestJava NO-SOURCE
> Task :reroll-adapters:input:ui-compose:processJvmTestResources SKIPPED
> Task :reroll-adapters:input:ui-compose:jvmTestClasses UP-TO-DATE
> Task :reroll-app:desktop:compileTestKotlinJvm UP-TO-DATE
> Task :reroll-app:desktop:compileJvmTestJava NO-SOURCE
> Task :reroll-app:desktop:jvmTestClasses UP-TO-DATE
> Task :reroll-app:desktop:jvmTest UP-TO-DATE
> Task :reroll-app:desktop:createDistributableImpl UP-TO-DATE
> Task :reroll-app:desktop:createDistributable UP-TO-DATE
> Task :reroll-adapters:input:ui-compose:jvmTest UP-TO-DATE
> Task :reroll-adapters:input:ui-compose:finalizeTestRoborazziJvm SKIPPED

BUILD SUCCESSFUL in 8s
100 actionable tasks: 23 executed, 77 up-to-date
Consider enabling configuration cache to speed up this build: https://docs.gradle.org/9.9.4/userguide/configuration_cache_enabling.html
```

## Run 22

Command: `PATH="$HOME/.nvm/versions/node/v26.13.0/bin:$PATH" npm run typecheck && PATH="$HOME/.nvm/versions/node/v26.13.0/bin:$PATH" npm run lint && PATH="$HOME/.nvm/versions/node/v26.13.0/bin:$PATH" npm run format:check && PATH="$HOME/.nvm/versions/node/v26.13.0/bin:$PATH" npm run check-pack:fixtures && cd kotlin && ./gradlew :reroll-app:desktop:checkNotices :reroll-application:usecase:jvmTest :reroll-adapters:output:github-releases:jvmTest :reroll-adapters:output:save-json:jvmTest :reroll-adapters:output:content-yaml:jvmTest :reroll-adapters:input:ui-compose:jvmTest :reroll-app:desktop:jvmTest :reroll-app:desktop:createDistributable`

End of the output:

```
lyResolvedDependenciesChecker
> Task :reroll-application:port:kmpPartiallyResolvedDependenciesChecker
> Task :reroll-application:usecase:kmpPartiallyResolvedDependenciesChecker
> Task :reroll-domain:story:kmpPartiallyResolvedDependenciesChecker
> Task :reroll-fixtures:system-d6:kmpPartiallyResolvedDependenciesChecker
> Task :reroll-adapters:output:content-yaml:kmpPartiallyResolvedDependenciesChecker
> Task :reroll-adapters:output:github-releases:kmpPartiallyResolvedDependenciesChecker
> Task :reroll-domain:run:checkKotlinGradlePluginConfigurationErrors SKIPPED
> Task :reroll-application:port:checkKotlinGradlePluginConfigurationErrors SKIPPED
> Task :reroll-application:usecase:checkKotlinGradlePluginConfigurationErrors SKIPPED
> Task :reroll-adapters:output:save-json:kmpPartiallyResolvedDependenciesChecker
> Task :reroll-fixtures:test-kit:kmpPartiallyResolvedDependenciesChecker
> Task :reroll-adapters:output:save:kmpPartiallyResolvedDependenciesChecker
> Task :reroll-fixtures:test-kit:checkKotlinGradlePluginConfigurationErrors SKIPPED
> Task :reroll-domain:kernel:checkKotlinGradlePluginConfigurationErrors SKIPPED
> Task :reroll-adapters:output:save-json:checkKotlinGradlePluginConfigurationErrors SKIPPED
> Task :reroll-adapters:output:save:checkKotlinGradlePluginConfigurationErrors SKIPPED
> Task :reroll-domain:story:checkKotlinGradlePluginConfigurationErrors SKIPPED
> Task :reroll-fixtures:system-d6:checkKotlinGradlePluginConfigurationErrors SKIPPED
> Task :reroll-adapters:output:github-releases:checkKotlinGradlePluginConfigurationErrors SKIPPED
> Task :reroll-adapters:output:content-yaml:checkKotlinGradlePluginConfigurationErrors SKIPPED
> Task :reroll-adapters:output:save-json:jvmProcessResources NO-SOURCE
> Task :reroll-adapters:output:save-json:processJvmMainResources SKIPPED
> Task :reroll-fixtures:system-d6:jvmProcessResources NO-SOURCE
> Task :reroll-domain:story:jvmProcessResources NO-SOURCE
> Task :reroll-fixtures:system-d6:processJvmMainResources SKIPPED
> Task :reroll-adapters:output:github-releases:jvmProcessResources NO-SOURCE
> Task :reroll-adapters:output:github-releases:processJvmMainResources SKIPPED
> Task :reroll-application:port:jvmProcessResources NO-SOURCE
> Task :reroll-domain:story:processJvmMainResources SKIPPED
> Task :reroll-fixtures:test-kit:jvmProcessResources NO-SOURCE
> Task :reroll-adapters:output:save:jvmProcessResources NO-SOURCE
> Task :reroll-fixtures:test-kit:processJvmMainResources SKIPPED
> Task :reroll-application:usecase:jvmProcessResources NO-SOURCE
> Task :reroll-domain:run:jvmProcessResources NO-SOURCE
> Task :reroll-adapters:output:content-yaml:jvmProcessResources NO-SOURCE
> Task :reroll-application:port:processJvmMainResources SKIPPED
> Task :reroll-adapters:output:content-yaml:processJvmMainResources SKIPPED
> Task :reroll-adapters:output:save:processJvmMainResources SKIPPED
> Task :reroll-application:usecase:processJvmMainResources SKIPPED
> Task :reroll-adapters:output:save-json:jvmTestProcessResources NO-SOURCE
> Task :reroll-app:installed:kmpPartiallyResolvedDependenciesChecker
> Task :reroll-adapters:output:content-yaml:jvmTestProcessResources NO-SOURCE
> Task :reroll-adapters:output:save-json:processJvmTestResources SKIPPED
> Task :reroll-adapters:output:github-releases:jvmTestProcessResources NO-SOURCE
> Task :reroll-adapters:output:content-yaml:processJvmTestResources SKIPPED
> Task :reroll-application:usecase:jvmTestProcessResources NO-SOURCE
> Task :reroll-plugins:dnd:kmpPartiallyResolvedDependenciesChecker
> Task :reroll-domain:run:processJvmMainResources SKIPPED
> Task :reroll-adapters:output:github-releases:processJvmTestResources SKIPPED
> Task :reroll-plugins:dnd:checkKotlinGradlePluginConfigurationErrors SKIPPED
> Task :reroll-adapters:output:dnd-files:kmpPartiallyResolvedDependenciesChecker
> Task :reroll-app:installed:checkKotlinGradlePluginConfigurationErrors SKIPPED
> Task :reroll-application:usecase:processJvmTestResources SKIPPED
> Task :reroll-adapters:output:dnd-files:checkKotlinGradlePluginConfigurationErrors SKIPPED
> Task :reroll-adapters:output:dnd-view:kmpPartiallyResolvedDependenciesChecker
> Task :reroll-adapters:output:dnd-view:checkKotlinGradlePluginConfigurationErrors SKIPPED
> Task :reroll-plugins:dnd:jvmProcessResources NO-SOURCE
> Task :reroll-app:installed:jvmProcessResources NO-SOURCE
> Task :reroll-plugins:dnd:processJvmMainResources SKIPPED
> Task :reroll-app:installed:processJvmMainResources SKIPPED
> Task :reroll-adapters:output:dnd-view:jvmProcessResources NO-SOURCE
> Task :reroll-adapters:output:dnd-files:jvmProcessResources NO-SOURCE
> Task :reroll-adapters:output:dnd-view:processJvmMainResources SKIPPED
> Task :reroll-adapters:output:dnd-files:processJvmMainResources SKIPPED
> Task :third-party:concentus:compileJava UP-TO-DATE
> Task :third-party:concentus:processResources NO-SOURCE
> Task :third-party:concentus:classes UP-TO-DATE
> Task :third-party:concentus:jar UP-TO-DATE
> Task :reroll-domain:kernel:compileKotlinJvm UP-TO-DATE
> Task :reroll-domain:kernel:compileJvmMainJava NO-SOURCE
> Task :reroll-domain:kernel:jvmProcessResources NO-SOURCE
> Task :reroll-domain:kernel:processJvmMainResources SKIPPED
> Task :reroll-domain:kernel:jvmMainClasses UP-TO-DATE
> Task :reroll-domain:kernel:jvmJar UP-TO-DATE
> Task :reroll-fixtures:system-d6:compileKotlinJvm UP-TO-DATE
> Task :reroll-fixtures:system-d6:compileJvmMainJava NO-SOURCE
> Task :reroll-fixtures:system-d6:jvmMainClasses UP-TO-DATE
> Task :reroll-fixtures:system-d6:jvmJar UP-TO-DATE
> Task :reroll-domain:story:compileKotlinJvm UP-TO-DATE
> Task :reroll-adapters:input:ui-compose:checkJvmMainComposeLibrariesCompatibility
> Task :reroll-domain:story:compileJvmMainJava NO-SOURCE
> Task :reroll-domain:story:jvmMainClasses UP-TO-DATE
> Task :reroll-adapters:input:ui-compose:kmpPartiallyResolvedDependenciesChecker
> Task :reroll-adapters:input:ui-compose:checkKotlinGradlePluginConfigurationErrors SKIPPED
> Task :reroll-adapters:input:ui-compose:convertXmlValueResourcesForCommonMain NO-SOURCE
> Task :reroll-domain:story:jvmJar UP-TO-DATE
> Task :reroll-adapters:input:ui-compose:copyNonXmlValueResourcesForCommonMain UP-TO-DATE
> Task :reroll-adapters:input:ui-compose:prepareComposeResourcesTaskForCommonMain UP-TO-DATE
> Task :reroll-adapters:input:ui-compose:generateResourceAccessorsForCommonMain UP-TO-DATE
> Task :reroll-adapters:input:ui-compose:convertXmlValueResourcesForJvmMain NO-SOURCE
> Task :reroll-adapters:input:ui-compose:copyNonXmlValueResourcesForJvmMain NO-SOURCE
> Task :reroll-adapters:input:ui-compose:prepareComposeResourcesTaskForJvmMain NO-SOURCE
> Task :reroll-adapters:input:ui-compose:generateResourceAccessorsForJvmMain NO-SOURCE
> Task :reroll-adapters:input:ui-compose:generateActualResourceCollectorsForJvmMain UP-TO-DATE
> Task :reroll-adapters:input:ui-compose:generateComposeResClass UP-TO-DATE
> Task :reroll-domain:run:compileKotlinJvm UP-TO-DATE
> Task :reroll-adapters:input:ui-compose:generateExpectResourceCollectorsForCommonMain UP-TO-DATE
> Task :reroll-domain:run:compileJvmMainJava NO-SOURCE
> Task :reroll-domain:run:jvmMainClasses UP-TO-DATE
> Task :reroll-domain:run:jvmJar UP-TO-DATE
> Task :reroll-plugins:dnd:compileKotlinJvm UP-TO-DATE
> Task :reroll-plugins:dnd:compileJvmMainJava NO-SOURCE
> Task :reroll-plugins:dnd:jvmMainClasses UP-TO-DATE
> Task :reroll-adapters:input:ui-compose:checkJvmTestComposeLibrariesCompatibility
> Task :reroll-adapters:input:ui-compose:convertXmlValueResourcesForCommonTest NO-SOURCE
> Task :reroll-adapters:input:ui-compose:copyNonXmlValueResourcesForCommonTest NO-SOURCE
> Task :reroll-plugins:dnd:jvmJar UP-TO-DATE
> Task :reroll-adapters:input:ui-compose:prepareComposeResourcesTaskForCommonTest NO-SOURCE
> Task :reroll-adapters:input:ui-compose:generateResourceAccessorsForCommonTest NO-SOURCE
> Task :reroll-adapters:input:ui-compose:convertXmlValueResourcesForJvmTest NO-SOURCE
> Task :reroll-adapters:input:ui-compose:copyNonXmlValueResourcesForJvmTest NO-SOURCE
> Task :reroll-adapters:input:ui-compose:prepareComposeResourcesTaskForJvmTest NO-SOURCE
> Task :reroll-adapters:input:ui-compose:generateResourceAccessorsForJvmTest NO-SOURCE
> Task :reroll-adapters:input:ui-compose:assembleJvmMainResources UP-TO-DATE
> Task :reroll-adapters:input:ui-compose:jvmProcessResources UP-TO-DATE
> Task :reroll-adapters:input:ui-compose:processJvmMainResources SKIPPED
> Task :reroll-application:port:compileKotlinJvm UP-TO-DATE
> Task :reroll-adapters:input:ui-compose:assembleJvmTestResources UP-TO-DATE
> Task :reroll-application:port:compileJvmMainJava NO-SOURCE
> Task :reroll-application:port:jvmMainClasses UP-TO-DATE
> Task :reroll-application:port:jvmJar UP-TO-DATE
> Task :reroll-adapters:input:ui-compose:jvmTestProcessResources UP-TO-DATE
> Task :reroll-app:desktop:checkNotices
> Task :reroll-app:desktop:checkJvmMainComposeLibrariesCompatibility
> Task :reroll-app:desktop:kmpPartiallyResolvedDependenciesChecker
> Task :reroll-app:desktop:checkKotlinGradlePluginConfigurationErrors SKIPPED
> Task :reroll-app:desktop:convertXmlValueResourcesForCommonMain NO-SOURCE
> Task :reroll-app:desktop:copyNonXmlValueResourcesForCommonMain NO-SOURCE
> Task :reroll-adapters:output:github-releases:compileKotlinJvm UP-TO-DATE
> Task :reroll-fixtures:test-kit:compileKotlinJvm UP-TO-DATE
> Task :reroll-app:desktop:prepareComposeResourcesTaskForCommonMain NO-SOURCE
> Task :reroll-app:desktop:generateResourceAccessorsForCommonMain SKIPPED
> Task :reroll-app:desktop:convertXmlValueResourcesForJvmMain NO-SOURCE
> Task :reroll-adapters:output:github-releases:compileJvmMainJava NO-SOURCE
> Task :reroll-app:desktop:copyNonXmlValueResourcesForJvmMain NO-SOURCE
> Task :reroll-adapters:output:github-releases:jvmMainClasses UP-TO-DATE
> Task :reroll-app:desktop:prepareComposeResourcesTaskForJvmMain NO-SOURCE
> Task :reroll-fixtures:test-kit:compileJvmMainJava NO-SOURCE
> Task :reroll-app:desktop:generateResourceAccessorsForJvmMain SKIPPED
> Task :reroll-app:desktop:generateActualResourceCollectorsForJvmMain SKIPPED
> Task :reroll-app:desktop:generateComposeResClass SKIPPED
> Task :reroll-app:desktop:generateExpectResourceCollectorsForCommonMain SKIPPED
> Task :reroll-fixtures:test-kit:jvmMainClasses UP-TO-DATE
> Task :reroll-adapters:output:github-releases:jvmJar UP-TO-DATE
> Task :reroll-fixtures:test-kit:jvmJar UP-TO-DATE
> Task :reroll-application:usecase:compileKotlinJvm UP-TO-DATE
> Task :reroll-application:usecase:compileJvmMainJava NO-SOURCE
> Task :reroll-application:usecase:jvmMainClasses UP-TO-DATE
> Task :reroll-application:usecase:jvmJar UP-TO-DATE
> Task :reroll-app:desktop:checkJvmTestComposeLibrariesCompatibility
> Task :reroll-app:desktop:convertXmlValueResourcesForCommonTest NO-SOURCE
> Task :reroll-app:desktop:copyNonXmlValueResourcesForCommonTest NO-SOURCE
> Task :reroll-app:desktop:prepareComposeResourcesTaskForCommonTest NO-SOURCE
> Task :reroll-app:desktop:generateResourceAccessorsForCommonTest SKIPPED
> Task :reroll-app:desktop:convertXmlValueResourcesForJvmTest NO-SOURCE
> Task :reroll-app:desktop:copyNonXmlValueResourcesForJvmTest NO-SOURCE
> Task :reroll-app:desktop:prepareComposeResourcesTaskForJvmTest NO-SOURCE
> Task :reroll-app:desktop:generateResourceAccessorsForJvmTest SKIPPED
> Task :reroll-adapters:output:save:compileKotlinJvm UP-TO-DATE
> Task :reroll-adapters:output:save:compileJvmMainJava NO-SOURCE
> Task :reroll-adapters:output:save:jvmMainClasses UP-TO-DATE
> Task :reroll-adapters:output:save:jvmJar UP-TO-DATE
> Task :reroll-adapters:output:dnd-view:compileKotlinJvm UP-TO-DATE
> Task :reroll-adapters:output:dnd-view:compileJvmMainJava NO-SOURCE
> Task :reroll-adapters:output:dnd-view:jvmMainClasses UP-TO-DATE
> Task :reroll-adapters:output:dnd-view:jvmJar UP-TO-DATE
> Task :reroll-adapters:output:github-releases:compileTestKotlinJvm UP-TO-DATE
> Task :reroll-adapters:output:github-releases:compileJvmTestJava NO-SOURCE
> Task :reroll-adapters:output:github-releases:jvmTestClasses UP-TO-DATE
> Task :reroll-app:desktop:assembleJvmMainResources UP-TO-DATE
> Task :reroll-app:desktop:jvmProcessResources UP-TO-DATE
> Task :reroll-app:desktop:processJvmMainResources SKIPPED
> Task :reroll-app:desktop:assembleJvmTestResources UP-TO-DATE
> Task :reroll-adapters:output:github-releases:jvmTest UP-TO-DATE
> Task :reroll-adapters:output:save-json:compileKotlinJvm UP-TO-DATE
> Task :reroll-adapters:output:save-json:compileJvmMainJava NO-SOURCE
> Task :reroll-adapters:output:save-json:jvmMainClasses UP-TO-DATE
> Task :reroll-adapters:output:save-json:jvmJar UP-TO-DATE
> Task :reroll-adapters:output:content-yaml:compileKotlinJvm UP-TO-DATE
> Task :reroll-adapters:output:content-yaml:compileJvmMainJava NO-SOURCE
> Task :reroll-adapters:output:content-yaml:jvmMainClasses UP-TO-DATE
> Task :reroll-adapters:output:content-yaml:jvmJar UP-TO-DATE
> Task :reroll-app:desktop:jvmTestProcessResources UP-TO-DATE
> Task :reroll-app:desktop:processJvmTestResources SKIPPED
> Task :reroll-application:usecase:compileTestKotlinJvm UP-TO-DATE
> Task :reroll-application:usecase:compileJvmTestJava NO-SOURCE
> Task :reroll-application:usecase:jvmTestClasses UP-TO-DATE
> Task :reroll-adapters:output:save-json:compileTestKotlinJvm UP-TO-DATE
> Task :reroll-adapters:output:save-json:compileJvmTestJava NO-SOURCE
> Task :reroll-adapters:output:save-json:jvmTestClasses UP-TO-DATE
> Task :reroll-app:desktop:packs UP-TO-DATE
> Task :reroll-adapters:output:save-json:jvmTest UP-TO-DATE
> Task :reroll-application:usecase:jvmTest UP-TO-DATE
> Task :reroll-adapters:output:content-yaml:compileTestKotlinJvm UP-TO-DATE
> Task :reroll-adapters:output:content-yaml:compileJvmTestJava NO-SOURCE
> Task :reroll-adapters:output:content-yaml:jvmTestClasses UP-TO-DATE
> Task :reroll-adapters:input:ui-compose:compileKotlinJvm UP-TO-DATE
> Task :reroll-adapters:input:ui-compose:compileJvmMainJava NO-SOURCE
> Task :reroll-app:desktop:checkRuntime UP-TO-DATE
> Task :reroll-adapters:input:ui-compose:jvmMainClasses UP-TO-DATE
> Task :reroll-adapters:input:ui-compose:jvmJar UP-TO-DATE
> Task :reroll-adapters:output:dnd-files:compileKotlinJvm UP-TO-DATE
> Task :reroll-adapters:output:dnd-files:compileJvmMainJava NO-SOURCE
> Task :reroll-adapters:output:dnd-files:jvmMainClasses UP-TO-DATE
> Task :reroll-adapters:output:dnd-files:jvmJar UP-TO-DATE
> Task :reroll-app:desktop:createRuntimeImage UP-TO-DATE
> Task :reroll-app:desktop:prepareAppResources UP-TO-DATE
> Task :reroll-app:desktop:unpackDefaultComposeDesktopJvmApplicationResources UP-TO-DATE
> Task :reroll-adapters:output:content-yaml:jvmTest UP-TO-DATE
> Task :reroll-app:installed:compileKotlinJvm UP-TO-DATE
> Task :reroll-app:installed:compileJvmMainJava NO-SOURCE
> Task :reroll-app:installed:jvmMainClasses UP-TO-DATE
> Task :reroll-app:installed:jvmJar UP-TO-DATE
> Task :reroll-app:desktop:compileKotlinJvm UP-TO-DATE
> Task :reroll-app:desktop:compileJvmMainJava NO-SOURCE
> Task :reroll-app:desktop:jvmMainClasses UP-TO-DATE
> Task :reroll-app:desktop:jvmJar UP-TO-DATE
> Task :reroll-adapters:input:ui-compose:compileTestKotlinJvm UP-TO-DATE
> Task :reroll-adapters:input:ui-compose:compileJvmTestJava NO-SOURCE
> Task :reroll-adapters:input:ui-compose:processJvmTestResources SKIPPED
> Task :reroll-adapters:input:ui-compose:jvmTestClasses UP-TO-DATE
> Task :reroll-app:desktop:compileTestKotlinJvm UP-TO-DATE
> Task :reroll-app:desktop:compileJvmTestJava NO-SOURCE
> Task :reroll-app:desktop:jvmTestClasses UP-TO-DATE
> Task :reroll-app:desktop:jvmTest UP-TO-DATE
> Task :reroll-app:desktop:createDistributableImpl UP-TO-DATE
> Task :reroll-app:desktop:createDistributable UP-TO-DATE
> Task :reroll-adapters:input:ui-compose:jvmTest UP-TO-DATE
> Task :reroll-adapters:input:ui-compose:finalizeTestRoborazziJvm SKIPPED

BUILD SUCCESSFUL in 10s
100 actionable tasks: 23 executed, 77 up-to-date
Consider enabling configuration cache to speed up this build: https://docs.gradle.org/9.9.4/userguide/configuration_cache_enabling.html
```

## Run 23

Command: `PATH="$HOME/.nvm/versions/node/v26.13.0/bin:$PATH" npm run typecheck && PATH="$HOME/.nvm/versions/node/v26.13.0/bin:$PATH" npm run lint && PATH="$HOME/.nvm/versions/node/v26.13.0/bin:$PATH" npm run format:check && PATH="$HOME/.nvm/versions/node/v26.13.0/bin:$PATH" npm run check-pack:fixtures && cd kotlin && ./gradlew :reroll-app:desktop:checkNotices :reroll-application:usecase:jvmTest :reroll-adapters:output:github-releases:jvmTest :reroll-adapters:output:save-json:jvmTest :reroll-adapters:output:content-yaml:jvmTest :reroll-adapters:input:ui-compose:jvmTest :reroll-app:desktop:jvmTest :reroll-app:desktop:createDistributable`

End of the output:

```
PartiallyResolvedDependenciesChecker
> Task :reroll-adapters:output:save:kmpPartiallyResolvedDependenciesChecker
> Task :reroll-adapters:output:content-yaml:kmpPartiallyResolvedDependenciesChecker
> Task :reroll-domain:kernel:kmpPartiallyResolvedDependenciesChecker
> Task :reroll-domain:run:kmpPartiallyResolvedDependenciesChecker
> Task :reroll-fixtures:test-kit:kmpPartiallyResolvedDependenciesChecker
> Task :reroll-application:usecase:kmpPartiallyResolvedDependenciesChecker
> Task :reroll-adapters:output:github-releases:kmpPartiallyResolvedDependenciesChecker
> Task :reroll-application:port:kmpPartiallyResolvedDependenciesChecker
> Task :reroll-adapters:output:save-json:kmpPartiallyResolvedDependenciesChecker
> Task :reroll-adapters:output:save:checkKotlinGradlePluginConfigurationErrors SKIPPED
> Task :reroll-domain:story:checkKotlinGradlePluginConfigurationErrors SKIPPED
> Task :reroll-fixtures:system-d6:checkKotlinGradlePluginConfigurationErrors SKIPPED
> Task :reroll-domain:run:checkKotlinGradlePluginConfigurationErrors SKIPPED
> Task :reroll-fixtures:test-kit:checkKotlinGradlePluginConfigurationErrors SKIPPED
> Task :reroll-application:usecase:checkKotlinGradlePluginConfigurationErrors SKIPPED
> Task :reroll-adapters:output:content-yaml:checkKotlinGradlePluginConfigurationErrors SKIPPED
> Task :reroll-adapters:output:github-releases:checkKotlinGradlePluginConfigurationErrors SKIPPED
> Task :reroll-application:port:checkKotlinGradlePluginConfigurationErrors SKIPPED
> Task :reroll-adapters:output:save-json:checkKotlinGradlePluginConfigurationErrors SKIPPED
> Task :reroll-domain:kernel:checkKotlinGradlePluginConfigurationErrors SKIPPED
> Task :reroll-adapters:output:content-yaml:jvmProcessResources NO-SOURCE
> Task :reroll-application:port:jvmProcessResources NO-SOURCE
> Task :reroll-domain:story:jvmProcessResources NO-SOURCE
> Task :reroll-domain:run:jvmProcessResources NO-SOURCE
> Task :reroll-adapters:output:github-releases:jvmProcessResources NO-SOURCE
> Task :reroll-adapters:output:content-yaml:processJvmMainResources SKIPPED
> Task :reroll-fixtures:system-d6:jvmProcessResources NO-SOURCE
> Task :reroll-adapters:output:save:jvmProcessResources NO-SOURCE
> Task :reroll-adapters:output:save-json:jvmProcessResources NO-SOURCE
> Task :reroll-fixtures:test-kit:jvmProcessResources NO-SOURCE
> Task :reroll-application:usecase:jvmProcessResources NO-SOURCE
> Task :reroll-application:port:processJvmMainResources SKIPPED
> Task :reroll-domain:story:processJvmMainResources SKIPPED
> Task :reroll-domain:run:processJvmMainResources SKIPPED
> Task :reroll-adapters:output:github-releases:processJvmMainResources SKIPPED
> Task :reroll-adapters:output:save-json:processJvmMainResources SKIPPED
> Task :reroll-adapters:output:save:processJvmMainResources SKIPPED
> Task :reroll-fixtures:system-d6:processJvmMainResources SKIPPED
> Task :reroll-fixtures:test-kit:processJvmMainResources SKIPPED
> Task :reroll-application:usecase:processJvmMainResources SKIPPED
> Task :reroll-adapters:output:content-yaml:jvmTestProcessResources NO-SOURCE
> Task :reroll-adapters:output:content-yaml:processJvmTestResources SKIPPED
> Task :reroll-app:installed:kmpPartiallyResolvedDependenciesChecker
> Task :reroll-plugins:dnd:kmpPartiallyResolvedDependenciesChecker
> Task :reroll-adapters:output:dnd-files:kmpPartiallyResolvedDependenciesChecker
> Task :reroll-plugins:dnd:checkKotlinGradlePluginConfigurationErrors SKIPPED
> Task :reroll-app:installed:checkKotlinGradlePluginConfigurationErrors SKIPPED
> Task :reroll-adapters:output:github-releases:jvmTestProcessResources NO-SOURCE
> Task :reroll-adapters:output:dnd-view:kmpPartiallyResolvedDependenciesChecker
> Task :reroll-adapters:output:dnd-view:checkKotlinGradlePluginConfigurationErrors SKIPPED
> Task :reroll-adapters:output:github-releases:processJvmTestResources SKIPPED
> Task :reroll-application:usecase:jvmTestProcessResources NO-SOURCE
> Task :reroll-adapters:output:dnd-files:checkKotlinGradlePluginConfigurationErrors SKIPPED
> Task :reroll-application:usecase:processJvmTestResources SKIPPED
> Task :reroll-plugins:dnd:jvmProcessResources NO-SOURCE
> Task :reroll-adapters:output:dnd-files:jvmProcessResources NO-SOURCE
> Task :reroll-plugins:dnd:processJvmMainResources SKIPPED
> Task :reroll-adapters:output:dnd-view:jvmProcessResources NO-SOURCE
> Task :reroll-app:installed:jvmProcessResources NO-SOURCE
> Task :reroll-adapters:output:dnd-files:processJvmMainResources SKIPPED
> Task :reroll-app:installed:processJvmMainResources SKIPPED
> Task :reroll-adapters:output:dnd-view:processJvmMainResources SKIPPED
> Task :reroll-adapters:output:save-json:jvmTestProcessResources NO-SOURCE
> Task :reroll-adapters:output:save-json:processJvmTestResources SKIPPED
> Task :third-party:concentus:compileJava UP-TO-DATE
> Task :third-party:concentus:processResources NO-SOURCE
> Task :third-party:concentus:classes UP-TO-DATE
> Task :third-party:concentus:jar UP-TO-DATE
> Task :reroll-domain:kernel:compileKotlinJvm UP-TO-DATE
> Task :reroll-domain:kernel:compileJvmMainJava NO-SOURCE
> Task :reroll-domain:kernel:jvmProcessResources NO-SOURCE
> Task :reroll-domain:kernel:processJvmMainResources SKIPPED
> Task :reroll-domain:kernel:jvmMainClasses UP-TO-DATE
> Task :reroll-domain:kernel:jvmJar UP-TO-DATE
> Task :reroll-adapters:input:ui-compose:checkJvmMainComposeLibrariesCompatibility
> Task :reroll-adapters:input:ui-compose:kmpPartiallyResolvedDependenciesChecker
> Task :reroll-adapters:input:ui-compose:checkKotlinGradlePluginConfigurationErrors SKIPPED
> Task :reroll-adapters:input:ui-compose:convertXmlValueResourcesForCommonMain NO-SOURCE
> Task :reroll-adapters:input:ui-compose:copyNonXmlValueResourcesForCommonMain UP-TO-DATE
> Task :reroll-fixtures:system-d6:compileKotlinJvm UP-TO-DATE
> Task :reroll-adapters:input:ui-compose:prepareComposeResourcesTaskForCommonMain UP-TO-DATE
> Task :reroll-adapters:input:ui-compose:generateResourceAccessorsForCommonMain UP-TO-DATE
> Task :reroll-fixtures:system-d6:compileJvmMainJava NO-SOURCE
> Task :reroll-fixtures:system-d6:jvmMainClasses UP-TO-DATE
> Task :reroll-adapters:input:ui-compose:convertXmlValueResourcesForJvmMain NO-SOURCE
> Task :reroll-adapters:input:ui-compose:copyNonXmlValueResourcesForJvmMain NO-SOURCE
> Task :reroll-adapters:input:ui-compose:prepareComposeResourcesTaskForJvmMain NO-SOURCE
> Task :reroll-fixtures:system-d6:jvmJar UP-TO-DATE
> Task :reroll-adapters:input:ui-compose:generateResourceAccessorsForJvmMain NO-SOURCE
> Task :reroll-adapters:input:ui-compose:generateActualResourceCollectorsForJvmMain UP-TO-DATE
> Task :reroll-adapters:input:ui-compose:generateComposeResClass UP-TO-DATE
> Task :reroll-adapters:input:ui-compose:generateExpectResourceCollectorsForCommonMain UP-TO-DATE
> Task :reroll-domain:story:compileKotlinJvm UP-TO-DATE
> Task :reroll-domain:story:compileJvmMainJava NO-SOURCE
> Task :reroll-domain:story:jvmMainClasses UP-TO-DATE
> Task :reroll-domain:story:jvmJar UP-TO-DATE
> Task :reroll-adapters:input:ui-compose:checkJvmTestComposeLibrariesCompatibility
> Task :reroll-adapters:input:ui-compose:convertXmlValueResourcesForCommonTest NO-SOURCE
> Task :reroll-adapters:input:ui-compose:copyNonXmlValueResourcesForCommonTest NO-SOURCE
> Task :reroll-adapters:input:ui-compose:prepareComposeResourcesTaskForCommonTest NO-SOURCE
> Task :reroll-adapters:input:ui-compose:generateResourceAccessorsForCommonTest NO-SOURCE
> Task :reroll-adapters:input:ui-compose:convertXmlValueResourcesForJvmTest NO-SOURCE
> Task :reroll-adapters:input:ui-compose:copyNonXmlValueResourcesForJvmTest NO-SOURCE
> Task :reroll-adapters:input:ui-compose:prepareComposeResourcesTaskForJvmTest NO-SOURCE
> Task :reroll-adapters:input:ui-compose:generateResourceAccessorsForJvmTest NO-SOURCE
> Task :reroll-app:desktop:checkNotices
> Task :reroll-app:desktop:checkJvmMainComposeLibrariesCompatibility
> Task :reroll-app:desktop:kmpPartiallyResolvedDependenciesChecker
> Task :reroll-domain:run:compileKotlinJvm UP-TO-DATE
> Task :reroll-app:desktop:checkKotlinGradlePluginConfigurationErrors SKIPPED
> Task :reroll-app:desktop:convertXmlValueResourcesForCommonMain NO-SOURCE
> Task :reroll-domain:run:compileJvmMainJava NO-SOURCE
> Task :reroll-domain:run:jvmMainClasses UP-TO-DATE
> Task :reroll-app:desktop:copyNonXmlValueResourcesForCommonMain NO-SOURCE
> Task :reroll-app:desktop:prepareComposeResourcesTaskForCommonMain NO-SOURCE
> Task :reroll-app:desktop:generateResourceAccessorsForCommonMain SKIPPED
> Task :reroll-app:desktop:convertXmlValueResourcesForJvmMain NO-SOURCE
> Task :reroll-domain:run:jvmJar UP-TO-DATE
> Task :reroll-app:desktop:copyNonXmlValueResourcesForJvmMain NO-SOURCE
> Task :reroll-adapters:input:ui-compose:assembleJvmMainResources UP-TO-DATE
> Task :reroll-app:desktop:prepareComposeResourcesTaskForJvmMain NO-SOURCE
> Task :reroll-app:desktop:generateResourceAccessorsForJvmMain SKIPPED
> Task :reroll-app:desktop:generateActualResourceCollectorsForJvmMain SKIPPED
> Task :reroll-app:desktop:generateComposeResClass SKIPPED
> Task :reroll-app:desktop:generateExpectResourceCollectorsForCommonMain SKIPPED
> Task :reroll-adapters:input:ui-compose:jvmProcessResources UP-TO-DATE
> Task :reroll-adapters:input:ui-compose:processJvmMainResources SKIPPED
> Task :reroll-app:desktop:checkJvmTestComposeLibrariesCompatibility
> Task :reroll-app:desktop:convertXmlValueResourcesForCommonTest NO-SOURCE
> Task :reroll-app:desktop:copyNonXmlValueResourcesForCommonTest NO-SOURCE
> Task :reroll-adapters:input:ui-compose:assembleJvmTestResources UP-TO-DATE
> Task :reroll-app:desktop:prepareComposeResourcesTaskForCommonTest NO-SOURCE
> Task :reroll-app:desktop:generateResourceAccessorsForCommonTest SKIPPED
> Task :reroll-app:desktop:convertXmlValueResourcesForJvmTest NO-SOURCE
> Task :reroll-app:desktop:copyNonXmlValueResourcesForJvmTest NO-SOURCE
> Task :reroll-app:desktop:prepareComposeResourcesTaskForJvmTest NO-SOURCE
> Task :reroll-app:desktop:generateResourceAccessorsForJvmTest SKIPPED
> Task :reroll-app:desktop:assembleJvmMainResources UP-TO-DATE
> Task :reroll-app:desktop:jvmProcessResources UP-TO-DATE
> Task :reroll-app:desktop:processJvmMainResources SKIPPED
> Task :reroll-app:desktop:assembleJvmTestResources UP-TO-DATE
> Task :reroll-app:desktop:jvmTestProcessResources UP-TO-DATE
> Task :reroll-app:desktop:processJvmTestResources SKIPPED
> Task :reroll-adapters:input:ui-compose:jvmTestProcessResources UP-TO-DATE
> Task :reroll-adapters:input:ui-compose:processJvmTestResources SKIPPED
> Task :reroll-application:port:compileKotlinJvm UP-TO-DATE
> Task :reroll-application:port:compileJvmMainJava NO-SOURCE
> Task :reroll-application:port:jvmMainClasses UP-TO-DATE
> Task :reroll-application:port:jvmJar UP-TO-DATE
> Task :reroll-plugins:dnd:compileKotlinJvm UP-TO-DATE
> Task :reroll-plugins:dnd:compileJvmMainJava NO-SOURCE
> Task :reroll-plugins:dnd:jvmMainClasses UP-TO-DATE
> Task :reroll-adapters:output:github-releases:compileKotlinJvm UP-TO-DATE
> Task :reroll-plugins:dnd:jvmJar UP-TO-DATE
> Task :reroll-adapters:output:github-releases:compileJvmMainJava NO-SOURCE
> Task :reroll-adapters:output:github-releases:jvmMainClasses UP-TO-DATE
> Task :reroll-adapters:output:github-releases:jvmJar UP-TO-DATE
> Task :reroll-adapters:output:save:compileKotlinJvm UP-TO-DATE
> Task :reroll-app:desktop:packs UP-TO-DATE
> Task :reroll-adapters:output:save:compileJvmMainJava NO-SOURCE
> Task :reroll-adapters:output:save:jvmMainClasses UP-TO-DATE
> Task :reroll-fixtures:test-kit:compileKotlinJvm UP-TO-DATE
> Task :reroll-adapters:output:save:jvmJar UP-TO-DATE
> Task :reroll-fixtures:test-kit:compileJvmMainJava NO-SOURCE
> Task :reroll-fixtures:test-kit:jvmMainClasses UP-TO-DATE
> Task :reroll-fixtures:test-kit:jvmJar UP-TO-DATE
> Task :reroll-application:usecase:compileKotlinJvm UP-TO-DATE
> Task :reroll-application:usecase:compileJvmMainJava NO-SOURCE
> Task :reroll-application:usecase:jvmMainClasses UP-TO-DATE
> Task :reroll-adapters:output:github-releases:compileTestKotlinJvm UP-TO-DATE
> Task :reroll-application:usecase:jvmJar UP-TO-DATE
> Task :reroll-adapters:output:github-releases:compileJvmTestJava NO-SOURCE
> Task :reroll-adapters:output:github-releases:jvmTestClasses UP-TO-DATE
> Task :reroll-adapters:output:github-releases:jvmTest UP-TO-DATE
> Task :reroll-adapters:output:save-json:compileKotlinJvm UP-TO-DATE
> Task :reroll-adapters:output:save-json:compileJvmMainJava NO-SOURCE
> Task :reroll-adapters:output:save-json:jvmMainClasses UP-TO-DATE
> Task :reroll-adapters:output:save-json:jvmJar UP-TO-DATE
> Task :reroll-adapters:output:dnd-view:compileKotlinJvm UP-TO-DATE
> Task :reroll-adapters:output:dnd-view:compileJvmMainJava NO-SOURCE
> Task :reroll-adapters:output:dnd-view:jvmMainClasses UP-TO-DATE
> Task :reroll-adapters:output:dnd-view:jvmJar UP-TO-DATE
> Task :reroll-adapters:output:save-json:compileTestKotlinJvm UP-TO-DATE
> Task :reroll-adapters:output:save-json:compileJvmTestJava NO-SOURCE
> Task :reroll-adapters:output:save-json:jvmTestClasses UP-TO-DATE
> Task :reroll-app:desktop:checkRuntime UP-TO-DATE
> Task :reroll-application:usecase:compileTestKotlinJvm UP-TO-DATE
> Task :reroll-application:usecase:compileJvmTestJava NO-SOURCE
> Task :reroll-application:usecase:jvmTestClasses UP-TO-DATE
> Task :reroll-adapters:output:save-json:jvmTest UP-TO-DATE
> Task :reroll-app:desktop:createRuntimeImage UP-TO-DATE
> Task :reroll-adapters:output:content-yaml:compileKotlinJvm UP-TO-DATE
> Task :reroll-adapters:output:content-yaml:compileJvmMainJava NO-SOURCE
> Task :reroll-adapters:output:content-yaml:jvmMainClasses UP-TO-DATE
> Task :reroll-adapters:output:content-yaml:jvmJar UP-TO-DATE
> Task :reroll-app:desktop:prepareAppResources UP-TO-DATE
> Task :reroll-app:desktop:unpackDefaultComposeDesktopJvmApplicationResources UP-TO-DATE
> Task :reroll-application:usecase:jvmTest UP-TO-DATE
> Task :reroll-adapters:output:content-yaml:compileTestKotlinJvm UP-TO-DATE
> Task :reroll-adapters:output:content-yaml:compileJvmTestJava NO-SOURCE
> Task :reroll-adapters:output:content-yaml:jvmTestClasses UP-TO-DATE
> Task :reroll-adapters:input:ui-compose:compileKotlinJvm UP-TO-DATE
> Task :reroll-adapters:input:ui-compose:compileJvmMainJava NO-SOURCE
> Task :reroll-adapters:input:ui-compose:jvmMainClasses UP-TO-DATE
> Task :reroll-adapters:input:ui-compose:jvmJar UP-TO-DATE
> Task :reroll-adapters:output:dnd-files:compileKotlinJvm UP-TO-DATE
> Task :reroll-adapters:output:dnd-files:compileJvmMainJava NO-SOURCE
> Task :reroll-adapters:output:dnd-files:jvmMainClasses UP-TO-DATE
> Task :reroll-adapters:output:dnd-files:jvmJar UP-TO-DATE
> Task :reroll-adapters:output:content-yaml:jvmTest UP-TO-DATE
> Task :reroll-app:installed:compileKotlinJvm UP-TO-DATE
> Task :reroll-app:installed:compileJvmMainJava NO-SOURCE
> Task :reroll-app:installed:jvmMainClasses UP-TO-DATE
> Task :reroll-app:installed:jvmJar UP-TO-DATE
> Task :reroll-app:desktop:compileKotlinJvm UP-TO-DATE
> Task :reroll-app:desktop:compileJvmMainJava NO-SOURCE
> Task :reroll-app:desktop:jvmMainClasses UP-TO-DATE
> Task :reroll-app:desktop:jvmJar UP-TO-DATE
> Task :reroll-app:desktop:compileTestKotlinJvm UP-TO-DATE
> Task :reroll-adapters:input:ui-compose:compileTestKotlinJvm UP-TO-DATE
> Task :reroll-app:desktop:compileJvmTestJava NO-SOURCE
> Task :reroll-app:desktop:jvmTestClasses UP-TO-DATE
> Task :reroll-adapters:input:ui-compose:compileJvmTestJava NO-SOURCE
> Task :reroll-adapters:input:ui-compose:jvmTestClasses UP-TO-DATE
> Task :reroll-app:desktop:jvmTest UP-TO-DATE
> Task :reroll-app:desktop:createDistributableImpl UP-TO-DATE
> Task :reroll-app:desktop:createDistributable UP-TO-DATE
> Task :reroll-adapters:input:ui-compose:jvmTest UP-TO-DATE
> Task :reroll-adapters:input:ui-compose:finalizeTestRoborazziJvm SKIPPED

BUILD SUCCESSFUL in 11s
100 actionable tasks: 23 executed, 77 up-to-date
Consider enabling configuration cache to speed up this build: https://docs.gradle.org/9.9.4/userguide/configuration_cache_enabling.html
```

## Run 24

Command: `PATH="$HOME/.nvm/versions/node/v26.13.0/bin:$PATH" npm run typecheck && PATH="$HOME/.nvm/versions/node/v26.13.0/bin:$PATH" npm run lint && PATH="$HOME/.nvm/versions/node/v26.13.0/bin:$PATH" npm run format:check && PATH="$HOME/.nvm/versions/node/v26.13.0/bin:$PATH" npm run check-pack:fixtures && cd kotlin && ./gradlew :reroll-app:desktop:checkNotices :reroll-application:usecase:jvmTest :reroll-adapters:output:github-releases:jvmTest :reroll-adapters:output:save-json:jvmTest :reroll-adapters:output:content-yaml:jvmTest :reroll-adapters:input:ui-compose:jvmTest :reroll-app:desktop:jvmTest :reroll-app:desktop:createDistributable`

End of the output:

```
kmpPartiallyResolvedDependenciesChecker
> Task :reroll-fixtures:test-kit:kmpPartiallyResolvedDependenciesChecker
> Task :reroll-domain:run:kmpPartiallyResolvedDependenciesChecker
> Task :reroll-adapters:output:github-releases:kmpPartiallyResolvedDependenciesChecker
> Task :reroll-domain:run:checkKotlinGradlePluginConfigurationErrors SKIPPED
> Task :reroll-domain:story:kmpPartiallyResolvedDependenciesChecker
> Task :reroll-domain:story:checkKotlinGradlePluginConfigurationErrors SKIPPED
> Task :reroll-adapters:output:content-yaml:kmpPartiallyResolvedDependenciesChecker
> Task :reroll-adapters:output:save:checkKotlinGradlePluginConfigurationErrors SKIPPED
> Task :reroll-application:port:kmpPartiallyResolvedDependenciesChecker
> Task :reroll-application:port:checkKotlinGradlePluginConfigurationErrors SKIPPED
> Task :reroll-application:usecase:kmpPartiallyResolvedDependenciesChecker
> Task :reroll-adapters:output:save-json:kmpPartiallyResolvedDependenciesChecker
> Task :reroll-fixtures:test-kit:checkKotlinGradlePluginConfigurationErrors SKIPPED
> Task :reroll-domain:kernel:checkKotlinGradlePluginConfigurationErrors SKIPPED
> Task :reroll-adapters:output:github-releases:checkKotlinGradlePluginConfigurationErrors SKIPPED
> Task :reroll-fixtures:system-d6:kmpPartiallyResolvedDependenciesChecker
> Task :reroll-adapters:output:content-yaml:checkKotlinGradlePluginConfigurationErrors SKIPPED
> Task :reroll-application:usecase:checkKotlinGradlePluginConfigurationErrors SKIPPED
> Task :reroll-adapters:output:save-json:checkKotlinGradlePluginConfigurationErrors SKIPPED
> Task :reroll-fixtures:system-d6:checkKotlinGradlePluginConfigurationErrors SKIPPED
> Task :reroll-domain:story:jvmProcessResources NO-SOURCE
> Task :reroll-domain:story:processJvmMainResources SKIPPED
> Task :reroll-adapters:output:save:jvmProcessResources NO-SOURCE
> Task :reroll-adapters:output:save:processJvmMainResources SKIPPED
> Task :reroll-domain:run:jvmProcessResources NO-SOURCE
> Task :reroll-domain:run:processJvmMainResources SKIPPED
> Task :reroll-fixtures:test-kit:jvmProcessResources NO-SOURCE
> Task :reroll-app:installed:kmpPartiallyResolvedDependenciesChecker
> Task :reroll-app:installed:checkKotlinGradlePluginConfigurationErrors SKIPPED
> Task :reroll-application:usecase:jvmProcessResources NO-SOURCE
> Task :reroll-fixtures:test-kit:processJvmMainResources SKIPPED
> Task :reroll-application:usecase:processJvmMainResources SKIPPED
> Task :reroll-adapters:output:content-yaml:jvmProcessResources NO-SOURCE
> Task :reroll-adapters:output:save-json:jvmProcessResources NO-SOURCE
> Task :reroll-adapters:output:github-releases:jvmProcessResources NO-SOURCE
> Task :reroll-adapters:output:github-releases:processJvmMainResources SKIPPED
> Task :reroll-adapters:output:dnd-files:kmpPartiallyResolvedDependenciesChecker
> Task :reroll-fixtures:system-d6:jvmProcessResources NO-SOURCE
> Task :reroll-plugins:dnd:kmpPartiallyResolvedDependenciesChecker
> Task :reroll-application:port:jvmProcessResources NO-SOURCE
> Task :reroll-adapters:output:dnd-files:checkKotlinGradlePluginConfigurationErrors SKIPPED
> Task :reroll-adapters:output:save-json:processJvmMainResources SKIPPED
> Task :reroll-application:port:processJvmMainResources SKIPPED
> Task :reroll-adapters:output:content-yaml:processJvmMainResources SKIPPED
> Task :reroll-fixtures:system-d6:processJvmMainResources SKIPPED
> Task :reroll-application:usecase:jvmTestProcessResources NO-SOURCE
> Task :reroll-application:usecase:processJvmTestResources SKIPPED
> Task :reroll-plugins:dnd:checkKotlinGradlePluginConfigurationErrors SKIPPED
> Task :reroll-adapters:output:github-releases:jvmTestProcessResources NO-SOURCE
> Task :reroll-adapters:output:content-yaml:jvmTestProcessResources NO-SOURCE
> Task :reroll-adapters:output:dnd-view:kmpPartiallyResolvedDependenciesChecker
> Task :reroll-adapters:output:github-releases:processJvmTestResources SKIPPED
> Task :reroll-adapters:output:dnd-view:checkKotlinGradlePluginConfigurationErrors SKIPPED
> Task :reroll-adapters:output:content-yaml:processJvmTestResources SKIPPED
> Task :reroll-adapters:output:dnd-files:jvmProcessResources NO-SOURCE
> Task :reroll-adapters:output:dnd-files:processJvmMainResources SKIPPED
> Task :reroll-plugins:dnd:jvmProcessResources NO-SOURCE
> Task :reroll-app:installed:jvmProcessResources NO-SOURCE
> Task :reroll-adapters:output:dnd-view:jvmProcessResources NO-SOURCE
> Task :reroll-plugins:dnd:processJvmMainResources SKIPPED
> Task :reroll-adapters:output:dnd-view:processJvmMainResources SKIPPED
> Task :reroll-app:installed:processJvmMainResources SKIPPED
> Task :reroll-adapters:output:save-json:jvmTestProcessResources NO-SOURCE
> Task :reroll-adapters:output:save-json:processJvmTestResources SKIPPED
> Task :third-party:concentus:compileJava UP-TO-DATE
> Task :third-party:concentus:processResources NO-SOURCE
> Task :third-party:concentus:classes UP-TO-DATE
> Task :third-party:concentus:jar UP-TO-DATE
> Task :reroll-domain:kernel:compileKotlinJvm UP-TO-DATE
> Task :reroll-domain:kernel:compileJvmMainJava NO-SOURCE
> Task :reroll-domain:kernel:jvmProcessResources NO-SOURCE
> Task :reroll-domain:kernel:processJvmMainResources SKIPPED
> Task :reroll-domain:kernel:jvmMainClasses UP-TO-DATE
> Task :reroll-domain:kernel:jvmJar UP-TO-DATE
> Task :reroll-adapters:input:ui-compose:checkJvmMainComposeLibrariesCompatibility
> Task :reroll-adapters:input:ui-compose:kmpPartiallyResolvedDependenciesChecker
> Task :reroll-adapters:input:ui-compose:checkKotlinGradlePluginConfigurationErrors SKIPPED
> Task :reroll-adapters:input:ui-compose:convertXmlValueResourcesForCommonMain NO-SOURCE
> Task :reroll-fixtures:system-d6:compileKotlinJvm UP-TO-DATE
> Task :reroll-fixtures:system-d6:compileJvmMainJava NO-SOURCE
> Task :reroll-fixtures:system-d6:jvmMainClasses UP-TO-DATE
> Task :reroll-fixtures:system-d6:jvmJar UP-TO-DATE
> Task :reroll-adapters:input:ui-compose:copyNonXmlValueResourcesForCommonMain UP-TO-DATE
> Task :reroll-adapters:input:ui-compose:prepareComposeResourcesTaskForCommonMain UP-TO-DATE
> Task :reroll-adapters:input:ui-compose:generateResourceAccessorsForCommonMain UP-TO-DATE
> Task :reroll-adapters:input:ui-compose:convertXmlValueResourcesForJvmMain NO-SOURCE
> Task :reroll-adapters:input:ui-compose:copyNonXmlValueResourcesForJvmMain NO-SOURCE
> Task :reroll-domain:story:compileKotlinJvm UP-TO-DATE
> Task :reroll-adapters:input:ui-compose:prepareComposeResourcesTaskForJvmMain NO-SOURCE
> Task :reroll-adapters:input:ui-compose:generateResourceAccessorsForJvmMain NO-SOURCE
> Task :reroll-domain:story:compileJvmMainJava NO-SOURCE
> Task :reroll-domain:story:jvmMainClasses UP-TO-DATE
> Task :reroll-adapters:input:ui-compose:generateActualResourceCollectorsForJvmMain UP-TO-DATE
> Task :reroll-domain:story:jvmJar UP-TO-DATE
> Task :reroll-adapters:input:ui-compose:generateComposeResClass UP-TO-DATE
> Task :reroll-adapters:input:ui-compose:generateExpectResourceCollectorsForCommonMain UP-TO-DATE
> Task :reroll-adapters:input:ui-compose:checkJvmTestComposeLibrariesCompatibility
> Task :reroll-adapters:input:ui-compose:convertXmlValueResourcesForCommonTest NO-SOURCE
> Task :reroll-domain:run:compileKotlinJvm UP-TO-DATE
> Task :reroll-adapters:input:ui-compose:copyNonXmlValueResourcesForCommonTest NO-SOURCE
> Task :reroll-adapters:input:ui-compose:prepareComposeResourcesTaskForCommonTest NO-SOURCE
> Task :reroll-domain:run:compileJvmMainJava NO-SOURCE
> Task :reroll-domain:run:jvmMainClasses UP-TO-DATE
> Task :reroll-adapters:input:ui-compose:generateResourceAccessorsForCommonTest NO-SOURCE
> Task :reroll-adapters:input:ui-compose:convertXmlValueResourcesForJvmTest NO-SOURCE
> Task :reroll-adapters:input:ui-compose:copyNonXmlValueResourcesForJvmTest NO-SOURCE
> Task :reroll-domain:run:jvmJar UP-TO-DATE
> Task :reroll-adapters:input:ui-compose:prepareComposeResourcesTaskForJvmTest NO-SOURCE
> Task :reroll-adapters:input:ui-compose:generateResourceAccessorsForJvmTest NO-SOURCE
> Task :reroll-adapters:input:ui-compose:assembleJvmMainResources UP-TO-DATE
> Task :reroll-app:desktop:checkNotices
> Task :reroll-adapters:input:ui-compose:jvmProcessResources UP-TO-DATE
> Task :reroll-adapters:input:ui-compose:processJvmMainResources SKIPPED
> Task :reroll-adapters:input:ui-compose:assembleJvmTestResources UP-TO-DATE
> Task :reroll-app:desktop:checkJvmMainComposeLibrariesCompatibility
> Task :reroll-app:desktop:kmpPartiallyResolvedDependenciesChecker
> Task :reroll-app:desktop:checkKotlinGradlePluginConfigurationErrors SKIPPED
> Task :reroll-app:desktop:convertXmlValueResourcesForCommonMain NO-SOURCE
> Task :reroll-app:desktop:copyNonXmlValueResourcesForCommonMain NO-SOURCE
> Task :reroll-app:desktop:prepareComposeResourcesTaskForCommonMain NO-SOURCE
> Task :reroll-app:desktop:generateResourceAccessorsForCommonMain SKIPPED
> Task :reroll-app:desktop:convertXmlValueResourcesForJvmMain NO-SOURCE
> Task :reroll-app:desktop:copyNonXmlValueResourcesForJvmMain NO-SOURCE
> Task :reroll-app:desktop:prepareComposeResourcesTaskForJvmMain NO-SOURCE
> Task :reroll-app:desktop:generateResourceAccessorsForJvmMain SKIPPED
> Task :reroll-app:desktop:generateActualResourceCollectorsForJvmMain SKIPPED
> Task :reroll-app:desktop:generateComposeResClass SKIPPED
> Task :reroll-app:desktop:generateExpectResourceCollectorsForCommonMain SKIPPED
> Task :reroll-adapters:input:ui-compose:jvmTestProcessResources UP-TO-DATE
> Task :reroll-adapters:input:ui-compose:processJvmTestResources SKIPPED
> Task :reroll-app:desktop:checkJvmTestComposeLibrariesCompatibility
> Task :reroll-app:desktop:convertXmlValueResourcesForCommonTest NO-SOURCE
> Task :reroll-app:desktop:copyNonXmlValueResourcesForCommonTest NO-SOURCE
> Task :reroll-app:desktop:prepareComposeResourcesTaskForCommonTest NO-SOURCE
> Task :reroll-app:desktop:generateResourceAccessorsForCommonTest SKIPPED
> Task :reroll-app:desktop:convertXmlValueResourcesForJvmTest NO-SOURCE
> Task :reroll-app:desktop:copyNonXmlValueResourcesForJvmTest NO-SOURCE
> Task :reroll-app:desktop:prepareComposeResourcesTaskForJvmTest NO-SOURCE
> Task :reroll-app:desktop:generateResourceAccessorsForJvmTest SKIPPED
> Task :reroll-plugins:dnd:compileKotlinJvm UP-TO-DATE
> Task :reroll-plugins:dnd:compileJvmMainJava NO-SOURCE
> Task :reroll-plugins:dnd:jvmMainClasses UP-TO-DATE
> Task :reroll-app:desktop:assembleJvmMainResources UP-TO-DATE
> Task :reroll-plugins:dnd:jvmJar UP-TO-DATE
> Task :reroll-app:desktop:jvmProcessResources UP-TO-DATE
> Task :reroll-app:desktop:processJvmMainResources SKIPPED
> Task :reroll-app:desktop:assembleJvmTestResources UP-TO-DATE
> Task :reroll-application:port:compileKotlinJvm UP-TO-DATE
> Task :reroll-app:desktop:jvmTestProcessResources UP-TO-DATE
> Task :reroll-app:desktop:processJvmTestResources SKIPPED
> Task :reroll-application:port:compileJvmMainJava NO-SOURCE
> Task :reroll-application:port:jvmMainClasses UP-TO-DATE
> Task :reroll-application:port:jvmJar UP-TO-DATE
> Task :reroll-fixtures:test-kit:compileKotlinJvm UP-TO-DATE
> Task :reroll-app:desktop:packs UP-TO-DATE
> Task :reroll-fixtures:test-kit:compileJvmMainJava NO-SOURCE
> Task :reroll-fixtures:test-kit:jvmMainClasses UP-TO-DATE
> Task :reroll-adapters:output:github-releases:compileKotlinJvm UP-TO-DATE
> Task :reroll-adapters:output:github-releases:compileJvmMainJava NO-SOURCE
> Task :reroll-adapters:output:github-releases:jvmMainClasses UP-TO-DATE
> Task :reroll-application:usecase:compileKotlinJvm UP-TO-DATE
> Task :reroll-fixtures:test-kit:jvmJar UP-TO-DATE
> Task :reroll-adapters:output:github-releases:jvmJar UP-TO-DATE
> Task :reroll-application:usecase:compileJvmMainJava NO-SOURCE
> Task :reroll-application:usecase:jvmMainClasses UP-TO-DATE
> Task :reroll-application:usecase:jvmJar UP-TO-DATE
> Task :reroll-adapters:output:save:compileKotlinJvm UP-TO-DATE
> Task :reroll-adapters:output:dnd-view:compileKotlinJvm UP-TO-DATE
> Task :reroll-adapters:output:dnd-view:compileJvmMainJava NO-SOURCE
> Task :reroll-adapters:output:dnd-view:jvmMainClasses UP-TO-DATE
> Task :reroll-adapters:output:save:compileJvmMainJava NO-SOURCE
> Task :reroll-adapters:output:save:jvmMainClasses UP-TO-DATE
> Task :reroll-adapters:output:dnd-view:jvmJar UP-TO-DATE
> Task :reroll-adapters:output:save:jvmJar UP-TO-DATE
> Task :reroll-adapters:output:save-json:compileKotlinJvm UP-TO-DATE
> Task :reroll-adapters:output:save-json:compileJvmMainJava NO-SOURCE
> Task :reroll-adapters:output:save-json:jvmMainClasses UP-TO-DATE
> Task :reroll-adapters:output:save-json:jvmJar UP-TO-DATE
> Task :reroll-app:desktop:checkRuntime UP-TO-DATE
> Task :reroll-application:usecase:compileTestKotlinJvm UP-TO-DATE
> Task :reroll-application:usecase:compileJvmTestJava NO-SOURCE
> Task :reroll-application:usecase:jvmTestClasses UP-TO-DATE
> Task :reroll-app:desktop:createRuntimeImage UP-TO-DATE
> Task :reroll-adapters:output:content-yaml:compileKotlinJvm UP-TO-DATE
> Task :reroll-adapters:output:content-yaml:compileJvmMainJava NO-SOURCE
> Task :reroll-adapters:output:content-yaml:jvmMainClasses UP-TO-DATE
> Task :reroll-adapters:output:save-json:compileTestKotlinJvm UP-TO-DATE
> Task :reroll-adapters:output:save-json:compileJvmTestJava NO-SOURCE
> Task :reroll-adapters:output:save-json:jvmTestClasses UP-TO-DATE
> Task :reroll-adapters:output:content-yaml:jvmJar UP-TO-DATE
> Task :reroll-application:usecase:jvmTest UP-TO-DATE
> Task :reroll-adapters:output:save-json:jvmTest UP-TO-DATE
> Task :reroll-adapters:output:github-releases:compileTestKotlinJvm UP-TO-DATE
> Task :reroll-adapters:output:github-releases:compileJvmTestJava NO-SOURCE
> Task :reroll-adapters:output:github-releases:jvmTestClasses UP-TO-DATE
> Task :reroll-adapters:output:github-releases:jvmTest UP-TO-DATE
> Task :reroll-app:desktop:prepareAppResources UP-TO-DATE
> Task :reroll-app:desktop:unpackDefaultComposeDesktopJvmApplicationResources UP-TO-DATE
> Task :reroll-adapters:output:content-yaml:compileTestKotlinJvm UP-TO-DATE
> Task :reroll-adapters:output:content-yaml:compileJvmTestJava NO-SOURCE
> Task :reroll-adapters:output:content-yaml:jvmTestClasses UP-TO-DATE
> Task :reroll-adapters:input:ui-compose:compileKotlinJvm UP-TO-DATE
> Task :reroll-adapters:input:ui-compose:compileJvmMainJava NO-SOURCE
> Task :reroll-adapters:input:ui-compose:jvmMainClasses UP-TO-DATE
> Task :reroll-adapters:output:dnd-files:compileKotlinJvm UP-TO-DATE
> Task :reroll-adapters:output:dnd-files:compileJvmMainJava NO-SOURCE
> Task :reroll-adapters:output:dnd-files:jvmMainClasses UP-TO-DATE
> Task :reroll-adapters:output:dnd-files:jvmJar UP-TO-DATE
> Task :reroll-adapters:input:ui-compose:jvmJar UP-TO-DATE
> Task :reroll-adapters:output:content-yaml:jvmTest UP-TO-DATE
> Task :reroll-app:installed:compileKotlinJvm UP-TO-DATE
> Task :reroll-app:installed:compileJvmMainJava NO-SOURCE
> Task :reroll-app:installed:jvmMainClasses UP-TO-DATE
> Task :reroll-app:installed:jvmJar UP-TO-DATE
> Task :reroll-app:desktop:compileKotlinJvm UP-TO-DATE
> Task :reroll-app:desktop:compileJvmMainJava NO-SOURCE
> Task :reroll-app:desktop:jvmMainClasses UP-TO-DATE
> Task :reroll-app:desktop:jvmJar UP-TO-DATE
> Task :reroll-app:desktop:compileTestKotlinJvm UP-TO-DATE
> Task :reroll-app:desktop:compileJvmTestJava NO-SOURCE
> Task :reroll-app:desktop:jvmTestClasses UP-TO-DATE
> Task :reroll-adapters:input:ui-compose:compileTestKotlinJvm UP-TO-DATE
> Task :reroll-adapters:input:ui-compose:compileJvmTestJava NO-SOURCE
> Task :reroll-adapters:input:ui-compose:jvmTestClasses UP-TO-DATE
> Task :reroll-app:desktop:jvmTest UP-TO-DATE
> Task :reroll-app:desktop:createDistributableImpl UP-TO-DATE
> Task :reroll-app:desktop:createDistributable UP-TO-DATE
> Task :reroll-adapters:input:ui-compose:jvmTest UP-TO-DATE
> Task :reroll-adapters:input:ui-compose:finalizeTestRoborazziJvm SKIPPED

BUILD SUCCESSFUL in 10s
100 actionable tasks: 23 executed, 77 up-to-date
Consider enabling configuration cache to speed up this build: https://docs.gradle.org/9.9.4/userguide/configuration_cache_enabling.html
```

## Run 25

Command: `PATH="$HOME/.nvm/versions/node/v26.13.0/bin:$PATH" npm run typecheck && PATH="$HOME/.nvm/versions/node/v26.13.0/bin:$PATH" npm run lint && PATH="$HOME/.nvm/versions/node/v26.13.0/bin:$PATH" npm run format:check && PATH="$HOME/.nvm/versions/node/v26.13.0/bin:$PATH" npm run check-pack:fixtures && cd kotlin && ./gradlew :reroll-app:desktop:checkNotices :reroll-application:usecase:jvmTest :reroll-adapters:output:github-releases:jvmTest :reroll-adapters:output:save-json:jvmTest :reroll-adapters:output:content-yaml:jvmTest :reroll-adapters:input:ui-compose:jvmTest :reroll-app:desktop:jvmTest :reroll-app:desktop:createDistributable`

End of the output:

```
pPartiallyResolvedDependenciesChecker
> Task :reroll-domain:run:kmpPartiallyResolvedDependenciesChecker
> Task :reroll-adapters:output:github-releases:kmpPartiallyResolvedDependenciesChecker
> Task :reroll-application:port:kmpPartiallyResolvedDependenciesChecker
> Task :reroll-adapters:output:save-json:kmpPartiallyResolvedDependenciesChecker
> Task :reroll-fixtures:system-d6:kmpPartiallyResolvedDependenciesChecker
> Task :reroll-adapters:output:save:kmpPartiallyResolvedDependenciesChecker
> Task :reroll-domain:story:kmpPartiallyResolvedDependenciesChecker
> Task :reroll-adapters:output:content-yaml:kmpPartiallyResolvedDependenciesChecker
> Task :reroll-application:usecase:kmpPartiallyResolvedDependenciesChecker
> Task :reroll-domain:run:checkKotlinGradlePluginConfigurationErrors SKIPPED
> Task :reroll-adapters:output:github-releases:checkKotlinGradlePluginConfigurationErrors SKIPPED
> Task :reroll-fixtures:system-d6:checkKotlinGradlePluginConfigurationErrors SKIPPED
> Task :reroll-fixtures:test-kit:checkKotlinGradlePluginConfigurationErrors SKIPPED
> Task :reroll-adapters:output:save:checkKotlinGradlePluginConfigurationErrors SKIPPED
> Task :reroll-domain:kernel:checkKotlinGradlePluginConfigurationErrors SKIPPED
> Task :reroll-application:port:checkKotlinGradlePluginConfigurationErrors SKIPPED
> Task :reroll-adapters:output:save-json:checkKotlinGradlePluginConfigurationErrors SKIPPED
> Task :reroll-domain:story:checkKotlinGradlePluginConfigurationErrors SKIPPED
> Task :reroll-application:usecase:checkKotlinGradlePluginConfigurationErrors SKIPPED
> Task :reroll-adapters:output:content-yaml:checkKotlinGradlePluginConfigurationErrors SKIPPED
> Task :reroll-adapters:output:save-json:jvmProcessResources NO-SOURCE
> Task :reroll-domain:run:jvmProcessResources NO-SOURCE
> Task :reroll-adapters:output:content-yaml:jvmProcessResources NO-SOURCE
> Task :reroll-application:port:jvmProcessResources NO-SOURCE
> Task :reroll-adapters:output:save:jvmProcessResources NO-SOURCE
> Task :reroll-adapters:output:save-json:processJvmMainResources SKIPPED
> Task :reroll-application:usecase:jvmProcessResources NO-SOURCE
> Task :reroll-domain:story:jvmProcessResources NO-SOURCE
> Task :reroll-adapters:output:github-releases:jvmProcessResources NO-SOURCE
> Task :reroll-fixtures:test-kit:jvmProcessResources NO-SOURCE
> Task :reroll-fixtures:system-d6:jvmProcessResources NO-SOURCE
> Task :reroll-application:port:processJvmMainResources SKIPPED
> Task :reroll-domain:run:processJvmMainResources SKIPPED
> Task :reroll-adapters:output:content-yaml:processJvmMainResources SKIPPED
> Task :reroll-adapters:output:save-json:jvmTestProcessResources NO-SOURCE
> Task :reroll-fixtures:test-kit:processJvmMainResources SKIPPED
> Task :reroll-application:usecase:processJvmMainResources SKIPPED
> Task :reroll-adapters:output:save:processJvmMainResources SKIPPED
> Task :reroll-domain:story:processJvmMainResources SKIPPED
> Task :reroll-fixtures:system-d6:processJvmMainResources SKIPPED
> Task :reroll-adapters:output:save-json:processJvmTestResources SKIPPED
> Task :reroll-adapters:output:github-releases:processJvmMainResources SKIPPED
> Task :reroll-adapters:output:dnd-files:kmpPartiallyResolvedDependenciesChecker
> Task :reroll-adapters:output:dnd-files:checkKotlinGradlePluginConfigurationErrors SKIPPED
> Task :reroll-plugins:dnd:kmpPartiallyResolvedDependenciesChecker
> Task :reroll-plugins:dnd:checkKotlinGradlePluginConfigurationErrors SKIPPED
> Task :reroll-adapters:output:dnd-view:kmpPartiallyResolvedDependenciesChecker
> Task :reroll-application:usecase:jvmTestProcessResources NO-SOURCE
> Task :reroll-adapters:output:content-yaml:jvmTestProcessResources NO-SOURCE
> Task :reroll-app:installed:kmpPartiallyResolvedDependenciesChecker
> Task :reroll-adapters:output:dnd-view:checkKotlinGradlePluginConfigurationErrors SKIPPED
> Task :reroll-app:installed:checkKotlinGradlePluginConfigurationErrors SKIPPED
> Task :reroll-application:usecase:processJvmTestResources SKIPPED
> Task :reroll-adapters:output:content-yaml:processJvmTestResources SKIPPED
> Task :reroll-plugins:dnd:jvmProcessResources NO-SOURCE
> Task :reroll-adapters:output:github-releases:jvmTestProcessResources NO-SOURCE
> Task :reroll-plugins:dnd:processJvmMainResources SKIPPED
> Task :reroll-adapters:output:dnd-files:jvmProcessResources NO-SOURCE
> Task :reroll-adapters:output:dnd-files:processJvmMainResources SKIPPED
> Task :reroll-adapters:output:dnd-view:jvmProcessResources NO-SOURCE
> Task :reroll-app:installed:jvmProcessResources NO-SOURCE
> Task :reroll-adapters:output:github-releases:processJvmTestResources SKIPPED
> Task :reroll-app:installed:processJvmMainResources SKIPPED
> Task :reroll-adapters:output:dnd-view:processJvmMainResources SKIPPED
> Task :third-party:concentus:compileJava UP-TO-DATE
> Task :third-party:concentus:processResources NO-SOURCE
> Task :third-party:concentus:classes UP-TO-DATE
> Task :third-party:concentus:jar UP-TO-DATE
> Task :reroll-domain:kernel:compileKotlinJvm UP-TO-DATE
> Task :reroll-domain:kernel:compileJvmMainJava NO-SOURCE
> Task :reroll-domain:kernel:jvmProcessResources NO-SOURCE
> Task :reroll-domain:kernel:processJvmMainResources SKIPPED
> Task :reroll-domain:kernel:jvmMainClasses UP-TO-DATE
> Task :reroll-domain:kernel:jvmJar UP-TO-DATE
> Task :reroll-adapters:input:ui-compose:checkJvmMainComposeLibrariesCompatibility
> Task :reroll-adapters:input:ui-compose:kmpPartiallyResolvedDependenciesChecker
> Task :reroll-adapters:input:ui-compose:checkKotlinGradlePluginConfigurationErrors SKIPPED
> Task :reroll-adapters:input:ui-compose:convertXmlValueResourcesForCommonMain NO-SOURCE
> Task :reroll-fixtures:system-d6:compileKotlinJvm UP-TO-DATE
> Task :reroll-fixtures:system-d6:compileJvmMainJava NO-SOURCE
> Task :reroll-fixtures:system-d6:jvmMainClasses UP-TO-DATE
> Task :reroll-fixtures:system-d6:jvmJar UP-TO-DATE
> Task :reroll-adapters:input:ui-compose:copyNonXmlValueResourcesForCommonMain UP-TO-DATE
> Task :reroll-domain:story:compileKotlinJvm UP-TO-DATE
> Task :reroll-domain:story:compileJvmMainJava NO-SOURCE
> Task :reroll-domain:story:jvmMainClasses UP-TO-DATE
> Task :reroll-domain:story:jvmJar UP-TO-DATE
> Task :reroll-adapters:input:ui-compose:prepareComposeResourcesTaskForCommonMain UP-TO-DATE
> Task :reroll-adapters:input:ui-compose:generateResourceAccessorsForCommonMain UP-TO-DATE
> Task :reroll-adapters:input:ui-compose:convertXmlValueResourcesForJvmMain NO-SOURCE
> Task :reroll-adapters:input:ui-compose:copyNonXmlValueResourcesForJvmMain NO-SOURCE
> Task :reroll-adapters:input:ui-compose:prepareComposeResourcesTaskForJvmMain NO-SOURCE
> Task :reroll-adapters:input:ui-compose:generateResourceAccessorsForJvmMain NO-SOURCE
> Task :reroll-adapters:input:ui-compose:generateActualResourceCollectorsForJvmMain UP-TO-DATE
> Task :reroll-adapters:input:ui-compose:generateComposeResClass UP-TO-DATE
> Task :reroll-adapters:input:ui-compose:generateExpectResourceCollectorsForCommonMain UP-TO-DATE
> Task :reroll-domain:run:compileKotlinJvm UP-TO-DATE
> Task :reroll-domain:run:compileJvmMainJava NO-SOURCE
> Task :reroll-domain:run:jvmMainClasses UP-TO-DATE
> Task :reroll-domain:run:jvmJar UP-TO-DATE
> Task :reroll-adapters:input:ui-compose:checkJvmTestComposeLibrariesCompatibility
> Task :reroll-adapters:input:ui-compose:convertXmlValueResourcesForCommonTest NO-SOURCE
> Task :reroll-adapters:input:ui-compose:copyNonXmlValueResourcesForCommonTest NO-SOURCE
> Task :reroll-adapters:input:ui-compose:prepareComposeResourcesTaskForCommonTest NO-SOURCE
> Task :reroll-adapters:input:ui-compose:generateResourceAccessorsForCommonTest NO-SOURCE
> Task :reroll-adapters:input:ui-compose:convertXmlValueResourcesForJvmTest NO-SOURCE
> Task :reroll-adapters:input:ui-compose:copyNonXmlValueResourcesForJvmTest NO-SOURCE
> Task :reroll-adapters:input:ui-compose:prepareComposeResourcesTaskForJvmTest NO-SOURCE
> Task :reroll-adapters:input:ui-compose:generateResourceAccessorsForJvmTest NO-SOURCE
> Task :reroll-adapters:input:ui-compose:assembleJvmMainResources UP-TO-DATE
> Task :reroll-adapters:input:ui-compose:jvmProcessResources UP-TO-DATE
> Task :reroll-adapters:input:ui-compose:processJvmMainResources SKIPPED
> Task :reroll-adapters:input:ui-compose:assembleJvmTestResources UP-TO-DATE
> Task :reroll-adapters:input:ui-compose:jvmTestProcessResources UP-TO-DATE
> Task :reroll-adapters:input:ui-compose:processJvmTestResources SKIPPED
> Task :reroll-application:port:compileKotlinJvm UP-TO-DATE
> Task :reroll-application:port:compileJvmMainJava NO-SOURCE
> Task :reroll-application:port:jvmMainClasses UP-TO-DATE
> Task :reroll-plugins:dnd:compileKotlinJvm UP-TO-DATE
> Task :reroll-plugins:dnd:compileJvmMainJava NO-SOURCE
> Task :reroll-plugins:dnd:jvmMainClasses UP-TO-DATE
> Task :reroll-app:desktop:checkNotices
> Task :reroll-application:port:jvmJar UP-TO-DATE
> Task :reroll-app:desktop:checkJvmMainComposeLibrariesCompatibility
> Task :reroll-plugins:dnd:jvmJar UP-TO-DATE
> Task :reroll-app:desktop:kmpPartiallyResolvedDependenciesChecker
> Task :reroll-app:desktop:checkKotlinGradlePluginConfigurationErrors SKIPPED
> Task :reroll-app:desktop:convertXmlValueResourcesForCommonMain NO-SOURCE
> Task :reroll-app:desktop:copyNonXmlValueResourcesForCommonMain NO-SOURCE
> Task :reroll-app:desktop:prepareComposeResourcesTaskForCommonMain NO-SOURCE
> Task :reroll-app:desktop:generateResourceAccessorsForCommonMain SKIPPED
> Task :reroll-app:desktop:convertXmlValueResourcesForJvmMain NO-SOURCE
> Task :reroll-app:desktop:copyNonXmlValueResourcesForJvmMain NO-SOURCE
> Task :reroll-app:desktop:prepareComposeResourcesTaskForJvmMain NO-SOURCE
> Task :reroll-app:desktop:generateResourceAccessorsForJvmMain SKIPPED
> Task :reroll-app:desktop:generateActualResourceCollectorsForJvmMain SKIPPED
> Task :reroll-app:desktop:generateComposeResClass SKIPPED
> Task :reroll-app:desktop:generateExpectResourceCollectorsForCommonMain SKIPPED
> Task :reroll-fixtures:test-kit:compileKotlinJvm UP-TO-DATE
> Task :reroll-adapters:output:github-releases:compileKotlinJvm UP-TO-DATE
> Task :reroll-app:desktop:checkJvmTestComposeLibrariesCompatibility
> Task :reroll-fixtures:test-kit:compileJvmMainJava NO-SOURCE
> Task :reroll-app:desktop:convertXmlValueResourcesForCommonTest NO-SOURCE
> Task :reroll-app:desktop:copyNonXmlValueResourcesForCommonTest NO-SOURCE
> Task :reroll-fixtures:test-kit:jvmMainClasses UP-TO-DATE
> Task :reroll-app:desktop:prepareComposeResourcesTaskForCommonTest NO-SOURCE
> Task :reroll-adapters:output:github-releases:compileJvmMainJava NO-SOURCE
> Task :reroll-app:desktop:generateResourceAccessorsForCommonTest SKIPPED
> Task :reroll-adapters:output:github-releases:jvmMainClasses UP-TO-DATE
> Task :reroll-app:desktop:convertXmlValueResourcesForJvmTest NO-SOURCE
> Task :reroll-fixtures:test-kit:jvmJar UP-TO-DATE
> Task :reroll-app:desktop:copyNonXmlValueResourcesForJvmTest NO-SOURCE
> Task :reroll-adapters:output:github-releases:jvmJar UP-TO-DATE
> Task :reroll-app:desktop:prepareComposeResourcesTaskForJvmTest NO-SOURCE
> Task :reroll-app:desktop:generateResourceAccessorsForJvmTest SKIPPED
> Task :reroll-application:usecase:compileKotlinJvm UP-TO-DATE
> Task :reroll-application:usecase:compileJvmMainJava NO-SOURCE
> Task :reroll-application:usecase:jvmMainClasses UP-TO-DATE
> Task :reroll-application:usecase:jvmJar UP-TO-DATE
> Task :reroll-adapters:output:save:compileKotlinJvm UP-TO-DATE
> Task :reroll-adapters:output:save:compileJvmMainJava NO-SOURCE
> Task :reroll-adapters:output:save:jvmMainClasses UP-TO-DATE
> Task :reroll-adapters:output:save:jvmJar UP-TO-DATE
> Task :reroll-adapters:output:dnd-view:compileKotlinJvm UP-TO-DATE
> Task :reroll-adapters:output:dnd-view:compileJvmMainJava NO-SOURCE
> Task :reroll-adapters:output:dnd-view:jvmMainClasses UP-TO-DATE
> Task :reroll-adapters:output:dnd-view:jvmJar UP-TO-DATE
> Task :reroll-app:desktop:assembleJvmMainResources UP-TO-DATE
> Task :reroll-app:desktop:jvmProcessResources UP-TO-DATE
> Task :reroll-app:desktop:processJvmMainResources SKIPPED
> Task :reroll-app:desktop:assembleJvmTestResources UP-TO-DATE
> Task :reroll-adapters:output:github-releases:compileTestKotlinJvm UP-TO-DATE
> Task :reroll-adapters:output:github-releases:compileJvmTestJava NO-SOURCE
> Task :reroll-adapters:output:github-releases:jvmTestClasses UP-TO-DATE
> Task :reroll-adapters:output:save-json:compileKotlinJvm UP-TO-DATE
> Task :reroll-adapters:output:save-json:compileJvmMainJava NO-SOURCE
> Task :reroll-adapters:output:save-json:jvmMainClasses UP-TO-DATE
> Task :reroll-adapters:output:save-json:jvmJar UP-TO-DATE
> Task :reroll-adapters:output:github-releases:jvmTest UP-TO-DATE
> Task :reroll-adapters:output:content-yaml:compileKotlinJvm UP-TO-DATE
> Task :reroll-adapters:output:content-yaml:compileJvmMainJava NO-SOURCE
> Task :reroll-adapters:output:content-yaml:jvmMainClasses UP-TO-DATE
> Task :reroll-adapters:output:content-yaml:jvmJar UP-TO-DATE
> Task :reroll-application:usecase:compileTestKotlinJvm UP-TO-DATE
> Task :reroll-app:desktop:jvmTestProcessResources UP-TO-DATE
> Task :reroll-application:usecase:compileJvmTestJava NO-SOURCE
> Task :reroll-application:usecase:jvmTestClasses UP-TO-DATE
> Task :reroll-app:desktop:processJvmTestResources SKIPPED
> Task :reroll-adapters:output:save-json:compileTestKotlinJvm UP-TO-DATE
> Task :reroll-adapters:output:save-json:compileJvmTestJava NO-SOURCE
> Task :reroll-adapters:output:save-json:jvmTestClasses UP-TO-DATE
> Task :reroll-adapters:output:save-json:jvmTest UP-TO-DATE
> Task :reroll-application:usecase:jvmTest UP-TO-DATE
> Task :reroll-app:desktop:packs UP-TO-DATE
> Task :reroll-adapters:output:content-yaml:compileTestKotlinJvm UP-TO-DATE
> Task :reroll-adapters:output:content-yaml:compileJvmTestJava NO-SOURCE
> Task :reroll-adapters:output:content-yaml:jvmTestClasses UP-TO-DATE
> Task :reroll-adapters:input:ui-compose:compileKotlinJvm UP-TO-DATE
> Task :reroll-adapters:input:ui-compose:compileJvmMainJava NO-SOURCE
> Task :reroll-adapters:input:ui-compose:jvmMainClasses UP-TO-DATE
> Task :reroll-adapters:input:ui-compose:jvmJar UP-TO-DATE
> Task :reroll-adapters:output:dnd-files:compileKotlinJvm UP-TO-DATE
> Task :reroll-adapters:output:dnd-files:compileJvmMainJava NO-SOURCE
> Task :reroll-adapters:output:dnd-files:jvmMainClasses UP-TO-DATE
> Task :reroll-adapters:output:dnd-files:jvmJar UP-TO-DATE
> Task :reroll-app:desktop:checkRuntime UP-TO-DATE
> Task :reroll-app:desktop:createRuntimeImage UP-TO-DATE
> Task :reroll-app:installed:compileKotlinJvm UP-TO-DATE
> Task :reroll-app:installed:compileJvmMainJava NO-SOURCE
> Task :reroll-app:installed:jvmMainClasses UP-TO-DATE
> Task :reroll-app:installed:jvmJar UP-TO-DATE
> Task :reroll-app:desktop:prepareAppResources UP-TO-DATE
> Task :reroll-adapters:output:content-yaml:jvmTest UP-TO-DATE
> Task :reroll-app:desktop:compileKotlinJvm UP-TO-DATE
> Task :reroll-app:desktop:compileJvmMainJava NO-SOURCE
> Task :reroll-app:desktop:jvmMainClasses UP-TO-DATE
> Task :reroll-app:desktop:jvmJar UP-TO-DATE
> Task :reroll-adapters:input:ui-compose:compileTestKotlinJvm UP-TO-DATE
> Task :reroll-adapters:input:ui-compose:compileJvmTestJava NO-SOURCE
> Task :reroll-adapters:input:ui-compose:jvmTestClasses UP-TO-DATE
> Task :reroll-app:desktop:compileTestKotlinJvm UP-TO-DATE
> Task :reroll-app:desktop:compileJvmTestJava NO-SOURCE
> Task :reroll-app:desktop:jvmTestClasses UP-TO-DATE
> Task :reroll-app:desktop:jvmTest UP-TO-DATE
> Task :reroll-app:desktop:unpackDefaultComposeDesktopJvmApplicationResources UP-TO-DATE
> Task :reroll-app:desktop:createDistributableImpl UP-TO-DATE
> Task :reroll-app:desktop:createDistributable UP-TO-DATE
> Task :reroll-adapters:input:ui-compose:jvmTest UP-TO-DATE
> Task :reroll-adapters:input:ui-compose:finalizeTestRoborazziJvm SKIPPED

BUILD SUCCESSFUL in 8s
100 actionable tasks: 23 executed, 77 up-to-date
Consider enabling configuration cache to speed up this build: https://docs.gradle.org/9.9.4/userguide/configuration_cache_enabling.html
```

## Run 26

Command: `PATH="$HOME/.nvm/versions/node/v26.13.0/bin:$PATH" npm run typecheck && PATH="$HOME/.nvm/versions/node/v26.13.0/bin:$PATH" npm run lint && PATH="$HOME/.nvm/versions/node/v26.13.0/bin:$PATH" npm run format:check && PATH="$HOME/.nvm/versions/node/v26.13.0/bin:$PATH" npm run check-pack:fixtures && cd kotlin && ./gradlew :reroll-app:desktop:checkNotices :reroll-application:usecase:jvmTest :reroll-adapters:output:github-releases:jvmTest :reroll-adapters:output:save-json:jvmTest :reroll-adapters:output:content-yaml:jvmTest :reroll-adapters:input:ui-compose:jvmTest :reroll-app:desktop:jvmTest :reroll-app:desktop:createDistributable`

End of the output:

```
ub-releases:kmpPartiallyResolvedDependenciesChecker
> Task :reroll-application:usecase:kmpPartiallyResolvedDependenciesChecker
> Task :reroll-fixtures:system-d6:kmpPartiallyResolvedDependenciesChecker
> Task :reroll-adapters:output:save:kmpPartiallyResolvedDependenciesChecker
> Task :reroll-fixtures:test-kit:kmpPartiallyResolvedDependenciesChecker
> Task :reroll-adapters:output:save-json:kmpPartiallyResolvedDependenciesChecker
> Task :reroll-adapters:output:content-yaml:kmpPartiallyResolvedDependenciesChecker
> Task :reroll-domain:story:kmpPartiallyResolvedDependenciesChecker
> Task :reroll-application:port:kmpPartiallyResolvedDependenciesChecker
> Task :reroll-domain:run:kmpPartiallyResolvedDependenciesChecker
> Task :reroll-adapters:output:github-releases:checkKotlinGradlePluginConfigurationErrors SKIPPED
> Task :reroll-domain:kernel:checkKotlinGradlePluginConfigurationErrors SKIPPED
> Task :reroll-fixtures:test-kit:checkKotlinGradlePluginConfigurationErrors SKIPPED
> Task :reroll-adapters:output:save-json:checkKotlinGradlePluginConfigurationErrors SKIPPED
> Task :reroll-adapters:output:content-yaml:checkKotlinGradlePluginConfigurationErrors SKIPPED
> Task :reroll-domain:run:checkKotlinGradlePluginConfigurationErrors SKIPPED
> Task :reroll-application:port:checkKotlinGradlePluginConfigurationErrors SKIPPED
> Task :reroll-application:usecase:checkKotlinGradlePluginConfigurationErrors SKIPPED
> Task :reroll-fixtures:system-d6:checkKotlinGradlePluginConfigurationErrors SKIPPED
> Task :reroll-adapters:output:save:checkKotlinGradlePluginConfigurationErrors SKIPPED
> Task :reroll-domain:story:checkKotlinGradlePluginConfigurationErrors SKIPPED
> Task :reroll-fixtures:system-d6:jvmProcessResources NO-SOURCE
> Task :reroll-application:usecase:jvmProcessResources NO-SOURCE
> Task :reroll-fixtures:system-d6:processJvmMainResources SKIPPED
> Task :reroll-application:usecase:processJvmMainResources SKIPPED
> Task :reroll-domain:story:jvmProcessResources NO-SOURCE
> Task :reroll-application:port:jvmProcessResources NO-SOURCE
> Task :reroll-adapters:output:save-json:jvmProcessResources NO-SOURCE
> Task :reroll-fixtures:test-kit:jvmProcessResources NO-SOURCE
> Task :reroll-adapters:output:save:jvmProcessResources NO-SOURCE
> Task :reroll-fixtures:test-kit:processJvmMainResources SKIPPED
> Task :reroll-domain:run:jvmProcessResources NO-SOURCE
> Task :reroll-adapters:output:github-releases:jvmProcessResources NO-SOURCE
> Task :reroll-adapters:output:content-yaml:jvmProcessResources NO-SOURCE
> Task :reroll-application:usecase:jvmTestProcessResources NO-SOURCE
> Task :reroll-adapters:output:github-releases:processJvmMainResources SKIPPED
> Task :reroll-domain:story:processJvmMainResources SKIPPED
> Task :reroll-application:port:processJvmMainResources SKIPPED
> Task :reroll-adapters:output:content-yaml:processJvmMainResources SKIPPED
> Task :reroll-adapters:output:save-json:processJvmMainResources SKIPPED
> Task :reroll-adapters:output:save:processJvmMainResources SKIPPED
> Task :reroll-domain:run:processJvmMainResources SKIPPED
> Task :reroll-application:usecase:processJvmTestResources SKIPPED
> Task :reroll-plugins:dnd:kmpPartiallyResolvedDependenciesChecker
> Task :reroll-app:installed:kmpPartiallyResolvedDependenciesChecker
> Task :reroll-app:installed:checkKotlinGradlePluginConfigurationErrors SKIPPED
> Task :reroll-adapters:output:dnd-files:kmpPartiallyResolvedDependenciesChecker
> Task :reroll-adapters:output:github-releases:jvmTestProcessResources NO-SOURCE
> Task :reroll-plugins:dnd:checkKotlinGradlePluginConfigurationErrors SKIPPED
> Task :reroll-adapters:output:github-releases:processJvmTestResources SKIPPED
> Task :reroll-adapters:output:dnd-view:kmpPartiallyResolvedDependenciesChecker
> Task :reroll-adapters:output:content-yaml:jvmTestProcessResources NO-SOURCE
> Task :reroll-adapters:output:dnd-files:checkKotlinGradlePluginConfigurationErrors SKIPPED
> Task :reroll-adapters:output:content-yaml:processJvmTestResources SKIPPED
> Task :reroll-adapters:output:dnd-view:checkKotlinGradlePluginConfigurationErrors SKIPPED
> Task :reroll-plugins:dnd:jvmProcessResources NO-SOURCE
> Task :reroll-plugins:dnd:processJvmMainResources SKIPPED
> Task :reroll-adapters:output:dnd-files:jvmProcessResources NO-SOURCE
> Task :reroll-adapters:output:dnd-files:processJvmMainResources SKIPPED
> Task :reroll-app:installed:jvmProcessResources NO-SOURCE
> Task :reroll-adapters:output:dnd-view:jvmProcessResources NO-SOURCE
> Task :reroll-adapters:output:dnd-view:processJvmMainResources SKIPPED
> Task :reroll-app:installed:processJvmMainResources SKIPPED
> Task :reroll-adapters:output:save-json:jvmTestProcessResources NO-SOURCE
> Task :reroll-adapters:output:save-json:processJvmTestResources SKIPPED
> Task :third-party:concentus:compileJava UP-TO-DATE
> Task :third-party:concentus:processResources NO-SOURCE
> Task :third-party:concentus:classes UP-TO-DATE
> Task :third-party:concentus:jar UP-TO-DATE
> Task :reroll-domain:kernel:compileKotlinJvm UP-TO-DATE
> Task :reroll-domain:kernel:compileJvmMainJava NO-SOURCE
> Task :reroll-domain:kernel:jvmProcessResources NO-SOURCE
> Task :reroll-domain:kernel:processJvmMainResources SKIPPED
> Task :reroll-domain:kernel:jvmMainClasses UP-TO-DATE
> Task :reroll-domain:kernel:jvmJar UP-TO-DATE
> Task :reroll-fixtures:system-d6:compileKotlinJvm UP-TO-DATE
> Task :reroll-fixtures:system-d6:compileJvmMainJava NO-SOURCE
> Task :reroll-fixtures:system-d6:jvmMainClasses UP-TO-DATE
> Task :reroll-fixtures:system-d6:jvmJar UP-TO-DATE
> Task :reroll-adapters:input:ui-compose:checkJvmMainComposeLibrariesCompatibility
> Task :reroll-adapters:input:ui-compose:kmpPartiallyResolvedDependenciesChecker
> Task :reroll-adapters:input:ui-compose:checkKotlinGradlePluginConfigurationErrors SKIPPED
> Task :reroll-adapters:input:ui-compose:convertXmlValueResourcesForCommonMain NO-SOURCE
> Task :reroll-domain:story:compileKotlinJvm UP-TO-DATE
> Task :reroll-domain:story:compileJvmMainJava NO-SOURCE
> Task :reroll-domain:story:jvmMainClasses UP-TO-DATE
> Task :reroll-domain:story:jvmJar UP-TO-DATE
> Task :reroll-adapters:input:ui-compose:copyNonXmlValueResourcesForCommonMain UP-TO-DATE
> Task :reroll-adapters:input:ui-compose:prepareComposeResourcesTaskForCommonMain UP-TO-DATE
> Task :reroll-adapters:input:ui-compose:generateResourceAccessorsForCommonMain UP-TO-DATE
> Task :reroll-adapters:input:ui-compose:convertXmlValueResourcesForJvmMain NO-SOURCE
> Task :reroll-adapters:input:ui-compose:copyNonXmlValueResourcesForJvmMain NO-SOURCE
> Task :reroll-adapters:input:ui-compose:prepareComposeResourcesTaskForJvmMain NO-SOURCE
> Task :reroll-adapters:input:ui-compose:generateResourceAccessorsForJvmMain NO-SOURCE
> Task :reroll-adapters:input:ui-compose:generateActualResourceCollectorsForJvmMain UP-TO-DATE
> Task :reroll-adapters:input:ui-compose:generateComposeResClass UP-TO-DATE
> Task :reroll-adapters:input:ui-compose:generateExpectResourceCollectorsForCommonMain UP-TO-DATE
> Task :reroll-domain:run:compileKotlinJvm UP-TO-DATE
> Task :reroll-domain:run:compileJvmMainJava NO-SOURCE
> Task :reroll-domain:run:jvmMainClasses UP-TO-DATE
> Task :reroll-domain:run:jvmJar UP-TO-DATE
> Task :reroll-adapters:input:ui-compose:checkJvmTestComposeLibrariesCompatibility
> Task :reroll-adapters:input:ui-compose:convertXmlValueResourcesForCommonTest NO-SOURCE
> Task :reroll-adapters:input:ui-compose:copyNonXmlValueResourcesForCommonTest NO-SOURCE
> Task :reroll-adapters:input:ui-compose:prepareComposeResourcesTaskForCommonTest NO-SOURCE
> Task :reroll-adapters:input:ui-compose:generateResourceAccessorsForCommonTest NO-SOURCE
> Task :reroll-adapters:input:ui-compose:convertXmlValueResourcesForJvmTest NO-SOURCE
> Task :reroll-adapters:input:ui-compose:copyNonXmlValueResourcesForJvmTest NO-SOURCE
> Task :reroll-adapters:input:ui-compose:prepareComposeResourcesTaskForJvmTest NO-SOURCE
> Task :reroll-adapters:input:ui-compose:generateResourceAccessorsForJvmTest NO-SOURCE
> Task :reroll-adapters:input:ui-compose:assembleJvmMainResources UP-TO-DATE
> Task :reroll-adapters:input:ui-compose:jvmProcessResources UP-TO-DATE
> Task :reroll-adapters:input:ui-compose:processJvmMainResources SKIPPED
> Task :reroll-adapters:input:ui-compose:assembleJvmTestResources UP-TO-DATE
> Task :reroll-application:port:compileKotlinJvm UP-TO-DATE
> Task :reroll-application:port:compileJvmMainJava NO-SOURCE
> Task :reroll-application:port:jvmMainClasses UP-TO-DATE
> Task :reroll-adapters:input:ui-compose:jvmTestProcessResources UP-TO-DATE
> Task :reroll-adapters:input:ui-compose:processJvmTestResources SKIPPED
> Task :reroll-application:port:jvmJar UP-TO-DATE
> Task :reroll-plugins:dnd:compileKotlinJvm UP-TO-DATE
> Task :reroll-plugins:dnd:compileJvmMainJava NO-SOURCE
> Task :reroll-plugins:dnd:jvmMainClasses UP-TO-DATE
> Task :reroll-plugins:dnd:jvmJar UP-TO-DATE
> Task :reroll-fixtures:test-kit:compileKotlinJvm UP-TO-DATE
> Task :reroll-fixtures:test-kit:compileJvmMainJava NO-SOURCE
> Task :reroll-fixtures:test-kit:jvmMainClasses UP-TO-DATE
> Task :reroll-adapters:output:github-releases:compileKotlinJvm UP-TO-DATE
> Task :reroll-fixtures:test-kit:jvmJar UP-TO-DATE
> Task :reroll-app:desktop:checkNotices
> Task :reroll-adapters:output:github-releases:compileJvmMainJava NO-SOURCE
> Task :reroll-adapters:output:github-releases:jvmMainClasses UP-TO-DATE
> Task :reroll-app:desktop:checkJvmMainComposeLibrariesCompatibility
> Task :reroll-app:desktop:kmpPartiallyResolvedDependenciesChecker
> Task :reroll-app:desktop:checkKotlinGradlePluginConfigurationErrors SKIPPED
> Task :reroll-adapters:output:github-releases:jvmJar UP-TO-DATE
> Task :reroll-app:desktop:convertXmlValueResourcesForCommonMain NO-SOURCE
> Task :reroll-app:desktop:copyNonXmlValueResourcesForCommonMain NO-SOURCE
> Task :reroll-application:usecase:compileKotlinJvm UP-TO-DATE
> Task :reroll-app:desktop:prepareComposeResourcesTaskForCommonMain NO-SOURCE
> Task :reroll-app:desktop:generateResourceAccessorsForCommonMain SKIPPED
> Task :reroll-application:usecase:compileJvmMainJava NO-SOURCE
> Task :reroll-application:usecase:jvmMainClasses UP-TO-DATE
> Task :reroll-app:desktop:convertXmlValueResourcesForJvmMain NO-SOURCE
> Task :reroll-app:desktop:copyNonXmlValueResourcesForJvmMain NO-SOURCE
> Task :reroll-app:desktop:prepareComposeResourcesTaskForJvmMain NO-SOURCE
> Task :reroll-app:desktop:generateResourceAccessorsForJvmMain SKIPPED
> Task :reroll-app:desktop:generateActualResourceCollectorsForJvmMain SKIPPED
> Task :reroll-app:desktop:generateComposeResClass SKIPPED
> Task :reroll-app:desktop:generateExpectResourceCollectorsForCommonMain SKIPPED
> Task :reroll-application:usecase:jvmJar UP-TO-DATE
> Task :reroll-adapters:output:save:compileKotlinJvm UP-TO-DATE
> Task :reroll-adapters:output:save:compileJvmMainJava NO-SOURCE
> Task :reroll-adapters:output:save:jvmMainClasses UP-TO-DATE
> Task :reroll-adapters:output:save:jvmJar UP-TO-DATE
> Task :reroll-app:desktop:checkJvmTestComposeLibrariesCompatibility
> Task :reroll-app:desktop:convertXmlValueResourcesForCommonTest NO-SOURCE
> Task :reroll-app:desktop:copyNonXmlValueResourcesForCommonTest NO-SOURCE
> Task :reroll-app:desktop:prepareComposeResourcesTaskForCommonTest NO-SOURCE
> Task :reroll-app:desktop:generateResourceAccessorsForCommonTest SKIPPED
> Task :reroll-app:desktop:convertXmlValueResourcesForJvmTest NO-SOURCE
> Task :reroll-app:desktop:copyNonXmlValueResourcesForJvmTest NO-SOURCE
> Task :reroll-app:desktop:prepareComposeResourcesTaskForJvmTest NO-SOURCE
> Task :reroll-app:desktop:generateResourceAccessorsForJvmTest SKIPPED
> Task :reroll-adapters:output:github-releases:compileTestKotlinJvm UP-TO-DATE
> Task :reroll-adapters:output:github-releases:compileJvmTestJava NO-SOURCE
> Task :reroll-adapters:output:github-releases:jvmTestClasses UP-TO-DATE
> Task :reroll-adapters:output:dnd-view:compileKotlinJvm UP-TO-DATE
> Task :reroll-adapters:output:dnd-view:compileJvmMainJava NO-SOURCE
> Task :reroll-adapters:output:dnd-view:jvmMainClasses UP-TO-DATE
> Task :reroll-adapters:output:dnd-view:jvmJar UP-TO-DATE
> Task :reroll-app:desktop:assembleJvmMainResources UP-TO-DATE
> Task :reroll-app:desktop:jvmProcessResources UP-TO-DATE
> Task :reroll-app:desktop:processJvmMainResources SKIPPED
> Task :reroll-app:desktop:assembleJvmTestResources UP-TO-DATE
> Task :reroll-adapters:output:save-json:compileKotlinJvm UP-TO-DATE
> Task :reroll-adapters:output:save-json:compileJvmMainJava NO-SOURCE
> Task :reroll-adapters:output:github-releases:jvmTest UP-TO-DATE
> Task :reroll-adapters:output:save-json:jvmMainClasses UP-TO-DATE
> Task :reroll-adapters:output:save-json:jvmJar UP-TO-DATE
> Task :reroll-adapters:output:content-yaml:compileKotlinJvm UP-TO-DATE
> Task :reroll-adapters:output:content-yaml:compileJvmMainJava NO-SOURCE
> Task :reroll-adapters:output:content-yaml:jvmMainClasses UP-TO-DATE
> Task :reroll-adapters:output:content-yaml:jvmJar UP-TO-DATE
> Task :reroll-application:usecase:compileTestKotlinJvm UP-TO-DATE
> Task :reroll-application:usecase:compileJvmTestJava NO-SOURCE
> Task :reroll-application:usecase:jvmTestClasses UP-TO-DATE
> Task :reroll-app:desktop:jvmTestProcessResources UP-TO-DATE
> Task :reroll-app:desktop:processJvmTestResources SKIPPED
> Task :reroll-adapters:output:save-json:compileTestKotlinJvm UP-TO-DATE
> Task :reroll-adapters:output:save-json:compileJvmTestJava NO-SOURCE
> Task :reroll-adapters:output:save-json:jvmTestClasses UP-TO-DATE
> Task :reroll-adapters:output:save-json:jvmTest UP-TO-DATE
> Task :reroll-application:usecase:jvmTest UP-TO-DATE
> Task :reroll-app:desktop:packs UP-TO-DATE
> Task :reroll-adapters:output:content-yaml:compileTestKotlinJvm UP-TO-DATE
> Task :reroll-adapters:output:content-yaml:compileJvmTestJava NO-SOURCE
> Task :reroll-adapters:output:content-yaml:jvmTestClasses UP-TO-DATE
> Task :reroll-adapters:input:ui-compose:compileKotlinJvm UP-TO-DATE
> Task :reroll-adapters:input:ui-compose:compileJvmMainJava NO-SOURCE
> Task :reroll-adapters:input:ui-compose:jvmMainClasses UP-TO-DATE
> Task :reroll-adapters:input:ui-compose:jvmJar UP-TO-DATE
> Task :reroll-adapters:output:dnd-files:compileKotlinJvm UP-TO-DATE
> Task :reroll-adapters:output:dnd-files:compileJvmMainJava NO-SOURCE
> Task :reroll-adapters:output:dnd-files:jvmMainClasses UP-TO-DATE
> Task :reroll-adapters:output:dnd-files:jvmJar UP-TO-DATE
> Task :reroll-app:desktop:checkRuntime UP-TO-DATE
> Task :reroll-app:desktop:createRuntimeImage UP-TO-DATE
> Task :reroll-app:installed:compileKotlinJvm UP-TO-DATE
> Task :reroll-app:installed:compileJvmMainJava NO-SOURCE
> Task :reroll-app:installed:jvmMainClasses UP-TO-DATE
> Task :reroll-app:installed:jvmJar UP-TO-DATE
> Task :reroll-app:desktop:prepareAppResources UP-TO-DATE
> Task :reroll-adapters:output:content-yaml:jvmTest UP-TO-DATE
> Task :reroll-app:desktop:compileKotlinJvm UP-TO-DATE
> Task :reroll-app:desktop:compileJvmMainJava NO-SOURCE
> Task :reroll-app:desktop:jvmMainClasses UP-TO-DATE
> Task :reroll-app:desktop:jvmJar UP-TO-DATE
> Task :reroll-adapters:input:ui-compose:compileTestKotlinJvm UP-TO-DATE
> Task :reroll-adapters:input:ui-compose:compileJvmTestJava NO-SOURCE
> Task :reroll-adapters:input:ui-compose:jvmTestClasses UP-TO-DATE
> Task :reroll-app:desktop:compileTestKotlinJvm UP-TO-DATE
> Task :reroll-app:desktop:compileJvmTestJava NO-SOURCE
> Task :reroll-app:desktop:jvmTestClasses UP-TO-DATE
> Task :reroll-app:desktop:jvmTest UP-TO-DATE
> Task :reroll-app:desktop:unpackDefaultComposeDesktopJvmApplicationResources UP-TO-DATE
> Task :reroll-app:desktop:createDistributableImpl UP-TO-DATE
> Task :reroll-app:desktop:createDistributable UP-TO-DATE
> Task :reroll-adapters:input:ui-compose:jvmTest UP-TO-DATE
> Task :reroll-adapters:input:ui-compose:finalizeTestRoborazziJvm SKIPPED

BUILD SUCCESSFUL in 9s
100 actionable tasks: 23 executed, 77 up-to-date
Consider enabling configuration cache to speed up this build: https://docs.gradle.org/9.9.4/userguide/configuration_cache_enabling.html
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
