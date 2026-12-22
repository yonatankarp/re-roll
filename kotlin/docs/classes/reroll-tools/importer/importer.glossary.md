# `importer.glossary`

The classes of `com.yonatankarp.reroll.importer.glossary`, in `reroll-tools/importer`. Generated from the compiled classes by `./gradlew :reroll-tools:architecture:generate`, and checked by
`./gradlew check`; do not edit. How to read it:
[architecture.md, section 5](../../../architecture.md#5-level-4-classes).

```mermaid
classDiagram
    class `Glossary` {
        <<data>>
        +missing: List#lt;String#gt;
        +system: String
        +terms: Map#lt;String, GlossaryAt#gt;
    }
    class `GlossaryAt` {
        <<data>>
        +book: String
        +entity: String
        +file: String
    }
    class `GlossaryEntity` {
        <<data>>
        +file: String
        +id: String
        +library: List#lt;String#gt;
    }
    class `GlossaryTerm` {
        <<data>>
        +books: List#lt;String#gt;?
        +entity: String
        +id: String
    }
    `Glossary` --> `GlossaryAt` : terms
```
