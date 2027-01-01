# `application.usecase`

The classes of `com.yonatankarp.reroll.application.usecase`, in `reroll-application/usecase`. Generated from the compiled classes by `./gradlew :reroll-tools:architecture:generate`, and checked by
`./gradlew check`; do not edit. How to read it:
[architecture.md, section 5](../../../architecture.md#5-level-4-classes).

```mermaid
classDiagram
    class `AddStoreService` {
        +invoke(repo: String, token: String) StoreAdded
    }
    class `AnswerDecisionService` {
        +invoke(session: Session, option: Option.Id) Answered
    }
    class `AutosaveService` {
        +invoke(session: Session) Saved
    }
    class `BoundSession`~S : SystemState, C : Check, N : Encounter, F : SystemFrame, E : SystemEffect, P : SystemPredicate, V : SystemEvent, R : Resume#lt;F#gt;~ {
        <<data>>
        +actions: List#lt;ChoiceGroup.Choice#gt;
        +adventure: PluginId
        +ambience: Ambience
        +answer(option: Option.Id) Answered
        +camp: Map#lt;Option.Id, Rest#gt;
        +card: Card?
        +chapter: ChapterArt?
        +choices: List#lt;ChoiceGroup#gt;
        +combat: Combat?
        +creation: Creation?
        +credits: List#lt;String#gt;
        +cues: List#lt;Cue#gt;
        +ended: EndReason?
        +ending: String?
        +endsEarly: Set#lt;Option.Id#gt;
        +inputs: List#lt;Input#gt;
        +leads: List#lt;Lead#gt;
        +lines: List#lt;Line#gt;
        +party: List#lt;Sheet#gt;
        +pending: Decision#lt;*, *#gt;?
        +picture: PicturePath?
        +playerDied: Boolean
        +prompt: String?
        +reading: SoundPath?
        +replayed() Replayed
        +rests: List#lt;ChoiceGroup.Choice#gt;
        +rolls: List#lt;List#lt;Roll#gt;#gt;
        +saved() SavedText
        +scene: String?
        +sceneTitle: String?
        +scenes: List#lt;Scene.Id#gt;
        +sections: List#lt;BookSection#gt;
        +seed: Seed
        +shop: Shop?
        +standsIn: Scene.Id?
        +story: List#lt;Line#gt;
        +suggested(dice: Dice) Option.Id?
        +tally: List#lt;String#gt;
        +told: List#lt;String#gt;
        +tried(option: Option.Id) Trial?
        +undoable: Boolean
        +undone() Undone
        +unforgiving: Boolean
        +visited: Set#lt;Scene.Id#gt;
    }
    class `BoundTable`~S : SystemState, C : Check, N : Encounter, F : SystemFrame, E : SystemEffect, P : SystemPredicate, V : SystemEvent, R : Resume#lt;F#gt;~ {
        ~adventure: PluginId
        ~credits: List#lt;String#gt;
        ~cues(tellings: List#lt;Telling#lt;S, V#gt;#gt;) List#lt;Cue#gt;
        ~game: Game#lt;S, C, N, F, E, P, V, R#gt;
        ~lines(tellings: List#lt;Telling#lt;S, V#gt;#gt;) List#lt;Line#gt;
        +load(text: SavedText) Loaded
        ~plugins: List#lt;PluginStamp#gt;
        ~presentation: Presentation
        ~rolls(tellings: List#lt;Telling#lt;S, V#gt;#gt;) List#lt;Roll#gt;
        ~saves: SaveFormat#lt;S, F, R, E, V#gt;
        +settings: List#lt;SystemSetting#gt;
        +start(seed: Seed, settings: Map#lt;SystemSetting.Id, Option.Id#gt;) Session
        ~tactics: GameSystem#lt;S, C, N, F, E, P, V, R#gt;?
        ~view: SystemView#lt;S, F, R, V#gt;
    }
    class `ChapterOpeningService` {
        +markSeen(session: Session, chapter: String) Unit
        +unseen(session: Session) ChapterArt?
    }
    class `CheckForUpdateService` {
        +invoke() Checked
    }
    class `DeleteSaveService` {
        +invoke(name: SaveName) Deleted
    }
    class `FillOfficialSheetService` {
        +invoke(sheet: Sheet) Unit
    }
    class `FindOfficialSheetService` {
        +invoke() Boolean
    }
    class `ForgetTokenService` {
        +invoke(repo: StoreRepo) Unit
    }
    class `InstallOrder` {
        <<sealed interface>>
    }
    class `InstallOrder.Missing` {
        <<data>>
        +plugin: PluginId
        +title: String
    }
    class `InstallOrder.Steps` {
        <<data>>
        +steps: List#lt;InstallStep#gt;
    }
    class `InstallPackageService` {
        +invoke(repo: StoreRepo, pkg: PackageId) PackageInstalled
    }
    class `InstallStep` {
        <<data>>
        +pkg: IndexedPackage
        +repo: StoreRepo
    }
    class `InstallUpdateService` {
        +invoke(update: Update) Installed
    }
    class `InstallZipService` {
        +invoke() ZipInstalled
    }
    class `ListAdventuresService` {
        +invoke() List#lt;AdventureCard#gt;
        +rootsOutside() List#lt;String#gt;
    }
    class `ListBooksService` {
        +list() List#lt;ShelvedBook#gt;
    }
    class `ListSavesService` {
        +invoke(playing: Session?) List#lt;ListedSave#gt;
    }
    class `ListStoresService` {
        +invoke() List#lt;ListedStore#gt;
    }
    class `LoadRunService` {
        +invoke(name: SaveName) Restored
    }
    class `OpenContentFolderService` {
        +invoke() Unit
    }
    class `PrintSheetService` {
        +invoke(sheet: Sheet, place: String) Unit
    }
    class `ReadPictureService` {
        +invoke(path: PicturePath) Picture
    }
    class `ReadSectionService` {
        +read(book: String, file: String, anchor: String?) SectionText
        +readAloud(book: String, file: String, anchor: String?) List#lt;String#gt;
    }
    class `ReadSoundService` {
        +invoke(path: SoundPath) Sound
    }
    class `RemoveStoreService` {
        +invoke(repo: StoreRepo) Unit
    }
    class `ReplayRunService` {
        <<object>>
        +invoke(session: Session) Replayed
    }
    class `RestartRunService` {
        +invoke(session: Session) Started
    }
    class `RulingsService` {
        +on(book: String, section: String) List#lt;RulingRef#gt;
        +read(ref: RulingRef) RulingText
    }
    class `SaveRunService` {
        +invoke(session: Session, name: String) Saved
    }
    class `SettingsForService` {
        +invoke(adventure: PluginId) Offered
    }
    class `StartRunService` {
        +invoke(adventure: PluginId, settings: Map#lt;SystemSetting.Id, Option.Id#gt;) Started
    }
    class `SuggestAnswerService` {
        <<object>>
        +invoke(session: Session, dice: Dice) Option.Id?
    }
    class `TryChoiceService` {
        <<object>>
        +invoke(session: Session, option: Option.Id) Trial?
    }
    class `UndoAnswerService` {
        +invoke(session: Session) Undone
    }
    `AddStore` <|.. `AddStoreService`
    `AnswerDecision` <|.. `AnswerDecisionService`
    `Autosave` <|.. `AutosaveService`
    `ChapterOpenings` <|.. `ChapterOpeningService`
    `CheckForUpdate` <|.. `CheckForUpdateService`
    `DeleteSave` <|.. `DeleteSaveService`
    `FillOfficialSheet` <|.. `FillOfficialSheetService`
    `FindOfficialSheet` <|.. `FindOfficialSheetService`
    `ForgetToken` <|.. `ForgetTokenService`
    `InstallOrder` <|.. `InstallOrder.Missing`
    `InstallOrder` <|.. `InstallOrder.Steps`
    `InstallPackage` <|.. `InstallPackageService`
    `InstallUpdate` <|.. `InstallUpdateService`
    `InstallZip` <|.. `InstallZipService`
    `ListAdventures` <|.. `ListAdventuresService`
    `ListBooks` <|.. `ListBooksService`
    `ListSaves` <|.. `ListSavesService`
    `ListStores` <|.. `ListStoresService`
    `LoadRun` <|.. `LoadRunService`
    `OpenContentFolder` <|.. `OpenContentFolderService`
    `PrintSheet` <|.. `PrintSheetService`
    `ReadPicture` <|.. `ReadPictureService`
    `ReadSection` <|.. `ReadSectionService`
    `ReadSound` <|.. `ReadSoundService`
    `RemoveStore` <|.. `RemoveStoreService`
    `ReplayRun` <|.. `ReplayRunService`
    `RestartRun` <|.. `RestartRunService`
    `Rulings` <|.. `RulingsService`
    `SaveRun` <|.. `SaveRunService`
    `Session` <|.. `BoundSession`
    `SettingsFor` <|.. `SettingsForService`
    `StartRun` <|.. `StartRunService`
    `SuggestAnswer` <|.. `SuggestAnswerService`
    `Table` <|.. `BoundTable`
    `TryChoice` <|.. `TryChoiceService`
    `UndoAnswer` <|.. `UndoAnswerService`
    `BoundSession` --> `BoundTable` : table
    `InstallOrder.Steps` --> `InstallStep` : steps
```
