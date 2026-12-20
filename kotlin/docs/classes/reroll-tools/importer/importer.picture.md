# `importer.picture`

The classes of `com.yonatankarp.reroll.importer.picture`, in `reroll-tools/importer`. Generated from the compiled classes by `./gradlew :reroll-tools:architecture:generate`, and checked by
`./gradlew check`; do not edit. How to read it:
[architecture.md, section 5](../../../architecture.md#5-level-4-classes).

```mermaid
classDiagram
    class `Crop` {
        <<data>>
        +height: Int
        +rebased(union: Crop) Crop
        +union(crops: List#lt;Crop#gt;)$ Crop
        +width: Int
        +x: Int
        +y: Int
    }
    class `CwebpCodec` {
        +read(file: File) BufferedImage
        +size(file: File) Size
        +write(image: BufferedImage, highQuality: Boolean, target: File) Unit
    }
    class `PictureCodec` {
        <<interface>>
        +read(file: File)* BufferedImage
        +size(file: File)* Size
        +write(image: BufferedImage, highQuality: Boolean, target: File)* Unit
    }
    class `Report` {
        <<data>>
        +bytesAfter: Long
        +bytesBefore: Long
        +converted: Int
        +cropped: List#lt;String#gt;
        +missing: List#lt;String#gt;
        +shrunk: List#lt;String#gt;
        +skipped: List#lt;String#gt;
        +uncropped: List#lt;String#gt;
    }
    class `Size` {
        <<data>>
        +height: Int
        +width: Int
    }
    `PictureCodec` <|.. `CwebpCodec`
```
