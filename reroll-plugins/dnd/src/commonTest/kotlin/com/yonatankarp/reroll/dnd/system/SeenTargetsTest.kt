package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.action.KnownAction
import com.yonatankarp.reroll.dnd.condition.Condition
import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.dnd.spellcasting.BLESS
import com.yonatankarp.reroll.dnd.spellcasting.GUIDING_BOLT
import com.yonatankarp.reroll.dnd.spellcasting.HEALING_WORD
import com.yonatankarp.reroll.dnd.spellcasting.SACRED_FLAME
import com.yonatankarp.reroll.dnd.spellcasting.SLEEP
import com.yonatankarp.reroll.dnd.spellcasting.Spell
import com.yonatankarp.reroll.dnd.spellcasting.testSpellId
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.kernel.actor.ActorId
import kotlin.test.Test
import kotlin.test.assertEquals

// A spell aimed at "a creature you can see", as Sacred Flame and Healing Word are, is offered only at creatures its
// caster sees itself: not one Invisible to it (as one that hid is), not one in Darkness its own senses don't reach
// (whatever an ally's Darkvision sees), and none while it is Blinded. A spell that asks for no sight, and a spell attack,
// which rolls at an unseen target with Disadvantage, keep their targets. The cleric (no Darkvision) on 5,5.

private val PLAYER = ActorId.PLAYER

/** The cleric, with [conditions] on it, on 5,5 before the creatures [others], its turn. */
private fun theClericBefore(vararg others: Pair<Actor, Square>, conditions: List<Condition> = emptyList()): DndState =
    anArena(aCleric(1).copy(effects = conditions.map { given(it, by = GOBLIN) }) to Square(5, 5), *others)

/** Whom the cleric is offered [spell] at on its turn under [rulebook], cast without an attack roll at one creature. */
private fun DndState.castAt(spell: Spell, rulebook: Rulebook = ARENA_RULEBOOK): List<ActorId> =
    actors.getValue(PLAYER).turnChoices(this, checkNotNull(combat), rulebook).filterIsInstance<TurnChoice.Cast>()
        .filter { it.spell == spell.id && it.slot == null }.mapNotNull { (it.aim as? TurnChoice.Cast.Aim.At)?.target }

/** Whom the cleric is offered [spell], a spell attack, at on its turn. */
private fun DndState.spellAttacksAt(spell: Spell): List<ActorId> =
    actors.getValue(PLAYER).turnChoices(this, checkNotNull(combat), ARENA_RULEBOOK).filterIsInstance<TurnChoice.Use>()
        .filter { it.action == KnownAction.Id.Cast(spell.id) && it.slot == null }.map { it.target }

/** Sleep made up to catch only the foes its caster sees in its sphere, as a volley at those you can see in an area. */
private val SEEN_SLEEP = Spell(testSpellId("seen-sleep"), SLEEP.level, SLEEP.range, SLEEP.resolves, concentration = 1, seen = true)

/** Whom the cleric's [spell], a sphere, catches aimed at 5,2: 5,2, 6,2, 5,3 and 6,3. */
private fun DndState.caughtAt(spell: Spell): List<ActorId> =
    caughtBy(actors.getValue(PLAYER), spell, checkNotNull((spell.resolves as? Spell.Resolution.Save)?.area), Square(5, 2), ARENA_RULEBOOK)
        .map { it.id }

/** The wizard, with [conditions] on it, on 5,5 before a goblin of 3 Hit Points on 5,4, hidden if [hid], and one of 10 on 6,4. */
private fun theWizardBeforeTwoGoblins(hid: Boolean, conditions: List<Condition> = emptyList()): DndState = anArena(
    aWizard(1).copy(effects = conditions.map { given(it, by = GOBLIN) }) to Square(5, 5),
    aGoblin(hp = 3, effects = if (hid) hiding(GOBLIN) else emptyList()) to Square(5, 4), aGoblin(GOBLIN_2) to Square(6, 4),
)

