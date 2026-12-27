# `yaml.adventure`

The classes of `com.yonatankarp.reroll.yaml.adventure`, in `reroll-adapters/output/content-yaml`. Generated from the compiled classes by `./gradlew :reroll-tools:architecture:generate`, and checked by
`./gradlew check`; do not edit. How to read it:
[architecture.md, section 5](../../../../architecture.md#5-level-4-classes).

```mermaid
classDiagram
    class `BeatDraft` {
        +beat: Function2#lt;Yaml?, String, Got#lt;BeatDraft#gt;#gt;$
        +condition: ConditionDraft?
        +id: Beat.Id
        +scene: Scene.Id
        +weight: Int
    }
    class `Cast` {
        <<object>>
        +npc: Function2#lt;Yaml?, String, Got#lt;NpcDraft#gt;#gt;
        +secret: Function2#lt;Yaml?, String, Got#lt;Secret#gt;#gt;
    }
    class `ChoiceDraft` {
        +act: ChoiceDraft.Act
        +choice: Function2#lt;Yaml?, String, Got#lt;ChoiceDraft#gt;#gt;$
        +condition: ConditionDraft?
        +id: Choice.Id?
        +label: String
    }
    class `ChoiceDraft.Act` {
        <<sealed interface>>
    }
    class `ChoiceDraft.Act.Check` {
        +check: Yaml
        +results: List#lt;Pair#lt;String, List#lt;EffectDraft#gt;#gt;#gt;
    }
    class `ChoiceDraft.Act.Effects` {
        +effects: List#lt;EffectDraft#gt;
    }
    class `ChoicePart`~out E : SystemEffect, out P : SystemPredicate, out C : Check~ {
        <<sealed interface>>
    }
    class `ChoicePart.Checked`~out E : SystemEffect, out P : SystemPredicate, out C : Check~ {
        +check: C?
        +condition: Condition#lt;P#gt;?
        +id: Choice.Id?
        +label: String
        +results: Map#lt;Outcomes.Name, Effects#lt;E#gt;#gt;
    }
    class `ChoicePart.Direct`~out E : SystemEffect, out P : SystemPredicate~ {
        +choice: Choice.Direct#lt;E, P#gt;
    }
    class `ConditionDraft` {
        <<sealed interface>>
        +condition: Function2#lt;Yaml?, String, Got#lt;ConditionDraft#gt;#gt;$
    }
    class `ConditionDraft.AllOf` {
        +leaves: List#lt;ConditionDraft.Leaf#gt;
    }
    class `ConditionDraft.AnyOf` {
        +leaves: List#lt;ConditionDraft.Leaf#gt;
    }
    class `ConditionDraft.Leaf` {
        <<sealed interface>>
    }
    class `ConditionDraft.Leaf.Story` {
        +leaf: Condition.Leaf#lt;Nothing#gt;
    }
    class `ConditionDraft.Leaf.System` {
        +args: Yaml
        +name: String
    }
    class `ConditionDraft.One` {
        +leaf: ConditionDraft.Leaf
    }
    class `EffectDraft` {
        <<sealed interface>>
        +effects: Function2#lt;Yaml?, String, Got#lt;List#lt;EffectDraft#gt;#gt;#gt;$
    }
    class `EffectDraft.Story` {
        +effect: StoryEffect#lt;Nothing#gt;
    }
    class `EffectDraft.System` {
        +args: Yaml
        +name: String
    }
    class `EncounterDraft`~out N : Encounter~ {
        +encounter: N
        +library: List#lt;String#gt;
        +notPlayed: List#lt;NotPlayedYet#gt;
        +onDefeat: List#lt;EffectDraft#gt;?
        +onFlee: List#lt;EffectDraft#gt;?
        +onVictory: List#lt;EffectDraft#gt;?
        +read(value: Yaml, at: String, encounter: Function1#lt;Yaml.Mapping, Decoded#lt;N#gt;#gt;)$ Got#lt;EncounterDraft#lt;N#gt;#gt;
    }
    class `FactionDraft` {
        +clocks: List#lt;FactionDraft.ClockDraft#gt;
        +faction: Function2#lt;Yaml?, String, Got#lt;FactionDraft#gt;#gt;$
        +goal: String
        +id: Faction.Id
        +name: String
    }
    class `FactionDraft.ClockDraft` {
        +id: Clock.Id
        +label: String
        +max: Int
        +thresholds: List#lt;Pair#lt;Int, List#lt;EffectDraft#gt;#gt;#gt;
    }
    class `Fields` {
        +defaulted(key: String, default: T, reads: Function2#lt;Yaml?, String, Got#lt;T#gt;#gt;) Got#lt;T#gt;
        +done(rule: Function0#lt;Problem?#gt;, value: Function0#lt;T#gt;) Got#lt;T#gt;
        +known(key: String) Unit
        +optional(key: String, reads: Function2#lt;Yaml?, String, Got#lt;T#gt;#gt;) Got#lt;T?#gt;
        +required(key: String, reads: Function2#lt;Yaml?, String, Got#lt;T#gt;#gt;) Got#lt;T#gt;
        +written(key: String) Yaml?
    }
    class `Got`~out T~ {
        <<sealed interface>>
        +flaws: List#lt;Flaw#gt;
    }
    class `Got.Flawed` {
        +flaws: List#lt;Flaw#gt;
    }
    class `Got.Value`~out T~ {
        +flaws: List#lt;Flaw#gt;
        +value: T
    }
    class `Info` {
        +info: Function2#lt;Yaml?, String, Got#lt;Info#gt;#gt;$
        +map: MapDraft?
        +party: Party
        +resources: Map#lt;ResourceId, Int#gt;
        +startScene: Scene.Id
    }
    class `MapDraft` {
        +map: Function2#lt;Yaml?, String, Got#lt;MapDraft#gt;#gt;$
        +picture: String
        +pins: List#lt;Adventure.Pin#gt;
    }
    class `NpcDraft` {
        +library: List#lt;String#gt;
        +npc: Npc
    }
    class `Read` {
        <<object>>
        +anything: Function2#lt;Yaml?, String, Got#lt;Yaml#gt;#gt;
        +either(ways: Array#lt;out Function2#lt;Yaml?, String, Got#lt;T#gt;#gt;#gt;) Function2#lt;Yaml?, String, Got#lt;T#gt;#gt;
        +library: Function2#lt;Yaml?, String, Got#lt;List#lt;String#gt;#gt;#gt;
        +list(least: Int, item: Function2#lt;Yaml?, String, Got#lt;T#gt;#gt;) Function2#lt;Yaml?, String, Got#lt;List#lt;T#gt;#gt;#gt;
        +map(read: Function1#lt;Fields, Got#lt;T#gt;#gt;) Function2#lt;Yaml?, String, Got#lt;T#gt;#gt;
        +ofKind(kinds: Map#lt;String, Function1#lt;Fields, Got#lt;T#gt;#gt;#gt;) Function2#lt;Yaml?, String, Got#lt;T#gt;#gt;
        +parsed(problem: Problem, check: Function1#lt;String, T?#gt;) Function2#lt;Yaml?, String, Got#lt;T#gt;#gt;
        +record(named: Function1#lt;String, Boolean#gt;, item: Function2#lt;Yaml?, String, Got#lt;T#gt;#gt;) Function2#lt;Yaml?, String, Got#lt;List#lt;Pair#lt;String, T#gt;#gt;#gt;#gt;
        +slug: Function2#lt;Yaml?, String, Got#lt;Slug#gt;#gt;
        +text(least: Int, words: Boolean) Function2#lt;Yaml?, String, Got#lt;String#gt;#gt;
        +truth: Function2#lt;Yaml?, String, Got#lt;Boolean#gt;#gt;
        +whole(least: Int?, most: Int?, positive: Boolean) Function2#lt;Yaml?, String, Got#lt;Int#gt;#gt;
        +word(words: List#lt;String#gt;) Function2#lt;Yaml?, String, Got#lt;String#gt;#gt;
    }
    class `SceneDraft` {
        +ambience: Ambience?
        +art: Function2#lt;Yaml?, String, Got#lt;String#gt;#gt;$
        +art: String?
        +choices: List#lt;ChoiceDraft#gt;
        +id: Scene.Id
        +library: List#lt;String#gt;
        +present: List#lt;Npc.Id#gt;
        +rest: Boolean
        +scene: Function2#lt;Yaml?, String, Got#lt;SceneDraft#gt;#gt;$
        +text: String
        +textVariants: List#lt;Pair#lt;ConditionDraft, String#gt;#gt;
        +title: String?
    }
    class `SceneLinks`~out C : Check~ {
        +checks: List#lt;C#gt;
        +named: List#lt;ContentId#gt;
        +written: List#lt;String#gt;
    }
    class `ScenePart`~out E : SystemEffect, out P : SystemPredicate, out C : Check~ {
        +choices: List#lt;ChoicePart#lt;E, P, C#gt;#gt;
        +id: Scene.Id
        +rest: Boolean
        +scene(check: Function1#lt;C?, K?#gt;) Scene#lt;E, P, K#gt;?
        +text: String
        +textVariants: List#lt;Scene.TextVariant#lt;P#gt;#gt;
    }
    class `StoryDrafts`~out N : Encounter~ {
        +beats: List#lt;BeatDraft#gt;
        +encounters: List#lt;EncounterDraft#lt;N#gt;#gt;
        +factions: List#lt;FactionDraft#gt;
        +findings: List#lt;StoryRead.Finding#gt;
        +info: Info?
        +npcs: List#lt;NpcDraft#gt;
        +of(documents: Map#lt;StoryFile, Yaml?#gt;, encounter: Function1#lt;Yaml.Mapping, Decoded#lt;N#gt;#gt;)$ StoryDrafts#lt;N#gt;
        +scenes: List#lt;SceneDraft#gt;
        +secrets: List#lt;Secret#gt;
        +variants: List#lt;VariantDraft#gt;
    }
    class `StoryFile` {
        <<enum>>
        Adventure
        Scenes
        Npcs
        Factions
        Secrets
        Encounters
        Variants
        Beats
        +fileName: String
        +named(file: String)$ StoryFile?
        +word: String
    }
    class `StoryFiles`~out E : SystemEffect, out P : SystemPredicate, out C : Check, out N : Encounter~ {
        <<interface>>
        +check(check: Yaml)* Decoded#lt;C#gt;
        +effect(name: String, args: Yaml)* Decoded#lt;E#gt;?
        +encounter(encounter: Yaml.Mapping)* Decoded#lt;N#gt;
        +predicate(name: String, args: Yaml)* Decoded#lt;P#gt;?
        +weighed(encounter: N, entry: Function1#lt;ContentId, ContentEntry?#gt;) List#lt;NotPlayedYet#gt;
    }
    class `StoryRead`~out E : SystemEffect, out P : SystemPredicate, out C : Check, out N : Encounter~ {
        <<sealed interface>>
        +references: List#lt;ContentId#gt;
    }
    class `StoryRead.Built`~out E : SystemEffect, out P : SystemPredicate, out C : Check, out N : Encounter~ {
        +adventure: Adventure#lt;E, P, C, N#gt;
        +encounters: List#lt;N#gt;
        +links: Map#lt;Scene.Id, SceneLinks#lt;C#gt;#gt;
        +map: String?
        +notPlayed: List#lt;StoryRead.NotPlayed#gt;
        +references: List#lt;ContentId#gt;
        +scenes: List#lt;SceneDraft#gt;
    }
    class `StoryRead.Finding` {
        <<sealed interface>>
        +file: StoryFile
        +message: String
    }
    class `StoryRead.Finding.AboveMax` {
        <<data>>
        +clock: Clock.Id
        +file: StoryFile
        +message: String
        +value: Int
    }
    class `StoryRead.Finding.BeatsTooHeavy` {
        <<data object>>
        +file: StoryFile
        +message: String
    }
    class `StoryRead.Finding.BlankResult` {
        <<data>>
        +file: StoryFile
        +message: String
        +name: String
        +scene: Scene.Id
    }
    class `StoryRead.Finding.CheckRefused` {
        <<data>>
        +file: StoryFile
        +flaw: Flaw
        +message: String
        +scene: Scene.Id
    }
    class `StoryRead.Finding.ChoiceTwice` {
        <<data>>
        +choice: String
        +file: StoryFile
        +message: String
        +scene: Scene.Id
    }
    class `StoryRead.Finding.Malformed` {
        <<data>>
        +file: StoryFile
        +flaw: Flaw
        +item: String?
        +message: String
    }
    class `StoryRead.Finding.MissingArt` {
        <<data>>
        +art: String
        +file: StoryFile
        +message: String
        +scene: Scene.Id
    }
    class `StoryRead.Finding.MissingMap` {
        <<data>>
        +art: String
        +file: StoryFile
        +message: String
    }
    class `StoryRead.Finding.NoScenes` {
        <<data object>>
        +file: StoryFile
        +message: String
    }
    class `StoryRead.Finding.NoSuchEffect` {
        <<data>>
        +file: StoryFile
        +message: String
        +name: String
        +system: PluginId
    }
    class `StoryRead.Finding.NoSuchPredicate` {
        <<data>>
        +file: StoryFile
        +message: String
        +name: String
        +system: PluginId
    }
    class `StoryRead.Finding.NotAList` {
        <<data>>
        +file: StoryFile
        +message: String
    }
    class `StoryRead.Finding.PartRefused` {
        <<data>>
        +file: StoryFile
        +flaw: Flaw
        +message: String
        +name: String
    }
    class `StoryRead.Finding.Story` {
        <<data>>
        +file: StoryFile
        +finding: Finding
        +message: String
    }
    class `StoryRead.Finding.VariantTooHeavy` {
        <<data>>
        +file: StoryFile
        +message: String
        +variant: Variant.Id
    }
    class `StoryRead.NotPlayed` {
        <<data>>
        +file: StoryFile
        +piece: NotPlayedYet
    }
    class `StoryRead.Refused` {
        +findings: List#lt;StoryRead.Finding#gt;
        +references: List#lt;ContentId#gt;
    }
    class `Unchecked` {
        <<data object>>
    }
    class `VariantDraft` {
        +id: Variant.Id
        +options: List#lt;Pair#lt;Int, List#lt;EffectDraft#gt;#gt;#gt;
        +variant: Function2#lt;Yaml?, String, Got#lt;VariantDraft#gt;#gt;$
    }
    `Check` <|.. `Unchecked`
    `ChoiceDraft.Act` <|.. `ChoiceDraft.Act.Check`
    `ChoiceDraft.Act` <|.. `ChoiceDraft.Act.Effects`
    `ChoicePart` <|.. `ChoicePart.Checked` : ChoicePart#lt;E, P, C#gt;
    `ChoicePart` <|.. `ChoicePart.Direct` : ChoicePart#lt;E, P, Nothing#gt;
    `ConditionDraft.Leaf` <|.. `ConditionDraft.Leaf.Story`
    `ConditionDraft.Leaf` <|.. `ConditionDraft.Leaf.System`
    `ConditionDraft` <|.. `ConditionDraft.AllOf`
    `ConditionDraft` <|.. `ConditionDraft.AnyOf`
    `ConditionDraft` <|.. `ConditionDraft.One`
    `EffectDraft` <|.. `EffectDraft.Story`
    `EffectDraft` <|.. `EffectDraft.System`
    `Got` <|.. `Got.Flawed` : Got#lt;Nothing#gt;
    `Got` <|.. `Got.Value` : Got#lt;T#gt;
    `StoryRead.Finding` <|.. `StoryRead.Finding.AboveMax`
    `StoryRead.Finding` <|.. `StoryRead.Finding.BeatsTooHeavy`
    `StoryRead.Finding` <|.. `StoryRead.Finding.BlankResult`
    `StoryRead.Finding` <|.. `StoryRead.Finding.CheckRefused`
    `StoryRead.Finding` <|.. `StoryRead.Finding.ChoiceTwice`
    `StoryRead.Finding` <|.. `StoryRead.Finding.Malformed`
    `StoryRead.Finding` <|.. `StoryRead.Finding.MissingArt`
    `StoryRead.Finding` <|.. `StoryRead.Finding.MissingMap`
    `StoryRead.Finding` <|.. `StoryRead.Finding.NoScenes`
    `StoryRead.Finding` <|.. `StoryRead.Finding.NoSuchEffect`
    `StoryRead.Finding` <|.. `StoryRead.Finding.NoSuchPredicate`
    `StoryRead.Finding` <|.. `StoryRead.Finding.NotAList`
    `StoryRead.Finding` <|.. `StoryRead.Finding.PartRefused`
    `StoryRead.Finding` <|.. `StoryRead.Finding.Story`
    `StoryRead.Finding` <|.. `StoryRead.Finding.VariantTooHeavy`
    `StoryRead` <|.. `StoryRead.Built` : StoryRead#lt;E, P, C, N#gt;
    `StoryRead` <|.. `StoryRead.Refused` : StoryRead#lt;Nothing, Nothing, Nothing, Nothing#gt;
    `BeatDraft` --> `ConditionDraft` : condition
    `Cast` --> `Got` : clue, npc, secret
    `Cast` --> `NpcDraft` : npc
    `ChoiceDraft.Act.Check` --> `EffectDraft` : results
    `ChoiceDraft.Act.Effects` --> `EffectDraft` : effects
    `ChoiceDraft` *-- `ChoiceDraft.Act` : act
    `ChoiceDraft` --> `ConditionDraft` : condition
    `ConditionDraft.AllOf` --> `ConditionDraft.Leaf` : leaves
    `ConditionDraft.AnyOf` --> `ConditionDraft.Leaf` : leaves
    `ConditionDraft.One` --> `ConditionDraft.Leaf` : leaf
    `EncounterDraft` --> `EffectDraft` : onDefeat, onFlee, onVictory
    `FactionDraft.ClockDraft` --> `EffectDraft` : thresholds
    `FactionDraft` *-- `FactionDraft.ClockDraft` : clocks
    `Info` --> `MapDraft` : map
    `Read` --> `Got` : anything, library, slug, truth
    `SceneDraft` --> `ChoiceDraft` : choices
    `SceneDraft` --> `ConditionDraft` : textVariants
    `ScenePart` --> `ChoicePart` : choices
    `StoryDrafts` --> `BeatDraft` : beats
    `StoryDrafts` --> `EncounterDraft` : encounters
    `StoryDrafts` --> `FactionDraft` : factions
    `StoryDrafts` --> `Info` : info
    `StoryDrafts` --> `NpcDraft` : npcs
    `StoryDrafts` --> `SceneDraft` : scenes
    `StoryDrafts` --> `StoryRead.Finding` : findings
    `StoryDrafts` --> `VariantDraft` : variants
    `StoryRead.Built` --> `SceneDraft` : scenes
    `StoryRead.Built` --> `SceneLinks` : links
    `StoryRead.Built` --> `StoryRead.NotPlayed` : notPlayed
    `StoryRead.Finding.AboveMax` --> `StoryFile` : file
    `StoryRead.Finding.BeatsTooHeavy` --> `StoryFile` : file
    `StoryRead.Finding.BlankResult` --> `StoryFile` : file
    `StoryRead.Finding.CheckRefused` --> `StoryFile` : file
    `StoryRead.Finding.ChoiceTwice` --> `StoryFile` : file
    `StoryRead.Finding.Malformed` --> `StoryFile` : file
    `StoryRead.Finding.MissingArt` --> `StoryFile` : file
    `StoryRead.Finding.MissingMap` --> `StoryFile` : file
    `StoryRead.Finding.NoScenes` --> `StoryFile` : file
    `StoryRead.Finding.NoSuchEffect` --> `StoryFile` : file
    `StoryRead.Finding.NoSuchPredicate` --> `StoryFile` : file
    `StoryRead.Finding.NotAList` --> `StoryFile` : file
    `StoryRead.Finding.PartRefused` --> `StoryFile` : file
    `StoryRead.Finding.Story` --> `StoryFile` : file
    `StoryRead.Finding.VariantTooHeavy` --> `StoryFile` : file
    `StoryRead.Finding` --> `StoryFile` : file
    `StoryRead.NotPlayed` --> `StoryFile` : file
    `StoryRead.Refused` --> `StoryRead.Finding` : findings
    `VariantDraft` --> `EffectDraft` : options
```
