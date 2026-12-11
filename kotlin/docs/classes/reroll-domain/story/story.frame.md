# `story.frame`

The classes of `com.yonatankarp.reroll.story.frame`, in `reroll-domain/story`. Generated from the compiled classes by `./gradlew :reroll-tools:architecture:generate`, and checked by
`./gradlew check`; do not edit. How to read it:
[architecture.md, section 5](../../../architecture.md#5-level-4-classes).

```mermaid
classDiagram
    class `StoryDecision` {
        <<sealed interface>>
    }
    class `StoryDecision.Asked` {
        +actions: Set#lt;Option.Id#gt;
        +decision: Decision#lt;StoryFrame.ResolveChoice, Resume#lt;StoryFrame.ResolveChoice#gt;#gt;
        +rests: Set#lt;Option.Id#gt;
    }
    class `StoryDecision.Asked.OnOffer` {
        <<data>>
        +answered(answer: Option.Id) StoryFrame.ResolveChoice
        +options: List#lt;Option.Id#gt;
        +scene: Scene.Id
    }
    class `StoryDecision.DeadEnd` {
        <<data object>>
    }
    class `StoryDecision.Ending` {
        <<data object>>
    }
    class `StoryFrame`~out E : SystemEffect~ {
        <<sealed interface>>
    }
    class `StoryFrame.AfterEncounter`~out E : SystemEffect~ {
        <<data>>
        +effects: List#lt;StoryEffect#lt;E#gt;#gt;
        +encounter: Encounter.Id
        +invoke(encounter: Encounter.Id, effects: List#lt;StoryEffect#lt;E#gt;#gt;)$ StoryFrame.AfterEncounter#lt;E#gt;
    }
    class `StoryFrame.ApplyEffects`~out E : SystemEffect~ {
        <<data>>
        +effects: Effects#lt;E#gt;
        +invoke(effects: Effects#lt;E#gt;)$ StoryFrame.ApplyEffects#lt;E#gt;
    }
    class `StoryFrame.Director` {
        <<data object>>
    }
    class `StoryFrame.EnterScene` {
        <<data>>
        +scene: Scene.Id
    }
    class `StoryFrame.ResolveChoice` {
        <<data>>
        +answer: Option.Id
        +scene: Scene.Id
    }
    class `StoryResult`~out E : SystemEffect, out X : Any~ {
        +events: List#lt;StoryEvent#gt;
        +follows: X?
        +frames: List#lt;StoryFrame#lt;E#gt;#gt;
        +made: X?
    }
    `Frame` <|.. `StoryFrame`
    `Resume` <|.. `StoryDecision.Asked.OnOffer` : Resume#lt;StoryFrame.ResolveChoice#gt;
    `StoryDecision` <|.. `StoryDecision.Asked`
    `StoryDecision` <|.. `StoryDecision.DeadEnd`
    `StoryDecision` <|.. `StoryDecision.Ending`
    `StoryFrame` <|.. `StoryFrame.AfterEncounter` : StoryFrame#lt;E#gt;
    `StoryFrame` <|.. `StoryFrame.ApplyEffects` : StoryFrame#lt;E#gt;
    `StoryFrame` <|.. `StoryFrame.Director` : StoryFrame#lt;Nothing#gt;
    `StoryFrame` <|.. `StoryFrame.EnterScene` : StoryFrame#lt;Nothing#gt;
    `StoryFrame` <|.. `StoryFrame.ResolveChoice` : StoryFrame#lt;Nothing#gt;
    `StoryDecision.Asked` --> `StoryFrame.ResolveChoice` : decision
    `StoryResult` --> `StoryFrame` : frames
```
