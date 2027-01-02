package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.ability.Ability
import com.yonatankarp.reroll.dnd.damage.DamageType
import com.yonatankarp.reroll.dnd.dice.DiceExpression
import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.dnd.grid.ground.Terrain
import com.yonatankarp.reroll.dnd.spellcasting.BURNING_HANDS
import com.yonatankarp.reroll.dnd.spellcasting.CONE_OF_COLD
import com.yonatankarp.reroll.dnd.spellcasting.LIGHTNING_BOLT
import com.yonatankarp.reroll.dnd.spellcasting.Spell
import com.yonatankarp.reroll.dnd.spellcasting.spellId
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.decision.Next
import com.yonatankarp.reroll.kernel.decision.Option
import com.yonatankarp.reroll.kernel.event.Occurrence
import kotlin.test.Test
import kotlin.test.assertEquals

// A hero's spell that fills a cone or a line from its caster, aimed toward a square. The wizard on 5,5 of open ground 30
// by 30, its turn, first in the Initiative order; the others in the order given. Burning Hands is a cone 3 squares long,
// Cone of Cold one of 12, and Lightning Bolt a line 20 squares long and 1 wide.

private val WIZARDS_SQUARE = Square(5, 5)
private val PLAYER = ActorId.PLAYER

/** A made-up spell of level 1 that fills a line 30 feet long and 10 wide. */
private val A_WIDE_BOLT = Spell(
    spellId("wide-bolt"), Spell.Level.of(1), 30,
    Spell.Resolution.Save(
        Ability.Dexterity,
        Spell.Resolution.Save.OnFail.Damages(DiceExpression.of("1d6"), DamageType.Lightning, null, null, null, halved = true),
        Spell.Resolution.Save.Line(30, 10),
    ),
)

/** A wizard of a level that knows [spell], which is all it knows of levelled spells. */
private fun aWizardKnowing(spell: Spell): Actor = aWizardOnlyKnowing(spell, spell.level.value * 2 - 1, 30)

/** The wizard on 5,5 knowing [spell], among [others], in that Initiative order. */
private fun theWizardKnowing(spell: Spell, vararg others: Pair<Actor, Square>, terrain: Terrain = openGround(30, 30), at: Square = WIZARDS_SQUARE): DndState =
    anArena(aWizardKnowing(spell) to at, *others, terrain = terrain)

/** The squares the wizard's [spell] spans aimed toward [square], as the board draws them. */
private fun DndState.spanned(spell: Spell, square: Square): Set<Square> = READS.areaSquares(this, actors.getValue(PLAYER), spell.id, square)

/** The squares the player is offered to aim its [spell] toward, with whom each catches, the best first. */
private fun DndState.aimsOffered(spell: Spell): List<AimArea.Aim> {
    val casting = castingSpell(spell.id, TurnChoice.Cast.Aim.Area)
    val aiming = when (val next = ARENA_RULES.runFrame(casting, this, noDice()).next.single()) {
        is Next.Run -> next.frame
        is Next.Ask -> error("$casting asks at once")
    }
    return (askedBy(aiming).resume as AimArea).squares
}

/** Whom the wizard's [spell] aimed toward [square] catches, in the order they save. */
private fun DndState.caughtToward(spell: Spell, square: Square): List<ActorId> =
    aimsOffered(spell).single { it.square == square }.caught

/** Who takes how much from the wizard's [spell] aimed toward [square], in turn, on dice showing [faces]. */
private fun DndState.struckBy(spell: Spell, square: Square, vararg faces: Int): List<DndEvent.Damaged> =
    played(DndFrame.CastInArea(PLAYER, spell.id, null, square), *faces).events.mapNotNull { (it as? Occurrence.Own)?.event as? DndEvent.Damaged }

private fun taking(creature: ActorId, amount: Int, type: DamageType) = DndEvent.Damaged(creature, amount, critical = false, massive = false, type = type)

