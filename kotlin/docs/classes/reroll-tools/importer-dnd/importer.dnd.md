# `importer.dnd`

The classes of `com.yonatankarp.reroll.importer.dnd`, in `reroll-tools/importer-dnd`. Generated from the compiled classes by `./gradlew :reroll-tools:architecture:generate`, and checked by
`./gradlew check`; do not edit. How to read it:
[architecture.md, section 5](../../../architecture.md#5-level-4-classes).

```mermaid
classDiagram
    class `BookHeading` {
        <<data>>
        +attributes: String
        +end: Int
        +id: String
        +start: Int
        +tag: Int
        +title: String
    }
    class `DndImportSystem` {
        <<object>>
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
    class `Granting` {
        +id: String
        +levels: List#lt;List#lt;String#gt;#gt;
        +ofClass: String?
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
    class `OneOff` {
        +actions: List#lt;Value#gt;
        +notes: List#lt;String#gt;
        +passives: List#lt;Value#gt;
    }
    class `ParsedAction` {
        +resolution: Value.Mapping
        +targeting: Value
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
    class `Rel` {
        <<enum>>
        Family
        Member
        Lair
        Owner
    }
    class `SaveReader` {
        <<interface>>
        +read(text: String, left: List#lt;String#gt;)* ParsedAction?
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
    `ImportCommandLine.Input` <|.. `ImportCommandLine.Input.Read`
    `ImportCommandLine.Input` <|.. `ImportCommandLine.Input.Refused`
    `ImportSystem` <|.. `DndImportSystem`
    `ImportCommandLine.Invocation` --> `ImportCommand` : command
    `LinkRef` --> `Rel` : rel
```
