# `kernel.content`

The classes of `com.yonatankarp.reroll.kernel.content`, in `reroll-domain/kernel`. Generated from the compiled classes by `./gradlew :reroll-tools:architecture:generate`, and checked by
`./gradlew check`; do not edit. How to read it:
[architecture.md, section 5](../../../architecture.md#5-level-4-classes).

```mermaid
classDiagram
    class `ContentEntry` {
        <<interface>>
        +id: ContentId
        +references: List#lt;ContentId#gt;
        +replaces: ContentId?
    }
    class `ContentId` {
        <<data>>
        ~KIND: Regex$
        +kind: String
        +name: String
        +parse(text: String)$ ContentId?
        +plugin: PluginId
    }
    class `ContentKind` {
        +idPrefix: String
    }
    class `Issue` {
        <<data>>
        +file: String?
        +message: String
        +plugin: String
    }
    `ContentEntry` --> `ContentId` : id, references, replaces
```
