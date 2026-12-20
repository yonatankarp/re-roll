package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.ability.Ability
import com.yonatankarp.reroll.dnd.check.Dc
import com.yonatankarp.reroll.dnd.damage.DamageType
import com.yonatankarp.reroll.dnd.dice.D20Face
import com.yonatankarp.reroll.dnd.dice.ScriptedDice
import com.yonatankarp.reroll.dnd.environment.Environment
import com.yonatankarp.reroll.dnd.environment.Exposure
import com.yonatankarp.reroll.dnd.state.ActiveEffect
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.dnd.state.Modifier
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.content.ContentId
import com.yonatankarp.reroll.kernel.event.NarrativeEvent
import com.yonatankarp.reroll.kernel.event.Occurrence
import kotlin.test.Test
import kotlin.test.assertEquals

// A scene's environment, on the fighter (Constitution 15, its save +4) and the rogue beside it (14, +2): the party is
// in its effects from now on, and the time spent in them asks their exposure's saves.

private val PLAYER = ActorId.PLAYER

private fun effect(name: String) = requireNotNull(ContentId.parse("test:environmental-effect/$name"))

private val COLD = effect("cold")
private val HEAT = effect("heat")
private val FRIGID_WATER = effect("frigid-water")
private val THIN_ICE = effect("thin-ice")

private val RULES_WITH_ENVIRONMENTS = DndSystem(
    when (
        val result = Rulebook.of(
            listOf(SRD_CLERIC, SRD_FIGHTER, SRD_ROGUE, SRD_WIZARD), SRD_ARMOUR, SRD_WEAPONS, SRD_SHIELDS, SRD_MONSTERS,
            SrdItems.catalogue,
            environments = mapOf(
                COLD to Environment(Exposure(Exposure.Every.Hour, Ability.Constitution, Dc.of(10), resisted = DamageType.Cold)),
                HEAT to Environment(Exposure(Exposure.Every.Hour, Ability.Constitution, Dc.of(5), dcStep = 1, mostExhaustion = 1)),
                FRIGID_WATER to Environment(
                    Exposure(Exposure.Every.Minute, Ability.Constitution, Dc.of(10), constitutionGrace = true, resisted = DamageType.Cold),
                ),
                THIN_ICE to Environment(null),
            ),
        )
    ) {
        is Rulebook.Result.Built -> result.rulebook
        is Rulebook.Result.Refused -> error("Refused: ${result.findings}")
    },
)

/** The fighter, its Exhaustion at [exhaustion], with the rogue beside it unless [alone], dead when [rogueDead]. */
private fun theParty(exhaustion: Int = 0, alone: Boolean = false, rogueDead: Boolean = false, effects: List<ActiveEffect> = emptyList()): DndState {
    val fighter = aRunAs(SRD_FIGHTER, RULES_WITH_ENVIRONMENTS)
        .withPlayer { it.copy(exhaustion = Actor.Exhaustion.of(exhaustion), effects = effects) }
    if (alone) return fighter
    val rogue = if (rogueDead) aCompanion(ALLY, SRD_ROGUE, hp = 0, failures = 3) else aCompanion(ALLY, SRD_ROGUE)
    return fighter.joinedBy(rogue)
}

private fun entered(vararg effects: ContentId) = Occurrence.Own(DndEvent.EnvironmentEntered(effects.toList()))

private fun conSave(actor: ActorId, natural: Int, total: Int, dc: Int) = Occurrence.Own(
    DndEvent.RollReported(actor, D20Face.of(natural), total, DndEvent.RollReported.Against.Save(Ability.Constitution, Dc.of(dc))),
)

private fun tired(actor: ActorId) = Occurrence.Own(DndEvent.ExhaustionChanged(actor, 1))

private fun DndState.spending(environment: DndEffect.Environment, vararg faces: Int): Pair<List<Occurrence<DndEvent>>, List<Int>> {
    val dice = ScriptedDice(faces.toList())
    return RULES_WITH_ENVIRONMENTS.applyEffect(environment, this, dice).events to dice.left
}

