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

private fun con(dc: Int) = Disease.Save(Ability.Constitution, Dc.of(dc))

private fun srd(name: String) = requireNotNull(ContentId.parse("srd52:disease/$name"))

private val HUMANOIDS = setOf(Monster.CreatureType.Humanoid)

// The SRD 5.2.1's example contagions as srd52 ships them, each as printed, its 1d4 days played as 1d4 Long Rests.

private val D4 = DiceExpression.of("1d4")
class SrdDiseasesTest {
    @Test
    fun `Cackle Fever spares gnomes, is caught outright from a tainted potion, holds its Exhaustion, laughs at damage, and ends after three DC 13 successes`() {
        // Given
        val expected = Disease(
            srd("cackle-fever"), HUMANOIDS, setOf("gnome"), null, 0, Disease.Symptoms(
                exhaustion = 1, holdsExhaustion = true, laughter = Disease.Laughter(con(13), DiceExpression.of("1d10"), DamageType.Psychic),
            ),
            Disease.Fight(con(13), cureAt = 3),
            onsetDice = D4,
        )

        // When
        val actual = shipped<DiseaseEntry>("srd52:disease/cackle-fever").disease

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `Sewer Plague is caught on a DC 11 save, tires and halves Hit Dice, and each DC 11 save tires or rests until no Exhaustion is left`() {
        // Given
        val expected = Disease(
            srd("sewer-plague"), HUMANOIDS, emptySet(), con(11), 0, Disease.Symptoms(exhaustion = 1, halfHitDice = true, noRestHealing = true, keepExhaustion = true),
            Disease.Fight(con(11), failExhaustion = true, successLessens = true, cureAtZero = true), onsetDice = D4,
        )

        // When
        val actual = shipped<DiseaseEntry>("srd52:disease/sewer-plague").disease

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `Sight Rot is a Beast's or Humanoid's, caught on a DC 15 save, and blinds at once until magic ends it`() {
        // Given
        val expected = Disease(
            srd("sight-rot"), setOf(Monster.CreatureType.Beast, Monster.CreatureType.Humanoid), emptySet(), con(15), 0,
            Disease.Symptoms(blinded = true), null,
        )

        // When
        val actual = shipped<DiseaseEntry>("srd52:disease/sight-rot").disease

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `what the rules do not play of each is told`() {
        // Given
        val expected = listOf(
            emptyList(),
            emptyList(),
            listOf(NotPlayedYet("cureSpells", "cureSpells")),
        )

        // When
        val actual = listOf("cackle-fever", "sewer-plague", "sight-rot").map { shipped<DiseaseEntry>("srd52:disease/$it").notPlayed }

        // Then
        assertEquals(expected, actual)
    }
}
