package com.yonatankarp.reroll.ui.board

import com.yonatankarp.reroll.application.port.input.picture.Likeness
import com.yonatankarp.reroll.application.port.input.shown.Combat
import com.yonatankarp.reroll.application.port.input.shown.Cue
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.ui.fixtures.CHIEF_TOKEN
import com.yonatankarp.reroll.ui.fixtures.RecordedView
import kotlin.test.Test
import kotlin.test.assertEquals

// The fight on the road fought from u8a with the first attack each turn offers, as recorded: its start,
// the first round, in which Bram's Guiding Bolt fells the goblin warrior and Tobin steps up beside the road, and the
// second, in which Tobin's battleaxe leaves the chief on 2 of his 15 hit points.
class StandingTest {
    private val begun = RecordedView.of("combat-begun").combat
    private val firstRound = RecordedView.of("combat-first-round")
    private val struck = RecordedView.of("combat-struck").combat
    private val roundTwo = RecordedView.of("combat-round-two")

    // The same fight from u8d, where the warrior falls prone and is incapacitated; before it he stood with no condition.
    private val gained = RecordedView.of("combat-gained")
    private val gainedOnItsFeet = Combat(
        gained.combat.title,
        gained.combat.fighters.map { fighter ->
            if (fighter.id != THE_WARRIOR) fighter
            else with(fighter) { Combat.Fighter(id, name, side, acting, details, square, picture, aimedAt, reach, cover, whyNot, chosen, health, emptyList(), kind) }
        },
        gained.combat.board,
        gained.combat.picking,
    )

    private fun Combat.withTheChiefASilhouette() = withTheChief(picture = null, silhouette = true)

    private fun Combat.withTheChief(picture: Likeness?, silhouette: Boolean = false) = Combat(
        title,
        fighters.map { fighter ->
            if (fighter.id != THE_CHIEF) fighter
            else with(fighter) { Combat.Fighter(id, name, side, acting, details, square, picture, health = health, conditions = conditions, silhouette = silhouette) }
        },
        board,
        picking,
    )

    private fun List<Combat.Fighter>.of(id: ActorId): Combat.Fighter = single { it.id == id }

    /** How a fighter stands: its health, square, whether it is its turn, and its conditions. */
    private val Combat.Fighter.stance get() = listOf(health, square, acting, conditions)

    private fun List<Cue>.placeOf(cue: Cue): Int = indexOf(cue).also { require(it >= 0) { "No $cue among $this" } }

