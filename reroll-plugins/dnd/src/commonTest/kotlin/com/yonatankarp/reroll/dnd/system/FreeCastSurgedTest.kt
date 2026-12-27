package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.character.buildOf
import com.yonatankarp.reroll.dnd.character.built
import com.yonatankarp.reroll.dnd.character.characterClass
import com.yonatankarp.reroll.dnd.character.level
import com.yonatankarp.reroll.dnd.feature.Feature
import com.yonatankarp.reroll.dnd.feature.Passive
import com.yonatankarp.reroll.dnd.feature.Pool
import com.yonatankarp.reroll.dnd.formula.Formula
import com.yonatankarp.reroll.dnd.progression.Level
import com.yonatankarp.reroll.dnd.rest.Rest
import com.yonatankarp.reroll.dnd.spellcasting.MAGIC_MISSILE
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.kernel.content.ContentId
import kotlin.test.Test
import kotlin.test.assertEquals

// A spell with a casting time of an action cast without a slot is the Magic action too, so not with the action Action
// Surge gave. A made-up class grants at level 1 one free cast a Long Rest of Magic Missile.

private val FREE_MISSILES = Pool.of("free-missiles")

private val FREE_MISSILE = Feature(
    Feature.Id(requireNotNull(ContentId.parse("test:feature/free-missile"))),
    "Free Missile",
    listOf(Passive.FreeCasts(FREE_MISSILES, setOf(MAGIC_MISSILE.id))),
    Feature.Uses(FREE_MISSILES, Formula(1, emptyList(), null), mapOf(Rest.Long to Feature.Uses.Recharge.All)),
    emptyList(),
)

private val CASTER = characterClass("test:class/free-caster", grants = mapOf(Level.of(1) to listOf(FREE_MISSILE)))

private fun theCaster(surged: Boolean): Actor = thePlayer(SRD_WIZARD).copy(
    build = buildOf(levels = listOf(level(CASTER))).built(),
    usedThisTurn = if (surged) listOf(SURGED) else emptyList(),
)

class FreeCastSurgedTest {
    @Test
    fun `with its own action it may cast magic missile without a slot`() {
        // Given
        val expected = true

        // When
        val actual = theCaster(surged = false).canCastFreeNow(MAGIC_MISSILE, ARENA_RULEBOOK)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `with the action action surge gave it may not`() {
        // Given
        val expected = false

        // When
        val actual = theCaster(surged = true).canCastFreeNow(MAGIC_MISSILE, ARENA_RULEBOOK)

        // Then
        assertEquals(expected, actual)
    }
}
