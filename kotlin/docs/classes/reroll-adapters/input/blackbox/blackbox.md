# `blackbox`

The classes of `com.yonatankarp.reroll.blackbox`, in `reroll-adapters/input/blackbox`. Generated from the compiled classes by `./gradlew :reroll-tools:architecture:generate`, and checked by
`./gradlew check`; do not edit. How to read it:
[architecture.md, section 5](../../../../architecture.md#5-level-4-classes).

```mermaid
classDiagram
    class `BlackBox` {
        +play(command: Command) Played
        +resume(adventure: PluginId, name: String, settings: Map#lt;String, String#gt;) Played
    }
    class `Command` {
        <<sealed interface>>
    }
    class `Command.Act` {
        +ids: List#lt;String#gt;
    }
    class `Command.Choose` {
        <<data>>
        +pick: Pick
    }
    class `Command.Delete` {
        <<data>>
        +name: String
    }
    class `Command.ListSaves` {
        <<data object>>
    }
    class `Command.Load` {
        <<data>>
        +name: String
    }
    class `Command.Restart` {
        <<data>>
        +seed: String
    }
    class `Command.Save` {
        <<data>>
        +name: String
    }
    class `Command.Start` {
        +adventure: PluginId
        +seed: String
        +settings: Map#lt;String, String#gt;
    }
    class `KeptSave` {
        <<data>>
        +adventure: PluginId
        +ended: Boolean
        +kind: SaveCard.Kind
        +name: String?
        +steps: Int
    }
    class `Pick` {
        <<sealed interface>>
    }
    class `Pick.Place` {
        <<data>>
        +number: Double
    }
    class `Pick.Text` {
        <<data>>
        +text: String
    }
    class `PlayCommandLine` {
        +run(args: List#lt;String#gt;, input: Sequence#lt;String#gt;, write: Function1#lt;String, Unit#gt;, err: Function1#lt;String, Unit#gt;) Int
    }
    class `Played` {
        <<sealed interface>>
    }
    class `Played.Shown` {
        <<data>>
        +refused: Refusal?
        +saves: List#lt;KeptSave#gt;?
        +screen: Screen
    }
    class `Played.Stopped` {
        <<data>>
        +said: String
    }
    class `Refusal` {
        <<enum>>
        NotAChoice
        Ambiguous
        NoSuchSave
    }
    class `Screen` {
        <<data>>
        +actor: ActorId?
        +choices: List#lt;Option#gt;
        +decision: String?
        +details: Map#lt;Option.Id, String#gt;
        +ended: EndReason?
        +ending: String?
        +endsEarly: Set#lt;Option.Id#gt;
        +log: List#lt;Line#gt;
        +party: List#lt;Sheet#gt;
        +playerDied: Boolean
        +prompt: String?
        +scene: String?
        +told: List#lt;String#gt;
    }
    `Command` <|.. `Command.Act`
    `Command` <|.. `Command.Choose`
    `Command` <|.. `Command.Delete`
    `Command` <|.. `Command.ListSaves`
    `Command` <|.. `Command.Load`
    `Command` <|.. `Command.Restart`
    `Command` <|.. `Command.Save`
    `Command` <|.. `Command.Start`
    `Pick` <|.. `Pick.Place`
    `Pick` <|.. `Pick.Text`
    `Played` <|.. `Played.Shown`
    `Played` <|.. `Played.Stopped`
    `Command.Choose` --> `Pick` : pick
    `PlayCommandLine` --> `BlackBox` : blackBox
    `Played.Shown` --> `KeptSave` : saves
    `Played.Shown` --> `Refusal` : refused
    `Played.Shown` --> `Screen` : screen
```
