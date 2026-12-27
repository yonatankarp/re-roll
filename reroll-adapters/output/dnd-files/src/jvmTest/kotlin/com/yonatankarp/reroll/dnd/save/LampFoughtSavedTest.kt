package com.yonatankarp.reroll.dnd.save

import com.yonatankarp.reroll.application.port.output.SaveFormat
import com.yonatankarp.reroll.dnd.state.ActiveEffect
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.dnd.state.Modifier
import com.yonatankarp.reroll.dnd.system.DndEffect
import com.yonatankarp.reroll.dnd.system.DndSystem
import com.yonatankarp.reroll.dnd.system.NO_WAY_OUT
import com.yonatankarp.reroll.dnd.system.ROADSIDE_FIGHT
import com.yonatankarp.reroll.dnd.system.THE_RULES
import com.yonatankarp.reroll.dnd.system.noDice
import com.yonatankarp.reroll.dnd.system.seeded
import com.yonatankarp.reroll.kernel.event.Occurrence
import com.yonatankarp.reroll.run.state.Happened
import com.yonatankarp.reroll.run.state.RunEvent
import kotlin.test.Test
import kotlin.test.assertEquals

// Whether a fight has begun since the last scene's hour is the log's own, never written: a save is its log, so a run
// saved after a fight and loaded puts its lamp out an hour less, as the run never saved does.

/** The events [this] list's own occurrences hold. */
private fun List<Occurrence<DndEvent>>.own(): List<DndEvent> = mapNotNull { (it as? Occurrence.Own)?.event }

/** The thief holding a lamp burning six hours of oil, as the roadside fight starts. */
private val THE_THIEF_WITH_A_LAMP = Actor(
    THE_ROGUE, Actor.Side.Party, 21, 0, Actor.DeathSaves.None,
    listOf(
        ActiveEffect(
            ActiveEffect.Source.of("light"), THE_ROGUE,
            ActiveEffect.What.Changes(Modifier.Lit(LAMPLIGHT, null, null, fuelLeft = 6)), ActiveEffect.Lasts.UntilEnded,
        ),
    ),
    Actor.Exhaustion.of(0), Actor.Budget.Whole, emptyList(), Actor.Spent.Nothing, Actor.Inventory(listOf(A_LAMP), emptyList()),
    A_WOOD_ELF_THIEF, false, null,
)

/** The rules over [THE_CONTENT], whose lamp burns six hours of oil. */
private val LAMP_RULES = DndSystem(THE_CONTENT)

/** The run [save]'s log starts in, with each of its own events after. */
private fun playedOver(save: DndSave): DndState {
    val happened = save.log.single().events
    val started = (happened.first() as Happened.OfRun).event as RunEvent.RunStarted
    return happened.mapNotNull { ((it as? Happened.OfSystem)?.occurrence as? Occurrence.Own)?.event }.fold(started.state.system, DndState::apply)
}

class LampFoughtSavedTest {
    @Test
    fun `a run saved after its lamp burned in a fight, loaded, puts the lamp out an hour less, as unsaved`() {
        // Given
        val start = DndState(listOf(THE_THIEF_WITH_A_LAMP))
        val fight = THE_RULES.startEncounter(ROADSIDE_FIGHT, NO_WAY_OUT, start, seeded("roadside")).events.own() + DndEvent.CombatEnded
        val save = aSaveHolding(state = start, events = fight)
        val expected = List(2) { true to mapOf(A_LAMP to 5) }

        // When
        val loaded = (dndJsonSaves.read(dndJsonSaves.write(save)) as SaveFormat.Read.Saved).save
        val actual = listOf(save, loaded).map(::playedOver).map { run ->
            run.foughtSinceSceneStep to LAMP_RULES.applyEffect(DndEffect.Douse(THE_ROGUE), run, noDice()).events.own()
                .fold(run, DndState::apply).actors.getValue(THE_ROGUE).fuelKept
        }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a run's state writes nothing of the fights since the last scene`() {
        // Given
        val expected = false

        // When
        val actual = "fought" in dndJsonSaves.write(aSaveHolding(state = DndState(listOf(THE_THIEF_WITH_A_LAMP), foughtSinceSceneStep = true))).text

        // Then
        assertEquals(expected, actual)
    }
}
