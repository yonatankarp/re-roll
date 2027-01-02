package com.yonatankarp.reroll.dnd.yaml

import com.yonatankarp.reroll.dnd.ability.Ability
import com.yonatankarp.reroll.dnd.character.ACOLYTE
import com.yonatankarp.reroll.dnd.character.CRIMINAL
import com.yonatankarp.reroll.dnd.character.SAGE
import com.yonatankarp.reroll.dnd.character.SOLDIER
import com.yonatankarp.reroll.kernel.content.ContentId
import com.yonatankarp.reroll.yaml.plugin.NotPlayedYet
import kotlin.test.Test
import kotlin.test.assertEquals

// A background is read as the rules are tested with it: its abilities, three or all six, skills, feat and what it asks; its tool is kept by id, and one written as a name, as a kind to choose, is told.
class BackgroundsTest {
    private val file = "backgrounds/b.yaml"

    @Test
    fun `every background the srd ships gives the abilities skills and feat the rules are tested with`() {
        // Given
        val expected = listOf(SOLDIER, CRIMINAL, ACOLYTE, SAGE).map { Triple(it.abilities, it.skills, it.feat?.id.toString()) }

        // When
        val actual = listOf("soldier", "criminal", "acolyte", "sage").map { name ->
            val background = shipped<BackgroundEntry>("srd52:background/$name")
            Triple(background.abilities.toSet(), background.skills.toSet(), background.feat.toString())
        }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a backgrounds tool is kept by its id`() {
        // Given
        val expected = ContentId.parse("srd52:item/gaming-set")

        // When
        val actual = shipped<BackgroundEntry>("srd52:background/soldier").tool

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a backgrounds tool written as a kind to choose is told`() {
        // Given
        val expected = listOf(NotPlayedYet("tool", "tool"))

        // When
        val actual = readOf<BackgroundEntry>(
            file, "a:background/x",
            "{ id: 'a:background/x', name: X, abilities: [str, dex, con], skills: [], tool: Choose one kind of Gaming Set }",
        ).notPlayed

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a background whose increase goes to any ability is read with all six and told nothing`() {
        // Given
        val expected = Ability.entries to emptyList<NotPlayedYet>()

        // When
        val background = readOf<BackgroundEntry>(
            file, "a:background/x",
            "{ id: 'a:background/x', name: X, abilities: [str, dex, con, int, wis, cha], skills: [] }",
        )
        val actual = background.abilities to background.notPlayed

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a background of six abilities that lists one twice is refused`() {
        // Given
        val expected = listOf("0.abilities: not written in any way allowed here")

        // When
        val actual = toldOf(file, "{ id: 'a:background/x', name: X, abilities: [str, dex, con, int, wis, str], skills: [] }")

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a background asking for an origin feat is read with the question`() {
        // Given
        val expected = listOf("wanderer")

        // When
        val actual = readOf<BackgroundEntry>(
            file, "a:background/x",
            "{ id: 'a:background/x', name: X, abilities: [str, dex, con], skills: [], choices: [{ kind: feat, id: wanderer, category: origin }] }",
        ).questions.filterIsInstance<OriginQuestion.OriginFeat>().map { it.id }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a background allowing any origin feat in place of its own is read so`() {
        // Given
        val expected = true

        // When
        val actual = readOf<BackgroundEntry>(
            file, "a:background/x",
            "{ featOr: origin, id: 'a:background/x', name: X, abilities: [str, dex, con], skills: [], feat: 'srd52:feat/alert' }",
        ).anyOriginFeat

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a background asking for a feat beside its own, beside any origin feat, or twice is refused`() {
        // Given
        val asked = "{ kind: feat, id: wanderer, category: origin }"
        val table = listOf(
            "feat: 'srd52:feat/alert', choices: [$asked]",
            "featOr: origin, choices: [$asked]",
            "choices: [$asked, { kind: feat, id: drifter, category: origin }]",
        )
        val expected = table.map { listOf("0.choices: not written in any way allowed here") }

        // When
        val actual = table.map { keys ->
            toldOf(file, "{ id: 'a:background/x', name: X, abilities: [str, dex, con], skills: [], $keys }")
        }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a background names its feat, its tool and the options its choices offer`() {
        // Given
        val expected = listOf("srd52:feat/alert", "srd52:item/thieves-tools", "srd52:feature/elf-traits", "srd52:feature/dwarf-traits")

        // When
        val actual = readOf<BackgroundEntry>(
            file, "a:background/x",
            "{ id: 'a:background/x', name: X, abilities: [str, dex, con], skills: [], feat: 'srd52:feat/alert', tool: 'srd52:item/thieves-tools', " +
                "choices: [{ kind: option, id: o, count: 1, from: ['srd52:feature/elf-traits', 'srd52:feature/dwarf-traits'] }] }",
        ).references.map { it.toString() }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a feat of another category in place of its own is told`() {
        // Given
        val expected = listOf(NotPlayedYet("featOr", "darkGift"))

        // When
        val actual = readOf<BackgroundEntry>(file, "a:background/x", DARK_GIFT).notPlayed

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a choice of tools is told`() {
        // Given
        val expected = listOf(NotPlayedYet("choices.0", "tools"))

        // When
        val actual = readOf<BackgroundEntry>(file, "a:background/x", TOOLS).notPlayed

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a feat of another category in place of its own allows no origin feat and asks nothing`() {
        // Given
        val expected = false to emptyList<OriginQuestion>()

        // When
        val background = readOf<BackgroundEntry>(file, "a:background/x", DARK_GIFT)
        val actual = background.anyOriginFeat to background.questions

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a choice of tools asks nothing`() {
        // Given
        val expected = emptyList<OriginQuestion>()

        // When
        val actual = readOf<BackgroundEntry>(file, "a:background/x", TOOLS).questions

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a background of other than three or six abilities is refused`() {
        // Given
        val expected = listOf("0.abilities: not written in any way allowed here", "1.abilities: not written in any way allowed here")

        // When
        val actual = toldOf(
            file,
            "{ id: 'a:background/x', name: X, abilities: [str, dex], skills: [] }",
            "{ id: 'a:background/y', name: Y, abilities: [str, dex, con, int], skills: [] }",
        )

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a background that lists an ability twice is refused`() {
        // Given
        val expected = listOf("0.abilities: not written in any way allowed here")

        // When
        val actual = toldOf(file, "{ id: 'a:background/x', name: X, abilities: [str, dex, str], skills: [] }")

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a background of more than two skills is refused`() {
        // Given
        val expected = listOf("0.skills: not written in any way allowed here")

        // When
        val actual = toldOf(file, "{ id: 'a:background/x', name: X, abilities: [str, dex, con], skills: [arcana, history, stealth] }")

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a background without its abilities and skills is told both`() {
        // Given
        val expected = listOf(
            "0.abilities: missing, expected a list",
            "0.skills: missing, expected a list",
        )

        // When
        val actual = toldOf(file, "{ id: 'a:background/x', name: X }")

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an ability nobody knows is told once and not again as a count of abilities`() {
        // Given
        val expected = listOf("0.abilities.2: must be one of \"str\", \"dex\", \"con\", \"int\", \"wis\", \"cha\"")

        // When
        val actual = toldOf(file, "{ id: 'a:background/x', name: X, abilities: [str, dex, might], skills: [] }")

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an empty list of choices asks nothing and is not told`() {
        // Given
        val expected = emptyList<NotPlayedYet>()

        // When
        val actual = readOf<BackgroundEntry>(
            file, "a:background/x",
            "{ id: 'a:background/x', name: X, abilities: [str, dex, con], skills: [], choices: [] }",
        ).notPlayed

        // Then
        assertEquals(expected, actual)
    }

    private companion object {
        /** A background allowing a dark gift in place of its own feat, which is not played yet. */
        const val DARK_GIFT = "{ featOr: darkGift, id: 'a:background/x', name: X, abilities: [str, dex, con], skills: [] }"

        /** A background asking for a choice of tools, which is not played yet. */
        const val TOOLS = "{ id: 'a:background/x', name: X, abilities: [str, dex, con], skills: [], choices: [{ kind: tools }] }"
    }
}
