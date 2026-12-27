package com.yonatankarp.reroll.story.frame

import com.yonatankarp.reroll.fixtures.d6.D6Check
import com.yonatankarp.reroll.fixtures.d6.Risk
import com.yonatankarp.reroll.kernel.encounter.Encounter
import com.yonatankarp.reroll.story.fixtures.GM_OPPORTUNITY
import com.yonatankarp.reroll.story.fixtures.attitudeAdjusted
import com.yonatankarp.reroll.story.fixtures.beatFired
import com.yonatankarp.reroll.story.fixtures.checkResolved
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

// The ford played from decision to decision through fights won, lost and fled.
class PlaythroughFightsTest {
    // The choice's gold comes before the victory's, and the choice's goto lands after both.
    @Test
    fun `a won fight carries on with what its choice planned and then with the adventures victory`() {
        // Given
        val trail = Trail(
            from = "on the far bank", checksComeOut = "hit", fightsEnd = Encounter.Outcome.Victory,
            dice = listOf(0, 0), answers = listOf("2", "0", "0"),
        )
        val expected = Played(
            turns = listOf(
                Turn(
                    log(encounterStarted("mob"), toldEnded("mob", Encounter.Outcome.Victory)) +
                        log(
                            resourceAdjusted("gold", 1), resourceAdjusted("gold", 3), flagSet("feared", true),
                            entered("camp"),
                            beatFired("storm"), entered("squall"), beatFired("toll"), entered("tollgate"),
                        ),
                    at("tollgate", "0"),
                ),
                Turn(log(entered("far")), at("far", "0", "hunt", "2", "rats", "4")),
                Turn(log(entered("road")), TheEnd),
            ),
            rolledBelow = listOf(3, 1),
            started = listOf(
                "mob" to Encounter.Options(canFlee = true, standOffWins = false, defeatContinues = true),
            ),
            checks = emptyList(),
        )

        // When
        val actual = played(trail)

        // Then
        assertEquals(expected, actual)
    }

    // The wolves' "hunted" is never set. Soaked and beaten, the bank has nothing left to offer.
    @Test
    fun `a party beaten by the wolves and then by the keeper is left with no way on`() {
        // Given
        val trail = Trail(
            from = "on the far bank", checksComeOut = "miss", fightsEnd = Encounter.Outcome.Defeat,
            dice = listOf(2, 0), answers = listOf("hunt", "0", "leap", "3"),
        )
        val expected = Played(
            turns = listOf(
                Turn(
                    log(encounterStarted("wolves"), toldEnded("wolves", Encounter.Outcome.Defeat)) +
                        log(
                            flagSet("mauled", true), resourceAdjusted("rope", 0), entered("camp"), beatFired("toll"),
                            entered("tollgate"), beatFired("storm"), entered("squall"),
                        ),
                    at("squall", "0"),
                ),
                Turn(log(entered("bank")), at("bank", "leap", "3")),
                Turn(
                    log(GM_OPPORTUNITY, luckChanged(-1)) +
                        log(checkResolved("miss"), flagSet("soaked", true)),
                    at("bank", "3"),
                ),
                Turn(
                    log(flagSet("fought", true)) +
                        log(encounterStarted("keeper"), toldEnded("keeper", Encounter.Outcome.Defeat)),
                    NoWayOn,
                ),
            ),
            rolledBelow = listOf(3, 2),
            started = listOf(
                "wolves" to Encounter.Options(canFlee = true, standOffWins = true, defeatContinues = true),
                "keeper" to Encounter.Options(canFlee = false, standOffWins = false, defeatContinues = false),
            ),
            checks = listOf(D6Check(Risk.Low)),
        )

        // When
        val actual = played(trail)

        // Then
        assertEquals(expected, actual)
    }

