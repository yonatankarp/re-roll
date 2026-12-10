# `json.store`

The classes of `com.yonatankarp.reroll.json.store`, in `reroll-adapters/output/save-json`. Generated from the compiled classes by `./gradlew :reroll-tools:architecture:generate`, and checked by
`./gradlew check`; do not edit. How to read it:
[architecture.md, section 5](../../../../architecture.md#5-level-4-classes).

```mermaid
classDiagram
    class `FileSaveStore` {
        +delete(name: SaveName) Deleted
        +list() List#lt;SaveStore.Listed#gt;
        +read(name: SaveName) SaveStore.Read
        +write(name: SaveName, text: SavedText, card: SaveCard) Saved
    }
    class `SaveCards` {
        <<object>>
        +ENDED: String
        +HERO: String
        +KIND: String
        +PICTURE: String
        +SAVED_AT: String
        +SCENE: String
        +STEPS: String
        +read(text: String) SaveCard?
        +write(card: SaveCard) String
    }
    `SaveStore` <|.. `FileSaveStore`
```
