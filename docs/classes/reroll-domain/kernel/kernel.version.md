# `kernel.version`

The classes of `com.yonatankarp.reroll.kernel.version`, in `reroll-domain/kernel`. Generated from the compiled classes by `./gradlew :reroll-tools:architecture:generate`, and checked by
`./gradlew check`; do not edit. How to read it:
[architecture.md, section 5](../../../architecture.md#5-level-4-classes).

```mermaid
classDiagram
    class `CaretRange` {
        <<data>>
        +accepts(version: Version) Boolean
        +of(text: String)$ CaretRange
        +parse(text: String)$ CaretRange?
    }
    class `Version` {
        <<data>>
        +compareTo(other: Version) Int
        +major: Int
        +minor: Int
        +of(text: String)$ Version
        +parse(text: String)$ Version?
        +patch: Int
    }
```
