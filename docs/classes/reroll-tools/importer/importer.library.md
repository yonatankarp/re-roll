# `importer.library`

The classes of `com.yonatankarp.reroll.importer.library`, in `reroll-tools/importer`. Generated from the compiled classes by `./gradlew :reroll-tools:architecture:generate`, and checked by
`./gradlew check`; do not edit. How to read it:
[architecture.md, section 5](../../../architecture.md#5-level-4-classes).

```mermaid
classDiagram
    class `Library` {
        +entries: List#lt;LibraryEntry#gt;
        +files: Map#lt;String, String#gt;
        +title: String
    }
    class `LibraryEntry` {
        <<data>>
        +anchor: String
        +file: String
        +kind: LibraryKind
        +path: List#lt;String#gt;
        +words: Int
    }
    class `LibraryKind` {
        <<enum>>
        Setting
        Npc
        Location
        Rules
        Adventure
        Monster
        Spell
        Item
        Table
        Other
        +word: String
    }
    class `LibrarySection` {
        +anchor: String
        +text: String
    }
    class `SectionRecord` {
        +ids: SectionIds
        +reused: List#lt;String#gt;
        +unmatched: List#lt;String#gt;
    }
    `LibraryEntry` --> `LibraryKind` : kind
    `Library` --> `LibraryEntry` : entries
```
