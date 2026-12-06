# `yaml.plugin`

The classes of `com.yonatankarp.reroll.yaml.plugin`, in `adapters/content-yaml`. Generated from the compiled classes by `./gradlew :tools:architecture:generate`, and checked by
`./gradlew check`; do not edit. How to read it:
[architecture.md, section 5](../../../architecture.md#5-level-4-classes).

```mermaid
classDiagram
    class `Catalog` {
        +adventures: List#lt;PluginId#gt;
        +findings: List#lt;Catalog.Finding#gt;
        +installed: List#lt;PluginManifest#gt;
        ~plugin(id: PluginId) Catalog.Plugin?
    }
    class `Catalog.Finding` {
        <<sealed interface>>
        +file: String
        +issue: Issue
        +plugin: String
    }
    class `Catalog.Finding.FileTypeNotAllowed` {
        <<data>>
        +file: String
        +issue: Issue
        +plugin: String
    }
    class `Catalog.Finding.IdNotFolder` {
        <<data>>
        +file: String
        +id: PluginId
        +issue: Issue
        +plugin: String
    }
    class `Catalog.Finding.InstalledTwice` {
        <<data>>
        +alsoAt: String
        +file: String
        +issue: Issue
        +plugin: String
    }
    class `Catalog.Finding.KindNotFolder` {
        <<data>>
        +file: String
        +folder: KindFolder
        +issue: Issue
        +kind: Kind
        +plugin: String
    }
    class `Catalog.Finding.Malformed` {
        <<data>>
        +file: String
        +flaw: Flaw
        +issue: Issue
        +plugin: String
    }
    class `Catalog.Finding.NoManifest` {
        <<data>>
        +file: String
        +issue: Issue
        +plugin: String
    }
    class `Catalog.Finding.StrayFile` {
        <<data>>
        +file: String
        +issue: Issue
        +plugin: String
    }
    class `Catalog.Finding.Symlink` {
        <<data>>
        +file: String
        +issue: Issue
        +plugin: String
    }
    class `Catalog.Finding.Unreadable` {
        <<data>>
        +file: String
        +issue: Issue
        +plugin: String
        +reason: String
    }
    class `Catalog.Plugin` {
        +files: List#lt;String#gt;
        +folder: KindFolder
        +manifest: PluginManifest
        +root: String
    }
    class `FileText` {
        <<sealed interface>>
    }
    class `FileText.Failed` {
        +reason: String
    }
    class `FileText.Missing` {
        <<data object>>
    }
    class `FileText.Read` {
        +text: String
    }
    class `Flaw` {
        <<data>>
        +at: String
        +message: String
        +problem: Problem
    }
    class `Kind` {
        <<enum>>
        Rules
        Adventure
        World
        +word: String
    }
    class `KindFolder` {
        <<enum>>
        Rules
        Adventures
        +kind: Kind
        +word: String
    }
    class `ManifestRead` {
        <<sealed interface>>
        +of(yaml: Yaml)$ ManifestRead
    }
    class `ManifestRead.Refused` {
        +flaws: List#lt;Flaw#gt;
    }
    class `ManifestRead.World` {
        +id: PluginId
    }
    class `ManifestRead.Written` {
        +kind: Kind
        +manifest: PluginManifest
    }
    class `ManifestReader` {
        +read(yaml: Yaml) ManifestRead
    }
    class `Problem` {
        <<sealed interface>>
        +message: String
    }
    class `Problem.NoSuchKind` {
        <<data object>>
        +message: String
    }
    class `Problem.NotCaretRange` {
        <<data object>>
        +message: String
    }
    class `Problem.NotContentId` {
        <<data object>>
        +message: String
    }
    class `Problem.NotDistribution` {
        <<data object>>
        +message: String
    }
    class `Problem.NotPluginId` {
        <<data object>>
        +message: String
    }
    class `Problem.NotSystemRequirement` {
        <<data object>>
        +message: String
    }
    class `Problem.NotVersion` {
        <<data object>>
        +message: String
    }
    class `Problem.UnknownKeys` {
        <<data>>
        +keys: List#lt;String#gt;
        +message: String
    }
    class `Problem.WrongShape` {
        <<data>>
        +expected: Shape
        +message: String
        +received: Shape
    }
    class `Shape` {
        <<enum>>
        Text
        Number
        NotANumber
        Infinity
        MinusInfinity
        TrueOrFalse
        Nothing
        List
        Map
        Absent
        +word: String
    }
    class `Yaml` {
        <<sealed interface>>
        +shape: Shape
    }
    class `Yaml.Mapping` {
        +entries: List#lt;Pair#lt;String, Yaml#gt;#gt;
        +get(key: String) Yaml?
        +shape: Shape
    }
    class `Yaml.Nothing` {
        <<data object>>
        +shape: Shape
    }
    class `Yaml.Number` {
        <<data>>
        +shape: Shape
        +value: Double
    }
    class `Yaml.Sequence` {
        +items: List#lt;Yaml#gt;
        +shape: Shape
    }
    class `Yaml.Text` {
        <<data>>
        +shape: Shape
        +text: String
    }
    class `Yaml.TrueOrFalse` {
        <<data>>
        +shape: Shape
        +value: Boolean
    }
    class `YamlDocument` {
        <<sealed interface>>
        +of(text: String)$ YamlDocument
    }
    class `YamlDocument.Read` {
        <<data>>
        +yaml: Yaml
    }
    class `YamlDocument.Unreadable` {
        <<data>>
        +reason: String
    }
    `Catalog.Finding` <|.. `Catalog.Finding.FileTypeNotAllowed`
    `Catalog.Finding` <|.. `Catalog.Finding.IdNotFolder`
    `Catalog.Finding` <|.. `Catalog.Finding.InstalledTwice`
    `Catalog.Finding` <|.. `Catalog.Finding.KindNotFolder`
    `Catalog.Finding` <|.. `Catalog.Finding.Malformed`
    `Catalog.Finding` <|.. `Catalog.Finding.NoManifest`
    `Catalog.Finding` <|.. `Catalog.Finding.StrayFile`
    `Catalog.Finding` <|.. `Catalog.Finding.Symlink`
    `Catalog.Finding` <|.. `Catalog.Finding.Unreadable`
    `FileText` <|.. `FileText.Failed`
    `FileText` <|.. `FileText.Missing`
    `FileText` <|.. `FileText.Read`
    `ManifestRead` <|.. `ManifestRead.Refused`
    `ManifestRead` <|.. `ManifestRead.World`
    `ManifestRead` <|.. `ManifestRead.Written`
    `Problem` <|.. `Problem.NoSuchKind`
    `Problem` <|.. `Problem.NotCaretRange`
    `Problem` <|.. `Problem.NotContentId`
    `Problem` <|.. `Problem.NotDistribution`
    `Problem` <|.. `Problem.NotPluginId`
    `Problem` <|.. `Problem.NotSystemRequirement`
    `Problem` <|.. `Problem.NotVersion`
    `Problem` <|.. `Problem.UnknownKeys`
    `Problem` <|.. `Problem.WrongShape`
    `YamlDocument` <|.. `YamlDocument.Read`
    `YamlDocument` <|.. `YamlDocument.Unreadable`
    `Yaml` <|.. `Yaml.Mapping`
    `Yaml` <|.. `Yaml.Nothing`
    `Yaml` <|.. `Yaml.Number`
    `Yaml` <|.. `Yaml.Sequence`
    `Yaml` <|.. `Yaml.Text`
    `Yaml` <|.. `Yaml.TrueOrFalse`
    `Catalog.Finding.KindNotFolder` --> `KindFolder` : folder
    `Catalog.Finding.KindNotFolder` --> `Kind` : kind
    `Catalog.Finding.Malformed` --> `Flaw` : flaw
    `Catalog.Plugin` --> `KindFolder` : folder
    `Catalog` *-- `Catalog.Finding` : findings
    `Catalog` *-- `Catalog.Plugin` : met
    `Flaw` --> `Problem` : problem
    `KindFolder` --> `Kind` : kind
    `ManifestRead.Refused` --> `Flaw` : flaws
    `ManifestRead.Written` --> `Kind` : kind
    `ManifestReader` --> `Flaw` : flaws
    `Problem.WrongShape` --> `Shape` : expected, received
    `Yaml.Mapping` --> `Shape` : shape
    `Yaml.Mapping` --> `Yaml` : entries
    `Yaml.Nothing` --> `Shape` : shape
    `Yaml.Number` --> `Shape` : shape
    `Yaml.Sequence` --> `Shape` : shape
    `Yaml.Sequence` --> `Yaml` : items
    `Yaml.Text` --> `Shape` : shape
    `Yaml.TrueOrFalse` --> `Shape` : shape
    `YamlDocument.Read` --> `Yaml` : yaml
    `Yaml` --> `Shape` : shape
```
