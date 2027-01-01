# `dnd.encounter`

The classes of `com.yonatankarp.reroll.dnd.encounter`, in `reroll-plugins/dnd`. Generated from the compiled classes by `./gradlew :reroll-tools:architecture:generate`, and checked by
`./gradlew check`; do not edit. How to read it:
[architecture.md, section 5](../../../architecture.md#5-level-4-classes).

```mermaid
classDiagram
    class `Arrives` {
        <<sealed interface>>
    }
    class `Arrives.Bloodied` {
        <<data>>
        +monster: ContentId
    }
    class `Arrives.Count` {
        <<data>>
        +count: Int
        +round: Int
    }
    class `Arrives.Round` {
        <<data>>
        +round: Int
    }
    class `Break` {
        <<sealed interface>>
        +group: Boolean
    }
    class `Break.AtHp` {
        <<data>>
        +group: Boolean
        +hp: Int
    }
    class `Break.Bloodied` {
        <<data>>
        +group: Boolean
    }
    class `Break.Destroyed` {
        +count: Int
        +group: Boolean
        +objects: List#lt;MapObject.Id#gt;
    }
    class `Break.Falls` {
        +count: Int
        +group: Boolean
        +monsters: List#lt;ContentId#gt;
    }
    class `DndEncounter` {
        +apart: Boolean
        +battlemap: Battlemap?
        +fielded: List#lt;DndEncounter.Fielded#gt;
        +id: Encounter.Id
        +lair: DndEncounter.Lair?
        +loot: DndEncounter.Loot?
        +of(id: Encounter.Id, fielded: List#lt;DndEncounter.Fielded#gt;, battlemap: Battlemap?, loot: DndEncounter.Loot?, sunlight: Boolean, underwater: Boolean, lair: DndEncounter.Lair?, apart: Boolean)$ DndEncounter.Result
        +references: List#lt;ContentId#gt;
        +sunlight: Boolean
        +underwater: Boolean
    }
    class `DndEncounter.Fielded` {
        <<data>>
        +arrives: Arrives?
        +count: Int
        +endsFight: Int?
        +flees: Break?
        +monster: ContentId
        +surrenders: Break?
    }
    class `DndEncounter.Finding` {
        <<sealed interface>>
    }
    class `DndEncounter.Finding.DestroyedBeyondMap` {
        <<data>>
        +thing: MapObject.Id
    }
    class `DndEncounter.Finding.FallsBeyondFielded` {
        <<data>>
        +monster: ContentId
    }
    class `DndEncounter.Finding.LairUnfielded` {
        <<data>>
        +monster: ContentId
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
    class `DndEncounter.Finding.WatchesUnfielded` {
        <<data>>
        +monster: ContentId
    }
    class `DndEncounter.Lair` {
        <<sealed interface>>
    }
    class `DndEncounter.Lair.Of` {
        <<data>>
        +monster: ContentId
    }
    class `DndEncounter.Lair.OfItsLegend` {
        <<data object>>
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
    `Arrives` <|.. `Arrives.Bloodied`
    `Arrives` <|.. `Arrives.Count`
    `Arrives` <|.. `Arrives.Round`
    `Break` <|.. `Break.AtHp`
    `Break` <|.. `Break.Bloodied`
    `Break` <|.. `Break.Destroyed`
    `Break` <|.. `Break.Falls`
    `DndEncounter.Finding` <|.. `DndEncounter.Finding.DestroyedBeyondMap`
    `DndEncounter.Finding` <|.. `DndEncounter.Finding.FallsBeyondFielded`
    `DndEncounter.Finding` <|.. `DndEncounter.Finding.LairUnfielded`
    `DndEncounter.Finding` <|.. `DndEncounter.Finding.NameFieldedTwice`
    `DndEncounter.Finding` <|.. `DndEncounter.Finding.NoMonsters`
    `DndEncounter.Finding` <|.. `DndEncounter.Finding.TooFewStarts`
    `DndEncounter.Finding` <|.. `DndEncounter.Finding.WatchesUnfielded`
    `DndEncounter.Lair` <|.. `DndEncounter.Lair.OfItsLegend`
    `DndEncounter.Lair` <|.. `DndEncounter.Lair.Of`
    `DndEncounter.Result` <|.. `DndEncounter.Result.Built`
    `DndEncounter.Result` <|.. `DndEncounter.Result.Refused`
    `Encounter` <|.. `DndEncounter`
    `DndEncounter.Fielded` --> `Arrives` : arrives
    `DndEncounter.Fielded` --> `Break` : flees, surrenders
    `DndEncounter.Result.Built` --> `DndEncounter` : encounter
    `DndEncounter.Result.Refused` --> `DndEncounter.Finding` : findings
    `DndEncounter` *-- `DndEncounter.Fielded` : fielded
    `DndEncounter` *-- `DndEncounter.Lair` : lair
    `DndEncounter` *-- `DndEncounter.Loot` : loot
```
