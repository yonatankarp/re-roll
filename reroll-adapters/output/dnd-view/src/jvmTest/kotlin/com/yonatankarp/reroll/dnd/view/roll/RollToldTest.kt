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

// How a roll at the roadside came out for the party, as the table's pill colours it, and what was added to the die that
// counted and the total it came to.

internal fun natural(value: Int) = requireNotNull(D20Face.parse(value))

internal fun shown(event: DndEvent): Roll? = THE_VIEW.roll(event, THE_ROADSIDE)

/** Hollis's longsword, in hand. */
internal val THE_LONGSWORD = KnownAction.Id.Wielded(srdItem("longsword"))

/** The goblin warrior's first printed action, its scimitar. */
internal val THE_SCIMITAR = KnownAction.Id.Printed(0)

internal fun hollisAttacks(natural: D20Face, total: Int, outcome: AttackOutcome, with: KnownAction.Id? = THE_LONGSWORD) =
    DndEvent.RollReported(ActorId.PLAYER, natural, total, Against.Attack(ROADSIDE_GOBLIN_1, 15, outcome, with))

internal fun theGoblinAttacks(natural: D20Face, total: Int, outcome: AttackOutcome) =
    DndEvent.RollReported(ROADSIDE_GOBLIN_1, natural, total, Against.Attack(ActorId.PLAYER, 16, outcome, THE_SCIMITAR))

internal fun theGoblinSaves(natural: D20Face, total: Int) =
    DndEvent.RollReported(ROADSIDE_GOBLIN_1, natural, total, Against.Save(Ability.Wisdom, Dc.of(13)))

internal val A_HIT = AttackOutcome.Hit(critical = false)
internal val A_CRITICAL_HIT = AttackOutcome.Hit(critical = true)

class RollToldTest {
    @Test
    fun `each roll is judged by how it came out for the party`() {
        // Given
        val table = listOf(
            hollisAttacks(natural(13), 17, A_HIT) to Roll.Verdict.Gained,
            hollisAttacks(D20Face.TWENTY, 24, A_CRITICAL_HIT) to Roll.Verdict.Perfect,
            hollisAttacks(natural(5), 9, AttackOutcome.Miss) to Roll.Verdict.Lost,
            theGoblinAttacks(natural(14), 18, A_HIT) to Roll.Verdict.Harm,
            theGoblinAttacks(D20Face.TWENTY, 24, A_CRITICAL_HIT) to Roll.Verdict.Harm,
            theGoblinAttacks(natural(3), 7, AttackOutcome.Miss) to Roll.Verdict.Lost,
            theGoblinSaves(natural(12), 14) to Roll.Verdict.Harm,
            theGoblinSaves(natural(12), 11) to Roll.Verdict.Lost,
            DndEvent.RollReported(ActorId.PLAYER, natural(11), 14, Against.Check(Dc.of(12))) to Roll.Verdict.Gained,
            DndEvent.RollReported(ActorId.PLAYER, natural(4), 7, Against.Check(Dc.of(12))) to Roll.Verdict.Lost,
            DndEvent.DieRolled(ActorId.PLAYER, What.HitDie, 10, 7, 2, 9) to Roll.Verdict.Told,
        )
        val expected = table.map { it.second }

        // When
        val actual = table.map { (event, _) -> shown(event)?.verdict }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `hollis's critical hit tells its total`() {
        // Given
        val expected = 25

        // When
        val actual = shown(hollisAttacks(D20Face.TWENTY, 25, A_CRITICAL_HIT))?.total

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a saving throw with a penalty tells what was taken away`() {
        // Given
        val expected = -1

        // When
        val actual = shown(theGoblinSaves(natural(12), 11))?.bonus

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a death save tells what was added to the die that counted`() {
        // Given
        val expected = 2

        // When
        val actual = shown(DndEvent.DeathSaveRolled(ActorId.PLAYER, natural(9), 11))?.bonus

        // Then
        assertEquals(expected, actual)
    }
}
