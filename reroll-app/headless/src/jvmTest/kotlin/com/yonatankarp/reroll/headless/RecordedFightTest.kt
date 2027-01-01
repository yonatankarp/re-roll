package com.yonatankarp.reroll.headless

import com.yonatankarp.reroll.application.port.input.shown.Combat
import com.yonatankarp.reroll.kernel.decision.Option
import kotlin.test.Test
import kotlin.test.assertEquals

// The goblin ambush's fight played from seed u8a, as its views were recorded: what the live board shows at each moment
// the run reaches as recorded is what the recorded view shows, field by field, but for the hero's reach, which the old
// game left out on purpose, and for its walk to K10, which goes round the goblin chief's reach here (comparableFights).
// The run leaves the recording at the hero's Heroic Inspiration reroll, which rolls one d20 here and two there; the
// moments after it are compared with this game's own recording in RecordedAfterTheRerollTest.
class RecordedFightTest {
    @Test
    fun `the board on the hero's first turn is shown as recorded, but for the hero's reach`() {
        // Given
        val recorded = recordedView("combat-first-round").at("combat")

        // When
        val shown = u8a.waitingOn("dnd5.5e:turn:player").combat.recorded()
        val (expected, actual) = comparableFights(recorded, shown)

        // Then
        assertEquals(expected, actual, differences(expected, actual).joinToString("\n"))
    }

    @Test
    fun `the board on the hero's first turn as first recorded, before a fighter's dying was, is shown so too`() {
        // Given
        val recorded = recordedView("combat-first-turn").at("combat")

        // When
        val shown = withoutFighters(u8a.waitingOn("dnd5.5e:turn:player").combat.recorded(), setOf("dying"))
        val (expected, actual) = comparableFights(recorded, shown)

        // Then
        assertEquals(expected, actual, differences(expected, actual).joinToString("\n"))
    }

    @Test
    fun `the board as the fight began is shown as recorded, but for the hero's reach`() {
        // Given
        val recorded = recordedView("combat-begun").at("combat")

        // When
        val shown = u8a.waitingOn("dnd5.5e:reaction:player:initiative").combat.recorded()
        val (expected, actual) = comparableFights(recorded, shown)

        // Then
        assertEquals(expected, actual, differences(expected, actual).joinToString("\n"))
    }

    @Test
    fun `the board as the hero is asked where to move is shown as first recorded, each square to walk to answering it, but for the routes the recording drew none of`() {
        // Given
        val recorded = recordedView("combat-moving").at("combat")

        // When
        val shown = withoutFighters(firstTurn.given(MOVE).combat.recorded(), setOf(DYING))
        val (expected, actual) = comparableFights(recorded, shown).let { (expected, actual) -> withoutRoutes(expected) to withoutRoutes(actual) }

        // Then
        assertEquals(expected, actual, differences(expected, actual).joinToString("\n"))
    }

    @Test
    fun `the board once the hero walked is shown as first recorded, but for the hero's reach`() {
        // Given
        val recorded = recordedView("combat-walked").at("combat")

        // When
        val shown = withoutFighters(firstTurn.given(MOVE).given(WALKED_TO).combat.recorded(), setOf(DYING))
        val (expected, actual) = comparableFights(recorded, shown)

        // Then
        assertEquals(expected, actual, differences(expected, actual).joinToString("\n"))
    }

    @Test
    fun `the board as the hero aims the first missile at the goblin chief is shown as first recorded, picking bar and all`() {
        // Given
        val recorded = recordedView("combat-picking").at("combat")

        // When
        val shown = withoutFighters(firstTurn.given(MISSILES).given(ONE_AT_THE_CHIEF).combat.recorded(), setOf(DYING))
        val (expected, actual) = comparableFights(recorded, shown)

        // Then
        assertEquals(expected, actual, differences(expected, actual).joinToString("\n"))
    }

    @Test
    fun `the board once every missile is aimed at the goblin chief is shown as first recorded, ready to cast`() {
        // Given
        val recorded = recordedView("combat-picked").at("combat")

        // When
        val shown = withoutFighters(
            firstTurn.given(MISSILES).given(ONE_AT_THE_CHIEF).given(ONE_AT_THE_CHIEF).given(ONE_AT_THE_CHIEF).combat.recorded(),
            setOf(DYING),
        )
        val (expected, actual) = comparableFights(recorded, shown)

        // Then
        assertEquals(expected, actual, differences(expected, actual).joinToString("\n"))
    }

