# `ui.board`

The classes of `com.yonatankarp.reroll.ui.board`, in `reroll-adapters/input/ui-compose`. Generated from the compiled classes by `./gradlew :reroll-tools:architecture:generate`, and checked by
`./gradlew check`; do not edit. How to read it:
[architecture.md, section 5](../../../../architecture.md#5-level-4-classes).

```mermaid
classDiagram
    class `CuesPlaying` {
        +cue: Cue?
        +cues: List#lt;Cue#gt;
        +flightOf(fighters: List#lt;Combat.Fighter#gt;, view: Framing.View, still: Boolean) CuesPlaying.Flight?
        +playing: Int
        +shiftOf(fighter: ActorId, square: Combat.Square, fighters: List#lt;Combat.Fighter#gt;, view: Framing.View, still: Boolean) Offset
        +shown: Animatable#lt;Float, AnimationVector1D#gt;
    }
    class `CuesPlaying.Flight` {
        <<data>>
        +angle: Float
        +at: Offset
        +style: Cue.Rolled.Attack.Style
    }
    class `Framing` {
        <<data>>
        +carried(view: Framing.View, from: Framing) Framing.View
        +centred(view: Framing.View, on: Combat.Square) Framing.View
        +columns: Int
        +fit() Framing.View
        +fitted: Float
        +frame: Size
        +kept(view: Framing.View, on: Combat.Square) Framing.View
        +least: Float
        +opening(on: Combat.Square?) Framing.View
        +panned(view: Framing.View, by: Offset) Framing.View
        +rows: Int
        +squareAt(view: Framing.View, point: Offset) Combat.Square?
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
    class `Sight` {
        <<enum>>
        Clear
        Remembered
        Hidden
    }
    class `Step` {
        <<enum>>
        Left
        Right
        Up
        Down
        +across: Int
        +down: Int
        +of(key: Key)$ Step?
    }
    class `ZoomKeys` {
        +asked: SharedFlow#lt;ZoomKeys.Zoom#gt;
        +read(event: KeyEvent) Boolean
    }
    class `ZoomKeys.Zoom` {
        <<enum>>
        In
        Out
        Fit
    }
    `ZoomKeys` *-- `ZoomKeys.Zoom` : asked, pressed
```
