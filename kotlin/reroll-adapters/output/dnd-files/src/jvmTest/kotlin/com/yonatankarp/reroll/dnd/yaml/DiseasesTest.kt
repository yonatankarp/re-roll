package com.yonatankarp.reroll.dnd.yaml

import com.yonatankarp.reroll.dnd.ability.Ability
import com.yonatankarp.reroll.dnd.check.Dc
import com.yonatankarp.reroll.dnd.damage.DamageType
import com.yonatankarp.reroll.dnd.dice.DiceExpression
import com.yonatankarp.reroll.dnd.disease.Disease
import com.yonatankarp.reroll.dnd.monster.Monster
import com.yonatankarp.reroll.kernel.content.ContentId
import com.yonatankarp.reroll.yaml.plugin.NotPlayedYet
import kotlin.test.Test
import kotlin.test.assertEquals

private const val FILE = "diseases/d.yaml"

private const val ID = "a:disease/d"

private val AN_ID = requireNotNull(ContentId.parse(ID))

/** The disease a:disease/d, with [keys] as written beside its name, source and text. */
private fun aDisease(keys: String = "") = "{ id: '$ID', name: D, source: Test, text: T${if (keys.isEmpty()) "" else ", $keys"} }"

private fun diseaseOf(keys: String) = readOf<DiseaseEntry>(FILE, ID, aDisease(keys))

private fun con(dc: Int) = Disease.Save(Ability.Constitution, Dc.of(dc))

// A disease: who catches it and how, when its symptoms set in and what they are, and the save that fights it off; what
// the rules do not play of it is told, and an older edition's reprint is read as reference only.
class DiseasesTest {
    @Test
    fun `a disease written with nothing of its own is caught outright by anyone, sets in at once with no symptoms and is never fought`() {
        // Given
        val expected = Disease(AN_ID, null, emptySet(), null, 0, Disease.Symptoms(), null)

        // When
        val actual = diseaseOf("").disease

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a disease reads who catches it, the species spared, its save, its onset, its symptoms and its fight`() {
        // Given
        val expected = Disease(
            AN_ID, setOf(Monster.CreatureType.Beast, Monster.CreatureType.Humanoid), setOf("gnome"), con(11), 1,
            Disease.Symptoms(exhaustion = 1, blinded = true, halfHitDice = true, holdsExhaustion = true, noRestHealing = true, keepExhaustion = true),
            Disease.Fight(con(13), failExhaustion = true, successLessens = true, cureAt = 3, streak = true, cureAtZero = true),
        )

        // When
        val actual = diseaseOf(
            "creatureTypes: [beast, humanoid], immuneSpecies: [gnome], catch: { ability: con, dc: 11 }, onsetRests: 1, " +
                "symptoms: { exhaustion: 1, blinded: true, halfHitDice: true, holdsExhaustion: true, noRestHealing: true, keepExhaustion: true }, " +
                "fight: { ability: con, dc: 13, failExhaustion: true, successLessens: true, cureAt: 3, streak: true, cureAtZero: true }",
        ).disease

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a Long Rest that heals nothing and one that keeps the Exhaustion are read apart`() {
        // Given
        val expected = listOf(Disease.Symptoms(noRestHealing = true), Disease.Symptoms(keepExhaustion = true))

        // When
        val actual = listOf("noRestHealing", "keepExhaustion").map { diseaseOf("symptoms: { $it: true }").disease.symptoms }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a disease's fits of laughter read their save and their damage`() {
        // Given
        val expected = Disease.Symptoms(laughter = Disease.Laughter(con(13), DiceExpression.of("1d10"), DamageType.Psychic))

        // When
        val actual = diseaseOf("symptoms: { laughter: { ability: con, dc: 13, damage: { amount: { dice: 1d10 }, type: psychic } } }").disease.symptoms

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a disease's onset may be dice, rolled as it is caught`() {
        // Given
        val expected = Disease(AN_ID, null, emptySet(), null, 0, Disease.Symptoms(), null, DiceExpression.of("1d4"))

        // When
        val actual = diseaseOf("onsetDice: 1d4").disease

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the sight penalty, the falling DC and the curing spells are told`() {
        // Given
        val expected = listOf("symptoms.sightPenalty", "fight.dcDrop", "cureSpells").map { NotPlayedYet(it, it.substringAfter('.')) }

        // When
        val actual = diseaseOf("symptoms: { sightPenalty: 1 }, fight: { ability: con, dc: 13, dcDrop: 1 }, cureSpells: true").notPlayed

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an older edition's disease that reprints one is read as reference, told whole and not played`() {
        // Given
        val expected = listOf(NotPlayedYet("", "reprint"))

        // When
        val actual = readOf<UnplayedEntry>(
            FILE, ID, aDisease("reprint: 'a:disease/new', catch: { ability: con, dc: 11 }, sightPenalty: true, fight: { dcDrop: 1 }"),
        ).notPlayed

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a disease's onset, Exhaustion and cure are counted, and its flags written only as true`() {
        // Given
        val expected = listOf(
            "0.onsetRests: must be at least 0",
            "0.symptoms.exhaustion: must be at least 0",
            "0.symptoms.blinded: not written in any way allowed here",
            "0.fight.cureAt: must be at least 1",
        )

        // When
        val actual = toldOf(
            FILE, aDisease("onsetRests: -1, symptoms: { exhaustion: -1, blinded: false }, fight: { ability: con, dc: 11, cureAt: 0 }"),
        )

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a disease's creature types and saves are words the rules know`() {
        // Given
        val expected = listOf(
            "0.creatureTypes.0: must be one of ${Words.creatureTypes.keys.joinToString(", ") { "\"$it\"" }}",
            "0.catch.ability: must be one of \"str\", \"dex\", \"con\", \"int\", \"wis\", \"cha\"",
            "0.fight.dc: must be at least 1",
        )

        // When
        val actual = toldOf(FILE, aDisease("creatureTypes: [ooze-ish], catch: { ability: luck, dc: 11 }, fight: { ability: con, dc: 0 }"))

        // Then
        assertEquals(expected, actual)
    }
}
