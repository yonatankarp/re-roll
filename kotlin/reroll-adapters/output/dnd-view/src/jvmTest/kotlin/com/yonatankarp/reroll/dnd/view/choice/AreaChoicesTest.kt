package com.yonatankarp.reroll.dnd.view.choice

import com.yonatankarp.reroll.dnd.character.CharacterBuild
import com.yonatankarp.reroll.dnd.character.built
import com.yonatankarp.reroll.dnd.character.wizardPregen
import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.dnd.spellcasting.ENTANGLE
import com.yonatankarp.reroll.dnd.spellcasting.SLEEP
import com.yonatankarp.reroll.dnd.spellcasting.THUNDERWAVE
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.Combat
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.dnd.system.ALLY
import com.yonatankarp.reroll.dnd.system.A_FIGHT
import com.yonatankarp.reroll.dnd.system.AimArea
import com.yonatankarp.reroll.dnd.system.DndFrame
import com.yonatankarp.reroll.dnd.system.DndResume
import com.yonatankarp.reroll.dnd.system.GOBLIN
import com.yonatankarp.reroll.dnd.system.NO_WAY_OUT
import com.yonatankarp.reroll.dnd.system.REARGUARD_FIGHT
import com.yonatankarp.reroll.dnd.system.REARGUARD_GOBLIN
import com.yonatankarp.reroll.dnd.system.ROADSIDE_FIGHT
import com.yonatankarp.reroll.dnd.system.ROADSIDE_GOBLIN_1
import com.yonatankarp.reroll.dnd.system.ROADSIDE_GOBLIN_2
import com.yonatankarp.reroll.dnd.system.SRD_WIZARD
import com.yonatankarp.reroll.dnd.system.aRunAs
import com.yonatankarp.reroll.dnd.system.fighter
import com.yonatankarp.reroll.dnd.system.fighting
import com.yonatankarp.reroll.dnd.system.goblin
import com.yonatankarp.reroll.dnd.system.openGround
import com.yonatankarp.reroll.dnd.system.placed
import com.yonatankarp.reroll.dnd.view.HOLLIS_CHOSEN
import com.yonatankarp.reroll.dnd.view.THE_ROADSIDE
import com.yonatankarp.reroll.dnd.view.THE_VIEW
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.decision.Decision
import com.yonatankarp.reroll.run.turn.Pending
import kotlin.test.Test
import kotlin.test.assertEquals

// Aiming an area: Corin Vale casting Sleep at the roadside. Each square is named as on the map, before whom the area
// catches there by name, the squares that catch most first. A cube from its caster, as Thunderwave's, is aimed at a
// neighbour, named by the way it lies.

private fun aimingSleep(): List<Pair<String, String>> {
    val (playing, turn) = atThePlayersFirstTurn(aRunAs(SRD_WIZARD), ROADSIDE_FIGHT, "replay-0")
    return playing.after(turn, "spell:srd52:spell/sleep|aim").second.labels()
}

/** The wizard on 5,5 playing [build], with a goblin on 5,3 and a friend between them on 5,4. */
private fun theWizardBesideAFriend(build: CharacterBuild): DndState {
    val wizard = Actor(
        ActorId.PLAYER, Actor.Side.Party, 8, 0, Actor.DeathSaves(0, 0), emptyList(), Actor.Exhaustion.of(0), Actor.Budget.Whole,
        emptyList(), Actor.Spent.Nothing, Actor.Inventory(emptyList(), emptyList()), build, heroicInspiration = false, monster = null,
    )
    val standing = listOf(ActorId.PLAYER to Square(5, 5), GOBLIN to Square(5, 3), ALLY to Square(5, 4))
    return DndState(
        listOf(wizard, goblin(), fighter(ALLY)),
        combat = Combat(
            A_FIGHT, standing.map { it.first }, 0, 1, placed(30, 30, *standing.toTypedArray()), openGround(30, 30), NO_WAY_OUT, null, 0,
            emptyMap(), null, emptyList(),
        ),
    )
}

