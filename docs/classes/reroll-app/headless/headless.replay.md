# `headless.replay`

The classes of `com.yonatankarp.reroll.headless.replay`, in `reroll-app/headless`. Generated from the compiled classes by `./gradlew :reroll-tools:architecture:generate`, and checked by
`./gradlew check`; do not edit. How to read it:
[architecture.md, section 5](../../../architecture.md#5-level-4-classes).

```mermaid
classDiagram
    class `ReloadedAndReplayed` {
        +invoke(session: Session) Replayed
    }
    `ReplayRun` <|.. `ReloadedAndReplayed`
```
