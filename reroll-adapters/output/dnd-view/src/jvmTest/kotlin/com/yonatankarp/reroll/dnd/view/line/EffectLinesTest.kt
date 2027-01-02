package com.yonatankarp.reroll.dnd.view.line

import com.yonatankarp.reroll.dnd.ability.Skill
import com.yonatankarp.reroll.dnd.action.Tactic
import com.yonatankarp.reroll.dnd.character.CharacterClass
import com.yonatankarp.reroll.dnd.check.Dc
import com.yonatankarp.reroll.dnd.condition.Condition
import com.yonatankarp.reroll.dnd.damage.DamageType
import com.yonatankarp.reroll.dnd.dice.DiceExpression
import com.yonatankarp.reroll.dnd.dice.RollBonus
import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.dnd.state.ActiveEffect
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.dnd.state.Modifier
import com.yonatankarp.reroll.dnd.system.ROADSIDE_GOBLIN_1
import com.yonatankarp.reroll.dnd.view.anEffect
import com.yonatankarp.reroll.dnd.view.told
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.content.ContentId
import kotlin.test.Test
import kotlin.test.assertEquals

// What the player is told of effects coming and going, of Concentration and of Exhaustion, at the start of the
// roadside fight.

/** A change an effect makes that has no word of its own, so the effect is told by where it came from. */
private val ADVANTAGE = ActiveEffect.What.Changes(Modifier.AdvantageOnItsNextAttack)

private fun effectOnHollis(source: String, what: ActiveEffect.What) = DndEvent.EffectAdded(ActorId.PLAYER, anEffect(source, what))

private fun effectOnTheGoblin(source: String, what: ActiveEffect.What) =
    DndEvent.EffectAdded(ROADSIDE_GOBLIN_1, anEffect(source, what))

