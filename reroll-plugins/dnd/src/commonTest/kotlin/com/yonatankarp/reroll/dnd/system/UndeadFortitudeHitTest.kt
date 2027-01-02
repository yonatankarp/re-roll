package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.action.KnownAction
import com.yonatankarp.reroll.dnd.damage.DamageType
import com.yonatankarp.reroll.dnd.dice.Edge
import com.yonatankarp.reroll.dnd.dice.ScriptedDice
import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.dnd.state.ActiveEffect
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.decision.Next
import com.yonatankarp.reroll.kernel.event.Occurrence
import kotlin.test.Test
import kotlin.test.assertEquals

// The SRD zombie at 4 Hit Points hit by a weapon: the fighter's longsword from 5,5, or the warlock companion's dagger
// (1d4 + 1 Piercing) from 6,4, its Hex's 1d6 Necrotic rolled after it. A hit's parts are one instance of damage, so the
// zombie makes one Undead Fortitude save against their sum, after every damage die, and only then the saves damage
// gives it again, held at the 1 Hit Point it had too, its damage then told as 0; a Critical Hit gives none; held at 1,
// it has not dropped on the turn of the one whose mark it bears. A laughing goblin hit by the dagger and the curse,
// neither dropping it, makes one save against the laughter for the hit.

private val PLAYER = ActorId.PLAYER

/** [attacker]'s [action] hitting the zombie in this fight, [critical] or not, on dice showing [faces]: what it did, and the faces left. */
private fun DndState.theZombieStruck(
    attacker: ActorId,
    action: KnownAction.Id,
    vararg faces: Int,
    critical: Boolean = false,
): Pair<List<Occurrence<DndEvent>>, List<Int>> {
    val dice = ScriptedDice(faces.toList())
    return hit(attacker, action, ZOMBIE, critical, Edge.None, false, null, null, ARENA_RULEBOOK, dice).events to dice.left
}

/** The fighter's longsword swung at the zombie on dice showing [faces], every frame it gives run in turn: what it did, and the faces left. */
private fun DndState.swungAt(vararg faces: Int): Pair<List<Occurrence<DndEvent>>, List<Int>> {
    val dice = ScriptedDice(faces.toList())
    val frames = ArrayDeque(listOf<DndFrame>(DndFrame.AttackRoll(PLAYER, LONGSWORD, ZOMBIE)))
    var now = this
    val events = mutableListOf<Occurrence<DndEvent>>()
    while (frames.isNotEmpty()) {
        val result = ARENA_RULES.runFrame(frames.removeFirst(), now, dice)
        events += result.events
        now = now.after(result.events)
        result.next.reversed().forEach { next -> (next as? Next.Run)?.let { frames.addFirst(it.frame) } }
    }
    return events to dice.left
}

/** The hexing warlock first in the order on 6,4, the zombie it cursed and the fighter after it. */
private fun theWarlockHexingTheZombie(hp: Int = 4): DndState = anArena(
    aWarlockHexing() to Square(6, 4), aZombie(hp = hp, effects = listOf(hexedInRound())) to Square(5, 4), thePlayer(SRD_FIGHTER) to Square(5, 5),
)

/** The player's [action] hit on the zombie under [rules], every frame it queues run in turn, on dice showing [faces]: the zombie's effects after, and the faces left. */
private fun DndState.zombieHitBy(rules: DndSystem, action: KnownAction.Id, vararg faces: Int): Pair<List<ActiveEffect>, List<Int>> {
    val dice = ScriptedDice(faces.toList())
    val frames = ArrayDeque(listOf<DndFrame>(DndFrame.ApplyHit(PLAYER, action, ZOMBIE, critical = false, edge = Edge.None)))
    var now = this
    while (frames.isNotEmpty()) {
        val result = rules.runFrame(frames.removeFirst(), now, dice)
        now = now.after(result.events)
        result.next.reversed().forEach { next -> (next as? Next.Run)?.let { frames.addFirst(it.frame) } }
    }
    return now.actors.getValue(ZOMBIE).effects to dice.left
}

private fun Pair<List<Occurrence<DndEvent>>, List<Int>>.read() = fortitudeOf(first) to second

