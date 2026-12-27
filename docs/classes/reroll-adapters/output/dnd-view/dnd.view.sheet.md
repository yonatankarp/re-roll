# `dnd.view.sheet`

The classes of `com.yonatankarp.reroll.dnd.view.sheet`, in `reroll-adapters/output/dnd-view`. Generated from the compiled classes by `./gradlew :reroll-tools:architecture:generate`, and checked by
`./gradlew check`; do not edit. How to read it:
[architecture.md, section 5](../../../../architecture.md#5-level-4-classes).

```mermaid
classDiagram
    class `EquipmentRows` {
        +of(actor: Actor, build: CharacterBuild, state: DndState) List#lt;Sheet.Row#gt;
    }
    class `Sections` {
        +of(actor: Actor, build: CharacterBuild, state: DndState) List#lt;Sheet.Section#gt;
    }
    class `Sheets` {
        +of(state: DndState) List#lt;Sheet#gt;
        +standing(actor: Actor) List#lt;String#gt;
    }
    `Sections` --> `EquipmentRows` : equipment
    `Sheets` --> `Sections` : sections
```
