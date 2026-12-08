package com.yonatankarp.reroll.story.frame

import com.yonatankarp.reroll.fixtures.d6.D6Check
import com.yonatankarp.reroll.fixtures.d6.Risk
import com.yonatankarp.reroll.kernel.encounter.Encounter
import com.yonatankarp.reroll.story.fixtures.GM_OPPORTUNITY
import com.yonatankarp.reroll.story.fixtures.attitudeAdjusted
import com.yonatankarp.reroll.story.fixtures.beatFired
import com.yonatankarp.reroll.story.fixtures.checkResolved
import com.yonatankarp.reroll.story.fixtures.clockAdvanced
import com.yonatankarp.reroll.story.fixtures.encounterStarted
import com.yonatankarp.reroll.story.fixtures.entered
import com.yonatankarp.reroll.story.fixtures.flagSet
import com.yonatankarp.reroll.story.fixtures.ford
import com.yonatankarp.reroll.story.fixtures.log
import com.yonatankarp.reroll.story.fixtures.luckChanged
import com.yonatankarp.reroll.story.fixtures.resourceAdjusted
import com.yonatankarp.reroll.story.fixtures.toldEnded
import kotlin.test.Test
import kotlin.test.assertEquals

// The ford played from decision to decision: checks, beats and the road at its end. The fights have a file of
// their own.
class PlaythroughTest {
    // Each beat that can fire does, one at each entry, and neither fires again. The goto of the adventure's
    // victory over the keeper replaces the choice's, so the story comes to the camp and not to the far bank.
    @Test
    fun `a story cut to two beats on the way in goes on through a won fight and a wade to the road`() {
        // Given
        val trail = Trail(
            from = "nowhere", checksComeOut = "mixed", fightsEnd = Encounter.Outcome.Victory,
            dice = listOf(2, 1), answers = listOf("0", "3", "0", "0", "0"),
        )
        val expected = Played(
            turns = listOf(
                Turn(
                    log(
                        entered("bank"), beatFired("toll"), entered("tollgate"), beatFired("storm"), entered("squall"),
                    ),
                    at("squall", "0"),
                ),
                Turn(log(entered("bank")), at("bank", "0", "leap", "3")),
                Turn(
                    log(flagSet("fought", true)) +
                        log(encounterStarted("keeper"), toldEnded("keeper", Encounter.Outcome.Victory)) +
                        log(
                            attitudeAdjusted("keeper", -1), flagSet("won", true), resourceAdjusted("gold", 1),
                            entered("camp"),
                        ),
                    at("camp", "0"),
                ),
                Turn(log(entered("bank")), at("bank", "0", "leap")),
                Turn(
                    log(GM_OPPORTUNITY, luckChanged(-1)) +
                        log(checkResolved("mixed"), resourceAdjusted("rope", 0), entered("far")),
                    at("far", "0", "hunt", "2", "rats", "4"),
                ),
                Turn(log(entered("road")), TheEnd),
            ),
            rolledBelow = listOf(3, 2),
            started = listOf(
                "keeper" to Encounter.Options(canFlee = true, standOffWins = true, defeatContinues = false),
            ),
            checks = listOf(D6Check(Risk.High)),
        )

        // When
        val actual = played(trail)

        // Then
        assertEquals(expected, actual)
    }

    // The late beat cuts to the camp the story has just entered, and enters it again.
    @Test
    fun `two missed wades bring the flood up until the late beat can fire`() {
        // Given
        val trail = Trail(
            from = "on the bank", checksComeOut = "miss", fightsEnd = Encounter.Outcome.Victory,
            dice = listOf(2, 0), answers = listOf("0", "0", "3"),
        )
        val expected = Played(
            turns = listOf(
                Turn(
                    log(GM_OPPORTUNITY, luckChanged(-1)) +
                        log(checkResolved("miss"), flagSet("soaked", true), clockAdvanced("flood", 1)),
                    at("bank", "0", "3"),
                ),
                Turn(
                    log(GM_OPPORTUNITY, luckChanged(-1)) +
                        log(checkResolved("miss"), flagSet("soaked", true), clockAdvanced("flood", 2)),
                    at("bank", "0", "3"),
                ),
                Turn(
                    log(flagSet("fought", true)) +
                        log(encounterStarted("keeper"), toldEnded("keeper", Encounter.Outcome.Victory)) +
                        log(
                            attitudeAdjusted("keeper", -1), flagSet("won", true), resourceAdjusted("gold", 1),
                            entered("camp"), beatFired("late"), entered("camp"), beatFired("storm"), entered("squall"),
                        ),
                    at("squall", "0"),
                ),
            ),
            rolledBelow = listOf(3, 2),
            started = listOf(
                "keeper" to Encounter.Options(canFlee = true, standOffWins = true, defeatContinues = false),
            ),
            checks = listOf(D6Check(Risk.High), D6Check(Risk.High)),
        )

        // When
        val actual = played(trail)

        // Then
        assertEquals(expected, actual)
    }

    // Entering the far bank and the road rolls nothing.
    @Test
    fun `with every beat passed nothing is rolled on the way to the road`() {
        // Given
        val trail = Trail(
            from = "everything passed", checksComeOut = "hit", fightsEnd = Encounter.Outcome.Victory,
            answers = listOf("leap", "0"),
        )
        val expected = Played(
            turns = listOf(
                Turn(
                    log(GM_OPPORTUNITY, luckChanged(-1)) +
                        log(checkResolved("hit"), flagSet("dry", true), entered("far")),
                    at("far", "0", "hunt", "2", "rats", "4"),
                ),
                Turn(log(entered("road")), TheEnd),
            ),
            rolledBelow = emptyList(),
            started = emptyList(),
            checks = listOf(D6Check(Risk.Low)),
        )

        // When
        val actual = played(trail)

        // Then
        assertEquals(expected, actual)
    }
}
