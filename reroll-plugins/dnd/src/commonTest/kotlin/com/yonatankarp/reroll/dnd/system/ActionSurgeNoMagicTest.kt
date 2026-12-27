package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.character.built
import com.yonatankarp.reroll.dnd.character.clericThenFighter
import com.yonatankarp.reroll.dnd.character.wizardThenFighter
import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.DndState
import kotlin.test.Test
import kotlin.test.assertEquals

// The one more action Action Surge gives is any action but the Magic action: no spell cast with an action, and no feature
// used as the Magic action, as Divine Spark is; an attack is still taken. A cleric of two levels that took two Fighter
// levels, on 5,5 at full Hit Points with its mace, a hurt fighter ally beside it on 6,5 and a goblin beside it on 5,4;
// or a wizard of one level that took two Fighter levels, carrying a Spell Scroll of Magic Missile beside two goblins.

private val A_CLERIC_FIGHTER = clericThenFighter().built()

private fun theClericFighter(budget: Actor.Budget = Actor.Budget.Whole): Actor =
    thePlayer(SRD_CLERIC).copy(build = A_CLERIC_FIGHTER, hp = A_CLERIC_FIGHTER.maxHp, budget = budget)

private val A_WIZARD_FIGHTER = wizardThenFighter().built()

private fun theWizardFighter(): Actor = thePlayer(SRD_WIZARD).copy(build = A_WIZARD_FIGHTER, hp = A_WIZARD_FIGHTER.maxHp)

private fun aFightWith(cleric: Actor): DndState =
    anArena(cleric to Square(5, 5), anAlly(hp = 3) to Square(6, 5), aGoblin() to Square(5, 4))

/**
 * The kinds of the options of the turn going on in [fight]: Healing Word (a Bonus Action spell), the spells cast with an
 * action, Divine Spark, Action Surge and weapon attacks.
 */
private fun offered(fight: DndState): Set<String> = checkNotNull(ARENA_RULES.nextDecision(fight)).options.mapNotNull {
    val id = it.id.value
    when {
        id.startsWith("spell:srd52:spell/healing-word|") -> "healing word"
        id.startsWith("spell:") -> "spell"
        id.startsWith("feature:srd52:feature/channel-divinity:") -> "divine spark"
        id.startsWith("feature:srd52:feature/action-surge:") -> "action surge"
        id.startsWith("weapon:") -> "weapon"
        else -> null
    }
}.toSet()

class ActionSurgeNoMagicTest {
    @Test
    fun `with its own action the cleric fighter may cast, spark or strike`() {
        // Given
        val expected = setOf("spell", "healing word", "divine spark", "weapon")

        // When
        val actual = offered(aFightWith(theClericFighter()))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `with its action spent it may surge`() {
        // Given
        val expected = setOf("healing word", "action surge")

        // When
        val actual = offered(aFightWith(theClericFighter(budget = ACTION_SPENT)))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `surged it may strike or cast its bonus action spell but neither cast with the action nor spark`() {
        // Given
        val fight = aFightWith(theClericFighter(budget = ACTION_SPENT))
        val surged = fight.after(fight.running(USING_ACTION_SURGE, rules = ARENA_RULES).events)
        val expected = setOf("weapon", "healing word")

        // When
        val actual = offered(surged)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `with its own action it may read a spell scroll`() {
        // Given
        val reader = carrying(theWizardFighter(), A_SCROLL)
        val expected = true

        // When
        val actual = facingTwoGoblins(reader).actionsOffered().any { it.startsWith("item:$A_SCROLL|") }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `with the action surge gave it may not read one`() {
        // Given
        val reader = carrying(theWizardFighter().copy(usedThisTurn = listOf(SURGED)), A_SCROLL)
        val expected = false

        // When
        val actual = facingTwoGoblins(reader).actionsOffered().any { it.startsWith("item:$A_SCROLL|") }

        // Then
        assertEquals(expected, actual)
    }
}
