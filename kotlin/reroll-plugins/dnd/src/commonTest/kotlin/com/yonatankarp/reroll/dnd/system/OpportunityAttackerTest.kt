package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.action.KnownAction
import com.yonatankarp.reroll.dnd.action.Tactic
import com.yonatankarp.reroll.dnd.character.Pregen
import com.yonatankarp.reroll.dnd.character.WIZARD_LEVELLED
import com.yonatankarp.reroll.dnd.character.built
import com.yonatankarp.reroll.dnd.character.wizardPregen
import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.dnd.spellcasting.MAGE_ARMOR
import com.yonatankarp.reroll.dnd.spellcasting.MAGIC_MISSILE
import com.yonatankarp.reroll.dnd.spellcasting.SLEEP
import com.yonatankarp.reroll.dnd.spellcasting.Spell
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.decision.Next
import com.yonatankarp.reroll.kernel.event.Occurrence
import kotlin.test.Test
import kotlin.test.assertEquals

// What a creature strikes at a foe leaving its reach with: each character the first weapon it knows that reaches 10 feet
// or less, else its Unarmed Strike unless it keeps its Reaction for Shield; a stat block the first of its actions whose
// reach is left, wherever it is printed. A goblin warrior on 5,4 beside the player on 5,5 walks to 5,2, its turn, unless
// the test says otherwise.

private val PLAYER = ActorId.PLAYER

private fun DndState.walking(actor: ActorId, to: Square) =
    TACTIC_RULES.runFrame(DndFrame.Move(actor, to), this, noDice()).let { it.events to it.next }

/** What the goblin's walk to 5,2 through [path] gives once [attacks], each a foe and its action, are provoked from it. */
private fun theGoblinProvoking(
    vararg attacks: Pair<ActorId, KnownAction.Id>,
    feet: Int = 10,
    to: Square = Square(5, 2),
    path: List<Square>,
) =
    emptyList<Occurrence<DndEvent>>() to
        attacks.map { (foe, action) -> Next.Run(DndFrame.AttackRoll(foe, action, GOBLIN, opportunity = true, provokedFrom = Square(5, 4))) } +
        Next.Run(DndFrame.FinishMove(GOBLIN, to, feet, path = path)) + Next.Run(DndFrame.CheckCombatEnd)

/** What the fighter's 5-foot walk from [from] to [to] gives once [attack], a foe and its action, is provoked. */
private fun provokingTheFighter(from: Square, to: Square, attack: Pair<ActorId, KnownAction.Id>, path: List<Square>) =
    emptyList<Occurrence<DndEvent>>() to listOf(
        Next.Run(DndFrame.AttackRoll(attack.first, attack.second, PLAYER, opportunity = true, provokedFrom = from)),
        Next.Run(DndFrame.FinishMove(PLAYER, to, 5, path = path)),
        Next.Run(DndFrame.CheckCombatEnd),
    )

/** The wizard pregen as the player knowing the [levelled] spells, with nothing to hand. */
private fun aWizardEmptyHanded(levelled: List<Spell>) =
    thePlayer(SRD_WIZARD).copy(build = wizardPregen(1, levelled).built(), inventory = Actor.Inventory(emptyList(), emptyList()))

private fun aGoblinBeside(pregen: Pregen) = anArena(aGoblin() to Square(5, 4), thePlayer(pregen) to Square(5, 5))