class ConeAndLineCastTest {
    @Test
    fun `burning hands aimed east spans one square, one behind it, then three across`() {
        // Given: the cone 5 feet wide at the first square's far side, 10 at the second's, where half of neither square
        // beside the middle one is in it, and 15 at the third's, where three quarters of each is
        val fight = theWizardKnowing(BURNING_HANDS)
        val expected = setOf(Square(6, 5), Square(7, 5), Square(8, 4), Square(8, 5), Square(8, 6))

        // When
        val actual = fight.spanned(BURNING_HANDS, Square(6, 5))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `lightning bolt aimed east spans the twenty squares in the caster's row, however near the square aimed toward`() {
        // Given
        val fight = theWizardKnowing(LIGHTNING_BOLT)
        val expected = (6..25).map { Square(it, 5) }.toSet().let { it to it }

        // When
        val actual = fight.spanned(LIGHTNING_BOLT, Square(6, 5)) to fight.spanned(LIGHTNING_BOLT, Square(25, 5))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a line 10 feet wide aimed east spans the caster's row and the one to its right`() {
        // Given
        val fight = theWizardKnowing(A_WIDE_BOLT)
        val expected = (6..11).flatMap { x -> listOf(Square(x, 5), Square(x, 6)) }.toSet()

        // When
        val actual = fight.spanned(A_WIDE_BOLT, Square(6, 5))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `cone of cold aimed east is eleven squares across at its far end, 60 feet off`() {
        // Given: the wizard on 5,15, so the far end lies in column 17, the cone 55 to 60 feet wide there
        val fight = theWizardKnowing(CONE_OF_COLD, at = Square(5, 15))
        val expected = (10..20).map { Square(17, it) }

        // When
        val actual = fight.spanned(CONE_OF_COLD, Square(6, 15)).filter { it.x >= 17 }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `it is aimed toward any square within its length but the caster's own`() {
        // Given: the wizard in the map's corner, and a goblin for it to be offered at
        val fight = theWizardKnowing(BURNING_HANDS, aGoblin() to Square(2, 2), at = Square(0, 0))
        val expected = (0..3).flatMap { x -> (0..3).map { y -> Square(x, y) } }.toSet() - Square(0, 0)

        // When
        val actual = fight.aimsOffered(BURNING_HANDS).map { it.square }.toSet()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `it catches every creature in it, the caster's own side too, but not the caster`() {
        // Given: an ally beside the wizard, a goblin past it, and one beside the wizard out of the line
        val fight = theWizardKnowing(LIGHTNING_BOLT, anAlly() to Square(6, 5), aGoblin() to Square(20, 5), aGoblin(GOBLIN_2) to Square(6, 6))
        val expected = listOf(ALLY, GOBLIN)

        // When
        val actual = fight.caughtToward(LIGHTNING_BOLT, Square(6, 5))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a creature in it behind a wall is not caught`() {
        // Given: a wall on 10,5 across the line and the very square it is aimed toward, a goblin
        // short of it and one past it
        val walled = groundWith(walls = setOf(Square(10, 5)))
        val fight = theWizardKnowing(LIGHTNING_BOLT, aGoblin() to Square(8, 5), aGoblin(GOBLIN_2) to Square(12, 5), terrain = walled)
        val expected = listOf(GOBLIN)

        // When
        val actual = fight.caughtToward(LIGHTNING_BOLT, Square(10, 5))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `its damage is rolled once, and each creature caught takes it all on a failed save and half on a success`() {
        // Given: 3d6 showing 1, 2 and 4; the goblin's save shows 1, the ally's 20
        val fight = theWizardKnowing(BURNING_HANDS, aGoblin() to Square(6, 5), anAlly() to Square(7, 5))
        val expected = listOf(taking(GOBLIN, 7, DamageType.Fire), taking(ALLY, 3, DamageType.Fire))

        // When
        val actual = fight.struckBy(BURNING_HANDS, Square(6, 5), 1, 2, 4, 1, 20)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the rules aim it where it catches the most foes and spares a friend`() {
        // Given: a companion on 5,5 knowing Burning Hands, a goblin and a friend to the east, two goblins to the south
        val companion = aCompanion(pregen = SRD_WIZARD, build = aWizardKnowing(BURNING_HANDS).build)
        val fight = theCompanionAmong(
            companion, aGoblin() to Square(6, 5), aCompanion(ActorId("friend")) to Square(7, 5),
            aGoblin(GOBLIN_2) to Square(5, 6), aGoblin(GOBLIN_3) to Square(5, 7),
        )
        val expected = listOf(GOBLIN_2, GOBLIN_3)

        // When
        val asked = fight.askedBy(DndFrame.AimingArea(ALLY, BURNING_HANDS.id, null))
        val answer = ARENA_RULES.policy(asked, fight, noDice())
        val actual = (asked.resume as AimArea).squares.single { Option.Id("${it.square.x},${it.square.y}") == answer }.caught

        // Then
        assertEquals(expected, actual)
    }
}
