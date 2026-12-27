package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.character.CharacterBuild
import com.yonatankarp.reroll.dnd.character.FIGHTER
import com.yonatankarp.reroll.dnd.character.level
import com.yonatankarp.reroll.dnd.dice.ScriptedDice
import com.yonatankarp.reroll.dnd.progression.LevelUpHp
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.dnd.system.DndFrame.BuildStep.HitPointsPick
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.decision.Option
import com.yonatankarp.reroll.kernel.event.Occurrence
import com.yonatankarp.reroll.kernel.system.Refusal
import com.yonatankarp.reroll.kernel.system.RunSetup
import com.yonatankarp.reroll.kernel.system.SystemSetting
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

// Hit Points at level up as the run chose: the fixed value, a roll of the Hit Die, or the player asked each time.
// The SRD fighter has a d10 and Constitution 14 (+2): 12 at level 1, 6 + 2 more at level 2 by the fixed value.
class LevelUpHitPointsTest {
    @Test
    fun `the setting offers the three ways, the fixed value by default`() {
        // Given
        val expected = listOf("Hit Points at level up", "average:Average", "roll:Roll", "ask:Ask each time", "average")

        // When
        val setting = DndSystem.DEFINITION.settings.single { it.id == SystemSetting.Id("levelUpHp") }
        val actual = listOf(setting.label) + setting.options.map { "${it.id.value}:${it.label}" } + setting.default.value

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a run keeps the way chosen, and the fixed value when none is`() {
        // Given
        val table = listOf(null to LevelUpHp.Average, "average" to LevelUpHp.Average, "roll" to LevelUpHp.Roll, "ask" to LevelUpHp.Ask)
        val expected = table.map { it.second }

        // When
        val actual = table.map { (chosen, _) ->
            val settings = chosen?.let { mapOf(SystemSetting.Id("levelUpHp") to Option.Id(it)) }.orEmpty()
            THE_RULES.createRun(RunSetup(settings, listOf(RunSetup.Member(ActorId.PLAYER, "Ash", RunSetup.Member.Role.Player)), noDice())).levelUpHp
        }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `by the fixed value the player takes the level without a roll`() {
        // Given
        val expected = listOf(DndEvent.CharacterAdvanced(ActorId.PLAYER, level(FIGHTER), 20))

        // When
        val actual = partyOf(LevelUpHp.Average).playingOut(DndFrame.AdvanceParty, noDice()).advances

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `by a roll the player's level adds the face rolled and its constitution`() {
        // Given
        val expected = listOf(DndEvent.CharacterAdvanced(ActorId.PLAYER, rolledFighterLevel(3), 17))

        // When
        val actual = partyOf(LevelUpHp.Roll).playingOut(DndFrame.AdvanceParty, ScriptedDice(listOf(3))).advances

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `asked each time, the player is offered the average with its number, or a roll`() {
        // Given
        val expected = listOf("Hit Points at level up." to listOf("average:Take the average (8)", "roll:Roll the Hit Die"))

        // When
        val actual = partyOf(LevelUpHp.Ask).playingOut(DndFrame.AdvanceParty, noDice()).asked
            .filter { it.resume is HitPointsChoice }
            .map { decision -> decision.prompt to decision.options.map { "${it.id.value}:${it.label}" } }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `asked each time, the player's answer takes the average or rolls the hit die`() {
        // Given
        val table = listOf(
            "average" to DndEvent.CharacterAdvanced(ActorId.PLAYER, level(FIGHTER), 20),
            "roll" to DndEvent.CharacterAdvanced(ActorId.PLAYER, rolledFighterLevel(9), 23),
        )
        val expected = table.map { listOf(it.second) }

        // When
        val actual = table.map { (answer, _) ->
            partyOf(LevelUpHp.Ask).playingOut(DndFrame.AdvanceParty, ScriptedDice(listOf(9))) { decision, _ ->
                if (decision.resume is HitPointsChoice) Option.Id(answer) else decision.options.first().id
            }.advances
        }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a companion rolls when the run rolls, and takes the average when the run asks or takes it`() {
        // Given: the companion fighter goes up first, so the first face scripted is its own
        val table = listOf(LevelUpHp.Average, LevelUpHp.Ask, LevelUpHp.Roll)
        val expected = listOf(20, 20, 18)

        // When
        val actual = table.map { mode ->
            val party = partyOf(mode, aCompanionPlaying(SRD_FIGHTER.build))
            party.playingOut(DndFrame.AdvanceParty, ScriptedDice(listOf(4, 4))) { decision, _ ->
                if (decision.resume is HitPointsChoice) HitPointsChoice.AVERAGE else decision.options.first().id
            }.advances.first { it.actor == ALLY }.hp
        }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the policy takes the average when asked`() {
        // Given
        val decision = partyOf(LevelUpHp.Ask).playingOut(DndFrame.AdvanceParty, noDice()).asked.single { it.resume is HitPointsChoice }
        val expected = HitPointsChoice.AVERAGE

        // When
        val actual = THE_RULES.policy(decision, partyOf(LevelUpHp.Ask), noDice())

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a pick of hit points is refused in a run that does not ask`() {
        // Given
        val step = DndFrame.BuildStep(ActorId.PLAYER, emptyList(), HitPointsPick.Roll)

        // When
        val actual = listOf(LevelUpHp.Average, LevelUpHp.Roll).map { mode ->
            assertFailsWith<Refusal> { THE_RULES.runFrame(step, partyOf(mode), ScriptedDice(listOf(5))) }.message
        }

        // Then
        assertEquals(List(2) { "Only a run that asks picks how Hit Points go up" }, actual)
    }

    @Test
    fun `a rolled level is refused in a run that takes the fixed value, and kept in one that rolls`() {
        // Given
        val advanced = DndEvent.CharacterAdvanced(ActorId.PLAYER, rolledFighterLevel(5), 19)
        val expected = 19

        // When
        val refused = assertFailsWith<Refusal> { THE_RULES.applyEvent(partyOf(LevelUpHp.Average), advanced) }
        val actual = THE_RULES.applyEvent(partyOf(LevelUpHp.Roll), advanced).actors.getValue(ActorId.PLAYER).hp

        // Then
        assertEquals("player rolled its Hit Points in a run that takes the fixed value", refused.message)
        assertEquals(expected, actual)
    }

    @Test
    fun `an answer that is neither way is refused`() {
        // Given
        val choice = HitPointsChoice(ActorId.PLAYER, emptyList())

        // When
        val actual = assertFailsWith<Refusal> { choice.answered(Option.Id("max")) }.message

        // Then
        assertEquals("Not a way to take Hit Points: max", actual)
    }

    @Test
    fun `a rolled level throws its hit die before the level is taken, and the fixed value throws none`() {
        // Given: the SRD fighter's d10 shows 7, Constitution +2
        val table = listOf(LevelUpHp.Roll to listOf(7), LevelUpHp.Average to emptyList())
        val expected = listOf(
            listOf(
                DndEvent.DieRolled(ActorId.PLAYER, DndEvent.DieRolled.What.HitDie, 10, 7, 2, 9),
                DndEvent.CharacterAdvanced(ActorId.PLAYER, rolledFighterLevel(7), 21),
            ),
            listOf(DndEvent.CharacterAdvanced(ActorId.PLAYER, level(FIGHTER), 20)),
        )

        // When
        val actual = table.map { (mode, faces) ->
            partyOf(mode).playingOut(DndFrame.AdvanceParty, ScriptedDice(faces)).events
                .filterIsInstance<Occurrence.Own<DndEvent>>().map { it.event }
                .filter { it is DndEvent.DieRolled || it is DndEvent.CharacterAdvanced }
        }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `asked each time, a roll throws the hit die and the average throws none`() {
        // Given
        val table = listOf("roll" to 1, "average" to 0)
        val expected = table.map { it.second }

        // When
        val actual = table.map { (answer, _) ->
            partyOf(LevelUpHp.Ask).playingOut(DndFrame.AdvanceParty, ScriptedDice(listOf(4))) { decision, _ ->
                if (decision.resume is HitPointsChoice) Option.Id(answer) else decision.options.first().id
            }.events.count { (it as? Occurrence.Own<DndEvent>)?.event is DndEvent.DieRolled }
        }

        // Then
        assertEquals(expected, actual)
    }
}

private fun partyOf(levelUpHp: LevelUpHp, vararg others: Actor): DndState =
    DndState(listOf(thePlayerAsPregen(SRD_FIGHTER)) + others, levelUpHp = levelUpHp)

private fun rolledFighterLevel(face: Int) = CharacterBuild.LevelEntry(FIGHTER, emptyList(), hitDie = face)