class SeenTargetsTest {
    @Test
    fun `a goblin that hid is not offered to sacred flame in a fight with no fog`() {
        // Given
        val fight = theClericBefore(aGoblin(effects = hiding(GOBLIN)) to Square(5, 1), aGoblin(GOBLIN_2) to Square(9, 1))
        val expected = listOf(GOBLIN_2)

        // When
        val actual = fight.castAt(SACRED_FLAME)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a goblin that hid is still offered to a spell attack`() {
        // Given
        val fight = theClericBefore(aGoblin(effects = hiding(GOBLIN)) to Square(5, 1), aGoblin(GOBLIN_2) to Square(9, 1))
        val expected = listOf(GOBLIN, GOBLIN_2)

        // When
        val actual = fight.spellAttacksAt(GUIDING_BOLT)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `in fog a goblin in darkness that only an ally's darkvision sees is not offered to the cleric`() {
        // Given: the dragonborn on 1,4 in the light sees the goblin in the darkness on 1,5; another goblin on 4,1 in the light
        val fight = aFoggedFight(
            aCleric(1) to Square(2, 4), aCompanion(build = theDragonbornFighter().build) to Square(1, 4),
            aGoblin() to Square(1, 5), aGoblin(GOBLIN_2) to Square(4, 1), rows = THE_DARK_ROOM,
        )
        val expected = listOf(GOBLIN_2)

        // When
        val actual = fight.castAt(SACRED_FLAME)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a goblin in darkness is not offered to the cleric, whatever the goblin's own darkvision sees`() {
        // Given: the cleric in the light on 5,13, a goblin with Darkvision in the darkness on 5,16, another in the light on 9,13
        val fight = aDarkenedArena(
            aCleric(1) to Square(5, 13), aDarkvisionGoblin() to Square(5, 16), aDarkvisionGoblin(GOBLIN_2) to Square(9, 13),
        )
        val expected = listOf(GOBLIN_2)

        // When
        val actual = fight.castAt(SACRED_FLAME, SIGHT_RULEBOOK)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a blinded cleric is offered sacred flame at no one`() {
        // Given
        val fight = theClericBefore(aGoblin() to Square(5, 4), conditions = listOf(Condition.Blinded))
        val expected = emptyList<ActorId>()

        // When
        val actual = fight.castAt(SACRED_FLAME)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a blinded cleric is offered healing word at no one, itself and its ally included`() {
        // Given
        val fight = theClericBefore(anAlly() to Square(5, 6), aGoblin() to Square(5, 1), conditions = listOf(Condition.Blinded))
        val expected = emptyList<ActorId>()

        // When
        val actual = fight.castAt(HEALING_WORD)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an invisible ally is not offered to healing word, the cleric itself still is`() {
        // Given
        val invisible = anAlly().copy(effects = listOf(given(Condition.Invisible, by = ALLY)))
        val fight = theClericBefore(invisible to Square(5, 6), aGoblin() to Square(5, 1))
        val expected = listOf(PLAYER)

        // When
        val actual = fight.castAt(HEALING_WORD)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a blinded cleric may still bless, which asks for no sight`() {
        // Given
        val fight = theClericBefore(anAlly() to Square(5, 6), aGoblin() to Square(5, 1), conditions = listOf(Condition.Blinded))
        val expected = listOf(blessOffer())

        // When
        val actual = fight.castingOffered(BLESS_KEY)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a sphere of the foes its caster sees catches no goblin that hid`() {
        // Given
        val fight = theClericBefore(aGoblin(effects = hiding(GOBLIN)) to Square(6, 2), aGoblin(GOBLIN_2) to Square(5, 2))
        val expected = listOf(GOBLIN_2)

        // When
        val actual = fight.caughtAt(SEEN_SLEEP)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a sphere that asks for no sight still catches the goblin that hid`() {
        // Given
        val fight = theClericBefore(aGoblin(effects = hiding(GOBLIN)) to Square(6, 2), aGoblin(GOBLIN_2) to Square(5, 2))
        val expected = listOf(GOBLIN, GOBLIN_2)

        // When
        val actual = fight.caughtAt(SLEEP)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the rules aiming a sphere of the foes its caster sees weigh no goblin that hid`() {
        // Given
        val fight = theClericBefore(aGoblin(effects = hiding(GOBLIN)) to Square(5, 1), aGoblin(GOBLIN_2) to Square(9, 1))
        val sphere = checkNotNull((SEEN_SLEEP.resolves as? Spell.Resolution.Save)?.area)
        val expected = listOf(GOBLIN_2)

        // When
        val actual = fight.aimsFor(fight.actors.getValue(PLAYER), SEEN_SLEEP, sphere, ARENA_RULEBOOK).flatMap { it.caught }.map { it.id }.distinct()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `magic missile's darts sent at the weakest skip the goblin that hid`() {
        // Given
        val fight = theWizardBeforeTwoGoblins(hid = true)
        val expected = listOf(GOBLIN_2, GOBLIN_2, GOBLIN_2)

        // When
        val actual = fight.picksOf(fight.actors.getValue(PLAYER), MAGIC_MISSILE_ID, null, ARENA_RULEBOOK)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `magic missile's darts sent at the weakest go first to the same goblin when it has not hidden`() {
        // Given
        val fight = theWizardBeforeTwoGoblins(hid = false)
        val expected = GOBLIN

        // When
        val actual = fight.picksOf(fight.actors.getValue(PLAYER), MAGIC_MISSILE_ID, null, ARENA_RULEBOOK).first()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a blinded wizard's darts sent at the weakest choose no one`() {
        // Given
        val fight = theWizardBeforeTwoGoblins(hid = false, conditions = listOf(Condition.Blinded))
        val expected = emptyList<ActorId>()

        // When
        val actual = fight.picksOf(fight.actors.getValue(PLAYER), MAGIC_MISSILE_ID, null, ARENA_RULEBOOK)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a scroll of magic missile's darts skip the goblin that hid`() {
        // Given
        val fight = theWizardBeforeTwoGoblins(hid = true)
        val expected = listOf(GOBLIN_2, GOBLIN_2, GOBLIN_2)

        // When
        val actual = fight.scrollPicksOf(fight.actors.getValue(PLAYER), A_SCROLL, SCROLL_RULEBOOK)

        // Then
        assertEquals(expected, actual)
    }
}
