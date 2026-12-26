package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.ability.Ability
import com.yonatankarp.reroll.dnd.check.Dc
import com.yonatankarp.reroll.dnd.dice.D20Face
import com.yonatankarp.reroll.dnd.dice.ScriptedDice
import com.yonatankarp.reroll.dnd.disease.Disease
import com.yonatankarp.reroll.dnd.rest.Rest
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.event.NarrativeEvent
import com.yonatankarp.reroll.kernel.event.Occurrence
import kotlin.test.Test
import kotlin.test.assertEquals

// After a Long Rest, on the fighter (its Constitution save +4): a disease whose symptoms have not set in comes a rest
// nearer to them, and one whose symptoms have is fought with its save.

private val PLAYER = ActorId.PLAYER

private fun conSave(natural: Int, total: Int, dc: Int) = Occurrence.Own(
    DndEvent.RollReported(PLAYER, D20Face.of(natural), total, DndEvent.RollReported.Against.Save(Ability.Constitution, Dc.of(dc))),
)

private fun changed(disease: Disease, onset: Int = 0, saved: Int = 0, failed: Int = 0, streak: Int = 0) =
    Occurrence.Own(DndEvent.DiseaseChanged(PLAYER, infected(disease, onset, saved, failed, streak)))

private fun cured(disease: Disease) = Occurrence.Own(DndEvent.DiseaseCured(PLAYER, disease.id))

private fun tired(levels: Int) = Occurrence.Own(DndEvent.ExhaustionChanged(PLAYER, levels))

private fun DndState.fought(vararg faces: Int): Pair<List<Occurrence<DndEvent>>, List<Int>> {
    val dice = ScriptedDice(faces.toList())
    return diseasesAfterLongRest(PLAYER, true, RULEBOOK_WITH_DISEASES, dice) to dice.left
}

