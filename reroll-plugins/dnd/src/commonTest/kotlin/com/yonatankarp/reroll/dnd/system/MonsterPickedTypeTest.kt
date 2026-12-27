package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.damage.DamageType
import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.dnd.state.Actor
import kotlin.test.Test
import kotlin.test.assertEquals

// A stat block's damage printed with `types`: on each hit its creature deals the one its target takes the most from,
// vulnerable before undefended before resisted and vulnerable both before resisted
// before immune, the first written of equals; nobody is asked, and the
// pick draws no dice. A goblin warrior made up with a Scimitar of 1d6 + 2 Radiant or Slashing (Radiant written first),
// on 5,5, hits a goblin warrior made up with defences on 5,4 at 10 Hit Points, its d6 showing 4.

private val PICKS_ITS_TYPE = testMonster("radiant-or-slashing")

private fun aDefendedGoblin(name: String) = aGoblin(hp = 10, statBlock = testMonster(name))

private fun picking(target: Actor) =
    anArena(aGoblin(GOBLIN_2, statBlock = PICKS_ITS_TYPE) to Square(5, 5), target to Square(5, 4))

private fun slashAt(target: Actor, vararg faces: Int) = dealtIn(picking(target), GOBLIN_2, SCIMITAR, GOBLIN, *faces)

private fun likelyAt(target: Actor): Double {
    val fight = picking(target)
    val goblin = fight.actors.getValue(GOBLIN_2)
    val scimitar = goblin.knownActions(ARENA_RULEBOOK).single { it.id == SCIMITAR }
    return fight.likelyDamage(goblin, fight.actors.getValue(GOBLIN), scimitar, ARENA_RULEBOOK, Reckoning.Sure)
}

class MonsterPickedTypeTest {
    @Test
    fun `a target with no defences takes the type written first, and the hit draws only its own die`() {
        // Given
        val expected = Dealt(listOf(damagedBy(GOBLIN, 6, DamageType.Radiant)), listOf(4))

        // When
        val actual = slashAt(aGoblin(), 4, 6)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a target immune to the first type takes the second`() {
        // Given
        val expected = listOf(damagedBy(GOBLIN, 6, DamageType.Slashing))

        // When
        val actual = slashAt(aDefendedGoblin("radiant-immune"), 4).events

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a target resisting the first type takes the second`() {
        // Given
        val expected = listOf(damagedBy(GOBLIN, 6, DamageType.Slashing))

        // When
        val actual = slashAt(aDefendedGoblin("radiant-resistant"), 4).events

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a target immune to one type and resisting the other takes the resisted one, halved`() {
        // Given
        val expected = listOf(damagedBy(GOBLIN, 3, DamageType.Slashing))

        // When
        val actual = slashAt(aDefendedGoblin("radiant-immune-slash-resistant"), 4).events

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a target vulnerable to the second type takes it doubled over the first it has no defence against`() {
        // Given
        val expected = listOf(damagedBy(GOBLIN, 12, DamageType.Slashing), defeated(GOBLIN))

        // When
        val actual = slashAt(aDefendedGoblin("slash-vulnerable"), 4).events

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a target resisting both types takes the first written, halved`() {
        // Given
        val expected = listOf(damagedBy(GOBLIN, 3, DamageType.Radiant))

        // When
        val actual = slashAt(aDefendedGoblin("radiant-and-slash-resistant"), 4).events

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a target resisting both types and vulnerable to the second takes the second, halved then doubled`() {
        // Given
        val expected = listOf(damagedBy(GOBLIN, 6, DamageType.Slashing))

        // When
        val actual = slashAt(aDefendedGoblin("radiant-and-slash-resistant-slash-vulnerable"), 4).events

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a part of a fixed type beside the picked one is dealt as printed after it`() {
        // Given
        val fight = anArena(
            aGoblin(GOBLIN_2, statBlock = testMonster("radiant-or-slashing-and-poison")) to Square(5, 5),
            aDefendedGoblin("radiant-immune") to Square(5, 4),
        )
        val expected = listOf(damagedBy(GOBLIN, 6, DamageType.Slashing), damagedBy(GOBLIN, 3, DamageType.Poison))

        // When
        val actual = dealtIn(fight, GOBLIN_2, SCIMITAR, GOBLIN, 4, 3).events

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a part of picked types printed after a fixed one is picked as well`() {
        // Given
        val fight = anArena(
            aGoblin(GOBLIN_2, statBlock = testMonster("poison-and-radiant-or-slashing")) to Square(5, 5),
            aDefendedGoblin("radiant-immune") to Square(5, 4),
        )
        val expected = listOf(damagedBy(GOBLIN, 3, DamageType.Poison), damagedBy(GOBLIN, 6, DamageType.Slashing))

        // When
        val actual = dealtIn(fight, GOBLIN_2, SCIMITAR, GOBLIN, 3, 4).events

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the judge weighs the hit at a target immune to the first type as at one with no defences`() {
        // Given
        val expected = likelyAt(aGoblin())

        // When
        val actual = likelyAt(aDefendedGoblin("radiant-immune"))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a target resisting slashing only from nonmagical attacks counts as resisting it, so the type written first is dealt`() {
        // Given: radiant resisted outright and slashing only against nonmagical attacks, as the scimitar's is, 6 halved
        val expected = listOf(damagedBy(GOBLIN, 3, DamageType.Radiant))

        // When
        val actual = slashAt(aDefendedGoblin("radiant-resistant-nonmagical-slash-resistant"), 4).events

        // Then
        assertEquals(expected, actual)
    }
}
