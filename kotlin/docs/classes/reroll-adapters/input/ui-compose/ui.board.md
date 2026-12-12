# `ui.board`

The classes of `com.yonatankarp.reroll.ui.board`, in `reroll-adapters/input/ui-compose`. Generated from the compiled classes by `./gradlew :reroll-tools:architecture:generate`, and checked by
`./gradlew check`; do not edit. How to read it:
[architecture.md, section 5](../../../../architecture.md#5-level-4-classes).

```mermaid
classDiagram
    class `Framing` {
        <<data>>
        +columns: Int
        +fit() Framing.View
        +fitted: Float
        +frame: Size
        +least: Float
        +opening(on: Combat.Square?) Framing.View
        +panned(view: Framing.View, by: Offset) Framing.View
        +rows: Int
        +zoomed(view: Framing.View, by: Float, at: Offset) Framing.View
        +zoomedIn(view: Framing.View) Framing.View
        +zoomedOut(view: Framing.View) Framing.View
        +zoomsIn(view: Framing.View) Boolean
        +zoomsOut(view: Framing.View) Boolean
    }
    class `Framing.View` {
        <<data>>
        +offset: Offset
        +side: Float
    }
```
