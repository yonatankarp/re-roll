package com.yonatankarp.reroll.dnd.yaml

import com.yonatankarp.reroll.dnd.ability.Ability
import com.yonatankarp.reroll.dnd.ability.Skill
import com.yonatankarp.reroll.dnd.check.Dc
import com.yonatankarp.reroll.dnd.check.DndCheck
import com.yonatankarp.reroll.kernel.content.ContentId
import kotlin.test.Test
import kotlin.test.assertEquals

/** The adventure a's own dungeon feature, a hidden door found with Perception. */
private val HIDDEN_DOOR = mapOf(
    "dungeon-features/f.yaml" to
        "- { id: 'a:dungeon-feature/hidden-door', name: Hidden Door, source: Test, text: T, check: { skill: perception, ability: wis } }\n",
)

// A scene's check is one of four shapes: with a skill, of an ability, of a dungeon feature, or with a tool. The first
// that reads well is taken; when none does, the one shape whose flaws leave it that shape is told them, and otherwise
// the check is told it is none.
class ChecksTest {
    @Test
    fun `a check with a skill is made against its dc`() {
        // Given
        val expected: List<DndCheck> = listOf(DndCheck.OfSkill(Skill.SleightOfHand, Dc.of(15)))

        // When
        val actual = checking("{ skill: sleightOfHand, dc: 15 }").parts().checks

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a plain check of an ability is made against its dc`() {
        // Given
        val expected: List<DndCheck> = listOf(DndCheck.OfAbility(Ability.Wisdom, Dc.of(8)))

        // When
        val actual = checking("{ ability: wis, dc: 8 }").parts().checks

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a check that is no shape at all is told so`() {
        // Given
        val expected = List(5) { "start.check: not written in any way allowed here" }

        // When
        val actual = listOf("{ skill: percept, dc: 12 }", "{ ability: dexterity, dc: 12 }", "{ dc: 12 }", "{}", "12")
            .flatMap { checking(it).told() }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a whole dc must be written`() {
        // Given
        val expected = List(2) { "start.check: not written in any way allowed here" }

        // When
        val actual = checking("{ skill: perception }").told() + checking("{ skill: perception, dc: 1.5 }").told()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a check of the one shape it can be is told its unknown keys`() {
        // Given
        val expected = listOf("start.check: unknown key \"zeta\"")

        // When
        val actual = checking("{ skill: perception, dc: 12, zeta: 1 }").told()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a check that could be either of two shapes but for its keys is told it is none`() {
        // Given
        val expected = listOf("start.check: not written in any way allowed here")

        // When
        val actual = checking("{ skill: perception, ability: str, dc: 12, zeta: 1 }").told()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a dc is 1 or more`() {
        // Given
        val expected = listOf(
            "start.check.dc: must be at least 1",
            "start.check.dc: must be at least 1",
        )

        // When
        val actual = checking("{ skill: perception, dc: 0 }").told() + checking("{ ability: dex, dc: -3 }").told()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a dungeon features check names the feature by its content id`() {
        // Given
        val expected = listOf("start.check.feature: must look like plugin:kind/name")

        // When
        val actual = checking("{ feature: x, dc: 12 }").told()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a check against a dungeon feature names the feature and the dc it is made against`() {
        // Given
        val expected: List<DndCheck> =
            listOf(DndCheck.AgainstFeature(requireNotNull(ContentId.parse("a:dungeon-feature/hidden-door")), Dc.of(18)))

        // When
        val actual = checking("{ feature: 'a:dungeon-feature/hidden-door', dc: 18 }", HIDDEN_DOOR).parts().checks

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a check against a dungeon feature needs a dc of 1 or more`() {
        // Given
        val expected = listOf("start.check.dc: must be at least 1")

        // When
        val actual = checking("{ feature: 'a:dungeon-feature/hidden-door', dc: 0 }", HIDDEN_DOOR).told()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a check against a dungeon feature the content does not hold is refused`() {
        // Given
        val expected = listOf("unknown reference \"a:dungeon-feature/hidden-door\"")

        // When
        val actual = checking("{ feature: 'a:dungeon-feature/hidden-door', dc: 12 }").told()

        // Then
        assertEquals(expected, actual)
    }
}
