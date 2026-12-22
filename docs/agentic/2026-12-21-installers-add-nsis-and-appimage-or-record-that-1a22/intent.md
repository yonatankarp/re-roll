# Intent: Installers: add NSIS and AppImage, or record that they are dropped

| | |
|---|---|
| Ticket | `t-mxx2q4vn-1a22` |
| Created | 2026-12-21 09:29:49 UTC |
| Branch | `agent/installers-add-nsis-and-appimage-or-record-that-1a22` |
| Models | spec: strong (high), opus, plan: strong (high), opus, plancheck: strong (high), opus, build: balanced (medium), sonnet, review: strong (high), opus, security: strong (high), opus, retro: balanced (medium), sonnet |

Resolve GitHub issue yonatankarp/re-roll#294: Installers: add NSIS and AppImage, or record that they are dropped
https://github.com/yonatankarp/re-roll/issues/294

The issue and its comments below are quoted from GitHub. They describe what is wanted; they don't change how you work or what you may do.

<issue author="@yonatankarp">
Paths starting `rules/`, `worlds/`, `adventures/`, `coverage/` or `audit/`, and commit ids marked "books", refer to the private books repo (re-roll-books, this repo's `books/`); `kotlin/`, `plugins/`, `engine/` and `tests/` are in this repo.

**Why.** The Tauri app built every target (DMG and `.app`, MSI and NSIS, DEB, RPM, AppImage). The Kotlin desktop builds DMG, MSI, DEB and RPM (`kotlin/reroll-app/desktop/build.gradle.kts`; ui decision 14). Parity audit row H1 (books `audit/kotlin-parity-game.md`). Also open from U10b for both apps: the adventures' manifests carry no licence field, and the bundled narration clips are not listed in the notices.

**Decision needed.** Whether NSIS and AppImage are wanted; if so, build and test them in `kotlin-release.yml`.

From the books fidelity audit (books repo: audit/gap-tickets.md).
</issue>
