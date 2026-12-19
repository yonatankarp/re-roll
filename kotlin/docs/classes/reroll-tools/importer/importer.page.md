# `importer.page`

The classes of `com.yonatankarp.reroll.importer.page`, in `reroll-tools/importer`. Generated from the compiled classes by `./gradlew :reroll-tools:architecture:generate`, and checked by
`./gradlew check`; do not edit. How to read it:
[architecture.md, section 5](../../../architecture.md#5-level-4-classes).

```mermaid
classDiagram
    class `ClassAtom.Unit` {
        +addTo(units: BitSet) Unit
        +unit: Int
    }
    class `ClassAtom.Units` {
        +addTo(units: BitSet) Unit
    }
    class `JsRegex` {
        +regex: Regex
        +replace(text: String, replacement: String) String
        +replace(text: String, transform: Function1#lt;MatchResult, String#gt;) String
    }
    `ClassAtom` <|.. `ClassAtom.Unit`
    `ClassAtom` <|.. `ClassAtom.Units`
```
