package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.ability.Ability
import com.yonatankarp.reroll.dnd.check.Dc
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

// What damage sets off is set off once for each instance of it, however many parts it is dealt in: a save an effect
// repeats whenever damage hurts its bearer, the Constitution save to keep Concentration, its DC from the whole
// instance, and Undead Fortitude. The Avatar of Death's Reaping Scythe deals its d8 face + 3 Slashing, then the face of
// its next d8 Necrotic, both dice twice on a Critical Hit.

private val KEEPING_UP = ActiveEffect.Source.of("test:kept-up")

private fun theAvatarAt(target: Actor) = anArena(aGoblin(AVATAR, statBlock = AVATAR_OF_DEATH) to Square(5, 4), target to Square(5, 5))

// The saves rolled in [events].
private fun List<Occurrence<DndEvent>>.saves() = mapNotNull { ((it as? Occurrence.Own)?.event as? DndEvent.RollReported) }

// The Avatar's hit on [target] in [fight], [critical] or not, on dice showing [faces]: what runs next.
private fun DndState.hitOn(target: ActorId, vararg faces: Int, critical: Boolean = false) =
    ARENA_RULES.runFrame(DndFrame.ApplyHit(AVATAR, REAPING_SCYTHE, target, critical, Edge.None), this, ScriptedDice(faces.toList())).next

class SavesPerInstanceTest {
    @Test
    fun `a goblin laughing under hideous laughter saves against it once for a hit dealt in two parts`() {
        // Given: 4 Slashing and 1 Necrotic; its d20s with Advantage, 5 and 3, less 1 for Wisdom, fail DC 13
        val expected = listOf(aSave(GOBLIN, Ability.Wisdom, 13, 5, 4, setAside = 3))

        // When
        val actual = dealtIn(theAvatarAt(aLaughingGoblin(hp = 30)), AVATAR, REAPING_SCYTHE, GOBLIN, 1, 1, 5, 3).events.saves()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a goblin laughing under hideous laughter saves against it once for two types of damage dealt at once`() {
        // Given: 4 Fire and 2 Cold; its d20s with Advantage, 5 and 3, less 1 for Wisdom, fail DC 13
        val fight = theAvatarAt(aLaughingGoblin(hp = 30))
        val expected = listOf(aSave(GOBLIN, Ability.Wisdom, 13, 5, 4, setAside = 3))

        // When
        val actual = fight.dealt(GOBLIN, mapOf(DamageType.Fire to 4, DamageType.Cold to 2), critical = false, ARENA_RULEBOOK, ScriptedDice(listOf(5, 3))).saves()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a concentrating goblin keeps concentration through a critical hit in two parts against the dc of its whole`() {
        // Given: 19 Slashing and 16 Necrotic, 35 in all, DC 17, where either part alone sets the least, 10
        val concentrating = aGoblin(hp = 60).copy(concentratingOn = KEEPING_UP)
        val expected = listOf(DndFrame.ConcentrationSave(GOBLIN, Dc.of(17)))

        // When
        val actual = theAvatarAt(concentrating).hitOn(GOBLIN, 8, 8, 8, 8, critical = true).filterIsInstance<Next.Run<DndFrame>>().map { it.frame }
            .filterIsInstance<DndFrame.ConcentrationSave>()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a zombie on the party's side dropped by a hit in two parts holds on once against the dc of its whole`() {
        // Given: 6 Slashing and 2 Necrotic, 8 in all, drop the zombie from 4; DC 13, which 12 + 3 reaches, so it takes
        // the 3 that leave it at 1 and holds off the other 5
        val zombie = aZombie(side = Actor.Side.Party)
        val expected = listOf(theZombieHurt(3, DamageType.Slashing, held = 5), theZombieHoldingOn(12, 15, 13))

        // When
        val actual = fortitudeOf(dealtIn(theAvatarAt(zombie), AVATAR, REAPING_SCYTHE, ZOMBIE, 3, 2, 12).events)

        // Then
        assertEquals(expected, actual)
    }
}
