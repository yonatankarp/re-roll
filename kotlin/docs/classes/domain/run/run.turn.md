# `run.turn`

The classes of `com.yonatankarp.reroll.run.turn`, in `domain/run`. Generated from the compiled classes by `./gradlew :tools:architecture:generate`, and checked by
`./gradlew check`; do not edit. How to read it:
[architecture.md, section 5](../../../architecture.md#5-level-4-classes).

```mermaid
classDiagram
    class `Pending`~out F : SystemFrame, out R : Resume#lt;F#gt;~ {
        <<sealed interface>>
    }
    class `Pending.OfStory` {
        <<data>>
        +decision: Decision#lt;StoryFrame.ResolveChoice, Resume#lt;StoryFrame.ResolveChoice#gt;#gt;
    }
    class `Pending.OfSystem`~out F : SystemFrame, out R : Resume#lt;F#gt;~ {
        <<data>>
        +decision: Decision#lt;F, R#gt;
    }
    class `SystemRules`~S : SystemState, C : Check, N : Encounter, F : SystemFrame, E : SystemEffect, P : SystemPredicate, V : SystemEvent, R : Resume#lt;F#gt;~ {
        +apply(effect: E) SystemResult#lt;V, F, R#gt;
        +holds(predicate: P) Boolean
        +resolve(check: C, dice: Dice) Rules.Resolved#lt;SystemResult#lt;V, F, R#gt;#gt;
        +start(encounter: N, options: Encounter.Options) SystemResult#lt;V, F, R#gt;
    }
    class `Turn`~out S : SystemState, out F : SystemFrame, out R : Resume#lt;F#gt;, out E : SystemEffect, out V : SystemEvent~ {
        +events: List#lt;Happened#lt;S, F, R, E, V#gt;#gt;
        +pending: Pending#lt;F, R#gt;?
        +state: GameState#lt;S, F, R, E#gt;
    }
    `Pending` <|.. `Pending.OfStory` : Pending#lt;Nothing, Nothing#gt;
    `Pending` <|.. `Pending.OfSystem` : Pending#lt;F, R#gt;
    `Rules` <|.. `SystemRules` : Rules#lt;E, P, C, N, SystemResult#lt;V, F, R#gt;#gt;
    `Turn` --> `Pending` : pending
```
