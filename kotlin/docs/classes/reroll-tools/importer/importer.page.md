# `importer.page`

The classes of `com.yonatankarp.reroll.importer.page`, in `reroll-tools/importer`. Generated from the compiled classes by `./gradlew :reroll-tools:architecture:generate`, and checked by
`./gradlew check`; do not edit. How to read it:
[architecture.md, section 5](../../../architecture.md#5-level-4-classes).

```mermaid
classDiagram
    class `Block` {
        <<sealed interface>>
    }
    class `Block.Heading` {
        <<data>>
        +id: String
        +level: Int
        +text: String
    }
    class `Block.ListItem` {
        <<data>>
        +quote: Boolean
        +text: String
    }
    class `Block.Paragraph` {
        <<data>>
        +quote: Boolean
        +text: String
    }
    class `Block.Table` {
        <<data>>
        +caption: String
        +quote: Boolean
        +rows: List#lt;List#lt;String#gt;#gt;
    }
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
    class `Page` {
        +blocks: List#lt;Block#gt;
        +title: String
    }
    `Block` <|.. `Block.Heading`
    `Block` <|.. `Block.ListItem`
    `Block` <|.. `Block.Paragraph`
    `Block` <|.. `Block.Table`
    `ClassAtom` <|.. `ClassAtom.Unit`
    `ClassAtom` <|.. `ClassAtom.Units`
    `Page` --> `Block` : blocks
```
