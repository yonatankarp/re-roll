package com.yonatankarp.reroll.dnd.view.board

import com.yonatankarp.reroll.dnd.grid.GridSize
import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.dnd.grid.battlemap.Picture
import com.yonatankarp.reroll.dnd.grid.ground.Terrain
import com.yonatankarp.reroll.dnd.grid.ground.Walls
import com.yonatankarp.reroll.dnd.state.ActiveEffect
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.Combat
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.dnd.system.ALLY
import com.yonatankarp.reroll.dnd.system.A_FIGHT
import com.yonatankarp.reroll.dnd.system.GOBLIN
import com.yonatankarp.reroll.dnd.system.NO_WAY_OUT
import com.yonatankarp.reroll.dnd.system.fighter
import com.yonatankarp.reroll.dnd.system.placed
import com.yonatankarp.reroll.dnd.system.player
import com.yonatankarp.reroll.dnd.view.DndView
import com.yonatankarp.reroll.dnd.view.HOLLIS_CHOSEN
import com.yonatankarp.reroll.dnd.view.THE_VIEW
import com.yonatankarp.reroll.dnd.view.choice.TheRoadsChoice
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.decision.Decision
import com.yonatankarp.reroll.kernel.decision.Option
import com.yonatankarp.reroll.kernel.decision.Resume
import com.yonatankarp.reroll.run.turn.Pending
import com.yonatankarp.reroll.story.frame.StoryFrame
import com.yonatankarp.reroll.application.port.input.shown.Combat as Shown

// Fights set up by hand for the board: Hollis Brand, an ally and goblin warriors on ground drawn one string a row.

/** A second goblin warrior. */
val GOBLIN_2 = ActorId("goblin-2")

/** Hollis Brand, the fighter pregen, as chosen. */
val HOLLIS: Actor = HOLLIS_CHOSEN.player

/** A goblin warrior under [id], at [hp] of its 10 Hit Points, with [effects] on it. */
fun aGoblin(id: ActorId = GOBLIN, hp: Int = 10, effects: List<ActiveEffect> = emptyList()) =
    fighter(id, Actor.Side.Enemy, hp = hp, effects = effects)

/** An ally playing the fighter's build, at [hp] of its 12 Hit Points, with [successes] at Death Saving Throws. */
fun anAlly(hp: Int = 12, successes: Int = 0) = fighter(ALLY, hp = hp, successes = successes)

/** The room: 12 by 7, a wall down column 6 but for its door on row 3. */
val THE_ROOM = listOf(
    "......#.....",
    "......#.....",
    "......#.....",
    "............",
    "......#.....",
    "......#.....",
    "......#.....",
)

/** Another picture, of the road, in squares of 100 pixels. */
val THE_ROAD = Picture.of("road.webp", Picture.Crop(0, 0, 1600, 1100), 16, 11)

/** The room's picture cropped from 2 squares right and 1 down, in squares of 100 pixels. */
val THE_ROOM_CROPPED = Picture.of("test.webp", Picture.Crop(200, 100, 1200, 700), 12, 7)

/** The ground [rows] draw: # walls, ~ difficult terrain, h half cover, t three-quarters cover, d Dim Light, x Darkness. */
fun groundOf(rows: List<String>): Terrain = Terrain(
    GridSize(rows.first().length, rows.size), Walls(drawn(rows, '#'), emptySet()), drawn(rows, '~'), drawn(rows, 'h'),
    drawn(rows, 't'), dim = drawn(rows, 'd'), dark = drawn(rows, 'x'), shallow = drawn(rows, 'w'), deep = drawn(rows, 'W'),
)

/** The squares of [rows] drawn as [code], o for a cell of a picture seen. */
fun drawn(rows: List<String>, code: Char): Set<Square> =
    rows.flatMapIndexed { y, row -> row.mapIndexedNotNull { x, cell -> Square(x, y).takeIf { cell == code } } }.toSet()

/**
 * A fight on [terrain] between the creatures [standing], each on its square, the first one's turn, drawn on [picture]
 * (none: no fog of war), of which the party has seen the cells [revealed], and the cells it has seen of other
 * pictures ([elsewhere]), fought in the lair of [lair], if anyone's.
 */
fun aFightOn(
    terrain: Terrain,
    vararg standing: Pair<Actor, Square>,
    picture: Picture? = null,
    revealed: Set<Square> = emptySet(),
    elsewhere: Map<Picture.Id, Set<Square>> = emptyMap(),
    lair: ActorId? = null,
): DndState {
    val combat = Combat(
        A_FIGHT, standing.map { it.first.id }, 0, 1,
        placed(terrain.grid.width, terrain.grid.height, *standing.map { (it, at) -> it.id to at }.toTypedArray()),
        terrain, NO_WAY_OUT, null, 0, emptyMap(), null, emptyList(), picture, lair = lair,
    )
    return DndState(standing.map { it.first }, combat = combat, revealed = elsewhere + picture?.let { mapOf(it.id to revealed) }.orEmpty())
}

/**
 * The fight at [state] as the board of [view] shows it while the story asks its own choice, so nothing of the fight is
 * asked.
 */
fun theFightAt(state: DndState, view: DndView = THE_VIEW): Shown? = view.combat(Pending.OfStory(THE_ROADS_CHOICE), state)

private val THE_ROADS_CHOICE = Decision<StoryFrame.ResolveChoice, Resume<StoryFrame.ResolveChoice>>(
    "scene:road", ActorId.PLAYER, "The road", listOf(Option(Option.Id("0"), "Take the road")), TheRoadsChoice,
)
