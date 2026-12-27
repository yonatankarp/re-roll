package com.yonatankarp.reroll.dnd.system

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
import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.dnd.grid.marked
import com.yonatankarp.reroll.dnd.grid.terrainOf
import com.yonatankarp.reroll.dnd.spellcasting.ACID_ARROW
import com.yonatankarp.reroll.dnd.spellcasting.FIREBALL
import com.yonatankarp.reroll.dnd.spellcasting.Spell
import com.yonatankarp.reroll.dnd.spellcasting.THUNDERWAVE
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.decision.Next
import com.yonatankarp.reroll.kernel.decision.Option
import com.yonatankarp.reroll.kernel.event.Occurrence
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

// Fireball in the hands of a level 5 wizard on 5,5 of open ground 30 by 30: a sphere of 20 feet round the corner
// south-east of any square within 150 feet (every square at least half inside it), catching every creature in it, the
// wizard and its friends too. Aiming it, each foe caught counts 1 and each of the wizard's side 2 against; the rules aim
// only where that scores.

/** The wizard pregen's build at level 5, knowing Fireball from its fifth level. */
private val fireballingBuild = buildOf(
    wizardScores, SAGE, wizardIncrease,
    listOf(
        wizardFirstLevelKnowing(listOf(THUNDERWAVE)),
        level(WIZARD, expertise(Arcana)),
        level(WIZARD, spells(ACID_ARROW)),
        level(WIZARD, increase(Strength to 2)),
        level(WIZARD, spells(FIREBALL)),
    ),
).built()

/** Fireball made up with a range of 10 feet, so every point it can burst at lies north of a wall on row 8. */
private val SHORT_FIREBALL = Spell(FIREBALL.id, FIREBALL.level, 10, FIREBALL.resolves)

/** The wizard pregen's build at level 5, knowing the short Fireball from its fifth level. */
private val shortFireballingBuild = buildOf(
    wizardScores, SAGE, wizardIncrease,
    listOf(
        wizardFirstLevelKnowing(listOf(THUNDERWAVE)),
        level(WIZARD, expertise(Arcana)),
        level(WIZARD, spells(ACID_ARROW)),
        level(WIZARD, increase(Strength to 2)),
        level(WIZARD, spells(SHORT_FIREBALL)),
    ),
).built()

/** The wizard player on 5,5 knowing Fireball, among [others]. */
private fun theWizardAmong(vararg others: Pair<Actor, Square>, terrain: List<String>? = null) =
    if (terrain == null) {
        anArena(thePlayer(SRD_WIZARD).copy(build = fireballingBuild) to Square(5, 5), *others)
    } else {
        anArena(thePlayer(SRD_WIZARD).copy(build = fireballingBuild) to Square(5, 5), *others, terrain = terrainOf(terrain))
    }

/** The wizard companion on 5,5 knowing Fireball, among [others], the player far off. */
private fun theCompanionWizardAmong(vararg others: Pair<Actor, Square>) =
    theCompanionAmong(aCompanion(pregen = SRD_WIZARD, build = fireballingBuild), *others)

/** Who the player's Fireball aimed at [square] damages, in turn, on 8d6 of 1s and every save failed. */
private fun DndState.burnedBy(square: Square): List<ActorId> =
    played(DndFrame.CastInArea(ActorId.PLAYER, FIREBALL.id, null, square), *IntArray(8) { 1 }, 2, 2, 2, 2)
        .events.mapNotNull { ((it as? Occurrence.Own)?.event as? DndEvent.Damaged)?.actor }

/** The squares the player is offered to aim its Fireball at, with whom each catches. */
private fun DndState.aimsOffered(): List<AimArea.Aim> {
    val casting = castingSpell(FIREBALL.id, TurnChoice.Cast.Aim.Area)
    val aiming = when (val next = ARENA_RULES.runFrame(casting, this, noDice()).next.single()) {
        is Next.Run -> next.frame
        is Next.Ask -> error("$casting asks at once")
    }
    return (askedBy(aiming).resume as AimArea).squares
}

/** The companion's aim at its Fireball, as the rules answer it. */
private fun DndState.aimedByTheRules(): Option.Id =
    ARENA_RULES.policy(askedBy(DndFrame.AimingArea(ALLY, FIREBALL.id, null)), this, noDice())

/** A cleric companion, `f2`. */
private fun aFriend() = aCompanion(ActorId("f2"), pregen = SRD_CLERIC)

