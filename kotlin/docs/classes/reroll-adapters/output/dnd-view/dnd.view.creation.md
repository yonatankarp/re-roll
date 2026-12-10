# `dnd.view.creation`

The classes of `com.yonatankarp.reroll.dnd.view.creation`, in `reroll-adapters/output/dnd-view`. Generated from the compiled classes by `./gradlew :reroll-tools:architecture:generate`, and checked by
`./gradlew check`; do not edit. How to read it:
[architecture.md, section 5](../../../../architecture.md#5-level-4-classes).

```mermaid
classDiagram
    class `Creations` {
        +of(pending: Pending#lt;DndFrame, DndResume#gt;, state: DndState) Creation?
    }
    class `PickCards` {
        +entry(option: Option.Id, entry: ContentId) Creation.Choice
        +of(option: Option.Id, pick: Pick) Creation.Choice
        +spell(option: Option.Id, spell: ListedSpell) Creation.Choice
    }
    class `WaysIn` {
        +of(choice: ChooseCharacter, state: DndState) Creation
    }
    `Creations` --> `PickCards` : cards
    `Creations` --> `WaysIn` : waysIn
```
