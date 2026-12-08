# `dnd.view`

The classes of `com.yonatankarp.reroll.dnd.view`, in `reroll-adapters/output/dnd-view`. Generated from the compiled classes by `./gradlew :reroll-tools:architecture:generate`, and checked by
`./gradlew check`; do not edit. How to read it:
[architecture.md, section 5](../../../../architecture.md#5-level-4-classes).

```mermaid
classDiagram
    class `DndView` {
        +choices(pending: Pending#lt;DndFrame, DndResume#gt;, state: DndState) List#lt;ChoiceGroup#gt;
        +line(occurrence: Occurrence#lt;DndEvent#gt;, before: DndState) String?
        +party(state: DndState) List#lt;Sheet#gt;
        +playerDied(state: DndState) Boolean
    }
    `SystemView` <|.. `DndView` : SystemView#lt;DndState, DndFrame, DndResume, DndEvent#gt;
```
