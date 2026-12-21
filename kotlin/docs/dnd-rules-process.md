# D&D rules track: how a slice is built, checked and merged

The Kotlin D&D rules work runs as slices, each built by an implementer, checked by an independent validator and merged
by an integrator, with a coordinator between them. The queue is #238 and its child issues; the coordinator's log and the
owner's decisions in force are in #314. `kotlin/docs/dnd-slices.md` records every slice as built.

## Common rules
- Gradle only through `gtimeout 30m kotlin/scripts/gradle-slot.sh <worktree> <args>`, in the foreground (two builds at once
  machine-wide). Before a full check, total CPU (`ps -A -o %cpu | awk '{s+=$1} END {print s}'`) must be under 700.
- Expected values come from the TS oracle: a worktree pinned at cc1526809 (with node_modules), never edited; node scripts
  run from the agent's scratchpad with `RE_ROLL_ROOTS=plugins` and Node 26 on PATH (see CLAUDE.md). Seeded dice draw in
  the oracle's order. Where Kotlin deliberately differs, the rule text decides.
- Rules text comes only from the repo (`sources/srd52/text`, `plugins/rules/srd52`), never the web or D&D Beyond.
- Kernel and engine modules (reroll-domain, reroll-application, reroll-app, content-yaml and other non-D&D adapters) are
  not edited without the owner's approval of that exact change. DndBlackBoxPartsTest pins: stop and list moves.
- No TypeScript changes; no TypeScript references or "old engine" wording in `.kt` files. Domain is name-free (ids).
- Saves: the first golden save stays byte-identical, samples are additions only, never regenerate a golden.
- SmartPlayParityTest: list every seed gained or lost with its cause; re-pin only explained changes. Report
  `dndBot --check` bands; don't tune them.
- Count tests only from result files your own run wrote. A mutation runner records the failing test class per mutant;
  a build failure without one is a rerun, not a kill.
- Books (`books/`, private): read ids and keys only, never prose; never write there.
- No Co-Authored-By or attribution lines, never `--no-verify`, never force-push. If a permission check blocks anything,
  stop and ask the coordinator; never do it another way.
- Each agent keeps its scratch files in its own subfolder named for its slice and role,
  and never runs another agent's scripts.

## Implementer (one slice)
1. Start from `origin/main` in the lane worktree you are given (unless told to keep work).
2. Read the slice's issue and every Deviations/Owed block in `dnd-slices.md` that hands it work.
3. Oracle first: a scratchpad script supplies every expected value.
4. Scenario tests with backtick sentence names, one behaviour each, files a few hundred lines at most. Model only what
   the slice reads; what's left out is Owed.
5. Mutation pass: at least 25 planted defects (fewer for tiny items when told), kills counted by the slice's own test
   classes, with a control. Every survivor killed or explained.
6. Run `:reroll-tools:architecture:generate` and commit its output.
7. Full check (`check`), which must exit 0; gate tests pass or their moves are explained.
8. Write the slice's section, Deviations and Owed in `dnd-slices.md`.
9. One local commit `Kotlin dnd <slice>: ...`. Don't push.
10. Report in at most 5 lines: sha; what was built; tests and mutant tally; seeds and bands; decisions needed.

## Validator (one commit)
You get the sha and the item text, not the implementer's conclusions.
1. Make a detached worktree of the sha under your scratchpad; remove it when done. Never commit or push.
2. Read the item and `kotlin/CLAUDE.md`. Judge scope: is every place the item names handled?
3. One sweep across every axis: rules against SRD 5.2 and the oracle; behaviour unchanged where claimed (replays,
   parity, draw order); saves additions only; no TS wording; no engine edits beyond approved ones.
4. Plant at least 15 defects in the changed code; count kills only by the item's own and touched tests, with a control.
5. Full check, which must exit 0; count tests fresh.
6. Report in at most 8 lines: PASS, or FIX with a numbered list (file:line, what, why).

## Integrator (per request)
In the integration worktree on `claude/kotlin-dnd-rules`:
1. Fetch; the worktree is clean.
2. Verify the lane commits: no engine diff beyond what the coordinator says was approved; no attribution lines; no TS
   wording in `.kt`; first golden byte-identical; saves additions only; changes since the validated sha are as stated.
3. Integrate (`--ff-only`, else `--no-ff`); merge `origin/main` if not contained; regenerate the architecture docs. If a
   behaviour judgement is needed, stop and tell the coordinator in 2 lines.
4. Full check, run alone in this worktree, exit 0, fresh counts; also a source-level `@Test` count of the D&D modules
   against `origin/main`, listing any names gone.
5. Push the branch (never force); verify the remote sha.
6. Merging to `main` follows CLAUDE.md: CI green on the branch, Kotlin checkPack over the books and `npm run test:books`
   counts in the merge commit, `--no-ff`.
7. Comment on the slice's issue (edit a comment only by its id).
8. Last, once main's CI is green: close the slice's issue with a comment giving the merge sha and the counts (keep it open
   only if the coordinator says a follow-up is pending).
9. Reply in at most 3 lines.