class EnvironmentTest {
    @Test
    fun `an effect asking no saves only puts the party in it, and rolls nothing`() {
        // Given
        val run = theParty()
        val expected = listOf(entered(THIN_ICE)) to emptyList<Int>()

        // When
        val actual = run.spending(DndEffect.Environment(listOf(THIN_ICE), minutes = 1))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `each living character saves each hour in turn, a failure giving a level of Exhaustion`() {
        // Given
        val run = theParty()
        val expected = listOf(
            entered(COLD), conSave(PLAYER, 10, 14, 10), conSave(PLAYER, 3, 7, 10), tired(PLAYER),
            conSave(ALLY, 2, 4, 10), tired(ALLY), conSave(ALLY, 12, 12, 10),
        ) to emptyList<Int>()

        // When
        val actual = run.spending(DndEffect.Environment(listOf(COLD), hours = 2), 10, 3, 2, 12)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a save after a failure is made with the Exhaustion it gave`() {
        // Given
        val run = theParty(alone = true)
        val expected = listOf(
            entered(COLD), conSave(PLAYER, 1, 5, 10), tired(PLAYER), conSave(PLAYER, 7, 9, 10), tired(PLAYER),
        )

        // When
        val actual = run.spending(DndEffect.Environment(listOf(COLD), hours = 2), 1, 7).first

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the DC rises by its step for each period after the first`() {
        // Given
        val run = theParty(alone = true)
        val expected = listOf(
            entered(HEAT), conSave(PLAYER, 3, 7, 5), conSave(PLAYER, 2, 6, 6), conSave(PLAYER, 1, 5, 7), tired(PLAYER),
        )

        // When
        val actual = run.spending(DndEffect.Environment(listOf(HEAT), hours = 3), 3, 2, 1).first

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `no save is made once the exposure has given its most Exhaustion`() {
        // Given
        val run = theParty(alone = true)
        val expected = listOf(
            entered(HEAT), conSave(PLAYER, 2, 6, 5), conSave(PLAYER, 1, 5, 6), tired(PLAYER),
        ) to listOf(1)

        // When
        val actual = run.spending(DndEffect.Environment(listOf(HEAT), hours = 3), 2, 1, 1)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `as many minutes as the Constitution score pass before the first save`() {
        // Given
        val run = theParty()
        val expected = listOf(
            entered(FRIGID_WATER), conSave(PLAYER, 9, 13, 10), conSave(ALLY, 2, 4, 10), tired(ALLY), conSave(ALLY, 20, 20, 10),
        ) to emptyList<Int>()

        // When
        val actual = run.spending(DndEffect.Environment(listOf(FRIGID_WATER), minutes = 16), 9, 2, 20)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an exposure counting minutes asks nothing for hours`() {
        // Given
        val run = theParty(alone = true)
        val expected = listOf(entered(FRIGID_WATER))

        // When
        val actual = run.spending(DndEffect.Environment(listOf(FRIGID_WATER), hours = 30)).first

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a character resisting the damage the exposure names makes no save`() {
        // Given
        val resisting = ActiveEffect(
            ActiveEffect.Source.of("test:effect"), PLAYER, ActiveEffect.What.Changes(Modifier.Resists(DamageType.Cold)),
            ActiveEffect.Lasts.UntilEnded,
        )
        val run = theParty(alone = true, effects = listOf(resisting))
        val expected = listOf(entered(COLD))

        // When
        val actual = run.spending(DndEffect.Environment(listOf(COLD), hours = 2)).first

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a dead member of the party makes no save`() {
        // Given
        val run = theParty(rogueDead = true)
        val expected = listOf(entered(COLD), conSave(PLAYER, 2, 6, 10), tired(PLAYER))

        // When
        val actual = run.spending(DndEffect.Environment(listOf(COLD), hours = 1), 2).first

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the sixth level of Exhaustion kills, and no save follows`() {
        // Given
        val run = theParty(exhaustion = 5, alone = true)
        val expected = listOf(
            entered(COLD), conSave(PLAYER, 1, -5, 10), tired(PLAYER), Occurrence.Own(DndEvent.ExhaustedToDeath(PLAYER)),
            Occurrence.Told(NarrativeEvent.ActorDefeated(PLAYER)),
        ) to listOf(1)

        // When
        val actual = run.spending(DndEffect.Environment(listOf(COLD), hours = 2), 1, 1)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `effects are taken in the order written, the party in all of them`() {
        // Given
        val run = theParty(alone = true)
        val expected = listOf(entered(THIN_ICE, COLD), conSave(PLAYER, 2, 6, 10), tired(PLAYER))

        // When
        val actual = run.spending(DndEffect.Environment(listOf(THIN_ICE, COLD), hours = 1), 2).first

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a later effect's saves are made with the Exhaustion an earlier one gave`() {
        // Given
        val run = theParty(alone = true)
        val expected = listOf(entered(COLD, COLD), conSave(PLAYER, 2, 6, 10), tired(PLAYER), conSave(PLAYER, 7, 9, 10), tired(PLAYER))

        // When
        val actual = run.spending(DndEffect.Environment(listOf(COLD, COLD), hours = 1), 2, 7).first

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a character an earlier effect killed makes no save in a later one`() {
        // Given
        val run = theParty(exhaustion = 5, alone = true)
        val expected = listOf(
            entered(COLD, COLD), conSave(PLAYER, 1, -5, 10), tired(PLAYER), Occurrence.Own(DndEvent.ExhaustedToDeath(PLAYER)),
            Occurrence.Told(NarrativeEvent.ActorDefeated(PLAYER)),
        ) to listOf(1)

        // When
        val actual = run.spending(DndEffect.Environment(listOf(COLD, COLD), hours = 1), 1, 1)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the party stays in the effects until the story puts it in others, or in none`() {
        // Given
        val run = theParty(alone = true)
        val expected = listOf(listOf(THIN_ICE, COLD), emptyList())

        // When
        val inIce = run.after(run.spending(DndEffect.Environment(listOf(THIN_ICE, COLD))).first)
        val outOfIt = inIce.after(inIce.spending(DndEffect.Environment(emptyList())).first)
        val actual = listOf(inIce.ambient, outOfIt.ambient)

        // Then
        assertEquals(expected, actual)
    }
}