class OpportunityAttackerTest {
    @Test
    fun `the fighter strikes with its longsword`() {
        // Given
        val expected = theGoblinProvoking(PLAYER to LONGSWORD, path = through("5,4 4,3 5,2"))

        // When
        val actual = aGoblinBeside(SRD_FIGHTER).walking(GOBLIN, Square(5, 2))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the wizard strikes with its dagger`() {
        // Given
        val expected = theGoblinProvoking(PLAYER to DAGGER, path = through("5,4 4,3 5,2"))

        // When
        val actual = aGoblinBeside(SRD_WIZARD).walking(GOBLIN, Square(5, 2))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the cleric strikes with its mace`() {
        // Given
        val expected = theGoblinProvoking(PLAYER to MACE, path = through("5,4 4,3 5,2"))

        // When
        val actual = aGoblinBeside(SRD_CLERIC).walking(GOBLIN, Square(5, 2))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the rogue strikes with its shortsword`() {
        // Given
        val expected = theGoblinProvoking(PLAYER to SHORTSWORD, path = through("5,4 4,3 5,2"))

        // When
        val actual = aGoblinBeside(SRD_ROGUE).walking(GOBLIN, Square(5, 2))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an ally with nothing to hand strikes with its unarmed strike`() {
        // Given
        val fight = anArena(
            aGoblin() to Square(5, 4), anAlly() to Square(5, 5), thePlayer(SRD_FIGHTER) to Square(20, 20),
        )
        val expected = theGoblinProvoking(ALLY to UNARMED_STRIKE, path = through("5,4 4,3 5,2"))

        // When
        val actual = fight.walking(GOBLIN, Square(5, 2))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the wizard with nothing to hand keeps its reaction for shield and strikes at no one`() {
        // Given
        val fight = anArena(aGoblin() to Square(5, 4), aWizardEmptyHanded(WIZARD_LEVELLED) to Square(5, 5))
        val expected = theGoblinProvoking(path = through("5,4 4,3 5,2"))

        // When
        val actual = fight.walking(GOBLIN, Square(5, 2))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a wizard with nothing to hand that knows no shield strikes with its unarmed strike`() {
        // Given
        val fight = anArena(aGoblin() to Square(5, 4), aWizardEmptyHanded(listOf(MAGIC_MISSILE, SLEEP, MAGE_ARMOR)) to Square(5, 5))
        val expected = theGoblinProvoking(PLAYER to UNARMED_STRIKE, path = through("5,4 4,3 5,2"))

        // When
        val actual = fight.walking(GOBLIN, Square(5, 2))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the fighter and an ally both beside the goblin strike in the initiative order`() {
        // Given
        val fight = anArena(
            aGoblin() to Square(5, 4), thePlayer(SRD_FIGHTER) to Square(5, 5), anAlly() to Square(4, 4),
        )
        val expected = theGoblinProvoking(PLAYER to LONGSWORD, ALLY to UNARMED_STRIKE, feet = 15, to = Square(8, 4), path = through("5,4 6,3 7,3 8,4"))

        // When
        val actual = fight.walking(GOBLIN, Square(8, 4))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a goblin that disengaged is struck at by no one`() {
        // Given
        val disengaged = aGoblin(effects = listOf(tookThe(Tactic.Disengage, by = GOBLIN)))
        val fight = anArena(disengaged to Square(5, 4), thePlayer(SRD_FIGHTER) to Square(5, 5))
        val expected = theGoblinProvoking(path = through("5,4 4,3 5,2"))

        // When
        val actual = fight.walking(GOBLIN, Square(5, 2))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `stepping from 5 to 10 feet of a goblin with a shortbow, a scimitar and a glaive provokes the scimitar between`() {
        // Given
        val fight = anArena(thePlayer(SRD_FIGHTER) to Square(5, 5), aSpearGoblin() to Square(5, 4))
        val expected = provokingTheFighter(Square(5, 5), Square(5, 6), GOBLIN to SCIMITAR_AFTER_A_SHORTBOW, path = through("5,5 5,6"))

        // When
        val actual = fight.walking(PLAYER, Square(5, 6))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `stepping from 10 to 15 feet of a goblin with a shortbow, a scimitar and a glaive provokes the glaive, last`() {
        // Given
        val fight = anArena(thePlayer(SRD_FIGHTER) to Square(5, 6), aSpearGoblin() to Square(5, 4))
        val expected = provokingTheFighter(Square(5, 6), Square(5, 7), GOBLIN to GLAIVE_LAST, path = through("5,6 5,7"))

        // When
        val actual = fight.walking(PLAYER, Square(5, 7))

        // Then
        assertEquals(expected, actual)
    }
}
