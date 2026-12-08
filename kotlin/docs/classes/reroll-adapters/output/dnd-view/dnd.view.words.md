# `dnd.view.words`

The classes of `com.yonatankarp.reroll.dnd.view.words`, in `reroll-adapters/output/dnd-view`. Generated from the compiled classes by `./gradlew :reroll-tools:architecture:generate`, and checked by
`./gradlew check`; do not edit. How to read it:
[architecture.md, section 5](../../../../architecture.md#5-level-4-classes).

```mermaid
classDiagram
    class `ContentWords` {
        <<interface>>
        +hero(pregen: Pregen.Id)* String?
        +name(entry: ContentId)* String?
        +text(entry: ContentId)* String?
    }
    class `Names` {
        +actionOf(actor: ActorId, id: KnownAction.Id, state: DndState) String
        +heroOf(build: CharacterBuild) String?
        +heroOf(pregen: Pregen.Id) String?
        +kindOf(build: CharacterBuild) String
        +nameOf(entry: ContentId) String
        +of(id: ActorId, state: DndState) String
        +sourceOf(source: ActiveEffect.Source) String
        +unseen(id: ActorId, state: DndState) Boolean
    }
    `Names` --> `ContentWords` : words
```
