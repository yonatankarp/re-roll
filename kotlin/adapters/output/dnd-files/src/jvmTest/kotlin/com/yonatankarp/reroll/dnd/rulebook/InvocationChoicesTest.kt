package com.yonatankarp.reroll.dnd.rulebook

import com.yonatankarp.reroll.dnd.character.CharacterClass
import com.yonatankarp.reroll.dnd.character.classId
import com.yonatankarp.reroll.dnd.progression.Level
import kotlin.test.Test
import kotlin.test.assertEquals

// What a level gaining Eldritch Invocations asks, and what taking one, or picking a variant, asks besides; of the
// spells asked, those of the adventure a, beside the shipped ones the run holds too.
class InvocationChoicesTest {
    private val features = fileOf(
        "{ id: 'a:feature/c-one', name: One, text: T, automation: full, prerequisite: { level: 2 } }",
        "{ id: 'a:feature/c-granted', name: Granted, text: T, automation: full }",
        "{ id: 'a:feature/c-tome', name: Tome, text: T, automation: full, choices: [" +
            "{ kind: spells, id: tome-cantrips, count: 3, maxLevel: 0 }, " +
            "{ kind: spells, id: tome-rituals, count: 2, maxLevel: 1, ritual: true }] }",
        "{ id: 'a:feature/c-options', name: Options, text: T, automation: full }",
        "{ id: 'a:feature/other-x', name: Other, text: T, automation: full }",
        "{ id: 'a:feature/order', name: Order, text: T, automation: full, variants: [" +
            "{ id: magician, name: Magician, choices: [{ kind: spells, id: cantrip, count: 1, maxLevel: 0, list: 'a:class/c' }] }, " +
            "{ id: warden, name: Warden }] }",
    )

    private fun spell(id: String, name: String, level: Int, classes: String, ritual: Boolean = false) =
        "{ id: 'a:spell/$id', name: $name, level: $level, school: evocation, classes: [$classes], castingTime: Action, " +
            "ritual: $ritual, range: 60 feet, components: V, duration: instantaneous, text: T, automation: full }"

    private val spells = fileOf(
        spell("a-bolt", "Bolt", 0, "'a:class/c'"),
        spell("b-spark", "Spark", 0, "'a:class/other'"),
        spell("c-bolt", "Bolt", 0, "'a:class/other'"),
        spell("alarm", "Alarm", 1, "'a:class/other'", ritual = true),
        spell("shield", "Shield", 1, "'a:class/c'"),
        spell("augury", "Augury", 2, "'a:class/other'", ritual = true),
    )

    private val firstLevel = "[{ level: 1, grants: ['a:feature/c-granted', 'a:feature/order'], " +
        "scaling: { weaponMastery: 1, eldritchInvocations: 1, cantrips: 1 } }]"

    private val asked: List<CharacterClass.Choice> by lazy {
        val rulebook = rulebookWith(
            mapOf("classes/c.yaml" to fileOf(aClass(firstLevel), aClass("[{ level: 1 }]").replace("a:class/c", "a:class/other")), "features/f.yaml" to features, "spells/s.yaml" to spells),
        )
        requireNotNull(rulebook.characterClass(classId("a:class/c"))).choicesAt(Level.of(1))
    }

    private val invocations get() = asked.filterIsInstance<CharacterClass.Choice.Invocations>().single()

    private fun spellsOf(choice: CharacterClass.Choice) = listOf(choice).filterIsInstance<CharacterClass.Choice.SpellsFrom>().single().let { asks ->
        asks.id to asks.from.map { it.id.toString() }.filter { it.startsWith("a:") }
    }

    @Test
    fun `a level gaining invocations asks for them after the weapons it masters and before its cantrips`() {
        // Given
        val expected = listOf("Skills", "WeaponMastery", "Invocations", "Cantrips", "Variant")

        // When
        val actual = asked.map { it::class.simpleName }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the invocations are the class's own features no level grants, but its list of options, in the content's order`() {
        // Given
        val expected = listOf("a:feature/c-one", "a:feature/c-tome")

        // When
        val actual = invocations.from.map { it.feature.id.toString() }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an invocation's cantrips are of every class's list, the first of each name`() {
        // Given
        val expected = "eldritch-invocations:a:feature/c-tome-tome-cantrips" to listOf("a:spell/a-bolt", "a:spell/b-spark")

        // When
        val actual = spellsOf(invocations.from.last().asks.first())

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an invocation's rituals are spells up to its level with the ritual tag`() {
        // Given
        val expected = "eldritch-invocations:a:feature/c-tome-tome-rituals" to listOf("a:spell/alarm")

        // When
        val actual = spellsOf(invocations.from.last().asks.last())

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a variant's cantrip is of its class's list, told apart by the variant`() {
        // Given
        val expected = mapOf("Magician" to listOf("variant:a:feature/order:magician-cantrip" to listOf("a:spell/a-bolt")))

        // When
        val actual = asked.filterIsInstance<CharacterClass.Choice.Variant>().single().asks
            .entries.associate { (variant, asks) -> variant.name to asks.map(::spellsOf) }

        // Then
        assertEquals(expected, actual)
    }
}
