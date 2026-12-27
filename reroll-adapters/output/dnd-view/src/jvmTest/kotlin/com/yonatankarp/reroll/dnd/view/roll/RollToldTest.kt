package com.yonatankarp.reroll.dnd.view.roll

import com.yonatankarp.reroll.application.port.input.shown.Roll
import com.yonatankarp.reroll.dnd.ability.Ability
import com.yonatankarp.reroll.dnd.check.Dc
import com.yonatankarp.reroll.dnd.dice.D20Face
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

// What the table's pill tells of a roll at the roadside: what was added to the die that counted and the total, how the
// roll came out for the party, and one sentence in the DM's voice, picked by the face the die came to rest on, naming
// who rolled, with what and at whom, and never the number it had to reach.

private fun face(value: Int) = requireNotNull(D20Face.parse(value))

private fun shown(event: DndEvent): Roll? = THE_VIEW.roll(event, THE_ROADSIDE)

private fun hollisAttacks(natural: D20Face, total: Int, outcome: AttackOutcome) =
    DndEvent.RollReported(ActorId.PLAYER, natural, total, Against.Attack(ROADSIDE_GOBLIN_1, 15, outcome))

private fun theGoblinAttacks(natural: D20Face, total: Int, outcome: AttackOutcome) =
    DndEvent.RollReported(ROADSIDE_GOBLIN_1, natural, total, Against.Attack(ActorId.PLAYER, 16, outcome))

class RollToldTest {
    @Test
    fun `each roll is judged by how it came out for the party`() {
        // Given
        val table = listOf(
            hollisAttacks(face(13), 17, AttackOutcome.Hit(critical = false)) to Roll.Verdict.Gained,
            hollisAttacks(D20Face.TWENTY, 24, AttackOutcome.Hit(critical = true)) to Roll.Verdict.Perfect,
            hollisAttacks(face(5), 9, AttackOutcome.Miss) to Roll.Verdict.Lost,
            theGoblinAttacks(face(14), 18, AttackOutcome.Hit(critical = false)) to Roll.Verdict.Harm,
            theGoblinAttacks(D20Face.TWENTY, 24, AttackOutcome.Hit(critical = true)) to Roll.Verdict.Harm,
            theGoblinAttacks(face(3), 7, AttackOutcome.Miss) to Roll.Verdict.Lost,
            DndEvent.RollReported(ActorId.PLAYER, face(11), 14, Against.Check(Dc.of(12))) to Roll.Verdict.Gained,
            DndEvent.RollReported(ActorId.PLAYER, face(4), 7, Against.Check(Dc.of(12))) to Roll.Verdict.Lost,
            DndEvent.DieRolled(ActorId.PLAYER, What.HitDie, 10, 7, 2, 9) to Roll.Verdict.Told,
        )
        val expected = table.map { it.second }

        // When
        val actual = table.map { (event, _) -> shown(event)?.verdict }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `hollis's hit on 13 is told among the hits`() {
        // Given
        val expected = "Hollis Brand's Attack strikes Goblin Warrior 1."

        // When
        val actual = shown(hollisAttacks(face(13), 17, AttackOutcome.Hit(critical = false)))?.said

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the same hit on 12 is told in another line`() {
        // Given
        val expected = "Hollis Brand's Attack finds Goblin Warrior 1."

        // When
        val actual = shown(hollisAttacks(face(12), 16, AttackOutcome.Hit(critical = false)))?.said

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `hollis's critical hit is told as a perfect blow`() {
        // Given
        val expected = "A perfect blow. Hollis Brand's Attack tears into Goblin Warrior 1."

        // When
        val actual = shown(hollisAttacks(D20Face.TWENTY, 24, AttackOutcome.Hit(critical = true)))?.said

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `hollis's miss on 1 is told as the goblin turning it aside`() {
        // Given
        val expected = "Goblin Warrior 1 turns Hollis Brand's Attack aside."

        // When
        val actual = shown(hollisAttacks(D20Face.ONE, 5, AttackOutcome.Miss))?.said

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the goblin's blow landing on hollis is told as harm`() {
        // Given
        val expected = "Hollis Brand is struck by Goblin Warrior 1's Attack."

        // When
        val actual = shown(theGoblinAttacks(face(14), 18, AttackOutcome.Hit(critical = false)))?.said

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a check made is told by what was checked`() {
        // Given
        val expected = "Hollis Brand's Check comes good."

        // When
        val actual = shown(DndEvent.RollReported(ActorId.PLAYER, face(11), 14, Against.Check(Dc.of(12))))?.said

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a saving throw failed is told as missed`() {
        // Given
        val expected = "Goblin Warrior 1 misses the Wisdom save."

        // When
        val actual = shown(DndEvent.RollReported(ROADSIDE_GOBLIN_1, face(12), 11, Against.Save(Ability.Wisdom, Dc.of(13))))?.said

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a death save made is told as coming good`() {
        // Given
        val expected = "Hollis Brand's Death save comes good."

        // When
        val actual = shown(DndEvent.DeathSaveRolled(ActorId.PLAYER, face(9), 11))?.said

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
    fun `hollis's critical hit tells its total`() {
        // Given
        val expected = 25

        // When
        val actual = shown(hollisAttacks(D20Face.TWENTY, 25, AttackOutcome.Hit(critical = true)))?.total

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a saving throw with a penalty tells what was taken away`() {
        // Given
        val expected = -1

        // When
        val actual = shown(DndEvent.RollReported(ROADSIDE_GOBLIN_1, face(12), 11, Against.Save(Ability.Wisdom, Dc.of(13))))?.bonus

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a death save tells what was added to the die that counted`() {
        // Given
        val expected = 2

        // When
        val actual = shown(DndEvent.DeathSaveRolled(ActorId.PLAYER, face(9), 11))?.bonus

        // Then
        assertEquals(expected, actual)
    }
}
