# `installed`

The classes of `com.yonatankarp.reroll.installed`, in `reroll-app/installed`. Generated from the compiled classes by `./gradlew :reroll-tools:architecture:generate`, and checked by
`./gradlew check`; do not edit. How to read it:
[architecture.md, section 5](../../../architecture.md#5-level-4-classes).

```mermaid
classDiagram
    class `Bound`~S : SystemState, C : Check, N : Encounter, F : SystemFrame, E : SystemEffect, P : SystemPredicate, V : SystemEvent, R : Resume#lt;F#gt;~ {
        <<sealed interface>>
    }
    class `Bound.Ready`~S : SystemState, C : Check, N : Encounter, F : SystemFrame, E : SystemEffect, P : SystemPredicate, V : SystemEvent, R : Resume#lt;F#gt;~ {
        +records: SystemRecords#lt;S, F, R, E, V#gt;
        +system: GameSystem#lt;S, C, N, F, E, P, V, R#gt;
        +view: SystemView#lt;S, F, R, V#gt;
    }
    class `Bound.Refused`~S : SystemState, C : Check, N : Encounter, F : SystemFrame, E : SystemEffect, P : SystemPredicate, V : SystemEvent, R : Resume#lt;F#gt;~ {
        +issues: List#lt;Issue#gt;
    }
    class `CompletedDndView` {
        +card(pending: Pending#lt;DndFrame, DndResume#gt;, state: DndState) Card?
        +choices(pending: Pending#lt;DndFrame, DndResume#gt;, state: DndState) List#lt;ChoiceGroup#gt;
        +clue(text: String) String
        +creation(pending: Pending#lt;DndFrame, DndResume#gt;, state: DndState) Creation?
        +line(occurrence: Occurrence#lt;DndEvent#gt;, before: DndState) String?
        +party(state: DndState) List#lt;Sheet#gt;
        +playerDied(state: DndState) Boolean
        +roll(event: DndEvent, before: DndState) Roll?
        +shop(pending: Pending#lt;DndFrame, DndResume#gt;, state: DndState) Shop?
        +tally(said: List#lt;Telling.Said#lt;DndState, DndEvent#gt;#gt;) List#lt;String#gt;
    }
    class `LibraryWords` {
        +casting(entry: ContentId) ContentWords.Casting?
        +hero(pregen: Pregen.Id) String?
        +inPlay(entry: ContentId) InPlay?
        +name(entry: ContentId) String?
        +size(entry: ContentId) String?
        +text(entry: ContentId) String?
        +weight(entry: ContentId) Double?
    }
    `Bound` <|.. `Bound.Ready` : Bound#lt;S, C, N, F, E, P, V, R#gt;
    `Bound` <|.. `Bound.Refused` : Bound#lt;S, C, N, F, E, P, V, R#gt;
    `ContentWords` <|.. `LibraryWords`
    `SystemView` <|.. `CompletedDndView` : SystemView#lt;DndState, DndFrame, DndResume, DndEvent#gt;
```
