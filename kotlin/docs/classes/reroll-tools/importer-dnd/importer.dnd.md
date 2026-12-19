# `importer.dnd`

The classes of `com.yonatankarp.reroll.importer.dnd`, in `reroll-tools/importer-dnd`. Generated from the compiled classes by `./gradlew :reroll-tools:architecture:generate`, and checked by
`./gradlew check`; do not edit. How to read it:
[architecture.md, section 5](../../../architecture.md#5-level-4-classes).

```mermaid
classDiagram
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
    `ImportCommandLine.Input` <|.. `ImportCommandLine.Input.Read`
    `ImportCommandLine.Input` <|.. `ImportCommandLine.Input.Refused`
    `ImportCommandLine.Invocation` --> `ImportCommand` : command
```
