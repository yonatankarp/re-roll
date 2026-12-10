package com.yonatankarp.reroll.dnd.yaml

import com.yonatankarp.reroll.yaml.plugin.NotPlayedYet
import kotlin.test.Test
import kotlin.test.assertEquals

// What a feature taken as a class's option reads besides: what a character needs to take it, whether its content only
// tells what it does, and the spells taking it, or picking one of its variants, asks for.
class FeatureOptionsReadTest {
    private val SpellChoice.seen get() = listOf(id, count, most.value, list?.toString(), ritual)

    private val VariantChoice.seen
        get() = when (this) {
            is SpellChoice -> seen
            is VariantChoice.FightingStyle -> listOf("fighting style", id)
        }

    @Test
    fun `a prerequisite is read as a class level, features taken and a kind of cantrip known`() {
        // Given
        val expected = listOf(5, setOf("a:feature/y"), "Attack")

        // When
        val actual = aFeatureWith("prerequisite: { level: 5, features: ['a:feature/y'], cantrip: attack }").prerequisite
            .let { listOf(it.level?.value, it.features.map { id -> id.content.toString() }.toSet(), it.cantrip?.name) }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a prerequisite of a cantrip that deals damage is read so`() {
        // Given
        val expected = "Damage"

        // When
        val actual = aFeatureWith("prerequisite: { level: 2, cantrip: damage }").prerequisite.cantrip?.name

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a feature with no prerequisite needs nothing`() {
        // Given
        val expected = listOf(null, emptySet<String>(), null)

        // When
        val actual = aFeatureWith("passives: []").prerequisite
            .let { listOf(it.level?.value, it.features.map { id -> id.content.toString() }.toSet(), it.cantrip?.name) }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a feature whose automation is text only tells what it does`() {
        // Given
        val expected = listOf(true, false)

        // When
        val actual = listOf("text", "partial").map { automation ->
            readOf<FeatureEntry>("features/f.yaml", "a:feature/x", "{ id: 'a:feature/x', name: X, text: T, automation: $automation }").tells
        }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the spells taking a feature asks are read with their list, highest level and ritual tag`() {
        // Given
        val expected = listOf(listOf("tome-rituals", 2, 1, null, true), listOf("own", 1, 0, "a:class/c", false))

        // When
        val actual = aFeatureWith(
            "choices: [{ kind: spells, id: tome-rituals, count: 2, maxLevel: 1, ritual: true, swap: shortRest }, " +
                "{ kind: spells, id: own, count: 1, maxLevel: 0, list: 'a:class/c' }]",
        ).asks.map { it.seen }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `picks changed after a rest are told and the spells still asked`() {
        // Given
        val expected = listOf(NotPlayedYet("choices.0.swap", "swap"))

        // When
        val actual = aFeatureWith("choices: [{ kind: spells, id: s, count: 3, maxLevel: 0, swap: shortRest }]").notPlayed

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `spells naming the ability they are cast with are asked and nothing is told`() {
        // Given
        val expected = listOf(listOf("cantrips", 2, 0, "a:class/c", false)) to emptyList<NotPlayedYet>()

        // When
        val actual = aFeatureWith("choices: [{ kind: spells, id: cantrips, count: 2, maxLevel: 0, list: 'a:class/c', ability: cha }]")
            .let { feature -> feature.asks.map { it.seen } to feature.notPlayed }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `spells naming no ability there is are a flaw`() {
        // Given
        val expected = listOf("0.choices.0.ability: Invalid option: expected one of \"str\"|\"dex\"|\"con\"|\"int\"|\"wis\"|\"cha\"")

        // When
        val actual = toldOfAFeatureWith("choices: [{ kind: spells, id: cantrips, count: 2, maxLevel: 0, ability: luck }]")

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `spells asked of one school are told and not asked`() {
        // Given
        val expected = emptyList<SpellChoice>() to listOf(NotPlayedYet("choices.0.schools", "schools"))

        // When
        val actual = aFeatureWith("choices: [{ kind: spells, id: s, count: 1, maxLevel: 1, schools: [evocation] }]")
            .let { it.asks to it.notPlayed }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `any other kind of choice is told and not asked`() {
        // Given
        val expected = emptyList<SpellChoice>() to listOf(NotPlayedYet("choices.0", "feat"))

        // When
        val actual = aFeatureWith("choices: [{ kind: feat, id: lesson, category: origin }]").let { it.asks to it.notPlayed }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `what picking a variant asks is read by the variant's id`() {
        // Given
        val expected = mapOf("one" to listOf(listOf("cantrip", 1, 0, "a:class/c", false)), "two" to emptyList())

        // When
        val actual = aFeatureWith(
            "variants: [{ id: one, name: One, choices: [{ kind: spells, id: cantrip, count: 1, maxLevel: 0, list: 'a:class/c' }] }, " +
                "{ id: two, name: Two }]",
        ).variantAsks.mapValues { (_, asks) -> asks.map { it.seen } }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a fighting style feat a variant asks for is read by its id, in the order written among its spells`() {
        // Given
        val expected = mapOf(
            "feat" to listOf(listOf("fighting style", "style"), listOf("cantrip", 1, 0, null, false)),
            "warrior" to listOf(listOf("cantrips", 2, 0, "a:class/c", false), listOf("fighting style", "late-style")),
        )

        // When
        val actual = aFeatureWith(
            "variants: [{ id: feat, name: Feat, choices: [{ kind: feat, id: style, category: fightingStyle }, " +
                "{ kind: spells, id: cantrip, count: 1, maxLevel: 0 }] }, " +
                "{ id: warrior, name: Warrior, choices: [{ kind: spells, id: cantrips, count: 2, maxLevel: 0, list: 'a:class/c' }, " +
                "{ kind: feat, id: late-style, category: fightingStyle }] }]",
        ).variantAsks.mapValues { (_, asks) -> asks.map { it.seen } }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a feat of another category a variant asks for is told and not asked`() {
        // Given
        val expected = mapOf("one" to emptyList<List<Any?>>()) to listOf(NotPlayedYet("variants.0.choices.0.category", "general"))

        // When
        val actual = aFeatureWith("variants: [{ id: one, name: One, choices: [{ kind: feat, id: boon, category: general }] }]")
            .let { feature -> feature.variantAsks.mapValues { (_, asks) -> asks.map { it.seen } } to feature.notPlayed }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a feat a variant asks for without its category is a flaw`() {
        // Given
        val expected = listOf(
            "0.variants.0.choices.0.category: Invalid option: expected one of \"fightingStyle\"|\"origin\"|\"general\"|\"epicBoon\"|\"darkGift\"",
        )

        // When
        val actual = toldOfAFeatureWith("variants: [{ id: one, name: One, choices: [{ kind: feat, id: style }] }]")

        // Then
        assertEquals(expected, actual)
    }
}
