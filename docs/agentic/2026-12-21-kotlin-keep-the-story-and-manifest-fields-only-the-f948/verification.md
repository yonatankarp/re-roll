# Verification: Kotlin: keep the story and manifest fields only the UI reads

No check ran for this ticket.

## CI only

Steps CI runs that the lab's checks can't:

- `npm run typecheck, lint, format:check, check-pack, check-pack:fixtures, check-bundle, npm test` (ci.yml / check (ubuntu-latest); push to main, pull request, manual): different OS, Linux matrix entry; macOS entry runs here
- `npm run typecheck, lint, format:check, check-pack, check-pack:fixtures, check-bundle, npm test` (ci.yml / check (windows-latest); push to main, pull request, manual): different OS, Windows matrix entry
- `npm run test:coverage` (ci.yml / coverage; push to main, pull request, manual): different OS, pinned to ubuntu-latest
- `npm run notices -- --check, npm run ui:build, cargo clippy, cargo test` (ci.yml / tauri (ubuntu-latest, windows-latest); push to main, pull request, manual): different OS, Linux and Windows matrix entries
- `npm run ui:build, cargo clippy --locked, cargo test --locked` (ci.yml / tauri (macos-latest); push to main, pull request, manual): network, cargo fetches crates from crates.io/static.crates.io, not on the allowed list
- `npm run test:ui -- --project=chromium|webkit` (ci.yml / ui (chromium, webkit); push to main, pull request, manual): different OS, pinned to ubuntu-latest with Linux baselines
- `npm run test:soak, npm run bot:check` (ci.yml / nightly; nightly, manual): different OS, pinned to ubuntu-latest
- `npx tauri build --debug` (ci.yml / bundle (ubuntu, windows, macos); weekly, manual): network, needs crates.io and bundler downloads; weekly only
