package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.ability.Ability
import com.yonatankarp.reroll.dnd.check.Dc
import com.yonatankarp.reroll.dnd.damage.DamageType
import com.yonatankarp.reroll.dnd.dice.ScriptedDice
import com.yonatankarp.reroll.dnd.dice.face
import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.dnd.monster.Monster
import com.yonatankarp.reroll.dnd.state.ActiveEffect
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.dnd.state.Modifier
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.event.NarrativeEvent
import com.yonatankarp.reroll.kernel.event.Occurrence
import kotlin.test.Test
import kotlin.test.assertEquals

// The SRD zombie at 4 Hit Points beside the fighter, taking damage outside a hit. Damage that drops it to 0 has it save
// with a DC of 5 plus the damage it took, rolled after the damage: on a success it is left at 1 Hit Point, the damage
// told cut to what leaves it there, temporary Hit Points included; on a failure it is defeated; either way the saves
// damage gives it again come after. Radiant damage, a Critical Hit's, damage that leaves it standing, damage to a zombie
// already at 0 and massive damage killing a party-side zombie outright give no save, and neither does a goblin warrior,
// which has no Undead Fortitude, unless it has taken the zombie's form. A party-side zombie held at 1 is not downed.

/** [hits] dealt to the zombie on d20s showing [faces]: the events and the faces left. */
private fun DndState.zombieTakes(hits: Map<DamageType, Int>, vararg faces: Int, critical: Boolean = false): Pair<List<Occurrence<DndEvent>>, List<Int>> {
    val dice = ScriptedDice(faces.toList())
    return dealt(ZOMBIE, null, hits, critical, ARENA_RULEBOOK, dice) to dice.left
}

