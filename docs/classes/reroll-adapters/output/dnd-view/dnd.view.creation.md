# `dnd.view.creation`

The classes of `com.yonatankarp.reroll.dnd.view.creation`, in `reroll-adapters/output/dnd-view`. Generated from the compiled classes by `./gradlew :reroll-tools:architecture:generate`, and checked by
`./gradlew check`; do not edit. How to read it:
[architecture.md, section 5](../../../../architecture.md#5-level-4-classes).

```mermaid
classDiagram
    class `Creations` {
        +of(pending: Pending#lt;DndFrame, DndResume#gt;, state: DndState) Creation?
    }
    class `HeroSheets` {
        +of(resume: MakeHero, state: DndState) Creation
    }
    class `OriginGroups` {
        +of(sheet: Sheet) List#lt;Creation.Group#gt;
        +steppers(sheet: Sheet, offered: Set#lt;Option.Id#gt;) Creation.Steppers
    }
    class `PickCards` {
        +entry(option: Option.Id, entry: ContentId) Creation.Choice
        +increase(option: Option.Id, ability: Ability, from: Int) Creation.Choice
        +of(option: Option.Id, pick: OriginPick) Creation.Choice
        +of(option: Option.Id, pick: Pick) Creation.Choice
        +spell(option: Option.Id, spell: ListedSpell) Creation.Choice
    }
    class `PickGroups` {
        +of(sheet: Sheet) List#lt;Creation.Group#gt;
    }
    class `WaysIn` {
        +of(choice: ChooseCharacter, state: DndState) Creation
    }
    `Creations` --> `HeroSheets` : heroSheets
    `Creations` --> `PickCards` : cards
    `Creations` --> `WaysIn` : waysIn
    `HeroSheets` --> `OriginGroups` : origins
    `HeroSheets` --> `PickGroups` : picks
    `PickGroups` --> `PickCards` : cards
```
