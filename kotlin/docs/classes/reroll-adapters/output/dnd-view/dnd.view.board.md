# `dnd.view.board`

The classes of `com.yonatankarp.reroll.dnd.view.board`, in `reroll-adapters/output/dnd-view`. Generated from the compiled classes by `./gradlew :reroll-tools:architecture:generate`, and checked by
`./gradlew check`; do not edit. How to read it:
[architecture.md, section 5](../../../../architecture.md#5-level-4-classes).

```mermaid
classDiagram
    class `Aims` {
        <<object>>
        +endTurn(decision: Decision#lt;DndFrame, DndResume#gt;) Option.Id?
        +of(decision: Decision#lt;DndFrame, DndResume#gt;) Map#lt;ActorId, List#lt;Option.Id#gt;#gt;
        +targets(decision: Decision#lt;DndFrame, DndResume#gt;) Set#lt;ActorId#gt;
    }
    class `Fights` {
        +of(pending: Pending#lt;DndFrame, DndResume#gt;, state: DndState) Combat?
        +of(state: DndState) Combat?
    }
    class `Grounds` {
        <<object>>
        +of(fight: Combat, state: DndState, spots: List#lt;Combat.Board.Spot#gt;) Combat.Board
    }
    class `Spots` {
        <<object>>
        +chosen(resume: DndResume, fighter: ActorId) Int
        +of(resume: DndResume, listed: Function1#lt;Option.Id, String#gt;) List#lt;Combat.Board.Spot#gt;
        +picking(resume: DndResume) Combat.Picking?
    }
    class `TurnHead` {
        <<object>>
        +of(resume: DndResume, state: DndState) Combat.Turn?
    }
```
