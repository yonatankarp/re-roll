# `ui.look`

The classes of `com.yonatankarp.reroll.ui.look`, in `adapters/input/ui-compose`. Generated from the compiled classes by `./gradlew :tools:architecture:generate`, and checked by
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
    }
```
