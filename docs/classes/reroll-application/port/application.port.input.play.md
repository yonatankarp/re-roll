# `application.port.input.play`

The classes of `com.yonatankarp.reroll.application.port.input.play`, in `reroll-application/port`. Generated from the compiled classes by `./gradlew :reroll-tools:architecture:generate`, and checked by
`./gradlew check`; do not edit. How to read it:
[architecture.md, section 5](../../../architecture.md#5-level-4-classes).

```mermaid
classDiagram
    class `AdventureMap` {
        <<data>>
        +picture: PicturePath
        +pins: List#lt;AdventureMap.Pin#gt;
    }
    class `AdventureMap.Pin` {
        <<data>>
        +scene: Scene.Id
        +title: String
        +visited: Boolean
        +x: Int
        +y: Int
    }
    class `AnswerDecision` {
        <<interface>>
        +invoke(session: Session, option: Option.Id)* Answered
    }
    class `Answered` {
        <<sealed interface>>
    }
    class `Answered.Next` {
        +autosaved: Saved?
        +session: Session
    }
    class `Answered.Refused` {
        +reason: Step.Refused
    }
    class `ChapterArt` {
        <<data>>
        +chapter: String
        +picture: PicturePath
    }
    class `ChapterOpenings` {
        <<interface>>
        +markSeen(session: Session, chapter: String)* Unit
        +unseen(session: Session)* ChapterArt?
    }
    class `Loaded` {
        <<sealed interface>>
    }
    class `Loaded.Changed` {
        <<data>>
        +plugin: PluginId
        +said: String
    }
    class `Loaded.Finding` {
        <<sealed interface>>
        +said: String
    }
    class `Loaded.Finding.AnotherAdventure` {
        <<data>>
        +playing: PluginId
        +said: String
        +saved: PluginId
    }
    class `Loaded.Finding.MissingPlugin` {
        <<data>>
        +plugin: PluginId
        +said: String
    }
    class `Loaded.Finding.Unreadable` {
        <<data>>
        +flaw: SaveFlaw
        +said: String
    }
    class `Loaded.Finding.Unresumable` {
        <<data>>
        +finding: Resumption.Finding
        +said: String
    }
    class `Loaded.Playing` {
        +changed: List#lt;Loaded.Changed#gt;
        +session: Session
    }
    class `Loaded.Refused` {
        +findings: List#lt;Loaded.Finding#gt;
    }
    class `PlaysTheRun` {
        <<interface>>
    }
    class `ReplayRun` {
        <<interface>>
        +invoke(session: Session)* Replayed
    }
    class `Replayed` {
        <<sealed interface>>
    }
    class `Replayed.Again` {
        +same: Boolean
        +session: Session
    }
    class `Replayed.Refused` {
        +reason: Step.Refused
    }
    class `SaveFlaw` {
        <<sealed interface>>
        +said: String
    }
    class `SaveFlaw.AnotherSystem` {
        <<data>>
        +reading: PluginId
        +said: String
        +saved: String
    }
    class `SaveFlaw.Garbled` {
        <<data object>>
        +said: String
    }
    class `SaveFlaw.Malformed` {
        <<data>>
        +at: String
        +said: String
    }
    class `SaveFlaw.NewerFormat` {
        <<data>>
        +said: String
        +version: String
    }
    class `SaveFlaw.UnknownFormat` {
        <<data>>
        +said: String
        +version: String
    }
    class `SaveFlaw.UnknownKind` {
        <<data>>
        +at: String
        +kind: String
        +said: String
    }
    class `Saved` {
        <<sealed interface>>
    }
    class `Saved.Kept` {
        <<data object>>
    }
    class `Saved.NameTooLong` {
        <<data object>>
    }
    class `Saved.NotKept` {
        <<data>>
        +said: String
    }
    class `SavedText` {
        <<value>>
        +text: String
    }
    class `Session` {
        <<interface>>
        +actions: Set#lt;Option.Id#gt;
        +adventure: PluginId
        +ambience: Ambience
        +answer(option: Option.Id)* Answered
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
        +map: AdventureMap?
        +party: List#lt;Sheet#gt;
        +pending: Decision#lt;*, *#gt;?
        +picture: PicturePath?
        +playerDied: Boolean
        +reading: SoundPath?
        +replayed()* Replayed
        +rests: List#lt;ChoiceGroup.Choice#gt;
        +rolls: List#lt;List#lt;Roll#gt;#gt;
        +saved()* SavedText
        +scene: String?
        +sceneTitle: String?
        +scenes: List#lt;Scene.Id#gt;
        +sections: List#lt;BookSection#gt;
        +seed: Seed
        +shop: Shop?
        +standsIn: Scene.Id?
        +story: List#lt;Line#gt;
        +suggested(dice: Dice)* Option.Id?
        +tally: List#lt;String#gt;
        +told: List#lt;String#gt;
        +tried(option: Option.Id) Trial?
        +undoable: Boolean
        +undone() Undone
        +unforgiving: Boolean
        +visited: Set#lt;Scene.Id#gt;
    }
    class `SuggestAnswer` {
        <<interface>>
        +invoke(session: Session, dice: Dice)* Option.Id?
    }
    class `Table` {
        <<interface>>
        +load(text: SavedText)* Loaded
        +settings: List#lt;SystemSetting#gt;
        +start(seed: Seed, settings: Map#lt;SystemSetting.Id, Option.Id#gt;)* Session
    }
    class `Trial` {
        <<enum>>
        Ends
        GoesOn
        Rejected
    }
    class `TryChoice` {
        <<interface>>
        +invoke(session: Session, option: Option.Id)* Trial?
    }
    class `UndoAnswer` {
        <<interface>>
        +invoke(session: Session)* Undone
    }
    class `Undone` {
        <<sealed interface>>
    }
    class `Undone.Back` {
        <<data>>
        +autosaved: Saved?
        +session: Session
    }
    class `Undone.Reason` {
        <<enum>>
        NothingToUndo
        NotAllowed
        +said: String
    }
    class `Undone.Refused` {
        <<data>>
        +reason: Undone.Reason
    }
    `Answered` <|.. `Answered.Next`
    `Answered` <|.. `Answered.Refused`
    `Loaded.Finding` <|.. `Loaded.Finding.AnotherAdventure`
    `Loaded.Finding` <|.. `Loaded.Finding.MissingPlugin`
    `Loaded.Finding` <|.. `Loaded.Finding.Unreadable`
    `Loaded.Finding` <|.. `Loaded.Finding.Unresumable`
    `Loaded` <|.. `Loaded.Playing`
    `Loaded` <|.. `Loaded.Refused`
    `Replayed` <|.. `Replayed.Again`
    `Replayed` <|.. `Replayed.Refused`
    `SaveFlaw` <|.. `SaveFlaw.AnotherSystem`
    `SaveFlaw` <|.. `SaveFlaw.Garbled`
    `SaveFlaw` <|.. `SaveFlaw.Malformed`
    `SaveFlaw` <|.. `SaveFlaw.NewerFormat`
    `SaveFlaw` <|.. `SaveFlaw.UnknownFormat`
    `SaveFlaw` <|.. `SaveFlaw.UnknownKind`
    `Saved` <|.. `Saved.Kept`
    `Saved` <|.. `Saved.NameTooLong`
    `Saved` <|.. `Saved.NotKept`
    `Undone` <|.. `Undone.Back`
    `Undone` <|.. `Undone.Refused`
    `AdventureMap` *-- `AdventureMap.Pin` : pins
    `Answered.Next` --> `Saved` : autosaved
    `Answered.Next` --> `Session` : session
    `Loaded.Finding.Unreadable` --> `SaveFlaw` : flaw
    `Loaded.Playing` --> `Loaded.Changed` : changed
    `Loaded.Playing` --> `Session` : session
    `Loaded.Refused` --> `Loaded.Finding` : findings
    `Replayed.Again` --> `Session` : session
    `Session` --> `AdventureMap` : map
    `Session` --> `ChapterArt` : chapter
    `Undone.Back` --> `Saved` : autosaved
    `Undone.Back` --> `Session` : session
    `Undone.Refused` --> `Undone.Reason` : reason
```
