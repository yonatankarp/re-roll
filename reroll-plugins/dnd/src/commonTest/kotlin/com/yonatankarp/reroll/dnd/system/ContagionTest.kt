package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.ability.Ability
import com.yonatankarp.reroll.dnd.character.GNOME
import com.yonatankarp.reroll.dnd.character.Species
import com.yonatankarp.reroll.dnd.character.built
import com.yonatankarp.reroll.dnd.character.fighterPregen
import com.yonatankarp.reroll.dnd.check.Dc
import com.yonatankarp.reroll.dnd.creature.type.CreatureType
import com.yonatankarp.reroll.dnd.dice.D20Face
import com.yonatankarp.reroll.dnd.dice.ScriptedDice
import com.yonatankarp.reroll.dnd.disease.Disease
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.content.ContentId
import com.yonatankarp.reroll.kernel.event.NarrativeEvent
import com.yonatankarp.reroll.kernel.event.Occurrence
import kotlin.test.Test
import kotlin.test.assertEquals

// A story's contagion: each living character it reaches that can catch the disease saves, if it has a save, and
// catches it on a failure, its symptoms setting in at once when it takes no Long Rest to.

private val PLAYER = ActorId.PLAYER

private fun theParty(rogueExhaustion: Int = 0, rogueDead: Boolean = false, diseases: List<Actor.Infection> = emptyList()): DndState {
    val rogue = if (rogueDead) aCompanion(ALLY, SRD_ROGUE, hp = 0, failures = 3) else aCompanion(ALLY, SRD_ROGUE)
    return aSickFighter(0, *diseases.toTypedArray()).joinedBy(rogue.copy(exhaustion = Actor.Exhaustion.of(rogueExhaustion)))
}

private fun conSave(actor: ActorId, natural: Int, total: Int, dc: Int) = Occurrence.Own(
    DndEvent.RollReported(actor, D20Face.of(natural), total, DndEvent.RollReported.Against.Save(Ability.Constitution, Dc.of(dc))),
)

private fun caught(actor: ActorId, disease: Disease, onset: Int) = Occurrence.Own(DndEvent.DiseaseCaught(actor, infected(disease, onset)))

private fun DndState.exposed(disease: Disease, vararg faces: Int, who: DndEffect.Contagion.Who = DndEffect.Contagion.Who.Party): Pair<List<Occurrence<DndEvent>>, List<Int>> {
    val dice = ScriptedDice(faces.toList())
    return RULES_WITH_DISEASES.applyEffect(DndEffect.Contagion(disease.id, who), this, dice).events to dice.left
}

class ContagionTest {
    @Test
    fun `each character saves in the order it joined, and one that fails catches it, its symptoms a Long Rest away`() {
        // Given
        val party = theParty()
        val expected = listOf(conSave(PLAYER, 5, 9, 11), caught(PLAYER, FILTH_FEVER, 1), conSave(ALLY, 12, 14, 11)) to emptyList<Int>()

        // When
        val actual = party.exposed(FILTH_FEVER, 5, 12)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a disease that rolls its onset rolls the Long Rests to its symptoms after the failed save, none for one that saves`() {
        // Given
        val party = theParty()
        val expected = listOf(conSave(PLAYER, 5, 9, 11), caught(PLAYER, SLOW_FEVER, 3), conSave(ALLY, 12, 14, 11)) to emptyList<Int>()

        // When
        val actual = party.exposed(SLOW_FEVER, 5, 3, 12)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `one exposing the player alone spares the rogue, and a disease that sets in at once blinds until cured`() {
        // Given
        val party = theParty()
        val expected = listOf(
            conSave(PLAYER, 9, 13, 15), caught(PLAYER, EYE_ROT, 0), Occurrence.Own(DndEvent.EffectAdded(PLAYER, blindedBy(EYE_ROT, PLAYER))),
        ) to emptyList<Int>()

        // When
        val actual = party.exposed(EYE_ROT, 9, who = DndEffect.Contagion.Who.Player)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a save that meets the DC keeps it off`() {
        // Given
        val fighter = aSickFighter()
        val expected = listOf(conSave(PLAYER, 11, 15, 15))

        // When
        val actual = fighter.exposed(EYE_ROT, 11).first

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a character that has it already, one of a kind it spares and a gnome it spares roll nothing`() {
        // Given
        val infected = aSickFighter(0, infected(FILTH_FEVER, 1))
        val gnome = aSickFighter().withPlayer { it.copy(build = fighterPregen(1, GNOME).built()) }
        val expected = listOf(emptyList<Occurrence<DndEvent>>(), emptyList(), emptyList())

        // When
        val actual = listOf(infected.exposed(FILTH_FEVER).first, aSickFighter().exposed(BONE_ACHE).first, gnome.exposed(GIGGLES).first)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a character of a Fey species is spared a Humanoid's disease, but not one anyone catches`() {
        // Given
        val sprite = Species(requireNotNull(ContentId.parse("test:species/sprite")), 30, creatureType = CreatureType.Fey)
        val fey = aSickFighter().withPlayer { it.copy(build = fighterPregen(1, sprite).built()) }
        val expected = listOf(emptyList<Occurrence<DndEvent>>(), listOf(conSave(PLAYER, 5, 9, 12), caught(PLAYER, MUD_POX, 0)))

        // When
        val actual = listOf(fey.exposed(GIGGLES).first, fey.exposed(MUD_POX, 5).first)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a source that gives a save gives it for a disease caught outright, and a success keeps it off`() {
        // Given
        val exposure = DndEffect.Contagion(SURE_THING.id, DndEffect.Contagion.Who.Player, Disease.Save(Ability.Constitution, Dc.of(12)))
        val expected = listOf(conSave(PLAYER, 15, 19, 12))

        // When
        val actual = RULES_WITH_DISEASES.applyEffect(exposure, aSickFighter(), ScriptedDice(listOf(15))).events

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a source's save stands in for the disease's own`() {
        // Given
        val exposure = DndEffect.Contagion(FILTH_FEVER.id, DndEffect.Contagion.Who.Player, Disease.Save(Ability.Constitution, Dc.of(15)))
        val expected = listOf(conSave(PLAYER, 8, 12, 15), caught(PLAYER, FILTH_FEVER, 1))

        // When
        val actual = RULES_WITH_DISEASES.applyEffect(exposure, aSickFighter(), ScriptedDice(listOf(8))).events

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `one with no save is caught outright, its Exhaustion at once`() {
        // Given
        val fighter = aSickFighter()
        val expected = listOf(caught(PLAYER, SURE_THING, 0), Occurrence.Own(DndEvent.ExhaustionChanged(PLAYER, 2)))

        // When
        val actual = fighter.exposed(SURE_THING).first

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the dead are not exposed`() {
        // Given
        val party = theParty(rogueDead = true)
        val expected = listOf(conSave(PLAYER, 1, 5, 12), caught(PLAYER, MUD_POX, 0)) to emptyList<Int>()

        // When
        val actual = party.exposed(MUD_POX, 1)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `symptoms that reach the sixth level of Exhaustion kill`() {
        // Given
        val party = theParty(rogueExhaustion = 5, diseases = listOf(infected(SURE_THING)))
        val expected = listOf(
            caught(ALLY, SURE_THING, 0), Occurrence.Own(DndEvent.ExhaustionChanged(ALLY, 2)),
            Occurrence.Own(DndEvent.ExhaustedToDeath(ALLY)), Occurrence.Told(NarrativeEvent.ActorDefeated(ALLY)),
        )

        // When
        val actual = party.exposed(SURE_THING).first

        // Then
        assertEquals(expected, actual)
    }
}
