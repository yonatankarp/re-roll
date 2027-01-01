# `dnd.view`

The classes of `com.yonatankarp.reroll.dnd.view`, in `reroll-adapters/output/dnd-view`. Generated from the compiled classes by `./gradlew :reroll-tools:architecture:generate`, and checked by
`./gradlew check`; do not edit. How to read it:
[architecture.md, section 5](../../../../architecture.md#5-level-4-classes).

```mermaid
classDiagram
    class `DndView` {
        +card(pending: Pending#lt;DndFrame, DndResume#gt;, state: DndState) Card?
        +choices(pending: Pending#lt;DndFrame, DndResume#gt;, state: DndState) List#lt;ChoiceGroup#gt;
        +clue(text: String) String
        +combat(pending: Pending#lt;DndFrame, DndResume#gt;, state: DndState) Combat?
        +creation(pending: Pending#lt;DndFrame, DndResume#gt;, state: DndState) Creation?
        +cue(occurrence: Occurrence#lt;DndEvent#gt;, before: DndState) Cue?
        +icon(occurrence: Occurrence#lt;DndEvent#gt;, before: DndState) Icon?
        +line(occurrence: Occurrence#lt;DndEvent#gt;, before: DndState) String?
        +moment(said: List#lt;Telling.Said#lt;DndState, DndEvent#gt;#gt;, pending: Pending#lt;DndFrame, DndResume#gt;, state: DndState) Card?
        +moment(said: List#lt;Telling.Said#lt;DndState, DndEvent#gt;#gt;, state: DndState) Card?
        +party(state: DndState) List#lt;Sheet#gt;
        +playerDied(state: DndState) Boolean
        +prompt(pending: Pending#lt;DndFrame, DndResume#gt;, state: DndState) String?
        +rest(option: Option.Id, state: DndState) Rest?
        +roll(event: DndEvent, before: DndState) Roll?
        +round(state: DndState) Int?
        +shop(pending: Pending#lt;DndFrame, DndResume#gt;, state: DndState) Shop?
        +tally(said: List#lt;Telling.Said#lt;DndState, DndEvent#gt;#gt;) List#lt;String#gt;
    }
    `SystemView` <|.. `DndView` : SystemView#lt;DndState, DndFrame, DndResume, DndEvent#gt;
```
