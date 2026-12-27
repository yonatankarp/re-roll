package com.yonatankarp.reroll.dnd.save

import com.yonatankarp.reroll.application.port.input.play.SaveFlaw
import com.yonatankarp.reroll.application.port.input.play.SavedText
import com.yonatankarp.reroll.application.port.output.SaveFormat
import com.yonatankarp.reroll.dnd.encounter.Break
import com.yonatankarp.reroll.dnd.grid.battlemap.MapObject
import com.yonatankarp.reroll.dnd.state.Combat
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.dnd.state.FightPlan
import kotlin.test.Test
import kotlin.test.assertEquals

// A break on objects destroyed is kept in the fight's plan, for one monster and for its whole line, and read back as it
// was; a saved break on objects the fight's map does not have, or on more of them than it lists, is refused.

private const val THE_FIGHT_SAVED = "save.log.0.events.0.state.system.combat"

/** The rearguard fight among the barricade and the crate under [plan], everything else as a save of every kind holds it. */
private fun theFightAmongObjectsUnder(plan: FightPlan) = DndState(
    listOf(THE_DYING_CLERIC, THE_THIEF, THE_GOBLIN_WARRIOR),
    combat = Combat(
        THE_REARGUARD, THE_FIGHT.order, THE_FIGHT.index, THE_FIGHT.round, THE_FIGHT.placement, THE_FIGHT.terrain,
        THE_FIGHT.options, THE_FIGHT.loot, THE_FIGHT.calmRounds, THE_FIGHT.moved, THE_FIGHT.partyShare,
        THE_FIGHT.dropped, THE_FIGHT.picture, plan, THE_FIGHT_AMONG_OBJECTS.objects,
    ),
)

private fun theGoblinGivingUpAt(flees: Break?, surrenders: Break?) =
    FightPlan(emptyList(), mapOf(THE_GOBLIN to FightPlan.Breaks(flees, surrenders)), emptyList())

class ObjectBreakSavedTest {
    @Test
    fun `a fight whose goblin gives up once objects are destroyed reads back as it was`() {
        // Given
        val plan = theGoblinGivingUpAt(
            Break.Destroyed(listOf(A_CRATE.id)),
            Break.Destroyed(listOf(A_BARRICADE.id, A_CRATE.id), count = 2, group = true),
        )
        val save = aSaveHolding(state = theFightAmongObjectsUnder(plan))
        val expected = SaveFormat.Read.Saved(save)

        // When
        val actual = dndJsonSaves.read(dndJsonSaves.write(save))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a break on an object the fight's map does not have is malformed at the fight`() {
        // Given
        val written = dndJsonSaves.write(aSaveHolding(state = theFightAmongObjectsUnder(theGoblinGivingUpAt(null, ON_THE_CRATE))))
        val expected = SaveFormat.Read.Unreadable(SaveFlaw.Malformed(THE_FIGHT_SAVED))

        // When
        val actual = dndJsonSaves.read(SavedText(written.text.replace(THE_CRATE_BREAK, THE_CRATE_BREAK.replace("crate", "cart"))))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a break on more objects destroyed than it lists is malformed at the break`() {
        // Given
        val written = dndJsonSaves.write(aSaveHolding(state = theFightAmongObjectsUnder(theGoblinGivingUpAt(null, ON_THE_CRATE))))
        val expected = SaveFormat.Read.Unreadable(SaveFlaw.Malformed("$THE_FIGHT_SAVED.plan.breaks.0.surrenders"))

        // When
        val actual = dndJsonSaves.read(SavedText(written.text.replace(THE_CRATE_BREAK, THE_CRATE_BREAK.replace("\"count\":1", "\"count\":2"))))

        // Then
        assertEquals(expected, actual)
    }
}

private val ON_THE_CRATE = Break.Destroyed(listOf(A_CRATE.id))

// The surrender on the crate alone as a save writes it.
private const val THE_CRATE_BREAK = "\"surrenders\":{\"is\":\"destroyed\",\"objects\":[\"crate\"],\"count\":1}"
