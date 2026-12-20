package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.ability.Ability
import com.yonatankarp.reroll.dnd.ability.abilityScores
import com.yonatankarp.reroll.dnd.action.KnownAction
import com.yonatankarp.reroll.dnd.character.ACOLYTE
import com.yonatankarp.reroll.dnd.character.WARLOCK
import com.yonatankarp.reroll.dnd.character.buildOf
import com.yonatankarp.reroll.dnd.character.built
import com.yonatankarp.reroll.dnd.character.level
import com.yonatankarp.reroll.dnd.character.spells
import com.yonatankarp.reroll.dnd.character.srdItem
import com.yonatankarp.reroll.dnd.damage.DamageType
import com.yonatankarp.reroll.dnd.dice.DiceExpression
import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.dnd.health.Wounds
import com.yonatankarp.reroll.dnd.spellcasting.ELDRITCH_BLAST
import com.yonatankarp.reroll.dnd.spellcasting.HEX
import com.yonatankarp.reroll.dnd.spellcasting.POISON_SPRAY
import com.yonatankarp.reroll.dnd.spellcasting.Spell
import com.yonatankarp.reroll.dnd.spellcasting.testSpellId
import com.yonatankarp.reroll.dnd.state.ActiveEffect
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.decision.Option
import com.yonatankarp.reroll.kernel.event.Occurrence
import kotlin.test.Test
import kotlin.test.assertEquals

// Moving the warlock's curse: the warlock companion on 5,5, its slot spent on Hex and concentrating on it, the goblin
// warrior it cursed on 5,4, another on 9,5 and a third far off on 25,25, out of Hex's 90 feet; the player far off on
// 20,20 (the warlock weighs the move alone with the first two goblins). Hex's curse moves only on a later turn than the
// one its goblin dropped on; Hunter's Mark may move on the same turn. A warlock under two fifths of its Hit Points weighs
// the move at half, as a spell it keeps with Concentration: among four goblins it drinks its potion first at 3 Hit Points
// of 10 and moves the curse first at 4. Once no creature still standing bears the curse, the warlock may move it with its Bonus Action to a foe in
// range, under the same Concentration, for a new hour at most, and picks again the ability it hinders.

private val UNHURT = TurnChoice.Use.Looks.Hurt(Wounds.Unhurt)

private fun theCurseOn(cursed: Actor, warlock: Actor = aWarlockHexing()): DndState = theCompanionAmong(
    warlock, cursed to Square(5, 4), aGoblin(GOBLIN_2) to Square(9, 5), aGoblin(GOBLIN_3) to Square(25, 25),
)

// The warlock and the two goblins alone, as the warlock weighs the move.
private fun theCurseOnOneOfTwo(cursed: Actor): DndState =
    anArena(aWarlockHexing() to Square(5, 5), cursed to Square(5, 4), aGoblin(GOBLIN_2) to Square(9, 5))

private fun aCursedGoblin(hp: Int = 10) = aGoblin(effects = listOf(hexedInRound(), hinderedInRound(Ability.Strength)), hp = hp)

private val MOVED_TO_THE_SECOND = TurnChoice.MoveMark(HEX.id, GOBLIN_2, UNHURT)

