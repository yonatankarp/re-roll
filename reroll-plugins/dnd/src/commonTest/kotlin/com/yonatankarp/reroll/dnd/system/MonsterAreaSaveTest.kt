package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.ability.Ability
import com.yonatankarp.reroll.dnd.action.KnownAction
import com.yonatankarp.reroll.dnd.check.Dc
import com.yonatankarp.reroll.dnd.condition.Condition
import com.yonatankarp.reroll.dnd.damage.DamageType
import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.dnd.grid.ground.Terrain
import com.yonatankarp.reroll.dnd.monster.Monster
import com.yonatankarp.reroll.dnd.monster.printed
import com.yonatankarp.reroll.dnd.state.ActiveEffect
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.content.ContentId
import com.yonatankarp.reroll.kernel.event.Occurrence
import kotlin.test.Test
import kotlin.test.assertEquals

// A stat block's save action that fills an area (the breather, BreatherFixture), aimed at a foe it sees: every creature
// the area catches there saves, of either side, the foe aimed at first and then the rest in the Initiative order, against
// damage rolled once. The breather on 1,3, its turn, first in the Initiative order; the others in the order given.

private val BREATHER = ActorId("breather")
private val PLAYER = ActorId.PLAYER
private val BREATH = KnownAction.Id.Printed(0)
private val BOLT = KnownAction.Id.Printed(1)
private val BALL = KnownAction.Id.Printed(2)
private val BOX = KnownAction.Id.Printed(3)
private val GAZE = KnownAction.Id.Printed(4)
private val STING = KnownAction.Id.Printed(5)

private fun theBreather(statBlock: ContentId) = fighter(BREATHER, Actor.Side.Enemy, hp = 40, statBlock = statBlock)

/** The breather (or [statBlock]) on 1,3 and [others] each on its square, in that Initiative order, on [terrain]. */
private fun theBreatherAmong(vararg others: Pair<Actor, Square>, terrain: Terrain = openGround(30, 30), statBlock: ContentId = A_BREATHER): DndState =
    anArena(theBreather(statBlock) to Square(1, 3), *others, terrain = terrain)

private fun Played.savesOf(creature: ActorId): List<DndEvent.RollReported> = events
    .mapNotNull { (it as? Occurrence.Own)?.event as? DndEvent.RollReported }
    .filter { it.actor == creature && it.against is DndEvent.RollReported.Against.Save }

/** Whom the breather's [action] catches aimed at [foe], in the order they save. */
private fun DndState.caughtBy(action: KnownAction.Id.Printed, foe: ActorId): List<ActorId> {
    val breather = actors.getValue(BREATHER)
    val printed = requireNotNull(breather.saveActionOf(action, ARENA_RULEBOOK))
    return aimedToCatch(breather, printed, action.index, actors.getValue(foe), ARENA_RULEBOOK)?.caught.orEmpty().map { it.id }
}

/** The breather's [action] aimed at [foe], played through on dice showing [faces]. */
private fun DndState.breathed(action: KnownAction.Id, foe: ActorId, vararg faces: Int): Played =
    played(DndFrame.TakeAction(BREATHER, TurnChoice.Use(action, foe, TurnChoice.Use.Looks.HitPoints(12))), *faces)

/** Whether [creature] has [condition] from the breather, after [this] play. */
private fun Played.gave(creature: ActorId, condition: Condition): Boolean =
    state.actors.getValue(creature).effects.any { it.what == ActiveEffect.What.Has(condition) && it.caster == BREATHER }

private fun Played.damaged(): List<DndEvent.Damaged> = events.mapNotNull { (it as? Occurrence.Own)?.event as? DndEvent.Damaged }

private fun fire(creature: ActorId, amount: Int) = DndEvent.Damaged(creature, amount, critical = false, massive = false, type = DamageType.Fire)

private fun lightning(creature: ActorId, amount: Int) = DndEvent.Damaged(creature, amount, critical = false, massive = false, type = DamageType.Lightning)

// The breather's choices, by their answers.
private fun DndState.offered(): List<String> =
    requireNotNull(ARENA_RULES.nextDecision(this)).options.map { it.id.value }.filter { it.startsWith("monster:") }

