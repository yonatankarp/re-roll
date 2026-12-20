package com.yonatankarp.reroll.dnd.yaml

import com.yonatankarp.reroll.dnd.ability.Ability
import com.yonatankarp.reroll.dnd.check.Dc
import com.yonatankarp.reroll.dnd.damage.DamageType
import com.yonatankarp.reroll.dnd.dice.DiceExpression
import com.yonatankarp.reroll.dnd.system.DndEffect
import com.yonatankarp.reroll.dnd.system.DndEffect.SceneDamage
import kotlin.test.Test
import kotlin.test.assertEquals

// A trap's or a hazard's damage as a story writes it: no bonus, one hit and the player's character unless written, and
// half the damage on a save's success unless it says none.
class SceneDamageReadTest {
    @Test
    fun `damage written with its dice and type alone hits the player once with no bonus and no save`() {
        // Given
        val expected: List<DndEffect> =
            listOf(SceneDamage(DiceExpression.of("1d6"), 0, SceneDamage.Hits.Fixed(1), DamageType.Fire, SceneDamage.Whom.Player, null))

        // When
        val actual = doing("dnd5.5e:sceneDamage", "{ dice: 1d6, type: fire }").parts().effects

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `damage reads its bonus, its hits as a number, the whole party and its save`() {
        // Given
        val expected: List<DndEffect> = listOf(
            SceneDamage(
                DiceExpression.of("5d8"), -2, SceneDamage.Hits.Fixed(3), DamageType.Force, SceneDamage.Whom.Party,
                SceneDamage.Save(Ability.Constitution, Dc.of(12), half = true),
            ),
        )

        // When
        val actual = doing(
            "dnd5.5e:sceneDamage",
            "{ dice: 5d8, bonus: -2, times: 3, type: force, who: party, save: { ability: con, dc: 12, onSuccess: half } }",
        ).parts().effects

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `hits written as dice are rolled on dice of any sides, and a save with no success written halves`() {
        // Given
        val expected: List<DndEffect> = listOf(
            SceneDamage(
                DiceExpression.of("4d6"), 0, SceneDamage.Hits.Rolled(1, 3), DamageType.Poison, SceneDamage.Whom.Player,
                SceneDamage.Save(Ability.Dexterity, Dc.of(15), half = true),
            ),
        )

        // When
        val actual = doing("dnd5.5e:sceneDamage", "{ dice: 4d6, times: 1d3, type: poison, save: { ability: dex, dc: 15 } }")
            .parts().effects

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a save that says none takes nothing on a success`() {
        // Given
        val expected = SceneDamage.Save(Ability.Dexterity, Dc.of(13), half = false)

        // When
        val actual = (
            doing("dnd5.5e:sceneDamage", "{ dice: 1d6, type: slashing, save: { ability: dex, dc: 13, onSuccess: none } }")
                .parts().effects.single() as SceneDamage
            ).save

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a trap's damage is told at its trap and plays`() {
        // Given
        val expected = listOf("scenes.yaml dnd5.5e:sceneDamage.trap: trap")

        // When
        val actual = doing("dnd5.5e:sceneDamage", "{ trap: true, dice: 1d6, type: slashing }").toldNotPlayed()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `each thing written wrong is told at its place, in the order read, then the unknown keys`() {
        // Given
        val expected = listOf(
            "dnd5.5e:sceneDamage.dice: not written in any way allowed here",
            "dnd5.5e:sceneDamage.bonus: must be a whole number",
            "dnd5.5e:sceneDamage.times: must be at least 1",
            "dnd5.5e:sceneDamage.who: must be one of \"player\", \"party\"",
            "dnd5.5e:sceneDamage.trap: not written in any way allowed here",
            "dnd5.5e:sceneDamage.save.dc: must be at least 1",
            "dnd5.5e:sceneDamage.save.onSuccess: must be one of \"half\", \"none\"",
            "dnd5.5e:sceneDamage: unknown key \"zeta\"",
        )

        // When
        val actual = doing(
            "dnd5.5e:sceneDamage",
            "{ dice: 1d7, bonus: 1.5, times: 0, type: fire, who: everyone, trap: false, " +
                "save: { ability: dex, dc: 0, onSuccess: quarter }, zeta: 1 }",
        ).told()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `hits written as text that is not dice are refused, as is damage missing its dice`() {
        // Given
        val expected = listOf(
            "dnd5.5e:sceneDamage.dice: missing, expected text",
            "dnd5.5e:sceneDamage.times: not written in any way allowed here",
        )

        // When
        val actual = doing("dnd5.5e:sceneDamage", "{ times: d3, type: fire }").told()

        // Then
        assertEquals(expected, actual)
    }
}
