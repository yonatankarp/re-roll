# `dnd.grid.area`

The classes of `com.yonatankarp.reroll.dnd.grid.area`, in `reroll-plugins/dnd`. Generated from the compiled classes by `./gradlew :reroll-tools:architecture:generate`, and checked by
`./gradlew check`; do not edit. How to read it:
[architecture.md, section 5](../../../architecture.md#5-level-4-classes).

```mermaid
classDiagram
    class `Area` {
        +aimedAt(shape: Area.Shape, origin: Square, aim: Square)$ Area
        +contains(point: Square) Boolean
        +fromSelf(shape: Area.Shape, origin: Square, toward: Direction)$ Area
        +pointsOfOrigin: List#lt;Pair#lt;Double, Double#gt;#gt;
    }
    class `Area.Shape` {
        <<sealed interface>>
    }
    class `Area.Shape.Cone` {
        <<data>>
        +length: Int
    }
    class `Area.Shape.Cube` {
        <<data>>
        +firstFrom(aim: Int) Int
        +side: Int
        +squares: Int
    }
    class `Area.Shape.Emanation` {
        <<data>>
        +radius: Int
    }
    class `Area.Shape.Line` {
        <<data>>
        +length: Int
        +width: Int
    }
    class `Area.Shape.Ring` {
        <<data>>
        +radius: Int
    }
    class `Area.Shape.Sphere` {
        <<data>>
        +radius: Int
    }
    class `Area.Shape.Wall` {
        <<data>>
        +length: Int
        +width: Int
    }
    `Area.Shape` <|.. `Area.Shape.Cone`
    `Area.Shape` <|.. `Area.Shape.Cube`
    `Area.Shape` <|.. `Area.Shape.Emanation`
    `Area.Shape` <|.. `Area.Shape.Line`
    `Area.Shape` <|.. `Area.Shape.Ring`
    `Area.Shape` <|.. `Area.Shape.Sphere`
    `Area.Shape` <|.. `Area.Shape.Wall`
    `Area` *-- `Area.Shape` : shape
```
