# `dnd.sight`

The classes of `com.yonatankarp.reroll.dnd.sight`, in `reroll-plugins/dnd`. Generated from the compiled classes by `./gradlew :reroll-tools:architecture:generate`, and checked by
`./gradlew check`; do not edit. How to read it:
[architecture.md, section 5](../../../architecture.md#5-level-4-classes).

```mermaid
classDiagram
    class `SensesOf` {
        <<interface>>
        +sensesOf(actor: Actor)* Senses
    }
    class `Shed` {
        +bearer: Actor
        +effect: ActiveEffect
        +fallsOn(square: Square, terrain: Terrain) Boolean
        +from: Square
        +lit: Modifier.Lit
        +squares(terrain: Terrain) Set#lt;Square#gt;
    }
```
