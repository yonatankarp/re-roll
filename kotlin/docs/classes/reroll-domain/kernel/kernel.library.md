# `kernel.library`

The classes of `com.yonatankarp.reroll.kernel.library`, in `reroll-domain/kernel`. Generated from the compiled classes by `./gradlew :reroll-tools:architecture:generate`, and checked by
`./gradlew check`; do not edit. How to read it:
[architecture.md, section 5](../../../architecture.md#5-level-4-classes).

```mermaid
classDiagram
    class `Library`~out T : ContentEntry~ {
        +entry(id: ContentId) T?
        +of(selected: Selection.Selected, declared: Map#lt;PluginId, List#lt;T#gt;#gt;, named: Map#lt;PluginId, List#lt;ContentId#gt;#gt;)$ Library.Result#lt;T#gt;
    }
    class `Library.Finding` {
        <<sealed interface>>
    }
    class `Library.Finding.AlreadyReplaced` {
        <<data>>
        +by: ContentId
        +entry: ContentId
        +plugin: PluginId
        +replaced: ContentId
    }
    class `Library.Finding.DeclaredTwice` {
        <<data>>
        +entry: ContentId
        +plugin: PluginId
    }
    class `Library.Finding.NotOwn` {
        <<data>>
        +entry: ContentId
        +plugin: PluginId
    }
    class `Library.Finding.ReferenceUnrequired` {
        <<data>>
        +from: ContentId?
        +plugin: PluginId
        +reference: ContentId
    }
    class `Library.Finding.ReplacementCycle` {
        <<data>>
        +from: ContentId?
        +plugin: PluginId
        +through: ContentId
    }
    class `Library.Finding.ReplacesAnotherKind` {
        <<data>>
        +entry: ContentId
        +plugin: PluginId
    }
    class `Library.Finding.ReplacesUnknown` {
        <<data>>
        +entry: ContentId
        +plugin: PluginId
        +replaced: ContentId
    }
    class `Library.Finding.ReplacesUnrequired` {
        <<data>>
        +entry: ContentId
        +plugin: PluginId
        +replaced: ContentId
    }
    class `Library.Finding.UnknownReference` {
        <<data>>
        +from: ContentId?
        +plugin: PluginId
        +reference: ContentId
    }
    class `Library.Result`~out T : ContentEntry~ {
        <<sealed interface>>
    }
    class `Library.Result.Built`~out T : ContentEntry~ {
        +library: Library#lt;T#gt;
    }
    class `Library.Result.Refused` {
        +findings: List#lt;Library.Finding#gt;
    }
    `Library.Finding` <|.. `Library.Finding.AlreadyReplaced`
    `Library.Finding` <|.. `Library.Finding.DeclaredTwice`
    `Library.Finding` <|.. `Library.Finding.NotOwn`
    `Library.Finding` <|.. `Library.Finding.ReferenceUnrequired`
    `Library.Finding` <|.. `Library.Finding.ReplacementCycle`
    `Library.Finding` <|.. `Library.Finding.ReplacesAnotherKind`
    `Library.Finding` <|.. `Library.Finding.ReplacesUnknown`
    `Library.Finding` <|.. `Library.Finding.ReplacesUnrequired`
    `Library.Finding` <|.. `Library.Finding.UnknownReference`
    `Library.Result` <|.. `Library.Result.Built` : Library.Result#lt;T#gt;
    `Library.Result` <|.. `Library.Result.Refused` : Library.Result#lt;Nothing#gt;
    `Library.Result.Built` --> `Library` : library
    `Library.Result.Refused` --> `Library.Finding` : findings
```
