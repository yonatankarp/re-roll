# `ui.dice`

The classes of `com.yonatankarp.reroll.ui.dice`, in `reroll-adapters/input/ui-compose`. Generated from the compiled classes by `./gradlew :reroll-tools:architecture:generate`, and checked by
`./gradlew check`; do not edit. How to read it:
[architecture.md, section 5](../../../../architecture.md#5-level-4-classes).

```mermaid
classDiagram
    class `DieShape` {
        +D10: DieShape$
        +D12: DieShape$
        +D20: DieShape$
        +D6: DieShape$
        +D8: DieShape$
        +corners: List#lt;Vector#gt;
        +faces: List#lt;DieShape.Face#gt;
        +of(sides: Int)$ DieShape?
        +radius: Float
        +settledShowing(number: Int) Turn
        +showing(turn: Turn) Int
        +sides: Int
        +tumbling(number: Int, thrown: Float) Turn
    }
    class `DieShape.Face` {
        +corners: List#lt;Int#gt;
        +middle: Vector
        +normal: Vector
        +number: Int
    }
    class `Mark` {
        <<enum>>
        Success
        Failure
        Hit
        Miss
        +glyph: Glyph
        +good: Boolean
        +word: String
    }
    class `Rise` {
        <<data>>
        +flown: Float
        +of(natural: Int, total: Int?, rise: Float)$ Rise
        +written: Int
    }
    class `Turn` {
        +NONE: Turn$
        +about(axis: Vector, angle: Float)$ Turn
        +bringing(from: Vector, to: Vector)$ Turn
        +of(point: Vector) Vector
        +times(other: Turn) Turn
    }
    class `Vector` {
        <<data>>
        +TOWARDS: Vector$
        +cross(other: Vector) Vector
        +dot(other: Vector) Float
        +length: Float
        +plus(other: Vector) Vector
        +times(by: Float) Vector
        +unit: Vector
        +x: Float
        +y: Float
        +z: Float
    }
    `DieShape.Face` --> `DieShape` : shape
    `DieShape.Face` --> `Vector` : middle, normal
    `DieShape` *-- `DieShape.Face` : faces
    `DieShape` --> `Vector` : corners
    `Turn` --> `Vector` : right, towards, up
```
