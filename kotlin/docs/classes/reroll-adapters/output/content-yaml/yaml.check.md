# `yaml.check`

The classes of `com.yonatankarp.reroll.yaml.check`, in `reroll-adapters/output/content-yaml`. Generated from the compiled classes by `./gradlew :reroll-tools:architecture:generate`, and checked by
`./gradlew check`; do not edit. How to read it:
[architecture.md, section 5](../../../../architecture.md#5-level-4-classes).

```mermaid
classDiagram
    class `Credits` {
        <<sealed interface>>
        +of(credits: Yaml?)$ Credits
    }
    class `Credits.Malformed` {
        +at: String
        +problem: String
    }
    class `Credits.Read` {
        +files: List#lt;String#gt;
    }
    class `PackFinding` {
        <<sealed interface>>
        +issue: Issue
    }
    class `PackFinding.Broken` {
        <<sealed interface>>
    }
    class `PackFinding.ChapterOfNoScene` {
        <<data>>
        +chapter: String
        +file: String
        +issue: Issue
        +picture: String
        +plugin: PluginId
    }
    class `PackFinding.CoverOfNoPlugin` {
        <<data>>
        +covered: String
        +file: String
        +issue: Issue
        +picture: String
        +plugin: PluginId
    }
    class `PackFinding.CreditedNotThere` {
        <<data>>
        +credited: String
        +file: String
        +issue: Issue
        +plugin: PluginId
    }
    class `PackFinding.CreditsMalformed` {
        <<data>>
        +at: String
        +file: String
        +issue: Issue
        +plugin: PluginId
        +problem: String
    }
    class `PackFinding.EncounterPictureMissing` {
        <<data>>
        +file: String
        +issue: Issue
        +plugin: PluginId
    }
    class `PackFinding.IndexNotAList` {
        <<data>>
        +file: String
        +issue: Issue
        +plugin: PluginId
    }
    class `PackFinding.LibraryCoverage` {
        <<data>>
        +book: String
        +folder: String
        +issue: Issue
    }
    class `PackFinding.Lint` {
        <<data>>
        +entry: String
        +issue: Issue
        +plugin: PluginId
        +reason: String
    }
    class `PackFinding.NeedsWorld` {
        <<data>>
        +issue: Issue
        +plugin: PluginId
        +world: PluginId
    }
    class `PackFinding.NoSuchPicture` {
        <<data>>
        +file: String
        +issue: Issue
        +picture: String
        +plugin: PluginId
    }
    class `PackFinding.NotAPicture` {
        <<data>>
        +file: String
        +issue: Issue
        +picture: String
        +plugin: PluginId
    }
    class `PackFinding.NotLoadedContent` {
        <<data>>
        +file: String
        +issue: Issue
        +picture: String
        +plugin: PluginId
        +shown: String
    }
    class `PackFinding.NotPlayedYet` {
        <<sealed interface>>
    }
    class `PackFinding.Piece` {
        <<data>>
        +issue: Issue
        +notPlayed: Content.NotPlayed
    }
    class `PackFinding.Refused` {
        <<data>>
        +issue: Issue
    }
    class `PackFinding.Scanned` {
        <<data>>
        +finding: Catalog.Finding
        +issue: Issue
    }
    class `PackFinding.SceneArtNotAPicture` {
        <<data>>
        +file: String
        +issue: Issue
        +plugin: PluginId
        +scene: String
    }
    class `PackFinding.Uncredited` {
        <<data>>
        +file: String
        +issue: Issue
        +plugin: PluginId
    }
    class `PackFinding.UnplayedFolder` {
        <<data>>
        +folder: String
        +issue: Issue
        +plugin: PluginId
    }
    class `PackFinding.WorldPlugin` {
        <<data>>
        +file: String
        +issue: Issue
        +plugin: String
    }
    class `PackReport` {
        +checked: List#lt;PluginId#gt;
        +findings: List#lt;PackFinding#gt;
        +unread: List#lt;PluginId#gt;
    }
    `Credits` <|.. `Credits.Malformed`
    `Credits` <|.. `Credits.Read`
    `PackFinding.Broken` <|.. `PackFinding.ChapterOfNoScene`
    `PackFinding.Broken` <|.. `PackFinding.CoverOfNoPlugin`
    `PackFinding.Broken` <|.. `PackFinding.CreditedNotThere`
    `PackFinding.Broken` <|.. `PackFinding.CreditsMalformed`
    `PackFinding.Broken` <|.. `PackFinding.EncounterPictureMissing`
    `PackFinding.Broken` <|.. `PackFinding.IndexNotAList`
    `PackFinding.Broken` <|.. `PackFinding.Lint`
    `PackFinding.Broken` <|.. `PackFinding.NoSuchPicture`
    `PackFinding.Broken` <|.. `PackFinding.NotAPicture`
    `PackFinding.Broken` <|.. `PackFinding.NotLoadedContent`
    `PackFinding.Broken` <|.. `PackFinding.Refused`
    `PackFinding.Broken` <|.. `PackFinding.Scanned`
    `PackFinding.Broken` <|.. `PackFinding.SceneArtNotAPicture`
    `PackFinding.Broken` <|.. `PackFinding.Uncredited`
    `PackFinding.NotPlayedYet` <|.. `PackFinding.LibraryCoverage`
    `PackFinding.NotPlayedYet` <|.. `PackFinding.NeedsWorld`
    `PackFinding.NotPlayedYet` <|.. `PackFinding.Piece`
    `PackFinding.NotPlayedYet` <|.. `PackFinding.UnplayedFolder`
    `PackFinding.NotPlayedYet` <|.. `PackFinding.WorldPlugin`
    `PackFinding` <|.. `PackFinding.Broken`
    `PackFinding` <|.. `PackFinding.NotPlayedYet`
    `PackReport` --> `PackFinding` : findings
```
