# `yaml.art`

The classes of `com.yonatankarp.reroll.yaml.art`, in `reroll-adapters/output/content-yaml`. Generated from the compiled classes by `./gradlew :reroll-tools:architecture:generate`, and checked by
`./gradlew check`; do not edit. How to read it:
[architecture.md, section 5](../../../../architecture.md#5-level-4-classes).

```mermaid
classDiagram
    class `FilePictureSource` {
        +read(path: PicturePath) Picture
    }
    `PictureSource` <|.. `FilePictureSource`
```