class EffectLinesTest {
    @Test
    fun `innate sorcery's advantage is told as being affected by it`() {
        // Given
        val event = effectOnHollis(
            "feature:srd52:feature/innate-sorcery:0",
            ActiveEffect.What.Changes(Modifier.AdvantageOnSpellAttacksOf(CharacterClass.Id(requireNotNull(ContentId.parse("srd52:class/sorcerer"))))),
        )
        val expected = "Hollis Brand is affected by Innate Sorcery."

        // When
        val actual = told(event)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a rage extended is told as kept up`() {
        // Given
        val event = DndEvent.EffectExtended(ActorId.PLAYER, ActiveEffect.Source.of("feature:srd52:feature/rage:0"))
        val expected = "Hollis Brand keeps up Rage."

        // When
        val actual = told(event)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `guidance is told with the skill it guides`() {
        // Given
        val event = effectOnHollis(
            "spell:srd52:spell/guidance",
            ActiveEffect.What.Changes(Modifier.Adds(RollBonus(RollBonus.Roll.Checks, DiceExpression.of("1d4"), skill = Skill.SleightOfHand))),
        )
        val expected = "Hollis Brand is affected by Guidance (Sleight of Hand)."

        // When
        val actual = told(event)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `each change rage leaves is told as being affected by rage`() {
        // Given
        val event = effectOnHollis("feature:srd52:feature/rage:0", ActiveEffect.What.Changes(Modifier.Resists(DamageType.Slashing)))
        val expected = "Hollis Brand is affected by Rage."

        // When
        val actual = told(event)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `taking the dodge is told as dodging`() {
        // Given
        val event = effectOnHollis("tactic:dodge", ActiveEffect.What.Took(Tactic.Dodge))
        val expected = "Hollis Brand is dodging."

        // When
        val actual = told(event)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `taking the dash is told as dashing`() {
        // Given
        val event = effectOnHollis("tactic:dash", ActiveEffect.What.Took(Tactic.Dash))
        val expected = "Hollis Brand is dashing."

        // When
        val actual = told(event)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `disengaging is told`() {
        // Given
        val event = effectOnHollis("tactic:disengage", ActiveEffect.What.Took(Tactic.Disengage))
        val expected = "Hollis Brand is disengaging."

        // When
        val actual = told(event)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `hiding is told as hidden`() {
        // Given
        val event = effectOnHollis("tactic:hide", ActiveEffect.What.Hidden(Dc.of(15)))
        val expected = "Hollis Brand is hidden."

        // When
        val actual = told(event)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a goblin slowed is told as slowed`() {
        // Given
        val event = effectOnTheGoblin("mastery:slow", ActiveEffect.What.Changes(Modifier.Slowed))
        val expected = "Goblin Warrior 1 is slowed."

        // When
        val actual = told(event)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a goblin halted by a command is told as halted`() {
        // Given
        val event = effectOnTheGoblin("spell:srd52:spell/command", ActiveEffect.What.Changes(Modifier.Halted))
        val expected = "Goblin Warrior 1 is halted."

        // When
        val actual = told(event)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a goblin knocked prone is told by its condition`() {
        // Given
        val event = effectOnTheGoblin("tactic:shove", ActiveEffect.What.Has(Condition.Prone))
        val expected = "Goblin Warrior 1 is prone."

        // When
        val actual = told(event)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a spell's effect is told by the spell's name`() {
        // Given
        val event = effectOnHollis("spell:srd52:spell/bless", ADVANTAGE)
        val expected = "Hollis Brand is affected by Bless."

        // When
        val actual = told(event)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a spell cast with a higher slot is told by the spell's name alone`() {
        // Given
        val event = effectOnHollis("spell:srd52:spell/bless:2", ADVANTAGE)
        val expected = "Hollis Brand is affected by Bless."

        // When
        val actual = told(event)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a feature's effect is told by the feature's name`() {
        // Given
        val event = effectOnHollis("feature:srd52:feature/second-wind:0", ADVANTAGE)
        val expected = "Hollis Brand is affected by Second Wind."

        // When
        val actual = told(event)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a weapon's mastery is told by its own word`() {
        // Given
        val event = effectOnTheGoblin("mastery:vex", ActiveEffect.What.Changes(Modifier.Vexed))
        val expected = "Goblin Warrior 1 is affected by Vex."

        // When
        val actual = told(event)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an effect from nothing the content names is told as an effect`() {
        // Given
        val event = effectOnHollis("test:effect", ADVANTAGE)
        val expected = "Hollis Brand is affected by an effect."

        // When
        val actual = told(event)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an effect ending is told by where it came from`() {
        // Given
        val event = DndEvent.EffectEnded(ActorId.PLAYER, ActiveEffect.Source.of("spell:srd52:spell/bless"), ActorId.PLAYER)
        val expected = "Bless ends on Hollis Brand."

        // When
        val actual = told(event)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a command's halt ending is told as the goblin no longer halted`() {
        // Given
        val event = DndEvent.HaltEnded(ROADSIDE_GOBLIN_1, ActorId.PLAYER)
        val expected = "Goblin Warrior 1 is no longer halted."

        // When
        val actual = told(event)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a condition removed is told`() {
        // Given
        val event = DndEvent.ConditionRemoved(ROADSIDE_GOBLIN_1, Condition.Prone)
        val expected = "Goblin Warrior 1 is no longer prone."

        // When
        val actual = told(event)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `concentrating on a spell is told by its name`() {
        // Given
        val event = DndEvent.ConcentrationStarted(ActorId.PLAYER, ActiveEffect.Source.of("spell:srd52:spell/bless"))
        val expected = "Hollis Brand is concentrating on Bless."

        // When
        val actual = told(event)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `concentration ending is told`() {
        // Given
        val event = DndEvent.ConcentrationEnded(ActorId.PLAYER)
        val expected = "Hollis Brand stops concentrating."

        // When
        val actual = told(event)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a level of exhaustion gained is told in the singular`() {
        // Given
        val event = DndEvent.ExhaustionChanged(ActorId.PLAYER, 1)
        val expected = "Hollis Brand gains 1 level of Exhaustion."

        // When
        val actual = told(event)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `levels of exhaustion lost are told in the plural`() {
        // Given
        val event = DndEvent.ExhaustionChanged(ActorId.PLAYER, -2)
        val expected = "Hollis Brand loses 2 levels of Exhaustion."

        // When
        val actual = told(event)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `dying of exhaustion is told`() {
        // Given
        val event = DndEvent.ExhaustedToDeath(ActorId.PLAYER)
        val expected = "Hollis Brand dies of Exhaustion."

        // When
        val actual = told(event)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a creature returned to life is told as revived`() {
        // Given
        val event = DndEvent.Revived(ActorId.PLAYER, 1)
        val expected = "Hollis Brand is revived."

        // When
        val actual = told(event)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an ordeal changing is kept off the lines`() {
        // Given
        val event = DndEvent.OrdealChanged(ActorId.PLAYER, 3)

        // When
        val actual = told(event)

        // Then
        assertEquals(null, actual)
    }

    @Test
    fun `entangle's rough ground is told as taking hold round where it was aimed`() {
        // Given
        val event = effectOnHollis("spell:srd52:spell/entangle", ActiveEffect.What.Changes(Modifier.RoughGround(Square(12, 5), 20)))
        val expected = "Entangle takes hold in a 10-foot radius."

        // When
        val actual = told(event)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a goblin entangle holds is told as restrained`() {
        // Given
        val event = effectOnTheGoblin("spell:srd52:spell/entangle", ActiveEffect.What.Has(Condition.Restrained))
        val expected = "Goblin Warrior 1 is restrained."

        // When
        val actual = told(event)

        // Then
        assertEquals(expected, actual)
    }
}
