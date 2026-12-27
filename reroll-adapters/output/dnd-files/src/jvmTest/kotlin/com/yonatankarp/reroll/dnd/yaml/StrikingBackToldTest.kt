package com.yonatankarp.reroll.dnd.yaml

import com.yonatankarp.reroll.dnd.damage.DamageType
import com.yonatankarp.reroll.dnd.dice.DiceExpression
import com.yonatankarp.reroll.dnd.dice.Die
import com.yonatankarp.reroll.dnd.feature.Passive
import com.yonatankarp.reroll.dnd.feature.Pool
import com.yonatankarp.reroll.yaml.plugin.NotPlayedYet
import kotlin.test.Test
import kotlin.test.assertEquals

// A feature's Reaction on taking damage strikes back at the creature that dealt it, and that creature alone (#310); one
// on damage about to land is told. A stat block's Reaction on being damaged or hit is left out: none reads such a
// trigger yet (#347). A spell's plays, at that creature alone (SpellTriggerReadTest).
class StrikingBackToldTest {
    @Test
    fun `retaliation and storm's thunder play as striking back, nothing of them told`() {
        // Given
        val thunder = Passive.StrikeBack.Does.Damage(DiceExpression(1, Die.D8), DamageType.Thunder)
        val expected = listOf(
            listOf<Passive>(Passive.StrikeBack(null, 5, seen = false, Passive.StrikeBack.Does.Attack)) to emptyList<NotPlayedYet>(),
            listOf<Passive>(Passive.StrikeBack(Pool.of("giant-ancestry"), 60, seen = false, thunder)) to emptyList(),
        )

        // When
        val actual = listOf("srd52:feature/retaliation", "srd52:feature/goliath-storm-giant-ancestry")
            .map { shipped<FeatureEntry>(it) }.map { it.passives to it.notPlayed }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `stone's endurance, which lessens damage about to land, is told by its trigger`() {
        // Given
        val expected = emptyList<Passive>() to NotPlayedYet("activations.0.trigger", "trigger")

        // When
        val actual = shipped<FeatureEntry>("srd52:feature/goliath-stone-giant-ancestry").let { it.passives to it.notPlayed.first() }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the pirate captain's riposte is not among the actions it plays`() {
        // Given
        val expected = false

        // When
        val actual = "Riposte" in shipped<MonsterEntry>("srd52:monster/pirate-captain").monster.actions.map { it.name }

        // Then
        assertEquals(expected, actual)
    }
}
