package com.yonatankarp.reroll.headless

import com.yonatankarp.reroll.application.port.input.content.Offered
import com.yonatankarp.reroll.application.port.input.play.Session
import com.yonatankarp.reroll.application.port.input.shown.Card
import com.yonatankarp.reroll.application.usecase.SettingsForService
import com.yonatankarp.reroll.kernel.decision.Option
import com.yonatankarp.reroll.kernel.plugin.PluginId
import com.yonatankarp.reroll.kernel.system.SystemSetting
import kotlin.test.Test
import kotlin.test.assertEquals

// The goblin ambush begun with "Hit Points at level up" set to Ask each time, played from seed u8a as its recorded
// run is to the party's level after the fight: the hero, Corin Vale, picks a skill and two spells, and is then asked how
// to take the level's Hit Points, once answered with the average and once with a roll, the Hit Points reached read from
// the live session as the page shows them.

private val LEVEL_UP_HP = SystemSetting.Id("levelUpHp")

/** The run asked each time, to the Hit Points asked, then given [hitPoints] and the spell its book prepares. */
private fun askedAndAnswered(hitPoints: String): RecordedRun = played(
    "u8a",
    listOf("srd52:pregen/wizard", "0", "done", "0", FIGHT, "done", "arcana", "srd52:spell/burning-hands", SECOND_SPELL, hitPoints, PREPARED_SPELL),
    mapOf(LEVEL_UP_HP to Option.Id("ask")),
)

private val AVERAGED: RecordedRun by lazy { askedAndAnswered("average") }

private val ROLLED: RecordedRun by lazy { askedAndAnswered("roll") }

/** The session waiting on the level's Hit Points. */
private val RecordedRun.asked: Session get() = first { it.pending?.id.orEmpty().endsWith(":hitPoints") }

/** The session the Hit Points asked were answered to. */
private val RecordedRun.answered: Session get() = sessions[sessions.indexOf(asked) + 1]

/** The hero's Hit Point maximum as the party's first sheet shows it, "14" of "14/14". */
private val Session.heroMaxHp: Int get() = party.first().summary.first().value.substringAfter('/').toInt()

class LevelUpHitPointsOnDndTest {
    @Test
    fun `the new game offers the hit points at level up beside the difficulty, the average chosen unless changed`() {
        // Given
        val expected = listOf(
            Triple("Difficulty", listOf("Story", "Normal", "Hard"), "normal"),
            Triple("Hit Points at level up", listOf("Average", "Roll", "Ask each time"), "average"),
        )

        // When
        val offered = SettingsForService(theDndAdventures())(PluginId.of("goblin-ambush")) as Offered.Settings
        val actual = offered.settings.map { setting -> Triple(setting.label, setting.options.map { it.label }, setting.default.value) }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `asked each time, the hero is asked the level's hit points after its last pick, the two ways as tiles of level 2`() {
        // Given
        val expected = listOf("Level 2", "Hit Points at level up.", "Take the average (6) | Wizard · the same every time", "Roll the Hit Die | Wizard · d6 + Constitution")

        // When
        val shown = checkNotNull(AVERAGED.asked.creation)
        val actual = listOf(shown.heading, shown.intro) + shown.choices.map { "${it.label} | ${it.summary}" }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the hit points asked are shown as their view was recorded for the page's pictures`() {
        // Given
        val recorded = recordedView("level-up-hit-points")
        val expected = listOf(recorded.at("decision").at("prompt"), recorded.at("creation"))

        // When
        val actual = listOf(AVERAGED.asked.pending?.prompt, AVERAGED.asked.creation.recorded())

        // Then
        assertEquals(expected, actual, differences(expected, actual).joinToString("\n"))
    }

    @Test
    fun `while the hit points are asked the level's card has the hero choosing them, the companions done`() {
        // Given
        val expected = listOf("Corin Vale reaches level 2" to "choosing Hit Points", "Tobin reaches level 2" to null, "Bram reaches level 2" to null, "Oren reaches level 2" to null)

        // When
        val actual = AVERAGED.asked.card?.members.orEmpty().map { it.heading to it.note?.substringAfterLast(" · ")?.takeIf { it.startsWith("choosing") } }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `taking the average adds the average the tile named, 4 and the wizard's Constitution's 2, to the hero's hit points`() {
        // Given
        val before = AVERAGED.asked.heroMaxHp
        val expected = before + 6

        // When
        val actual = AVERAGED.answered.heroMaxHp

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `rolling the hit die adds this seed's roll, within what a d6 can give, and the card tells the hit points reached`() {
        // Given: the wizard's Constitution adds 2, as its average of 6 (4 and 2) says, so a d6 adds 3 to 8
        val before = ROLLED.asked.heroMaxHp
        val expected = listOf(true, true)

        // When
        val after = ROLLED.answered
        val actual = listOf(after.heroMaxHp - before in 3..8, after.card?.members?.first()?.note.orEmpty().contains("${after.heroMaxHp} Hit Points"))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the level's fanfare comes on one answer alone whichever way the hit points are taken`() {
        // Given: the sting plays as a fanfare card comes on an answer, as Sting.between has it
        val expected = listOf(1, 1)

        // When
        val actual = listOf(AVERAGED, ROLLED).map { run ->
            run.sessions.zipWithNext().count { (before, after) -> after.card?.fanfare == true && after.card != before.card && after.inputs.size > before.inputs.size }
        }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `after the hit points are taken the card is the plain level up, with no row at a step`() {
        // Given
        val expected = listOf("Corin Vale reaches level 2" to null as Card.Member.Step?)

        // When
        val actual = listOf(AVERAGED, ROLLED).flatMap { run -> run.answered.card?.members.orEmpty().map { it.heading to it.step } }.distinct()

        // Then
        assertEquals(expected, actual)
    }
}
