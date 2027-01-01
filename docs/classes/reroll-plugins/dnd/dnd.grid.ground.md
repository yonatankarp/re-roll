# `dnd.grid.ground`

The classes of `com.yonatankarp.reroll.dnd.grid.ground`, in `reroll-plugins/dnd`. Generated from the compiled classes by `./gradlew :reroll-tools:architecture:generate`, and checked by
`./gradlew check`; do not edit. How to read it:
[architecture.md, section 5](../../../architecture.md#5-level-4-classes).

```mermaid
classDiagram
    class `Cover` {
        <<enum>>
        None
        Half
        ThreeQuarters
        Total
        +acBonus: Int
    }
    class `Glow` {
        <<sealed interface>>
        +reaches: Int
    }
    class `Glow.Darkness` {
        <<data>>
        +radius: Int
        +reaches: Int
    }
    class `Glow.Shining` {
        <<data>>
        +bright: Int
        +dim: Int
        +reaches: Int
    }
    class `Light` {
        <<enum>>
        Bright
        Dim
        Dark
    }
    class `LightSensitivity` {
        <<data>>
        +burns: Boolean
        +hampers(roll: LightSensitivity.Roll, light: Light, sunlit: Boolean) Boolean
        +light: LightSensitivity.Harmful
        +rolls: Set#lt;LightSensitivity.Roll#gt;
    }
    class `LightSensitivity.Harmful` {
        <<enum>>
        Sunlight
        Bright
    }
    class `LightSensitivity.Roll` {
        <<enum>>
        Attacks
        Saves
        Checks
    }
    class `LightSource` {
        <<data>>
        +at: Square
        +bright: Int
        +dim: Int
    }
    class `LongJump` {
        <<data>>
        +runUp: Int
        +running: Int
        +standing: Int
    }
    class `Passage` {
        <<data>>
        +costly: Boolean
        +creatures: Passage.Creatures?
        +passes(own: Size?, other: Size?) Boolean
        +squeeze: Boolean
        +walls: Boolean
    }
    class `Passage.Creatures` {
        <<enum>>
        Any
        Larger
    }
    class `Terrain` {
        +allBright: Boolean
        +cleared(squares: Set#lt;Square#gt;) Terrain
        +cover(from: Square, to: Square, creatures: Set#lt;Square#gt;, point: Pair#lt;Double, Double#gt;?) Cover
        +dark: Set#lt;Square#gt;
        +deep: Set#lt;Square#gt;
        +difficult: Set#lt;Square#gt;
        +dim: Set#lt;Square#gt;
        +grid: GridSize
        +half: Set#lt;Square#gt;
        +inSunlight(square: Square) Boolean
        +isDifficult(square: Square) Boolean
        +light(square: Square) Light
        ~lineOfSight(from: Square) Set#lt;Square#gt;
        +litBy(sources: List#lt;LightSource#gt;, dimOnly: Boolean) Terrain
        +opening(party: List#lt;Square#gt;, foes: List#lt;Square#gt;) Terrain
        +pulled(toward: Square, start: Square, feet: Int, blocked: Set#lt;Square#gt;) List#lt;Square#gt;?
        +pushed(from: Square, start: Square, feet: Int, blocked: Set#lt;Square#gt;) List#lt;Square#gt;?
        +reachable(start: Square, feet: Int, blocked: Set#lt;Square#gt;, occupied: Set#lt;Square#gt;, squeeze: Boolean, jump: LongJump?, swim: Int?, toll: Function2#lt;Square, Square, Int#gt;) List#lt;Terrain.Reach#gt;
        +shallow: Set#lt;Square#gt;
        +sunlit: Boolean
        +threeQuarters: Set#lt;Square#gt;
        +underwater() Terrain
        +walksFrom(start: Square, swims: Boolean) Map#lt;Square, Int#gt;
        +walled(squares: Set#lt;Square#gt;) Terrain
        +walls: Walls
        +withDifficult(more: Set#lt;Square#gt;) Terrain
        +withDifficultOnly(squares: Set#lt;Square#gt;) Terrain
        +withSunlight(sunlit: Boolean) Terrain
    }
    class `Terrain.Reach` {
        +feet: Int
        +parse(square: Square, feet: Int, path: List#lt;Square#gt;)$ Terrain.Reach?
        +path: List#lt;Square#gt;
        +shorter: Terrain.Reach?
        +square: Square
    }
    class `Walls` {
        ~cutsCorner(from: Square, to: Square) Boolean
        +openCorners: Set#lt;Walls.Corner#gt;
        +squares: Set#lt;Square#gt;
        ~stops(grid: GridSize, ax: Double, ay: Double, bx: Double, by: Double) Boolean
    }
    class `Walls.Corner` {
        <<data>>
        +x: Int
        +y: Int
    }
    `Glow` <|.. `Glow.Darkness`
    `Glow` <|.. `Glow.Shining`
    `LightSensitivity` *-- `LightSensitivity.Harmful` : light
    `LightSensitivity` *-- `LightSensitivity.Roll` : rolls
    `Passage` *-- `Passage.Creatures` : creatures
    `Terrain` --> `Walls` : walls
    `Walls` *-- `Walls.Corner` : openCorners
```
