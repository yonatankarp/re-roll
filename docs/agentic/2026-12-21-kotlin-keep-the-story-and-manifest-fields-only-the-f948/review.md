# Review: Kotlin: keep the story and manifest fields only the UI reads

| | |
|---|---|
| Ticket | `t-mxx2pxzc-f948` |
| Rounds | 1 |

## Round 1: passed

2026-12-21 18:59:29 UTC · strong (high), opus

The change does what the spec and the approved Kotlin plan ask. Secret `truth` and `spoilerTerms`, NPC `name`, `pronouns` and `motive`, faction `name` and `goal`, clock `label`, and manifest `distribution` are now kept in the domain model. Each has a reader test for the kept value and for its rejection, and errors now name the item's id next to the field. Section 14.5 of engine-slices.md lists every field as kept, with its consumer, and none as dropped. The reader already validated these fields; the change only keeps the values, so content that loaded before still loads.

### Acceptance criteria

- ✓ **AC1**: ShippedStoriesTest `the haunted house keeps what its drowned brother secret says` reads plugins/adventures/haunted-house/secrets.yaml. The last secret's truth and its three spoiler terms, in order, match the YAML at lines 8 and 9.
- ✓ **AC2**: StoryKeptTest `a secret keeps its truth and its spoiler terms in order`: the secret `door` has no spoilerTerms and gets an empty list. Cast.secret defaults the field to emptyList().
- ✓ **AC3**: StoryKeptTest `an NPC keeps its name pronouns and motive beside what the rules read` checks ' Ada ' (leading and trailing spaces kept), She/Her and 'Go, now!', along with attitude, knows and statsId.
- ✓ **AC4**: StoryKeptTest `a missing or empty part of an NPC is told with its id` expects Issue("a", "<adventure>/npcs.yaml", "guide: 0.pronouns: missing...") and "guide: 0.motive: must be at least 1 character long". The issue names the adventure, the NPC id and the field.
- ✓ **AC5**: StoryKeptTest `a faction keeps its name and goal and a clock its label` checks name, goal, label and max. Assembly.kt passes clock.label, draft.name and draft.goal into the domain model, and max and thresholds are computed as before.
- ✓ **AC6**: StoryKeptTest `a missing part of a faction or clock is told with its id` expects "sea: 0.name", "sea: 0.goal" and "sea/tide: 0.clocks.0.label". The ids come from StoryDrafts.factionOrClockId.
- ✓ **AC7**: StoryKeptTest `a missing truth or an empty spoiler term is told with the secrets id` expects "well: 0.truth: missing" and "well: 0.spoilerTerms.0: must be at least 1 character long".
- ✓ **AC8**: ManifestDistributionTest: a rules manifest written as shipped reads as Distribution.Shipped and one written as private reads as Distribution.Private. A world manifest keeps Private. ManifestReader builds PluginManifest and ManifestRead.World with the distribution.
- ✓ **AC9**: The existing ManifestPatternTest covers `distribution: public`, `distribution: 1` and a missing distribution, each giving the flaw "distribution: must be one of". ScanCopiesTest shows the issue carries the plugin id. ManifestReader now refuses the manifest when distribution is null.
- ✓ **AC10**: The checks that pass include the shipped-adventure load tests, such as ShippedStoriesTest. Validation is the same as before: the fields were already required with Read.text(least = 1), and only the kept values are new. Book adventures are left to the local checkPack run with books/.
- ✓ **AC11**: No rule, effect or event code changed. The test-kit fixtures HauntedHouse and GoblinAmbush only gain the new constructor arguments, and the replay and golden tests pass unchanged.
- ✓ **AC12**: In section 14.5 of kotlin/docs/engine-slices.md, the "What only the UI reads" entry drops these fields from the list still owed. A "Kept in the content model" sub-list names each field with the consumer from R8, and none is listed as dropped.

### Planned tests

- ✓ **haunted-house spoiler terms (AC1)**: ShippedStoriesTest `the haunted house keeps what its drowned brother secret says`
- ✓ **missing spoilerTerms gives empty list (AC2)**: StoryKeptTest `a secret keeps its truth and its spoiler terms in order` (secret `door`)
- ✓ **NPC fields kept (AC3)**: StoryKeptTest `an NPC keeps its name pronouns and motive beside what the rules read`
- ✓ **faction and clock fields kept (AC5)**: StoryKeptTest `a faction keeps its name and goal and a clock its label`
- ✓ **shipped and private both load (AC8)**: ManifestDistributionTest, both tests
- ✓ **NPC field missing or empty rejected (AC4)**: StoryKeptTest `a missing or empty part of an NPC is told with its id`, plus the updated StoryItemsTest NPC expectations
- ✓ **faction or clock field missing rejected (AC6)**: StoryKeptTest `a missing part of a faction or clock is told with its id`
- ✓ **secret truth missing or empty spoiler term rejected (AC7)**: StoryKeptTest `a missing truth or an empty spoiler term is told with the secrets id`
- ✓ **distribution missing or public rejected (AC9)**: The existing ManifestPatternTest cases for public, 1 and a missing distribution still pass, and ManifestReader now refuses the manifest on them.

### Suggestions

- **KDoc is reflowed badly after the distribution clause was added** (`kotlin/reroll-domain/kernel/src/commonMain/kotlin/com/yonatankarp/reroll/kernel/plugin/PluginManifest.kt`): The comment now breaks after "and the" and carries on in a short line, "plugins that must load before it". Reflowing the paragraph would make it read cleanly. Nothing breaks because of this.
- **AC10 for book adventures relies on the local checkPack run before merging** (`kotlin/reroll-adapters/output/content-yaml/src/jvmTest/kotlin/com/yonatankarp/reroll/yaml/adventure/StoryKeptTest.kt`): The reader already required every one of these fields before this change, so book adventures load as they did. Still, CI never sees books/, so the merge commit should record the local `checkPack` run with books/ that CLAUDE.md asks for.
