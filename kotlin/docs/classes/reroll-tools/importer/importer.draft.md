# `importer.draft`

The classes of `com.yonatankarp.reroll.importer.draft`, in `reroll-tools/importer`. Generated from the compiled classes by `./gradlew :reroll-tools:architecture:generate`, and checked by
`./gradlew check`; do not edit. How to read it:
[architecture.md, section 5](../../../architecture.md#5-level-4-classes).

```mermaid
classDiagram
    class `Built` {
        +entry: Value
        +notes: List#lt;String#gt;
    }
    class `Checked` {
        <<sealed interface>>
    }
    class `Checked.Passed` {
        +encoding: Value
    }
    class `Checked.Rejected` {
        +problems: List#lt;String#gt;
    }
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
    class `ImportKind`~S : ImportSource~ {
        <<interface>>
        +build(source: S, draft: Value?, reference: Value?, plugin: String, knownIds: List#lt;String#gt;)* Built
        +idPrefix: String
        +matchesReference(source: S, reference: Value)* Boolean
        +split(text: String)* List#lt;S#gt;
        +validateProvided(encoding: Value, source: S)* Checked
    }
    class `ImportSource` {
        <<interface>>
        +name: String
        +problem: String?
        +slug: String
        +text: String
    }
    class `ImportSystem` {
        <<interface>>
        +id: String
        +importKinds: Map#lt;String, ImportKind#lt;*#gt;#gt;
        +parsers: Map#lt;String, HtmlParser#gt;
        +refusals(folder: String, entry: Value)* List#lt;String#gt;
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
    class `SourceRequest` {
        +books: File
        +contentOf: Function1#lt;String, Value?#gt;
        +encodings: Map#lt;String, Value#gt;
        +folder: String
        +knownIds: List#lt;String#gt;
        +onProgress: Function2#lt;Int, Int, Unit#gt;
        +plugin: String
        +system: ImportSystem
        +text: String
    }
    class `SourceSummary` {
        <<data>>
        +duplicates: List#lt;String#gt;
        +encoded: Int
        +invalid: List#lt;String#gt;
        +reused: Int
        +skippedAlreadyDone: Int
        +textOnly: Int
        +total: Int
        +unparsed: List#lt;String#gt;
        +written: Int
    }
    class `SplitSources`~S : ImportSource~ {
        +duplicates: List#lt;String#gt;
        +sources: List#lt;S#gt;
    }
    `Checked` <|.. `Checked.Passed`
    `Checked` <|.. `Checked.Rejected`
    `DraftFile` --> `DraftStatus` : status
    `ImportSystem` --> `HtmlParser` : parsers
    `ImportSystem` --> `ImportKind` : importKinds
    `SourceRequest` --> `ImportSystem` : system
```