    @Test
    fun `before any cue plays every fighter stands where and how it did before the answer`() {
        // Given
        val expected = struck.fighters.map { it.stance }

        // When
        val actual = standing(struck, roundTwo.combat, roundTwo.cues, NONE_PLAYED).map { it.stance }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a chief drawn as a silhouette stays one through every cue of the answer`() {
        // Given
        val before = struck.withTheChiefASilhouette()
        val after = roundTwo.combat.withTheChiefASilhouette()
        val steps = NONE_PLAYED..roundTwo.cues.lastIndex
        val expected = steps.map { true }

        // When
        val actual = steps.map { standing(before, after, roundTwo.cues, it).of(THE_CHIEF).silhouette }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a chief shown by his face keeps it through every cue of the answer`() {
        // Given
        val shownBy = Likeness(CHIEF_TOKEN, Likeness.Face.of(x = 0.5, y = 0.25, size = 0.4))
        val before = struck.withTheChief(shownBy)
        val after = roundTwo.combat.withTheChief(shownBy)
        val steps = NONE_PLAYED..roundTwo.cues.lastIndex
        val expected = steps.map { shownBy }

        // When
        val actual = steps.map { standing(before, after, roundTwo.cues, it).of(THE_CHIEF).picture }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the chief keeps what he had left until the battleaxe lands`() {
        // Given
        val wound = roundTwo.cues.filterIsInstance<Cue.Hurt>().single()
        val expected = struck.fighters.of(THE_CHIEF).health

        // When
        val actual = standing(struck, roundTwo.combat, roundTwo.cues, roundTwo.cues.placeOf(wound) - 1).of(THE_CHIEF).health

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the battleaxe landing leaves the chief with what the answer left him`() {
        // Given
        val wound = roundTwo.cues.filterIsInstance<Cue.Hurt>().single()
        val expected = roundTwo.combat.fighters.of(THE_CHIEF).health

        // When
        val actual = standing(struck, roundTwo.combat, roundTwo.cues, roundTwo.cues.placeOf(wound)).of(THE_CHIEF).health

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a blow that tells no health leaves its fighter as the answer left it`() {
        // Given
        val untold = Cue.Hurt(THE_CHIEF, amount = 9, said = "Goblin Chief takes 9 slashing damage.")
        val expected = roundTwo.combat.fighters.of(THE_CHIEF).health

        // When
        val actual = standing(struck, roundTwo.combat, listOf(untold), 0).of(THE_CHIEF).health

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `one brought back stands with the health its rising tells`() {
        // Given
        val rose = Cue.Rose(THE_CHIEF, said = "Goblin Chief is revived.", health = 0.0667f)
        val expected = rose.health

        // When
        val actual = standing(roundTwo.combat, roundTwo.combat, listOf(rose), 0).of(THE_CHIEF).health

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a heal leaves its fighter with the health it tells`() {
        // Given
        val heal = Cue.Healed(THE_CHIEF, amount = 3, said = "Goblin Chief regains 3 hit points.", health = 0.3333f)
        val expected = heal.health

        // When
        val actual = standing(roundTwo.combat, roundTwo.combat, listOf(heal), 0).of(THE_CHIEF).health

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the warrior keeps his feet until his fall plays`() {
        // Given
        val fall = gained.cues.filterIsInstance<Cue.Gained>().first()
        val expected = emptyList<Combat.Condition>()

        // When
        val actual = standing(gainedOnItsFeet, gained.combat, gained.cues, gained.cues.placeOf(fall) - 1).of(THE_WARRIOR).conditions

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the warriors fall leaves him with the conditions the answer left him`() {
        // Given
        val fall = gained.cues.filterIsInstance<Cue.Gained>().first()
        val expected = gained.combat.fighters.of(THE_WARRIOR).conditions

        // When
        val actual = standing(gainedOnItsFeet, gained.combat, gained.cues, gained.cues.placeOf(fall)).of(THE_WARRIOR).conditions

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the turn passes to tobin as his turn plays and to no one else`() {
        // Given
        val tobinsTurn = Cue.Turned(TOBIN)
        val expected = listOf(TOBIN)

        // When
        val actual = standing(struck, roundTwo.combat, roundTwo.cues, roundTwo.cues.placeOf(tobinsTurn)).filter { it.acting }.map { it.id }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `tobin stands where the fight began him until his step plays`() {
        // Given
        val step = firstRound.cues.filterIsInstance<Cue.Moved>().single()
        val expected = begun.fighters.of(TOBIN).square

        // When
        val actual = standing(begun, firstRound.combat, firstRound.cues, firstRound.cues.placeOf(step) - 1).of(TOBIN).square

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `tobins step brings him to the square it tells`() {
        // Given
        val step = firstRound.cues.filterIsInstance<Cue.Moved>().single()
        val expected = firstRound.combat.fighters.of(TOBIN).square

        // When
        val actual = standing(begun, firstRound.combat, firstRound.cues, firstRound.cues.placeOf(step)).of(TOBIN).square

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the chief going down as the fight ends leaves him with nothing on the board held`() {
        // Given
        val won = RecordedView.of("combat-won").cues
        val down = won.filterIsInstance<Cue.Down>().single()
        val expected = 0f

        // When
        val actual = standing(roundTwo.combat, roundTwo.combat, won, won.placeOf(down)).of(THE_CHIEF).health

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the words under the chief stay as they were until the battleaxe lands`() {
        // Given
        val wound = roundTwo.cues.filterIsInstance<Cue.Hurt>().single()
        val expected = struck.fighters.of(THE_CHIEF).details

        // When
        val actual = standing(struck, roundTwo.combat, roundTwo.cues, roundTwo.cues.placeOf(wound) - 1).of(THE_CHIEF).details

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the battleaxe landing gives the chief the words the answer left him`() {
        // Given
        val wound = roundTwo.cues.filterIsInstance<Cue.Hurt>().single()
        val expected = roundTwo.combat.fighters.of(THE_CHIEF).details

        // When
        val actual = standing(struck, roundTwo.combat, roundTwo.cues, roundTwo.cues.placeOf(wound)).of(THE_CHIEF).details

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the warrior felled in the first round reads as the answer left him once his fall plays`() {
        // Given
        val fall = firstRound.cues.filterIsInstance<Cue.Down>().single()
        val expected = firstRound.combat.fighters.of(THE_WARRIOR).details

        // When
        val actual = standing(begun, firstRound.combat, firstRound.cues, firstRound.cues.placeOf(fall)).of(THE_WARRIOR).details

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the chief going down as the fight ends is left with no words of how he stood`() {
        // Given
        val won = RecordedView.of("combat-won").cues
        val down = won.filterIsInstance<Cue.Down>().single()
        val expected = emptyList<String>()

        // When
        val actual = standing(roundTwo.combat, roundTwo.combat, won, won.placeOf(down)).of(THE_CHIEF).details

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the shot that ends the fight leaves the chief with the health it tells though no fight after shows it`() {
        // Given
        val won = RecordedView.of("combat-won").cues
        val shot = won.filterIsInstance<Cue.Hurt>().single()
        val expected = shot.health

        // When
        val actual = standing(roundTwo.combat, roundTwo.combat, won, won.placeOf(shot)).of(THE_CHIEF).health

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a fall after a blow that tells no health leaves the fighter with nothing`() {
        // Given
        val blow = Cue.Hurt(THE_CHIEF, amount = 3, said = "Goblin Chief takes 3 piercing damage.")
        val fall = Cue.Down(THE_CHIEF, said = "Goblin Chief is defeated.")
        val expected = 0f

        // When
        val actual = standing(roundTwo.combat, roundTwo.combat, listOf(blow, fall), 1).of(THE_CHIEF).health

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `once every cue has played every fighter stands as the answer left it`() {
        // Given
        val expected = roundTwo.combat.fighters

        // When
        val actual = standing(struck, roundTwo.combat, roundTwo.cues, roundTwo.cues.lastIndex)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a fight begun by the answer stands as the answer left it`() {
        // Given
        val expected = begun.fighters

        // When
        val actual = standing(null, begun, RecordedView.of("combat-begun").cues, NONE_PLAYED)

        // Then
        assertEquals(expected, actual)
    }

    private companion object {
        val THE_CHIEF = ActorId("rearguard:chief-1")
        val TOBIN = ActorId("companion-1")
        val THE_WARRIOR = ActorId("rearguard:goblin-warrior-1")
        const val NONE_PLAYED = -1
    }
}
