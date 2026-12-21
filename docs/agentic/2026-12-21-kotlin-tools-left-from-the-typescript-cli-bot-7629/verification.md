# Verification: Kotlin tools left from the TypeScript CLI: bot --avoid-endings, the narration tool, store packing

No check ran for this ticket.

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
