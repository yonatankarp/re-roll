# `dnd.view.board`

The classes of `com.yonatankarp.reroll.dnd.view.board`, in `reroll-adapters/output/dnd-view`. Generated from the compiled classes by `./gradlew :reroll-tools:architecture:generate`, and checked by
`./gradlew check`; do not edit. How to read it:
[architecture.md, section 5](../../../../architecture.md#5-level-4-classes).

```mermaid
classDiagram
    class `Fights` {
        +of(state: DndState) Combat?
    }
    class `Grounds` {
        <<object>>
        +of(fight: Combat, state: DndState) Combat.Board
    }
```
