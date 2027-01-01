# `yaml.check`

The classes of `com.yonatankarp.reroll.yaml.check`, in `reroll-adapters/output/content-yaml`. Generated from the compiled classes by `./gradlew :reroll-tools:architecture:generate`, and checked by
`./gradlew check`; do not edit. How to read it:
[architecture.md, section 5](../../../../architecture.md#5-level-4-classes).

```mermaid
classDiagram
    class `BookArtCheck` {
        +findings(npcs: Set#lt;String#gt;) List#lt;PackFinding#gt;
        +hold(content: Content.Read#lt;*, *, *, *, *#gt;) Unit
    }
    class `PackFinding` {
        <<sealed interface>>
        +issue: Issue
    }
    class `PackFinding.BookIndexBorrowers` {
        <<data>>
        +book: String
        +file: String
        +issue: Issue
    }
    class `PackFinding.BookIndexNotAList` {
        <<data>>
        +book: String
        +file: String
        +issue: Issue
    }
    class `PackFinding.BookIndexNotAPicture` {
        <<data>>
        +book: String
        +file: String
        +issue: Issue
        +picture: String
    }
    class `PackFinding.BookIndexNotLoaded` {
        <<data>>
        +book: String
        +file: String
        +issue: Issue
        +picture: String
        +shown: String
    }
    class `PackFinding.BookIndexPictureMissing` {
        <<data>>
        +book: String
        +file: String
        +issue: Issue
        +picture: String
    }
    class `PackFinding.BookPictureMissing` {
        <<data>>
        +entry: String
        +issue: Issue
        +picture: String
        +plugin: PluginId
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
    class `PackFinding.HeroOfNothing` {
        <<data>>
        +file: String
        +issue: Issue
        +kind: String
        +owner: String
        +picture: String
        +shown: String
    }
    class `PackFinding.IndexNotAList` {
        <<data>>
        +file: String
        +issue: Issue
        +plugin: PluginId
    }
    class `PackFinding.LibraryBroken` {
        <<data>>
        +fault: LibraryFault
        +issue: Issue
    }
    class `PackFinding.LinkToNoSection` {
        <<data>>
        +issue: Issue
        +link: String
        +plugin: PluginId
        +root: String
        +scene: String
        +why: String
    }
    class `PackFinding.Lint` {
        <<data>>
        +entry: String
        +issue: Issue
        +plugin: PluginId
        +reason: String
    }
    class `PackFinding.Misshapen` {
        <<data>>
        +issue: Issue
    }
    class `PackFinding.NoLicence` {
        <<data>>
        +file: String
        +issue: Issue
        +plugin: PluginId
    }
    class `PackFinding.NoSuchFighter` {
        <<data>>
        +fighter: String
        +file: String
        +issue: Issue
        +plugin: PluginId
    }
    class `PackFinding.NoSuchNpc` {
        <<data>>
        +file: String
        +issue: Issue
        +owner: String
        +person: String
        +picture: String
    }
    class `PackFinding.NoSuchPicture` {
        <<data>>
        +file: String
        +issue: Issue
        +picture: String
        +plugin: PluginId
    }
    class `PackFinding.NotAFace` {
        <<data>>
        +file: String
        +issue: Issue
        +owner: String
        +picture: String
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
    class `PackFinding.ShownTwice` {
        <<data>>
        +file: String
        +issue: Issue
        +owner: String
        +pictures: List#lt;String#gt;
        +shown: String
    }
    class `PackFinding.Uncredited` {
        <<data>>
        +file: String
        +issue: Issue
        +plugin: PluginId
    }
    class `PackFinding.UnknownReference` {
        <<data>>
        +file: String
        +issue: Issue
        +plugin: PluginId
        +reference: String
    }
    class `PackFinding.UnplayedFolder` {
        <<data>>
        +folder: String
        +issue: Issue
        +plugin: PluginId
    }
    class `PackReport` {
        +checked: List#lt;PluginId#gt;
        +coverage: CoverageReport
        +findings: List#lt;PackFinding#gt;
        +manifests: ManifestReport?
    }
    class `RunBound`~in C : Check~ {
        <<sealed interface>>
    }
    class `RunBound.Linking`~in C : Check~ {
        +fighters: Set#lt;String#gt;
        +linked: Function1#lt;SceneLinks#lt;C#gt;, List#lt;String#gt;#gt;
    }
    class `RunBound.Refused` {
        +issues: List#lt;Issue#gt;
    }
    class `UnreadFiles` {
        +files: List#lt;String#gt;
        +plugin: PluginId
        +root: String
    }
    class `UnreadReference` {
        +folder: String
        +path: List#lt;String#gt;
    }
    class `Written.Read` {
        +yaml: Yaml
    }
    class `Written.Unreadable` {
        +reason: String
    }
    `PackFinding.Broken` <|.. `PackFinding.BookIndexBorrowers`
    `PackFinding.Broken` <|.. `PackFinding.BookIndexNotAList`
    `PackFinding.Broken` <|.. `PackFinding.BookIndexNotAPicture`
    `PackFinding.Broken` <|.. `PackFinding.BookIndexNotLoaded`
    `PackFinding.Broken` <|.. `PackFinding.BookIndexPictureMissing`
    `PackFinding.Broken` <|.. `PackFinding.BookPictureMissing`
    `PackFinding.Broken` <|.. `PackFinding.ChapterOfNoScene`
    `PackFinding.Broken` <|.. `PackFinding.CoverOfNoPlugin`
    `PackFinding.Broken` <|.. `PackFinding.CreditedNotThere`
    `PackFinding.Broken` <|.. `PackFinding.CreditsMalformed`
    `PackFinding.Broken` <|.. `PackFinding.EncounterPictureMissing`
    `PackFinding.Broken` <|.. `PackFinding.HeroOfNothing`
    `PackFinding.Broken` <|.. `PackFinding.IndexNotAList`
    `PackFinding.Broken` <|.. `PackFinding.LibraryBroken`
    `PackFinding.Broken` <|.. `PackFinding.LinkToNoSection`
    `PackFinding.Broken` <|.. `PackFinding.Lint`
    `PackFinding.Broken` <|.. `PackFinding.Misshapen`
    `PackFinding.Broken` <|.. `PackFinding.NoLicence`
    `PackFinding.Broken` <|.. `PackFinding.NoSuchFighter`
    `PackFinding.Broken` <|.. `PackFinding.NoSuchNpc`
    `PackFinding.Broken` <|.. `PackFinding.NoSuchPicture`
    `PackFinding.Broken` <|.. `PackFinding.NotAFace`
    `PackFinding.Broken` <|.. `PackFinding.NotAPicture`
    `PackFinding.Broken` <|.. `PackFinding.NotLoadedContent`
    `PackFinding.Broken` <|.. `PackFinding.Refused`
    `PackFinding.Broken` <|.. `PackFinding.Scanned`
    `PackFinding.Broken` <|.. `PackFinding.SceneArtNotAPicture`
    `PackFinding.Broken` <|.. `PackFinding.ShownTwice`
    `PackFinding.Broken` <|.. `PackFinding.Uncredited`
    `PackFinding.Broken` <|.. `PackFinding.UnknownReference`
    `PackFinding.NotPlayedYet` <|.. `PackFinding.Piece`
    `PackFinding.NotPlayedYet` <|.. `PackFinding.UnplayedFolder`
    `PackFinding` <|.. `PackFinding.Broken`
    `PackFinding` <|.. `PackFinding.NotPlayedYet`
    `RunBound` <|.. `RunBound.Linking` : RunBound#lt;C#gt;
    `RunBound` <|.. `RunBound.Refused` : RunBound#lt;Check#gt;
    `Written` <|.. `Written.Read`
    `Written` <|.. `Written.Unreadable`
    `PackReport` --> `PackFinding` : findings
```
