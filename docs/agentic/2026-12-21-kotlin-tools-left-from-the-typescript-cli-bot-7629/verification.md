# Verification: Kotlin tools left from the TypeScript CLI: bot --avoid-endings, the narration tool, store packing

| # | Time | Check | Round | Result | Exit | Duration |
|---|---|---|---|---|---|---|
| 1 | 2026-12-21 09:52:56 UTC | full check | build | failed | 1 | 91.1s |
| 2 | 2026-12-21 09:54:29 UTC | full check | after fix 1 | failed | 1 | 89.0s |

## Run 1

Command: `npm run typecheck && npm run lint && npm run format:check && npm run check-pack && npm run check-pack:fixtures && npm run check-bundle && npm test && npm run ui:build && ./kotlin/gradlew -p kotlin check`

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

> re-roll@0.1.0 check-pack
> node app/cli/check-pack.ts

[srd52] plugins/rules/srd52/monsters/srd.yaml: 53.actions.0.activation.resolution: Unrecognized key: "altDamage"
[srd52] plugins/rules/srd52/monsters/srd.yaml: 307.actions.0.activation.resolution: Unrecognized key: "altDamage"
[srd52] plugins/rules/srd52/monsters/srd.yaml: 308.actions.0.activation.resolution: Unrecognized key: "altDamage"
[srd52] plugins/rules/srd52/monsters/srd.yaml: 309.actions.0.activation.resolution: Unrecognized key: "altDamage"
[srd52] plugins/rules/srd52/monsters/srd.yaml: 310.actions.0.activation.resolution: Unrecognized key: "altDamage"
[srd52] plugins/rules/srd52/monsters/srd.yaml: 311.actions.0.activation.resolution: Unrecognized key: "altDamage"
[srd52] plugins/rules/srd52/monsters/srd.yaml: 312.actions.0.activation.resolution: Unrecognized key: "altDamage"
Checked 3 plugins: goblin-ambush, haunted-house, srd52
7 issues
Library coverage: no books

