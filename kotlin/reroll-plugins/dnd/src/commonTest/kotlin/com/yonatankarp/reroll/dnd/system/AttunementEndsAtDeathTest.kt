package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.ability.Ability
import com.yonatankarp.reroll.dnd.dice.face
import com.yonatankarp.reroll.dnd.state.ALLY
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.kernel.actor.ActorId
import kotlin.test.Test
import kotlin.test.assertEquals

private val PLAYER = ActorId.PLAYER
private val RING = SrdItems.ringOfProtection

/** The wizard dying at 0 Hit Points with [failures] failed Death Saving Throws, attuned to the Ring of Protection it carries. */
private fun theDyingWizardAttuned(failures: Int = 2): DndState = aRunAs(SRD_WIZARD).withFound(listOf(RING))
    .withPlayer { it.copy(hp = 0, deathSaves = Actor.DeathSaves(0, failures), attuned = listOf(RING)) }

/** The player's Armor Class and saving throw bonuses, as the sheet shows them. */
private fun DndState.shown(): Pair<Int, List<Int>> =
    player.armorClass(SRD_RULEBOOK) to Ability.entries.map { player.saveBonus(it, SRD_RULEBOOK) }

// Attunement ends if you die (SRD "Ending Attunement"), whichever way death comes, and nothing that brings the dead back
// restores it: they attune again.
class AttunementEndsAtDeathTest {
    @Test
    fun `a hero dying of a third failed death save is attuned to nothing and loses the ring's bonus to armor class and saves`() {
        // Given
        val dying = theDyingWizardAttuned()
        val expected = emptyList<Any>() to dying.shown().let { (ac, saves) -> (ac - 1) to saves.map { it - 1 } }

        // When
        val dead = dying.afterAll(DndEvent.DeathSaveRolled(PLAYER, face(5), 5))
        val actual = dead.player.attuned to dead.shown()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a hero killed outright by massive damage is attuned to nothing`() {
        // Given
        val down = theDyingWizardAttuned(failures = 0)
        val hit = DndEvent.Damaged(PLAYER, 99, critical = false, massive = true, deathSaves = down.player.deathSavesHurt(99, false, true))

        // When
        val actual = down.afterAll(hit).player.let { it.isDead to it.attuned }

        // Then
        assertEquals(true to emptyList(), actual)
    }

    @Test
    fun `a dying hero at two failures killed by a hit is attuned to nothing`() {
        // Given
        val dying = theDyingWizardAttuned()
        val hit = DndEvent.Damaged(PLAYER, 3, critical = false, massive = false, deathSaves = dying.player.deathSavesHurt(3, false, false))

        // When
        val actual = dying.afterAll(hit).player.let { it.isDead to it.attuned }

        // Then
        assertEquals(true to emptyList(), actual)
    }

    @Test
    fun `a hero exhausted to death is attuned to nothing`() {
        // Given
        val run = aRunAs(SRD_WIZARD).withFound(listOf(RING)).withPlayer { it.copy(attuned = listOf(RING)) }

        // When
        val actual = run.afterAll(DndEvent.ExhaustedToDeath(PLAYER)).player.attuned

        // Then
        assertEquals(emptyList(), actual)
    }

    @Test
    fun `a dying hero who fails a death save but not the third stays attuned and keeps the ring's bonus`() {
        // Given
        val dying = theDyingWizardAttuned(failures = 1)
        val expected = listOf(RING) to dying.shown()

        // When
        val worse = dying.afterAll(DndEvent.DeathSaveRolled(PLAYER, face(5), 5))
        val actual = worse.player.attuned to worse.shown()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a hero who died attuned and is revived is attuned to nothing until it attunes again`() {
        // Given
        val dead = theDyingWizardAttuned().afterAll(DndEvent.DeathSaveRolled(PLAYER, face(5), 5))

        // When
        val actual = dead.afterAll(DndEvent.Revived(PLAYER, 1)).player.let { it.isDead to it.attuned }

        // Then
        assertEquals(false to emptyList(), actual)
    }

    @Test
    fun `a companion dying of a third failed death save is attuned to nothing, the hero beside it still attuned`() {
        // Given
        val companion = anAlly(hp = 0, failures = 2).copy(attuned = listOf(RING))
        val run = aRunAs(SRD_WIZARD).withPlayer { it.copy(attuned = listOf(RING)) }
        val both = DndState(run.actors.values + companion, run.gold, run.difficulty)

        // When
        val after = both.afterAll(DndEvent.DeathSaveRolled(ALLY, face(5), 5))
        val actual = after.actors.getValue(ALLY).attuned to after.player.attuned

        // Then
        assertEquals(emptyList<Any>() to listOf(RING), actual)
    }

    @Test
    fun `a hero attuned to two items dying of a third failed death save is attuned to neither and loses the ring's bonus`() {
        // Given
        val dying = theDyingWizardAttuned().withPlayer { it.copy(attuned = listOf(SrdItems.scrollOfMagicMissile, RING)) }
        val expected = emptyList<Any>() to dying.shown().let { (ac, saves) -> (ac - 1) to saves.map { it - 1 } }

        // When
        val dead = dying.afterAll(DndEvent.DeathSaveRolled(PLAYER, face(5), 5))
        val actual = dead.player.attuned to dead.shown()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a hero whose sixth level of exhaustion kills it before it falls is attuned to nothing at once`() {
        // Given
        val run = aRunAs(SRD_WIZARD).withFound(listOf(RING)).withPlayer { it.copy(attuned = listOf(RING)) }

        // When
        val actual = run.afterAll(DndEvent.ExhaustionChanged(PLAYER, 6)).player.let { it.isDead to it.attuned }

        // Then
        assertEquals(true to emptyList(), actual)
    }
}
