package com.yonatankarp.reroll.dnd.yaml

import com.yonatankarp.reroll.dnd.ability.Ability
import com.yonatankarp.reroll.dnd.ability.Skill
import com.yonatankarp.reroll.dnd.check.Dc
import com.yonatankarp.reroll.dnd.check.DndCheck
import com.yonatankarp.reroll.dnd.encounter.DndEncounter
import com.yonatankarp.reroll.kernel.content.ContentId
import com.yonatankarp.reroll.kernel.encounter.Encounter
import kotlin.test.Test
import kotlin.test.assertEquals

private const val WARRIOR = "{ monster: 'srd52:monster/goblin-warrior' }"

private const val MAP = "{ image: assets/m.webp, imageWidth: 800, imageHeight: 600, " +
    "crop: { x: 0, y: 0, width: 400, height: 300 }, columns: 4, rows: 3, walls: ['....', '....', '....'], " +
    "party: [[0, 0]], monsters: [[3, 2]] }"

// A part of a story the rules know of and cannot play at all, or with a piece whose absence would change a roll, a
// total or what is seen, is refused at the place of what is not played, so the adventure does not open until the rules
// play it. A piece that only takes away something apart, as a lair's actions, or that changes a roll only through what
// is told where it is written, as what a check acts on, is told at its place, and it opens. A fight in sunlight plays.
class StoryPartsNotPlayedTest {
    @Test
    fun `each effect the rules do not play yet is refused whole`() {
        // Given
        val names = listOf(
            "castBetween", "changeGear", "coat", "pickItemSkill", "replicate", "replicateMenu", "storeSpell",
            "study", "swap",
        )
        val expected = names.map { "dnd5.5e:$it: not written in any way allowed here" }

        // When
        val actual = names.flatMap { doing("dnd5.5e:$it", "{}").told() }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `whether the party understands a language is not played yet`() {
        // Given
        val expected = listOf("dnd5.5e:understands: not written in any way allowed here")

        // When
        val actual = asking("dnd5.5e:understands", "{ language: Common }").told()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a check with a tool is not played yet`() {
        // Given
        val expected = listOf("start.check: not written in any way allowed here")

        // When
        val actual = checking("{ tool: 'srd52:item/thieves-tools', dc: 12, needs: true }").told()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a check paired with another ability or made with a creature is not played yet`() {
        // Given
        val expected = listOf(
            "start.check.ability: not written in any way allowed here",
            "start.check.with: not written in any way allowed here",
        )

        // When
        val actual = checking("{ skill: athletics, ability: con, dc: 12 }").told() +
            checking("{ skill: persuasion, dc: 12, with: { hostile: true } }").told()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a check said to act on something is told at what it acts on and opens`() {
        // Given
        val expected = listOf("scenes.yaml start.check.about: about", "scenes.yaml start.check.about: about")

        // When
        val actual = checking("{ skill: sleightOfHand, dc: 12, about: [lock] }").toldNotPlayed() +
            checking("{ ability: str, dc: 12, about: [stuck, heavy] }").toldNotPlayed()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a check said to act on something plays as written`() {
        // Given
        val expected: List<DndCheck> = listOf(DndCheck.OfSkill(Skill.SleightOfHand, Dc.of(12)))

        // When
        val actual = checking("{ skill: sleightOfHand, dc: 12, about: [lock] }").parts().checks

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a check said to act on any of the things the content knows plays`() {
        // Given
        val obstacles = listOf(
            "lock", "stuck", "wall", "climb", "water", "gap", "trap", "heavy", "chase", "influence", "truth", "beast",
            "hidden", "lore", "way",
        )
        val expected: List<List<DndCheck>> = obstacles.map { listOf(DndCheck.OfAbility(Ability.Strength, Dc.of(12))) }

        // When
        val actual = obstacles.map { checking("{ ability: str, dc: 12, about: [$it] }").parts().checks }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a check said to act on something the content does not know is refused`() {
        // Given
        val expected = listOf("start.check: not written in any way allowed here")

        // When
        val actual = checking("{ ability: str, dc: 12, about: [door] }").told()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a check said to act on nothing is refused`() {
        // Given
        val expected = listOf("start.check.about: must list at least 1 item")

        // When
        val actual = checking("{ skill: athletics, dc: 12, about: [] }").told()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an encounter in sunlight tells nothing and opens`() {
        // Given
        val expected = emptyList<String>()

        // When
        val actual = fighting("{ id: e, monsters: [$WARRIOR], sunlight: true }").toldNotPlayed()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an encounter said not to be in sunlight is refused`() {
        // Given
        val expected = listOf("0.sunlight: not written in any way allowed here")

        // When
        val actual = fighting("{ id: e, monsters: [$WARRIOR], sunlight: false }").told()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an encounter in sunlight fields its monsters in sunlight with no map or loot`() {
        // Given
        val goblinWarrior = requireNotNull(ContentId.parse("srd52:monster/goblin-warrior"))
        val expected = listOf(listOf(Encounter.Id("e"), listOf(DndEncounter.Fielded(goblinWarrior, 1)), null, null, true))

        // When
        val actual = fighting("{ id: e, monsters: [$WARRIOR], sunlight: true }").parts().encounters
            .map { listOf(it.id, it.fielded, it.battlemap, it.loot, it.sunlight) }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a map's fixed lights under the sky in daylight are told`() {
        // Given
        val expected = listOf("encounters.yaml 0.battlemap: lights")

        // When
        val actual = fighting("{ id: e, monsters: [$WARRIOR], sunlight: true, battlemap: ${MAP.dropLast(2)}, lights: [{ at: [0, 0], bright: 5, dim: 5 }] } }")
            .toldNotPlayed()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a map's fixed lights out of the sun are not told`() {
        // Given
        val expected = emptyList<String>()

        // When
        val actual = fighting("{ id: e, monsters: [$WARRIOR], battlemap: ${MAP.dropLast(2)}, lights: [{ at: [0, 0], bright: 5, dim: 5 }] } }")
            .toldNotPlayed()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an encounter in a lair is told and opens, its lair's actions left off`() {
        // Given
        val expected = listOf("encounters.yaml 0.lair: lair")

        // When
        val actual = fighting("{ id: e, monsters: [$WARRIOR], lair: true }").toldNotPlayed()

        // Then
        assertEquals(expected, actual)
    }
}
