# `run.turn`

The classes of `com.yonatankarp.reroll.run.turn`, in `reroll-domain/run`. Generated from the compiled classes by `./gradlew :reroll-tools:architecture:generate`, and checked by
`./gradlew check`; do not edit. How to read it:
[architecture.md, section 5](../../../architecture.md#5-level-4-classes).

```mermaid
classDiagram
    class `Input` {
        <<sealed interface>>
    }
    class `Input.Answer` {
        <<data>>
        +decision: String
        +option: Option.Id
    }
    class `Input.Start` {
        <<data>>
        +invoke(settings: Map#lt;SystemSetting.Id, Option.Id#gt;)$ Input.Start
        +settings: Map#lt;SystemSetting.Id, Option.Id#gt;
    }
    class `Pending`~out F : SystemFrame, out R : Resume#lt;F#gt;~ {
        <<sealed interface>>
    }
    class `Pending.OfStory` {
        <<data>>
        +actions: Set#lt;Option.Id#gt;
        +decision: Decision#lt;StoryFrame.ResolveChoice, Resume#lt;StoryFrame.ResolveChoice#gt;#gt;
        +rests: Set#lt;Option.Id#gt;
    }
    class `Pending.OfSystem`~out F : SystemFrame, out R : Resume#lt;F#gt;~ {
        <<data>>
        +decision: Decision#lt;F, R#gt;
    }
    class `Step`~out S : SystemState, out F : SystemFrame, out R : Resume#lt;F#gt;, out E : SystemEffect, out V : SystemEvent~ {
        <<sealed interface>>
    }
    class `Step.Refused` {
        <<sealed interface>>
        +said: String
    }
    class `Step.Refused.AnotherWaiting` {
        <<data>>
        +answered: String
        +said: String
        +waiting: String
    }
    class `Step.Refused.NotOffered` {
        <<data>>
        +option: Option.Id
        +said: String
    }
    class `Step.Refused.NothingWaiting` {
        <<data object>>
        +said: String
    }
    class `Step.Refused.Unplayable` {
        <<data>>
        +said: String
    }
    class `Step.Taken`~out S : SystemState, out F : SystemFrame, out R : Resume#lt;F#gt;, out E : SystemEffect, out V : SystemEvent~ {
        +turn: Turn#lt;S, F, R, E, V#gt;
    }
    class `SystemRules`~S : SystemState, C : Check, N : Encounter, F : SystemFrame, E : SystemEffect, P : SystemPredicate, V : SystemEvent, R : Resume#lt;F#gt;~ {
        +apply(effect: E) SystemResult#lt;V, F, R#gt;
        +entered() SystemResult#lt;V, F, R#gt;
        +holds(predicate: P) Boolean
        +resolve(check: C, dice: Dice) Rules.Resolved#lt;SystemResult#lt;V, F, R#gt;#gt;
        +rests() List#lt;RestOption#lt;E#gt;#gt;
        +sceneActions() List#lt;SceneAction#lt;E#gt;#gt;
        +start(encounter: N, options: Encounter.Options) SystemResult#lt;V, F, R#gt;
    }
    class `Turn`~out S : SystemState, out F : SystemFrame, out R : Resume#lt;F#gt;, out E : SystemEffect, out V : SystemEvent~ {
        +events: List#lt;Happened#lt;S, F, R, E, V#gt;#gt;
        +pending: Pending#lt;F, R#gt;?
        +state: GameState#lt;S, F, R, E#gt;
    }
    class `Work`~out F : SystemFrame, out R : Resume#lt;F#gt;, out E : SystemEffect~ {
        <<sealed interface>>
    }
    class `Work.AskScene` {
        <<data object>>
    }
    class `Work.Decide`~out F : SystemFrame, out R : Resume#lt;F#gt;~ {
        <<data>>
        +decision: Decision#lt;F, R#gt;
    }
    class `Work.RunStory`~out E : SystemEffect~ {
        <<data>>
        +frame: StoryFrame#lt;E#gt;
    }
    class `Work.RunSystem`~out F : SystemFrame~ {
        <<data>>
        +frame: F
    }
    `Input` <|.. `Input.Answer`
    `Input` <|.. `Input.Start`
    `Pending` <|.. `Pending.OfStory` : Pending#lt;Nothing, Nothing#gt;
    `Pending` <|.. `Pending.OfSystem` : Pending#lt;F, R#gt;
    `Rules` <|.. `SystemRules` : Rules#lt;E, P, C, N, SystemResult#lt;V, F, R#gt;#gt;
    `Step.Refused` <|.. `Step.Refused.AnotherWaiting`
    `Step.Refused` <|.. `Step.Refused.NotOffered`
    `Step.Refused` <|.. `Step.Refused.NothingWaiting`
    `Step.Refused` <|.. `Step.Refused.Unplayable`
    `Step` <|.. `Step.Refused` : Step#lt;Nothing, Nothing, Nothing, Nothing, Nothing#gt;
    `Step` <|.. `Step.Taken` : Step#lt;S, F, R, E, V#gt;
    `Work` <|.. `Work.AskScene` : Work#lt;Nothing, Nothing, Nothing#gt;
    `Work` <|.. `Work.Decide` : Work#lt;F, R, Nothing#gt;
    `Work` <|.. `Work.RunStory` : Work#lt;Nothing, Nothing, E#gt;
    `Work` <|.. `Work.RunSystem` : Work#lt;F, Nothing, Nothing#gt;
    `Step.Taken` --> `Turn` : turn
    `Turn` --> `Pending` : pending
```
