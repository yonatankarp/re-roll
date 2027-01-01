# `application.port.input.picture`

The classes of `com.yonatankarp.reroll.application.port.input.picture`, in `reroll-application/port`. Generated from the compiled classes by `./gradlew :reroll-tools:architecture:generate`, and checked by
`./gradlew check`; do not edit. How to read it:
[architecture.md, section 5](../../../architecture.md#5-level-4-classes).

```mermaid
classDiagram
    class `Likeness` {
        <<data>>
        +face: Likeness.Face?
        +path: PicturePath
    }
    class `Likeness.Face` {
        <<data>>
        +of(x: Double, y: Double, size: Double)$ Likeness.Face
        +parse(x: Double, y: Double, size: Double)$ Likeness.Face?
        +size: Double
        +x: Double
        +y: Double
    }
    class `Picture` {
        <<sealed interface>>
    }
    class `Picture.Found` {
        +bytes: ByteArray
    }
    class `Picture.Missing` {
        <<data object>>
    }
    class `PicturePath` {
        <<value>>
        +of(value: String)$ PicturePath
        +parse(value: String)$ PicturePath?
        +value: String
    }
    class `ReadPicture` {
        <<interface>>
        +invoke(path: PicturePath)* Picture
    }
    `Picture` <|.. `Picture.Found`
    `Picture` <|.. `Picture.Missing`
    `Likeness` *-- `Likeness.Face` : face
    `Likeness` --> `PicturePath` : path
```
