# `bot`

The classes of `com.yonatankarp.reroll.bot`, in `reroll-adapters/input/bot`. Generated from the compiled classes by `./gradlew :reroll-tools:architecture:generate`, and checked by
`./gradlew check`; do not edit. How to read it:
[architecture.md, section 5](../../../../architecture.md#5-level-4-classes).

```mermaid
classDiagram
    class `BotCommandLine` {
        +run(args: List#lt;String#gt;, out: Function1#lt;String, Unit#gt;, err: Function1#lt;String, Unit#gt;) Int
    }
    class `BotRun` {
        <<data>>
        +inputs: List#lt;Input#gt;
        +outcome: Outcome
        +seed: Seed
    }
    class `DefeatBand` {
        <<data>>
        +adventure: PluginId
        +difficulty: Option.Id
        +high: Int
        +holds(defeats: Int, runs: Int) Boolean
        +low: Int
    }
    class `Outcome` {
        <<sealed interface>>
        +failed: Boolean
    }
    class `Outcome.Broke` {
        <<data>>
        +failed: Boolean
        +said: String
    }
    class `Outcome.DeadEnd` {
        <<data>>
        +failed: Boolean
        +scene: Scene.Id?
        +visited: Set#lt;Scene.Id#gt;
    }
    class `Outcome.Ended` {
        <<data>>
        +failed: Boolean
        +reason: EndReason
        +replay: Outcome.Ended.Replay
        +scene: Scene.Id?
        +visited: Set#lt;Scene.Id#gt;
    }
    class `Outcome.Ended.Replay` {
        <<sealed interface>>
    }
    class `Outcome.Ended.Replay.Diverged` {
        <<data object>>
    }
    class `Outcome.Ended.Replay.Refused` {
        <<data>>
        +said: String
    }
    class `Outcome.Ended.Replay.Same` {
        <<data object>>
    }
    class `Outcome.Played` {
        <<sealed interface>>
        +scene: Scene.Id?
        +visited: Set#lt;Scene.Id#gt;
    }
    class `Outcome.TooLong` {
        <<data>>
        +failed: Boolean
        +scene: Scene.Id?
        +visited: Set#lt;Scene.Id#gt;
    }
    class `RandomBot` {
        +test(adventure: PluginId, runs: Int) Tested
    }
    class `Report` {
        +defeats: Int
        +defeatsByScene: Map#lt;Scene.Id?, Int#gt;
        +endings: Map#lt;Scene.Id?, Int#gt;
        +failures: List#lt;BotRun#gt;
        +runs: List#lt;BotRun#gt;
        +unvisited: List#lt;Scene.Id#gt;
    }
    class `Tested` {
        <<sealed interface>>
    }
    class `Tested.Refused` {
        +issues: List#lt;Issue#gt;
    }
    class `Tested.Reported` {
        +report: Report
    }
    `Outcome.Ended.Replay` <|.. `Outcome.Ended.Replay.Diverged`
    `Outcome.Ended.Replay` <|.. `Outcome.Ended.Replay.Refused`
    `Outcome.Ended.Replay` <|.. `Outcome.Ended.Replay.Same`
    `Outcome.Played` <|.. `Outcome.DeadEnd`
    `Outcome.Played` <|.. `Outcome.Ended`
    `Outcome.Played` <|.. `Outcome.TooLong`
    `Outcome` <|.. `Outcome.Broke`
    `Outcome` <|.. `Outcome.Played`
    `Tested` <|.. `Tested.Refused`
    `Tested` <|.. `Tested.Reported`
    `BotCommandLine` --> `DefeatBand` : bands
    `BotRun` --> `Outcome` : outcome
    `Outcome.Ended` *-- `Outcome.Ended.Replay` : replay
    `Report` --> `BotRun` : failures, runs
    `Report` --> `Outcome.Played` : played
    `Tested.Reported` --> `Report` : report
```