class FireballAreaTest {
    @Test
    fun `a fireball that catches a friend hurts the friend too`() {
        // Given
        val fight = theWizardAmong(aGoblin() to Square(15, 5), anAlly() to Square(16, 5))
        val expected = listOf(GOBLIN, ALLY)

        // When
        val actual = fight.burnedBy(Square(15, 5))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a fireball burst within 20 feet of its caster hurts the caster too`() {
        // Given
        val fight = theWizardAmong(aGoblin() to Square(9, 5))
        val expected = listOf(ActorId.PLAYER, GOBLIN)

        // When
        val actual = fight.burnedBy(Square(8, 5))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a friend walled off from the point it bursts at is not caught`() {
        // Given
        val walls = List(30) { ".".repeat(30) }.marked('#', Square(17, 4), Square(17, 5), Square(17, 6))
        val fight = theWizardAmong(aGoblin() to Square(15, 5), anAlly() to Square(18, 5), terrain = walls)
        val expected = listOf(GOBLIN)

        // When
        val actual = fight.burnedBy(Square(15, 5))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a foe walled off from the corner a fireball bursts at is not caught`() {
        // Given: the burst's point is the corner south-east of 15,5; the wall on 15,6 stands between that corner and
        // every corner of the goblin's square on 14,7, though not between 15,5's north-west corner and the goblin
        val walls = List(30) { ".".repeat(30) }.marked('#', Square(15, 6))
        val fight = theWizardAmong(aGoblin() to Square(14, 7), terrain = walls)
        val expected = emptyList<ActorId>()

        // When
        val actual = fight.burnedBy(Square(15, 5))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the aims catching the most foes for the fewest friends come first`() {
        // Given: on 18,5 both goblins and not the friend; on 20,5 all three, scoring less than one goblin alone on 16,5
        val fight = theWizardAmong(aGoblin() to Square(20, 5), aGoblin(GOBLIN_2) to Square(21, 5), anAlly() to Square(24, 5))
        val expected = listOf(AimArea.Aim(Square(18, 5), listOf(GOBLIN, GOBLIN_2)), AimArea.Aim(Square(16, 5), listOf(GOBLIN)), AimArea.Aim(Square(20, 5), listOf(GOBLIN, GOBLIN_2, ALLY)))

        // When
        val actual = fight.aimsOffered().filter { it in expected }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the player is offered every square in range, a friend's alone too`() {
        // Given
        val fight = theWizardAmong(aGoblin() to Square(20, 5), anAlly() to Square(28, 28))

        // When
        val actual = fight.aimsOffered()

        // Then
        assertEquals(30 * 30, actual.size)
        assertTrue(AimArea.Aim(Square(28, 28), listOf(ALLY)) in actual)
    }

    @Test
    fun `the rules turn back where every aim catching the goblin catches a friend`() {
        // Given
        val fight = theCompanionWizardAmong(aGoblin() to Square(0, 0), aFriend() to Square(1, 1))
        val expected = Option.Id("back")

        // When
        val actual = fight.aimedByTheRules()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the rules catch a friend with three goblins`() {
        // Given
        val fight = theCompanionWizardAmong(
            aGoblin(goblinNumbered(1)) to Square(0, 0), aGoblin(goblinNumbered(2)) to Square(1, 0), aGoblin(goblinNumbered(3)) to Square(0, 1),
            aFriend() to Square(1, 1),
        )
        val expected = Option.Id("0,0")

        // When
        val actual = fight.aimedByTheRules()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the rules aim it away from the wizard itself`() {
        // Given
        val fight = theCompanionWizardAmong(aGoblin() to Square(6, 5))
        val expected = Option.Id("7,1")

        // When
        val actual = fight.aimedByTheRules()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `goblins walled off from every point in range never make the rules burn the wizard`() {
        // Given: a wall the width of the map on row 8, five goblins behind it within 20 feet of points in range
        val walls = List(30) { ".".repeat(30) }.marked('#', *Array(30) { Square(it, 8) })
        val fight = theCompanionAmong(
            aCompanion(pregen = SRD_WIZARD, build = shortFireballingBuild),
            aGoblin(goblinNumbered(1)) to Square(4, 9), aGoblin(goblinNumbered(2)) to Square(5, 9), aGoblin(goblinNumbered(3)) to Square(6, 9),
            aGoblin(goblinNumbered(4)) to Square(5, 10), aGoblin(goblinNumbered(5)) to Square(5, 11),
            terrain = terrainOf(walls),
        )
        val expected = Option.Id("back")

        // When
        val actual = fight.aimedByTheRules()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a companion never takes a fireball whose every aim costs more friends than it catches foes`() {
        // Given
        val fight = theCompanionWizardAmong(aGoblin() to Square(0, 0), aFriend() to Square(1, 1))

        // When
        val actual = fight.partyAnswer()

        // Then
        assertTrue(!actual.value.startsWith("spell:srd52:spell/fireball"), "$actual")
    }
}