class UndeadFortitudeTest {
    @Test
    fun `the zombie dropped by 6 damage saves on an 8 against DC 11 and is left at 1 hit point`() {
        // Given
        val expected = listOf(theZombieHurt(3, DamageType.Slashing, held = 3), theZombieHoldingOn(8, 11, 11)) to emptyList<Int>()

        // When
        val actual = theFighterBesideTheZombie().zombieTakes(mapOf(DamageType.Slashing to 6), 8)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the zombie failing on a 7 is defeated after its save`() {
        // Given
        val expected = listOf(theZombieHurt(6, DamageType.Slashing), theZombieHoldingOn(7, 10, 11), THE_ZOMBIE_DEFEATED) to emptyList<Int>()

        // When
        val actual = theFighterBesideTheZombie().zombieTakes(mapOf(DamageType.Slashing to 6), 7)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `radiant damage drops the zombie without a save`() {
        // Given
        val expected = listOf(theZombieHurt(6, DamageType.Radiant), THE_ZOMBIE_DEFEATED) to listOf(20)

        // When
        val actual = theFighterBesideTheZombie().zombieTakes(mapOf(DamageType.Radiant to 6), 20)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `radiant damage beside another type drops the zombie without a save`() {
        // Given
        val expected = listOf(theZombieHurt(3, DamageType.Slashing), theZombieHurt(2, DamageType.Radiant), THE_ZOMBIE_DEFEATED) to listOf(20)

        // When
        val actual = theFighterBesideTheZombie().zombieTakes(mapOf(DamageType.Slashing to 3, DamageType.Radiant to 2), 20)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a critical hit's damage drops the zombie without a save`() {
        // Given
        val expected = listOf(theZombieHurt(6, DamageType.Slashing, critical = true), THE_ZOMBIE_DEFEATED) to listOf(20)

        // When
        val actual = theFighterBesideTheZombie().zombieTakes(mapOf(DamageType.Slashing to 6), 20, critical = true)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `damage that leaves the zombie standing gives no save`() {
        // Given
        val expected = listOf(theZombieHurt(3, DamageType.Slashing)) to listOf(20)

        // When
        val actual = theFighterBesideTheZombie().zombieTakes(mapOf(DamageType.Slashing to 3), 20)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `damage to a zombie already at 0 hit points gives no save`() {
        // Given
        val expected = listOf(theZombieHurt(3, DamageType.Slashing)) to listOf(20)

        // When
        val actual = theFighterBesideTheZombie(aZombie(hp = 0)).zombieTakes(mapOf(DamageType.Slashing to 3), 20)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a goblin warrior dropped to 0 makes no save`() {
        // Given
        val fight = anArena(thePlayer(SRD_FIGHTER) to Square(5, 5), aGoblin(hp = 4) to Square(5, 4))
        val dice = ScriptedDice(listOf(20))
        val expected = listOf(Occurrence.Own(DndEvent.Damaged(GOBLIN, 6, false, false, DamageType.Slashing)), Occurrence.Told(NarrativeEvent.ActorDefeated(GOBLIN))) to listOf(20)

        // When
        val events = fight.dealt(GOBLIN, null, mapOf(DamageType.Slashing to 6), false, ARENA_RULEBOOK, dice)
        val actual = events to dice.left

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `two types of damage make one save against their sum, the last cut first to leave the zombie at 1`() {
        // Given: 3 Slashing and 4 Fire is 7, so DC 12, which 9 + 3 reaches; 3 of the 7 leaves it at 1, all of it the Slashing
        val expected = listOf(theZombieHurt(3, DamageType.Slashing, held = 4), theZombieHoldingOn(9, 12, 12)) to emptyList<Int>()

        // When
        val actual = theFighterBesideTheZombie().zombieTakes(mapOf(DamageType.Slashing to 3, DamageType.Fire to 4), 9)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `poison the zombie is immune to adds nothing to the DC`() {
        // Given: 6 Slashing taken and no Poison, so DC 11, which 8 + 3 reaches
        val expected = listOf(theZombieHurt(3, DamageType.Slashing, held = 3), theZombieHoldingOn(8, 11, 11)) to emptyList<Int>()

        // When
        val actual = theFighterBesideTheZombie().zombieTakes(mapOf(DamageType.Slashing to 6, DamageType.Poison to 5), 8)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `massive damage killing a party-side zombie outright gives no save`() {
        // Given: 19 past its 4 Hit Points leaves 15, its maximum, so it dies outright with three failed death saves
        val expected = listOf(
            Occurrence.Own(DndEvent.Damaged(ZOMBIE, 19, false, true, DamageType.Slashing, Actor.DeathSaves(0, 3))),
            THE_ZOMBIE_DEFEATED,
        ) to listOf(20)

        // When
        val actual = theFighterBesideTheZombie(aZombie(side = Actor.Side.Party)).zombieTakes(mapOf(DamageType.Slashing to 19), 20)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a zombie with temporary hit points held at 1 is told the damage past them too`() {
        // Given: 7 damage, so DC 12, which 9 + 3 reaches; its 2 temporary and 3 of its 4 Hit Points leave it at 1
        val expected = listOf(theZombieHurt(5, DamageType.Slashing, held = 2), theZombieHoldingOn(9, 12, 12)) to emptyList<Int>()

        // When
        val actual = theFighterBesideTheZombie(aZombie(tempHp = 2)).zombieTakes(mapOf(DamageType.Slashing to 7), 9)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a laughing zombie held at 1 saves against the laughter after its fortitude`() {
        // Given: 6 damage, DC 11, which 8 + 3 reaches; then Hideous Laughter's save with Advantage, 15 beside 3, reaches 13
        val laughing = aZombie(effects = LAUGHING_FIT)
        val expected = listOf(theZombieHurt(3, DamageType.Slashing, held = 3), theZombieHoldingOn(8, 11, 11)) + theZombieLaughingItOff(15, 3) to emptyList<Int>()

        // When
        val actual = theFighterBesideTheZombie(laughing).zombieTakes(mapOf(DamageType.Slashing to 6), 8, 15, 3)
            .let { (events, left) -> fortitudeOf(events) to left }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a laughing zombie held at the 1 hit point it had is told 0 damage and saves against the laughter`() {
        // Given: 6 damage, DC 11, which 8 + 3 reaches; none of it leaves its 1 Hit Point; then the laughter's save with
        // Advantage, 15 beside 3, reaches 13
        val laughing = aZombie(hp = 1, effects = LAUGHING_FIT)
        val expected = listOf(theZombieHurt(0, DamageType.Slashing, held = 6), theZombieHoldingOn(8, 11, 11)) + theZombieLaughingItOff(15, 3) to emptyList<Int>()

        // When
        val actual = theFighterBesideTheZombie(laughing).zombieTakes(mapOf(DamageType.Slashing to 6), 8, 15, 3)
            .let { (events, left) -> fortitudeOf(events) to left }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a party-side zombie held at 1 is not told it is downed`() {
        // Given: 6 damage, DC 11, which 8 + 3 reaches
        val expected = listOf(theZombieHurt(3, DamageType.Slashing, held = 3), theZombieHoldingOn(8, 11, 11)) to emptyList<Int>()

        // When
        val actual = theFighterBesideTheZombie(aZombie(side = Actor.Side.Party)).zombieTakes(mapOf(DamageType.Slashing to 6), 8)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a goblin warrior in the zombie's form holds on as the zombie does`() {
        // Given: the form's stat block prints Undead Fortitude and its Constitution of 16: 6 damage, DC 11, which 8 + 3
        // reaches, leaving the goblin's 4 Hit Points at 1
        val inForm = ActiveEffect(
            ActiveEffect.Source.of("test:form"), ActorId.PLAYER,
            ActiveEffect.What.Changes(Modifier.Form(Monster.Id(SRD_ZOMBIE), emptySet())), ActiveEffect.Lasts.UntilEnded,
        )
        val fight = anArena(thePlayer(SRD_FIGHTER) to Square(5, 5), aGoblin(hp = 4, effects = listOf(inForm)) to Square(5, 4))
        val dice = ScriptedDice(listOf(8))
        val expected = listOf(
            Occurrence.Own(DndEvent.Damaged(GOBLIN, 3, false, false, DamageType.Slashing, held = 3)),
            Occurrence.Own(DndEvent.RollReported(GOBLIN, face(8), 11, DndEvent.RollReported.Against.Save(Ability.Constitution, Dc.of(11)))),
        ) to emptyList<Int>()

        // When
        val actual = fight.dealt(GOBLIN, null, mapOf(DamageType.Slashing to 6), false, ARENA_RULEBOOK, dice) to dice.left

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `two types of damage both still dealing some leave what was held off on the last`() {
        // Given: 1 Slashing and 5 Fire, DC 11, which 8 + 3 reaches; 3 of the Fire is cut to leave the zombie at 1
        val expected = listOf(
            theZombieHurt(1, DamageType.Slashing),
            theZombieHurt(2, DamageType.Fire, held = 3),
            theZombieHoldingOn(8, 11, 11),
        ) to emptyList<Int>()

        // When
        val actual = theFighterBesideTheZombie().zombieTakes(mapOf(DamageType.Slashing to 1, DamageType.Fire to 5), 8)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a party-side zombie held at the 1 hit point it had keeps no death save its damage at 0 failed`() {
        // Given: 2 Slashing drops it to 0 and 3 Fire lands there, failing a death save; 5, DC 10, which 7 + 3 reaches,
        // and all of it is cut, the Fire told as 0 with no death save failed
        val expected = listOf(
            Occurrence.Own(DndEvent.Damaged(ZOMBIE, 0, false, false, DamageType.Fire, held = 5)),
            theZombieHoldingOn(7, 10, 10),
        ) to emptyList<Int>()

        // When
        val actual = theFighterBesideTheZombie(aZombie(hp = 1, side = Actor.Side.Party))
            .zombieTakes(mapOf(DamageType.Slashing to 2, DamageType.Fire to 3), 7)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a zombie in a giant fly's form has no undead fortitude`() {
        // Given: the form's statistics replace the zombie's own, and the fly's stat block prints none
        val inForm = ActiveEffect(
            ActiveEffect.Source.of("test:form"), ActorId.PLAYER,
            ActiveEffect.What.Changes(Modifier.Form(Monster.Id(GIANT_FLY), emptySet())), ActiveEffect.Lasts.UntilEnded,
        )
        val expected = listOf(theZombieHurt(6, DamageType.Slashing), THE_ZOMBIE_DEFEATED) to listOf(20)

        // When
        val actual = theFighterBesideTheZombie(aZombie(effects = listOf(inForm))).zombieTakes(mapOf(DamageType.Slashing to 6), 20)

        // Then
        assertEquals(expected, actual)
    }
}
