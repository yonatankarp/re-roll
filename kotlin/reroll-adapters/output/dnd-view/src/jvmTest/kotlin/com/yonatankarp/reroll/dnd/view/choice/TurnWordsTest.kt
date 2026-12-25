package com.yonatankarp.reroll.dnd.view.choice

import com.yonatankarp.reroll.dnd.ability.Skill
import com.yonatankarp.reroll.dnd.action.KnownAction
import com.yonatankarp.reroll.dnd.character.srdItem
import com.yonatankarp.reroll.dnd.check.Dc
import com.yonatankarp.reroll.dnd.feature.Feature
import com.yonatankarp.reroll.dnd.health.Wounds
import com.yonatankarp.reroll.dnd.spellcasting.Spell
import com.yonatankarp.reroll.dnd.spellcasting.spellId
import com.yonatankarp.reroll.dnd.state.ActiveEffect
import com.yonatankarp.reroll.dnd.system.ROADSIDE_FIGHT
import com.yonatankarp.reroll.dnd.system.ROADSIDE_GOBLIN_1
import com.yonatankarp.reroll.dnd.system.SRD_CLERIC
import com.yonatankarp.reroll.dnd.grid.ground.Glow
import com.yonatankarp.reroll.dnd.system.TurnChoice
import com.yonatankarp.reroll.dnd.system.aRunAs
import com.yonatankarp.reroll.dnd.system.fighting
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.content.ContentId
import kotlin.test.Test
import kotlin.test.assertEquals

// The words for each thing the player can do with a turn at the roadside, naming the goblins, the gear and the
// spells: Hollis Brand's turn, and Dara Wynn's for her spells.

private val LONGSWORD = srdItem("longsword")
private val UNHURT = TurnChoice.Use.Looks.Hurt(Wounds.Unhurt)
private val SECOND_WIND = Feature.Id(requireNotNull(ContentId.parse("srd52:feature/second-wind")))
private val GUIDING_BOLT = spellId("guiding-bolt")
private val CURE_WOUNDS = spellId("cure-wounds")
private val BLESS = spellId("bless")

/** Dara Wynn, the cleric pregen, at the start of the roadside fight. */
private val DARA_AT_THE_ROADSIDE = aRunAs(SRD_CLERIC).fighting(ROADSIDE_FIGHT, "start-0")

