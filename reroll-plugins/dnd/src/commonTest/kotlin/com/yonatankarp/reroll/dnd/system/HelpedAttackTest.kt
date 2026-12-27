package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.dice.ScriptedDice
import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.dnd.spellcasting.spellId
import com.yonatankarp.reroll.dnd.state.ActiveEffect
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.dnd.state.Modifier
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.decision.Next
import com.yonatankarp.reroll.kernel.decision.Option
import com.yonatankarp.reroll.kernel.event.Occurrence
import kotlin.test.Test
import kotlin.test.assertEquals

// The next attack roll at a creature Help opened has Advantage, whoever of the helper's allies makes it, and ends each
// such effect on it, hit or miss, though not while the player is still asked whether to reroll a miss. The helper's own
// attack neither gains nor spends its help; a spell's opening favours its caster too. The fighter on 5,5, a goblin warrior on
// 5,4 that the ally on 5,6 helped against, on d20s showing the faces given.

private val PLAYER = ActorId.PLAYER

private fun helpEnded(on: ActorId, by: ActorId = ALLY) = Occurrence.Own(DndEvent.EffectEnded(on, ActiveEffect.Source.of("tactic:help"), by))

private fun aHelpedGoblin(vararg more: ActiveEffect) = aGoblin(effects = listOf(openedBy(ALLY)) + more)

private fun theFighterAt(goblin: Actor, heroicInspiration: Boolean = false) = anArena(
    thePlayer(SRD_FIGHTER).copy(heroicInspiration = heroicInspiration) to Square(5, 5), goblin to Square(5, 4),
    anAlly() to Square(5, 6),
)

/** What the fighter, with Heroic Inspiration, spends keeping its miss at [goblin] on 6,5 rather than rerolling it. */
private fun keepingAMissAt(goblin: Actor): List<Occurrence<DndEvent>> {
    val fight = anArena(
        thePlayer(SRD_FIGHTER).copy(heroicInspiration = true) to Square(5, 5), goblin to Square(6, 5), anAlly() to Square(5, 6),
    )
    val missed = TACTIC_RULES.runFrame(DndFrame.AttackRoll(PLAYER, LONGSWORD, GOBLIN), fight, ScriptedDice(listOf(2, 3)))
    val asked = when (val next = missed.next.single()) {
        is Next.Ask -> next.decision
        is Next.Run -> error("A miss with Heroic Inspiration ran ${next.frame}")
    }
    return TACTIC_RULES.runFrame(asked.resume.answered(Option.Id("decline")), fight.after(missed.events), noDice()).events
}

