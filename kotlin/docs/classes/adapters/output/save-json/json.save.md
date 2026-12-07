# `json.save`

The classes of `com.yonatankarp.reroll.json.save`, in `adapters/output/save-json`. Generated from the compiled classes by `./gradlew :tools:architecture:generate`, and checked by
`./gradlew check`; do not edit. How to read it:
[architecture.md, section 5](../../../../architecture.md#5-level-4-classes).

```mermaid
classDiagram
    class `Fields` {
        ~fields(key: String, read: Function1#lt;Fields, T#gt;) T
        +longWholes(key: String, read: Function1#lt;String, K?#gt;) Map#lt;K, Long#gt;
        ~objects(key: String, read: Function1#lt;Fields, T#gt;) List#lt;T#gt;
        ~ofKind(read: Function1#lt;String, T?#gt;) T
        ~text(key: String) String
        ~texts(key: String, name: Function1#lt;String, K?#gt;, read: Function1#lt;String, T?#gt;) Map#lt;K, T#gt;
        ~top(json: JsonElement, read: Function1#lt;Fields, T#gt;)$ T
        ~truth(key: String) Boolean
        ~truths(key: String, read: Function1#lt;String, K?#gt;) Map#lt;K, Boolean#gt;
        +value(key: String, read: Function1#lt;String, T?#gt;) T
        ~valueOrNull(key: String, read: Function1#lt;String, T?#gt;) T?
        +values(key: String, read: Function1#lt;String, T?#gt;) List#lt;T#gt;
        +whole(key: String) Int
        ~wholeAsWritten(key: String) String
        ~wholes(key: String, read: Function1#lt;String, K?#gt;) Map#lt;K, Int#gt;
    }
    class `Flawed` {
        +flaw: SaveFlaw
    }
    class `JsonSaveFormat`~S : SystemState, F : SystemFrame, R : Resume#lt;F#gt;, E : SystemEffect, V : SystemEvent~ {
        +read(text: SavedText) SaveFormat.Read#lt;S, F, R, E, V#gt;
        +write(save: Save#lt;S, F, R, E, V#gt;) SavedText
    }
    class `Kinded` {
        <<data>>
        +fields: JsonObject
        +invoke(name: String, fields: Map#lt;String, JsonElement#gt;)$ Kinded
        +name: String
    }
    class `OwnKinds`~T~ {
        +read(kind: String, fields: Fields) T?
        +write(own: T) JsonObject
    }
    class `RunJson`~S : SystemState, F : SystemFrame, R : Resume#lt;F#gt;, E : SystemEffect, V : SystemEvent~ {
        +readHappened(fields: Fields) Happened#lt;S, F, R, E, V#gt;
        +write(happened: Happened#lt;S, F, R, E, V#gt;) JsonObject
    }
    class `StoryJson`~E : SystemEffect~ {
        +readEvent(kind: String, fields: Fields) StoryEvent?
        +readFrame(kind: String, fields: Fields) StoryFrame#lt;E#gt;?
        +readState(fields: Fields) StoryState
        +write(event: StoryEvent) JsonObject
        +write(frame: StoryFrame#lt;E#gt;) JsonObject
        +write(state: StoryState) JsonObject
    }
    class `SystemJson`~S : SystemState, F : SystemFrame, R : Resume#lt;F#gt;, E : SystemEffect, V : SystemEvent~ {
        <<interface>>
        +readEffect(name: String, fields: Fields)* E?
        +readEvent(name: String, fields: Fields)* V?
        +readFrame(name: String, fields: Fields)* F?
        +readResume(name: String, fields: Fields)* R?
        +readState(fields: Fields)* S
        +system: PluginId
        +writeEffect(effect: E)* Kinded
        +writeEvent(event: V)* Kinded
        +writeFrame(frame: F)* Kinded
        +writeResume(resume: R)* Kinded
        +writeState(state: S)* JsonObject
    }
    class `ToldJson` {
        <<object>>
        +read(kind: String, fields: Fields) NarrativeEvent?
        +write(event: NarrativeEvent) JsonObject
    }
    `SaveFormat` <|.. `JsonSaveFormat` : SaveFormat#lt;S, F, R, E, V#gt;
    `JsonSaveFormat` --> `RunJson` : run
    `JsonSaveFormat` --> `SystemJson` : system
    `OwnKinds` --> `Fields` : read
    `OwnKinds` --> `Kinded` : write
    `RunJson` --> `OwnKinds` : events, frames, resumes
    `RunJson` --> `StoryJson` : story
    `RunJson` --> `SystemJson` : system
    `StoryJson` --> `OwnKinds` : effects
```
