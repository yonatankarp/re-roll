# `importer.dnd`

The classes of `com.yonatankarp.reroll.importer.dnd`, in `reroll-tools/importer-dnd`. Generated from the compiled classes by `./gradlew :reroll-tools:architecture:generate`, and checked by
`./gradlew check`; do not edit. How to read it:
[architecture.md, section 5](../../../architecture.md#5-level-4-classes).

```mermaid
classDiagram
    class `AbilityIncrease` {
        <<sealed interface>>
    }
    class `AbilityIncrease.Raises` {
        <<data>>
        +abilities: List#lt;String#gt;
    }
    class `AbilityIncrease.Unread` {
        <<data object>>
    }
    class `ActionReader` {
        <<interface>>
        +read(text: String, left: List#lt;String#gt;)* ParsedAction?
    }
    class `BookFeature` {
        +headingId: String
        +level: Double?
        +name: String
        +optionOf: String?
        +slug: String
        +subclass: String
        +text: String
    }
    class `BookHeading` {
        <<data>>
        +attributes: String
        +end: Int
        +id: String
        +start: Int
        +tag: Int
        +title: String
    }
    class `BookSubclass` {
        +castingTable: List#lt;CastingLevel#gt;
        +className: String
        +features: List#lt;BookFeature#gt;
        +name: String
        +older: Boolean
    }
    class `Boon` {
        +effects: List#lt;Value#gt;
        +left: List#lt;String#gt;
        +targeting: Value
    }
    class `Caster` {
        +dc: Double?
        +level: Double?
        +mod: Double?
        +toHit: Double?
    }
    class `CastingLevel` {
        +level: Double
        +scaling: Value.Mapping
        +slots: Value.Sequence
    }
    class `ClassChapter` {
        +features: List#lt;BookFeature#gt;
        +levelTable: String
        +name: String
        +spellTables: List#lt;String#gt;
        +subclassFeatures: List#lt;BookFeature#gt;
        +traits: Map#lt;String, String#gt;
    }
    class `DndImportSystem` {
        +id: String
        +importKinds: Map#lt;String, ImportKind#lt;*#gt;#gt;
        +parsers: Map#lt;String, HtmlParser#gt;
        +refusals(folder: String, entry: Value) List#lt;String#gt;
    }
    class `Elsewhere` {
        <<data>>
        +book: String
        +file: String
        +heading: String
    }
    class `EncodingsReport` {
        +lines: List#lt;String#gt;
        +problems: Int
    }
    class `EntryOption` {
        +name: String
        +text: String
    }
    class `EvalRun` {
        +draftOf: Function1#lt;String, Value.Mapping?#gt;
        +handEncoded: List#lt;Pair#lt;String, Value.Mapping#gt;#gt;
        +listed: List#lt;String#gt;
        +seconds: Double
        +split: SplitSources#lt;out ImportSource#gt;
        +summary: SourceSummary
    }
    class `Granting` {
        +id: String
        +levels: List#lt;List#lt;String#gt;#gt;
        +ofClass: String?
    }
    class `Guard` {
        +effect: Value.Mapping
        +left: String?
        +melee: Boolean
    }
    class `Handbook` {
        +features: List#lt;BookFeature#gt;
        +subclasses: List#lt;BookSubclass#gt;
    }
    class `ImportCommand` {
        <<enum>>
        Library
        Srd
        Parse
        Extract
        Split
        Draft
        Approve
        Glossary
        World
        Eval
        Webp
        +arguments: String
        +word: String
    }
    class `ImportCommandLine` {
        +invocationOf(args: List#lt;String#gt;) ImportCommandLine.Invocation?
        +run(args: List#lt;String#gt;) Int
    }
    class `ImportCommandLine.Encodings.Read` {
        +encodings: Value.Mapping?
    }
    class `ImportCommandLine.Encodings.Refused` {
        <<data object>>
    }
    class `ImportCommandLine.Input.Read` {
        +html: String
    }
    class `ImportCommandLine.Input.Refused` {
        +code: Int
    }
    class `ImportCommandLine.Invocation` {
        <<data>>
        +books: File
        +command: ImportCommand
        +flags: Set#lt;String#gt;
        +options: Map#lt;String, String#gt;
    }
    class `Legendary` {
        +fields: List#lt;Pair#lt;String, Value#gt;#gt;
        +notes: List#lt;String#gt;
    }
    class `LegendaryAction` {
        +activation: Value.Mapping
        +left: List#lt;String#gt;
    }
    class `LightRules` {
        <<interface>>
        +light(name: String)* Value.Mapping?
        +nameOf(id: String)* String?
    }
    class `LinkRef` {
        <<data>>
        +book: String?
        +file: String
        +heading: String
        +rel: Rel
    }
    class `Look` {
        +inLair: Function1#lt;String, Boolean#gt;
        +named: Function1#lt;String, String?#gt;
        +people: List#lt;Pair#lt;String, String#gt;#gt;
    }
    class `Move` {
        +feet: Double
        +movement: Double
        +others: Boolean
        +rest: String
    }
    class `OldSpellSchema` {
        <<object>>
        +read(written: Yaml) Value.Mapping?
        +readPrinting(written: Yaml) Value.Mapping?
    }
    class `OneOff` {
        +actions: List#lt;Value#gt;
        +notes: List#lt;String#gt;
        +passives: List#lt;Value#gt;
    }
    class `OwnEffect` {
        +effect: Value.Mapping
        +left: List#lt;String#gt;
    }
    class `PageParts` {
        +endAround(from: Int, to: Int) Int
    }
    class `Paragraph` {
        +attributes: String
        +inner: String
    }
    class `ParsedAction` {
        +fields: Value.Mapping
        +resolution: Value.Mapping
        +targeting: Value
    }
    class `ParticularActions` {
        +actions: List#lt;Value.Mapping#gt;
        +left: List#lt;String#gt;
    }
    class `Placed` {
        +body: String
        +entities: List#lt;String#gt;
        +file: String
        +level: Int
        +text: String
    }
    class `ReadReaction` {
        +left: List#lt;String#gt;
        +resolution: Value.Mapping
        +targeting: Value
        +trigger: Value.Mapping
    }
    class `ReadSave` {
        +left: List#lt;String#gt;
        +resolution: Value.Mapping
        +targeting: Value
    }
    class `Readers` {
        +attack: ActionReader
        +save: ActionReader
    }
    class `Rel` {
        <<enum>>
        Family
        Member
        Lair
        Owner
    }
    class `RequiredRules` {
        <<sealed interface>>
        +of(reads: List#lt;RulesRead#gt;, own: PluginId?)$ RequiredRules
    }
    class `RequiredRules.Read` {
        +ids: List#lt;ContentId#gt;
        +written(id: ContentId) Yaml.Mapping?
    }
    class `RequiredRules.Refused` {
        +issues: List#lt;Issue#gt;
    }
    class `RollRow` {
        <<data>>
        +cells: List#lt;String#gt;
        +max: Double
        +min: Double
    }
    class `RulesLights` {
        +light(name: String) Value.Mapping?
        +nameOf(id: String) String?
    }
    class `RulesSpells` {
        +doesSomething(resolution: Value.Mapping) Boolean
        +kept: List#lt;String#gt;
        +scaleActivation(activation: Value.Mapping, step: Value.Mapping, times: Double) Value.Mapping
        +spell(name: String) Value.Mapping?
    }
    class `Shapes` {
        +cost: String
        +shapes: List#lt;Value.Mapping#gt;
    }
    class `ShownSection` {
        <<data>>
        +heading: String
        +kind: String
    }
    class `SkillRow` {
        <<data>>
        +id: String
        +name: String
        +text: String
    }
    class `SpellBook` {
        +nothingToCast(items: List#lt;String#gt;) Boolean
        +spellAction(item: String, use: SpellUse, caster: Caster, notes: List#lt;String#gt;, dropped: List#lt;String#gt;) Value.Mapping?
    }
    class `SpellFacts` {
        <<data>>
        +castingTime: String
        +classNames: List#lt;String#gt;
        +components: String
        +description: String
        +duration: Value
        +level: Int
        +name: String
        +range: String
        +ritual: Boolean
        +school: String
    }
    class `SpellImportKind` {
        <<object>>
        +build(source: SpellSource, draft: Value?, reference: Value?, plugin: String, knownIds: List#lt;String#gt;) Built
        +idPrefix: String
        +job(source: SpellSource) ModelJob
        +matchesReference(source: SpellSource, reference: Value) Boolean
        +split(text: String) List#lt;SpellSource#gt;
        +validateProvided(encoding: Value, source: SpellSource) Checked
    }
    class `SpellRules` {
        <<interface>>
        +doesSomething(resolution: Value.Mapping)* Boolean
        +scaleActivation(activation: Value.Mapping, step: Value.Mapping, times: Double)* Value.Mapping
        +spell(name: String)* Value.Mapping?
    }
    class `SpellShape` {
        +differing(other: SpellShape) List#lt;String#gt;
        +json() String
        +of(activation: Value.Mapping?)$ SpellShape
    }
    class `SpellSource` {
        <<data>>
        +facts: SpellFacts?
        +name: String
        +problem: String?
        +slug: String
        +text: String
    }
    class `SpellUse` {
        +cost: List#lt;Value#gt;
        +perDay: Double?
        +recharge: Double?
        +resource: String?
    }
    class `StatEntry` {
        +label: String
        +text: String
    }
    class `TableParse` {
        <<sealed interface>>
    }
    class `TableParse.Problem` {
        <<data>>
        +problem: String
    }
    class `TableParse.Rolled` {
        <<data>>
        +columns: List#lt;String#gt;
        +die: String
        +rows: List#lt;RollRow#gt;
    }
    `AbilityIncrease` <|.. `AbilityIncrease.Raises`
    `AbilityIncrease` <|.. `AbilityIncrease.Unread`
    `ImportCommandLine.Encodings` <|.. `ImportCommandLine.Encodings.Read`
    `ImportCommandLine.Encodings` <|.. `ImportCommandLine.Encodings.Refused`
    `ImportCommandLine.Input` <|.. `ImportCommandLine.Input.Read`
    `ImportCommandLine.Input` <|.. `ImportCommandLine.Input.Refused`
    `ImportKind` <|.. `SpellImportKind` : ImportKind#lt;SpellSource#gt;
    `ImportSource` <|.. `SpellSource`
    `ImportSystem` <|.. `DndImportSystem`
    `LightRules` <|.. `RulesLights`
    `RequiredRules` <|.. `RequiredRules.Read`
    `RequiredRules` <|.. `RequiredRules.Refused`
    `SpellRules` <|.. `RulesSpells`
    `TableParse` <|.. `TableParse.Problem`
    `TableParse` <|.. `TableParse.Rolled`
    `BookSubclass` --> `BookFeature` : features
    `BookSubclass` --> `CastingLevel` : castingTable
    `ClassChapter` --> `BookFeature` : features, subclassFeatures
    `Handbook` --> `BookFeature` : features
    `Handbook` --> `BookSubclass` : subclasses
    `ImportCommandLine.Invocation` --> `ImportCommand` : command
    `LinkRef` --> `Rel` : rel
    `Readers` --> `ActionReader` : attack, save
    `SpellBook` --> `SpellRules` : rules
    `SpellSource` --> `SpellFacts` : facts
    `TableParse.Rolled` --> `RollRow` : rows
```
