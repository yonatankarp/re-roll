# `json.save`

The classes of `com.yonatankarp.reroll.json.save`, in `reroll-adapters/output/save-json`. Generated from the compiled classes by `./gradlew :reroll-tools:architecture:generate`, and checked by
`./gradlew check`; do not edit. How to read it:
[architecture.md, section 5](../../../../architecture.md#5-level-4-classes).

```mermaid
classDiagram
    class `JsonSaveFormat`~S : SystemState, F : SystemFrame, R : Resume#lt;F#gt;, E : SystemEffect, V : SystemEvent~ {
        +read(text: SavedText) SaveFormat.Read#lt;S, F, R, E, V#gt;
        +write(save: Save#lt;S, F, R, E, V#gt;, plugins: List#lt;PluginStamp#gt;) SavedText
    }
    class `JsonValues` {
        <<object>>
        +read(json: JsonObject) Stored.Record
        +write(record: Stored.Record) JsonObject
        +write(stored: Stored) JsonElement
    }
    `SaveFormat` <|.. `JsonSaveFormat` : SaveFormat#lt;S, F, R, E, V#gt;
```