class AreaChoicesTest {
    @Test
    fun `each square names the goblins it catches, both of them, one, the other, then nobody`() {
        // Given
        val expected = listOf(
            "8,5" to "I6: catches Goblin Warrior 1 and Goblin Warrior 2",
            "9,5" to "J6: catches Goblin Warrior 1 and Goblin Warrior 2",
            "10,5" to "K6: catches Goblin Warrior 1 and Goblin Warrior 2",
            "8,3" to "I4: catches Goblin Warrior 1",
            "9,3" to "J4: catches Goblin Warrior 1",
            "10,3" to "K4: catches Goblin Warrior 1",
            "8,4" to "I5: catches Goblin Warrior 1",
            "9,4" to "J5: catches Goblin Warrior 1",
            "10,4" to "K5: catches Goblin Warrior 1",
            "8,6" to "I7: catches Goblin Warrior 2",
            "9,6" to "J7: catches Goblin Warrior 2",
            "10,6" to "K7: catches Goblin Warrior 2",
            "8,7" to "I8: catches Goblin Warrior 2",
            "9,7" to "J8: catches Goblin Warrior 2",
            "10,7" to "K8: catches Goblin Warrior 2",
            "0,0" to "A1: catches nobody",
        )

        // When
        val actual = aimingSleep().take(expected.size)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `turning back comes last`() {
        // Given
        val expected = "back" to "Choose something else"

        // When
        val actual = aimingSleep().last()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a square catching three goblins names the last after and`() {
        // Given: Goblin Warrior 3 from the rearguard beside the two on the road
        val rearguard = HOLLIS_CHOSEN.fighting(REARGUARD_FIGHT, "start-0").actors.getValue(REARGUARD_GOBLIN)
        val threeGoblins = DndState(THE_ROADSIDE.actors.values.toList() + rearguard)
        val aiming = AimArea(
            ActorId.PLAYER, SLEEP.id, null,
            listOf(AimArea.Aim(Square(8, 5), listOf(ROADSIDE_GOBLIN_1, ROADSIDE_GOBLIN_2, REARGUARD_GOBLIN))),
        )
        val asked = Decision<DndFrame, DndResume>("dnd5.5e:aim:player:1", ActorId.PLAYER, "Aim", aiming.options, aiming)
        val expected = "8,5" to "I6: catches Goblin Warrior 1, Goblin Warrior 2 and Goblin Warrior 3"

        // When
        val actual = THE_VIEW.choices(Pending.OfSystem(asked), threeGoblins).labels().first()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a cube from the caster names each neighbour by its way and the caster's own side apart`() {
        // Given: the thundering wizard on 5,5 with a goblin north of it, a friend between them
        val fight = theWizardBesideAFriend(wizardPregen(1, listOf(THUNDERWAVE)).built())
        val aiming = AimArea(
            ActorId.PLAYER, THUNDERWAVE.id, null,
            listOf(
                AimArea.Aim(Square(5, 4), listOf(GOBLIN, ALLY)), AimArea.Aim(Square(4, 4), listOf(ALLY)),
                AimArea.Aim(Square(6, 4), listOf(GOBLIN)), AimArea.Aim(Square(6, 6), emptyList()),
            ),
        )
        val asked = Decision<DndFrame, DndResume>("dnd5.5e:aim:player:1", ActorId.PLAYER, "Aim", aiming.options, aiming)
        val goblin = "Goblin Warrior"
        val friend = "Hollis Brand"
        val expected = listOf(
            "5,4" to "North: catches $goblin, and also $friend",
            "4,4" to "North-west: catches only your side: $friend",
            "6,4" to "North-east: catches $goblin",
            "6,6" to "South-east: catches nobody",
            "back" to "Choose something else",
        )

        // When
        val actual = THE_VIEW.choices(Pending.OfSystem(asked), fight).labels()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a sphere aimed beside its caster is still named as on the map`() {
        // Given: the wizard's Sleep aimed at the square north of it
        val fight = theWizardBesideAFriend(wizardPregen(1).built())
        val aiming = AimArea(ActorId.PLAYER, SLEEP.id, null, listOf(AimArea.Aim(Square(5, 4), listOf(GOBLIN))))
        val asked = Decision<DndFrame, DndResume>("dnd5.5e:aim:player:1", ActorId.PLAYER, "Aim", aiming.options, aiming)
        val expected = "5,4" to "F5: catches Goblin Warrior"

        // When
        val actual = THE_VIEW.choices(Pending.OfSystem(asked), fight).labels().first()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a cube of rough ground beside its caster is named as on the map, the caster's own side apart`() {
        // Given: the entangling wizard's cube aimed north of it, catching the goblin and the friend
        val fight = theWizardBesideAFriend(wizardPregen(1, listOf(ENTANGLE)).built())
        val aiming = AimArea(ActorId.PLAYER, ENTANGLE.id, null, listOf(AimArea.Aim(Square(5, 3), listOf(GOBLIN, ALLY))))
        val asked = Decision<DndFrame, DndResume>("dnd5.5e:aim:player:1", ActorId.PLAYER, "Aim", aiming.options, aiming)
        val expected = "5,3" to "F4: catches Goblin Warrior, and also Hollis Brand"

        // When
        val actual = THE_VIEW.choices(Pending.OfSystem(asked), fight).labels().first()

        // Then
        assertEquals(expected, actual)
    }
}
