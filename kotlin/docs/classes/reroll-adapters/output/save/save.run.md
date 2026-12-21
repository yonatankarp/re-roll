# `save.run`

The classes of `com.yonatankarp.reroll.save.run`, in `reroll-adapters/output/save`. Generated from the compiled classes by `./gradlew :reroll-tools:architecture:generate`, and checked by
`./gradlew check`; do not edit. How to read it:
[architecture.md, section 5](../../../../architecture.md#5-level-4-classes).

```mermaid
classDiagram
    class `KindTable`~T~ {
        +kind(name: String, fields: Function1#lt;K, List#lt;Pair#lt;String, Stored#gt;#gt;#gt;, read: Function1#lt;Fields, K#gt;) KindTable.Kind#lt;K#gt;
        +read(kind: String, fields: Fields) T?
    }
    class `KindTable.Kind`~K~ {
        +write(thing: K) Stored.Record
    }
    class `RunRecords`~S : SystemState, F : SystemFrame, R : Resume#lt;F#gt;, E : SystemEffect, V : SystemEvent~ {
        +readHappened(fields: Fields) Happened#lt;S, F, R, E, V#gt;
        +write(happened: Happened#lt;S, F, R, E, V#gt;) Stored.Record
    }
    class `StoredSaves`~S : SystemState, F : SystemFrame, R : Resume#lt;F#gt;, E : SystemEffect, V : SystemEvent~ {
        +read(record: Stored.Record) SaveFormat.Read#lt;S, F, R, E, V#gt;
        +write(save: Save#lt;S, F, R, E, V#gt;, plugins: List#lt;PluginStamp#gt;) Stored.Record
    }
    class `StoryRecords`~E : SystemEffect~ {
        +readEvent(kind: String, fields: Fields) StoryEvent?
        +readFrame(kind: String, fields: Fields) StoryFrame#lt;E#gt;?
        +readState(fields: Fields) StoryState
        +write(event: StoryEvent) Stored.Record
        +write(frame: StoryFrame#lt;E#gt;) Stored.Record
        +write(state: StoryState) Stored.Record
    }
    class `ToldRecords` {
        <<object>>
        +read(kind: String, fields: Fields) NarrativeEvent?
        +write(event: NarrativeEvent) Stored.Record
    }
    `RunRecords` --> `KindTable.Kind` : diceRolled, framePopped, framePushed, runStarted, waiting
    `RunRecords` --> `KindTable` : runEvents, stackedKinds
    `RunRecords` --> `StoryRecords` : story
    `StoredSaves` --> `KindTable.Kind` : answer, start
    `StoredSaves` --> `KindTable` : inputs
    `StoredSaves` --> `RunRecords` : run
    `StoryRecords` --> `KindTable.Kind` : adjustAttitude, adjustResource, advanceClock, adventureEnded, afterEncounter, applyEffects, attitudeAdjusted, beatFired, checkResolved, clockAdvanced, clueRevealed, director, enterScene, flagSet, goto, resolveChoice, resourceAdjusted, restTaken, reveal, sceneEntered, secretRevealed, setFlag, startEncounter
    `StoryRecords` --> `KindTable` : storyEffects, storyEvents, storyFrames
    `ToldRecords` --> `KindTable.Kind` : actorDefeated, actorDowned, encounterEnded, encounterStarted, gmOpportunity, levelGained, partyDefeated
    `ToldRecords` --> `KindTable` : told
```
