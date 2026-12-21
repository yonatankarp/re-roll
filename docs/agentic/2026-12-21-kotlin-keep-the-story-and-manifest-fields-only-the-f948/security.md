# Security review: Kotlin: keep the story and manifest fields only the UI reads

| | |
|---|---|
| Ticket | `t-mxx2pxzc-f948` |
| Rounds | 1 |

## Round 1: passed

2026-12-21 18:59:38 UTC · strong (high), opus

No security problems; safe to ship. The change keeps story and manifest fields that were already read and checked (secret truth and spoiler terms, NPC, faction and clock text, manifest distribution) and puts the item's id at the front of content errors. It adds no file, network, process or permission access, and "secret" here means a story secret, not a credential.

### Trigger

- path kotlin/reroll-domain/story/src/commonMain/kotlin/com/yonatankarp/reroll/story/scene/Secret.kt
- path kotlin/reroll-domain/story/src/commonTest/kotlin/com/yonatankarp/reroll/story/scene/SecretTest.kt
- kotlin/docs/engine-slices.md: -  asset", `ambience`, NPC names, clock labels, faction names, secrets' truths, `Option.hidden`, the companions in
- kotlin/docs/engine-slices.md: +    - a secret's `truth`: the journal entry for a secret, shown once the player has found its clues.
- kotlin/docs/engine-slices.md: +    - a secret's `spoilerTerms`: the spoiler check on generated or prepared narration, which must not leak a term
- kotlin/reroll-adapters/output/content-yaml/src/commonMain/kotlin/com/yonatankarp/reroll/yaml/adventure/Cast.kt: -        done { Npc(Npc.Id(id.read), attitude.read, knows.read.map(Secret::Id), statsId.read) }
- kotlin/reroll-adapters/output/content-yaml/src/commonMain/kotlin/com/yonatankarp/reroll/yaml/adventure/Cast.kt: +            val known = knows.read.map(Secret::Id)
- kotlin/reroll-adapters/output/content-yaml/src/commonMain/kotlin/com/yonatankarp/reroll/yaml/adventure/Cast.kt: -    /** A secret and its clues. Its truth and the words that would give it away are for the screen. */
- kotlin/reroll-adapters/output/content-yaml/src/commonMain/kotlin/com/yonatankarp/reroll/yaml/adventure/Cast.kt: +    /** A secret and its clues, with its truth and the words that would give it away, as written. */
- kotlin/reroll-adapters/output/content-yaml/src/commonMain/kotlin/com/yonatankarp/reroll/yaml/adventure/Cast.kt: -        done { Secret(Secret.Id(id.read), clues.read) }

No findings.
