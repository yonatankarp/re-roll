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
        +linked: Function1#lt;SceneLinks#lt;C#gt;, List#lt;String#gt;#gt;
        +records: SystemRecords#lt;S, F, R, E, V#gt;
        +system: GameSystem#lt;S, C, N, F, E, P, V, R#gt;
        +view: SystemView#lt;S, F, R, V#gt;
    }
    class `Bound.Refused`~S : SystemState, C : Check, N : Encounter, F : SystemFrame, E : SystemEffect, P : SystemPredicate, V : SystemEvent, R : Resume#lt;F#gt;~ {
        +issues: List#lt;Issue#gt;
    }
    class `DndLinks` {
        +of(links: SceneLinks#lt;DndCheck#gt;) List#lt;String#gt;
    }
    class `InstalledDnd` {
        <<object>>
        +bound(id: PluginId, adventure: Adventure#lt;DndEffect, DndPredicate, DndCheck, DndEncounter#gt;, content: Content.Read#lt;DndEntry, DndEffect, DndPredicate, DndCheck, DndEncounter#gt;, sections: BookSections) Bound#lt;DndState, DndCheck, DndEncounter, DndFrame, DndEffect, DndPredicate, DndEvent, DndResume#gt;
        +definition: SystemDefinition
        +files: SystemFiles#lt;DndEntry#gt;
        +story: StoryFiles#lt;DndEffect, DndPredicate, DndCheck, DndEncounter#gt;
    }
    class `InstalledSystem`~S : SystemState, C : Check, N : Encounter, F : SystemFrame, E : SystemEffect, P : SystemPredicate, V : SystemEvent, R : Resume#lt;F#gt;, T : ContentEntry~ {
        <<interface>>
        +bound(id: PluginId, adventure: Adventure#lt;E, P, C, N#gt;, content: Content.Read#lt;T, E, P, C, N#gt;, sections: BookSections)* Bound#lt;S, C, N, F, E, P, V, R#gt;
        +definition: SystemDefinition
        +files: SystemFiles#lt;T#gt;
        +story: StoryFiles#lt;E, P, C, N#gt;
    }
    class `LibraryWords` {
        +borrowsNoPicture(fighter: ActorId) Boolean
        +casting(entry: ContentId) ContentWords.Casting?
        +classPicture(characterClass: ContentId, species: ContentId?) PicturePath?
        +inPlay(entry: ContentId) InPlay?
        +name(entry: ContentId) String?
        +picture(image: String) PicturePath?
        +portrait(person: ContentId) PicturePath?
        +sections(entry: ContentId) List#lt;String#gt;
        +size(entry: ContentId) String?
        +text(entry: ContentId) String?
        +token(monster: ContentId) PicturePath?
        +weight(entry: ContentId) Double?
    }
    `Bound` <|.. `Bound.Ready` : Bound#lt;S, C, N, F, E, P, V, R#gt;
    `Bound` <|.. `Bound.Refused` : Bound#lt;S, C, N, F, E, P, V, R#gt;
    `ContentWords` <|.. `LibraryWords`
    `InstalledSystem` <|.. `InstalledDnd` : InstalledSystem#lt;DndState, DndCheck, DndEncounter, DndFrame, DndEffect, DndPredicate, DndEvent, DndResume, DndEntry#gt;
```
