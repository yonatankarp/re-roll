# `run.state`

The classes of `com.yonatankarp.reroll.run.state`, in `reroll-domain/run`. Generated from the compiled classes by `./gradlew :reroll-tools:architecture:generate`, and checked by
`./gradlew check`; do not edit. How to read it:
[architecture.md, section 5](../../../architecture.md#5-level-4-classes).

```mermaid
classDiagram
    class `Game`~S : SystemState, C : Check, N : Encounter, F : SystemFrame, E : SystemEffect, P : SystemPredicate, V : SystemEvent, R : Resume#lt;F#gt;~ {
        ~adventure: Adventure#lt;E, P, C, N#gt;
        +apply(state: GameState#lt;S, F, R, E#gt;, happened: Happened#lt;S, F, R, E, V#gt;) GameState#lt;S, F, R, E#gt;
        +pins: List#lt;Adventure.Pin#gt;
        +sceneIds: List#lt;Scene.Id#gt;
        +settings: List#lt;SystemSetting#gt;
        ~system: GameSystem#lt;S, C, N, F, E, P, V, R#gt;
    }
    class `GameState`~out S : SystemState, out F : SystemFrame, out R : Resume#lt;F#gt;, out E : SystemEffect~ {
        <<data>>
        +dice: RngState
        +invoke(dice: RngState, stack: List#lt;Stacked#lt;F, R, E#gt;#gt;, story: StoryState, system: S)$ GameState#lt;S, F, R, E#gt;
        +stack: List#lt;Stacked#lt;F, R, E#gt;#gt;
        +story: StoryState
        +system: S
    }
    class `Happened`~out S : SystemState, out F : SystemFrame, out R : Resume#lt;F#gt;, out E : SystemEffect, out V : SystemEvent~ {
        <<sealed interface>>
    }
    class `Happened.OfRun`~out S : SystemState, out F : SystemFrame, out R : Resume#lt;F#gt;, out E : SystemEffect~ {
        <<data>>
        +event: RunEvent#lt;S, F, R, E#gt;
    }
    class `Happened.OfStory` {
        <<data>>
        +event: StoryEvent
    }
    class `Happened.OfSystem`~out V : SystemEvent~ {
        <<data>>
        +occurrence: Occurrence#lt;V#gt;
    }
    class `RunEvent`~out S : SystemState, out F : SystemFrame, out R : Resume#lt;F#gt;, out E : SystemEffect~ {
        <<sealed interface>>
    }
    class `RunEvent.DiceRolled` {
        <<data>>
        +dice: RngState
        +invoke(rolls: List#lt;Dice.Roll#gt;, dice: RngState)$ RunEvent.DiceRolled
        +rolls: List#lt;Dice.Roll#gt;
    }
    class `RunEvent.FramePopped` {
        <<data object>>
    }
    class `RunEvent.FramePushed`~out F : SystemFrame, out R : Resume#lt;F#gt;, out E : SystemEffect~ {
        <<data>>
        +frame: Stacked#lt;F, R, E#gt;
    }
    class `RunEvent.RunStarted`~out S : SystemState, out F : SystemFrame, out R : Resume#lt;F#gt;, out E : SystemEffect~ {
        <<data>>
        +state: GameState#lt;S, F, R, E#gt;
    }
    class `Stacked`~out F : SystemFrame, out R : Resume#lt;F#gt;, out E : SystemEffect~ {
        <<sealed interface>>
    }
    class `Stacked.Story`~out E : SystemEffect~ {
        <<data>>
        +frame: StoryFrame#lt;E#gt;
    }
    class `Stacked.System`~out F : SystemFrame~ {
        <<data>>
        +frame: F
    }
    class `Stacked.Waiting`~out F : SystemFrame, out R : Resume#lt;F#gt;~ {
        <<data>>
        +decision: Decision#lt;F, R#gt;
    }
    `Happened` <|.. `Happened.OfRun` : Happened#lt;S, F, R, E, Nothing#gt;
    `Happened` <|.. `Happened.OfStory` : Happened#lt;Nothing, Nothing, Nothing, Nothing, Nothing#gt;
    `Happened` <|.. `Happened.OfSystem` : Happened#lt;Nothing, Nothing, Nothing, Nothing, V#gt;
    `RunEvent` <|.. `RunEvent.DiceRolled` : RunEvent#lt;Nothing, Nothing, Nothing, Nothing#gt;
    `RunEvent` <|.. `RunEvent.FramePopped` : RunEvent#lt;Nothing, Nothing, Nothing, Nothing#gt;
    `RunEvent` <|.. `RunEvent.FramePushed` : RunEvent#lt;Nothing, F, R, E#gt;
    `RunEvent` <|.. `RunEvent.RunStarted` : RunEvent#lt;S, F, R, E#gt;
    `Stacked` <|.. `Stacked.Story` : Stacked#lt;Nothing, Nothing, E#gt;
    `Stacked` <|.. `Stacked.System` : Stacked#lt;F, Nothing, Nothing#gt;
    `Stacked` <|.. `Stacked.Waiting` : Stacked#lt;F, R, Nothing#gt;
    `GameState` --> `Stacked` : stack
    `Happened.OfRun` --> `RunEvent` : event
    `RunEvent.FramePushed` --> `Stacked` : frame
    `RunEvent.RunStarted` --> `GameState` : state
```
