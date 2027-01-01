package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.ability.Ability
import com.yonatankarp.reroll.dnd.check.Dc
import com.yonatankarp.reroll.dnd.damage.DamageType
import com.yonatankarp.reroll.dnd.dice.Edge
import com.yonatankarp.reroll.dnd.dice.ScriptedDice
import com.yonatankarp.reroll.dnd.dice.face
import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.decision.Next
import com.yonatankarp.reroll.kernel.event.NarrativeEvent
import com.yonatankarp.reroll.kernel.event.Occurrence
import kotlin.test.Test
import kotlin.test.assertEquals

// The SRD zombie (Constitution 16, so +3 to its Constitution saves; immune to Poison damage) on 5,4 at 4 Hit Points
// beside the fighter (longsword +5, 1d8 + 3 Slashing, its first damage rolled twice by Savage Attacker) on 5,5. Damage that drops it to 0 has it save with a DC of 5
// plus the damage it took, rolled after the damage: on a success it is left at 1 Hit Point, the damage told cut to
// what leaves it there; on a failure it is defeated. Radiant damage, a Critical Hit's, damage that leaves it standing
// and damage to a zombie already at 0 give no save, and neither does a goblin warrior, which has no Undead Fortitude.

private val ZOMBIE = ActorId("zombie")

private fun aZombie(hp: Int = 4) = fighter(ZOMBIE, Actor.Side.Enemy, hp = hp, statBlock = SRD_ZOMBIE)

private fun theFighterBeside(zombie: Actor = aZombie()): DndState =
    anArena(thePlayer(SRD_FIGHTER) to Square(5, 5), zombie to Square(5, 4))

/** [hits] dealt to the zombie on d20s showing [faces]: the events and the faces left. */
private fun DndState.zombieTakes(hits: Map<DamageType, Int>, vararg faces: Int, critical: Boolean = false): Pair<List<Occurrence<DndEvent>>, List<Int>> {
    val dice = ScriptedDice(faces.toList())
    return dealt(ZOMBIE, hits, critical, ARENA_RULEBOOK, dice) to dice.left
}

/** The fighter's longsword swung at the zombie on d20s showing [faces], every frame it gives run in turn: the rolls and the damage, and the faces left. */
private fun DndState.swungAt(vararg faces: Int): Pair<List<Occurrence<DndEvent>>, List<Int>> {
    val dice = ScriptedDice(faces.toList())
    val frames = ArrayDeque(listOf<DndFrame>(DndFrame.AttackRoll(ActorId.PLAYER, LONGSWORD, ZOMBIE)))
    var now = this
    val events = mutableListOf<Occurrence<DndEvent>>()
    while (frames.isNotEmpty()) {
        val result = ARENA_RULES.runFrame(frames.removeFirst(), now, dice)
        events += result.events
        now = now.after(result.events)
        result.next.reversed().forEach { next -> (next as? Next.Run)?.let { frames.addFirst(it.frame) } }
    }
    val rollsAndDamage = events.filter { (it as? Occurrence.Own)?.event.let { event -> event is DndEvent.RollReported || event is DndEvent.Damaged } }
    return rollsAndDamage to dice.left
}

private fun hurt(amount: Int, type: DamageType, critical: Boolean = false): Occurrence<DndEvent> =
    Occurrence.Own(DndEvent.Damaged(ZOMBIE, amount, critical, massive = false, type = type))

private fun itsSave(natural: Int, total: Int, dc: Int): Occurrence<DndEvent> = Occurrence.Own(
    DndEvent.RollReported(ZOMBIE, face(natural), total, DndEvent.RollReported.Against.Save(Ability.Constitution, Dc.of(dc))),
)

private val DEFEATED: Occurrence<DndEvent> = Occurrence.Told(NarrativeEvent.ActorDefeated(ZOMBIE))

