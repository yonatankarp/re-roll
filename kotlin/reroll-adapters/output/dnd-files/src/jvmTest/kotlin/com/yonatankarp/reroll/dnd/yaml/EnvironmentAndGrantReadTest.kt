package com.yonatankarp.reroll.dnd.yaml

import com.yonatankarp.reroll.dnd.system.DndEffect
import com.yonatankarp.reroll.kernel.content.ContentId
import kotlin.test.Test
import kotlin.test.assertEquals

private fun id(text: String) = requireNotNull(ContentId.parse(text))

/** The adventure a, holding its own thin ice and blessing, whose choice has D&D do [name] with [args] as written. */
private fun doingWithItsOwn(name: String, args: String) = aShelf(
    mapOf(
        "scenes.yaml" to "- id: start\n  text: S\n  choices:\n    - label: L\n      effects:\n" +
            "        - { kind: system, effect: \"$name\", args: $args }\n        - { kind: goto, scene: end }\n" +
            "- id: end\n  text: E\n",
        "environmental-effects/e.yaml" to "- { id: 'a:environmental-effect/thin-ice', name: Thin Ice, source: Test, text: T }\n",
        "supernatural-gifts/g.yaml" to "- { id: 'a:supernatural-gift/blessing', name: Blessing, source: Test, text: T }\n",
    ),
)

// A scene's environment and a gift it grants, as a story writes them: no time spent unless written, and an option
// named. Each effect and option named must be in the content.
class EnvironmentAndGrantReadTest {
    @Test
    fun `an environment written with its effects alone spends no time in them`() {
        // Given
        val expected: List<DndEffect> = listOf(DndEffect.Environment(listOf(id("a:environmental-effect/thin-ice"))))

        // When
        val actual = doingWithItsOwn("dnd5.5e:environment", "{ effects: ['a:environmental-effect/thin-ice'] }").parts().effects

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an environment reads its hours and minutes`() {
        // Given
        val expected: List<DndEffect> = listOf(DndEffect.Environment(emptyList(), hours = 8, minutes = 30))

        // When
        val actual = doing("dnd5.5e:environment", "{ effects: [], hours: 8, minutes: 30 }").parts().effects

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an environment's effects, hours and minutes written wrong are told at their places`() {
        // Given
        val expected = listOf(
            "dnd5.5e:environment.effects.0: must look like plugin:kind/name",
            "dnd5.5e:environment.hours: must be at least 0",
            "dnd5.5e:environment.minutes: must be a whole number",
            "dnd5.5e:environment: unknown key \"days\"",
        )

        // When
        val actual = doing("dnd5.5e:environment", "{ effects: [x], hours: -1, minutes: 1.5, days: 1 }").told()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an environment names its effects`() {
        // Given
        val expected = listOf("dnd5.5e:environment.effects: missing, expected a list")

        // When
        val actual = doing("dnd5.5e:environment", "{ hours: 1 }").told()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a grant names the option the player's character gains`() {
        // Given
        val expected: List<DndEffect> = listOf(DndEffect.GrantOption(id("a:supernatural-gift/blessing")))

        // When
        val actual = doingWithItsOwn("dnd5.5e:grantOption", "{ option: 'a:supernatural-gift/blessing' }").parts().effects

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a choice among options and a grant to the whole party are not played yet`() {
        // Given
        val expected = listOf(
            "dnd5.5e:grantOption.from: not written in any way allowed here",
            "dnd5.5e:grantOption.party: not written in any way allowed here",
        )

        // When
        val actual = doing(
            "dnd5.5e:grantOption",
            "{ option: 'srd52:supernatural-gift/blessing', from: ['srd52:supernatural-gift/charm'], party: true }",
        ).told()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an environment naming an effect the content does not hold is refused`() {
        // Given
        val expected = listOf("unknown reference \"a:environmental-effect/fog\"")

        // When
        val actual = doingWithItsOwn("dnd5.5e:environment", "{ effects: ['a:environmental-effect/fog'] }").told()

        // Then
        assertEquals(expected, actual)
    }
}