class HelpedAttackTest {
    @Test
    fun `the fighter hits a helped goblin with advantage, which ends the help`() {
        // Given
        val expected = Attacked(listOf(reported(PLAYER, LONGSWORD, 15, 20, GOBLIN, 15, A_HIT, setAside = 3), helpEnded(GOBLIN)), listOf(3, 15))

        // When
        val actual = attacked(theFighterAt(aHelpedGoblin()), PLAYER, LONGSWORD, GOBLIN, 3, 15)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the fighter missing a helped goblin ends the help too`() {
        // Given
        val expected = Attacked(listOf(reported(PLAYER, LONGSWORD, 3, 8, GOBLIN, 15, A_MISS, setAside = 2), helpEnded(GOBLIN)), listOf(3, 2))

        // When
        val actual = attacked(theFighterAt(aHelpedGoblin()), PLAYER, LONGSWORD, GOBLIN, 3, 2)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the fighter asked whether to reroll a miss has not spent the help yet`() {
        // Given
        val fight = theFighterAt(aHelpedGoblin(), heroicInspiration = true)
        val expected = listOf(reported(PLAYER, LONGSWORD, 3, 8, GOBLIN, 15, A_MISS, setAside = 2)) to "dnd5.5e:inspiration:player"

        // When
        val result = TACTIC_RULES.runFrame(DndFrame.AttackRoll(PLAYER, LONGSWORD, GOBLIN), fight, ScriptedDice(listOf(3, 2)))
        val actual = result.events to when (val asked = result.next.single()) {
            is Next.Ask -> asked.decision.id
            is Next.Run -> null
        }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the fighter keeping its miss at a goblin helped against ends the help`() {
        // Given
        val expected = listOf(helpEnded(GOBLIN))

        // When
        val actual = keepingAMissAt(aHelpedGoblin())

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the fighter keeping its miss at a goblin it helped against itself keeps the help`() {
        // Given
        val expected = emptyList<Occurrence<DndEvent>>()

        // When
        val actual = keepingAMissAt(aGoblin(effects = listOf(openedBy(PLAYER))))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an attack at a goblin helped against twice ends both helps`() {
        // Given: the ally beside the goblin on 4,3, within its Unarmed Strike's reach, the goblin helped against by the
        // fighter and by a second ally
        val fight = anArena(
            anAlly() to Square(4, 3), aGoblin(effects = listOf(openedBy(ALLY_2), openedBy(PLAYER))) to Square(5, 4),
            thePlayer(SRD_FIGHTER) to Square(5, 5),
        )
        val expected = Attacked(
            listOf(reported(ALLY, UNARMED_STRIKE, 15, 20, GOBLIN, 15, A_HIT, setAside = 3), helpEnded(GOBLIN, ALLY_2), helpEnded(GOBLIN, PLAYER)), listOf(3, 15),
        )

        // When
        val actual = attacked(fight, ALLY, UNARMED_STRIKE, GOBLIN, 3, 15)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `help with checks gives no advantage to attacks against the goblin`() {
        // Given
        val fight = theFighterAt(aGoblin(effects = listOf(helpedWithChecksBy(ALLY))))
        val expected = Attacked(listOf(reported(PLAYER, LONGSWORD, 3, 8, GOBLIN, 15, A_MISS)), listOf(3))

        // When
        val actual = attacked(fight, PLAYER, LONGSWORD, GOBLIN, 3, 15)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a goblin attacking a fighter that its foes opened has advantage as well`() {
        // Given
        val opened = thePlayer(SRD_FIGHTER, effects = listOf(openedBy(GOBLIN_2)))
        val fight = anArena(aGoblin() to Square(5, 4), opened to Square(5, 5))
        val expected = Attacked(listOf(reported(GOBLIN, SCIMITAR, 15, 19, PLAYER, 19, A_HIT, setAside = 3), helpEnded(PLAYER, GOBLIN_2)), listOf(3, 15))

        // When
        val actual = attacked(fight, GOBLIN, SCIMITAR, PLAYER, 3, 15)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a helped goblin's own attack has no advantage and keeps the help`() {
        // Given
        val fight = anArena(aHelpedGoblin() to Square(5, 4), thePlayer(SRD_FIGHTER) to Square(5, 5))
        val expected = Attacked(listOf(reported(GOBLIN, SCIMITAR, 18, 22, PLAYER, 19, A_HIT)), listOf(18))

        // When
        val actual = attacked(fight, GOBLIN, SCIMITAR, PLAYER, 18, 5)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the fighter's own attack at the goblin it helped against has no advantage and keeps the help`() {
        // Given
        val fight = theFighterAt(aGoblin(effects = listOf(openedBy(PLAYER))))
        val expected = Attacked(listOf(reported(PLAYER, LONGSWORD, 3, 8, GOBLIN, 15, A_MISS)), listOf(3))

        // When
        val actual = attacked(fight, PLAYER, LONGSWORD, GOBLIN, 3, 15)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the ally's attack at a goblin both it and the fighter helped against spends only the fighter's help`() {
        // Given: the ally beside the goblin on 4,3, within its Unarmed Strike's reach
        val fight = anArena(
            anAlly() to Square(4, 3), aHelpedGoblin(openedBy(PLAYER)) to Square(5, 4), thePlayer(SRD_FIGHTER) to Square(5, 5),
        )
        val expected = Attacked(
            listOf(reported(ALLY, UNARMED_STRIKE, 15, 20, GOBLIN, 15, A_HIT, setAside = 3), helpEnded(GOBLIN, PLAYER)), listOf(3, 15),
        )

        // When
        val actual = attacked(fight, ALLY, UNARMED_STRIKE, GOBLIN, 3, 15)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the fighter's attack at a goblin its own spell opened has advantage and spends the opening`() {
        // Given
        val bolt = ActiveEffect.Source.ofSpell(spellId("guiding-bolt"))
        val opened = ActiveEffect(
            bolt, PLAYER, ActiveEffect.What.Changes(Modifier.OpenToTheNextAttack), ActiveEffect.Lasts.UntilCastersNextTurnEnds,
        )
        val fight = theFighterAt(aGoblin(effects = listOf(opened)))
        val expected = Attacked(
            listOf(reported(PLAYER, LONGSWORD, 15, 20, GOBLIN, 15, A_HIT, setAside = 3), Occurrence.Own(DndEvent.EffectEnded(GOBLIN, bolt, PLAYER))),
            listOf(3, 15),
        )

        // When
        val actual = attacked(fight, PLAYER, LONGSWORD, GOBLIN, 3, 15)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `after the ally's attack at a goblin both it and the fighter helped against, the ally's own help stays on it`() {
        // Given: the ally beside the goblin on 4,3, within its Unarmed Strike's reach
        val fight = anArena(
            anAlly() to Square(4, 3), aHelpedGoblin(openedBy(PLAYER)) to Square(5, 4), thePlayer(SRD_FIGHTER) to Square(5, 5),
        )
        val expected = listOf(openedBy(ALLY))

        // When
        val struck = ARENA_RULES.runFrame(DndFrame.AttackRoll(ALLY, UNARMED_STRIKE, GOBLIN), fight, ScriptedDice(listOf(3, 15)))
        val actual = fight.after(struck.events).actors.getValue(GOBLIN).effects

        // Then
        assertEquals(expected, actual)
    }
}
