# `yaml.plugin`

The classes of `com.yonatankarp.reroll.yaml.plugin`, in `reroll-adapters/output/content-yaml`. Generated from the compiled classes by `./gradlew :reroll-tools:architecture:generate`, and checked by
`./gradlew check`; do not edit. How to read it:
[architecture.md, section 5](../../../../architecture.md#5-level-4-classes).

```mermaid
classDiagram
    class `Catalog` {
        +adventures: List#lt;PluginId#gt;
        +findings: List#lt;Catalog.Finding#gt;
        +installed: List#lt;PluginManifest#gt;
        ~keeping(kept: Function2#lt;Catalog.Plugin, String, Boolean#gt;) Catalog
        ~plugin(id: PluginId) Catalog.Plugin?
        ~plugins: List#lt;Catalog.Plugin#gt;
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
        +attribution: String?
        +files: List#lt;String#gt;
        +folder: KindFolder
        +licence: String?
        +manifest: PluginManifest
        +precedence: List#lt;PluginId#gt;?
        +root: String
    }
    class `Decoded`~out T~ {
        <<sealed interface>>
    }
    class `Decoded.Read`~out T~ {
        +notPlayed: List#lt;NotPlayedYet#gt;
        +value: T
    }
    class `Decoded.Refused` {
        +flaws: List#lt;Flaw#gt;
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
        +bytes: ByteArray
        +text: String
    }
    class `Flaw` {
        <<data>>
        +at: String
        +message: String
        +problem: Problem
    }
    class `Folders` {
        ~locate(path: String) Folders.Located
    }
    class `Folders.Located` {
        <<data>>
        +file: Path
        +folder: Path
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
        Worlds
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
    class `ManifestRead.Written` {
        +attribution: String?
        +kind: Kind
        +licence: String?
        +manifest: PluginManifest
        +precedence: List#lt;PluginId#gt;?
    }
    class `ManifestReader` {
        +read(yaml: Yaml) ManifestRead
    }
    class `NotPlayedYet` {
        <<data>>
        +at: String
        +piece: String
        ~within(place: String) NotPlayedYet
    }
    class `Problem` {
        <<sealed interface>>
        +message: String
        +stops: Boolean
    }
    class `Problem.AboveWhole` {
        <<data object>>
        +message: String
        +stops: Boolean
    }
    class `Problem.BelowWhole` {
        <<data object>>
        +message: String
        +stops: Boolean
    }
    class `Problem.Blank` {
        <<data object>>
        +message: String
        +stops: Boolean
    }
    class `Problem.ChoicePlace` {
        <<data object>>
        +message: String
        +stops: Boolean
    }
    class `Problem.DotSegments` {
        <<data object>>
        +message: String
        +stops: Boolean
    }
    class `Problem.FewerCompanions` {
        <<data object>>
        +message: String
        +stops: Boolean
    }
    class `Problem.InvalidInput` {
        <<data object>>
        +message: String
        +stops: Boolean
    }
    class `Problem.InvalidKey` {
        <<data object>>
        +message: String
        +stops: Boolean
    }
    class `Problem.Missing` {
        <<data object>>
        +message: String
        +stops: Boolean
    }
    class `Problem.NeedsBound` {
        <<data object>>
        +message: String
        +stops: Boolean
    }
    class `Problem.NoSuchKind` {
        <<data>>
        +kinds: List#lt;String#gt;
        +message: String
        +stops: Boolean
    }
    class `Problem.NotABookPicture` {
        <<data object>>
        +message: String
        +stops: Boolean
    }
    class `Problem.NotADie` {
        <<data object>>
        +message: String
        +stops: Boolean
    }
    class `Problem.NotCaretRange` {
        <<data object>>
        +message: String
        +stops: Boolean
    }
    class `Problem.NotContentId` {
        <<data object>>
        +message: String
        +stops: Boolean
    }
    class `Problem.NotOneOf` {
        <<data>>
        +message: String
        +options: List#lt;String#gt;
        +stops: Boolean
    }
    class `Problem.NotPlayedWithoutReason` {
        <<data object>>
        +message: String
        +stops: Boolean
    }
    class `Problem.NotPluginId` {
        <<data object>>
        +message: String
        +stops: Boolean
    }
    class `Problem.NotPositive` {
        <<data object>>
        +message: String
        +stops: Boolean
    }
    class `Problem.NotRecord` {
        <<data>>
        +message: String
        +received: Shape
        +stops: Boolean
    }
    class `Problem.NotSectionRange` {
        <<data object>>
        +message: String
        +stops: Boolean
    }
    class `Problem.NotSlug` {
        <<data object>>
        +message: String
        +stops: Boolean
    }
    class `Problem.NotSpdxExpression` {
        <<data object>>
        +message: String
        +stops: Boolean
    }
    class `Problem.NotSystemRequirement` {
        <<data object>>
        +message: String
        +stops: Boolean
    }
    class `Problem.NotVersion` {
        <<data object>>
        +message: String
        +stops: Boolean
    }
    class `Problem.NotWhole` {
        <<data object>>
        +message: String
        +stops: Boolean
    }
    class `Problem.OutsideAssets` {
        <<data object>>
        +message: String
        +stops: Boolean
    }
    class `Problem.RowMisfit` {
        <<data>>
        +message: String
        +row: Int
        +stops: Boolean
    }
    class `Problem.TooBig` {
        <<data>>
        +message: String
        +most: Int
        +stops: Boolean
    }
    class `Problem.TooFew` {
        <<data>>
        +least: Int
        +message: String
        +stops: Boolean
    }
    class `Problem.TooShort` {
        <<data>>
        +least: Int
        +message: String
        +stops: Boolean
    }
    class `Problem.TooSmall` {
        <<data>>
        +least: Int
        +message: String
        +stops: Boolean
    }
    class `Problem.UnknownKeys` {
        +keys: List#lt;String#gt;
        +message: String
        +stops: Boolean
    }
    class `Problem.WrongShape` {
        <<data>>
        +expected: Shape
        +message: String
        +received: Shape
        +stops: Boolean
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
        +of(entries: List#lt;Pair#lt;String, Yaml#gt;#gt;)$ Yaml.Mapping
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
        +of(items: List#lt;Yaml#gt;)$ Yaml.Sequence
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
    `Decoded` <|.. `Decoded.Read` : Decoded#lt;T#gt;
    `Decoded` <|.. `Decoded.Refused` : Decoded#lt;Nothing#gt;
    `FileText` <|.. `FileText.Failed`
    `FileText` <|.. `FileText.Missing`
    `FileText` <|.. `FileText.Read`
    `ManifestRead` <|.. `ManifestRead.Refused`
    `ManifestRead` <|.. `ManifestRead.Written`
    `Problem` <|.. `Problem.AboveWhole`
    `Problem` <|.. `Problem.BelowWhole`
    `Problem` <|.. `Problem.Blank`
    `Problem` <|.. `Problem.ChoicePlace`
    `Problem` <|.. `Problem.DotSegments`
    `Problem` <|.. `Problem.FewerCompanions`
    `Problem` <|.. `Problem.InvalidInput`
    `Problem` <|.. `Problem.InvalidKey`
    `Problem` <|.. `Problem.Missing`
    `Problem` <|.. `Problem.NeedsBound`
    `Problem` <|.. `Problem.NoSuchKind`
    `Problem` <|.. `Problem.NotABookPicture`
    `Problem` <|.. `Problem.NotADie`
    `Problem` <|.. `Problem.NotCaretRange`
    `Problem` <|.. `Problem.NotContentId`
    `Problem` <|.. `Problem.NotOneOf`
    `Problem` <|.. `Problem.NotPlayedWithoutReason`
    `Problem` <|.. `Problem.NotPluginId`
    `Problem` <|.. `Problem.NotPositive`
    `Problem` <|.. `Problem.NotRecord`
    `Problem` <|.. `Problem.NotSectionRange`
    `Problem` <|.. `Problem.NotSlug`
    `Problem` <|.. `Problem.NotSpdxExpression`
    `Problem` <|.. `Problem.NotSystemRequirement`
    `Problem` <|.. `Problem.NotVersion`
    `Problem` <|.. `Problem.NotWhole`
    `Problem` <|.. `Problem.OutsideAssets`
    `Problem` <|.. `Problem.RowMisfit`
    `Problem` <|.. `Problem.TooBig`
    `Problem` <|.. `Problem.TooFew`
    `Problem` <|.. `Problem.TooShort`
    `Problem` <|.. `Problem.TooSmall`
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
    `Catalog` *-- `Catalog.Plugin` : met, plugins
    `Decoded.Read` --> `NotPlayedYet` : notPlayed
    `Decoded.Refused` --> `Flaw` : flaws
    `Flaw` --> `Problem` : problem
    `KindFolder` --> `Kind` : kind
    `ManifestRead.Refused` --> `Flaw` : flaws
    `ManifestRead.Written` --> `Kind` : kind
    `ManifestReader` --> `Flaw` : flaws
    `Problem.NotRecord` --> `Shape` : received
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