class DiseaseFightTest {
    @Test
    fun `symptoms a rest away set in, and two rests away come one nearer, with nothing rolled`() {
        // Given
        val sick = aSickFighter(0, infected(FILTH_FEVER, onset = 1), infected(BONE_ACHE, onset = 2))
        val expected = listOf(changed(FILTH_FEVER), tired(1), changed(BONE_ACHE, onset = 1)) to emptyList<Int>()

        // When
        val actual = sick.fought()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `symptoms two rests away do not set in after the first`() {
        // Given
        val sick = aSickFighter(0, infected(FILTH_FEVER, onset = 2))
        val expected = listOf(changed(FILTH_FEVER, onset = 1))

        // When
        val actual = sick.fought().first

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a success that takes the last level of Exhaustion away cures one that ends at none`() {
        // Given
        val sick = aSickFighter(1, infected(FILTH_FEVER))
        val expected = listOf(conSave(9, 11, 11), tired(-1), cured(FILTH_FEVER))

        // When
        val actual = sick.fought(9).first

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a failure tires the more, made with the Exhaustion's penalty, and a success with Exhaustion left only lessens it`() {
        // Given
        val failing = aSickFighter(1, infected(FILTH_FEVER))
        val lessening = aSickFighter(2, infected(FILTH_FEVER))
        val expected = listOf(
            listOf(conSave(5, 7, 11), tired(1), changed(FILTH_FEVER, failed = 1)),
            listOf(conSave(15, 15, 11), tired(-1), changed(FILTH_FEVER, saved = 1, streak = 1)),
        )

        // When
        val actual = listOf(failing.fought(5).first, lessening.fought(15).first)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `one no save fights stays as it is`() {
        // Given
        val sick = aSickFighter(0, infected(EYE_ROT))
        val expected = listOf(changed(EYE_ROT)) to emptyList<Int>()

        // When
        val actual = sick.fought()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the third success cures one counting successes, and a failure counts without curing`() {
        // Given
        val sick = aSickFighter(1, infected(GIGGLES, saved = 2, failed = 1))
        val expected = listOf(
            listOf(conSave(15, 17, 13), cured(GIGGLES)),
            listOf(conSave(2, 4, 13), changed(GIGGLES, saved = 2, failed = 2)),
        )

        // When
        val actual = listOf(sick.fought(15).first, sick.fought(2).first)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `one counting successes in a row is cured by the third, and a failure starts the row again`() {
        // Given
        val onARow = aSickFighter(0, infected(MUD_POX, saved = 2, streak = 2))
        val afterAFailure = aSickFighter(0, infected(MUD_POX, saved = 3, failed = 1))
        val expected = listOf(
            listOf(conSave(12, 16, 12), cured(MUD_POX)),
            listOf(conSave(3, 7, 12), tired(1), changed(MUD_POX, saved = 2, failed = 1)),
            listOf(conSave(12, 16, 12), changed(MUD_POX, saved = 4, failed = 1, streak = 1)),
        )

        // When
        val actual = listOf(onARow.fought(12).first, onARow.fought(3).first, afterAFailure.fought(12).first)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `each disease is fought in the order caught, the second with the Exhaustion the first left`() {
        // Given
        val sick = aSickFighter(1, infected(MUD_POX), infected(GIGGLES))
        val expected = listOf(
            conSave(3, 5, 12), tired(1), changed(MUD_POX, failed = 1), conSave(15, 15, 13), changed(GIGGLES, saved = 1, streak = 1),
        )

        // When
        val actual = sick.fought(3, 15).first

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a failure at the fifth level of Exhaustion kills, and a dead creature fights no more`() {
        // Given
        val sick = aSickFighter(5, infected(FILTH_FEVER), infected(GIGGLES))
        val expected = listOf(
            conSave(1, -5, 11), tired(1), Occurrence.Own(DndEvent.ExhaustedToDeath(PLAYER)),
            Occurrence.Told(NarrativeEvent.ActorDefeated(PLAYER)), changed(FILTH_FEVER, failed = 1),
        ) to emptyList<Int>()

        // When
        val actual = sick.fought(1)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a Long Rest fights the diseases with what the rest left, a level of Exhaustion less, before its hours pass, and a Short Rest none`() {
        // Given
        val sick = aSickFighter(1, infected(GIGGLES))
        val rulebook = RULEBOOK_WITH_DISEASES
        val finished = restFinished(Rest.Long, sick.restStart(), sick, rulebook)
        val expected = listOf(
            finished.dropLast(1) + listOf(conSave(15, 19, 13), changed(GIGGLES, saved = 1, streak = 1)) + finished.last(),
            restFinished(Rest.Short, sick.restStart(), sick, rulebook),
        )

        // When
        val actual = listOf(
            restEnded(Rest.Long, sick.restStart(), sick, rulebook, ScriptedDice(listOf(15))),
            restEnded(Rest.Short, sick.restStart(), sick, rulebook, ScriptedDice(emptyList())),
        )

        // Then
        assertEquals(expected, actual)
    }
}

// A Hit Point Die spent while a disease's symptoms halve it, on the fighter (d10, Constitution +2) at 3 of 12 HP.
class HalvedHitDiceTest {
    private fun DndState.spending(face: Int): List<Occurrence<DndEvent>> =
        hitDieSpent(restStart(), this, RULEBOOK_WITH_DISEASES, ScriptedDice(listOf(face))).events

    private fun healed(face: Int, amount: Int) = listOf(
        Occurrence.Own(DndEvent.ResourceSpent(PLAYER, Actor.Resource.HitDice, 1)),
        Occurrence.Own(DndEvent.DieRolled(PLAYER, DndEvent.DieRolled.What.HitDie, 10, face, 2, face + 2)),
        Occurrence.Own(DndEvent.Healed(PLAYER, amount)),
    )

    @Test
    fun `while Exhausted under the symptoms a die heals half, rounded down`() {
        // Given
        val sick = aSickFighter(1, infected(FILTH_FEVER), hp = 3)
        val expected = listOf(healed(7, 4), healed(1, 1))

        // When
        val actual = listOf(sick.spending(7), sick.spending(1))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `without Exhaustion, or before the symptoms set in, a die heals whole`() {
        // Given
        val rested = aSickFighter(0, infected(FILTH_FEVER), hp = 3)
        val early = aSickFighter(1, infected(FILTH_FEVER, onset = 1), hp = 3)
        val expected = listOf(healed(7, 9), healed(7, 9))

        // When
        val actual = listOf(rested.spending(7), early.spending(7))

        // Then
        assertEquals(expected, actual)
    }
}

// A Long Rest a disease hampers, on the fighter (its Constitution save +4): what the rest keeps is settled before the
// diseases are fought.
class HamperedRestTest {
    private fun DndState.longRest(vararg faces: Int) = restEnded(Rest.Long, restStart(), this, RULEBOOK_WITH_DISEASES, ScriptedDice(faces.toList()))
        .map { (it as Occurrence.Own).event }

    @Test
    fun `while Exhausted, a disease that heals nothing keeps the Hit Points lost and the Exhaustion, and is fought with both`() {
        // Given
        val sick = aSickFighter(1, infected(SLUM_PLAGUE), hp = 3)
        val expected = listOf(
            DndEvent.Rested(PLAYER, Rest.Long, 12, Actor.Spent.Nothing, 0, 0, keepHp = true, keepExhaustion = true),
            DndEvent.InspirationGranted(PLAYER), conSave(15, 17, 11).event, DndEvent.ExhaustionChanged(PLAYER, -1), DndEvent.DiseaseCured(PLAYER, SLUM_PLAGUE.id),
            DndEvent.RestFinished(Rest.Long, 8),
        )

        // When
        val actual = sick.longRest(15)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a Short Rest keeps nothing for a disease`() {
        // Given
        val sick = aSickFighter(1, infected(SLUM_PLAGUE), hp = 3)
        val expected = listOf(false to false)

        // When
        val actual = restFinished(Rest.Short, sick.restStart(), sick, RULEBOOK_WITH_DISEASES)
            .mapNotNull { (it as Occurrence.Own).event as? DndEvent.Rested }.map { it.keepHp to it.keepExhaustion }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `without Exhaustion, or before the symptoms set in, the Long Rest is whole`() {
        // Given
        val rested = aSickFighter(0, infected(SLUM_PLAGUE), hp = 3)
        val early = aSickFighter(1, infected(SLUM_PLAGUE, onset = 1), hp = 3)
        val expected = listOf(Kept(hp = false, exhaustion = false), Kept(hp = false, exhaustion = false))

        // When
        val actual = listOf(rested, early).map { it.actors.getValue(PLAYER).keptOfLongRest(RULEBOOK_WITH_DISEASES) }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the Exhaustion a disease holds stays through a Long Rest, but a level above it goes`() {
        // Given
        val held = aSickFighter(1, infected(CHUCKLES))
        val above = aSickFighter(2, infected(CHUCKLES))
        val expected = listOf(Kept(hp = false, exhaustion = true), Kept(hp = false, exhaustion = false))

        // When
        val actual = listOf(held, above).map { it.actors.getValue(PLAYER).keptOfLongRest(RULEBOOK_WITH_DISEASES) }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `cured of a disease that holds its Exhaustion, the level it held goes with it`() {
        // Given
        val sick = aSickFighter(2, infected(CHUCKLES, saved = 2))
        val expected = listOf(conSave(15, 15, 13), tired(-1), cured(CHUCKLES))

        // When
        val actual = sick.fought(15).first

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a success with no Exhaustion left takes none away, and cures one that ends at none`() {
        // Given
        val sick = aSickFighter(0, infected(FILTH_FEVER))
        val expected = listOf(conSave(9, 13, 11), cured(FILTH_FEVER))

        // When
        val actual = sick.fought(9).first

        // Then
        assertEquals(expected, actual)
    }
}