class MarkMoveTest {
    @Test
    fun `once the cursed goblin drops the curse may move to the goblin in range`() {
        // Given
        val expected = listOf("lasting:srd52:spell/hex|goblin-2")

        // When
        val actual = theCurseOn(aCursedGoblin(hp = 0)).offeredUnderHex("lasting:")

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `while the cursed goblin stands the curse stays`() {
        // Given
        val expected = emptyList<String>()

        // When
        val actual = theCurseOn(aCursedGoblin()).offeredUnderHex("lasting:")

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `with its bonus action spent the warlock can't move the curse`() {
        // Given
        val spent = aWarlockHexing(Actor.Budget(action = true, bonusAction = false, reaction = true))
        val expected = emptyList<String>()

        // When
        val actual = theCurseOn(aCursedGoblin(hp = 0), spent).offeredUnderHex("lasting:")

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a warlock no longer concentrating has no curse to move`() {
        // Given
        val lapsed = aHexingWarlock(Actor.Spent(mapOf(Actor.Resource.SpellSlot(1) to 1)))
        val expected = emptyList<String>()

        // When
        val actual = theCurseOn(aCursedGoblin(hp = 0), lapsed).offeredUnderHex("lasting:")

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `moved in the third round the curse lands on the second goblin for an hour from then`() {
        // Given
        val fight = theCurseOn(aCursedGoblin(hp = 0)).atTurnOf(ALLY, round = 3)
        val expected = listOf(
            Occurrence.Own(DndEvent.BudgetSpent(ALLY, Actor.Budget.Part.BonusAction)),
            Occurrence.Own(DndEvent.EffectAdded(GOBLIN_2, hexedInRound(3))),
        )

        // When
        val actual = fight.played(DndFrame.TakeAction(ALLY, MOVED_TO_THE_SECOND), rules = HEX_RULES).events

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `moving the curse asks again which ability it hinders`() {
        // Given
        val expected = ChooseHindrance(ALLY, HEXING, GOBLIN_2, Ability.entries)

        // When
        val actual = theCurseOn(aCursedGoblin(hp = 0)).played(DndFrame.TakeAction(ALLY, MOVED_TO_THE_SECOND), rules = HEX_RULES).asked

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `moving the curse weighs what it is worth on its new bearer, with no slot to pay`() {
        // Given
        val expected = 2.2849615384615385

        // When
        val actual = theCurseOnOneOfTwo(aCursedGoblin(hp = 0)).worthUnderHex(MOVED_TO_THE_SECOND)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the warlock moves its curse once its goblin drops`() {
        // Given
        val expected = Option.Id("lasting:srd52:spell/hex|goblin-2")

        // When
        val actual = theCompanionAmong(aWarlockHexing(), aCursedGoblin(hp = 0) to Square(5, 4), aGoblin(GOBLIN_2) to Square(9, 5)).answerUnderHex()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the ranger's mark cast with a use of favored enemy stays while its goblin stands`() {
        // Given
        val expected = emptyList<String>()

        // When
        val actual = theFavoredRangerAndItsFreelyMarkedGoblin().huntersMarksOffered().filter { it.startsWith("lasting:") }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the ranger's mark cast with a use of favored enemy may move once its goblin drops`() {
        // Given
        val dropped = theFavoredRangerBesideTheGoblins(
            aFavoredRanger(usesSpent("favored-enemy" to 1), MARKING_FREELY), aGoblin(effects = listOf(MARKED_FREELY), hp = 0),
        )
        val expected = listOf("lasting:srd52:spell/hunter-s-mark|goblin-2")

        // When
        val actual = dropped.huntersMarksOffered().filter { it.startsWith("lasting:") }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a warlock concentrating on another spell has no curse to move`() {
        // Given
        val elsewhere = aHexingWarlock(Actor.Spent(mapOf(Actor.Resource.SpellSlot(1) to 1)), ActiveEffect.Source.of("spell:srd52:spell/bless"))
        val expected = emptyList<String>()

        // When
        val actual = theCurseOn(aCursedGoblin(hp = 0), elsewhere).offeredUnderHex("lasting:")

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a mark that doesn't move stays on its dropped goblin`() {
        // Given
        val still = aHexingWarlock(Actor.Spent(mapOf(Actor.Resource.SpellSlot(1) to 1)), ActiveEffect.Source.ofSpell(STILL_CURSE.id))
            .copy(build = A_STILL_CURSING_WARLOCK)
        val stillCursed = aGoblin(effects = listOf(hexedInRound().copy(source = ActiveEffect.Source.ofSpell(STILL_CURSE.id))), hp = 0)
        val expected = emptyList<String>()

        // When
        val actual = theCurseOn(stillCursed, still).offeredUnderHex("lasting:")

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a warlock under two fifths of its hit points drinks its potion before moving its curse`() {
        // Given
        val shaky = aWarlockHexing().copy(hp = 3, inventory = Actor.Inventory(items("dagger", "light-crossbow", "studded-leather-armor", "potion-of-healing"), emptyList()))
        val expected = Option.Id("item:srd52:item/potion-of-healing|ally")

        // When
        val actual = amongFourGoblins(shaky).answerUnderHex()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a warlock at two fifths of its hit points moves its curse before drinking`() {
        // Given
        val steady = aWarlockHexing().copy(hp = 4, inventory = Actor.Inventory(items("dagger", "light-crossbow", "studded-leather-armor", "potion-of-healing"), emptyList()))
        val expected = Option.Id("lasting:srd52:spell/hex|goblin-2")

        // When
        val actual = amongFourGoblins(steady).answerUnderHex()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a curse whose goblin the warlock drops on its turn stays put until its next`() {
        // Given
        val fight = theCurseOn(aCursedGoblin(hp = 1)).played(
            DndFrame.AttackRoll(ALLY, KnownAction.Id.Wielded(srdItem("dagger")), GOBLIN), 15, 3, 4, rules = HEX_RULES,
        ).state
        val expected = emptyList<String>()

        // When
        val actual = fight.offeredUnderHex("lasting:")

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a mark whose goblin the ranger drops on its turn may move on the same turn`() {
        // Given
        val fight = theFavoredRangerBesideTheGoblins(
            aFavoredRanger(usesSpent("favored-enemy" to 1), MARKING_FREELY), aGoblin(effects = listOf(MARKED_FREELY), hp = 1),
        ).played(DndFrame.AttackRoll(ActorId.PLAYER, RAPIER, GOBLIN), 15, 5, 4, rules = FAVORED_RANGER_RULES).state
        val expected = listOf("lasting:srd52:spell/hunter-s-mark|goblin-2")

        // When
        val actual = fight.huntersMarksOffered().filter { it.startsWith("lasting:") }

        // Then
        assertEquals(expected, actual)
    }
}

/** A curse as Hex's that doesn't move. */
private val STILL_CURSE = Spell(
    testSpellId("still-curse"), Spell.Level.of(1), 90,
    Spell.Resolution.Automatic.Gives(
        Spell.Side.Foes, Spell.Targets.Creatures(1),
        Spell.Resolution.Automatic.Mark(DiceExpression.of("1d6"), DamageType.Necrotic, Ability.entries),
    ),
    Spell.CastingTime.BonusAction,
    concentration = 60,
)

/** The warlock knowing the curse that doesn't move instead of Hex. */
private val A_STILL_CURSING_WARLOCK = buildOf(
    abilityScores(8, 13, 15, 10, 12, 15), ACOLYTE, mapOf(Ability.Charisma to 2, Ability.Wisdom to 1),
    listOf(level(WARLOCK, spells(ELDRITCH_BLAST, POISON_SPRAY, STILL_CURSE))),
).built()

/** [warlock] on 5,5 beside its dropped cursed goblin on 5,4 and three more on 9,5, 9,6 and 9,7, the player far off. */
private fun amongFourGoblins(warlock: Actor): DndState = theCompanionAmong(
    warlock, aCursedGoblin(hp = 0) to Square(5, 4), aGoblin(GOBLIN_2) to Square(9, 5), aGoblin(GOBLIN_3) to Square(9, 6),
    aGoblin(ActorId("goblin-4")) to Square(9, 7),
)
