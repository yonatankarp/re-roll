package com.yonatankarp.reroll.dnd.save

import com.yonatankarp.reroll.application.port.input.play.SaveFlaw
import com.yonatankarp.reroll.application.port.output.SaveFormat
import com.yonatankarp.reroll.dnd.character.CharacterClass
import com.yonatankarp.reroll.dnd.rest.Rest
import com.yonatankarp.reroll.dnd.rest.RestStart
import com.yonatankarp.reroll.dnd.spellcasting.Spell
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.dnd.system.DndFrame
import com.yonatankarp.reroll.dnd.system.Reaction
import com.yonatankarp.reroll.dnd.system.ReactionOffer
import com.yonatankarp.reroll.dnd.system.SRD_CLERIC
import com.yonatankarp.reroll.dnd.system.SheetChange
import com.yonatankarp.reroll.dnd.system.ShortRestChoice
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.content.ContentId
import com.yonatankarp.reroll.run.state.Happened
import com.yonatankarp.reroll.run.state.RunEvent
import com.yonatankarp.reroll.run.state.Stacked
import kotlin.test.Test
import kotlin.test.assertEquals

// D&D saves holding what no run could have written: each is refused with the flaw found where it stands, never half
// read and never thrown.

private const val THE_EVENT = "save.log.0.events.1"

private val CHOSEN_AS_THE_CLERIC = DndEvent.CharacterChosen(ActorId.PLAYER, SRD_CLERIC.build, SRD_CLERIC.equipment, 10, SRD_CLERIC.id)

private val CHOSEN_AS_DARA_WYNN =
    DndEvent.CharacterChosen(ActorId.PLAYER, SRD_CLERIC.build, SRD_CLERIC.equipment, 10, SRD_CLERIC.id, "Dara Wynn")

/** Shield cast as the golden save's Reaction offer offers it, as JSON. */
private const val THE_SHIELD_CAST = """{"is":"cast","spell":"srd52:spell/shield","slot":2}"""

/** The golden save's Reaction offer of Shield, waiting on the player, as JSON. */
private val THE_SHIELD_OFFER = theJsonOfTheOneIn(aSaveHolding(resumes = listOf(ReactionOffer(ActorId.PLAYER, A_HIT_OFFERED, listOf(SHIELD_CAST)))))

private fun unreadable(flaw: SaveFlaw): SaveFormat.Read<*, *, *, *, *> = SaveFormat.Read.Unreadable(flaw)

