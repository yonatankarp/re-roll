# `dnd.treasure`

The classes of `com.yonatankarp.reroll.dnd.treasure`, in `reroll-plugins/dnd`. Generated from the compiled classes by `./gradlew :reroll-tools:architecture:generate`, and checked by
`./gradlew check`; do not edit. How to read it:
[architecture.md, section 5](../../../architecture.md#5-level-4-classes).

```mermaid
classDiagram
    class `Coins` {
        <<value>>
        +None: Coins$
        +compareTo(other: Coins) Int
        +copper: Int
        +lessUpTo(other: Coins) Coins
        +of(copper: Int)$ Coins
        +parse(copper: Int)$ Coins?
        +plus(other: Coins) Coins
        +times(count: Int) Coins
    }
```
