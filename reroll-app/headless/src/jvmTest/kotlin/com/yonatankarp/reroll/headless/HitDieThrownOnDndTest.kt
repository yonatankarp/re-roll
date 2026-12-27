package com.yonatankarp.reroll.headless

import com.yonatankarp.reroll.application.port.input.play.Session
import com.yonatankarp.reroll.application.port.input.shown.Roll
import com.yonatankarp.reroll.kernel.decision.Option
import com.yonatankarp.reroll.kernel.system.SystemSetting
import kotlin.test.Test
import kotlin.test.assertEquals

// The Hit Dice the table throws for the hero in the goblin ambush: the hurt wizard of s10f spending its two in the camp's
// short rest, and the wizard of u8a rolling its level's Hit Points, each a d6 of the hero's own, with what was added; the
// companions' Hit Dice, spent as the rest ends, listed but not the hero's to throw.

/** The rolls [after] has that [before] had not, by who rolled them, what and with which die, and whether the hero's. */
private fun rolledBetween(before: Session, after: Session): List<String> =
    after.rolls.drop(before.rolls.size).flatten().map { "${it.actor} | ${it.label} | d${it.kept?.sides} | ${it.mine}" }

/** Each Hit Die's die, what was added and the total add up, as its sum says. */
private val Roll.adds: Boolean
    get() {
        val face = checkNotNull(kept).face
        return math == "$face" || Regex("""$face [+−] \d+ = \d+""").matches(math)
    }

class HitDieThrownOnDndTest {
    private val rested by lazy {
        played(
            "s10f",
            listOf(
                "srd52:pregen/wizard", "0", "done", "0", "decline", "weapon:srd52:item/dagger|rearguard:chief-1", "pass",
                "weapon:srd52:item/dagger|rearguard:chief-1", "pass", "deathSave", "done", "arcana", "srd52:spell/burning-hands",
                "srd52:spell/charm-person", "srd52:spell/burning-hands", "rest:short", "spend", "spend", "finish",
            ),
        )
    }

    private val levelled by lazy {
        played(
            "u8a",
            listOf("srd52:pregen/wizard", "0", "done", "0", FIGHT, "done", "arcana", "srd52:spell/burning-hands", SECOND_SPELL, "roll"),
            mapOf(SystemSetting.Id("levelUpHp") to Option.Id("ask")),
        )
    }

    @Test
    fun `each hit die the hero spends in a short rest is thrown, a d6 of the hero's own`() {
        // Given
        val expected = listOf(listOf("Corin Vale | Hit Die | d6 | true"), listOf("Corin Vale | Hit Die | d6 | true"))

        // When
        val spent = rested.sessions.zipWithNext().filter { (_, after) -> after.inputs.lastOrNull()?.toString().orEmpty().contains("spend") }
        val actual = spent.map { (before, after) -> rolledBetween(before, after) }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the companions' hit dice, spent as the rest ends, are listed but not thrown as the hero's`() {
        // Given
        val expected = listOf(false)

        // When
        val (before, after) = rested.sessions.zipWithNext().last()
        val actual = after.rolls.drop(before.rolls.size).flatten().filter { it.label == "Hit Die" }.map { it.mine }.distinct()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the level's hit points rolled are thrown as the hero's d6, its sum the hit points it adds`() {
        // Given
        val (before, after) = levelled.sessions.zipWithNext().last()
        val gained = after.party.first().summary.first().value.substringAfter('/').toInt() -
            before.party.first().summary.first().value.substringAfter('/').toInt()
        val expected = listOf("Corin Vale | Hit Die | d6 | true" to "$gained")

        // When
        val actual = after.rolls.drop(before.rolls.size).flatten().filter { it.label == "Hit Die" }
            .map { "${it.actor} | ${it.label} | d${it.kept?.sides} | ${it.mine}" to it.math.substringAfterLast("= ") }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `every hit die's sum is its die and what was added`() {
        // Given
        val expected = true

        // When
        val hitDice = (rested.last.rolls + levelled.last.rolls).flatten().filter { it.label == "Hit Die" }
        val actual = hitDice.isNotEmpty() && hitDice.all { it.adds }

        // Then
        assertEquals(expected, actual)
    }
}