    // Only the squares where both catch nobody are compared: since #285 four squares catch the chief, not nine (the
    // next test names them), so the five others catch nobody here.
    @Test
    fun `the board as the hero aims sleep is shown as first recorded, each square to aim at with the squares it lands on`() {
        // Given
        val recorded = recordedView("combat-aiming").at("combat")

        // When
        val shown = withoutFighters(firstTurn.given(SLEEP).combat.recorded(), setOf(DYING))
        val (expected, actual) = comparableFights(recorded, shown).let { (expected, actual) ->
            val both = nobodyCaughtAt(expected) intersect nobodyCaughtAt(actual)
            catchingNobody(expected, both) to catchingNobody(actual, both)
        }

        // Then
        assertEquals(expected, actual, differences(expected, actual).joinToString("\n"))
    }

    @Test
    fun `as the hero aims sleep, the four squares whose sphere covers the chief's square say they catch it`() {
        // Given: the chief on 10,7, and Sleep's 2-by-2 sphere round the corner south-east of the square aimed at (#285)
        val expected = listOf(
            "9,6" to "J7: catches Goblin Chief", "10,6" to "K7: catches Goblin Chief",
            "9,7" to "J8: catches Goblin Chief", "10,7" to "K8: catches Goblin Chief",
        )

        // When
        val actual = firstTurn.given(SLEEP).combat?.board?.spots.orEmpty().filterNot { it.said.endsWith("catches nobody") }
            .map { it.answers.single().value to it.said }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `as the hero aims sleep, the chief's square aims it there over the squares round it, and picks no chief`() {
        // Given: of the recorded 3 by 3, the 2 by 2 Sleep's sphere covers since #285 (half a square)
        val aiming = firstTurn.given(SLEEP)
        val recorded = recordedView("combat-aiming").at("combat").at("board").at("spots").items()
            .first { it.at("answers").items() == listOf(CHIEFS_SQUARE) }.let { sphereOf(it.at("square"), it.at("area")) }
        val expected = Triple(listOf(CHIEFS_SQUARE), recorded.map { Combat.Square(it.at("x").toString().toInt(), it.at("y").toString().toInt()) }.toSet(), emptyList<String>())

        // When
        val board = aiming.combat
        val chief = board?.fighters.orEmpty().first { it.id.value == CHIEF }
        val spot = board?.board?.spots.orEmpty().first { it.square == chief.square }
        val actual = Triple(spot.answers.map { it.value }, spot.area, chief.aimedAt.map { it.value })

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `as the hero aims sleep, taking the chief's square on the board casts it there`() {
        // Given
        val aiming = firstTurn.given(SLEEP)
        val expected = true

        // When
        val spot = aiming.combat?.board?.spots.orEmpty().first { it.answers == listOf(Option.Id(CHIEFS_SQUARE)) }
        val cast = spot.answers.fold(aiming) { session, answer -> session.given(answer.value) }
        val actual = cast.pending?.id != aiming.pending?.id && cast.pending?.options.orEmpty().none { it.id.value == BACK }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `on the hero's first turn each square to walk to, by either way, answers move and then a square the rules then offer to walk to`() {
        // Given
        val moving = firstTurn.given(MOVE).pending?.options.orEmpty().map { it.id.value }.filterNot { it == STAY }.toSet()
        val expected = moving.map { listOf(MOVE, it) }.toSet()

        // When
        val actual = firstTurn.combat?.board?.spots.orEmpty()
            .flatMap { spot -> listOfNotNull(spot.answers, spot.shorter?.answers) }.map { answers -> answers.map { it.value } }.toSet()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `on the hero's first turn a walk that gives an opportunity attack is risky and says so, and no other is`() {
        // Given: K10 (10,9), risky as recorded by the cheapest way, is reached here by a way round the chief's reach,
        // and L11 (11,10), risky as recorded, is the shut gate's here, so no walk ends there
        val expected = setOf(Combat.Square(11, 9))

        // When
        val board = firstTurn.combat?.board
        val said = board?.spots.orEmpty().filter { it.said.endsWith(GIVES_AN_OPPORTUNITY_ATTACK) }.map { it.square }.toSet()
        val actual = board?.risky.takeIf { it == said }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `on the hero's first turn K10 is walked round the goblin chief's reach for all 30 feet, giving no opportunity attack`() {
        // Given: the recording walked the cheapest way, 25 feet on the diagonal from 6,5, giving the chief one
        val expected = Triple("30 ft, the safer way", "30 ft", listOf(5 to 5, 6 to 6, 7 to 7, 8 to 8, 9 to 9, 10 to 9))

        // When
        val spot = firstTurn.combat?.board?.spots.orEmpty().single { it.square == Combat.Square(10, 9) }
        val actual = Triple(spot.said, spot.cost, spot.route.map { it.x to it.y })

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `on the hero's first turn K10's shorter way is the recorded one, 25 feet past the goblin chief, giving him an opportunity attack`() {
        // Given
        val expected = Triple("25 ft, the shorter way, gives an Opportunity Attack", "25 ft", 1)

        // When
        val shorter = checkNotNull(firstTurn.combat?.board?.spots.orEmpty().single { it.square == Combat.Square(10, 9) }.shorter)
        val actual = Triple(shorter.said, shorter.cost, shorter.provokes)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the board on the hero's first turn shows reach, cover, the armor class it gives and risky squares as recorded`() {
        // Given
        val recorded = recordedView("combat-first-round").at("combat")

        // When
        val (expected, actual) = onlyAside(recorded, firstTurn.combat.recorded(), RULES_READS)

        // Then
        assertEquals(expected, actual, differences(expected, actual).joinToString("\n"))
    }

    @Test
    fun `the board on the hero's first turn is drawn on the road's map, cropped as recorded`() {
        // Given
        val recorded = recordedView("combat-first-round").at("combat")

        // When
        val (expected, actual) = onlyAside(recorded, firstTurn.combat.recorded(), MAP)

        // Then
        assertEquals(expected, actual, differences(expected, actual).joinToString("\n"))
    }

    @Test
    fun `the fight shows no board once it is won`() {
        // Given
        val expected = recordedView("combat-won").at("combat")

        // When
        val actual = u8a.first { it.pending?.id.orEmpty().startsWith("dnd5.5e:found:") }.combat.recorded()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the hero's own rolls up to the reroll are thrown as the hero's, every other roll as another's`() {
        // Given
        val expected = recordedView("rolls").at("rolls").items().take(BEFORE_THE_REROLL).map { rolls ->
            rolls.items().map { it.at("actor") == HERO && it.at("label") != DAMAGE_TAKEN }
        }

        // When
        val actual = u8a.last.rolls.recordedMine().take(BEFORE_THE_REROLL)

        // Then
        assertEquals(expected, actual)
    }

    private companion object {
        /** The hero's first turn of the fight, before anything is done with it. */
        val firstTurn get() = u8a.waitingOn("dnd5.5e:turn:player")

        /** Whether a fighter is dying, recorded only after the boards of acting on them were first recorded. */
        const val DYING = "dying"
        const val MOVE = "move"
        const val WALKED_TO = "7,4"
        const val MISSILES = "spell:srd52:spell/magic-missile|pick"
        const val ONE_AT_THE_CHIEF = "+rearguard:chief-1"
        const val SLEEP = "spell:srd52:spell/sleep|aim"

        /** Turning back from aiming an area. */
        const val BACK = "back"
        const val STAY = "stay"
        const val CHIEF = "rearguard:chief-1"
        const val CHIEFS_SQUARE = "10,7"
        const val GIVES_AN_OPPORTUNITY_ATTACK = ", gives an Opportunity Attack"
        const val HERO = "Corin Vale"
        const val DAMAGE_TAKEN = "Damage taken"
    }
}

/** The squares of [fight]'s board whose aim catches nobody, by their answer. */
private fun nobodyCaughtAt(fight: Any?): Set<Any?> = fight.at("board").at("spots").items()
    .filter { it.at("said").toString().endsWith("catches nobody") }.mapTo(mutableSetOf()) { it.at("answers") }

/** [fight] with only the spots on its board answered by [answers]. */
private fun catchingNobody(fight: Any?, answers: Set<Any?>): Any? = relabelled(fight, "board") { board ->
    if (board !is Map<*, *>) board else board.mapValues { (part, value) -> if (part == "spots") value.items().filter { it.at("answers") in answers } else value }
}