class MonsterAreaSaveTest {
    @Test
    fun `no area is aimed at a foe the breather does not see, though none of its saves prints sight of its target`() {
        // Given: the fighter two squares east, within every area's reach, invisible
        val fight = theBreatherAmong(thePlayer(SRD_FIGHTER, listOf(given(Condition.Invisible, by = PLAYER))) to Square(3, 3))
        val expected = emptyList<String>()

        // When
        val actual = fight.offered()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a cone catches every creature in it, the foe aimed at first, the breathers own side too, and none past it`() {
        // Given: aimed east at the fighter two squares off, the only foe; a goblin at the cone's far edge, ahead of the
        // fighter in the Initiative order, a second goblin a square past its end
        val fight = theBreatherAmong(aGoblin() to Square(4, 2), thePlayer(SRD_FIGHTER) to Square(3, 3), aGoblin(GOBLIN_2) to Square(5, 3))
        val expected = listOf(PLAYER, GOBLIN)

        // When
        val actual = fight.caughtBy(BREATH, PLAYER)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the damage is rolled once, each creature caught taking all of it on a failure and half on a success`() {
        // Given: the 2d6 shows 3 and 4; the fighter's save shows 1, the goblin's 20, the second goblin's 1
        val fight = theBreatherAmong(thePlayer(SRD_FIGHTER) to Square(3, 3), aGoblin() to Square(4, 2), aGoblin(GOBLIN_2) to Square(4, 4))
        val expected = listOf(fire(PLAYER, 7), fire(GOBLIN, 3), fire(GOBLIN_2, 7))

        // When
        val actual = fight.breathed(BREATH, PLAYER, 3, 4, 1, 20, 1).damaged()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a line catches the creatures along it past the foe aimed at, and none beside it`() {
        // Given: aimed east at the fighter; a goblin four squares farther along, the ally a square to one side
        val fight = theBreatherAmong(anAlly() to Square(2, 4), thePlayer(SRD_FIGHTER) to Square(3, 3), aGoblin() to Square(7, 3))
        val expected = listOf(PLAYER, GOBLIN)

        // When
        val actual = fight.caughtBy(BOLT, PLAYER)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a sphere catches every creature at least half within its radius of the corner south-east of the foe aimed at, and none less`() {
        // Given: the fighter 45 feet off, so the ball bursts at the corner south-east of 10,3; a goblin on 11,5, most of
        // its square within 10 feet of that corner, a second goblin on 12,5, under a third of its square within them
        val fight = theBreatherAmong(thePlayer(SRD_FIGHTER) to Square(10, 3), aGoblin() to Square(11, 5), aGoblin(GOBLIN_2) to Square(12, 5))
        val expected = listOf(PLAYER, GOBLIN)

        // When
        val actual = fight.caughtBy(BALL, PLAYER)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a creature caught in a cone saves with the cover it has from the breather, not from the foe aimed at`() {
        // Given: aimed east at the fighter at the cone's end; a goblin beside the breather, a second goblin between it
        // and the fighter; the 2d6 shows 3 and 4, the fighter's save 1, the second goblin's 1, the goblin's 9, +2 and no
        // cover from the breather, short of DC 13
        val fight = theBreatherAmong(thePlayer(SRD_FIGHTER) to Square(4, 3), aGoblin(GOBLIN_2) to Square(3, 3), aGoblin() to Square(2, 3))
        val expected = listOf(fire(PLAYER, 7), fire(GOBLIN_2, 7), fire(GOBLIN, 7))

        // When
        val actual = fight.breathed(BREATH, PLAYER, 3, 4, 1, 1, 9).damaged()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a creature caught in a cone behind another creature from the breather saves with half cover`() {
        // Given: aimed east at the fighter at the cone's end; a goblin beside the breather, a second goblin behind it;
        // the 2d6 shows 3 and 4, the fighter's save 1, the first goblin's 1, the second goblin's 9, +2 and +2 for the
        // half cover the first goblin gives it, meets DC 13, so it takes half
        val fight = theBreatherAmong(thePlayer(SRD_FIGHTER) to Square(4, 3), aGoblin(GOBLIN_2) to Square(2, 3), aGoblin() to Square(3, 3))
        val expected = listOf(fire(PLAYER, 7), fire(GOBLIN_2, 7), fire(GOBLIN, 3))

        // When
        val actual = fight.breathed(BREATH, PLAYER, 3, 4, 1, 1, 9).damaged()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a sphere spreads from the foe aimed at, so a wall between the breather and a creature beside that foe spares nothing`() {
        // Given: a wall along row 4 between the breather and a goblin 10 feet south of the fighter, with nothing
        // between the fighter and the goblin
        val walled = groundWith(walls = (3..9).map { Square(it, 4) }.toSet())
        val fight = theBreatherAmong(thePlayer(SRD_FIGHTER) to Square(10, 3), aGoblin() to Square(10, 5), terrain = walled)
        val expected = listOf(PLAYER, GOBLIN)

        // When
        val actual = fight.caughtBy(BALL, PLAYER)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a creature caught in a sphere saves with the cover it has from the corner the sphere bursts at`() {
        // Given: the ball bursts at the corner south-east of the fighter's square; a goblin on 11,2, a wall on 11,3 in the
        // way of two of the lines from that corner to the goblin's corners, though of none from the fighter's north-east
        // corner; the 2d6 shows 3 and 4, the fighter's save 1, the goblin's 9, +2 and +2 for its half cover, meets DC 13
        val walled = groundWith(walls = setOf(Square(11, 3)))
        val fight = theBreatherAmong(thePlayer(SRD_FIGHTER) to Square(10, 3), aGoblin() to Square(11, 2), terrain = walled)
        val expected = listOf(fire(PLAYER, 7), fire(GOBLIN, 3))

        // When
        val actual = fight.breathed(BALL, PLAYER, 3, 4, 1, 9).damaged()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a creature behind total cover from the corner a sphere bursts at is not caught`() {
        // Given: a wall between the corner south-east of the fighter's square, where the ball bursts, and a goblin 10
        // feet east of the fighter
        val walled = groundWith(walls = setOf(Square(11, 2), Square(11, 3), Square(11, 4)))
        val fight = theBreatherAmong(thePlayer(SRD_FIGHTER) to Square(10, 3), aGoblin() to Square(12, 3), terrain = walled)
        val expected = listOf(PLAYER)

        // When
        val actual = fight.caughtBy(BALL, PLAYER)

        // Then
        assertEquals(expected, actual)
    }

    // Validation of #285 (red on main 8bc41dbb): a cone spreads from where the way to the foe leaves the breather's
    // square, so cover is had against that point, not against the breather's best corner.
    @Test
    fun `a creature behind total cover from the point a cone spreads from is not caught`() {
        // Given: aimed at the fighter on 4,2, the cone spreads from 2,3 and a third on the breather's east side; a wall on
        // 3,3 stands in the way of all four lines from that point to the corners of a goblin on 4,3, though a line from
        // the breather's north-east corner runs along the wall's face to the goblin's north-west corner
        val walled = groundWith(walls = setOf(Square(3, 3)))
        val fight = theBreatherAmong(thePlayer(SRD_FIGHTER) to Square(4, 2), aGoblin() to Square(4, 3), terrain = walled)
        val expected = listOf(PLAYER)

        // When
        val actual = fight.caughtBy(BREATH, PLAYER)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a creature behind total cover from the point a line spreads from is not caught`() {
        // Given: aimed east at the fighter on 3,3, the line spreads from the middle of the breather's east side; a wall on
        // 5,3 stands in the way of all four lines from that point to the corners of a goblin on 7,3 along the line, though
        // lines from the breather's north-east corner run along the wall's top edge to the goblin's top corners
        val walled = groundWith(walls = setOf(Square(5, 3)))
        val fight = theBreatherAmong(thePlayer(SRD_FIGHTER) to Square(3, 3), aGoblin() to Square(7, 3), terrain = walled)
        val expected = listOf(PLAYER)

        // When
        val actual = fight.caughtBy(BOLT, PLAYER)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a cube catches the creatures in its squares round the foe aimed at`() {
        // Given: the fighter 25 feet off; a goblin a diagonal past it, inside the cube, a second goblin a square before it
        val fight = theBreatherAmong(thePlayer(SRD_FIGHTER) to Square(6, 3), aGoblin() to Square(7, 4), aGoblin(GOBLIN_2) to Square(5, 3))
        val expected = listOf(PLAYER, GOBLIN)

        // When
        val actual = fight.caughtBy(BOX, PLAYER)

        // Then
        assertEquals(expected, actual)
    }

    // #285: a cube spreads from a point on its face toward the breather (owner ruling 2026-12-27), not from the foe's
    // square, so a wall inside the cube between that point and a creature spares it.
    @Test
    fun `a creature behind total cover from the point on the cube's face toward the breather is not caught`() {
        // Given: aimed at the fighter on 10,1, the cube spans columns 10 and 11 of rows 1 and 2 and spreads from its
        // south-west corner, 10,3, the point of its face nearest the breather's square; walls on its two southern
        // squares stand in the way of all four lines from that point to the party's ally on 11,1, beside the fighter,
        // whom a point on another face would catch
        val walled = groundWith(walls = setOf(Square(10, 2), Square(11, 2)))
        val fight = theBreatherAmong(thePlayer(SRD_FIGHTER) to Square(10, 1), anAlly() to Square(11, 1), terrain = walled)
        val expected = listOf(PLAYER)

        // When
        val actual = fight.caughtBy(BOX, PLAYER)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an area is not offered at a foe within its feet that it would not catch`() {
        // Given: the fighter 15 feet off on a diagonal, past the cone's length that way, but within the line's
        val fight = theBreatherAmong(thePlayer(SRD_FIGHTER) to Square(4, 6))
        val expected = listOf("monster:1|player", "monster:2|player", "monster:3|player")

        // When
        val actual = fight.offered()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a sphere is not offered at a foe beyond its range`() {
        // Given: the fighter 65 feet off, past the ball's 60 and every other area's reach
        val fight = theBreatherAmong(thePlayer(SRD_FIGHTER) to Square(14, 3))
        val expected = emptyList<String>()

        // When
        val actual = fight.offered()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `each creature caught that fails gives in to its condition, and one that succeeds does not`() {
        // Given: the gaze aimed at the fighter, whose save shows 1, and the ally's 20
        val fight = theBreatherAmong(anAlly() to Square(4, 4), thePlayer(SRD_FIGHTER) to Square(3, 3))
        val expected = listOf(true, false)

        // When
        val after = fight.breathed(GAZE, PLAYER, 1, 20).state
        val actual = listOf(PLAYER, ALLY).map { creature ->
            after.actors.getValue(creature).effects.any { it.what == ActiveEffect.What.Has(Condition.Frightened) && it.caster == BREATHER }
        }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a creature with magic resistance caught by an area that is a spell saves with advantage`() {
        // Given: the 2d6 shows 3 and 4; the fighter's save shows 1; the magic-resistant goblin rolls 5 and 18, keeping 18, +2
        val fight = theBreatherAmong(thePlayer(SRD_FIGHTER) to Square(3, 3), aGoblin(statBlock = MAGIC_RESISTANT_GOBLIN) to Square(4, 2), statBlock = A_SPELL_BREATHER)
        val expected = listOf(aSave(GOBLIN, Ability.Dexterity, 13, 18, 20, setAside = 5))

        // When
        val actual = fight.breathed(BREATH, PLAYER, 3, 4, 1, 5, 18).savesOf(GOBLIN)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a creature with magic resistance caught by an area that is no spell saves without advantage`() {
        // Given: the 2d6 shows 3 and 4; the fighter's save shows 1; the magic-resistant goblin rolls 5, +2
        val fight = theBreatherAmong(thePlayer(SRD_FIGHTER) to Square(3, 3), aGoblin(statBlock = MAGIC_RESISTANT_GOBLIN) to Square(4, 2))
        val expected = listOf(aSave(GOBLIN, Ability.Dexterity, 13, 5, 7))

        // When
        val actual = fight.breathed(BREATH, PLAYER, 3, 4, 1, 5, 18).savesOf(GOBLIN)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a creature caught that succeeds on a save whose stat block prints no half damage takes none`() {
        // Given: the bolt aimed east at the fighter, a goblin farther along it; the 2d6 shows 3 and 4, the fighter's
        // save 1, the goblin's 20
        val fight = theBreatherAmong(thePlayer(SRD_FIGHTER) to Square(3, 3), aGoblin() to Square(7, 3))
        val expected = listOf(lightning(PLAYER, 7))

        // When
        val actual = fight.breathed(BOLT, PLAYER, 3, 4, 1, 20).damaged()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a creature that succeeds on an area's save that leaves an immunity is not caught by that area again`() {
        // Given: the gaze aimed at the fighter, whose save shows 1, and the ally's 20, the ally then immune to it
        val fight = theBreatherAmong(anAlly() to Square(4, 4), thePlayer(SRD_FIGHTER) to Square(3, 3))
        val expected = listOf(PLAYER)

        // When
        val actual = fight.breathed(GAZE, PLAYER, 1, 20).state.caughtBy(GAZE, PLAYER)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an area that catches only the foe aimed at still goes off on it`() {
        // Given: the bolt aimed east at the fighter, nobody else on the map; the 2d6 shows 3 and 4, the fighter's save 1
        val fight = theBreatherAmong(thePlayer(SRD_FIGHTER) to Square(3, 3))
        val expected = listOf(lightning(PLAYER, 7))

        // When
        val actual = fight.breathed(BOLT, PLAYER, 3, 4, 1).damaged()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a creature caught that fails by the margin gets the condition given only so, and one that fails by less does not`() {
        // Given: the sting aimed at the fighter, a goblin at the cone's far edge, a second at it on the other side; the 1d4
        // shows 2, the fighter's save 20, the goblin's 1 (short of DC 12 by 11), the second goblin's 9 (short by 3)
        val fight = theBreatherAmong(thePlayer(SRD_FIGHTER) to Square(3, 3), aGoblin() to Square(4, 2), aGoblin(GOBLIN_2) to Square(4, 4))
        val expected = listOf(true to true, true to false)

        // When
        val after = fight.breathed(STING, PLAYER, 2, 20, 1, 9)
        val actual = listOf(GOBLIN, GOBLIN_2).map { after.gave(it, Condition.Poisoned) to after.gave(it, Condition.Unconscious) }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a creature caught that is immune to the condition another is tied to gets neither`() {
        // Given: the sting aimed at the fighter, a goblin immune to Poisoned at the cone's far edge; the 1d4 shows 2,
        // the fighter's save 20, the goblin's 1, short by 11
        val fight = theBreatherAmong(thePlayer(SRD_FIGHTER) to Square(3, 3), aGoblin(statBlock = immuneTo(Condition.Poisoned)) to Square(4, 2))
        val expected = false to false

        // When
        val after = fight.breathed(STING, PLAYER, 2, 20, 1)
        val actual = after.gave(GOBLIN, Condition.Poisoned) to after.gave(GOBLIN, Condition.Unconscious)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a cube round a foe at the map's west edge, its maker inside it, spreads from its faces on the map`() {
        // Given: a 20-foot cube round the fighter on 0,3 spans columns -1 to 2 of rows 2 to 5, its west face off the
        // map and the breather on 1,3 inside it, so caught too; a goblin on 2,5 in it, and nothing in the way
        val fight = theBreatherAmong(thePlayer(SRD_FIGHTER) to Square(0, 3), aGoblin() to Square(2, 5))
        val cube = Monster.SaveAction(
            "Big Box", 30, Monster.Save(Ability.Constitution, Dc.of(12), listOf(printed("1d6", null, DamageType.Cold)), halved = false),
            area = Monster.SaveAction.Area.Cube(20),
        )
        val expected = listOf(PLAYER, BREATHER, GOBLIN)

        // When
        val actual = fight.aimedToCatch(fight.actors.getValue(BREATHER), cube, BOX.index, fight.actors.getValue(PLAYER), ARENA_RULEBOOK)?.caught.orEmpty().map { it.id }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a stat block's cube spreads from the point of its face that spares its own side, where both catch the same foes`() {
        // Given: a 20-foot cube round the fighter on 10,3 spans columns 9 to 12 of rows 2 to 5, its west face toward the
        // breather offering 9,3 and 9,4; walls on 8,3 and 9,3 stand in the way of every line from 9,4 to a goblin on
        // 9,2, whom 9,3 sees, and both see the fighter
        val walled = groundWith(walls = setOf(Square(8, 3), Square(9, 3)))
        val fight = theBreatherAmong(thePlayer(SRD_FIGHTER) to Square(10, 3), aGoblin() to Square(9, 2), terrain = walled)
        val cube = Monster.SaveAction(
            "Big Box", 30, Monster.Save(Ability.Constitution, Dc.of(12), listOf(printed("1d6", null, DamageType.Cold)), halved = false),
            area = Monster.SaveAction.Area.Cube(20),
        )
        val expected = listOf(PLAYER)

        // When
        val actual = fight.aimedToCatch(fight.actors.getValue(BREATHER), cube, BOX.index, fight.actors.getValue(PLAYER), ARENA_RULEBOOK)?.caught.orEmpty().map { it.id }

        // Then
        assertEquals(expected, actual)
    }
}
