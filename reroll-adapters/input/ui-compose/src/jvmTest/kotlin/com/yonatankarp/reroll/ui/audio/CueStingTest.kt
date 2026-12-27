package com.yonatankarp.reroll.ui.audio

import com.yonatankarp.reroll.application.port.input.shown.Combat
import com.yonatankarp.reroll.application.port.input.shown.Cue
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.ui.fixtures.THE_CHIEFS_SWING
import com.yonatankarp.reroll.ui.fixtures.THE_DAGGER_THROWN
import kotlin.test.Test
import kotlin.test.assertEquals

// What each moment of a fight sounds as the board plays it, as the old board's cues sounded: the chief's swing at Tobin
// and the wizard's dagger at the chief, the chief's wounds, the turn passing and the rest; a dragon's legendary doings and
// its lair's stand in for those no shipped fight has.
class CueStingTest {
    @Test
    fun `each moment of a fight sounds as the old board sounded it`() {
        // Given
        val expected = listOf(
            Cue.Rolled(THE_CHIEF, TOBIN, THE_CHIEFS_SWING) to listOf(Sting.Dice),
            Cue.Rolled(ActorId.PLAYER, THE_CHIEF, THE_DAGGER_THROWN) to emptyList(),
            Cue.Hurt(THE_CHIEF, 9, "Goblin Chief takes 9 slashing damage.") to listOf(Sting.Hit),
            Cue.Hurt(THE_CHIEF, 18, "Goblin Chief takes 18 slashing damage from a critical hit.", critical = true) to listOf(Sting.Hit, Sting.Critical),
            Cue.Healed(TOBIN, 5, "Tobin regains 5 hit points.") to emptyList(),
            Cue.Rose(TOBIN, "Tobin is revived.") to emptyList(),
            Cue.Lost(THE_CHIEF, "Goblin Chief's attack with Scimitar is lost: Tobin is down.") to emptyList(),
            Cue.Gained(THE_CHIEF, "Prone", "Goblin Chief is prone.") to listOf(Sting.Status),
            Cue.Resisted(THE_CHIEF, "Topple", "Goblin Chief resists Topple.") to listOf(Sting.Status),
            Cue.Down(THE_CHIEF, "Goblin Chief is defeated.") to listOf(Sting.Down),
            Cue.Began() to listOf(Sting.FightBegun),
            Cue.Ended(Cue.Outcome.Victory) to listOf(Sting.FightOver),
            Cue.Ended(Cue.Outcome.Defeat) to listOf(Sting.FightOver),
            Cue.Cast(TOBIN) to emptyList(),
            Cue.Turned(TOBIN) to listOf(Sting.Turn),
            Cue.Moved(THE_CHIEF, Combat.Square(10, 7)) to listOf(Sting.Step),
            Cue.Legendary(THE_DRAGON, "Tail Attack", "The dragon lashes its tail.") to listOf(Sting.Legendary),
            Cue.LegendaryResistance(THE_DRAGON, 2, "The dragon shrugs it off.") to listOf(Sting.Resist),
            Cue.Lair("Tremor", "The cave shakes.") to listOf(Sting.Lair),
        )

        // When
        val actual = expected.map { (cue, _) -> cue to Sting.of(cue) }

        // Then
        assertEquals(expected, actual)
    }

    private companion object {
        val THE_CHIEF = ActorId("rearguard:chief-1")
        val TOBIN = ActorId("companion-1")
        val THE_DRAGON = ActorId("lair:dragon-1")
    }
}