<sandbox_violations>
node(13160) deny(1) system-info vfs.disk-space
node(13160) deny(1) system-info vfs.disk-space
env(50363) deny(1) sysctl-read kern.iossupportversion
node(50363) deny(1) sysctl-read kern.iossupportversion
node(50363) deny(1) file-read-data /Users/yonatankarp-rudin/.CFUserTextEncoding
node(50363) deny(1) file-read-data /Users/yonatankarp-rudin/.CFUserTextEncoding
node(50363) deny(1) system-info vfs.disk-space
node(50363) deny(1) file-read-data /Users/yonatankarp-rudin/Library/Preferences/.GlobalPreferences_m.plist
node(50363) deny(1) system-info net.link.addr
sh(50470) deny(1) sysctl-read kern.iossupportversion
bash(50470) deny(1) sysctl-read kern.iossupportversion
env(50470) deny(1) sysctl-read kern.iossupportversion
node(50470) deny(1) sysctl-read kern.iossupportversion
node(50470) deny(1) system-info vfs.disk-space
node(50470) deny(1) system-info vfs.disk-space
env(57347) deny(1) sysctl-read kern.iossupportversion
node(57347) deny(1) file-read-data /Users/yonatankarp-rudin/.CFUserTextEncoding
node(57347) deny(1) file-read-data /Users/yonatankarp-rudin/.CFUserTextEncoding
node(57347) deny(1) system-info vfs.disk-space
node(57347) deny(1) file-read-data /Users/yonatankarp-rudin/Library/Preferences/.GlobalPreferences_m.plist
node(57347) deny(1) system-info vfs.disk-space
sh(57472) deny(1) sysctl-read kern.iossupportversion
node(57472) deny(1) system-info vfs.disk-space
node(57472) deny(1) system-info vfs.disk-space
node(57472) deny(1) system-info vfs.disk-space
</sandbox_violations>
```

## Run 2

Command: `npm run typecheck && npm run lint && npm run format:check && npm run check-pack && npm run check-pack:fixtures && npm run check-bundle && npm test && npm run ui:build && ./kotlin/gradlew -p kotlin check`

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

> re-roll@0.1.0 check-pack
> node app/cli/check-pack.ts

[srd52] plugins/rules/srd52/monsters/srd.yaml: 53.actions.0.activation.resolution: Unrecognized key: "altDamage"
[srd52] plugins/rules/srd52/monsters/srd.yaml: 307.actions.0.activation.resolution: Unrecognized key: "altDamage"
[srd52] plugins/rules/srd52/monsters/srd.yaml: 308.actions.0.activation.resolution: Unrecognized key: "altDamage"
[srd52] plugins/rules/srd52/monsters/srd.yaml: 309.actions.0.activation.resolution: Unrecognized key: "altDamage"
[srd52] plugins/rules/srd52/monsters/srd.yaml: 310.actions.0.activation.resolution: Unrecognized key: "altDamage"
[srd52] plugins/rules/srd52/monsters/srd.yaml: 311.actions.0.activation.resolution: Unrecognized key: "altDamage"
[srd52] plugins/rules/srd52/monsters/srd.yaml: 312.actions.0.activation.resolution: Unrecognized key: "altDamage"
Checked 3 plugins: goblin-ambush, haunted-house, srd52
7 issues
Library coverage: no books

<sandbox_violations>
env(86148) deny(1) sysctl-read kern.iossupportversion
node(86148) deny(1) sysctl-read kern.iossupportversion
node(86148) deny(1) file-read-data /Users/yonatankarp-rudin/.CFUserTextEncoding
node(86148) deny(1) file-read-data /Users/yonatankarp-rudin/.CFUserTextEncoding
node(86148) deny(1) system-info vfs.disk-space
node(86148) deny(1) system-info vfs.disk-space
node(86148) deny(1) file-read-data /Users/yonatankarp-rudin/Library/Preferences/.GlobalPreferences_m.plist
node(86148) deny(1) system-info net.link.addr
node(86148) deny(1) system-info net.link.addr
sh(86289) deny(1) sysctl-read kern.iossupportversion
bash(86289) deny(1) sysctl-read kern.iossupportversion
env(86289) deny(1) sysctl-read kern.iossupportversion
node(86289) deny(1) sysctl-read kern.iossupportversion
node(86289) deny(1) system-info vfs.disk-space
node(86289) deny(1) system-info vfs.disk-space
node(88645) deny(1) sysctl-read kern.iossupportversion
node(88645) deny(1) file-read-data /Users/yonatankarp-rudin/.CFUserTextEncoding
node(88645) deny(1) file-read-data /Users/yonatankarp-rudin/.CFUserTextEncoding
node(88645) deny(1) system-info vfs.disk-space
node(88645) deny(1) system-info vfs.disk-space
node(88645) deny(1) file-read-data /Users/yonatankarp-rudin/Library/Preferences/ByHost/.GlobalPreferences.773C0F8D-E125-5CC8-875D-F0BB99B08519.plist
node(88645) deny(1) file-read-data /Users/yonatankarp-rudin/Library/Preferences/.GlobalPreferences.plist
node(88645) deny(1) file-read-data /Users/yonatankarp-rudin/Library/Preferences/.GlobalPreferences_m.plist
node(88645) deny(1) system-info vfs.disk-space
node(88645) deny(1) system-info net.link.addr
node(88645) deny(1) system-info vfs.disk-space
sh(88747) deny(1) sysctl-read kern.iossupportversion
bash(88747) deny(1) sysctl-read kern.iossupportversion
node(88747) deny(1) sysctl-read kern.iossupportversion
node(88747) deny(1) system-info vfs.disk-space
node(88747) deny(1) system-info vfs.disk-space
node(88747) deny(1) system-info vfs.disk-space
</sandbox_violations>
```

## CI only

Steps CI runs that the lab's checks can't:

- `npm run typecheck, lint, format:check, check-pack, check-pack:fixtures, check-bundle, npm test` (ci.yml / check (ubuntu-latest); push to main, pull request, manual): different OS, Linux matrix entry; checks run on macOS
- `npm run typecheck, lint, format:check, check-pack, check-pack:fixtures, check-bundle, npm test` (ci.yml / check (windows-latest); push to main, pull request, manual): different OS, Windows matrix entry
- `npm run test:coverage` (ci.yml / coverage; push to main, pull request, manual): different OS, pinned to ubuntu-latest
- `cargo clippy --locked --all-targets -- -D warnings && cargo test --locked` (ci.yml / tauri (macos-latest); push to main, pull request, manual): network, fetches crates from crates.io / static.crates.io, not reachable
- `npm run notices -- --check, npm run ui:build, cargo clippy, cargo test` (ci.yml / tauri (ubuntu-latest, windows-latest); push to main, pull request, manual): different OS, Linux and Windows matrix entries
- `npm run test:ui -- --project=chromium|webkit` (ci.yml / ui (chromium, webkit); push to main, pull request, manual): different OS, pinned to ubuntu-latest; Playwright browsers download from hosts not allowed
- `npm run test:soak && npm run bot:check` (ci.yml / nightly; nightly schedule, manual (nightly input)): different OS, pinned to ubuntu-latest, scheduled
- `npx tauri build --debug` (ci.yml / bundle (ubuntu-latest, windows-latest, macos-latest); weekly schedule, manual (bundle input)): network, needs crates.io; Linux/Windows entries are also other OSes
- `signed Tauri release build and upload` (release.yml / all jobs; push of v* tag): needs secrets, uses Apple and Windows signing secrets
