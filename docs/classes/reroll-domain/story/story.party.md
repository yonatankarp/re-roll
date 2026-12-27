# `story.party`

The classes of `com.yonatankarp.reroll.story.party`, in `reroll-domain/story`. Generated from the compiled classes by `./gradlew :reroll-tools:architecture:generate`, and checked by
`./gradlew check`; do not edit. How to read it:
[architecture.md, section 5](../../../architecture.md#5-level-4-classes).

```mermaid
classDiagram
    class `Companion` {
        <<data>>
        +name: String
        +pronouns: String
    }
    class `Party` {
        +companions(dice: Dice) Map#lt;ActorId, Companion#gt;
    }
    `Party` --> `Companion` : candidates
```
