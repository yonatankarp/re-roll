# `dnd.save`

The classes of `com.yonatankarp.reroll.dnd.save`, in `reroll-adapters/output/dnd-files`. Generated from the compiled classes by `./gradlew :reroll-tools:architecture:generate`, and checked by
`./gradlew check`; do not edit. How to read it:
[architecture.md, section 5](../../../../architecture.md#5-level-4-classes).

```mermaid
classDiagram
    class `ActorRecords` {
        +disease(text: String) ContentId?
        +item(text: String) ContentId?
        +monster(text: String) Monster.Id?
        +name(text: String) String?
        +pregen(text: String) Pregen.Id?
        +read(fields: Fields) Actor
        +write(actor: Actor) Stored.Record
    }
    class `BuildRecords` {
        +answer(fields: Fields) CharacterBuild.Answer
        +characterClass(text: String) CharacterClass?
        +levelEntry(fields: Fields) CharacterBuild.LevelEntry
        +originPick(fields: Fields) OriginPick
        +pick(fields: Fields) Pick
        +picked: Picked
        +read(fields: Fields) CharacterBuild
        +write(answer: CharacterBuild.Answer) Stored.Record
        +write(build: CharacterBuild) Stored.Record
        +write(entry: CharacterBuild.LevelEntry) Stored.Record
        +write(pick: OriginPick) Stored.Record
        +write(pick: Pick) Stored.Record
    }
    class `DndRecords` {
        +readEffect(name: String, fields: Fields) DndEffect?
        +readEvent(name: String, fields: Fields) DndEvent?
        +readFrame(name: String, fields: Fields) DndFrame?
        +readResume(name: String, fields: Fields) DndResume?
        +readState(fields: Fields) DndState
        +system: PluginId
        +writeEffect(effect: DndEffect) Kinded
        +writeEvent(event: DndEvent) Kinded
        +writeFrame(frame: DndFrame) Kinded
        +writeResume(resume: DndResume) Kinded
        +writeState(state: DndState) Stored.Record
    }
    class `EffectRecords` {
        +read(name: String, fields: Fields) DndEffect?
        +write(effect: DndEffect) Kinded
    }
    class `EventRecords` {
        +read(name: String, fields: Fields) DndEvent?
        +write(event: DndEvent) Kinded
    }
    class `FrameRecords` {
        ~applyHit() DndFrame.ApplyHit
        ~applyHitFields(hit: DndFrame.ApplyHit) Array#lt;Pair#lt;String, Stored?#gt;#gt;
        +choosingGear() DndFrame.ChoosingGear
        +choosingGear(step: DndFrame.ChoosingGear) Stored.Record
        +lucked() DndFrame.Lucked
        +lucked(frame: DndFrame.Lucked) Stored.Record
        +reaction() Reaction
        +reaction(reaction: Reaction) Stored.Record
        +read(name: String, fields: Fields) DndFrame?
        +shopStep() DndFrame.ShopStep
        +shopStep(step: DndFrame.ShopStep) Stored.Record
        +trigger() Trigger
        +trigger(trigger: Trigger) Stored.Record
        +write(frame: DndFrame) Kinded
    }
    class `Picked` {
        +feat(text: String) Feat?
        +feature(text: String) Feature?
        +featureOf(variant: Feature.Variant) Feature?
        +invocation(text: String) Invocation?
        +lineage(text: String) Feature?
        +spell(text: String) ListedSpell?
        +subclass(text: String) Subclass?
        +variant(feature: String, text: String) Feature.Variant?
        +varied(text: String) CharacterClass.Choice.Variant?
    }
    class `ResumeRecords` {
        +read(name: String, fields: Fields) DndResume?
        +write(resume: DndResume) Kinded
    }
    class `SheetRecords` {
        +change(fields: Fields) SheetChange
        +sheet(fields: Fields) Sheet
        +write(change: SheetChange) Stored.Record
        +write(sheet: Sheet) Stored.Record
    }
    class `StateRecords` {
        +read(fields: Fields) DndState
        +write(state: DndState) Stored.Record
    }
    class `TurnChoiceRecords` {
        +read(fields: Fields) TurnChoice
        +write(choice: TurnChoice) Stored.Record
    }
    `SystemRecords` <|.. `DndRecords` : SystemRecords#lt;DndState, DndFrame, DndResume, DndEffect, DndEvent#gt;
    `ActorRecords` --> `BuildRecords` : builds
    `BuildRecords` --> `Picked` : picked
    `DndRecords` --> `ActorRecords` : actors
    `DndRecords` --> `BuildRecords` : builds
    `DndRecords` --> `EffectRecords` : effects
    `DndRecords` --> `EventRecords` : events
    `DndRecords` --> `FrameRecords` : frames
    `DndRecords` --> `ResumeRecords` : resumes
    `DndRecords` --> `SheetRecords` : sheets
    `DndRecords` --> `StateRecords` : state
    `DndRecords` --> `TurnChoiceRecords` : choices
    `EventRecords` --> `ActorRecords` : actors
    `EventRecords` --> `BuildRecords` : builds
    `FrameRecords` --> `BuildRecords` : builds
    `FrameRecords` --> `SheetRecords` : sheets
    `FrameRecords` --> `TurnChoiceRecords` : choices
    `ResumeRecords` --> `BuildRecords` : builds
    `ResumeRecords` --> `FrameRecords` : frames
    `ResumeRecords` --> `SheetRecords` : sheets
    `ResumeRecords` --> `TurnChoiceRecords` : turnChoices
    `SheetRecords` --> `BuildRecords` : builds
    `StateRecords` --> `ActorRecords` : actors
```
