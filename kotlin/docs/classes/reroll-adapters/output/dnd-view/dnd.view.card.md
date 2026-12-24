# `dnd.view.card`

The classes of `com.yonatankarp.reroll.dnd.view.card`, in `reroll-adapters/output/dnd-view`. Generated from the compiled classes by `./gradlew :reroll-tools:architecture:generate`, and checked by
`./gradlew check`; do not edit. How to read it:
[architecture.md, section 5](../../../../architecture.md#5-level-4-classes).

```mermaid
classDiagram
    class `Cards` {
        +of(pending: Pending#lt;DndFrame, DndResume#gt;, state: DndState) Card?
    }
    class `Moments` {
        +of(said: List#lt;Telling.Said#lt;DndState, DndEvent#gt;#gt;) Card?
        +of(said: List#lt;Telling.Said#lt;DndState, DndEvent#gt;#gt;, pending: Pending#lt;DndFrame, DndResume#gt;, state: DndState) Card?
    }
```
