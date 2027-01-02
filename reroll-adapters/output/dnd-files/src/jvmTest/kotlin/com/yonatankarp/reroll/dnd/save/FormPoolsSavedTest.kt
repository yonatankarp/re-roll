package com.yonatankarp.reroll.dnd.save

import com.yonatankarp.reroll.application.port.output.SaveFormat
import com.yonatankarp.reroll.dnd.character.ANY_FORMING
import com.yonatankarp.reroll.dnd.character.CharacterBuild
import com.yonatankarp.reroll.dnd.character.anyFormingBuild
import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.dnd.monster.Monster
import com.yonatankarp.reroll.dnd.rulebook.SHIPPED_RULES
import com.yonatankarp.reroll.dnd.rulebook.goblinAmbushRulebook
import com.yonatankarp.reroll.dnd.rulebook.id
import com.yonatankarp.reroll.dnd.state.ActiveEffect
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.Combat
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.dnd.state.FightPlan
import com.yonatankarp.reroll.dnd.system.A_FIGHT
import com.yonatankarp.reroll.dnd.system.DndFrame
import com.yonatankarp.reroll.dnd.system.NO_WAY_OUT
import com.yonatankarp.reroll.dnd.system.noDice
import com.yonatankarp.reroll.dnd.system.openGround
import com.yonatankarp.reroll.dnd.system.placed
import com.yonatankarp.reroll.dnd.system.seeded
import com.yonatankarp.reroll.json.save.JsonSaveFormat
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.event.Occurrence
import com.yonatankarp.reroll.run.state.Happened
import com.yonatankarp.reroll.run.state.RunEvent
import kotlin.test.Test
import kotlin.test.assertEquals

// The shipped adult black dragon, its Acid Breath spent, made a young black dragon by the wizard's spell of any form
// ([ANY_FORMING], #309 SH2b): both stat blocks name their breath's use "recharge:acid-breath", and the form's is kept
// apart from the dragon's own as "form:srd52:monster/young-black-dragon:recharge:acid-breath", through a save and load
// written as JSON against the shipped content. The dragon on 5,1, its turn, and the wizard on 5,5.

/** Saves of D&D runs written as JSON, read against the shipped content, which holds both dragons. */
private val SHIPPED_JSON_SAVES = JsonSaveFormat(DndRecords(goblinAmbushRulebook))

private val DRAGON = ActorId("dragon")
private val ITS_OWN_BREATH = Actor.Resource.of("recharge:acid-breath")
private val THE_FORMS_BREATH = Actor.Resource.of("form:srd52:monster/young-black-dragon:recharge:acid-breath")

/** A creature on [side] at [hp], with [spent] spent, playing [build] or [monster], concentrating on [concentratingOn]. */
private fun aCreature(
    id: ActorId,
    side: Actor.Side,
    hp: Int,
    spent: Actor.Spent,
    build: CharacterBuild? = null,
    monster: Monster.Id? = null,
    concentratingOn: ActiveEffect.Source? = null,
) = Actor(
    id, side, hp, 0, Actor.DeathSaves.None, emptyList(), Actor.Exhaustion.of(0), Actor.Budget.Whole, emptyList(), spent,
    Actor.Inventory(emptyList(), emptyList()), build, false, monster, concentratingOn,
)

/**
 * The adult black dragon, its own breath spent, on its turn beside the wizard concentrating on the spell of any form;
 * where they are not [built], as the save here keeps them, the wizard has no build and the two no fight, as the spell is
 * none the shipped classes list, and a fight holds no creature with no numbers.
 */
private fun theSpentDragonFacingTheWizard(built: Boolean = true): DndState {
    val dragon = aCreature(DRAGON, Actor.Side.Enemy, 195, Actor.Spent(mapOf(ITS_OWN_BREATH to 1)), monster = Monster.Id(id("srd52:monster/adult-black-dragon")))
    val build = anyFormingBuild.takeIf { built }
    val wizard = aCreature(ActorId.PLAYER, Actor.Side.Party, 40, Actor.Spent.Nothing, build = build, concentratingOn = ANY_FORMING.takeIf { built })
    val combat = Combat(
        A_FIGHT, listOf(DRAGON, ActorId.PLAYER), 0, 1, placed(12, 12, DRAGON to Square(5, 1), ActorId.PLAYER to Square(5, 5)),
        openGround(12, 12), NO_WAY_OUT, null, 0, emptyMap(), null, emptyList(), plan = FightPlan.NONE,
    )
    return DndState(listOf(dragon, wizard), combat = combat.takeIf { built })
}

private fun List<Occurrence<DndEvent>>.own(): List<DndEvent> = filterIsInstance<Occurrence.Own<DndEvent>>().map { it.event }

/** The dragon made a young black dragon, then breathing the form's Acid Breath: the events, in order. */
private fun DndState.formedAndBreathing(): List<DndEvent> {
    val formed = SHIPPED_RULES.runFrame(DndFrame.TakeForm(ActorId.PLAYER, ANY_FORMING, DRAGON, Monster.Id(id("srd52:monster/young-black-dragon"))), this, noDice())
        .events.own()
    val inForm = formed.fold(this, SHIPPED_RULES::applyEvent)
    val decision = requireNotNull(SHIPPED_RULES.nextDecision(inForm))
    val breath = decision.options.first { it.id.value.startsWith("monster:1") }.id
    return formed + SHIPPED_RULES.runFrame(decision.answered(breath), inForm, seeded("breath")).events.own()
}

/** The run [save] starts in, with each of its own events after, folded by the shipped rules. */
private fun playedOver(save: DndSave): DndState {
    val happened = save.log.single().events
    val started = ((happened.first() as Happened.OfRun).event as RunEvent.RunStarted).state.system
    return happened.mapNotNull { ((it as? Happened.OfSystem)?.occurrence as? Occurrence.Own)?.event }.fold(started, SHIPPED_RULES::applyEvent)
}

class FormPoolsSavedTest {
    @Test
    fun `the adult black dragon's own breath and its young black dragon form's breath are counted apart through a save and load`() {
        // Given
        val save = aSaveHolding(state = theSpentDragonFacingTheWizard(built = false), events = theSpentDragonFacingTheWizard().formedAndBreathing())
        val expected = mapOf(ITS_OWN_BREATH to 1, THE_FORMS_BREATH to 1)

        // When
        val loaded = (SHIPPED_JSON_SAVES.read(SHIPPED_JSON_SAVES.write(save)) as SaveFormat.Read.Saved).save
        val actual = playedOver(loaded).actors.getValue(DRAGON).spent.counts

        // Then
        assertEquals(expected, actual)
    }
}
