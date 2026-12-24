# `dnd.condition`

The classes of `com.yonatankarp.reroll.dnd.condition`, in `reroll-plugins/dnd`. Generated from the compiled classes by `./gradlew :reroll-tools:architecture:generate`, and checked by
`./gradlew check`; do not edit. How to read it:
[architecture.md, section 5](../../../architecture.md#5-level-4-classes).

```mermaid
classDiagram
    class `Condition` {
        <<enum>>
        Blinded
        Charmed
        Deafened
        Frightened
        Grappled
        Incapacitated
        Invisible
        Paralyzed
        Petrified
        Poisoned
        Prone
        Restrained
        Stunned
        Unconscious
        +hampersAttacks: Boolean
        +holdsInPlace: Boolean
        +incapacitates: Boolean
        +opensToAttacks: Boolean
        +sourced: Boolean
        +worstFirst: List#lt;Condition#gt;$
    }
```
