# `dnd.rulebook`

The classes of `com.yonatankarp.reroll.dnd.rulebook`, in `reroll-adapters/output/dnd-files`. Generated from the compiled classes by `./gradlew :reroll-tools:architecture:generate`, and checked by
`./gradlew check`; do not edit. How to read it:
[architecture.md, section 5](../../../../architecture.md#5-level-4-classes).

```mermaid
classDiagram
    class `Assembled` {
        <<sealed interface>>
    }
    class `Assembled.Built` {
        +rulebook: Rulebook
    }
    class `Assembled.Finding` {
        <<sealed interface>>
    }
    class `Assembled.Finding.ApartWithoutDefeat` {
        <<data>>
        +encounter: Encounter.Id
    }
    class `Assembled.Finding.BuildRefused` {
        <<data>>
        +finding: CharacterBuild.Finding
        +pregen: ContentId
    }
    class `Assembled.Finding.NotPlayed` {
        <<data>>
        +from: ContentId?
        +reference: ContentId
    }
    class `Assembled.Finding.OfTheRules` {
        <<data>>
        +finding: Rulebook.Finding
    }
    class `Assembled.Refused` {
        +findings: List#lt;Assembled.Finding#gt;
    }
    class `Classes` {
        +characterClass(id: ContentId, from: ContentId) CharacterClass?
        +offered: List#lt;CharacterClass#gt;
        +played: List#lt;CharacterClass#gt;
    }
    class `Feats` {
        +feat(id: ContentId, from: ContentId) Feat?
        +ofCategory(category: FeatEntry.Category) List#lt;Feat#gt;
    }
    class `Made`~T : Any~ {
        +of(id: ContentId, make: Function0#lt;T?#gt;) T?
    }
    class `Origins` {
        +background(id: ContentId, from: ContentId) Background?
        +backgrounds: List#lt;Background#gt;
        +playedBackgrounds: List#lt;Background#gt;
        +playedSpecies: List#lt;Species#gt;
        +species(id: ContentId, from: ContentId) Species?
        +species: List#lt;Species#gt;
    }
    class `Pregens` {
        +played: List#lt;Pregen#gt;
    }
    class `Shelf` {
        +backgrounds: LinkedHashMap#lt;ContentId, BackgroundEntry#gt;
        +classes: LinkedHashMap#lt;ContentId, ClassEntry#gt;
        +diseases: LinkedHashMap#lt;ContentId, Disease#gt;
        +environments: LinkedHashMap#lt;ContentId, Environment#gt;
        +equipment: LinkedHashMap#lt;ContentId, EquipmentEntry#gt;
        +feats: LinkedHashMap#lt;ContentId, FeatEntry#gt;
        +feature(id: ContentId, from: ContentId) Feature?
        +featureChecks: LinkedHashMap#lt;ContentId, FeatureCheck#gt;
        +features: LinkedHashMap#lt;ContentId, FeatureEntry#gt;
        +findings: List#lt;Assembled.Finding#gt;
        +listedSpell(id: ContentId) ListedSpell?
        +monsters: LinkedHashMap#lt;ContentId, MonsterEntry#gt;
        +notPlayed(reference: ContentId, from: ContentId?) Nothing?
        +playedSpell(id: ContentId) Spell?
        +pregens: LinkedHashMap#lt;ContentId, PregenEntry#gt;
        +species: LinkedHashMap#lt;ContentId, SpeciesEntry#gt;
        +spells: LinkedHashMap#lt;ContentId, SpellEntry#gt;
        +subclasses: LinkedHashMap#lt;ContentId, SubclassEntry#gt;
        +unplayed: Set#lt;ContentId#gt;
    }
    `Assembled.Finding` <|.. `Assembled.Finding.ApartWithoutDefeat`
    `Assembled.Finding` <|.. `Assembled.Finding.BuildRefused`
    `Assembled.Finding` <|.. `Assembled.Finding.NotPlayed`
    `Assembled.Finding` <|.. `Assembled.Finding.OfTheRules`
    `Assembled` <|.. `Assembled.Built`
    `Assembled` <|.. `Assembled.Refused`
    `Assembled.Refused` --> `Assembled.Finding` : findings
    `Classes` --> `Feats` : feats
    `Classes` --> `Made` : made
    `Classes` --> `Shelf` : shelf
    `Feats` --> `Made` : made
    `Feats` --> `Shelf` : shelf
    `Origins` --> `Feats` : feats
    `Origins` --> `Made` : madeBackgrounds, madeSpecies
    `Origins` --> `Shelf` : shelf
    `Pregens` --> `Classes` : classes
    `Pregens` --> `Feats` : feats
    `Pregens` --> `Origins` : origins
    `Pregens` --> `Shelf` : shelf
    `Shelf` --> `Assembled.Finding` : findings
```
