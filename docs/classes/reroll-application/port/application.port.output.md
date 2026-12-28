# `application.port.output`

The classes of `com.yonatankarp.reroll.application.port.output`, in `reroll-application/port`. Generated from the compiled classes by `./gradlew :reroll-tools:architecture:generate`, and checked by
`./gradlew check`; do not edit. How to read it:
[architecture.md, section 5](../../../architecture.md#5-level-4-classes).

```mermaid
classDiagram
    class `ContentFolder` {
        <<interface>>
        +open()* Unit
        +pickZip()* ByteArray?
    }
    class `ContentInstaller` {
        <<interface>>
        +install(zip: ByteArray)* ZipInstalled
    }
    class `ContentSource` {
        <<interface>>
        +adventures()* List#lt;AdventureCard#gt;
        +forget() Unit
        +open(adventure: PluginId)* Opened
        +plugins()* Set#lt;PluginId#gt;
        +rootsOutside()* List#lt;String#gt;
    }
    class `Downloaded` {
        <<sealed interface>>
    }
    class `Downloaded.Failed` {
        <<data>>
        +said: String
    }
    class `Downloaded.Zip` {
        +bytes: ByteArray
    }
    class `IndexedPackage` {
        <<data>>
        +file: String
        +id: PackageId
        +kinds: List#lt;PackageKind#gt;
        +plugins: List#lt;IndexedPlugin#gt;
        +sha256: String
        +size: Long
        +title: String
    }
    class `IndexedPlugin` {
        <<data>>
        +id: PluginId
        +requires: List#lt;PluginId#gt;
    }
    class `InstalledFrom` {
        <<data>>
        +repo: StoreRepo
        +sha256: String
    }
    class `Latest` {
        <<sealed interface>>
    }
    class `Latest.Failed` {
        <<data>>
        +said: String
    }
    class `Latest.Found` {
        <<data>>
        +installers: Map#lt;Platform, Installer#gt;
        +version: Version
    }
    class `LibrarySource` {
        <<interface>>
        +books()* List#lt;ShelvedBook#gt;
        +section(book: String, file: String, anchor: String?)* String?
    }
    class `OfficialSheet` {
        <<interface>>
        +fill(sheet: Sheet)* Unit
        +found()* Boolean
    }
    class `Opened` {
        <<sealed interface>>
    }
    class `Opened.Ready` {
        +table: Table
    }
    class `Opened.Refused` {
        +issues: List#lt;Issue#gt;
    }
    class `PictureSource` {
        <<interface>>
        +read(path: PicturePath)* Picture
    }
    class `PluginStamp` {
        <<data>>
        +fingerprint: String
        +plugin: PluginId
        +version: Version
    }
    class `Presentation` {
        +ambience(scene: Scene.Id, text: String) Ambience
        +chapterPicture(scene: Scene.Id) PicturePath?
        +linking(sections: Function1#lt;Scene.Id, List#lt;BookSection#gt;#gt;) Presentation
        +picture(scene: Scene.Id) PicturePath?
        +reading(text: String) SoundPath?
        +sections(scene: Scene.Id) List#lt;BookSection#gt;
        +title(scene: Scene.Id) String
    }
    class `Printer` {
        <<interface>>
        +print(sheet: Sheet, place: String)* Unit
    }
    class `ReleaseSource` {
        <<interface>>
        +latest()* Latest
    }
    class `RulingsSource` {
        <<interface>>
        +rulingMaps()* List#lt;Map#lt;String, List#lt;RulingRef#gt;#gt;#gt;
        +section(book: String, file: String)* String?
    }
    class `SaveFormat`~S : SystemState, F : SystemFrame, R : Resume#lt;F#gt;, E : SystemEffect, V : SystemEvent~ {
        <<interface>>
        +read(text: SavedText)* SaveFormat.Read#lt;S, F, R, E, V#gt;
        +write(save: Save#lt;S, F, R, E, V#gt;, plugins: List#lt;PluginStamp#gt;)* SavedText
    }
    class `SaveFormat.Read`~out S : SystemState, out F : SystemFrame, out R : Resume#lt;F#gt;, out E : SystemEffect, out V : SystemEvent~ {
        <<sealed interface>>
    }
    class `SaveFormat.Read.Saved`~out S : SystemState, out F : SystemFrame, out R : Resume#lt;F#gt;, out E : SystemEffect, out V : SystemEvent~ {
        <<data>>
        +plugins: List#lt;PluginStamp#gt;
        +save: Save#lt;S, F, R, E, V#gt;
    }
    class `SaveFormat.Read.Unreadable` {
        <<data>>
        +flaw: SaveFlaw
    }
    class `SaveStore` {
        <<interface>>
        +delete(name: SaveName)* Deleted
        +list()* List#lt;SaveStore.Listed#gt;
        +read(name: SaveName)* SaveStore.Read
        +write(name: SaveName, text: SavedText, card: SaveCard)* Saved
    }
    class `SaveStore.Listed` {
        <<sealed interface>>
        +name: SaveName
    }
    class `SaveStore.Listed.Bare` {
        <<data>>
        +name: SaveName
    }
    class `SaveStore.Listed.Carded` {
        <<data>>
        +card: SaveCard
        +name: SaveName
    }
    class `SaveStore.Listed.Unreadable` {
        <<data>>
        +name: SaveName
        +said: String
    }
    class `SaveStore.Read` {
        <<sealed interface>>
    }
    class `SaveStore.Read.Found` {
        <<data>>
        +text: SavedText
    }
    class `SaveStore.Read.Missing` {
        <<data object>>
    }
    class `SaveStore.Read.NotRead` {
        <<data>>
        +said: String
    }
    class `SeedSource` {
        <<interface>>
        +next()* Seed
    }
    class `SeenChapters` {
        <<interface>>
        +markSeen(run: String, chapter: String)* Unit
        +seen(run: String)* Set#lt;String#gt;
    }
    class `SoundSource` {
        <<interface>>
        +read(path: SoundPath)* Sound
    }
    class `StoreIndex` {
        <<sealed interface>>
    }
    class `StoreIndex.Read` {
        <<data>>
        +packages: List#lt;IndexedPackage#gt;
    }
    class `StoreIndex.Unread` {
        <<data>>
        +said: String
        +tokenRefused: Boolean
    }
    class `StoreInstalls` {
        <<interface>>
        +installed()* Map#lt;PackageId, InstalledFrom#gt;
        +keep(pkg: PackageId, repo: StoreRepo, sha256: String)* Unit
    }
    class `StoreList` {
        <<interface>>
        +keep(repos: List#lt;StoreRepo#gt;)* Unit
        +repos()* List#lt;StoreRepo#gt;
    }
    class `StoreShelves` {
        <<interface>>
        +download(repo: StoreRepo, token: String?, pkg: IndexedPackage)* Downloaded
        +index(repo: StoreRepo, token: String?)* StoreIndex
    }
    class `StoreTokens` {
        <<interface>>
        +forget(repo: StoreRepo)* Unit
        +keep(repo: StoreRepo, token: String)* TokenKept
        +kept(repo: StoreRepo)* TokenKept
        +token(repo: StoreRepo)* String?
    }
    class `SystemView`~S : SystemState, F : SystemFrame, R : Resume#lt;F#gt;, V : SystemEvent~ {
        <<interface>>
        +card(pending: Pending#lt;F, R#gt;, state: S) Card?
        +choices(pending: Pending#lt;F, R#gt;, state: S)* List#lt;ChoiceGroup#gt;
        +clue(text: String) String?
        +combat(pending: Pending#lt;F, R#gt;, state: S) Combat?
        +creation(pending: Pending#lt;F, R#gt;, state: S) Creation?
        +cue(occurrence: Occurrence#lt;V#gt;, before: S) Cue?
        +icon(occurrence: Occurrence#lt;V#gt;, before: S) Icon?
        +line(occurrence: Occurrence#lt;V#gt;, before: S)* String?
        +moment(said: List#lt;Telling.Said#lt;S, V#gt;#gt;, pending: Pending#lt;F, R#gt;, state: S) Card?
        +moment(said: List#lt;Telling.Said#lt;S, V#gt;#gt;, state: S) Card?
        +party(state: S)* List#lt;Sheet#gt;
        +playerDied(state: S)* Boolean
        +prompt(pending: Pending#lt;F, R#gt;, state: S) String?
        +rest(option: Option.Id, state: S) Rest?
        +roll(event: V, before: S) Roll?
        +round(state: S) Int?
        +shop(pending: Pending#lt;F, R#gt;, state: S) Shop?
        +tally(said: List#lt;Telling.Said#lt;S, V#gt;#gt;) List#lt;String#gt;
    }
    class `ThisMachine` {
        <<interface>>
        +platform: Platform?
        +showRelease(update: Update)* Result#lt;Unit#gt;
        +version: Version
    }
    `Downloaded` <|.. `Downloaded.Failed`
    `Downloaded` <|.. `Downloaded.Zip`
    `Latest` <|.. `Latest.Failed`
    `Latest` <|.. `Latest.Found`
    `Opened` <|.. `Opened.Ready`
    `Opened` <|.. `Opened.Refused`
    `SaveFormat.Read` <|.. `SaveFormat.Read.Saved` : SaveFormat.Read#lt;S, F, R, E, V#gt;
    `SaveFormat.Read` <|.. `SaveFormat.Read.Unreadable` : SaveFormat.Read#lt;Nothing, Nothing, Nothing, Nothing, Nothing#gt;
    `SaveStore.Listed` <|.. `SaveStore.Listed.Bare`
    `SaveStore.Listed` <|.. `SaveStore.Listed.Carded`
    `SaveStore.Listed` <|.. `SaveStore.Listed.Unreadable`
    `SaveStore.Read` <|.. `SaveStore.Read.Found`
    `SaveStore.Read` <|.. `SaveStore.Read.Missing`
    `SaveStore.Read` <|.. `SaveStore.Read.NotRead`
    `StoreIndex` <|.. `StoreIndex.Read`
    `StoreIndex` <|.. `StoreIndex.Unread`
    `IndexedPackage` --> `IndexedPlugin` : plugins
    `SaveFormat.Read.Saved` --> `PluginStamp` : plugins
    `StoreIndex.Read` --> `IndexedPackage` : packages
```
