# Spec: Kotlin: keep the story and manifest fields only the UI reads

| | |
|---|---|
| Ticket | `t-mxx2pxzc-f948` |
| State | approved |
| Versions | 1 |

## Spec

## Problem
The Kotlin game reads adventures and plugin manifests but throws away the fields no rule uses: a secret's `truth` and `spoilerTerms`, an NPC's `name`, `pronouns` and `motive`, a faction's `name` and `goal`, a clock's `label`, and the manifest's `distribution`. The screens that need them can't be built while the content model drops them. That includes the people of a scene (#233), the journal, and the adventure menu's source mark. The engine tracker that listed them as "Later" (#236, `kotlin/docs/engine-slices.md` 14.5, "What only the UI reads") is closed, so nothing else will bring them back (parity audit rows A5, A7). The owner chose to keep every one of these fields; none is recorded as dropped.

## Requirements
R1. **Secrets.** When the Kotlin game loads an adventure, each secret keeps its `truth` (a non-empty string) and its `spoilerTerms` (a list of non-empty strings, empty when the YAML leaves it out). Both are part of the loaded story model.

R2. **NPCs.** Each NPC keeps its `name`, `pronouns` and `motive`, each a non-empty string. These sit next to the rule fields Kotlin already keeps (attitude, knows, stats id).

R3. **Factions and clocks.** Each faction keeps its `name` and `goal`, each a non-empty string. Each clock keeps its `label`, a non-empty string. These sit next to the ids, maximums and thresholds Kotlin already keeps.

R4. **Manifest distribution.** Every plugin manifest keeps its `distribution`, which is exactly one of `shipped` or `private`.

R5. **Validation matches the TypeScript schema.**
- These fields are required: secret `truth`, NPC `name`, `pronouns` and `motive`, faction `name` and `goal`, clock `label`, and manifest `distribution`.
- A required field that is missing, empty, or of the wrong type makes the load fail.
- A `distribution` value other than `shipped` or `private` makes the load fail.
- An empty string inside `spoilerTerms` makes the load fail.
- The failure uses the same channel as other content errors. It names the plugin or adventure, the item (by id), and the field.

R6. **Text is kept exactly.** Kept strings are stored as written: same case, same punctuation, and no trimming beyond what the Kotlin reader already does for other content strings. `spoilerTerms` keeps its order.

R7. **Nothing else changes.** Rules, story effects, combat and the outcome of play don't change because these fields are now kept.
- Existing save behaviour doesn't change. These are content fields, not events, so no event or save payload gains them.
- Adventures that load today still load, including every shipped adventure and every book adventure. Those adventures already carry these fields, because the TypeScript schema requires them.

R8. **Each field has a named consumer.** For each field, the "What only the UI reads" entry in `kotlin/docs/engine-slices.md` (section 14.5) is updated to say the field is now kept and to name the screen or seam that will show or use it:
- secret `truth`: the journal entry for a secret, shown once the player has found its clues.
- secret `spoilerTerms`: the spoiler check on generated or prepared narration, which must not leak a term early.
- NPC `name` and `pronouns`: the people of a scene (#233) and lines that refer to the NPC.
- NPC `motive`: the NPC's journal entry and narration.
- faction `name` and `goal`, and clock `label`: a faction and clock tracker in the journal, for example "The cult's ritual: 3 of 6".
- manifest `distribution`: the adventure menu's source mark (shipped or from the player's own book), and the check that shipped content and public packs hold only `shipped` plugins.

  No field from this list is recorded as dropped.

R9. **Reader tests.** Each kept field has a reader test that loads content holding it and checks the loaded value. Each required field also has a test that a missing or empty value is rejected as R5 describes. Tests use the shipped adventures or test fixtures. They never use book content.

## Acceptance criteria
AC1. Given the shipped `haunted-house` adventure, when Kotlin loads it, then the secret whose `spoilerTerms` are `[drowned brother, her brother, caretaker's brother]` has exactly those three terms in that order, and its `truth` equals the string in the YAML.

AC2. Given a secret with no `spoilerTerms` key, when loaded, then its spoiler terms are an empty list and the load succeeds.

AC3. Given an NPC with `name`, `pronouns` and `motive` in the YAML, when loaded, then the loaded NPC returns those three strings unchanged, and its attitude, knows and stats id are the same as before this change.

AC4. Given an NPC with no `pronouns`, or with `motive: ""`, when loaded, then loading fails with an error that names the adventure, the NPC id and the field.

AC5. Given a faction with `name`, `goal` and a clock with `label`, when loaded, then all three strings are kept unchanged, and the clock's max and thresholds still load as before.

AC6. Given a clock with no `label`, or a faction with no `name` or no `goal`, when loaded, then loading fails with an error that names the item and the field.

AC7. Given a secret with no `truth`, or with an empty string in `spoilerTerms`, when loaded, then loading fails with an error that names the secret and the field.

AC8. Given a manifest with `distribution: shipped`, and another with `distribution: private`, when loaded, then each manifest reports that value.

AC9. Given a manifest with no `distribution`, or with `distribution: public`, when loaded, then loading fails with an error that names the plugin and the field.

AC10. Given every shipped adventure and every book adventure, when loaded by Kotlin after this change, then all load without error. This is checked locally with `books/` for the book ones.

AC11. Given a golden or recorded play of a shipped adventure, when replayed after this change, then the results are identical to before.

AC12. `kotlin/docs/engine-slices.md` section 14.5 lists each field from R8 as kept, with its named screen or seam, and lists none as dropped.

## Non-goals
- Building the screens or seams named in R8: the journal secret and faction views, the scene's people (#233), the menu source mark, the spoiler check, and the shipped-content check. This change only keeps the data and names its consumer.
- The manifest `edition` field, which #263 covers.
- Other story fields not listed in the issue, such as scene titles, blurbs, companions and art.
- Any change to the TypeScript code.
- Any change to book content.
- Any save format change or migration.

## Open questions
None
