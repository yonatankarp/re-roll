# `importer.dnd`

The classes of `com.yonatankarp.reroll.importer.dnd`, in `reroll-tools/importer-dnd`. Generated from the compiled classes by `./gradlew :reroll-tools:architecture:generate`, and checked by
`./gradlew check`; do not edit. How to read it:
[architecture.md, section 5](../../../architecture.md#5-level-4-classes).

```mermaid
classDiagram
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
        +accepts(folder: String, entry: Value) Boolean
        +id: String
        +parsers: Map#lt;String, HtmlParser#gt;
    }
    class `Elsewhere` {
        <<data>>
        +book: String
        +file: String
        +heading: String
    }
    class `EntryOption` {
        +name: String
        +text: String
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
        +entity: String?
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
    class `RulesSpells` {
        +doesSomething(resolution: Value.Mapping) Boolean
        +scaleActivation(activation: Value.Mapping, step: Value.Mapping, times: Double) Value.Mapping
        +spell(name: String) Value.Mapping?
    }
    class `Shapes` {
        +cost: String
        +shapes: List#lt;Value.Mapping#gt;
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
    class `SpellRules` {
        <<interface>>
        +doesSomething(resolution: Value.Mapping)* Boolean
        +scaleActivation(activation: Value.Mapping, step: Value.Mapping, times: Double)* Value.Mapping
        +spell(name: String)* Value.Mapping?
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
    class `Written` {
        <<sealed interface>>
    }
    class `Written.Read` {
        +entries: Map#lt;ContentId, Yaml.Mapping#gt;
    }
    class `Written.Refused` {
        +issues: List#lt;Issue#gt;
    }
    `ImportCommandLine.Input` <|.. `ImportCommandLine.Input.Read`
    `ImportCommandLine.Input` <|.. `ImportCommandLine.Input.Refused`
    `ImportSystem` <|.. `DndImportSystem`
    `SpellRules` <|.. `RulesSpells`
    `Written` <|.. `Written.Read`
    `Written` <|.. `Written.Refused`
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
```
