# `application.port.input.shown`

The classes of `com.yonatankarp.reroll.application.port.input.shown`, in `reroll-application/port`. Generated from the compiled classes by `./gradlew :reroll-tools:architecture:generate`, and checked by
`./gradlew check`; do not edit. How to read it:
[architecture.md, section 5](../../../architecture.md#5-level-4-classes).

```mermaid
classDiagram
    class `Card` {
        <<data>>
        +aside: String?
        +fanfare: Boolean
        +footer: String?
        +icon: Card.Icon?
        +invoke(title: String, icon: Card.Icon?, lines: List#lt;String#gt;, footer: String?)$ Card
        +lines: List#lt;String#gt;
        +members: List#lt;Card.Member#gt;
        +of(title: String, icon: Card.Icon?, aside: String?, members: List#lt;Card.Member#gt;, fanfare: Boolean)$ Card
        +title: String
    }
    class `Card.Icon` {
        <<enum>>
        Coin
        ShortRest
        LongRest
    }
    class `Card.Member` {
        <<data>>
        +figure: String?
        +gain: Int?
        +heading: String
        +mark: Icon?
        +name: String
        +note: String?
        +step: Card.Member.Step?
    }
    class `Card.Member.Step` {
        <<enum>>
        Done
        Choosing
    }
    class `ChapterOpening` {
        <<data>>
        +adventureTitle: String
        +chapter: String
        +picture: PicturePath
        +sceneTitle: String
    }
    class `ChoiceGroup` {
        <<data>>
        +choices: List#lt;ChoiceGroup.Choice#gt;
        +invoke(title: String?, choices: List#lt;ChoiceGroup.Choice#gt;, note: String?)$ ChoiceGroup
        +note: String?
        +title: String?
    }
    class `ChoiceGroup.Choice` {
        <<data>>
        +band: ChoiceGroup.Choice.Band?
        +detail: String?
        +figures: ChoiceGroup.Choice.Figures?
        +label: String
        +option: Option.Id
    }
    class `ChoiceGroup.Choice.Band` {
        <<enum>>
        Likely
        EvenOdds
        LongShot
    }
    class `ChoiceGroup.Choice.Figures` {
        <<data>>
        +aim: String?
        +effect: String?
        +name: String
        +odds: ChoiceGroup.Choice.Odds?
        +reach: String?
    }
    class `ChoiceGroup.Choice.Odds` {
        <<sealed interface>>
    }
    class `ChoiceGroup.Choice.Odds.Bonus` {
        <<data>>
        +value: Int
    }
    class `ChoiceGroup.Choice.Odds.Save` {
        <<data>>
        +ability: String
        +dc: Int
    }
    class `Combat` {
        <<data>>
        +board: Combat.Board?
        +endTurn: Option.Id?
        +fighters: List#lt;Combat.Fighter#gt;
        +invoke(title: String, fighters: List#lt;Combat.Fighter#gt;, board: Combat.Board?, picking: Combat.Picking?, turn: Combat.Turn?, endTurn: Option.Id?)$ Combat
        +picking: Combat.Picking?
        +title: String
        +turn: Combat.Turn?
    }
    class `Combat.Board` {
        <<data>>
        +columns: Int
        +fog: Combat.Board.Fog?
        +ground: List#lt;Combat.Board.Ground#gt;
        +holds(square: Combat.Square) Boolean
        +invoke(columns: Int, rows: Int, map: Combat.Board.BattleMap?, walls: Set#lt;Combat.Square#gt;, ground: List#lt;Combat.Board.Ground#gt;, risky: Set#lt;Combat.Square#gt;, spots: List#lt;Combat.Board.Spot#gt;, fog: Combat.Board.Fog?)$ Combat.Board
        +map: Combat.Board.BattleMap?
        +risky: Set#lt;Combat.Square#gt;
        +rows: Int
        +spots: List#lt;Combat.Board.Spot#gt;
        +walls: Set#lt;Combat.Square#gt;
    }
    class `Combat.Board.BattleMap` {
        <<data>>
        +crop: Combat.Board.BattleMap.Crop
        +picture: PicturePath
    }
    class `Combat.Board.BattleMap.Crop` {
        <<data>>
        +height: Int
        +width: Int
        +x: Int
        +y: Int
    }
    class `Combat.Board.Fog` {
        <<data>>
        +invoke(revealed: Set#lt;Combat.Square#gt;, seen: Set#lt;Combat.Square#gt;)$ Combat.Board.Fog
        +revealed: Set#lt;Combat.Square#gt;
        +seen: Set#lt;Combat.Square#gt;
    }
    class `Combat.Board.Ground` {
        <<data>>
        +kind: Combat.Board.Ground.Kind
        +square: Combat.Square
    }
    class `Combat.Board.Ground.Kind` {
        <<enum>>
        Difficult
        HalfCover
        ThreeQuartersCover
        Water
        DeepWater
        Dim
        Dark
        Lit
        OpenDoor
        ClosedDoor
        LockedDoor
    }
    class `Combat.Board.Spot` {
        <<data>>
        +answers: List#lt;Option.Id#gt;
        +area: Set#lt;Combat.Square#gt;
        +cost: String?
        +invoke(square: Combat.Square, answers: List#lt;Option.Id#gt;, said: String, cost: String?, route: List#lt;Combat.Square#gt;, area: Set#lt;Combat.Square#gt;, spends: Float?, shorter: Combat.Board.Spot.Way?, warning: String?)$ Combat.Board.Spot
        +route: List#lt;Combat.Square#gt;
        +said: String
        +shorter: Combat.Board.Spot.Way?
        +spends: Float?
        +square: Combat.Square
        +warning: String?
    }
    class `Combat.Board.Spot.Way` {
        <<data>>
        +answers: List#lt;Option.Id#gt;
        +cost: String
        +invoke(answers: List#lt;Option.Id#gt;, said: String, cost: String, route: List#lt;Combat.Square#gt;, spends: Float?, provokes: Int)$ Combat.Board.Spot.Way
        +provokes: Int
        +route: List#lt;Combat.Square#gt;
        +said: String
        +spends: Float?
    }
    class `Combat.Condition` {
        <<data>>
        +mark: String
        +said: String
    }
    class `Combat.Cover` {
        <<data>>
        +mark: String
        +said: String
    }
    class `Combat.Fighter` {
        <<data>>
        +acting: Boolean
        +aimedAt: List#lt;Option.Id#gt;
        +chosen: Int
        +conditions: List#lt;Combat.Condition#gt;
        +cover: Combat.Cover?
        +details: List#lt;String#gt;
        +dying: Boolean
        +health: Float?
        +id: ActorId
        +invoke(id: ActorId, name: String, side: Combat.Side, acting: Boolean, details: List#lt;String#gt;, square: Combat.Square?, picture: Likeness?, aimedAt: List#lt;Option.Id#gt;, reach: Int?, cover: Combat.Cover?, whyNot: String?, chosen: Int, health: Float?, conditions: List#lt;Combat.Condition#gt;, kind: Combat.Fighter.Kind?, dying: Boolean, strike: Combat.Fighter.Strike?, silhouette: Boolean)$ Combat.Fighter
        +kind: Combat.Fighter.Kind?
        +name: String
        +picture: Likeness?
        +reach: Int?
        +side: Combat.Side
        +silhouette: Boolean
        +square: Combat.Square?
        +strike: Combat.Fighter.Strike?
        +whyNot: String?
    }
    class `Combat.Fighter.Kind` {
        <<data>>
        +name: String
        +picture: PicturePath
    }
    class `Combat.Fighter.Strike` {
        <<enum>>
        Attacker
        Target
    }
    class `Combat.Picking` {
        <<data>>
        +back: Option.Id
        +cast: Option.Id?
        +said: String
    }
    class `Combat.Side` {
        <<enum>>
        Ally
        Enemy
    }
    class `Combat.Square` {
        <<data>>
        +x: Int
        +y: Int
    }
    class `Combat.Turn` {
        <<data>>
        +invoke(marks: List#lt;Combat.Turn.Mark#gt;, movement: Combat.Turn.Movement?)$ Combat.Turn
        +marks: List#lt;Combat.Turn.Mark#gt;
        +movement: Combat.Turn.Movement?
    }
    class `Combat.Turn.Mark` {
        <<data>>
        +said: String
        +spent: Boolean
    }
    class `Combat.Turn.Movement` {
        <<data>>
        +said: String
        +share: Float
    }
    class `Creation` {
        <<data>>
        +choices: List#lt;Creation.Choice#gt;
        +doors: List#lt;Creation.Door#gt;
        +groups: List#lt;Creation.Group#gt;
        +heading: String
        +hero: Creation.Hero?
        +intro: String?
        +invoke(steps: List#lt;Creation.Step#gt;, heading: String, intro: String?, choices: List#lt;Creation.Choice#gt;, summary: List#lt;Sheet.Row#gt;, doors: List#lt;Creation.Door#gt;, groups: List#lt;Creation.Group#gt;, steppers: Creation.Steppers?, hero: Creation.Hero?, review: List#lt;Creation.Review#gt;, next: Creation.Next?, name: Creation.Name?)$ Creation
        +name: Creation.Name?
        +next: Creation.Next?
        +review: List#lt;Creation.Review#gt;
        +steppers: Creation.Steppers?
        +steps: List#lt;Creation.Step#gt;
        +summary: List#lt;Sheet.Row#gt;
    }
    class `Creation.Choice` {
        <<data>>
        +detail: String?
        +icon: Icon?
        +label: String
        +option: Option.Id
        +picture: PicturePath?
        +recommended: Boolean
        +selected: Boolean
        +summary: String?
    }
    class `Creation.Door` {
        <<data>>
        +answer: Option.Id?
        +choices: List#lt;Creation.Choice#gt;
        +icon: Icon?
        +invoke(label: String, summary: String, answer: Option.Id?, choices: List#lt;Creation.Choice#gt;, question: Creation.Question?, icon: Icon?)$ Creation.Door
        +label: String
        +question: Creation.Question?
        +summary: String
    }
    class `Creation.Group` {
        <<data>>
        +choices: List#lt;Creation.Choice#gt;
        +folded: Boolean
        +invoke(title: String, note: String?, layout: Creation.Group.Layout, choices: List#lt;Creation.Choice#gt;, folded: Boolean)$ Creation.Group
        +layout: Creation.Group.Layout
        +note: String?
        +title: String
    }
    class `Creation.Group.Layout` {
        <<enum>>
        Cards
        Chips
        Segmented
    }
    class `Creation.Hero` {
        <<data>>
        +abilities: List#lt;Sheet.Row#gt;
        +invoke(title: String, subtitle: String, numbers: List#lt;Sheet.Row#gt;, abilities: List#lt;Sheet.Row#gt;, strengths: List#lt;String#gt;, picture: PicturePath?)$ Creation.Hero
        +numbers: List#lt;Sheet.Row#gt;
        +picture: PicturePath?
        +strengths: List#lt;String#gt;
        +subtitle: String
        +title: String
    }
    class `Creation.Name` {
        <<data>>
        +prefix: String
        +text: TextAnswer
        +value: String
    }
    class `Creation.Next` {
        <<data>>
        +answer: Option.Id
        +label: String
    }
    class `Creation.Question` {
        <<data>>
        +answers: List#lt;Creation.Question.Answer#gt;
        +invoke(prompt: String, answers: List#lt;Creation.Question.Answer#gt;)$ Creation.Question
        +prompt: String
    }
    class `Creation.Question.Answer` {
        <<data>>
        +choices: List#lt;Creation.Choice#gt;
        +icon: Icon?
        +invoke(label: String, summary: String, choices: List#lt;Creation.Choice#gt;, icon: Icon?)$ Creation.Question.Answer
        +label: String
        +summary: String
    }
    class `Creation.Review` {
        <<data>>
        +change: Option.Id?
        +label: String
        +value: String
    }
    class `Creation.Step` {
        <<data>>
        +answer: Option.Id?
        +status: Creation.Step.Status
        +title: String
    }
    class `Creation.Step.Status` {
        <<enum>>
        Done
        Current
        Todo
    }
    class `Creation.Steppers` {
        <<data>>
        +invoke(title: String, note: String, rows: List#lt;Creation.Steppers.Stepper#gt;)$ Creation.Steppers
        +note: String
        +rows: List#lt;Creation.Steppers.Stepper#gt;
        +title: String
    }
    class `Creation.Steppers.Stepper` {
        <<data>>
        +label: String
        +minus: Option.Id?
        +note: String?
        +plus: Option.Id?
        +value: String
    }
    class `Cue` {
        <<sealed interface>>
    }
    class `Cue.Began` {
        <<data>>
        +surprised: Cue.Surprised?
    }
    class `Cue.Cast` {
        <<data>>
        +fighter: ActorId
        +said: String?
    }
    class `Cue.Down` {
        <<data>>
        +fighter: ActorId
        +said: String
    }
    class `Cue.Ended` {
        <<data>>
        +outcome: Cue.Outcome
    }
    class `Cue.Gained` {
        <<data>>
        +condition: String
        +fighter: ActorId
        +said: String
    }
    class `Cue.Healed` {
        <<data>>
        +amount: Int
        +fighter: ActorId
        +health: Float?
        +said: String
    }
    class `Cue.Hurt` {
        <<data>>
        +amount: Int
        +critical: Boolean
        +dice: String?
        +fighter: ActorId
        +health: Float?
        +said: String
    }
    class `Cue.Lair` {
        <<data>>
        +action: String
        +said: String
    }
    class `Cue.Legendary` {
        <<data>>
        +action: String
        +fighter: ActorId
        +said: String
    }
    class `Cue.LegendaryResistance` {
        <<data>>
        +fighter: ActorId
        +left: Int
        +said: String
    }
    class `Cue.Lost` {
        <<data>>
        +fighter: ActorId
        +said: String
    }
    class `Cue.Moved` {
        <<data>>
        +fighter: ActorId
        +route: List#lt;Combat.Square#gt;
        +to: Combat.Square
    }
    class `Cue.Outcome` {
        <<enum>>
        Victory
        Defeat
        Over
    }
    class `Cue.Resisted` {
        <<data>>
        +fighter: ActorId
        +said: String
        +what: String
    }
    class `Cue.Rolled` {
        <<data>>
        +at: ActorId?
        +attack: Cue.Rolled.Attack?
        +by: ActorId
        +roll: Roll
    }
    class `Cue.Rolled.Attack` {
        <<data>>
        +name: String
        +style: Cue.Rolled.Attack.Style
    }
    class `Cue.Rolled.Attack.Style` {
        <<enum>>
        Melee
        Ranged
        Spell
    }
    class `Cue.Rose` {
        <<data>>
        +fighter: ActorId
        +health: Float?
        +said: String
    }
    class `Cue.Surprised` {
        <<enum>>
        Party
        Foes
    }
    class `Cue.Turned` {
        <<data>>
        +fighter: ActorId
    }
    class `Icon` {
        <<enum>>
        Hit
        Miss
        Spell
        Success
        Failure
        ShortRest
        LongRest
        Weapon
        Armor
        Potion
        Gear
        Figures
        Quill
        Anvil
        SwordAndShield
        Bullseye
        Wand
        Mask
        HeartInHand
        Axe
        Lute
        Sun
        Sprout
        CrossedSwords
        Lotus
        Helm
        Bow
        Dagger
        Spiral
        Eye
        PointedHat
        Wing
        DragonHead
        Beard
        Leaf
        Mushroom
        StandingStone
        Clover
        Laurel
        Tusks
        Horns
    }
    class `Lead` {
        <<data>>
        +clues: List#lt;Lead.Clue#gt;
        +invoke(clues: List#lt;Lead.Clue#gt;)$ Lead
    }
    class `Lead.Clue` {
        <<data>>
        +step: Int
        +text: String
    }
    class `Line` {
        <<data>>
        +icon: Icon?
        +kind: Line.Kind
        +round: Int?
        +text: String
    }
    class `Line.Kind` {
        <<enum>>
        Scene
        Event
    }
    class `Rest` {
        <<data>>
        +hours: String
        +icon: Icon
        +invoke(name: String, hours: String, icon: Icon, preview: List#lt;String#gt;)$ Rest
        +name: String
        +preview: List#lt;String#gt;
    }
    class `Roll` {
        <<data>>
        +actor: String
        +bonus: Int?
        +foe: Boolean
        +kept: Roll.Kept?
        +label: String
        +math: String
        +mine: Boolean
        +outcome: Roll.Outcome
        +round: Int?
        +said: String?
        +setAside: Roll.Kept?
        +total: Int?
        +verdict: Roll.Verdict
    }
    class `Roll.Kept` {
        <<data>>
        +face: Int
        +sides: Int
    }
    class `Roll.Outcome` {
        <<enum>>
        Success
        Failure
        Hit
        Miss
        None
    }
    class `Roll.Verdict` {
        <<enum>>
        Gained
        Perfect
        Lost
        Harm
        Told
    }
    class `Sheet` {
        <<data>>
        +actor: ActorId
        +health: Sheet.Health?
        +invoke(actor: ActorId, title: String, subtitle: String?, summary: List#lt;Sheet.Row#gt;, tags: List#lt;String#gt;, sections: List#lt;Sheet.Section#gt;, nextFight: List#lt;String#gt;, picture: PicturePath?, health: Sheet.Health?)$ Sheet
        +nextFight: List#lt;String#gt;
        +picture: PicturePath?
        +sections: List#lt;Sheet.Section#gt;
        +subtitle: String?
        +summary: List#lt;Sheet.Row#gt;
        +tags: List#lt;String#gt;
        +title: String
    }
    class `Sheet.Answer` {
        <<data>>
        +hint: String?
        +label: String
        +offered: Boolean
        +option: Option.Id
    }
    class `Sheet.Health` {
        <<data>>
        +current: Int
        +max: Int
        +share: Float
    }
    class `Sheet.Row` {
        <<data>>
        +answer: Sheet.Answer?
        +barred: String?
        +detail: String?
        +icon: Icon?
        +label: String
        +marked: Boolean
        +note: String?
        +value: String
    }
    class `Sheet.Section` {
        <<data>>
        +invoke(title: String, layout: Sheet.Section.Layout, mark: String?, rows: List#lt;Sheet.Row#gt;)$ Sheet.Section
        +layout: Sheet.Section.Layout
        +mark: String?
        +rows: List#lt;Sheet.Row#gt;
        +title: String
    }
    class `Sheet.Section.Layout` {
        <<enum>>
        List
        Boxes
        Marks
        Shields
    }
    class `Shop` {
        <<data>>
        +buy: List#lt;Shop.Ware#gt;
        +invoke(merchant: String, purse: String, buy: List#lt;Shop.Ware#gt;, sell: List#lt;Shop.Ware#gt;, leave: Option.Id)$ Shop
        +leave: Option.Id
        +merchant: String
        +purse: String
        +sell: List#lt;Shop.Ware#gt;
    }
    class `Shop.Ware` {
        <<data>>
        +name: String
        +note: String?
        +option: Option.Id?
        +price: String
        +summary: String
    }
    `ChoiceGroup.Choice.Odds` <|.. `ChoiceGroup.Choice.Odds.Bonus`
    `ChoiceGroup.Choice.Odds` <|.. `ChoiceGroup.Choice.Odds.Save`
    `Cue` <|.. `Cue.Began`
    `Cue` <|.. `Cue.Cast`
    `Cue` <|.. `Cue.Down`
    `Cue` <|.. `Cue.Ended`
    `Cue` <|.. `Cue.Gained`
    `Cue` <|.. `Cue.Healed`
    `Cue` <|.. `Cue.Hurt`
    `Cue` <|.. `Cue.Lair`
    `Cue` <|.. `Cue.LegendaryResistance`
    `Cue` <|.. `Cue.Legendary`
    `Cue` <|.. `Cue.Lost`
    `Cue` <|.. `Cue.Moved`
    `Cue` <|.. `Cue.Resisted`
    `Cue` <|.. `Cue.Rolled`
    `Cue` <|.. `Cue.Rose`
    `Cue` <|.. `Cue.Turned`
    `Card.Member` *-- `Card.Member.Step` : step
    `Card.Member` --> `Icon` : mark
    `Card` *-- `Card.Icon` : icon
    `Card` *-- `Card.Member` : members
    `ChoiceGroup.Choice.Figures` --> `ChoiceGroup.Choice.Odds` : odds
    `ChoiceGroup.Choice` *-- `ChoiceGroup.Choice.Band` : band
    `ChoiceGroup.Choice` *-- `ChoiceGroup.Choice.Figures` : figures
    `ChoiceGroup` *-- `ChoiceGroup.Choice` : choices
    `Combat.Board.BattleMap` *-- `Combat.Board.BattleMap.Crop` : crop
    `Combat.Board.Fog` --> `Combat.Square` : revealed, seen
    `Combat.Board.Ground` *-- `Combat.Board.Ground.Kind` : kind
    `Combat.Board.Ground` --> `Combat.Square` : square
    `Combat.Board.Spot.Way` --> `Combat.Square` : route
    `Combat.Board.Spot` *-- `Combat.Board.Spot.Way` : shorter
    `Combat.Board.Spot` --> `Combat.Square` : area, route, square
    `Combat.Board` *-- `Combat.Board.BattleMap` : map
    `Combat.Board` *-- `Combat.Board.Fog` : fog
    `Combat.Board` *-- `Combat.Board.Ground` : ground
    `Combat.Board` *-- `Combat.Board.Spot` : spots
    `Combat.Board` --> `Combat.Square` : risky, walls
    `Combat.Fighter` *-- `Combat.Fighter.Kind` : kind
    `Combat.Fighter` *-- `Combat.Fighter.Strike` : strike
    `Combat.Fighter` --> `Combat.Condition` : conditions
    `Combat.Fighter` --> `Combat.Cover` : cover
    `Combat.Fighter` --> `Combat.Side` : side
    `Combat.Fighter` --> `Combat.Square` : square
    `Combat.Turn` *-- `Combat.Turn.Mark` : marks
    `Combat.Turn` *-- `Combat.Turn.Movement` : movement
    `Combat` *-- `Combat.Board` : board
    `Combat` *-- `Combat.Fighter` : fighters
    `Combat` *-- `Combat.Picking` : picking
    `Combat` *-- `Combat.Turn` : turn
    `Creation.Choice` --> `Icon` : icon
    `Creation.Door` --> `Creation.Choice` : choices
    `Creation.Door` --> `Creation.Question` : question
    `Creation.Door` --> `Icon` : icon
    `Creation.Group` *-- `Creation.Group.Layout` : layout
    `Creation.Group` --> `Creation.Choice` : choices
    `Creation.Hero` --> `Sheet.Row` : abilities, numbers
    `Creation.Question.Answer` --> `Creation.Choice` : choices
    `Creation.Question.Answer` --> `Icon` : icon
    `Creation.Question` *-- `Creation.Question.Answer` : answers
    `Creation.Step` *-- `Creation.Step.Status` : status
    `Creation.Steppers` *-- `Creation.Steppers.Stepper` : rows
    `Creation` *-- `Creation.Choice` : choices
    `Creation` *-- `Creation.Door` : doors
    `Creation` *-- `Creation.Group` : groups
    `Creation` *-- `Creation.Hero` : hero
    `Creation` *-- `Creation.Name` : name
    `Creation` *-- `Creation.Next` : next
    `Creation` *-- `Creation.Review` : review
    `Creation` *-- `Creation.Step` : steps
    `Creation` *-- `Creation.Steppers` : steppers
    `Creation` --> `Sheet.Row` : summary
    `Cue.Began` --> `Cue.Surprised` : surprised
    `Cue.Ended` --> `Cue.Outcome` : outcome
    `Cue.Moved` --> `Combat.Square` : route, to
    `Cue.Rolled.Attack` *-- `Cue.Rolled.Attack.Style` : style
    `Cue.Rolled` *-- `Cue.Rolled.Attack` : attack
    `Cue.Rolled` --> `Roll` : roll
    `Lead` *-- `Lead.Clue` : clues
    `Line` *-- `Line.Kind` : kind
    `Line` --> `Icon` : icon
    `Rest` --> `Icon` : icon
    `Roll` *-- `Roll.Kept` : kept, setAside
    `Roll` *-- `Roll.Outcome` : outcome
    `Roll` *-- `Roll.Verdict` : verdict
    `Sheet.Row` --> `Icon` : icon
    `Sheet.Row` --> `Sheet.Answer` : answer
    `Sheet.Section` *-- `Sheet.Section.Layout` : layout
    `Sheet.Section` --> `Sheet.Row` : rows
    `Sheet` *-- `Sheet.Health` : health
    `Sheet` *-- `Sheet.Row` : summary
    `Sheet` *-- `Sheet.Section` : sections
    `Shop` *-- `Shop.Ware` : buy, sell
```
