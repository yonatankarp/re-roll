package com.yonatankarp.reroll.dnd.monster

import com.yonatankarp.reroll.dnd.ability.Ability
import com.yonatankarp.reroll.dnd.ability.abilityScores
import com.yonatankarp.reroll.dnd.check.Dc
import com.yonatankarp.reroll.dnd.creature.type.CreatureType
import com.yonatankarp.reroll.dnd.damage.DamageResponse
import com.yonatankarp.reroll.dnd.damage.DamageType
import com.yonatankarp.reroll.dnd.grid.ground.Passage
import kotlin.test.Test
import kotlin.test.assertEquals

// A stat block's passage through others' spaces is kept on the monster, even where some of its actions are left out.
class MonsterPassageTest {
    private val incorporealMovement = Passage(Passage.Creatures.Any, walls = true, costly = true)

    private fun anIncorporealStatBlock() = Monster(
        11, 45, abilityScores(), 2, 1,
        listOf(
            action("Withering Touch", 5, 5, printed("3d10", 3, DamageType.Necrotic)),
            Monster.SaveAction("Horrify", 60, Monster.Save(Ability.Wisdom, Dc.of(13), listOf(printed("2d6", null, DamageType.Psychic)), halved = true)),
        ),
        null, initiative = 1, speed = 30, damageResponse = DamageResponse.None, advantageDamage = null,
        bonusTactics = emptySet(), creatureType = CreatureType.Undead, passage = incorporealMovement,
    )

    @Test
    fun `leaving out a save action keeps the passage`() {
        // Given
        val expected = incorporealMovement to null

        // When
        val leftOut = anIncorporealStatBlock().leavingOut(setOf(1))
        val actual = leftOut.passage to leftOut.saveAction(1)

        // Then
        assertEquals(expected, actual)
    }
}
