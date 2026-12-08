# `dnd.grid`

The classes of `com.yonatankarp.reroll.dnd.grid`, in `reroll-plugins/dnd`. Generated from the compiled classes by `./gradlew :reroll-tools:architecture:generate`, and checked by
`./gradlew check`; do not edit. How to read it:
[architecture.md, section 5](../../../architecture.md#5-level-4-classes).

```mermaid
classDiagram
    class `Direction` {
        <<enum>>
        North
        NorthEast
        East
        SouthEast
        South
        SouthWest
        West
        NorthWest
        +between(origin: Square, aim: Square)$ Direction?
        ~dx: Int
        ~dy: Int
    }
    class `GridSize` {
        <<data>>
        +aimsAround(origin: Square) List#lt;Square#gt;
        +aimsWithin(origin: Square, feet: Int) List#lt;Square#gt;
        +contains(square: Square) Boolean
        +height: Int
        +nearestOpen(from: Square, taken: Set#lt;Square#gt;) Square?
        +width: Int
    }
    class `Square` {
        <<data>>
        +feetTo(other: Square) Int
        ~step(dx: Int, dy: Int) Square?
        +x: Int
        +y: Int
    }
```
