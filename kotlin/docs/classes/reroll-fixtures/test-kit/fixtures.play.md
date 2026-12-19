# `fixtures.play`

The classes of `com.yonatankarp.reroll.fixtures.play`, in `reroll-fixtures/test-kit`. Generated from the compiled classes by `./gradlew :reroll-tools:architecture:generate`, and checked by
`./gradlew check`; do not edit. How to read it:
[architecture.md, section 5](../../../architecture.md#5-level-4-classes).

```mermaid
classDiagram
    class `Answering` {
        <<object>>
        +invoke(session: Session, option: Option.Id) Answered
    }
    `AnswerDecision` <|.. `Answering`
```
