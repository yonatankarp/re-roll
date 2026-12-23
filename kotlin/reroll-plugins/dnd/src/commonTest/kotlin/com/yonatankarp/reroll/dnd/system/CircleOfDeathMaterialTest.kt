package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.ability.Ability
import com.yonatankarp.reroll.dnd.ability.Ability.Strength
import com.yonatankarp.reroll.dnd.ability.Skill.Arcana
import com.yonatankarp.reroll.dnd.character.SAGE
import com.yonatankarp.reroll.dnd.character.WIZARD
import com.yonatankarp.reroll.dnd.character.buildOf
import com.yonatankarp.reroll.dnd.character.built
import com.yonatankarp.reroll.dnd.character.expertise
import com.yonatankarp.reroll.dnd.character.increase
import com.yonatankarp.reroll.dnd.character.level
import com.yonatankarp.reroll.dnd.character.spells
import com.yonatankarp.reroll.dnd.character.wizardFirstLevelKnowing
import com.yonatankarp.reroll.dnd.character.wizardIncrease
import com.yonatankarp.reroll.dnd.character.wizardScores
import com.yonatankarp.reroll.dnd.damage.DamageType
import com.yonatankarp.reroll.dnd.dice.DiceExpression
import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.dnd.spellcasting.ACID_ARROW
import com.yonatankarp.reroll.dnd.spellcasting.Spell
import com.yonatankarp.reroll.dnd.spellcasting.THUNDERWAVE
import com.yonatankarp.reroll.dnd.spellcasting.spellId
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.dnd.treasure.Coins
import kotlin.test.Test
import kotlin.test.assertEquals

// Circle of Death in a level 11 wizard's hands: a sphere of 60 feet round a point within 150 feet, every creature in it
// making a Constitution save against 8d8 Necrotic, half on a success. Its black pearl, worth 500 GP and not consumed, is
// had only while the party's gold covers it, so the sphere that catches every creature is cast no more freely than printed.

private const val CIRCLE_OF_DEATH_KEY = "spell:srd52:spell/circle-of-death"

/** Circle of Death as srd52 writes it, its pearl worth 500 GP and kept. */
private val CIRCLE_OF_DEATH = Spell(
    spellId("circle-of-death"), Spell.Level.of(6), 150,
    Spell.Resolution.Save(
        Ability.Constitution,
        Spell.Resolution.Save.OnFail.Damages(DiceExpression.of("8d8"), DamageType.Necrotic, null, null, DiceExpression.of("2d8"), halved = true),
        Spell.Resolution.Save.Sphere(60, chosen = false),
    ),
    material = Spell.Material(Coins.of(50_000)),
)

/** The wizard pregen's build at level 11, knowing Circle of Death from its eleventh level. */
private val circlingBuild = buildOf(
    wizardScores, SAGE, wizardIncrease,
    listOf(
        wizardFirstLevelKnowing(listOf(THUNDERWAVE)),
        level(WIZARD, expertise(Arcana)),
        level(WIZARD, spells(ACID_ARROW)),
        level(WIZARD, increase(Strength to 2)),
        level(WIZARD),
        level(WIZARD),
        level(WIZARD),
        level(WIZARD, increase(Strength to 2)),
        level(WIZARD),
        level(WIZARD),
        level(WIZARD, spells(CIRCLE_OF_DEATH)),
    ),
).built()

/** The wizard player on 5,5 knowing Circle of Death before a goblin on 5,1, the party holding [gold]. */
private fun theWizardHolding(gold: Coins): DndState {
    val fight = anArena(thePlayer(SRD_WIZARD).copy(build = circlingBuild) to Square(5, 5), aGoblin() to Square(5, 1))
    return DndState(fight.actors.values.toList(), gold, fight.difficulty, fight.combat)
}

class CircleOfDeathMaterialTest {
    @Test
    fun `with 500 gp in the party's purse circle of death is offered`() {
        // Given
        val fight = theWizardHolding(Coins.of(50_000))
        val expected = listOf(castOption(CIRCLE_OF_DEATH_KEY, "aim", "aim it"))

        // When
        val actual = fight.castingOffered(CIRCLE_OF_DEATH_KEY)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a copper short of 500 gp it is not offered`() {
        // Given
        val fight = theWizardHolding(Coins.of(49_999))

        // When
        val actual = fight.castingOffered(CIRCLE_OF_DEATH_KEY)

        // Then
        assertEquals(emptyList(), actual)
    }
}
