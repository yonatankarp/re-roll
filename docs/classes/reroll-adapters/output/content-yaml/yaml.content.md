# `yaml.content`

The classes of `com.yonatankarp.reroll.yaml.content`, in `reroll-adapters/output/content-yaml`. Generated from the compiled classes by `./gradlew :reroll-tools:architecture:generate`, and checked by
`./gradlew check`; do not edit. How to read it:
[architecture.md, section 5](../../../../architecture.md#5-level-4-classes).

```mermaid
classDiagram
    class `Content`~out T : ContentEntry, out E : SystemEffect, out P : SystemPredicate, out C : Check, out N : Encounter~ {
        <<sealed interface>>
    }
    class `Content.NotPlayed` {
        <<data>>
        +at: String
        +file: String
        +of(plugin: PluginId, file: String, notPlayed: NotPlayedYet)$ Content.NotPlayed
        +piece: String
        +plugin: PluginId
    }
    class `Content.Read`~out T : ContentEntry, out E : SystemEffect, out P : SystemPredicate, out C : Check, out N : Encounter~ {
        +adventures: Map#lt;PluginId, Adventure#lt;E, P, C, N#gt;#gt;
        +borrowingNone: Set#lt;String#gt;
        +classPictures: ClassPictures
        +credits: List#lt;String#gt;
        +derived: List#lt;T#gt;
        +encounters: Map#lt;PluginId, List#lt;N#gt;#gt;
        +entries: List#lt;T#gt;
        +headingsIn(folder: String) Map#lt;ContentId, List#lt;String#gt;#gt;
        +library: Library#lt;T#gt;
        +links: Map#lt;PluginId, Map#lt;Scene.Id, SceneLinks#lt;C#gt;#gt;#gt;
        +notPlayed: List#lt;Content.NotPlayed#gt;
        +plugins: List#lt;PluginStamp#gt;
        +portraits: Map#lt;ContentId, PicturePath#gt;
        +presentations: Map#lt;PluginId, Presentation#gt;
        +roots: Map#lt;PluginId, String#gt;
        +tokens: Map#lt;ContentId, PicturePath#gt;
    }
    class `Content.Refused` {
        +issues: List#lt;Issue#gt;
    }
    class `Derived` {
        +from: ContentId
        +written: Yaml.Mapping
    }
    class `Precedence` {
        +issues: List#lt;Issue#gt;
        +of(catalog: Catalog, selected: Selection.Selected, files: SystemFiles#lt;*#gt;)$ Precedence
        +order: List#lt;PluginId#gt;
    }
    class `SystemFiles`~out T : ContentEntry~ {
        <<interface>>
        +derived(id: ContentId, written: Function1#lt;ContentId, Yaml.Mapping?#gt;, ids: List#lt;ContentId#gt;) Derived?
        +entry(folder: String, item: Yaml)* Decoded#lt;T#gt;
        +leftUnread: Set#lt;String#gt;
        +rank(plugin: PluginId) Int
    }
    class `Told`~out T : ContentEntry~ {
        <<sealed interface>>
    }
    class `Told.Found` {
        <<sealed interface>>
        +file: String
        +issue: Issue
        +message: String
        +plugin: PluginId
    }
    class `Told.Handed`~out T : ContentEntry~ {
        +entry: T
        +file: String
        +kind: ContentKind
        +notPlayed: List#lt;NotPlayedYet#gt;
        +plugin: PluginId
        +written: Yaml
    }
    class `Told.InStory` {
        <<data>>
        +file: String
        +finding: StoryRead.Finding
        +message: String
        +plugin: PluginId
    }
    class `Told.KindNotFolder` {
        <<data>>
        +entry: ContentId
        +file: String
        +kind: ContentKind
        +message: String
        +plugin: PluginId
    }
    class `Told.Malformed` {
        <<data>>
        +file: String
        +flaw: Flaw
        +item: Int
        +message: String
        +plugin: PluginId
    }
    class `Told.NotAList` {
        <<data>>
        +file: String
        +message: String
        +plugin: PluginId
    }
    class `Told.NotYaml` {
        <<data>>
        +file: String
        +message: String
        +plugin: PluginId
    }
    class `Told.PlaysAsAnotherKind` {
        <<data>>
        +entry: String
        +file: String
        +message: String
        +plugin: PluginId
    }
    class `Told.PlaysAsUnknown` {
        <<data>>
        +entry: String
        +file: String
        +message: String
        +plugin: PluginId
        +target: String
    }
    class `Told.PlaysAsUnrequired` {
        <<data>>
        +entry: String
        +file: String
        +message: String
        +plugin: PluginId
        +target: ContentId
    }
    class `Told.UnknownFile` {
        <<data>>
        +file: String
        +message: String
        +plugin: PluginId
    }
    class `Told.UnknownFolder` {
        <<data>>
        +file: String
        +folder: String
        +message: String
        +plugin: PluginId
        +system: PluginId
    }
    class `Told.Unreadable` {
        <<data>>
        +file: String
        +message: String
        +plugin: PluginId
        +reason: String
    }
    class `Twin` {
        +file: String
        +folder: String
        +kind: ContentKind
        +place: Int
        +playsAs: String
        +plugin: PluginId
        +written: Yaml.Mapping
    }
    class `UnreadKind` {
        +entry: Function1#lt;Yaml, Decoded#lt;*#gt;#gt;
        +idPrefix: String
    }
    `Content` <|.. `Content.Read` : Content#lt;T, E, P, C, N#gt;
    `Content` <|.. `Content.Refused` : Content#lt;Nothing, Nothing, Nothing, Nothing, Nothing#gt;
    `Told.Found` <|.. `Told.InStory`
    `Told.Found` <|.. `Told.KindNotFolder`
    `Told.Found` <|.. `Told.Malformed`
    `Told.Found` <|.. `Told.NotAList`
    `Told.Found` <|.. `Told.NotYaml`
    `Told.Found` <|.. `Told.PlaysAsAnotherKind`
    `Told.Found` <|.. `Told.PlaysAsUnknown`
    `Told.Found` <|.. `Told.PlaysAsUnrequired`
    `Told.Found` <|.. `Told.UnknownFile`
    `Told.Found` <|.. `Told.UnknownFolder`
    `Told.Found` <|.. `Told.Unreadable`
    `Told` <|.. `Told.Found` : Told#lt;Nothing#gt;
    `Told` <|.. `Told.Handed` : Told#lt;T#gt;
    `Content.Read` --> `Content.NotPlayed` : notPlayed
```
