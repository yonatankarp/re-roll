package com.yonatankarp.reroll.run.turn

import com.yonatankarp.reroll.fixtures.adventure.goblinAmbush
import com.yonatankarp.reroll.fixtures.d6.Cost
import com.yonatankarp.reroll.fixtures.d6.D6Frame
import com.yonatankarp.reroll.fixtures.d6.D6System
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.dice.RngState
import com.yonatankarp.reroll.kernel.encounter.Encounter
import com.yonatankarp.reroll.kernel.event.NarrativeEvent
import com.yonatankarp.reroll.kernel.event.Occurrence
import com.yonatankarp.reroll.run.fixtures.DIRECTOR
import com.yonatankarp.reroll.run.fixtures.adventureEnded
import com.yonatankarp.reroll.run.fixtures.afterEncounter
import com.yonatankarp.reroll.run.fixtures.answered
import com.yonatankarp.reroll.run.fixtures.answering
import com.yonatankarp.reroll.run.fixtures.checkResolved
import com.yonatankarp.reroll.run.fixtures.cost
import com.yonatankarp.reroll.run.fixtures.ended
import com.yonatankarp.reroll.run.fixtures.enterScene
import com.yonatankarp.reroll.run.fixtures.entered
import com.yonatankarp.reroll.run.fixtures.flagSet
import com.yonatankarp.reroll.run.fixtures.foes
import com.yonatankarp.reroll.run.fixtures.gainLuck
import com.yonatankarp.reroll.run.fixtures.goto
import com.yonatankarp.reroll.run.fixtures.luckChanged
import com.yonatankarp.reroll.run.fixtures.popped
import com.yonatankarp.reroll.run.fixtures.pushed
import com.yonatankarp.reroll.run.fixtures.resolveChoice
import com.yonatankarp.reroll.run.fixtures.rolled
import com.yonatankarp.reroll.run.fixtures.setFlag
import com.yonatankarp.reroll.run.fixtures.shown
import com.yonatankarp.reroll.run.fixtures.startEncounter
import com.yonatankarp.reroll.run.fixtures.started
import com.yonatankarp.reroll.run.fixtures.story
import com.yonatankarp.reroll.run.fixtures.system
import com.yonatankarp.reroll.run.fixtures.toDo
import com.yonatankarp.reroll.run.state.Game
import com.yonatankarp.reroll.run.state.Stacked
import com.yonatankarp.reroll.story.state.EndReason
import kotlin.test.Test
import kotlin.test.assertEquals

// The ambush on the old road under the d6 system, each turn after the answer given to the one before.
class SettleGoblinAmbushTest {
    private val game = Game(D6System, goblinAmbush)

    // A miss tells the game master of an opening, so the director waits under all that follows. The goblins rush the
    // party at once: two rounds missed, each another opening, then both foes beaten, and the encounter's end lets the
    // story come to the fight. The directors run last, at the road and at the fight, where no beat waits.
    @Test
    fun `a missed look at the treeline is fought out before the party comes to the fight`() {
        // Given
        val road = game.started("road")
        val expected = listOf(
            pushed(resolveChoice("road", "0")),
            popped,
            rolled(RngState(172426263, 743151077, -1435675972, -752903485), 6 to 0),
            system(Occurrence.Told(NarrativeEvent.GmOpportunity)),
            story(checkResolved("miss")),
            pushed(DIRECTOR),
            pushed(toDo(startEncounter("roadside"), goto("fight"))),
            popped,
            system(Occurrence.Told(NarrativeEvent.EncounterStarted(Encounter.Id("roadside")))),
            pushed(afterEncounter("roadside", goto("fight"))),
            pushed(
                Stacked.System(
                    D6Frame.Round(Encounter.Id("roadside"), foes("d6-base:foe/goblin", "goblin-ambush:foe/chief")),
                ),
            ),
            popped,
            rolled(RngState(744337455, -36181860, 1632076393, -752903484), 6 to 1),
            system(Occurrence.Told(NarrativeEvent.GmOpportunity)),
            pushed(DIRECTOR),
            pushed(
                Stacked.System(
                    D6Frame.Round(Encounter.Id("roadside"), foes("d6-base:foe/goblin", "goblin-ambush:foe/chief")),
                ),
            ),
            popped,
            rolled(RngState(-39255192, 1803785649, 1249991807, -752903483), 6 to 1),
            system(Occurrence.Told(NarrativeEvent.GmOpportunity)),
            pushed(DIRECTOR),
            pushed(
                Stacked.System(
                    D6Frame.Round(Encounter.Id("roadside"), foes("d6-base:foe/goblin", "goblin-ambush:foe/chief")),
                ),
            ),
            popped,
            rolled(RngState(1807111291, -1634975625, -868908023, -752903482), 6 to 4),
            system(Occurrence.Told(NarrativeEvent.ActorDefeated(ActorId("d6-base:foe/goblin")))),
            pushed(Stacked.System(D6Frame.Round(Encounter.Id("roadside"), foes("goblin-ambush:foe/chief")))),
            popped,
            rolled(RngState(-1631386025, 769762385, 1587263080, -752903481), 6 to 4),
            system(Occurrence.Told(NarrativeEvent.ActorDefeated(ActorId("goblin-ambush:foe/chief")))),
            pushed(Stacked.System(D6Frame.Round(Encounter.Id("roadside"), foes()))),
            popped,
            system(Occurrence.Told(ended("roadside", Encounter.Outcome.Victory))),
            popped,
            popped,
            popped,
            pushed(toDo(goto("fight"))),
            popped,
            pushed(enterScene("fight")),
            popped,
            story(entered("fight")),
            pushed(DIRECTOR),
            popped,
            popped,
        )

        // When
        val actual = game.answered(road, "0").events

        // Then
        assertEquals(expected, actual)
    }

