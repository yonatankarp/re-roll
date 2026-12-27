# `dnd.view.words`

The classes of `com.yonatankarp.reroll.dnd.view.words`, in `reroll-adapters/output/dnd-view`. Generated from the compiled classes by `./gradlew :reroll-tools:architecture:generate`, and checked by
`./gradlew check`; do not edit. How to read it:
[architecture.md, section 5](../../../../architecture.md#5-level-4-classes).

```mermaid
classDiagram
    class `ContentWords` {
        <<interface>>
        +borrowsNoPicture(fighter: ActorId)* Boolean
        +casting(entry: ContentId)* ContentWords.Casting?
        +classPicture(characterClass: ContentId, species: ContentId?)* PicturePath?
        +inPlay(entry: ContentId)* InPlay?
        +name(entry: ContentId)* String?
        +picture(image: String)* PicturePath?
        +portrait(person: ContentId)* PicturePath?
        +sections(entry: ContentId)* List#lt;String#gt;
        +size(entry: ContentId)* String?
        +text(entry: ContentId)* String?
        +token(monster: ContentId)* PicturePath?
        +weight(entry: ContentId)* Double?
    }
    class `ContentWords.Casting` {
        <<data>>
        +range: String
        +school: String
        +time: String
    }
    class `InPlay` {
        <<enum>>
        Full
        Partly
        TextOnly
        +words: String
    }
    class `Names` {
        +actionOf(actor: ActorId, id: KnownAction.Id, state: DndState) String
        +heroOf(build: CharacterBuild) String?
        +heroOf(pregen: Pregen.Id) String?
        +kindOf(build: CharacterBuild) String
        +nameOf(entry: ContentId) String
        +nounOf(actor: ActorId, id: KnownAction.Id, state: DndState) String
        +objectOf(id: MapObject.Id, state: DndState) String
        +of(id: ActorId, state: DndState) String
        +printedOf(actor: ActorId, place: Int, state: DndState) String?
        +shortOf(id: ActorId, state: DndState) String
        +sourceOf(source: ActiveEffect.Source) String
        +unseen(id: ActorId, state: DndState) Boolean
    }
    `Names` --> `ContentWords` : words
```
