# `fidelity.readaloud`

The classes of `com.yonatankarp.reroll.fidelity.readaloud`, in `reroll-tools/fidelity`. Generated from the compiled classes by `./gradlew :reroll-tools:architecture:generate`, and checked by
`./gradlew check`; do not edit. How to read it:
[architecture.md, section 5](../../../architecture.md#5-level-4-classes).

```mermaid
classDiagram
    class `ReadAloudCommandLine` {
        +run(args: List#lt;String#gt;) Int
    }
    class `ReadAloudSource` {
        <<data>>
        +boxes: List#lt;Int#gt;
        +heading: String
        +paragraphs: List#lt;Int#gt;?
    }
```