class TurnWordsTest {
    @Test
    fun `extending what a feature left names the feature`() {
        // Given
        val choice = TurnChoice.Extend(ActorId.PLAYER, SECOND_WIND, 0, "Second Wind")
        val expected = "Extend Second Wind"

        // When
        val actual = wordsFor(choice)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `standing up says the movement it costs`() {
        // Given
        val choice = TurnChoice.StandUp(15)
        val expected = "Stand up (15 ft of movement)"

        // When
        val actual = wordsFor(choice)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a dash taken with the bonus action says so`() {
        // Given
        val choice = TurnChoice.Dash(30, TurnChoice.Spending.BonusAction)
        val expected = "Dash as a Bonus Action (30 ft more this turn)"

        // When
        val actual = wordsFor(choice)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `hiding names its check`() {
        // Given
        val choice = TurnChoice.Hide(TurnChoice.Spending.Action)
        val expected = "Hide (Stealth, DC 15)"

        // When
        val actual = wordsFor(choice)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `searching names its check`() {
        // Given
        val choice = TurnChoice.Search
        val expected = "Search for hidden foes (Perception)"

        // When
        val actual = wordsFor(choice)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `lighting a light names what it lights, and putting it out names nothing`() {
        // Given
        val choices = listOf(TurnChoice.LightUp(srdItem("lamp"), "Lamp", Glow.Shining(15, 30)), TurnChoice.Douse)
        val expected = listOf("Light your Lamp (Bonus Action)", "Put out your light (Utilize)")

        // When
        val actual = choices.map(::wordsFor)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a death saving throw is offered in words`() {
        // Given
        val choice = TurnChoice.DeathSave
        val expected = "Roll a death saving throw"

        // When
        val actual = wordsFor(choice)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `helping an attack names the foe`() {
        // Given
        val choice = TurnChoice.HelpAttack(ROADSIDE_GOBLIN_1)
        val expected = "Help an ally attack Goblin Warrior 1"

        // When
        val actual = wordsFor(choice)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `helping a check names the ally`() {
        // Given
        val choice = TurnChoice.HelpCheck(ActorId.PLAYER)
        val expected = "Help Hollis Brand with a check"

        // When
        val actual = wordsFor(choice)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `breaking free names the ability, the skill and the dc`() {
        // Given
        val choice = TurnChoice.BreakFree(ROADSIDE_GOBLIN_1, ActiveEffect.Source.of("spell:srd52:spell/entangle"), Skill.Athletics, Dc.of(13))
        val expected = "Break free (Strength (Athletics), DC 13)"

        // When
        val actual = wordsFor(choice)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `shaking an ally out of it names the ally`() {
        // Given
        val choice = TurnChoice.Shake(ActorId.PLAYER)
        val expected = "Shake Hollis Brand out of it"

        // When
        val actual = wordsFor(choice)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `stabilizing names the dying ally and the check`() {
        // Given
        val choice = TurnChoice.Stabilise(ActorId.PLAYER)
        val expected = "Stabilize Hollis Brand (Medicine, DC 10)"

        // When
        val actual = wordsFor(choice)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `picking up names the weapon lying there`() {
        // Given
        val choice = TurnChoice.PickUp(0, LONGSWORD)
        val expected = "Pick up Longsword"

        // When
        val actual = wordsFor(choice)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a grapple names the foe and the dc`() {
        // Given
        val choice = TurnChoice.Grapple(ROADSIDE_GOBLIN_1, Dc.of(13))
        val expected = "Grapple Goblin Warrior 1 (DC 13)"

        // When
        val actual = wordsFor(choice)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a shove to knock prone names the foe`() {
        // Given
        val choice = TurnChoice.Shove(ROADSIDE_GOBLIN_1, TurnChoice.Shove.How.Prone, Dc.of(13))
        val expected = "Shove Goblin Warrior 1 prone (DC 13)"

        // When
        val actual = wordsFor(choice)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a shove away names how far`() {
        // Given
        val choice = TurnChoice.Shove(ROADSIDE_GOBLIN_1, TurnChoice.Shove.How.Away, Dc.of(13))
        val expected = "Shove Goblin Warrior 1 5 ft away (DC 13)"

        // When
        val actual = wordsFor(choice)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `escaping a grappler still here names it`() {
        // Given
        val choice = TurnChoice.Escape(ROADSIDE_GOBLIN_1, ActiveEffect.Source.of("tactic:grapple"), Dc.of(12), present = true)
        val expected = "Escape Goblin Warrior 1's grapple (Athletics or Acrobatics, DC 12)"

        // When
        val actual = wordsFor(choice)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `escaping a grappler gone says the grapple`() {
        // Given
        val choice = TurnChoice.Escape(ROADSIDE_GOBLIN_1, ActiveEffect.Source.of("tactic:grapple"), Dc.of(12), present = false)
        val expected = "Escape the grapple (Athletics or Acrobatics, DC 12)"

        // When
        val actual = wordsFor(choice)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an off hand attack with nick says so`() {
        // Given
        val choice = TurnChoice.OffHand(KnownAction.Id.Wielded(LONGSWORD), ROADSIDE_GOBLIN_1, UNHURT, nick = true)
        val expected = "Off-hand Longsword: Goblin Warrior 1 (unhurt), with Nick"

        // When
        val actual = wordsFor(choice)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `fleeing past no foe says nothing more`() {
        // Given
        val choice = TurnChoice.Flee(0)
        val expected = "Flee the fight"

        // When
        val actual = wordsFor(choice)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `fleeing past one foe says one opportunity attack`() {
        // Given
        val choice = TurnChoice.Flee(1)
        val expected = "Flee the fight (1 opportunity attack)"

        // When
        val actual = wordsFor(choice)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `fleeing past two foes counts the opportunity attacks`() {
        // Given
        val choice = TurnChoice.Flee(2)
        val expected = "Flee the fight (2 opportunity attacks)"

        // When
        val actual = wordsFor(choice)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `drinking names the potion`() {
        // Given
        val choice = TurnChoice.Drink(ActorId.PLAYER, srdItem("potion-of-healing"), "Potion of Healing")
        val expected = "Drink Potion of Healing"

        // When
        val actual = wordsFor(choice)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a feature used on itself is named alone`() {
        // Given
        val choice = TurnChoice.UseFeature(ActorId.PLAYER, SECOND_WIND, 0, "Second Wind")
        val expected = "Second Wind"

        // When
        val actual = wordsFor(choice)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a feature used on a foe names it and how it looks`() {
        // Given
        val choice = TurnChoice.UseFeature(ActorId.PLAYER, SECOND_WIND, 0, "Second Wind", TurnChoice.UseFeature.Aim.At(ROADSIDE_GOBLIN_1, UNHURT))
        val expected = "Second Wind: Goblin Warrior 1 (unhurt)"

        // When
        val actual = wordsFor(choice)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a feature used on several says how many`() {
        // Given
        val choice = TurnChoice.UseFeature(ActorId.PLAYER, SECOND_WIND, 0, "Second Wind", TurnChoice.UseFeature.Aim.Choose(2))
        val expected = "Second Wind: choose up to 2 targets"

        // When
        val actual = wordsFor(choice)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a throw names the weapon thrown`() {
        // Given
        val choice = TurnChoice.Use(KnownAction.Id.Thrown(LONGSWORD), ROADSIDE_GOBLIN_1, UNHURT)
        val expected = "Throw Longsword: Goblin Warrior 1 (unhurt)"

        // When
        val actual = wordsFor(choice)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an unarmed strike is named so`() {
        // Given
        val choice = TurnChoice.Use(KnownAction.Id.UnarmedStrike, ROADSIDE_GOBLIN_1, UNHURT)
        val expected = "Unarmed Strike: Goblin Warrior 1 (unhurt)"

        // When
        val actual = wordsFor(choice)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a spell attack with a higher slot names the slot`() {
        // Given
        val choice = TurnChoice.Use(KnownAction.Id.Cast(GUIDING_BOLT), ROADSIDE_GOBLIN_1, UNHURT, Spell.Level.of(2))
        val expected = "Guiding Bolt: Goblin Warrior 1 (unhurt) (level 2 slot)"

        // When
        val actual = wordsFor(choice, DARA_AT_THE_ROADSIDE)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a spell on the hero names her hit points`() {
        // Given
        val choice = TurnChoice.Cast(CURE_WOUNDS, TurnChoice.Cast.Aim.At(ActorId.PLAYER, TurnChoice.Use.Looks.HitPoints(10)))
        val expected = "Cure Wounds: Dara Wynn (10 HP)"

        // When
        val actual = wordsFor(choice, DARA_AT_THE_ROADSIDE)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a spell with a higher slot names the slot`() {
        // Given
        val choice = TurnChoice.Cast(BLESS, TurnChoice.Cast.Aim.Choose(Spell.Targets.Creatures(3)), Spell.Level.of(2))
        val expected = "Bless: choose up to 3 targets (level 2 slot)"

        // When
        val actual = wordsFor(choice, DARA_AT_THE_ROADSIDE)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a spell cast without a slot says it is free`() {
        // Given
        val choice = TurnChoice.Cast(CURE_WOUNDS, TurnChoice.Cast.Aim.At(ActorId.PLAYER, TurnChoice.Use.Looks.HitPoints(10)), free = true)
        val expected = "Cure Wounds (free): Dara Wynn (10 HP)"

        // When
        val actual = wordsFor(choice, DARA_AT_THE_ROADSIDE)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `moving a mark names its spell and the creature it moves to`() {
        // Given
        val choice = TurnChoice.MoveMark(BLESS, ROADSIDE_GOBLIN_1, TurnChoice.Use.Looks.Hurt(Wounds.Unhurt))
        val expected = "Bless: Goblin Warrior 1 (unhurt)"

        // When
        val actual = wordsFor(choice, DARA_AT_THE_ROADSIDE)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `darts at the weakest say so`() {
        // Given
        val choice = TurnChoice.Cast(BLESS, TurnChoice.Cast.Aim.LowestHitPoints)
        val expected = "Bless: lowest HP first"

        // When
        val actual = wordsFor(choice, DARA_AT_THE_ROADSIDE)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a spell with an area is aimed next`() {
        // Given
        val choice = TurnChoice.Cast(BLESS, TurnChoice.Cast.Aim.Area)
        val expected = "Bless: aim it"

        // When
        val actual = wordsFor(choice, DARA_AT_THE_ROADSIDE)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `darts chosen one by one say how many`() {
        // Given
        val choice = TurnChoice.Cast(BLESS, TurnChoice.Cast.Aim.Choose(Spell.Targets.Darts(3)))
        val expected = "Bless: choose where 3 go"

        // When
        val actual = wordsFor(choice, DARA_AT_THE_ROADSIDE)

        // Then
        assertEquals(expected, actual)
    }
}