    // The mob and the wolves have a defeat planned, the rats and the ghost none: the rats' "cleared" is never set,
    // and the story stays on the far bank.
    @Test
    fun `a defeat does what the adventure planned for it and nothing the choice still had to do`() {
        // Given
        val trail = Trail(
            from = "on the far bank", checksComeOut = "miss", fightsEnd = Encounter.Outcome.Defeat,
            dice = listOf(1, 0), answers = listOf("2", "0", "rats", "4", "hunt"),
        )
        val expected = Played(
            turns = listOf(
                Turn(
                    log(encounterStarted("mob"), toldEnded("mob", Encounter.Outcome.Defeat)) +
                        log(
                            flagSet("robbed", true), flagSet("shamed", true), entered("bank"), beatFired("storm"),
                            entered("squall"), beatFired("toll"), entered("tollgate"),
                        ),
                    at("tollgate", "0"),
                ),
                Turn(log(entered("far")), at("far", "0", "hunt", "2", "rats", "4")),
                Turn(
                    log(
                        encounterStarted("rats"), toldEnded("rats", Encounter.Outcome.Defeat),
                    ),
                    at("far", "0", "hunt", "2", "rats", "4"),
                ),
                Turn(
                    log(
                        encounterStarted("ghost"), toldEnded("ghost", Encounter.Outcome.Defeat),
                    ),
                    at("far", "0", "hunt", "2", "rats", "4"),
                ),
                Turn(
                    log(encounterStarted("wolves"), toldEnded("wolves", Encounter.Outcome.Defeat)) +
                        log(flagSet("mauled", true), resourceAdjusted("rope", 0), entered("camp")),
                    at("camp", "0"),
                ),
            ),
            rolledBelow = listOf(3, 1),
            started = listOf(
                "mob" to Encounter.Options(canFlee = true, standOffWins = false, defeatContinues = true),
                "rats" to Encounter.Options(canFlee = true, standOffWins = true, defeatContinues = false),
                "ghost" to Encounter.Options(canFlee = true, standOffWins = false, defeatContinues = false),
                "wolves" to Encounter.Options(canFlee = true, standOffWins = true, defeatContinues = true),
            ),
            checks = emptyList(),
        )

        // When
        val actual = played(trail)

        // Then
        assertEquals(expected, actual)
    }

    // Fleeing the rats, with nothing planned, enters the far bank again, and the director has another turn there:
    // with luck to spare three beats can fire, and all three do, one after another.
    @Test
    fun `a flight with nothing planned comes back into the scene where the director has its turn again`() {
        // Given
        val trail = Trail(
            from = "on the far bank", luck = 2, checksComeOut = "hit", fightsEnd = Encounter.Outcome.Flee,
            dice = listOf(5, 2, 0), answers = listOf("rats", "0", "0", "4", "2", "0"),
        )
        val expected = Played(
            turns = listOf(
                Turn(
                    log(encounterStarted("rats"), toldEnded("rats", Encounter.Outcome.Flee)) +
                        log(
                            entered("far"), beatFired("luck"), entered("shrine"), beatFired("toll"),
                            entered("tollgate"), beatFired("storm"), entered("squall"),
                        ),
                    at("squall", "0"),
                ),
                Turn(log(entered("bank")), at("bank", "0", "leap", "pray", "3")),
                Turn(
                    log(GM_OPPORTUNITY, luckChanged(-1)) +
                        log(checkResolved("hit"), entered("far")),
                    at("far", "0", "hunt", "2", "rats", "4"),
                ),
                Turn(
                    log(encounterStarted("ghost"), toldEnded("ghost", Encounter.Outcome.Flee)) +
                        log(flagSet("fled", true), flagSet("haunted", true)),
                    at("far", "0", "hunt", "2", "rats", "4"),
                ),
                Turn(
                    log(encounterStarted("mob"), toldEnded("mob", Encounter.Outcome.Flee)) +
                        log(flagSet("ran", true), attitudeAdjusted("keeper", 1), entered("camp")),
                    at("camp", "0"),
                ),
                Turn(log(entered("bank")), at("bank", "0", "leap", "pray", "3")),
            ),
            rolledBelow = listOf(6, 3, 2),
            started = listOf(
                "rats" to Encounter.Options(canFlee = true, standOffWins = true, defeatContinues = false),
                "ghost" to Encounter.Options(canFlee = true, standOffWins = false, defeatContinues = false),
                "mob" to Encounter.Options(canFlee = true, standOffWins = false, defeatContinues = true),
            ),
            checks = listOf(D6Check(Risk.High)),
        )

        // When
        val actual = played(trail)

        // Then
        assertEquals(expected, actual)
    }

    // The toll cannot fire once the keeper has been fought, so the die is asked below the weight of the storm
    // alone.
    @Test
    fun `a flight from the keeper comes back to the bank with the fight behind it`() {
        // Given
        val trail = Trail(
            from = "on the bank", checksComeOut = "miss", fightsEnd = Encounter.Outcome.Flee,
            dice = listOf(1), answers = listOf("3", "0", "leap"),
        )
        val expected = Played(
            turns = listOf(
                Turn(
                    log(flagSet("fought", true)) +
                        log(encounterStarted("keeper"), toldEnded("keeper", Encounter.Outcome.Flee)) +
                        log(entered("bank"), beatFired("storm"), entered("squall")),
                    at("squall", "0"),
                ),
                Turn(log(entered("bank")), at("bank", "0", "leap")),
                Turn(
                    log(GM_OPPORTUNITY, luckChanged(-1)) +
                        log(checkResolved("miss"), flagSet("soaked", true)),
                    at("bank", "0"),
                ),
            ),
            rolledBelow = listOf(2),
            started = listOf(
                "keeper" to Encounter.Options(canFlee = true, standOffWins = true, defeatContinues = false),
            ),
            checks = listOf(D6Check(Risk.Low)),
        )

        // When
        val actual = played(trail)

        // Then
        assertEquals(expected, actual)
    }
}
