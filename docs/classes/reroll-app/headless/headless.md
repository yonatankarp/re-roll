# `headless`

The classes of `com.yonatankarp.reroll.headless`, in `reroll-app/headless`. Generated from the compiled classes by `./gradlew :reroll-tools:architecture:generate`, and checked by
`./gradlew check`; do not edit. How to read it:
[architecture.md, section 5](../../../architecture.md#5-level-4-classes).

```mermaid
classDiagram
    class `CaseSeed` {
        +next() Seed
    }
    class `FreshCase` {
        +differsFrom() Int?
        +kept: String?
        +listed: ListedCase
        +recorded: Recorded
        +recordedAgain(stamp: String) Recorded
    }
    class `InstalledD6` {
        <<object>>
        +bound(id: PluginId, adventure: Adventure#lt;GainLuck, HasLuck, D6Check, D6Encounter#gt;, content: Content.Read#lt;D6Entry, GainLuck, HasLuck, D6Check, D6Encounter#gt;, sections: BookSections) Bound#lt;D6State, D6Check, D6Encounter, D6Frame, GainLuck, HasLuck, LuckChanged, ChooseCost#gt;
        +definition: SystemDefinition
        +files: SystemFiles#lt;D6Entry#gt;
        +story: StoryFiles#lt;GainLuck, HasLuck, D6Check, D6Encounter#gt;
    }
    class `NumberedSeeds` {
        +next() Seed
    }
    `InstalledSystem` <|.. `InstalledD6` : InstalledSystem#lt;D6State, D6Check, D6Encounter, D6Frame, GainLuck, HasLuck, LuckChanged, ChooseCost, D6Entry#gt;
    `SeedSource` <|.. `CaseSeed`
    `SeedSource` <|.. `NumberedSeeds`
```
