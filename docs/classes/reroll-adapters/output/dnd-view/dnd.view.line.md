# `dnd.view.line`

The classes of `com.yonatankarp.reroll.dnd.view.line`, in `reroll-adapters/output/dnd-view`. Generated from the compiled classes by `./gradlew :reroll-tools:architecture:generate`, and checked by
`./gradlew check`; do not edit. How to read it:
[architecture.md, section 5](../../../../architecture.md#5-level-4-classes).

```mermaid
classDiagram
    class `LineIcons` {
        <<object>>
        +of(occurrence: Occurrence#lt;DndEvent#gt;) Icon?
    }
    class `Lines` {
        +of(occurrence: Occurrence#lt;DndEvent#gt;, before: DndState) String?
    }
    class `OwnLines` {
        +of(event: DndEvent) String?
    }
```
