# `application.port.output`

The classes of `com.yonatankarp.reroll.application.port.output`, in `application`. Generated from the compiled classes by `./gradlew :tools:architecture:generate`, and checked by
`./gradlew check`; do not edit. How to read it:
[architecture.md, section 5](../../architecture.md#5-level-4-classes).

```mermaid
classDiagram
    class `ContentSource` {
        <<interface>>
        +adventures()* List#lt;PluginId#gt;
        +open(adventure: PluginId)* Opened
    }
    class `Opened` {
        <<sealed interface>>
    }
    class `Opened.Ready` {
        +table: Table
    }
    class `Opened.Refused` {
        +issues: List#lt;Issue#gt;
    }
    class `SaveFormat`~S : SystemState, F : SystemFrame, R : Resume#lt;F#gt;, E : SystemEffect, V : SystemEvent~ {
        <<interface>>
        +read(text: SavedText)* Save#lt;S, F, R, E, V#gt;?
        +write(save: Save#lt;S, F, R, E, V#gt;)* SavedText
    }
    class `SaveStore` {
        <<interface>>
        +read(name: SaveName)* SavedText?
        +write(name: SaveName, text: SavedText)* Unit
    }
    class `SeedSource` {
        <<interface>>
        +next()* Seed
    }
    `Opened` <|.. `Opened.Ready`
    `Opened` <|.. `Opened.Refused`
```
