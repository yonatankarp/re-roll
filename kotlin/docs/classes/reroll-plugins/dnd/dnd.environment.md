# `dnd.environment`

The classes of `com.yonatankarp.reroll.dnd.environment`, in `reroll-plugins/dnd`. Generated from the compiled classes by `./gradlew :reroll-tools:architecture:generate`, and checked by
`./gradlew check`; do not edit. How to read it:
[architecture.md, section 5](../../../architecture.md#5-level-4-classes).

```mermaid
classDiagram
    class `Environment` {
        <<data>>
        +exposure: Exposure?
    }
    class `Exposure` {
        <<data>>
        +MOST_EXHAUSTION: Int$
        +ability: Ability
        +constitutionGrace: Boolean
        +dc: Dc
        +dcStep: Int
        +every: Exposure.Every
        +mostExhaustion: Int
        +resisted: DamageType?
    }
    class `Exposure.Every` {
        <<enum>>
        Hour
        Minute
    }
    `Environment` --> `Exposure` : exposure
    `Exposure` *-- `Exposure.Every` : every
```
