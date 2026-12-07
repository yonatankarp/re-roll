# `json.store`

The classes of `com.yonatankarp.reroll.json.store`, in `adapters/output/save-json`. Generated from the compiled classes by `./gradlew :tools:architecture:generate`, and checked by
`./gradlew check`; do not edit. How to read it:
[architecture.md, section 5](../../../../architecture.md#5-level-4-classes).

```mermaid
classDiagram
    class `FileSaveStore` {
        +read(name: SaveName) SaveStore.Read
        +write(name: SaveName, text: SavedText) Saved
    }
    `SaveStore` <|.. `FileSaveStore`
```
