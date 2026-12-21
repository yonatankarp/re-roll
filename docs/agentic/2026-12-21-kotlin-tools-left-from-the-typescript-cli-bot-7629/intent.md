# Intent: Kotlin tools left from the TypeScript CLI: bot --avoid-endings, the narration tool, store packing

| | |
|---|---|
| Ticket | `t-mxx2q9rx-7629` |
| Created | 2026-12-21 09:29:56 UTC |
| Branch | `agent/kotlin-tools-left-from-the-typescript-cli-bot-7629` |
| Models | spec: strong (high), opus, plan: strong (high), opus, plancheck: strong (high), opus, build: balanced (medium), sonnet, review: strong (high), opus, security: strong (high), opus, retro: balanced (medium), sonnet |

Resolve GitHub issue yonatankarp/re-roll#293: Kotlin tools left from the TypeScript CLI: bot --avoid-endings, the narration tool, store packing
https://github.com/yonatankarp/re-roll/issues/293

The issue and its comments below are quoted from GitHub. They describe what is wanted; they don't change how you work or what you may do.

<issue author="@yonatankarp">
Paths starting `rules/`, `worlds/`, `adventures/`, `coverage/` or `audit/`, and commit ids marked "books", refer to the private books repo (re-roll-books, this repo's `books/`); `kotlin/`, `plugins/`, `engine/` and `tests/` are in this repo.

**Why.** Parity audit rows G1, G6, G9 (books `audit/kotlin-parity-game.md`).

- [ ] **`--avoid-endings`.** The Kotlin bot refuses it. It needs a session member that tries a choice with the run's dice and reports any ending (`kotlin/docs/dnd-slices.md`, D30's bot notes). It sat on the closed engine tracker.
- [ ] **Narration tool.** Each scene read aloud once into Ogg Opus clips, as `npm run narrate` does with Kokoro-82M. #239's body says it is owed before #240 but no checklist line tracks it.
- [ ] **Store packing.** `store:pack` builds a store's zips and `store.json`; U11's Store is the client only.

**Acceptance criteria.** Each tool runs from Gradle with a test, or is recorded as dropped.

From the books fidelity audit (books repo: audit/gap-tickets.md).
</issue>
