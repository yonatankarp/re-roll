# `dnd.view.choice`

The classes of `com.yonatankarp.reroll.dnd.view.choice`, in `reroll-adapters/output/dnd-view`. Generated from the compiled classes by `./gradlew :reroll-tools:architecture:generate`, and checked by
`./gradlew check`; do not edit. How to read it:
[architecture.md, section 5](../../../../architecture.md#5-level-4-classes).

```mermaid
classDiagram
    class `AskedWords` {
        +of(resume: AimArea) Map#lt;Option.Id, String#gt;
        +of(resume: CastOn) Map#lt;Option.Id, String#gt;
        +of(resume: ChooseCharacter) Map#lt;Option.Id, String#gt;
        +of(resume: ChooseCommand) Map#lt;Option.Id, String#gt;
        +of(resume: ChooseCondition) Map#lt;Option.Id, String#gt;
        +of(resume: ChooseForm) Map#lt;Option.Id, String#gt;
        +of(resume: ChooseGuidedSkill) Map#lt;Option.Id, String#gt;
        +of(resume: ChooseHindrance) Map#lt;Option.Id, String#gt;
        +of(resume: ChooseLeap) Map#lt;Option.Id, String#gt;
        +of(resume: ChooseOrbType) Map#lt;Option.Id, String#gt;
        +of(resume: ChooseRetarget) Map#lt;Option.Id, String#gt;
        +of(resume: GearChoice) Map#lt;Option.Id, String#gt;
        +of(resume: HitOffer) Map#lt;Option.Id, String#gt;
        +of(resume: InitiativeSwap) Map#lt;Option.Id, String#gt;
        +of(resume: LevelChoice) Map#lt;Option.Id, String#gt;
        +of(resume: LuckOffer) Map#lt;Option.Id, String#gt;
        +of(resume: MakeHero) Map#lt;Option.Id, String#gt;
        +of(resume: MissedAttack) Map#lt;Option.Id, String#gt;
        +of(resume: MoveTo) Map#lt;Option.Id, String#gt;
        +of(resume: PickTargets) Map#lt;Option.Id, String#gt;
        +of(resume: PrepareChoice, options: List#lt;Option#gt;) Map#lt;Option.Id, String#gt;
        +of(resume: ReactionOffer) Map#lt;Option.Id, String#gt;
        +of(resume: ShopChoice) Map#lt;Option.Id, String#gt;
        +of(resume: ShortRestChoice) Map#lt;Option.Id, String#gt;
    }
    class `BuildWords` {
        +of(change: SheetChange) String
        +of(pick: OriginPick) String
        +of(pick: Pick) String
    }
    class `Choices` {
        +of(pending: Pending#lt;DndFrame, DndResume#gt;, state: DndState) List#lt;ChoiceGroup#gt;
    }
    class `FightFigures` {
        +of(choice: TurnChoice) ChoiceGroup.Choice.Figures?
        +routine(use: TurnChoice.Use) String?
        +summary(effect: Feature.Activation.Effect) String
        +summary(id: KnownAction.Id) String
        +summary(spell: Spell) String
    }
    class `Heading` {
        +compareTo(other: Heading) Int
        +isAction(choice: TurnChoice)$ Boolean
        +of(choice: TurnChoice, level: Function1#lt;Spell.Id, Spell.Level#gt;)$ Heading
        +spellOf(choice: TurnChoice)$ Spell.Id?
        +title: String
    }
    class `Prompts` {
        +of(pending: Pending#lt;DndFrame, DndResume#gt;, state: DndState) String?
    }
    class `SmallPrint` {
        +action(id: KnownAction.Id) String?
        +drink(potion: ContentId) String
        +numbers(effect: Feature.Activation.Effect) String
        +of(choice: TurnChoice) String?
        +spell(spell: Spell) String
        +story(spell: ContentId) String
    }
    class `TurnWords` {
        +aimOf(choice: TurnChoice) String?
        +of(choice: TurnChoice) String
    }
    `AskedWords` --> `BuildWords` : build
```
