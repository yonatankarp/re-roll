package com.yonatankarp.reroll.dnd.view.roll

import com.yonatankarp.reroll.application.port.input.shown.Roll
import com.yonatankarp.reroll.dnd.ability.Ability
import com.yonatankarp.reroll.dnd.action.KnownAction
import com.yonatankarp.reroll.dnd.character.srdItem
import com.yonatankarp.reroll.dnd.check.Dc
import com.yonatankarp.reroll.dnd.dice.D20Face
import com.yonatankarp.reroll.dnd.spellcasting.spellId
import com.yonatankarp.reroll.dnd.state.AttackOutcome
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.dnd.state.DndEvent.DieRolled.What
import com.yonatankarp.reroll.dnd.state.DndEvent.RollReported.Against
import com.yonatankarp.reroll.dnd.system.ROADSIDE_GOBLIN_1
import com.yonatankarp.reroll.dnd.view.THE_ROADSIDE
import com.yonatankarp.reroll.dnd.view.THE_VIEW
import com.yonatankarp.reroll.kernel.actor.ActorId
import kotlin.test.Test
import kotlin.test.assertEquals

// What the DM says of a roll at the roadside, in one short sentence: a line of the pool written for how it came out,
// picked by the face the die came to rest on, an attack's naming the thing it was made with and whom it was made at,
// any other roll's who rolled and what, each by a short name, and never the number it had to reach.
class RollSaidTest {

    @Test
    fun `hollis's hit on 13 is told among the hits`() {
        // Given
        val expected = "The longsword strikes the warrior."

        // When
        val actual = shown(hollisAttacks(natural(13), 17, A_HIT))?.said

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the same hit on 12 is told in another line`() {
        // Given
        val expected = "The longsword finds the warrior."

        // When
        val actual = shown(hollisAttacks(natural(12), 16, A_HIT))?.said

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `hollis's critical hit is told as a perfect blow`() {
        // Given
        val expected = "A perfect blow. The longsword tears into the warrior."

        // When
        val actual = shown(hollisAttacks(D20Face.TWENTY, 24, A_CRITICAL_HIT))?.said

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `hollis's miss on 1 opens on the goblin turning it aside`() {
        // Given
        val expected = "The warrior turns the longsword aside."

        // When
        val actual = shown(hollisAttacks(D20Face.ONE, 5, AttackOutcome.Miss))?.said

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the goblin's blow landing on hollis is told as harm, by his first name`() {
        // Given
        val expected = "Hollis is struck by the scimitar."

        // When
        val actual = shown(theGoblinAttacks(natural(14), 18, A_HIT))?.said

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a check made is told by what was checked`() {
        // Given
        val expected = "Hollis's Check comes good."

        // When
        val actual = shown(DndEvent.RollReported(ActorId.PLAYER, natural(11), 14, Against.Check(Dc.of(12))))?.said

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a goblin's saving throw failed is told as missed`() {
        // Given
        val expected = "The warrior misses the Wisdom save."

        // When
        val actual = shown(theGoblinSaves(natural(12), 11))?.said

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a goblin's saving throw made is told as made`() {
        // Given
        val expected = "The warrior makes the Wisdom save."

        // When
        val actual = shown(theGoblinSaves(natural(12), 14))?.said

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a goblin's saving throw made on another face holds against the party`() {
        // Given
        val expected = "The warrior's Wisdom save holds against the party."

        // When
        val actual = shown(theGoblinSaves(natural(13), 15))?.said

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a death save made is told as coming good`() {
        // Given
        val expected = "Hollis's Death save comes good."

        // When
        val actual = shown(DndEvent.DeathSaveRolled(ActorId.PLAYER, natural(9), 11))?.said

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a hit die is told as rolled`() {
        // Given
        val expected = "Hollis rolls the Hit Die."

        // When
        val actual = shown(DndEvent.DieRolled(ActorId.PLAYER, What.HitDie, 10, 7, 2, 9))?.said

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `damage taken is told nothing of on the table`() {
        // Given
        val expected: String? = null

        // When
        val actual = shown(DndEvent.Damaged(ROADSIDE_GOBLIN_1, 4, critical = false, massive = false))?.said

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an attack is told by the thing it was made with`() {
        // Given
        val table = listOf(
            KnownAction.Id.Thrown(srdItem("dagger")) to "The dagger strikes the warrior.",
            KnownAction.Id.Cast(spellId("fire-bolt")) to "The fire bolt strikes the warrior.",
            KnownAction.Id.UnarmedStrike to "The fist strikes the warrior.",
            null to "The blow strikes the warrior.",
        )
        val expected = table.map { it.second }

        // When
        val actual = table.map { (with, _) -> shown(hollisAttacks(natural(13), 17, A_HIT, with))?.said }

        // Then
        assertEquals(expected, actual)
    }
}
