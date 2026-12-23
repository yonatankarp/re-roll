# `importer.dnd.srd`

The classes of `com.yonatankarp.reroll.importer.dnd.srd`, in `reroll-tools/importer-dnd`. Generated from the compiled classes by `./gradlew :reroll-tools:architecture:generate`, and checked by
`./gradlew check`; do not edit. How to read it:
[architecture.md, section 5](../../../architecture.md#5-level-4-classes).

```mermaid
classDiagram
    class `SrdChapter` {
        <<enum>>
        PlayingTheGame
        CharacterCreation
        Classes
        CharacterOrigins
        Feats
        Equipment
        Spells
        RulesGlossary
        GameplayToolbox
        MagicItems
        Monsters
        +entry: Regex?
        +file: String
        +kind: LibraryKind
        +title: String
    }
```
