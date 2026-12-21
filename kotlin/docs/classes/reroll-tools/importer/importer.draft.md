# `importer.draft`

The classes of `com.yonatankarp.reroll.importer.draft`, in `reroll-tools/importer`. Generated from the compiled classes by `./gradlew :reroll-tools:architecture:generate`, and checked by
`./gradlew check`; do not edit. How to read it:
[architecture.md, section 5](../../../architecture.md#5-level-4-classes).

```mermaid
classDiagram
    class `DraftFile` {
        +entry: Value
        +notes: List#lt;String#gt;
        +sourceHash: String
        +status: DraftStatus
        +text() String
    }
    class `DraftStatus` {
        <<enum>>
        Encoded
        TextOnly
        +word: String
    }
    class `HtmlParser` {
        <<interface>>
        +parse(html: String, plugin: String)* List#lt;ParsedEntry#gt;
    }
    class `ImportSystem` {
        <<interface>>
        +accepts(folder: String, entry: Value)* Boolean
        +id: String
        +parsers: Map#lt;String, HtmlParser#gt;
    }
    class `ParsedEntry` {
        +entry: Value
        +notes: List#lt;String#gt;
        +slug: String
    }
    class `ParsedSummary` {
        <<data>>
        +duplicates: List#lt;String#gt;
        +invalid: List#lt;String#gt;
        +notAutomated: Int
        +written: Int
    }
    `DraftFile` --> `DraftStatus` : status
    `ImportSystem` --> `HtmlParser` : parsers
```
