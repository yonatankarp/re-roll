# `notices`

The classes of `com.yonatankarp.reroll.notices`, in `reroll-tools/notices`. Generated from the compiled classes by `./gradlew :reroll-tools:architecture:generate`, and checked by
`./gradlew check`; do not edit. How to read it:
[architecture.md, section 5](../../../architecture.md#5-level-4-classes).

```mermaid
classDiagram
    class `Bundled` {
        <<data>>
        +licence: String
        +name: String
        +source: String
        +texts: List#lt;String#gt;
    }
    class `Clip` {
        <<data>>
        +file: String
        +model: String
        +voice: String
    }
    class `Credit` {
        <<data>>
        +author: String
        +changes: String
        +file: String
        +licence: String
        +source: String
        +title: String
    }
    class `Notices` {
        +licenceTexts: Int
        +text: String
    }
    class `NoticesCommandLine` {
        +run(args: List#lt;String#gt;) Int
    }
```
