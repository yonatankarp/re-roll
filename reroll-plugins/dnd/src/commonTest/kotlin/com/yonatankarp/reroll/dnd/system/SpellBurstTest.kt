package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.ability.Ability
import com.yonatankarp.reroll.dnd.action.KnownAction
import com.yonatankarp.reroll.dnd.condition.Condition
import com.yonatankarp.reroll.dnd.damage.DamageType
import com.yonatankarp.reroll.dnd.dice.Edge
import com.yonatankarp.reroll.dnd.dice.ScriptedDice
import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.dnd.grid.ground.Terrain
import com.yonatankarp.reroll.dnd.spellcasting.HELLISH_REBUKE
import com.yonatankarp.reroll.dnd.state.ActiveEffect
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.content.ContentId
import com.yonatankarp.reroll.kernel.decision.Next
import com.yonatankarp.reroll.kernel.event.Occurrence
import kotlin.test.Test
import kotlin.test.assertEquals

// A stat block's Ice Knife whose shard explodes, hit or miss: the target and each creature within 5 feet of it, the
// caster and its allies among them, make a Dexterity save against DC 19 or take the 2d6 Cold rolled once, none on a
// success, each with the cover it has from the target's square and with Magic Resistance as against a spell. The caster
// on 5,4, its turn, with 200 Hit Points; the fighter 30 feet off on 5,10, so the ranged attack has no Disadvantage.

private val PLAYER = ActorId.PLAYER
private val CASTER = ActorId("m")
private val RIVAL = ActorId("rival")
private val ICE_KNIFE = KnownAction.Id.Printed(0)

/** The burst's 2d6, rolled 3 and 4. */
private val SEVEN_COLD = mapOf(DamageType.Cold to 7)

/** The caster of [statBlock] on [at], then [others] each on its square, in that Initiative order. */
private fun aFight(
    vararg others: Pair<Actor, Square>,
    statBlock: ContentId = BURSTING_ICE_KNIFE,
    at: Square = Square(5, 4),
    terrain: Terrain = openGround(30, 30),
): DndState = anArena(aGoblin(CASTER, hp = 200, statBlock = statBlock) to at, *others, terrain = terrain)

private fun aFightWithTheFighter(vararg others: Pair<Actor, Square>): DndState = aFight(thePlayer(SRD_FIGHTER) to Square(5, 10), *others)

/** The caster's Ice Knife at [target], played through on dice showing [faces]. */
private fun DndState.knifed(target: ActorId, vararg faces: Int): Played =
    played(DndFrame.TakeAction(CASTER, TurnChoice.Use(ICE_KNIFE, target, TurnChoice.Use.Looks.HitPoints(12))), *faces)

private fun Played.damaged(): List<DndEvent.Damaged> = events.mapNotNull { (it as? Occurrence.Own)?.event as? DndEvent.Damaged }

private fun Played.savesOf(creature: ActorId): List<DndEvent.RollReported> = events
    .mapNotNull { (it as? Occurrence.Own)?.event as? DndEvent.RollReported }
    .filter { it.actor == creature && it.against is DndEvent.RollReported.Against.Save }

private fun cold(creature: ActorId, amount: Int) = DndEvent.Damaged(creature, amount, critical = false, massive = false, type = DamageType.Cold)

/** A wizard of the party knowing Hellish Rebuke as its only levelled spell, with 20 Hit Points. */
private fun aRebukingCompanion(): Actor {
    val wizard = aWizardOnlyKnowing(HELLISH_REBUKE, 1, 20)
    return Actor(
        RIVAL, Actor.Side.Party, 20, 0, wizard.deathSaves, emptyList(), wizard.exhaustion, Actor.Budget.Whole,
        emptyList(), Actor.Spent.Nothing, wizard.inventory, wizard.build, heroicInspiration = false, monster = null,
        pregen = wizard.pregen,
    )
}

/** A Hold spell [holder] keeps up by Concentration. */
private val HOLD = ActiveEffect.Source.of("test:spell/hold")

/** The Paralyzed condition [holder]'s Hold spell leaves, lasting while it concentrates. */
private fun heldBy(holder: ActorId) = ActiveEffect(HOLD, holder, ActiveEffect.What.Has(Condition.Paralyzed), ActiveEffect.Lasts.WhileConcentrating)

