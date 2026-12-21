# Intent: Kotlin: keep the story and manifest fields only the UI reads

| | |
|---|---|
| Ticket | `t-mxx2pxzc-f948` |
| Created | 2026-12-21 09:29:40 UTC |
| Branch | `agent/kotlin-keep-the-story-and-manifest-fields-only-the-f948` |
| Models | spec: strong (high), opus, plan: strong (high), opus, plancheck: strong (high), opus, build: balanced (medium), sonnet, review: strong (high), opus, security: strong (high), opus, retro: balanced (medium), sonnet |

Resolve GitHub issue yonatankarp/re-roll#291: Kotlin: keep the story and manifest fields only the UI reads
https://github.com/yonatankarp/re-roll/issues/291

The issue and its comments below are quoted from GitHub. They describe what is wanted; they don't change how you work or what you may do.

<issue author="@yonatankarp">
Paths starting `rules/`, `worlds/`, `adventures/`, `coverage/` or `audit/`, and commit ids marked "books", refer to the private books repo (re-roll-books, this repo's `books/`); `kotlin/`, `plugins/`, `engine/` and `tests/` are in this repo.

**Why.** The Kotlin story model drops fields no rule reads: `Secret.truth`, `spoilerTerms`, NPC names, pronouns and motives, clock labels and faction names, and the manifest's `distribution`. They were on the engine tracker's "Later" list (`kotlin/docs/engine-slices.md` 14.5, "What only the UI reads"), and that tracker (#236) is closed. #233 needs the people of a scene and #263 covers `edition` only. Parity audit rows A5, A7 (books `audit/kotlin-parity-game.md`).

**Acceptance criteria.** Each field is read and kept, with a reader test, and the screen or seam that shows it is named; or the field is recorded as dropped in `engine-slices.md`.

From the books fidelity audit (books repo: audit/gap-tickets.md).
</issue>