    // The system's effect is folded into the system's state before the party comes to the safe road, which ends it.
    @Test
    fun `driving the goblins off gains luck and ends the adventure on the safe road`() {
        // Given
        val fight = game.answered(game.started("road"), "0")
        val expected = listOf(
            pushed(resolveChoice("fight", "0")),
            popped,
            pushed(toDo(gainLuck(1), goto("safe-road"))),
            popped,
            system(Occurrence.Own(luckChanged("player", 1))),
            pushed(toDo(goto("safe-road"))),
            popped,
            pushed(enterScene("safe-road")),
            popped,
            story(entered("safe-road")),
            pushed(DIRECTOR),
            popped,
            story(adventureEnded(EndReason.Ending)),
        )

        // When
        val actual = game.answered(fight, "0").events

        // Then
        assertEquals(expected, actual)
    }

    // The round asks the player what winning through costs: the wait goes on top, and the run stops on it.
    @Test
    fun `a round won through stops the fight on what it costs`() {
        // Given
        val road = game.started("ambush")
        val expected = listOf(
            pushed(resolveChoice("road", "0")),
            popped,
            rolled(RngState(-1163878911, 1669554948, -1515914510, -606676517), 6 to 0),
            system(Occurrence.Told(NarrativeEvent.GmOpportunity)),
            story(checkResolved("miss")),
            pushed(DIRECTOR),
            pushed(toDo(startEncounter("roadside"), goto("fight"))),
            popped,
            system(Occurrence.Told(NarrativeEvent.EncounterStarted(Encounter.Id("roadside")))),
            pushed(afterEncounter("roadside", goto("fight"))),
            pushed(
                Stacked.System(
                    D6Frame.Round(Encounter.Id("roadside"), foes("d6-base:foe/goblin", "goblin-ambush:foe/chief")),
                ),
            ),
            popped,
            rolled(RngState(1672651445, -758328702, 1481609087, -606676516), 6 to 2),
            pushed(Stacked.Waiting(cost("roadside", "d6-base:foe/goblin", "goblin-ambush:foe/chief"))),
        )

        // When
        val actual = game.answered(road, "0").events

        // Then
        assertEquals(expected, actual)
    }