class SpellBurstTest {
    @Test
    fun `an ice knife that misses still bursts on its target, which fails its save and takes the cold`() {
        // Given: a 1 misses; the burst's 2d6 shows 3 and 4; the fighter's save shows 1
        val expected = listOf(cold(PLAYER, 7))

        // When
        val actual = aFightWithTheFighter().knifed(PLAYER, 1, 3, 4, 1).damaged()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an ice knife that hits deals its piercing, then bursts`() {
        // Given: a 15 hits; the d10 shows 7; the burst's 2d6 shows 3 and 4; the fighter's save shows 1
        val expected = listOf(DndEvent.Damaged(PLAYER, 7, critical = false, massive = false, type = DamageType.Piercing), cold(PLAYER, 7))

        // When
        val actual = aFightWithTheFighter().knifed(PLAYER, 15, 7, 3, 4, 1).damaged()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a creature that succeeds on its save takes none of the burst`() {
        // Given: a 1 misses; the fighter's save shows 20
        val expected = emptyList<DndEvent.Damaged>() to listOf(20)

        // When
        val played = aFightWithTheFighter().knifed(PLAYER, 1, 3, 4, 20)
        val actual = played.damaged() to played.savesOf(PLAYER).map { it.natural.value }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the burst catches each creature within 5 feet of the target, the caster's ally as well, and none farther`() {
        // Given: a goblin of the caster's side beside the fighter, the party's ally a diagonal from it, a second goblin 10 feet off
        val fight = aFightWithTheFighter(aGoblin() to Square(5, 11), aGoblin(GOBLIN_2) to Square(5, 12), anAlly() to Square(6, 11))
        val expected = listOf(PLAYER, GOBLIN, ALLY)

        // When
        val actual = fight.burstOf(CASTER, ICE_KNIFE, PLAYER, ARENA_RULEBOOK, ScriptedDice(listOf(3, 4)))?.caught

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a creature behind total cover from the target's square is not caught`() {
        // Given: a 10-foot burst; a wall three squares long between the fighter and the goblin 10 feet east, none to the
        // second goblin 10 feet south
        val walled = groundWith(walls = setOf(Square(6, 9), Square(6, 10), Square(6, 11)))
        val fight = aFight(
            thePlayer(SRD_FIGHTER) to Square(5, 10), aGoblin() to Square(7, 10), aGoblin(GOBLIN_2) to Square(5, 12),
            statBlock = WIDE_ICE_KNIFE, terrain = walled,
        )
        val expected = listOf(PLAYER, GOBLIN_2)

        // When
        val actual = fight.burstOf(CASTER, ICE_KNIFE, PLAYER, ARENA_RULEBOOK, ScriptedDice(listOf(3, 4)))?.caught

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the caster beside its target is caught in its own burst`() {
        // Given
        val fight = aFight(thePlayer(SRD_FIGHTER) to Square(5, 5))
        val expected = listOf(CASTER, PLAYER)

        // When
        val actual = fight.burstOf(CASTER, ICE_KNIFE, PLAYER, ARENA_RULEBOOK, ScriptedDice(listOf(3, 4)))?.caught

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the burst rolls its damage once for everyone it catches`() {
        // Given
        val fight = aFightWithTheFighter(aGoblin() to Square(5, 11))
        val expected = DndFrame.Burst(CASTER, ICE_KNIFE, PLAYER, SEVEN_COLD, listOf(PLAYER, GOBLIN), emptyList())

        // When
        val actual = fight.burstOf(CASTER, ICE_KNIFE, PLAYER, ARENA_RULEBOOK, ScriptedDice(listOf(3, 4)))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an attack with no burst goes off in none`() {
        // Given
        val fight = aFight(thePlayer(SRD_FIGHTER) to Square(5, 10), statBlock = LONE_ICE_KNIFE)
        val expected: DndFrame.Burst? = null

        // When
        val actual = fight.burstOf(CASTER, ICE_KNIFE, PLAYER, ARENA_RULEBOOK, ScriptedDice(emptyList()))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a creature saves with the cover it has from the target's square, not from the caster`() {
        // Given: a 10-foot burst; the caster straight north of a goblin 10 feet east of the fighter, a second goblin
        // between the fighter and it; a 15 on the goblin's save, +2 and +2 for half cover, meets DC 19
        val fight = aFight(
            thePlayer(SRD_FIGHTER) to Square(5, 10), aGoblin(GOBLIN_2) to Square(6, 10), aGoblin() to Square(7, 10),
            statBlock = WIDE_ICE_KNIFE, at = Square(7, 4),
        )
        val expected = listOf(aSave(GOBLIN, Ability.Dexterity, 19, 15, 19)) to listOf(cold(PLAYER, 7), cold(GOBLIN_2, 7))

        // When
        val played = fight.knifed(PLAYER, 1, 3, 4, 1, 1, 15)
        val actual = played.savesOf(GOBLIN) to played.damaged()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a creature with magic resistance saves against the burst with advantage`() {
        // Given: the magic-resistant goblin beside the fighter rolls 5 and 18, keeping 18, +2
        val fight = aFightWithTheFighter(aGoblin(statBlock = MAGIC_RESISTANT_GOBLIN) to Square(5, 11))
        val expected = listOf(aSave(GOBLIN, Ability.Dexterity, 19, 18, 20, setAside = 5))

        // When
        val actual = fight.knifed(PLAYER, 1, 3, 4, 1, 5, 18).savesOf(GOBLIN)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a lucky player caught is asked about a luck point before its save`() {
        // Given
        val fight = aFight(aLuckyWizard() to Square(5, 10))
        val expected = DndFrame.Burst(CASTER, ICE_KNIFE, PLAYER, SEVEN_COLD, listOf(PLAYER), emptyList())

        // When
        val actual = (fight.knifed(PLAYER, 1, 3, 4).asked as? LuckOffer)?.roll

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a creature dead by its turn to save makes no save`() {
        // Given: the goblin beside the fighter already dead, so only the fighter rolls its 1 and takes the cold
        val fight = aFightWithTheFighter(aGoblin(hp = 0) to Square(5, 11))
        val expected = listOf(1) to listOf(cold(PLAYER, 7))

        // When
        val played = fight.played(DndFrame.Burst(CASTER, ICE_KNIFE, PLAYER, SEVEN_COLD, listOf(PLAYER, GOBLIN), emptyList()), 1)
        val actual = naturalsOf(played.events) to played.damaged()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the saves stop at a creature that may strike back, the rest left to save once it has`() {
        // Given: the rebuking companion, the burst's target, fails its save on a 1
        val fight = aFight(aRebukingCompanion() to Square(5, 10), aGoblin() to Square(5, 11))
        val expected: List<Next<DndFrame, DndResume>> = listOf(
            Next.Run(DndFrame.OfferReaction(Trigger.Damaged(RIVAL, CASTER, 7))),
            Next.Run(DndFrame.Burst(CASTER, ICE_KNIFE, RIVAL, SEVEN_COLD, listOf(GOBLIN), emptyList())),
        )

        // When
        val actual = ARENA_RULES.runFrame(DndFrame.Burst(CASTER, ICE_KNIFE, RIVAL, SEVEN_COLD, listOf(RIVAL, GOBLIN), emptyList()), fight, ScriptedDice(listOf(1))).next

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a hit bursts once it is dealt, before the look at the fight`() {
        // Given: the d10 shows 7, the burst's 2d6 3 and 4
        val fight = aFightWithTheFighter()
        val expected: List<Next<DndFrame, DndResume>> = listOf(
            Next.Run(DndFrame.Burst(CASTER, ICE_KNIFE, PLAYER, SEVEN_COLD, listOf(PLAYER), emptyList())),
            Next.Run(DndFrame.CheckCombatEnd),
        )

        // When
        val actual = ARENA_RULES.runFrame(DndFrame.ApplyHit(CASTER, ICE_KNIFE, PLAYER, critical = false, edge = Edge.None), fight, ScriptedDice(listOf(7, 3, 4))).next

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a hit's target strikes back before the burst goes off`() {
        // Given: the rebuking companion takes the d10's 7 piercing
        val fight = aFight(aRebukingCompanion() to Square(5, 10))
        val expected: List<Next<DndFrame, DndResume>> = listOf(
            Next.Run(DndFrame.OfferReaction(Trigger.Damaged(RIVAL, CASTER, 7))),
            Next.Run(DndFrame.Burst(CASTER, ICE_KNIFE, RIVAL, SEVEN_COLD, listOf(RIVAL), emptyList())),
            Next.Run(DndFrame.CheckCombatEnd),
        )

        // When
        val actual = ARENA_RULES.runFrame(DndFrame.ApplyHit(CASTER, ICE_KNIFE, RIVAL, critical = false, edge = Edge.None), fight, ScriptedDice(listOf(7, 3, 4))).next

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a hit warded into a miss still bursts`() {
        // Given: the wizard's Shield turns the 14 against its Armor Class 12
        val fight = aFight(aWizard(1) to Square(5, 10))
        val hit = DndFrame.ApplyHit(CASTER, ICE_KNIFE, PLAYER, critical = false, edge = Edge.None)
        val expected = listOf(DndFrame.Burst(CASTER, ICE_KNIFE, PLAYER, SEVEN_COLD, listOf(PLAYER), emptyList()))

        // When
        val actual = ARENA_RULES.runFrame(DndFrame.React(PLAYER, castingShield(), Trigger.Hit(hit, 14, 12)), fight, ScriptedDice(listOf(3, 4))).next
            .mapNotNull { (it as? Next.Run)?.frame as? DndFrame.Burst }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a caster that loses its hold to its own burst frees the held hero before the hero saves`() {
        // Given: the caster, concentrating on a Hold that paralyzes the fighter beside it, is caught first; its save shows
        // 1, the 7 cold calls for a DC 10 Concentration save that shows 1; the fighter, no longer Paralyzed, rolls 20
        val holding = aGoblin(CASTER, hp = 200, statBlock = BURSTING_ICE_KNIFE).copy(concentratingOn = HOLD)
        val fight = anArena(holding to Square(5, 4), thePlayer(SRD_FIGHTER).copy(effects = listOf(heldBy(CASTER))) to Square(5, 5))
        val expected = listOf(20) to listOf(cold(CASTER, 7))

        // When
        val played = fight.played(DndFrame.Burst(CASTER, ICE_KNIFE, PLAYER, SEVEN_COLD, listOf(CASTER, PLAYER), emptyList()), 1, 1, 20)
        val actual = played.savesOf(PLAYER).map { it.natural.value } to played.damaged()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a hero that loses its hold to the burst frees the held foe before the foe saves`() {
        // Given: the fighter, concentrating on a Hold that paralyzes the goblin beside it, is caught first; its save shows
        // 1, the 7 cold calls for a DC 10 Concentration save that shows 1; the goblin, no longer Paralyzed, rolls 20
        val holder = thePlayer(SRD_FIGHTER).copy(concentratingOn = HOLD)
        val fight = aFight(holder to Square(5, 10), aGoblin().copy(effects = listOf(heldBy(PLAYER))) to Square(5, 11))
        val expected = listOf(20) to listOf(cold(PLAYER, 7))

        // When
        val played = fight.played(DndFrame.Burst(CASTER, ICE_KNIFE, PLAYER, SEVEN_COLD, listOf(PLAYER, GOBLIN), emptyList()), 1, 1, 20)
        val actual = played.savesOf(GOBLIN).map { it.natural.value } to played.damaged()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a burst whose target is no longer in the fight lets pass, no one saving`() {
        // Given: the burst names a rival that is not in the fight
        val expected = emptyList<Occurrence<DndEvent>>() to emptyList<Next<DndFrame, DndResume>>()

        // When
        val result = ARENA_RULES.runFrame(DndFrame.Burst(CASTER, ICE_KNIFE, RIVAL, SEVEN_COLD, listOf(PLAYER), emptyList()), aFightWithTheFighter(), ScriptedDice(listOf(1)))
        val actual = result.events to result.next

        // Then
        assertEquals(expected, actual)
    }
}
