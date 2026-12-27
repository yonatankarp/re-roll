# `importer.draft`

The classes of `com.yonatankarp.reroll.importer.draft`, in `reroll-tools/importer`. Generated from the compiled classes by `./gradlew :reroll-tools:architecture:generate`, and checked by
`./gradlew check`; do not edit. How to read it:
[architecture.md, section 5](../../../architecture.md#5-level-4-classes).

```mermaid
classDiagram
    class `Built` {
        +entry: Value
        +notes: List#lt;String#gt;
        +reused: Boolean
        +status: DraftStatus?
    }
    class `Checked` {
        <<sealed interface>>
    }
    class `Checked.Passed` {
        +encoding: Value
    }
    class `Checked.Problem` {
        <<data>>
        +message: String
        +path: String
    }
    class `Checked.Rejected` {
        +problems: List#lt;Checked.Problem#gt;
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
        +job(source: S)* ModelJob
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
    class `JobResult` {
        <<sealed interface>>
    }
    class `JobResult.Failed` {
        +problems: List#lt;String#gt;
    }
    class `JobResult.Written` {
        +output: Value
    }
    class `JobReview` {
        +applies: Function1#lt;Value, Boolean#gt;
        +judge: Function1#lt;Value?, Verdict#gt;
        +name: String
        +prompt: Function1#lt;Value, String#gt;
        +schema: Value
        +system: String
    }
    class `ModelJob` {
        +maxTokens: Int
        +prompt: String
        +review: JobReview
        +schema: Value
        +system: String
        +validate: Function1#lt;Value, Checked#gt;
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
        +client: ModelClient
        +contentOf: Function1#lt;String, Value?#gt;
        +drafts: File
        +encodings: Map#lt;String, Value#gt;?
        +folder: String
        +knownIds: List#lt;String#gt;
        +onProgress: Function2#lt;Int, Int, Unit#gt;
        +only: Function1#lt;ImportSource, Boolean#gt;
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
    class `Verdict` {
        <<sealed interface>>
    }
    class `Verdict.Passed` {
        <<data object>>
    }
    class `Verdict.Problem` {
        <<data>>
        +problem: String
    }
    class `Verdict.Unreadable` {
        <<data object>>
    }
    `Checked` <|.. `Checked.Passed`
    `Checked` <|.. `Checked.Rejected`
    `JobResult` <|.. `JobResult.Failed`
    `JobResult` <|.. `JobResult.Written`
    `Verdict` <|.. `Verdict.Passed`
    `Verdict` <|.. `Verdict.Problem`
    `Verdict` <|.. `Verdict.Unreadable`
    `Built` --> `DraftStatus` : status
    `Checked.Rejected` --> `Checked.Problem` : problems
    `DraftFile` --> `DraftStatus` : status
    `ImportSystem` --> `HtmlParser` : parsers
    `ImportSystem` --> `ImportKind` : importKinds
    `JobReview` --> `Verdict` : judge
    `ModelJob` --> `Checked` : validate
    `ModelJob` --> `JobReview` : review
    `SourceRequest` --> `ImportSource` : only
    `SourceRequest` --> `ImportSystem` : system
```
