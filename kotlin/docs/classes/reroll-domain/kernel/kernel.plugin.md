# `kernel.plugin`

The classes of `com.yonatankarp.reroll.kernel.plugin`, in `reroll-domain/kernel`. Generated from the compiled classes by `./gradlew :reroll-tools:architecture:generate`, and checked by
`./gradlew check`; do not edit. How to read it:
[architecture.md, section 5](../../../architecture.md#5-level-4-classes).

```mermaid
classDiagram
    class `Distribution` {
        <<enum>>
        Shipped
        Private
        +word: String
    }
    class `PluginId` {
        <<value>>
        +of(text: String)$ PluginId
        +parse(text: String)$ PluginId?
        +value: String
    }
    class `PluginManifest` {
        +distribution: Distribution
        +id: PluginId
        +requires: List#lt;PluginManifest.Requirement#gt;
        +sdk: CaretRange
        +system: SystemRequirement?
        +version: Version
    }
    class `PluginManifest.Requirement` {
        +plugin: PluginId
        +range: CaretRange
    }
    class `SystemRequirement` {
        +parse(text: String)$ SystemRequirement?
        +range: CaretRange
        +system: PluginId
    }
    `PluginManifest.Requirement` --> `PluginId` : plugin
    `PluginManifest` *-- `PluginManifest.Requirement` : requires
    `PluginManifest` --> `Distribution` : distribution
    `PluginManifest` --> `PluginId` : id
    `PluginManifest` --> `SystemRequirement` : system
    `SystemRequirement` --> `PluginId` : system
```
