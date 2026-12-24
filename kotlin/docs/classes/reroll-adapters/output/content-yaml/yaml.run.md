# `yaml.run`

The classes of `com.yonatankarp.reroll.yaml.run`, in `reroll-adapters/output/content-yaml`. Generated from the compiled classes by `./gradlew :reroll-tools:architecture:generate`, and checked by
`./gradlew check`; do not edit. How to read it:
[architecture.md, section 5](../../../../architecture.md#5-level-4-classes).

```mermaid
classDiagram
    class `YamlContentSource`~T : ContentEntry, E : SystemEffect, P : SystemPredicate, C : Check, N : Encounter~ {
        +adventures() List#lt;AdventureCard#gt;
        +forget() Unit
        +open(adventure: PluginId) Opened
        +plugins() Set#lt;PluginId#gt;
        +rootsOutside() List#lt;String#gt;
    }
    `ContentSource` <|.. `YamlContentSource`
```