class DamagedDndSaveTest {
    @Test
    fun `an event of a kind the rules do not have is refused as of an unknown kind`() {
        // Given
        val expected = unreadable(SaveFlaw.UnknownKind(THE_EVENT, "dnd5.5e:madeUp"))

        // When
        val actual = dndJsonSaves.read(aSaveTextWith("""{"kind":"dnd5.5e:madeUp","actor":"player"}"""))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a step of a kind the rules do not have is refused as of an unknown kind`() {
        // Given
        val expected = unreadable(SaveFlaw.UnknownKind("$THE_EVENT.frame", "dnd5.5e:madeUp"))

        // When
        val actual = dndJsonSaves.read(aSaveTextWith(pushed("""{"kind":"dnd5.5e:madeUp","actor":"player"}""")))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a question of a kind the rules do not have is refused as of an unknown kind`() {
        // Given
        val expected = unreadable(SaveFlaw.UnknownKind("$THE_EVENT.frame.decision.resume", "dnd5.5e:madeUp"))

        // When
        val actual = dndJsonSaves.read(aSaveTextWith(waitingOn("""{"kind":"dnd5.5e:madeUp"}""")))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a story effect of a kind the rules do not have is refused as of an unknown kind`() {
        // Given
        val expected = unreadable(SaveFlaw.UnknownKind("$THE_EVENT.frame.effects.0", "dnd5.5e:madeUp"))

        // When
        val actual = dndJsonSaves.read(aSaveTextWith(applying("""{"kind":"dnd5.5e:madeUp"}""")))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an effect that does what the rules have no name for is malformed at its name`() {
        // Given
        val expected = unreadable(SaveFlaw.Malformed("$THE_EVENT.effect.what.is"))
        val event = """{"kind":"dnd5.5e:effectAdded","actor":"player","effect":{"source":"bless","caster":"player",""" +
            """"what":{"is":"madeUp"},"lasts":"UntilEnded","endsOnDamage":false,"shaken":false}}"""

        // When
        val actual = dndJsonSaves.read(aSaveTextWith(event))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `damage written as words is malformed at its amount`() {
        // Given
        val expected = unreadable(SaveFlaw.Malformed("$THE_EVENT.amount"))

        // When
        val actual = dndJsonSaves.read(
            aSaveTextWith("""{"kind":"dnd5.5e:damaged","actor":"player","amount":"nine","critical":false,"massive":false}"""),
        )

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a creature named with the bar its options are joined by is malformed at its name`() {
        // Given
        val expected = unreadable(SaveFlaw.Malformed("$THE_EVENT.actor"))

        // When
        val actual = dndJsonSaves.read(
            aSaveTextWith("""{"kind":"dnd5.5e:damaged","actor":"goblin|2","amount":3,"critical":false,"massive":false}"""),
        )

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an effect's source named with the bar its options are joined by is malformed at the source`() {
        // Given
        val expected = unreadable(SaveFlaw.Malformed("$THE_EVENT.source"))

        // When
        val actual = dndJsonSaves.read(aSaveTextWith("""{"kind":"dnd5.5e:effectExtended","actor":"player","source":"grapple|2"}"""))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `damage below none, which the rules refuse, is malformed at the event`() {
        // Given
        val expected = unreadable(SaveFlaw.Malformed(THE_EVENT))

        // When
        val actual = dndJsonSaves.read(
            aSaveTextWith("""{"kind":"dnd5.5e:damaged","actor":"player","amount":-1,"critical":false,"massive":false}"""),
        )

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a pregen the content does not hold is malformed at the pregen`() {
        // Given
        val expected = unreadable(SaveFlaw.Malformed("$THE_EVENT.frame.pregen"))

        // When
        val actual = dndJsonSaves.read(aSaveTextWith(pushed("""{"kind":"dnd5.5e:characterChosen","pregen":"srd52:pregen/bard"}""")))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a character chosen as a pregen the content does not hold is malformed at its pregen`() {
        // Given
        val expected = unreadable(SaveFlaw.Malformed("$THE_EVENT.pregen"))
        val chosen = theJsonOfTheOneIn(aSaveHolding(events = listOf(CHOSEN_AS_THE_CLERIC)))

        // When
        val actual = dndJsonSaves.read(aSaveTextWith(chosen.replace("srd52:pregen/cleric", "srd52:pregen/bard")))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a level in a class the content does not hold is malformed at the class`() {
        // Given
        val expected = unreadable(SaveFlaw.Malformed("$THE_EVENT.entry.class"))
        val advanced = theJsonOfTheOneIn(
            aSaveHolding(events = listOf(DndEvent.CharacterAdvanced(ActorId.PLAYER, SRD_CLERIC.build.levels.first(), 10))),
        )

        // When
        val actual = dndJsonSaves.read(aSaveTextWith(advanced.replace("srd52:class/cleric", "srd52:class/bard")))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a build of a species the content does not hold is malformed at the species`() {
        // Given
        val expected = unreadable(SaveFlaw.Malformed("$THE_EVENT.build.species"))
        val chosen = theJsonOfTheOneIn(
            aSaveHolding(events = listOf(DndEvent.CharacterChosen(ActorId.PLAYER, SRD_CLERIC.build, emptyList(), 10))),
        )

        // When
        val actual = dndJsonSaves.read(aSaveTextWith(chosen.replace("srd52:species/human", "srd52:species/kender")))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a spell the content's classes do not offer is malformed where it is named`() {
        // Given
        val expected = unreadable(SaveFlaw.Malformed("$THE_EVENT.build.levels.0.answers.1.spells.0"))
        val chosen = theJsonOfTheOneIn(
            aSaveHolding(events = listOf(DndEvent.CharacterChosen(ActorId.PLAYER, SRD_CLERIC.build, emptyList(), 10))),
        )

        // When
        val actual = dndJsonSaves.read(aSaveTextWith(chosen.replace("srd52:spell/sacred-flame", "srd52:spell/wish")))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a monster whose stat block the content does not hold is malformed at the monster`() {
        // Given
        val expected = unreadable(SaveFlaw.Malformed("$THE_EVENT.monsters.0.monster"))
        val started = theJsonOfTheOneIn(aSaveHolding(events = listOf(EVERY_EVENT.filterIsInstance<DndEvent.CombatStarted>().first())))

        // When
        val actual = dndJsonSaves.read(aSaveTextWith(started.replace("srd52:monster/goblin-warrior", "srd52:monster/tarrasque")))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a sheet with scores its method does not allow is malformed at the sheet`() {
        // Given
        val expected = unreadable(SaveFlaw.Malformed("$THE_EVENT.frame.sheet"))
        val changed = theJsonOfTheOneIn(aSaveHolding(frames = listOf(DndFrame.ChangeSheet(A_HERO_BEING_MADE.sheet, SheetChange.Accept))))
        val strength = Regex(""""base":\{"Strength":\d+""")

        // When
        val actual = dndJsonSaves.read(aSaveTextWith(changed.replace(strength, """"base":{"Strength":30""")))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a sheet with an increase its background does not offer is malformed at the sheet`() {
        // Given
        val expected = unreadable(SaveFlaw.Malformed("$THE_EVENT.frame.sheet"))
        val changed = theJsonOfTheOneIn(aSaveHolding(frames = listOf(DndFrame.ChangeSheet(A_HERO_BEING_MADE.sheet, SheetChange.Accept))))
        val increase = Regex(""""increase":\{[^}]*\}""")

        // When
        val actual = dndJsonSaves.read(aSaveTextWith(changed.replace(increase, """"increase":{"Strength":9}""")))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a change naming the hero with a name a hero cannot have is malformed at the name`() {
        // Given
        val expected = unreadable(SaveFlaw.Malformed("$THE_EVENT.frame.change.name"))
        val named = theJsonOfTheOneIn(aSaveHolding(frames = listOf(DndFrame.ChangeSheet(A_HERO_BEING_MADE.sheet, SheetChange.Name("Ash")))))

        // When
        val actual = dndJsonSaves.read(aSaveTextWith(named.replace(""""name":"Ash"""", """"name":" Ash"""")))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a sheet whose hero has a name too long for a hero is malformed at the sheet`() {
        // Given
        val expected = unreadable(SaveFlaw.Malformed("$THE_EVENT.frame.sheet"))
        val changed = theJsonOfTheOneIn(aSaveHolding(frames = listOf(DndFrame.ChangeSheet(A_HERO_NAMED.sheet, SheetChange.Accept))))

        // When
        val actual = dndJsonSaves.read(aSaveTextWith(changed.replace(""""name":"Ash"""", """"name":"${"a".repeat(41)}"""")))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a character chosen under a blank name is malformed at its name`() {
        // Given
        val expected = unreadable(SaveFlaw.Malformed("$THE_EVENT.name"))
        val chosen = theJsonOfTheOneIn(aSaveHolding(events = listOf(CHOSEN_AS_DARA_WYNN)))

        // When
        val actual = dndJsonSaves.read(aSaveTextWith(chosen.replace(""""name":"Dara Wynn"""", """"name":"  """")))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a reaction offer offering no reaction is malformed at the question`() {
        // Given
        val expected = unreadable(SaveFlaw.Malformed("$THE_EVENT.frame.decision.resume"))

        // When
        val actual = dndJsonSaves.read(aSaveTextWith(THE_SHIELD_OFFER.replace(THE_SHIELD_CAST, "")))

        // Then
        assertEquals(expected, actual)
    }

    // Reading a save knows no state, so a Reaction its reactor could not take reads; taken, the rules let the hit pass
    // (ReactionTakenCheckedTest): fire bolt is no Reaction.
    @Test
    fun `a reaction offer casting fire bolt reads as saved, for the rules to let the hit pass when it is taken`() {
        // Given
        val fireBolt = """{"is":"cast","spell":"srd52:spell/fire-bolt","slot":0}"""
        val expected = listOf(Reaction.Cast(Spell.Id(checkNotNull(ContentId.parse("srd52:spell/fire-bolt"))), Spell.Level.of(0)))

        // When
        val read = dndJsonSaves.read(aSaveTextWith(THE_SHIELD_OFFER.replace(THE_SHIELD_CAST, fireBolt)))
        val actual = ((read as SaveFormat.Read.Saved).save.log.single().events.last() as Happened.OfRun).let { pushed ->
            (((pushed.event as RunEvent.FramePushed).frame as Stacked.Waiting).decision.resume as ReactionOffer).reactions
        }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a rest begun by the same member twice is malformed at its frame`() {
        // Given
        val expected = unreadable(SaveFlaw.Malformed("$THE_EVENT.frame"))
        val start = RestStart(mapOf(ActorId.PLAYER to RestStart.Member(7, 0)))
        val resting = theJsonOfTheOneIn(aSaveHolding(frames = listOf(DndFrame.FinishRest(Rest.Short, start))))
        val member = """{"actor":"player","hp":7,"hitDiceSpent":0}"""

        // When
        val actual = dndJsonSaves.read(aSaveTextWith(resting.replace(member, "$member,$member")))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a rest begun by a member at 0 hit points, which no rest can be, is malformed at that member`() {
        // Given
        val expected = unreadable(SaveFlaw.Malformed("$THE_EVENT.frame.start.0"))
        val start = RestStart(mapOf(ActorId.PLAYER to RestStart.Member(7, 0)))
        val resting = theJsonOfTheOneIn(aSaveHolding(frames = listOf(DndFrame.FinishRest(Rest.Long, start))))

        // When
        val actual = dndJsonSaves.read(aSaveTextWith(resting.replace(""""player","hp":7,""", """"player","hp":0,""")))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a short rest's choice whose start leaves out the player, who alone chooses in it, is malformed at the question`() {
        // Given
        val expected = unreadable(SaveFlaw.Malformed("$THE_EVENT.frame.decision.resume"))
        val asked = theJsonOfTheOneIn(aSaveHolding(resumes = listOf(ShortRestChoice(CharacterClass.HitDie.D8, gear = false, A_REST_START))))

        // When
        val actual = dndJsonSaves.read(aSaveTextWith(asked.replace("""{"actor":"player","hp":7,"hitDiceSpent":0},""", "")))

        // Then
        assertEquals(expected, actual)
    }
}

