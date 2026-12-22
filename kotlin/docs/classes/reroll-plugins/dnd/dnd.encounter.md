# `dnd.encounter`

The classes of `com.yonatankarp.reroll.dnd.encounter`, in `reroll-plugins/dnd`. Generated from the compiled classes by `./gradlew :reroll-tools:architecture:generate`, and checked by
`./gradlew check`; do not edit. How to read it:
[architecture.md, section 5](../../../architecture.md#5-level-4-classes).

```mermaid
classDiagram
    class `DndEncounter` {
        +battlemap: Battlemap?
        +fielded: List#lt;DndEncounter.Fielded#gt;
        +id: Encounter.Id
        +loot: DndEncounter.Loot?
        +of(id: Encounter.Id, fielded: List#lt;DndEncounter.Fielded#gt;, battlemap: Battlemap?, loot: DndEncounter.Loot?, sunlight: Boolean)$ DndEncounter.Result
        +references: List#lt;ContentId#gt;
        +sunlight: Boolean
    }
    class `DndEncounter.Fielded` {
        <<data>>
        +count: Int
        +monster: ContentId
    }
    class `DndEncounter.Finding` {
        <<sealed interface>>
    }
    class `DndEncounter.Finding.NameFieldedTwice` {
        <<data>>
        +name: String
    }
    class `DndEncounter.Finding.NoMonsters` {
        <<data object>>
    }
    class `DndEncounter.Finding.TooFewStarts` {
        <<data>>
        +monsters: Long
        +starts: Int
    }
    class `DndEncounter.Loot` {
        +gold: Coins
        +items: List#lt;ContentId#gt;
    }
    class `DndEncounter.Result` {
        <<sealed interface>>
    }
    class `DndEncounter.Result.Built` {
        +encounter: DndEncounter
    }
    class `DndEncounter.Result.Refused` {
        +findings: List#lt;DndEncounter.Finding#gt;
    }
    `DndEncounter.Finding` <|.. `DndEncounter.Finding.NameFieldedTwice`
    `DndEncounter.Finding` <|.. `DndEncounter.Finding.NoMonsters`
    `DndEncounter.Finding` <|.. `DndEncounter.Finding.TooFewStarts`
    `DndEncounter.Result` <|.. `DndEncounter.Result.Built`
    `DndEncounter.Result` <|.. `DndEncounter.Result.Refused`
    `Encounter` <|.. `DndEncounter`
    `DndEncounter.Result.Built` --> `DndEncounter` : encounter
    `DndEncounter.Result.Refused` --> `DndEncounter.Finding` : findings
    `DndEncounter` *-- `DndEncounter.Fielded` : fielded
    `DndEncounter` *-- `DndEncounter.Loot` : loot
```
