package com.yonatankarp.reroll.dnd.rulebook

import com.yonatankarp.reroll.dnd.system.Rulebook
import com.yonatankarp.reroll.dnd.yaml.aStatBlock
import com.yonatankarp.reroll.kernel.encounter.Encounter
import kotlin.test.Test
import kotlin.test.assertEquals

private const val WARRIOR = "{ monster: 'srd52:monster/goblin-warrior' }"

/** What the story does when the party loses a fight, as the encounters below write it. */
private const val IF_LOST = "onDefeat: [{ kind: setFlag, flag: lost }]"

// A fight for those the story set apart may be lost with the player's character alive elsewhere, so an encounter marked
// for them must say what happens if they lose, or the run does not play; an unmarked one needs not.
class ApartWithoutDefeatTest {
    @Test
    fun `a fight for those set apart that says nothing of their losing it keeps the run from playing`() {
        // Given
        val files = mapOf("encounters.yaml" to fileOf("{ id: vault, monsters: [$WARRIOR], apart: true }"))
        val expected = listOf<Assembled.Finding>(Assembled.Finding.ApartWithoutDefeat(Encounter.Id("vault")))

        // When
        val actual = findingsWith(files)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a fight for those set apart that says what happens if they lose plays`() {
        // Given
        val files = mapOf("encounters.yaml" to fileOf("{ id: vault, monsters: [$WARRIOR], apart: true, $IF_LOST }"))
        val expected = emptyList<Assembled.Finding>()

        // When
        val actual = findingsWith(files)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a fight not marked that says nothing of losing it plays`() {
        // Given
        val files = mapOf("encounters.yaml" to fileOf("{ id: road, monsters: [$WARRIOR] }"))
        val expected = emptyList<Assembled.Finding>()

        // When
        val actual = findingsWith(files)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a fight for those set apart that says nothing of their losing it is told beside what the rules find wrong, with no hero to play`() {
        // Given
        val alone = "id: a\nkind: adventure\nversion: 1.0.0\nsdk: ^1\nsystem: dnd5.5e@^1\ndistribution: shipped\n"
        val files = mapOf(
            "plugin.yaml" to alone,
            "monsters/m.yaml" to fileOf(aStatBlock()),
            "encounters.yaml" to fileOf("{ id: vault, monsters: [{ monster: 'a:monster/x' }], apart: true }"),
        )
        val expected = listOf(Assembled.Finding.ApartWithoutDefeat(Encounter.Id("vault")), Assembled.Finding.OfTheRules(Rulebook.Finding.NoPregen))

        // When
        val actual = findingsWith(files)

        // Then
        assertEquals(expected, actual)
    }
}
