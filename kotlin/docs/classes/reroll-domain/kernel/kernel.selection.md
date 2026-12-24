# `kernel.selection`

The classes of `com.yonatankarp.reroll.kernel.selection`, in `reroll-domain/kernel`. Generated from the compiled classes by `./gradlew :reroll-tools:architecture:generate`, and checked by
`./gradlew check`; do not edit. How to read it:
[architecture.md, section 5](../../../architecture.md#5-level-4-classes).

```mermaid
classDiagram
    class `Selection` {
        <<sealed interface>>
        +of(installed: List#lt;PluginManifest#gt;, requested: PluginId, systems: List#lt;SystemDefinition#gt;)$ Selection
        +order: List#lt;PluginManifest#gt;
    }
    class `Selection.Finding` {
        <<sealed interface>>
    }
    class `Selection.Finding.Cycle` {
        <<data>>
        +plugin: PluginId
        +through: PluginId
    }
    class `Selection.Finding.InstalledTwice` {
        <<data>>
        +plugin: PluginId
    }
    class `Selection.Finding.Missing` {
        <<data>>
        +missing: PluginId
        +plugin: PluginId
    }
    class `Selection.Finding.NoSystem` {
        <<data>>
        +plugin: PluginId
    }
    class `Selection.Finding.RequirementNotMet` {
        <<data>>
        +found: Version
        +plugin: PluginId
        +range: CaretRange
        +required: PluginId
    }
    class `Selection.Finding.SdkNotMet` {
        <<data>>
        +plugin: PluginId
        +range: CaretRange
    }
    class `Selection.Finding.SeveralSystems` {
        <<data>>
        +plugin: PluginId
        +systems: List#lt;PluginId#gt;
    }
    class `Selection.Finding.SystemNotMet` {
        <<data>>
        +found: Version
        +plugin: PluginId
        +range: CaretRange
        +system: PluginId
    }
    class `Selection.Finding.UnknownSystem` {
        <<data>>
        +plugin: PluginId
        +system: PluginId
    }
    class `Selection.Finding.WorldNeedsSystemPlugin` {
        <<data>>
        +plugin: PluginId
        +required: PluginId
    }
    class `Selection.Refused` {
        +findings: List#lt;Selection.Finding#gt;
        +order: List#lt;PluginManifest#gt;
    }
    class `Selection.Selected` {
        +order: List#lt;PluginManifest#gt;
        +system: SystemDefinition
    }
    `Selection.Finding` <|.. `Selection.Finding.Cycle`
    `Selection.Finding` <|.. `Selection.Finding.InstalledTwice`
    `Selection.Finding` <|.. `Selection.Finding.Missing`
    `Selection.Finding` <|.. `Selection.Finding.NoSystem`
    `Selection.Finding` <|.. `Selection.Finding.RequirementNotMet`
    `Selection.Finding` <|.. `Selection.Finding.SdkNotMet`
    `Selection.Finding` <|.. `Selection.Finding.SeveralSystems`
    `Selection.Finding` <|.. `Selection.Finding.SystemNotMet`
    `Selection.Finding` <|.. `Selection.Finding.UnknownSystem`
    `Selection.Finding` <|.. `Selection.Finding.WorldNeedsSystemPlugin`
    `Selection` <|.. `Selection.Refused`
    `Selection` <|.. `Selection.Selected`
    `Selection.Refused` --> `Selection.Finding` : findings
```