private fun Pair<List<Occurrence<DndEvent>>, List<Int>>.marksDropped() =
    first.mapNotNull { ((it as? Occurrence.Own)?.event as? DndEvent.OncePerTurnUsed)?.takeIf { used -> used.mark == Actor.TurnMark.MARK_DROPPED } }

class UndeadFortitudeHitTest {
    @Test
    fun `the fighter's longsword hit rolls its d20, then its damage, then the zombie's save`() {
        // Given: a 10 hits Armor Class 8 at 15; Savage Attacker keeps the 5 of its two d8s, 8 damage, so DC 13, which 10 + 3 reaches
        val expected = listOf(
            reported(PLAYER, LONGSWORD, 10, 15, ZOMBIE, 8, A_HIT),
            theZombieHurt(3, DamageType.Slashing, held = 5),
            theZombieHoldingOn(10, 13, 13),
        ) to emptyList<Int>()

        // When
        val actual = theFighterBesideTheZombie().swungAt(10, 5, 1, 10).read()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the hexing warlock's dagger and its curse make one save against their sum, the curse cut first`() {
        // Given: the dagger's 3 on its d4, plus Dexterity's 1, is 4 Piercing, and the curse's 2 on its d6 is 2 Necrotic,
        // rolled after it: 6, so DC 11, which 8 + 3 reaches; 3 of the 6 leaves the zombie at 1, all of it Piercing
        val hexed = theWarlockHexingTheZombie()
        val expected = listOf(theZombieHurt(3, DamageType.Piercing, held = 3), theZombieHoldingOn(8, 11, 11)) to emptyList<Int>()

        // When
        val actual = hexed.theZombieStruck(ALLY, DAGGER, 3, 2, 8).read()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the laughing zombie held at 1 by the longsword's hit saves against the laughter after its fortitude`() {
        // Given: Savage Attacker keeps the 5 of its two d8s, 8 damage, so DC 13, which 10 + 3 reaches; then Hideous
        // Laughter's save with Advantage, 15 beside 3, reaches 13
        val laughing = theFighterBesideTheZombie(aZombie(effects = LAUGHING_FIT))
        val expected = listOf(theZombieHurt(3, DamageType.Slashing, held = 5), theZombieHoldingOn(10, 13, 13)) + theZombieLaughingItOff(15, 3) to emptyList<Int>()

        // When
        val actual = laughing.theZombieStruck(PLAYER, LONGSWORD, 5, 1, 10, 15, 3).read()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the longsword's critical hit drops the zombie without a save`() {
        // Given: Savage Attacker rolls the doubled 2d8 twice, all ones, so 2 + 3 = 5 damage
        val expected = listOf(theZombieHurt(5, DamageType.Slashing, critical = true), THE_ZOMBIE_DEFEATED) to listOf(20)

        // When
        val actual = theFighterBesideTheZombie().theZombieStruck(PLAYER, LONGSWORD, 1, 1, 1, 1, 20, critical = true).read()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the hexed zombie held at 1 on the warlock's turn has not dropped on it`() {
        // Given
        val hexed = theWarlockHexingTheZombie()
        val expected = emptyList<DndEvent.OncePerTurnUsed>()

        // When
        val actual = hexed.theZombieStruck(ALLY, DAGGER, 3, 2, 8).marksDropped()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the hexed zombie failing its save on the warlock's turn has dropped on it`() {
        // Given: 7 + 3 misses DC 11
        val hexed = theWarlockHexingTheZombie()
        val expected = listOf(DndEvent.OncePerTurnUsed(ALLY, Actor.TurnMark.MARK_DROPPED))

        // When
        val actual = hexed.theZombieStruck(ALLY, DAGGER, 3, 2, 7).marksDropped()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the laughing zombie at 1 hit point held there by the longsword's hit is told 0 damage and saves against the laughter`() {
        // Given: Savage Attacker keeps the 5 of its two d8s, 8 damage, so DC 13, which 10 + 3 reaches; none of it leaves
        // its 1 Hit Point; then Hideous Laughter's save with Advantage, 15 beside 3, reaches 13
        val laughing = theFighterBesideTheZombie(aZombie(hp = 1, effects = LAUGHING_FIT))
        val expected = listOf(theZombieHurt(0, DamageType.Slashing, held = 8), theZombieHoldingOn(10, 13, 13)) + theZombieLaughingItOff(15, 3) to emptyList<Int>()

        // When
        val actual = laughing.theZombieStruck(PLAYER, LONGSWORD, 5, 1, 10, 15, 3).read()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the laughing hexed goblin hit by the warlock's dagger and its curse makes one save against the laughter`() {
        // Given: 3 on the d4 is 4 Piercing, then 2 on the curse's d6 is 2 Necrotic; the laughter's save with Advantage,
        // 5 beside 3, less 1 for the goblin's Wisdom, is 4 and misses 13, and no other save is made for the hit
        val fight = anArena(aWarlockHexing() to Square(6, 4), aGoblin(effects = LAUGHING_FIT + hexedInRound()) to Square(5, 4))
        val dice = ScriptedDice(listOf(3, 2, 5, 3))
        val expected = listOf(
            Occurrence.Own(DndEvent.Damaged(GOBLIN, 4, false, false, DamageType.Piercing)),
            Occurrence.Own(DndEvent.Damaged(GOBLIN, 2, false, false, DamageType.Necrotic)),
            theGoblinSavingAgainstLaughter(5, 4, setAside = 3),
        ) to emptyList<Int>()

        // When
        val events = fight.hit(ALLY, DAGGER, GOBLIN, false, Edge.None, false, null, null, ARENA_RULEBOOK, dice).events
        val actual = fortitudeOf(events) to dice.left

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the hexed zombie held at the 1 hit point it had by the dagger and its curse is told 0 of the curse's damage, the last`() {
        // Given: 4 Piercing, then 2 Necrotic: 6, so DC 11, which 8 + 3 reaches; none of it leaves its 1 Hit Point, and
        // the last of it, the curse's, is told
        val hexed = theWarlockHexingTheZombie(hp = 1)
        val expected = listOf(
            Occurrence.Own(DndEvent.Damaged(ZOMBIE, 0, false, false, DamageType.Necrotic, held = 6)),
            theZombieHoldingOn(8, 11, 11),
        ) to emptyList<Int>()

        // When
        val actual = hexed.theZombieStruck(ALLY, DAGGER, 3, 2, 8).read()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the concentrating zombie held at the 1 hit point it had by the longsword saves to keep concentration`() {
        // Given: a 10 hits; Savage Attacker keeps the 5 of its two d8s, 8 damage, DC 13, which 10 + 3 reaches; none of it
        // leaves its 1 Hit Point; then Concentration's save against DC 10, 12 + 3
        val concentrating = aZombie(hp = 1).copy(concentratingOn = ActiveEffect.Source.of("test:kept-up"))
        val expected = listOf(
            reported(PLAYER, LONGSWORD, 10, 15, ZOMBIE, 8, A_HIT),
            theZombieHurt(0, DamageType.Slashing, held = 8),
            theZombieHoldingOn(10, 13, 13),
            theZombieHoldingOn(12, 15, 10),
        ) to emptyList<Int>()

        // When
        val actual = theFighterBesideTheZombie(concentrating).swungAt(10, 5, 1, 10, 12).read()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the zombie held at the 1 hit point it had by the fighter's shortbow is vexed`() {
        // Given: Savage Attacker keeps the 4 of its two d6s; its save, 15 + 3, reaches the DC whatever Dexterity adds;
        // none of the damage leaves its 1 Hit Point, yet it took it, so Vex marks it
        val expected = listOf(vexing(PLAYER)) to emptyList<Int>()

        // When
        val actual = theFighterBesideTheZombie(aZombie(hp = 1)).zombieHitBy(ARENA_RULES, SHORTBOW, 4, 1, 15)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the zombie held at the 1 hit point it had by the fighter's club is slowed`() {
        // Given: Savage Attacker keeps the 3 of its two d4s; its save, 15 + 3, reaches the DC; none of the damage leaves
        // its 1 Hit Point, yet it took it, so Slow slows it
        val clubbing = anArena(theFighterMastering("club") to Square(5, 5), aZombie(hp = 1) to Square(5, 4))
        val expected = listOf(slowedBy(PLAYER)) to emptyList<Int>()

        // When
        val actual = clubbing.zombieHitBy(MASTERY_RULES, swinging("club"), 3, 1, 15)

        // Then
        assertEquals(expected, actual)
    }
}
