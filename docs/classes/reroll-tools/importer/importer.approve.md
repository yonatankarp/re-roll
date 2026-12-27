# `importer.approve`

The classes of `com.yonatankarp.reroll.importer.approve`, in `reroll-tools/importer`. Generated from the compiled classes by `./gradlew :reroll-tools:architecture:generate`, and checked by
`./gradlew check`; do not edit. How to read it:
[architecture.md, section 5](../../../architecture.md#5-level-4-classes).

```mermaid
classDiagram
    class `ApproveConflict` {
        <<data>>
        +path: String
        +slug: String
    }
    class `ApproveRequest` {
        +books: File
        +dryRun: Boolean
        +folder: String
        +plugin: String
        +readBase: Function1#lt;String, String?#gt;?
        +requires: List#lt;String#gt;
        +slugs: List#lt;String#gt;?
        +system: String
    }
    class `ApproveResult` {
        <<data>>
        +approved: List#lt;String#gt;
        +conflicts: List#lt;ApproveConflict#gt;
        +merged: List#lt;String#gt;
        +missing: List#lt;String#gt;
        +noBase: List#lt;String#gt;
    }
    class `EntryMerge` {
        +conflicts: List#lt;String#gt;
        +value: Value?
    }
    `ApproveResult` --> `ApproveConflict` : conflicts
```
