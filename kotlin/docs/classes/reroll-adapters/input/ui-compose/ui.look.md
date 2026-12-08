# `ui.look`

The classes of `com.yonatankarp.reroll.ui.look`, in `reroll-adapters/input/ui-compose`. Generated from the compiled classes by `./gradlew :reroll-tools:architecture:generate`, and checked by
`./gradlew check`; do not edit. How to read it:
[architecture.md, section 5](../../../../architecture.md#5-level-4-classes).

```mermaid
classDiagram
    class `ButtonLook` {
        <<enum>>
        Filled
        Plain
        Leather
        +border: Color
        +pressed: Color
        +rest: Color
        +ring: Color
        +text: Color
    }
    class `Faces` {
        +body: FontFamily
        +caps: FontFamily
        +face: FontFamily
        +heading: FontFamily
        +read()$ Faces
        +title: FontFamily
    }
    class `Palette` {
        <<object>>
        +accent: Color
        +accentInk: Color
        +accentPressed: Color
        +age: Color
        +brass: Color
        +edge: Color
        +glow: Color
        +gold: Color
        +ink: Color
        +leather: Color
        +leatherInk: Color
        +leatherPressed: Color
        +muted: Color
        +panel: Color
        +parchment: Color
        +pressed: Color
        +sheen: Color
    }
    class `Sizes` {
        <<object>>
        +apart: Dp
        +banner: Dp
        +capGap: Dp
        +cardLift: Dp
        +column: Dp
        +coverHeight: Dp
        +coverWidth: Dp
        +drawer: Dp
        +drawerLift: Dp
        +fingertip: Dp
        +leastBanner: Dp
        +line: Dp
        +margin: Dp
        +near: Dp
        +number: Dp
        +page: Dp
        +readingRoom: TextUnit
        +ring: Dp
        +rule: Dp
        +sceneHeight: Dp
        +sceneWidth: Dp
        +sheetFoot: Dp
        +tabletBanner: Dp
        +thumbHeight: Dp
        +thumbWidth: Dp
    }
```
