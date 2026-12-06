# `dnd.system`

The classes of `com.yonatankarp.reroll.dnd.system`, in `plugins/dnd`. Generated from the compiled classes by `./gradlew :tools:architecture:generate`, and checked by
`./gradlew check`; do not edit. How to read it:
[architecture.md, section 5](../../../architecture.md#5-level-4-classes).

```mermaid
classDiagram
    class `ChooseCharacter` {
        +answered(answer: Option.Id) DndFrame
        +options: List#lt;Option#gt;
    }
    class `DndEffect` {
        <<sealed interface>>
    }
    class `DndEffect.GrantInspiration` {
        <<data object>>
        +references: List#lt;ContentId#gt;
    }
    class `DndFrame` {
        <<sealed interface>>
    }
    class `DndFrame.CharacterChosen` {
        +pregen: Pregen
    }
    class `DndPredicate` {
        <<sealed interface>>
    }
    class `DndPredicate.HasInspiration` {
        <<data object>>
    }
    class `DndSystem` {
        +applyEffect(effect: DndEffect, state: DndState, dice: Dice) SystemResult#lt;DndEvent, DndFrame, ChooseCharacter#gt;
        +applyEvent(state: DndState, event: DndEvent) DndState
        +createRun(setup: RunSetup) DndState
        #decideCheck(asked: DndCheck, state: DndState, dice: Dice) CheckResult#lt;DndEvent, DndFrame, ChooseCharacter#gt;
        +decidePolicy(decision: Decision#lt;DndFrame, ChooseCharacter#gt;, state: DndState, dice: Dice) Option.Id
        +holds(predicate: DndPredicate, state: DndState) Boolean
        +nextDecision(state: DndState) Decision#lt;DndFrame, ChooseCharacter#gt;?
        +runFrame(frame: DndFrame, state: DndState, dice: Dice) SystemResult#lt;DndEvent, DndFrame, ChooseCharacter#gt;
        +startEncounter(encounter: Nothing, options: Encounter.Options, state: DndState, dice: Dice) SystemResult#lt;DndEvent, DndFrame, ChooseCharacter#gt;
    }
    class `Rulebook` {
        +armor(item: ContentId) Armor?
        +of(pregens: List#lt;Pregen#gt;, armour: Map#lt;ContentId, Armor#gt;)$ Rulebook.Result
        +pregens: List#lt;Pregen#gt;
    }
    class `Rulebook.Finding` {
        <<sealed interface>>
    }
    class `Rulebook.Finding.NoPregen` {
        <<data object>>
    }
    class `Rulebook.Finding.PregenTwice` {
        <<data>>
        +pregen: Pregen.Id
    }
    class `Rulebook.Result` {
        <<sealed interface>>
    }
    class `Rulebook.Result.Built` {
        +rulebook: Rulebook
    }
    class `Rulebook.Result.Refused` {
        +findings: List#lt;Rulebook.Finding#gt;
    }
    `DndEffect` <|.. `DndEffect.GrantInspiration`
    `DndFrame` <|.. `DndFrame.CharacterChosen`
    `DndPredicate` <|.. `DndPredicate.HasInspiration`
    `GameSystem` <|-- `DndSystem` : GameSystem#lt;DndState, DndCheck, Nothing, DndFrame, DndEffect, DndPredicate, DndEvent, ChooseCharacter#gt;
    `Resume` <|.. `ChooseCharacter` : Resume#lt;DndFrame#gt;
    `Rulebook.Finding` <|.. `Rulebook.Finding.NoPregen`
    `Rulebook.Finding` <|.. `Rulebook.Finding.PregenTwice`
    `Rulebook.Result` <|.. `Rulebook.Result.Built`
    `Rulebook.Result` <|.. `Rulebook.Result.Refused`
    `SystemEffect` <|.. `DndEffect`
    `SystemFrame` <|.. `DndFrame`
    `SystemPredicate` <|.. `DndPredicate`
    `DndSystem` --> `Rulebook` : rulebook
    `Rulebook.Result.Built` --> `Rulebook` : rulebook
    `Rulebook.Result.Refused` --> `Rulebook.Finding` : findings
```
