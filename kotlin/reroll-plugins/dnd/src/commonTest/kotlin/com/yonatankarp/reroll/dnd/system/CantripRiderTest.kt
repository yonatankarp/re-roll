package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.action.KnownAction
import com.yonatankarp.reroll.dnd.damage.DamageType
import com.yonatankarp.reroll.dnd.dice.Edge
import com.yonatankarp.reroll.dnd.dice.ScriptedDice
import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.dnd.spellcasting.CHILL_TOUCH
import com.yonatankarp.reroll.dnd.spellcasting.ELDRITCH_BLAST
import com.yonatankarp.reroll.dnd.spellcasting.ListedSpell
import com.yonatankarp.reroll.dnd.spellcasting.POISON_SPRAY
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.kernel.decision.Option
import com.yonatankarp.reroll.kernel.event.Occurrence
import kotlin.test.Test
import kotlin.test.assertEquals

// Agonizing Blast and Eldritch Spear ride the warlock's cantrip making a spell attack whose dice come to most: Poison
// Spray's d12 over Eldritch Blast's d10, or Eldritch Blast when it knows no Poison Spray. The rider adds its Charisma
// modifier, 3, to the cantrip's damage and 30 feet a Warlock level, 60 at level 2, to its range. The warlock at level 2
// on 5,5 on open ground of 60 by 60, a goblin warrior on 5,0, the player far off on 20,20 where offers are asked.

private fun theRidingWarlock(poisonSpray: Boolean = true) =
    aWarlock(aWarlockBuild(level = 2, cantrips = listOf(ELDRITCH_BLAST) + listOfNotNull(POISON_SPRAY.takeIf { poisonSpray }), riding = true))

private fun blastedFrom(feet: Int, poisonSpray: Boolean) =
    theCompanionAmong(theRidingWarlock(poisonSpray), aGoblin() to Square(5, 5 + feet / 5), terrain = openGround(60, 60))

private fun DndState.hitWith(action: KnownAction.Id, vararg faces: Int) =
    ARENA_RULES.runFrame(DndFrame.ApplyHit(ALLY, action, GOBLIN, critical = false, edge = Edge.None, slot = null), this, ScriptedDice(faces.toList())).events

private fun DndState.offers(action: KnownAction.Id): Boolean =
    requireNotNull(ARENA_RULES.nextDecision(this)).options.any { it.id == Option.Id("${action.key}|goblin") }

class CantripRiderTest {
    @Test
    fun `poison spray's hit adds the warlock's charisma to its d12`() {
        // Given
        val fight = anArena(theRidingWarlock() to Square(5, 5), aGoblin(hp = 20) to Square(5, 0))
        val expected = listOf(Occurrence.Own(DndEvent.Damaged(GOBLIN, 10, false, false, DamageType.Poison)))

        // When
        val actual = fight.hitWith(CAST_POISON_SPRAY, 7)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `eldritch blast beside poison spray rides nothing, its hit dealing its d10 alone`() {
        // Given
        val fight = anArena(theRidingWarlock() to Square(5, 5), aGoblin(hp = 20) to Square(5, 0))
        val expected = listOf(Occurrence.Own(DndEvent.Damaged(GOBLIN, 7, false, false, DamageType.Force)))

        // When
        val actual = fight.hitWith(CAST_ELDRITCH_BLAST, 7)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `poison spray reaches a goblin 90 feet off at level 2`() {
        // Given
        val expected = true

        // When
        val actual = blastedFrom(90, poisonSpray = true).offers(CAST_POISON_SPRAY)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `poison spray reaches no goblin 95 feet off at level 2`() {
        // Given
        val expected = false

        // When
        val actual = blastedFrom(95, poisonSpray = true).offers(CAST_POISON_SPRAY)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `with no poison spray eldritch blast's hit adds the warlock's charisma`() {
        // Given
        val fight = anArena(theRidingWarlock(poisonSpray = false) to Square(5, 5), aGoblin(hp = 20) to Square(5, 0))
        val expected = listOf(Occurrence.Own(DndEvent.Damaged(GOBLIN, 10, false, false, DamageType.Force)))

        // When
        val actual = fight.hitWith(CAST_ELDRITCH_BLAST, 7)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `with no poison spray eldritch blast reaches a goblin 175 feet off`() {
        // Given
        val expected = true

        // When
        val actual = blastedFrom(175, poisonSpray = false).offers(CAST_ELDRITCH_BLAST)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `with no poison spray eldritch blast reaches no goblin 185 feet off`() {
        // Given
        val expected = false

        // When
        val actual = blastedFrom(185, poisonSpray = false).offers(CAST_ELDRITCH_BLAST)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `at level 5 eldritch blast's two beams tie chill touch's 2d10, so the riders go to the blast known first`() {
        // Given
        val expected = true

        // When
        val actual = reachingFromLevelFive(listOf(ELDRITCH_BLAST, CHILL_TOUCH)).offers(CAST_ELDRITCH_BLAST)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `at level 5 with chill touch known first the riders go to its touch, and eldritch blast stays at 120 feet`() {
        // Given
        val expected = false

        // When
        val actual = reachingFromLevelFive(listOf(CHILL_TOUCH, ELDRITCH_BLAST)).offers(CAST_ELDRITCH_BLAST)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `chill touch the riders go to still reaches only a goblin beside the warlock`() {
        // Given
        val expected = false

        // When
        val warlock = aWarlock(aWarlockBuild(level = 5, cantrips = listOf(CHILL_TOUCH, ELDRITCH_BLAST), riding = true))
        val actual = theCompanionAmong(warlock, aGoblin() to Square(5, 3)).offers(CAST_CHILL_TOUCH)

        // Then
        assertEquals(expected, actual)
    }
}

/** A level 5 warlock riding, knowing [cantrips], and a goblin 200 feet off, in reach of 270 feet but not of 120. */
private fun reachingFromLevelFive(cantrips: List<ListedSpell>) = theCompanionAmong(
    aWarlock(aWarlockBuild(level = 5, cantrips = cantrips, riding = true)), aGoblin() to Square(5, 45), terrain = openGround(60, 60),
)
