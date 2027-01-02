package com.yonatankarp.reroll.dnd.save

import com.yonatankarp.reroll.dnd.ability.Ability
import com.yonatankarp.reroll.dnd.ability.ScoreMethod
import com.yonatankarp.reroll.dnd.ability.Skill
import com.yonatankarp.reroll.dnd.action.Deed
import com.yonatankarp.reroll.dnd.action.KnownAction
import com.yonatankarp.reroll.dnd.action.Tactic
import com.yonatankarp.reroll.dnd.character.CharacterBuild
import com.yonatankarp.reroll.dnd.character.CharacterClass
import com.yonatankarp.reroll.dnd.character.ROGUE
import com.yonatankarp.reroll.dnd.character.increase
import com.yonatankarp.reroll.dnd.character.level
import com.yonatankarp.reroll.dnd.character.srdItem
import com.yonatankarp.reroll.dnd.check.Dc
import com.yonatankarp.reroll.dnd.condition.Condition
import com.yonatankarp.reroll.dnd.damage.DamageType
import com.yonatankarp.reroll.dnd.dice.D20Face
import com.yonatankarp.reroll.dnd.dice.DiceExpression
import com.yonatankarp.reroll.dnd.dice.Edge
import com.yonatankarp.reroll.dnd.dice.RollBonus
import com.yonatankarp.reroll.dnd.difficulty.Difficulty
import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.dnd.health.Wounds
import com.yonatankarp.reroll.dnd.rest.Rest
import com.yonatankarp.reroll.dnd.state.ActiveEffect
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.dnd.state.Modifier
import com.yonatankarp.reroll.dnd.system.DndFrame
import com.yonatankarp.reroll.dnd.system.DndResume
import com.yonatankarp.reroll.dnd.system.Sheet
import com.yonatankarp.reroll.dnd.system.ShortRestChoice
import com.yonatankarp.reroll.dnd.system.TurnChoice
import com.yonatankarp.reroll.dnd.system.TurnOf
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.dnd.state.DndEvent.RollReported.Against.Check.Made as CheckMade

// One of every value of each closed set a save writes by its name: it says nothing a run could play, only what a save
// can hold. Built from each set's values, so one added is in the golden save as soon as the golden holds it.

/**
 * Every closed set a save writes by the names of its values: a value renamed no longer reads the saves that hold it,
 * so the golden save holds every one.
 */
val EVERY_SET_WRITTEN_BY_NAME: List<List<Enum<*>>> = listOf(
    Ability.entries, Skill.entries, Condition.entries, DamageType.entries, Tactic.entries, RollBonus.Roll.entries,
    CharacterBuild.Answer.Abilities.Cap.entries, Edge.entries, CharacterClass.HitDie.entries, Wounds.entries,
    Difficulty.entries, Rest.entries, Actor.Side.entries, Actor.Budget.Part.entries, ActiveEffect.Lasts.entries,
    TurnChoice.Spending.entries, TurnChoice.Shove.How.entries, ScoreMethod.entries, Sheet.Section.entries,
    DndEvent.LeftFight.Way.entries, Deed.entries,
)

// A bonus of a d4 to every [roll] of its kind, checks with Stealth alone.
private fun aBonusTo(roll: RollBonus.Roll) =
    RollBonus(roll, DiceExpression.of("1d4"), skill = Skill.Stealth.takeIf { roll == RollBonus.Roll.Checks })

private fun anEffectOf(what: ActiveEffect.What) =
    ActiveEffect(ActiveEffect.Source.of("named"), THE_ROGUE, what, ActiveEffect.Lasts.UntilEnded)

/**
 * Checks made with every skill, every condition ended, damage of every type, effects of every tactic taken and of a
 * bonus to every roll, a level raising an ability score to every cap, a monster leaving a fight every way, and one arriving
 * in it.
 */
val EVERY_EVENT_OF_EVERY_NAME: List<DndEvent> =
    Skill.entries.map { skill ->
        DndEvent.RollReported(ActorId.PLAYER, D20Face.of(10), 12, DndEvent.RollReported.Against.Check(Dc.of(10), CheckMade.WithSkill(skill)))
    } +
        Condition.entries.map { condition -> DndEvent.ConditionRemoved(THE_GOBLIN, condition) } +
        DamageType.entries.map { type -> DndEvent.Damaged(ActorId.PLAYER, 1, critical = false, massive = false, type = type) } +
        Tactic.entries.map { tactic -> DndEvent.EffectAdded(THE_GOBLIN, anEffectOf(ActiveEffect.What.Took(tactic))) } +
        RollBonus.Roll.entries.map { roll ->
            DndEvent.EffectAdded(THE_GOBLIN, anEffectOf(ActiveEffect.What.Changes(Modifier.Adds(aBonusTo(roll)))))
        } +
        CharacterBuild.Answer.Abilities.Cap.entries.map { cap ->
            DndEvent.CharacterAdvanced(THE_ROGUE, level(ROGUE, increase(Ability.Dexterity to 2, cap = cap)), 27)
        } +
        DndEvent.LeftFight.Way.entries.map { way -> DndEvent.LeftFight(THE_GOBLIN, way) } +
        DndEvent.MonstersArrived(listOf(THE_GOBLIN_WARRIOR), mapOf(THE_GOBLIN to Square(4, 1)))

/** A hit landed at every edge. */
val EVERY_FRAME_OF_EVERY_NAME: List<DndFrame> =
    Edge.entries.map { edge -> DndFrame.ApplyHit(ActorId.PLAYER, KnownAction.Id.UnarmedStrike, THE_GOBLIN, critical = false, edge = edge) }

/** A Short Rest offering every hit die, and a turn offering to strike a foe looking every way it can be hurt. */
val EVERY_RESUME_OF_EVERY_NAME: List<DndResume> =
    CharacterClass.HitDie.entries.map { die -> ShortRestChoice(die, gear = false, A_REST_START) } +
        TurnOf(
            ActorId.PLAYER,
            Wounds.entries.map { wounds ->
                TurnChoice.Use(KnownAction.Id.Wielded(srdItem("dagger")), THE_GOBLIN, TurnChoice.Use.Looks.Hurt(wounds))
            },
        )

/** A run started again at every difficulty, with nobody in it. */
val EVERY_START_OF_EVERY_NAME: List<DndState> = Difficulty.entries.map { difficulty -> DndState(emptyList(), difficulty = difficulty) }
