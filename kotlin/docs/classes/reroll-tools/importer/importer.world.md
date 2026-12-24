# `importer.world`

The classes of `com.yonatankarp.reroll.importer.world`, in `reroll-tools/importer`. Generated from the compiled classes by `./gradlew :reroll-tools:architecture:generate`, and checked by
`./gradlew check`; do not edit. How to read it:
[architecture.md, section 5](../../../architecture.md#5-level-4-classes).

```mermaid
classDiagram
    class `WorldDraft` {
        <<data>>
        +entry: WorldEntry
        +file: String
    }
    class `WorldDrafts` {
        <<data>>
        +drafts: List#lt;WorldDraft#gt;
        +homeless: List#lt;String#gt;
    }
    class `WorldEntry` {
        <<data>>
        +faction: String?
        +id: String
        +library: List#lt;String#gt;
        +name: String
        +pantheon: String?
        +place: String?
        +source: String
        +text: String
        +value(more: List#lt;Pair#lt;String, Value#gt;#gt;) Value.Mapping
    }
    `WorldDraft` --> `WorldEntry` : entry
    `WorldDrafts` --> `WorldDraft` : drafts
```
