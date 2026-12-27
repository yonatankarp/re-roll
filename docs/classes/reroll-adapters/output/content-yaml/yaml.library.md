# `yaml.library`

The classes of `com.yonatankarp.reroll.yaml.library`, in `reroll-adapters/output/content-yaml`. Generated from the compiled classes by `./gradlew :reroll-tools:architecture:generate`, and checked by
`./gradlew check`; do not edit. How to read it:
[architecture.md, section 5](../../../../architecture.md#5-level-4-classes).

```mermaid
classDiagram
    class `BookSections` {
        +heading(at: String) String?
        +resolve(id: String) String?
        +resolveAll(links: List#lt;String#gt;) List#lt;String#gt;
        +under(storage: Folders, roots: List#lt;String#gt;)$ BookSections
    }
    class `CoverageFile` {
        +adventure: List#lt;String#gt;?
        +edition: String?
        +links: List#lt;Pair#lt;String, List#lt;String#gt;#gt;#gt;
        +manifest: Yaml?
        +members: List#lt;Pair#lt;String, List#lt;String#gt;#gt;#gt;
        +of(written: Yaml?)$ Decoded#lt;CoverageFile#gt;
        +rules: List#lt;CoverageFile.Rule#gt;
    }
    class `CoverageFile.Match` {
        <<sealed interface>>
    }
    class `CoverageFile.Match.AnyKind` {
        <<data object>>
    }
    class `CoverageFile.Match.Kinds` {
        +kinds: List#lt;String#gt;
    }
    class `CoverageFile.Rule` {
        +family: String?
        +heading: Regex?
        +is: String?
        +keyed: Boolean
        +levels: List#lt;Int#gt;?
        +match: CoverageFile.Match?
        +reprints: String?
        +sections: Pair#lt;String, String#gt;?
        +site: String?
    }
    class `CoverageReport` {
        +books: List#lt;CoverageReport.Book#gt;
        +entities: List#lt;Entity#gt;
        +fails: Boolean
        +failures: Int
        +issues: List#lt;Issue#gt;
        +lines() List#lt;String#gt;
    }
    class `CoverageReport.Book` {
        +book: String
        +edition: String
        +members: List#lt;Pair#lt;String, List#lt;String#gt;#gt;#gt;
        +verdicts: List#lt;Verdict#gt;
    }
    class `CoverageSystem` {
        +edition: Function1#lt;String?, String#gt;
        +id: String
        +lore: Set#lt;String#gt;
        +played: List#lt;Pair#lt;String, List#lt;String#gt;#gt;#gt;
    }
    class `Entity` {
        <<data>>
        +about: List#lt;String#gt;
        +book: String?
        +edition: String
        +id: String
        +kind: String
        +library: List#lt;String#gt;
        +linkOnly: Boolean
        +lore: Boolean
        +name: String
        +ofBook: String
        +plugin: String
        +reprint: String?
        +see: String?
    }
    class `EntityIndex` {
        +byId: Map#lt;String, Entity#gt;
        +bySlug: Map#lt;String, List#lt;Entity#gt;#gt;
        +match(heading: String, scope: EntityIndex.Scope) Entity?
    }
    class `EntityIndex.Scope` {
        <<data>>
        +adventure: List#lt;String#gt;?
        +asked: Boolean
        +book: String
        +edition: String
        +kinds: List#lt;String#gt;?
    }
    class `FolderLibrary` {
        +books() List#lt;ShelvedBook#gt;
        +folders() Map#lt;String, Path#gt;
        ~fragmentFault(book: String, file: String, anchor: String?) String?
        +section(book: String, file: String, anchor: String?) String?
        +shippedFaults() List#lt;LibraryFault#gt;
        ~text(book: String, file: String, anchor: String?) String?
    }
    class `FolderLibrary.Index.Read` {
        +fields: Yaml.Mapping?
    }
    class `FolderLibrary.Index.Unread` {
        +why: String
    }
    class `FolderRulingsSource` {
        +rulingMaps() List#lt;Map#lt;String, List#lt;RulingRef#gt;#gt;#gt;
        +section(book: String, file: String) String?
    }
    class `Heading` {
        <<data>>
        +body: String
        +book: String
        +file: String
        +id: String
        +level: Int
        +text: String
    }
    class `ItemVerdict` {
        <<sealed interface>>
        +item: ManifestItem
    }
    class `ItemVerdict.Linked` {
        <<data>>
        +entity: Entity
        +item: ManifestItem
    }
    class `ItemVerdict.Missing` {
        <<data>>
        +item: ManifestItem
        +kind: String
    }
    class `ItemVerdict.NotPlayed` {
        <<data>>
        +item: ManifestItem
    }
    class `ItemVerdict.Structural` {
        <<data>>
        +item: ManifestItem
    }
    class `ItemVerdict.Unmapped` {
        <<data>>
        +item: ManifestItem
    }
    class `LibraryFault` {
        <<data>>
        +book: String
        +file: String
        +message: String
    }
    class `ManifestItem` {
        +id: String
        +level: Int?
        +name: String
        +path: List#lt;String#gt;
        +table: String?
        +what: What
    }
    class `ManifestReport` {
        +books: List#lt;Pair#lt;String, List#lt;ItemVerdict#gt;#gt;#gt;
        +fails: Boolean
        +failures: Int
        +issues: List#lt;Issue#gt;
        +lines() List#lt;String#gt;
    }
    class `ManifestRules` {
        +links: List#lt;Pair#lt;String, List#lt;String#gt;#gt;#gt;
        +of(written: Yaml?)$ Decoded#lt;ManifestRules#gt;
        +rules: List#lt;ManifestRules.Rule#gt;
    }
    class `ManifestRules.Rule` {
        +from: List#lt;String#gt;?
        +id: String?
        +is: String
        +levels: List#lt;Int#gt;?
        +match: List#lt;String#gt;?
        +name: Regex?
        +path: Regex?
        +table: Regex?
        +what: List#lt;What#gt;?
    }
    class `SectionIds` {
        +FILE: String$
        +aliases: Map#lt;String, String#gt;
        +ids: List#lt;String#gt;
        +of(text: String)$ SectionIds?
        +resolve(id: String) String?
    }
    class `ShelvedPlugin` {
        +edition: String?
        +files: List#lt;String#gt;
        +id: String
        +kind: String
        +requires: List#lt;String#gt;
        +root: String
        +system: String?
    }
    class `Variants` {
        +loose: List#lt;String#gt;
        +named: List#lt;String#gt;
        +of(heading: String)$ Variants
    }
    class `Verdict` {
        <<sealed interface>>
        +heading: Heading
        +kind: String
    }
    class `Verdict.Linked` {
        <<data>>
        +entities: List#lt;Entity#gt;
        +entity: Entity
        +heading: Heading
        +kind: String
        +others: List#lt;Entity#gt;
    }
    class `Verdict.Missing` {
        <<data>>
        +heading: Heading
        +kind: String
    }
    class `Verdict.Structural` {
        <<data>>
        +heading: Heading
        +kind: String
    }
    class `What` {
        <<enum>>
        Heading
        Row
        RunIn
        StatBlock
        +written: String
    }
    `CoverageFile.Match` <|.. `CoverageFile.Match.AnyKind`
    `CoverageFile.Match` <|.. `CoverageFile.Match.Kinds`
    `FolderLibrary.Index` <|.. `FolderLibrary.Index.Read`
    `FolderLibrary.Index` <|.. `FolderLibrary.Index.Unread`
    `ItemVerdict` <|.. `ItemVerdict.Linked`
    `ItemVerdict` <|.. `ItemVerdict.Missing`
    `ItemVerdict` <|.. `ItemVerdict.NotPlayed`
    `ItemVerdict` <|.. `ItemVerdict.Structural`
    `ItemVerdict` <|.. `ItemVerdict.Unmapped`
    `LibrarySource` <|.. `FolderLibrary`
    `RulingsSource` <|.. `FolderRulingsSource`
    `Verdict` <|.. `Verdict.Linked`
    `Verdict` <|.. `Verdict.Missing`
    `Verdict` <|.. `Verdict.Structural`
    `BookSections` --> `SectionIds` : records
    `CoverageFile.Rule` --> `CoverageFile.Match` : match
    `CoverageFile` *-- `CoverageFile.Rule` : rules
    `CoverageReport.Book` --> `Verdict` : verdicts
    `CoverageReport` *-- `CoverageReport.Book` : books
    `CoverageReport` --> `Entity` : entities
    `EntityIndex` --> `Entity` : byId, bySlug, bySuffix, slugs
    `ItemVerdict.Linked` --> `Entity` : entity
    `ItemVerdict.Linked` --> `ManifestItem` : item
    `ItemVerdict.Missing` --> `ManifestItem` : item
    `ItemVerdict.NotPlayed` --> `ManifestItem` : item
    `ItemVerdict.Structural` --> `ManifestItem` : item
    `ItemVerdict.Unmapped` --> `ManifestItem` : item
    `ItemVerdict` --> `ManifestItem` : item
    `ManifestItem` --> `What` : what
    `ManifestReport` --> `ItemVerdict` : books
    `ManifestRules.Rule` --> `What` : what
    `ManifestRules` *-- `ManifestRules.Rule` : rules
    `Verdict.Linked` --> `Entity` : entities, entity, others
    `Verdict.Linked` --> `Heading` : heading
    `Verdict.Missing` --> `Heading` : heading
    `Verdict.Structural` --> `Heading` : heading
    `Verdict` --> `Heading` : heading
```