    // The wait is taken off and the cost paid: luck spent, the goblin beaten, and the chief fought until the next cost.
    @Test
    fun `a cost paid in luck beats the foe and the fight goes on to the next cost`() {
        // Given
        val firstCost = game.answered(game.started("ambush"), "0")
        val expected = listOf(
            popped,
            pushed(
                Stacked.System(
                    D6Frame.PayCost(
                        Encounter.Id("roadside"),
                        foes("d6-base:foe/goblin", "goblin-ambush:foe/chief"),
                        Cost.SpendLuck,
                    ),
                ),
            ),
            popped,
            system(Occurrence.Own(luckChanged("player", -1))),
            system(Occurrence.Told(NarrativeEvent.ActorDefeated(ActorId("d6-base:foe/goblin")))),
            pushed(Stacked.System(D6Frame.Round(Encounter.Id("roadside"), foes("goblin-ambush:foe/chief")))),
            popped,
            rolled(RngState(-760892181, 449579895, 37837060, -606676515), 6 to 1),
            system(Occurrence.Told(NarrativeEvent.GmOpportunity)),
            pushed(DIRECTOR),
            pushed(Stacked.System(D6Frame.Round(Encounter.Id("roadside"), foes("goblin-ambush:foe/chief")))),
            popped,
            rolled(RngState(448884082, 340533540, -372710806, -606676514), 6 to 1),
            system(Occurrence.Told(NarrativeEvent.GmOpportunity)),
            pushed(DIRECTOR),
            pushed(Stacked.System(D6Frame.Round(Encounter.Id("roadside"), foes("goblin-ambush:foe/chief")))),
            popped,
            rolled(RngState(340133684, 940570042, 1480696208, -606676513), 6 to 2),
            pushed(Stacked.Waiting(cost("roadside", "goblin-ambush:foe/chief"))),
        )

        // When
        val actual = game.answered(firstCost, "spendLuck").events

        // Then
        assertEquals(expected, actual)
    }

    // Taking time beats nobody: the chief is fought again until he falls, and the story carries on to the fight.
    @Test
    fun `a cost paid in time fights the foe again until the encounter ends`() {
        // Given
        val secondCost = game.answering(game.started("ambush"), "0", "spendLuck").last()
        val expected = listOf(
            popped,
            pushed(
                Stacked.System(
                    D6Frame.PayCost(Encounter.Id("roadside"), foes("goblin-ambush:foe/chief"), Cost.TakeTime),
                ),
            ),
            popped,
            pushed(Stacked.System(D6Frame.Round(Encounter.Id("roadside"), foes("goblin-ambush:foe/chief")))),
            popped,
            rolled(RngState(940831296, 441363984, 1513611009, -606676512), 6 to 5),
            system(Occurrence.Told(NarrativeEvent.ActorDefeated(ActorId("goblin-ambush:foe/chief")))),
            pushed(Stacked.System(D6Frame.Round(Encounter.Id("roadside"), foes()))),
            popped,
            system(Occurrence.Told(ended("roadside", Encounter.Outcome.Victory))),
            popped,
            popped,
            popped,
            pushed(toDo(goto("fight"))),
            popped,
            pushed(enterScene("fight")),
            popped,
            story(entered("fight")),
            pushed(DIRECTOR),
            popped,
            popped,
        )

        // When
        val actual = game.answered(secondCost, "takeTime").events

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a look at the treeline that spots the ambush goes straight to the fight`() {
        // Given
        val road = game.started("crows")
        val expected = listOf(
            pushed(resolveChoice("road", "0")),
            popped,
            rolled(RngState(-587792069, 477721392, -1393611050, -1337972961), 6 to 4),
            story(checkResolved("hit")),
            pushed(toDo(setFlag("spotted-ambush"), goto("fight"))),
            popped,
            story(flagSet("spotted-ambush")),
            pushed(toDo(goto("fight"))),
            popped,
            pushed(enterScene("fight")),
            popped,
            story(entered("fight")),
            pushed(DIRECTOR),
            popped,
        )

        // When
        val actual = game.answered(road, "0").events

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `turning back to warn the village ends the adventure there`() {
        // Given
        val road = game.started("home")
        val expected = listOf(
            pushed(resolveChoice("road", "1")),
            popped,
            pushed(toDo(goto("village"))),
            popped,
            pushed(enterScene("village")),
            popped,
            story(entered("village")),
            pushed(DIRECTOR),
            popped,
            story(adventureEnded(EndReason.Ending)),
        )

        // When
        val actual = game.answered(road, "1").events

        // Then
        assertEquals(expected, actual)
    }

    // Each turn stops on the road's choices, a cost for each foe, the fight's choice, and nothing once it has ended.
    @Test
    fun `each turn of the ambush stops on the decision that comes next`() {
        // Given
        val road = game.started("ambush")
        val expected = listOf(
            "scene scene:road options 0,1",
            "system d6:cost:roadside:d6-base:foe/goblin options spendLuck,takeTime",
            "system d6:cost:roadside:goblin-ambush:foe/chief options spendLuck,takeTime",
            "scene scene:fight options 0",
            "none",
        )

        // When
        val actual = (listOf(road) + game.answering(road, "0", "spendLuck", "takeTime", "0")).map { it.pending.shown() }

        // Then
        assertEquals(expected, actual)
    }
}
