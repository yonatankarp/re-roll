# `desktop`

The classes of `com.yonatankarp.reroll.desktop`, in `reroll-app/desktop`. Generated from the compiled classes by `./gradlew :reroll-tools:architecture:generate`, and checked by
`./gradlew check`; do not edit. How to read it:
[architecture.md, section 5](../../../architecture.md#5-level-4-classes).

```mermaid
classDiagram
    class `DesktopFolder` {
        +open() Unit
        +pickZip() ByteArray?
    }
    class `DndHead` {
        <<data>>
        +background: String?
        +classes: String?
        +experience: String?
        +of(subtitle: String?)$ DndHead
        +species: String?
        +subclass: String?
    }
    class `FormFields` {
        <<data>>
        +text: Map#lt;String, String#gt;
        +ticked: Set#lt;String#gt;
    }
    class `OfficialForm` {
        +fill(sheet: Sheet) Unit
        +found() Boolean
    }
    class `PdfPrinter` {
        +print(sheet: Sheet, place: String) Unit
    }
    class `PreferencesFile` {
        +read() Preferences
        +write(preferences: Preferences) Unit
    }
    class `PreferencesKeeper` {
        +chosen(preferences: Preferences) Unit
        +kept: Preferences
        +quit(exit: Function0#lt;Unit#gt;) Unit
        +resized(width: Int, height: Int) Unit
    }
    class `PrintedPage` {
        +ink: List#lt;Ink#gt;
        +picture: BufferedImage
    }
    class `RandomSeeds` {
        <<object>>
        +next() Seed
    }
    class `ScreenRoom` {
        +least() Dimension
        +opening(kept: Preferences.Window?) DpSize
    }
    class `SeenChaptersFile` {
        +markSeen(run: String, chapter: String) Unit
        +seen(run: String) Set#lt;String#gt;
    }
    class `SystemViewer` {
        +show(file: Path) Unit
    }
    class `ThisComputer` {
        +platform: Platform?
        +showRelease(update: Update) Result#lt;Unit#gt;
        +version: Version
    }
    class `Viewer` {
        <<interface>>
        +show(file: Path)* Unit
    }
    `ContentFolder` <|.. `DesktopFolder`
    `OfficialSheet` <|.. `OfficialForm`
    `Printer` <|.. `PdfPrinter`
    `SeedSource` <|.. `RandomSeeds`
    `SeenChapters` <|.. `SeenChaptersFile`
    `ThisMachine` <|.. `ThisComputer`
    `Viewer` <|.. `SystemViewer`
    `OfficialForm` --> `FormFields` : fields
    `OfficialForm` --> `Viewer` : viewer
    `PdfPrinter` --> `PrintedPage` : pages
    `PdfPrinter` --> `Viewer` : viewer
```
