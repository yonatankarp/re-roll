# `importer.yaml`

The classes of `com.yonatankarp.reroll.importer.yaml`, in `reroll-tools/importer`. Generated from the compiled classes by `./gradlew :reroll-tools:architecture:generate`, and checked by
`./gradlew check`; do not edit. How to read it:
[architecture.md, section 5](../../../architecture.md#5-level-4-classes).

```mermaid
classDiagram
    class `Fold` {
        <<enum>>
        Flow
        Block
        Quoted
    }
    class `FoldWidths` {
        +indentAtStart: Int?
        +lineWidth: Int
        +minContentWidth: Int
        +overflowed: Function0#lt;Unit#gt;
    }
    class `Rewrite` {
        <<sealed interface>>
    }
    class `Rewrite.Rewritten` {
        <<data>>
        +text: String
    }
    class `Rewrite.Unchanged` {
        <<data object>>
    }
    class `Rewrite.Unplaced` {
        <<data>>
        +paths: List#lt;String#gt;
    }
    class `YamlContext` {
        +flowWidths() FoldWidths
        +forceBlockIndent: Boolean
        +implicitKey: Boolean
        +indent: String
        +indentAtStart: Int?
        +indentStep: String
        +lineWidth: Int
    }
    `Rewrite` <|.. `Rewrite.Rewritten`
    `Rewrite` <|.. `Rewrite.Unchanged`
    `Rewrite` <|.. `Rewrite.Unplaced`
```
