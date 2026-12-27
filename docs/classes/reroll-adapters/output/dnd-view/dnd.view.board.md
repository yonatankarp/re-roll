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
    }
    class `Grounds` {
        <<object>>
        +of(fight: Combat, state: DndState, map: Combat.Board.BattleMap?, risky: Set#lt;Square#gt;, spots: List#lt;Combat.Board.Spot#gt;, seen: Set#lt;Square#gt;) Combat.Board
    }
    class `Spots` {
        <<object>>
        +chosen(resume: DndResume, fighter: ActorId) Int
        +of(resume: DndResume, state: DndState, walking: Walking, reads: FightReads, listed: Function1#lt;Option.Id, String#gt;) List#lt;Combat.Board.Spot#gt;
        +picking(resume: DndResume) Combat.Picking?
        +strike(resume: DndResume, fighter: ActorId) Combat.Fighter.Strike?
    }
    class `TurnHead` {
        <<object>>
        +of(resume: DndResume, state: DndState, walking: Walking) Combat.Turn?
    }
    class `Walking` {
        +left(state: DndState, mover: Actor) Int
        +of(state: DndState, mover: Actor) List#lt;Offering#lt;Walk#gt;#gt;
        +provokes(state: DndState, mover: Actor, walk: Walk) Int
        +risky(state: DndState, mover: Actor, walk: Walk) Boolean
        +shorter(state: DndState, mover: Actor) Map#lt;Square, Offering#lt;Walk#gt;#gt;
        +warning(state: DndState, mover: Actor, walk: Walk) String?
        +whole(state: DndState, mover: Actor) Int
    }
    `Fights` --> `Walking` : walking
```
