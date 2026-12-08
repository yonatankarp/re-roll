# `desktop`

The classes of `com.yonatankarp.reroll.desktop`, in `app/desktop`. Generated from the compiled classes by `./gradlew :tools:architecture:generate`, and checked by
`./gradlew check`; do not edit. How to read it:
[architecture.md, section 5](../../../architecture.md#5-level-4-classes).

```mermaid
classDiagram
    class `RandomSeeds` {
        <<object>>
        +next() Seed
    }
    class `ThisComputer` {
        +handOver(installer: Installer, bytes: ByteArray) Result#lt;Unit#gt;
        +platform: Platform?
        +version: Version
    }
    `SeedSource` <|.. `RandomSeeds`
    `ThisMachine` <|.. `ThisComputer`
```
