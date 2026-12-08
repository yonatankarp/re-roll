# `dnd.view.choice`

The classes of `com.yonatankarp.reroll.dnd.view.choice`, in `reroll-adapters/output/dnd-view`. Generated from the compiled classes by `./gradlew :reroll-tools:architecture:generate`, and checked by
`./gradlew check`; do not edit. How to read it:
[architecture.md, section 5](../../../../architecture.md#5-level-4-classes).

```mermaid
classDiagram
    class `AskedWords` {
        +of(resume: AimArea) Map#lt;Option.Id, String#gt;
        +of(resume: ChooseCharacter) Map#lt;Option.Id, String#gt;
        +of(resume: GearChoice) Map#lt;Option.Id, String#gt;
        +of(resume: InitiativeSwap) Map#lt;Option.Id, String#gt;
        +of(resume: LevelChoice) Map#lt;Option.Id, String#gt;
        +of(resume: MakeHero) Map#lt;Option.Id, String#gt;
        +of(resume: MissedAttack) Map#lt;Option.Id, String#gt;
        +of(resume: MoveTo) Map#lt;Option.Id, String#gt;
        +of(resume: PickTargets) Map#lt;Option.Id, String#gt;
        +of(resume: ShopChoice) Map#lt;Option.Id, String#gt;
        +of(resume: ShortRestChoice) Map#lt;Option.Id, String#gt;
    }
    class `BuildWords` {
        +of(change: SheetChange) String
        +of(pick: OriginPick) String
        +of(pick: Pick) String
    }
    class `Choices` {
        +of(pending: Pending#lt;DndFrame, DndResume#gt;, state: DndState) List#lt;ChoiceGroup#gt;
    }
    class `Heading` {
        +compareTo(other: Heading) Int
        +isAction(choice: TurnChoice)$ Boolean
        +of(choice: TurnChoice, level: Function1#lt;Spell.Id, Spell.Level#gt;)$ Heading
        +title: String
    }
    class `SmallPrint` {
        +of(choice: TurnChoice) String?
    }
    class `TurnWords` {
        +of(choice: TurnChoice) String
    }
    `AskedWords` --> `BuildWords` : build
```
