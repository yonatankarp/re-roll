# `yaml.content`

The classes of `com.yonatankarp.reroll.yaml.content`, in `adapters/content-yaml`. Generated from the compiled classes by `./gradlew :tools:architecture:generate`, and checked by
`./gradlew check`; do not edit. How to read it:
[architecture.md, section 5](../../../architecture.md#5-level-4-classes).

```mermaid
classDiagram
    class `Content`~out T : ContentEntry~ {
        <<sealed interface>>
    }
    class `Content.Read`~out T : ContentEntry~ {
        +library: Library#lt;T#gt;
    }
    class `Content.Refused` {
        +issues: List#lt;Issue#gt;
    }
    class `SystemFiles`~out T : ContentEntry~ {
        <<interface>>
        +entry(folder: String, item: Yaml)* SystemFiles.Decoded#lt;T#gt;
    }
    class `SystemFiles.Decoded`~out T : ContentEntry~ {
        <<sealed interface>>
    }
    class `SystemFiles.Decoded.Entry`~out T : ContentEntry~ {
        +entry: T
    }
    class `SystemFiles.Decoded.Refused` {
        +flaws: List#lt;Flaw#gt;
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
    `Content` <|.. `Content.Read` : Content#lt;T#gt;
    `Content` <|.. `Content.Refused` : Content#lt;Nothing#gt;
    `SystemFiles.Decoded` <|.. `SystemFiles.Decoded.Entry` : SystemFiles.Decoded#lt;T#gt;
    `SystemFiles.Decoded` <|.. `SystemFiles.Decoded.Refused` : SystemFiles.Decoded#lt;Nothing#gt;
    `Told.Found` <|.. `Told.KindNotFolder`
    `Told.Found` <|.. `Told.Malformed`
    `Told.Found` <|.. `Told.NotAList`
    `Told.Found` <|.. `Told.NotYaml`
    `Told.Found` <|.. `Told.UnknownFolder`
    `Told.Found` <|.. `Told.Unreadable`
    `Told` <|.. `Told.Found` : Told#lt;Nothing#gt;
    `Told` <|.. `Told.Handed` : Told#lt;T#gt;
```