class UndeadFortitudeTest {
    @Test
    fun `the zombie dropped by 6 damage saves on an 8 against DC 11 and is left at 1 hit point`() {
        // Given
        val expected = listOf(hurt(3, DamageType.Slashing), itsSave(8, 11, 11)) to emptyList<Int>()

        // When
        val actual = theFighterBeside().zombieTakes(mapOf(DamageType.Slashing to 6), 8)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the zombie failing on a 7 is defeated after its save`() {
        // Given
        val expected = listOf(hurt(6, DamageType.Slashing), itsSave(7, 10, 11), DEFEATED) to emptyList<Int>()

        // When
        val actual = theFighterBeside().zombieTakes(mapOf(DamageType.Slashing to 6), 7)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `radiant damage drops the zombie without a save`() {
        // Given
        val expected = listOf(hurt(6, DamageType.Radiant), DEFEATED) to listOf(20)

        // When
        val actual = theFighterBeside().zombieTakes(mapOf(DamageType.Radiant to 6), 20)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `radiant damage beside another type drops the zombie without a save`() {
        // Given
        val expected = listOf(hurt(3, DamageType.Slashing), hurt(2, DamageType.Radiant), DEFEATED) to listOf(20)

        // When
        val actual = theFighterBeside().zombieTakes(mapOf(DamageType.Slashing to 3, DamageType.Radiant to 2), 20)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a critical hit's damage drops the zombie without a save`() {
        // Given
        val expected = listOf(hurt(6, DamageType.Slashing, critical = true), DEFEATED) to listOf(20)

        // When
        val actual = theFighterBeside().zombieTakes(mapOf(DamageType.Slashing to 6), 20, critical = true)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `damage that leaves the zombie standing gives no save`() {
        // Given
        val expected = listOf(hurt(3, DamageType.Slashing)) to listOf(20)

        // When
        val actual = theFighterBeside().zombieTakes(mapOf(DamageType.Slashing to 3), 20)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `damage to a zombie already at 0 hit points gives no save`() {
        // Given
        val expected = listOf(hurt(3, DamageType.Slashing)) to listOf(20)

        // When
        val actual = theFighterBeside(aZombie(hp = 0)).zombieTakes(mapOf(DamageType.Slashing to 3), 20)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a goblin warrior dropped to 0 makes no save`() {
        // Given
        val expected = listOf(Occurrence.Own(DndEvent.Damaged(GOBLIN, 6, false, false, DamageType.Slashing)), Occurrence.Told(NarrativeEvent.ActorDefeated(GOBLIN))) to listOf(20)

        // When
        val dice = ScriptedDice(listOf(20))
        val events = anArena(thePlayer(SRD_FIGHTER) to Square(5, 5), aGoblin(hp = 4) to Square(5, 4))
            .dealt(GOBLIN, mapOf(DamageType.Slashing to 6), false, ARENA_RULEBOOK, dice)
        val actual = events to dice.left

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `two types of damage make one save against their sum, the last cut first to leave the zombie at 1`() {
        // Given: 3 Slashing and 4 Fire is 7, so DC 12, which 9 + 3 reaches; 3 of the 7 leaves it at 1, all of it the Slashing
        val expected = listOf(hurt(3, DamageType.Slashing), itsSave(9, 12, 12)) to emptyList<Int>()

        // When
        val actual = theFighterBeside().zombieTakes(mapOf(DamageType.Slashing to 3, DamageType.Fire to 4), 9)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `poison the zombie is immune to adds nothing to the DC`() {
        // Given: 6 Slashing taken and no Poison, so DC 11, which 8 + 3 reaches
        val expected = listOf(hurt(3, DamageType.Slashing), itsSave(8, 11, 11)) to emptyList<Int>()

        // When
        val actual = theFighterBeside().zombieTakes(mapOf(DamageType.Slashing to 6, DamageType.Poison to 5), 8)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the fighter's longsword hit rolls its d20, then its damage, then the zombie's save`() {
        // Given: a 10 hits Armor Class 8 at 15; Savage Attacker keeps the 5 of its two d8s, 8 damage, so DC 13, which 10 + 3 reaches
        val expected = listOf(
            reported(ActorId.PLAYER, LONGSWORD, 10, 15, ZOMBIE, 8, A_HIT),
            hurt(3, DamageType.Slashing),
            itsSave(10, 13, 13),
        ) to emptyList<Int>()

        // When
        val actual = theFighterBeside().swungAt(10, 5, 1, 10)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the hexing warlock's dagger and its curse make one save against their sum, the curse cut first`() {
        // Given: the dagger's 3 on its d4, plus Dexterity's 1, is 4 Piercing, and the curse's 2 on its d6 is 2 Necrotic,
        // rolled after it: 6, so DC 11, which 8 + 3 reaches; 3 of the 6 leaves the zombie at 1, all of it Piercing
        val hexed = theFighterBeside(aZombie().copy(effects = listOf(hexedInRound()))).withOutsider(aWarlockHexing(), Square(6, 4))
        val expected = listOf(hurt(3, DamageType.Piercing), itsSave(8, 11, 11)) to emptyList<Int>()

        // When
        val dice = ScriptedDice(listOf(3, 2, 8))
        val events = hexed.hit(ALLY, DAGGER, ZOMBIE, false, Edge.None, false, null, null, ARENA_RULEBOOK, dice).events
        val actual = events.filter { (it as? Occurrence.Own)?.event.let { event -> event is DndEvent.RollReported || event is DndEvent.Damaged } } to dice.left

        // Then
        assertEquals(expected, actual)
    }
}
