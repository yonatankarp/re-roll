# `kernel.system`

The classes of `com.yonatankarp.reroll.kernel.system`, in `reroll-domain/kernel`. Generated from the compiled classes by `./gradlew :reroll-tools:architecture:generate`, and checked by
`./gradlew check`; do not edit. How to read it:
[architecture.md, section 5](../../../architecture.md#5-level-4-classes).

```mermaid
classDiagram
    class `GameSystem`~State : SystemState, AnyCheck : Check, AnyEncounter : Encounter, OwnFrame : SystemFrame, Effect : SystemEffect, Predicate : SystemPredicate, OwnEvent : SystemEvent, OwnResume : Resume#lt;OwnFrame#gt;~ {
        <<abstract>>
        +applyEffect(effect: Effect, state: State, dice: Dice)* SystemResult#lt;OwnEvent, OwnFrame, OwnResume#gt;
        +applyEvent(state: State, event: OwnEvent)* State
        +createRun(setup: RunSetup)* State
        #decideCheck(asked: AnyCheck, state: State, dice: Dice)* CheckResult#lt;OwnEvent, OwnFrame, OwnResume#gt;
        #decidePolicy(decision: Decision#lt;OwnFrame, OwnResume#gt;, state: State, dice: Dice)* Option.Id
        +definition: SystemDefinition
        +holds(predicate: Predicate, state: State)* Boolean
        +nextDecision(state: State) Decision#lt;OwnFrame, OwnResume#gt;?
        +policy(decision: Decision#lt;OwnFrame, OwnResume#gt;, state: State, dice: Dice) Option.Id
        +resolveCheck(asked: AnyCheck, state: State, dice: Dice) CheckResult#lt;OwnEvent, OwnFrame, OwnResume#gt;
        +rests(state: State) List#lt;RestOption#lt;Effect#gt;#gt;
        +runFrame(frame: OwnFrame, state: State, dice: Dice)* SystemResult#lt;OwnEvent, OwnFrame, OwnResume#gt;
        +sceneActions(state: State) List#lt;SceneAction#lt;Effect#gt;#gt;
        +sceneEntered(state: State) List#lt;OwnEvent#gt;
        +stands(decision: Decision#lt;OwnFrame, OwnResume#gt;, state: State) Boolean
        +startEncounter(encounter: AnyEncounter, options: Encounter.Options, state: State, dice: Dice)* SystemResult#lt;OwnEvent, OwnFrame, OwnResume#gt;
        +tactical(decision: Decision#lt;OwnFrame, OwnResume#gt;, state: State, dice: Dice) Option.Id?
    }
    class `Refusal`
    class `RestOption`~out E : SystemEffect~ {
        +PREFIX: String$
        +detail: String?
        +effect: E
        +offered: Option
        +option: Option
    }
    class `RunSetup` {
        +dice: Dice
        +party: List#lt;RunSetup.Member#gt;
        +settings: Map#lt;SystemSetting.Id, Option.Id#gt;
    }
    class `RunSetup.Member` {
        <<data>>
        +id: ActorId
        +name: String
        +role: RunSetup.Member.Role
    }
    class `RunSetup.Member.Role` {
        <<enum>>
        Player
        Companion
    }
    class `SceneAction`~out E : SystemEffect~ {
        +effect: E
        +needsRest: Boolean
        +option: Option
    }
    class `SystemDefinition` {
        +contentKinds: Map#lt;String, ContentKind#gt;
        +id: PluginId
        +outcomes: Outcomes
        +settings: List#lt;SystemSetting#gt;
        +version: Version
    }
    class `SystemEffect` {
        <<interface>>
        +references: List#lt;ContentId#gt;
    }
    class `SystemPredicate` {
        <<interface>>
    }
    class `SystemResult`~out V : SystemEvent, out F : SystemFrame, out R : Resume#lt;F#gt;~ {
        +events: List#lt;Occurrence#lt;V#gt;#gt;
        +next: List#lt;Next#lt;F, R#gt;#gt;
    }
    class `SystemSetting` {
        value Id(value: String)
        +default: Option.Id
        +forgives(chosen: Option.Id?) Boolean
        +forgiving: Set#lt;Option.Id#gt;
        +id: SystemSetting.Id
        +label: String
        +options: List#lt;Option#gt;
        +resolve(chosen: Option.Id?) Option.Id
    }
    class `SystemState` {
        <<interface>>
    }
    `GameSystem` --> `SystemDefinition` : definition
    `RunSetup.Member` *-- `RunSetup.Member.Role` : role
    `RunSetup` *-- `RunSetup.Member` : party
    `RunSetup` ..> `SystemSetting` : settings
    `SystemDefinition` --> `SystemSetting` : settings
```
