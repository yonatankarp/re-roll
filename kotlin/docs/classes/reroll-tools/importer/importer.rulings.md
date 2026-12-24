# `importer.rulings`

The classes of `com.yonatankarp.reroll.importer.rulings`, in `reroll-tools/importer`. Generated from the compiled classes by `./gradlew :reroll-tools:architecture:generate`, and checked by
`./gradlew check`; do not edit. How to read it:
[architecture.md, section 5](../../../architecture.md#5-level-4-classes).

```mermaid
classDiagram
    class `RulesTerms` {
        <<data>>
        +kinds: Set#lt;String#gt;?
        +lower: Set#lt;String#gt;?
        +terms: Set#lt;String#gt;
        +words: Set#lt;String#gt;
    }
    class `Ruling` {
        <<data>>
        +about: List#lt;String#gt;
        +library: List#lt;String#gt;
        +plugin: String
    }
    class `TopHeading` {
        <<sealed interface>>
    }
    class `TopHeading.Book` {
        <<data>>
        +edition: String
        +plugin: String
    }
    class `TopHeading.NotABook` {
        <<data object>>
    }
    class `TopHeading.Unheld` {
        <<data object>>
    }
    `TopHeading` <|.. `TopHeading.Book`
    `TopHeading` <|.. `TopHeading.NotABook`
    `TopHeading` <|.. `TopHeading.Unheld`
```
