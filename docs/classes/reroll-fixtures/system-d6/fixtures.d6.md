# `fixtures.d6`

The classes of `com.yonatankarp.reroll.fixtures.d6`, in `reroll-fixtures/system-d6`. Generated from the compiled classes by `./gradlew :reroll-tools:architecture:generate`, and checked by
`./gradlew check`; do not edit. How to read it:
[architecture.md, section 5](../../../architecture.md#5-level-4-classes).

```mermaid
classDiagram
    class `ChooseCost` {
        <<data>>
        +answered(answer: Option.Id) D6Frame
        +encounter: Encounter.Id
        +remaining: List#lt;ContentId#gt;
    }
    class `Cost` {
        <<enum>>
        SpendLuck
        TakeTime
        +option: Option.Id
    }
    class `D6Check` {
        <<data>>
        +references: List#lt;ContentId#gt;
        +risk: Risk
    }
    class `D6Encounter` {
        +foes: List#lt;ContentId#gt;
        +id: Encounter.Id
        +references: List#lt;ContentId#gt;
    }
    class `D6Entry` {
        <<sealed interface>>
    }
    class `D6Entry.Foe` {
        <<data>>
        +id: ContentId
        +references: List#lt;ContentId#gt;
        +replaces: ContentId?
        +trick: ContentId?
    }
    class `D6Entry.Trick` {
        <<data>>
        +id: ContentId
        +references: List#lt;ContentId#gt;
        +replaces: ContentId?
    }
    class `D6Frame` {
        <<sealed interface>>
    }
    class `D6Frame.PayCost` {
        <<data>>
        +cost: Cost
        +encounter: Encounter.Id
        +remaining: List#lt;ContentId#gt;
    }
    class `D6Frame.Round` {
        <<data>>
        +encounter: Encounter.Id
        +remaining: List#lt;ContentId#gt;
    }
    class `D6State` {
        <<data>>
        +luck: Map#lt;ActorId, Long#gt;
    }
    class `D6System` {
        <<object>>
        +applyEffect(effect: GainLuck, state: D6State, dice: Dice) SystemResult#lt;LuckChanged, D6Frame, ChooseCost#gt;
        +applyEvent(state: D6State, event: LuckChanged) D6State
        +createRun(setup: RunSetup) D6State
        #decideCheck(asked: D6Check, state: D6State, dice: Dice) CheckResult#lt;LuckChanged, D6Frame, ChooseCost#gt;
        #decidePolicy(decision: Decision#lt;D6Frame, ChooseCost#gt;, state: D6State, dice: Dice) Option.Id
        +holds(predicate: HasLuck, state: D6State) Boolean
        +runFrame(frame: D6Frame, state: D6State, dice: Dice) SystemResult#lt;LuckChanged, D6Frame, ChooseCost#gt;
        +startEncounter(encounter: D6Encounter, options: Encounter.Options, state: D6State, dice: Dice) SystemResult#lt;LuckChanged, D6Frame, ChooseCost#gt;
    }
    class `GainLuck` {
        <<data>>
        +amount: Int
        +references: List#lt;ContentId#gt;
    }
    class `HasLuck` {
        <<data>>
        +atLeast: Int
    }
    class `LuckChanged` {
        <<data>>
        +actor: ActorId
        +by: Int
    }
    class `Risk` {
        <<enum>>
        Low
        High
    }
    `Check` <|.. `D6Check`
    `ContentEntry` <|.. `D6Entry`
    `D6Entry` <|.. `D6Entry.Foe`
    `D6Entry` <|.. `D6Entry.Trick`
    `D6Frame` <|.. `D6Frame.PayCost`
    `D6Frame` <|.. `D6Frame.Round`
    `Encounter` <|.. `D6Encounter`
    `GameSystem` <|-- `D6System` : GameSystem#lt;D6State, D6Check, D6Encounter, D6Frame, GainLuck, HasLuck, LuckChanged, ChooseCost#gt;
    `Resume` <|.. `ChooseCost` : Resume#lt;D6Frame#gt;
    `SystemEffect` <|.. `GainLuck`
    `SystemEvent` <|.. `LuckChanged`
    `SystemFrame` <|.. `D6Frame`
    `SystemPredicate` <|.. `HasLuck`
    `SystemState` <|.. `D6State`
    `D6Check` --> `Risk` : risk
    `D6Frame.PayCost` --> `Cost` : cost
```
