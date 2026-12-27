package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.ability.abilityScores
import com.yonatankarp.reroll.dnd.action.Tactic
import com.yonatankarp.reroll.dnd.character.CharacterBuild
import com.yonatankarp.reroll.dnd.character.Species
import com.yonatankarp.reroll.dnd.character.built
import com.yonatankarp.reroll.dnd.character.fighterPregen
import com.yonatankarp.reroll.dnd.character.srdSpecies
import com.yonatankarp.reroll.dnd.creature.size.Size
import com.yonatankarp.reroll.dnd.creature.type.CreatureType
import com.yonatankarp.reroll.dnd.damage.DamageResponse
import com.yonatankarp.reroll.dnd.damage.DamageType
import com.yonatankarp.reroll.dnd.feature.Feature
import com.yonatankarp.reroll.dnd.feature.Passive
import com.yonatankarp.reroll.dnd.feature.featureId
import com.yonatankarp.reroll.dnd.grid.GridSize
import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.dnd.grid.text
import com.yonatankarp.reroll.dnd.grid.ground.Passage
import com.yonatankarp.reroll.dnd.grid.ground.Terrain
import com.yonatankarp.reroll.dnd.grid.ground.Walls
import com.yonatankarp.reroll.dnd.monster.Monster
import com.yonatankarp.reroll.dnd.monster.action
import com.yonatankarp.reroll.dnd.monster.printed
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.Combat
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.content.ContentId

// Creatures that move through others' spaces: a halfling with Halfling Nimbleness, a halfling made up with it and no
// size, the SRD's ape (Medium) as a foe to pass, a monster made up as a goblin warrior's 30-foot walk that may pass
// any creature's space, one made up with a ghost's Incorporeal Movement, one with an ooze's Amorphous and one of each
// size with no passage, on maps drawn
// as rows of codes: # a wall, ~ difficult terrain, G a goblin standing, F the fighter standing and . open ground.

/** The SRD's ape, a Medium foe. */
val SRD_APE: ContentId = requireNotNull(ContentId.parse("srd52:monster/ape"))

/** The id of the monster made up to pass any creature's space. */
val A_PASSER: ContentId = requireNotNull(ContentId.parse("test:monster/passer"))

/** The id of the monster made up as a ghost's Incorporeal Movement, through creatures and walls as Difficult Terrain. */
val AN_INCORPOREAL: ContentId = requireNotNull(ContentId.parse("test:monster/incorporeal"))

/** The id of the monster made up as an ooze's Amorphous, through gaps as narrow as 1 inch at no extra cost. */
val A_SQUEEZER: ContentId = requireNotNull(ContentId.parse("test:monster/squeezer"))

/** The id of the incorporeal made up with Strength 20, for a Long Jump of 20 feet after its run-up. */
val A_STRONG_INCORPOREAL: ContentId = requireNotNull(ContentId.parse("test:monster/strong-incorporeal"))

/** The ids of monsters made up of each size with no passage, by their size. */
val OF_SIZE: Map<Size, ContentId> = Size.entries.associateWith { requireNotNull(ContentId.parse("test:monster/${it.name.lowercase()}")) }

// A monster made up with a goblin warrior's numbers and its 30-foot walk, of [size], moving through what [passage] lets
// it, with Strength [strength].
private fun aMadeUpMonster(size: Size, passage: Passage? = null, strength: Int = 8) = Monster(
    15, 10, abilityScores(strength, 15, 10, 10, 8, 8), 2, 1,
    listOf(action("Slam", 4, 5, printed("1d6", 2, DamageType.Bludgeoning))), null,
    initiative = 2, speed = 30, damageResponse = DamageResponse.None, advantageDamage = null, bonusTactics = emptySet(),
    creatureType = CreatureType.Monstrosity, size = size, passage = passage,
)

/** The rulebook of a run with the SRD's fighter, gear and monsters, and the monsters made up here. */
val MOVE_THROUGH_RULEBOOK: Rulebook =
    when (
        val result = Rulebook.of(
            listOf(SRD_FIGHTER), SRD_ARMOUR, SRD_WEAPONS, SRD_SHIELDS,
            SRD_MONSTERS + OF_SIZE.map { (size, id) -> Monster.Id(id) to aMadeUpMonster(size) } + mapOf(
                Monster.Id(A_PASSER) to aMadeUpMonster(Size.Medium, Passage(Passage.Creatures.Any)),
                Monster.Id(AN_INCORPOREAL) to aMadeUpMonster(Size.Medium, Passage(Passage.Creatures.Any, walls = true, costly = true)),
                Monster.Id(A_SQUEEZER) to aMadeUpMonster(Size.Medium, Passage(null, squeeze = true)),
                Monster.Id(A_STRONG_INCORPOREAL) to
                    aMadeUpMonster(Size.Medium, Passage(Passage.Creatures.Any, walls = true, costly = true), strength = 20),
            ),
            items = emptyMap(),
        )
    ) {
        is Rulebook.Result.Built -> result.rulebook
        is Rulebook.Result.Refused -> error("Refused: ${result.findings}")
    }

private val NIMBLENESS = Feature(
    featureId("halfling-nimbleness"), "Halfling Nimbleness", listOf(Passive.MovesThrough(Passage(Passage.Creatures.Larger))), null, emptyList(),
)

/** The fighter pregen as a Small halfling with Halfling Nimbleness. */
val A_NIMBLE_HALFLING: CharacterBuild =
    fighterPregen(1, Species(srdSpecies("nimble-halfling"), 30, listOf(NIMBLENESS), size = Size.Small)).built()

/** The fighter pregen as a halfling with Halfling Nimbleness made up with no size. */
val A_NIMBLE_HALFLING_OF_NO_SIZE: CharacterBuild =
    fighterPregen(1, Species(srdSpecies("sizeless-halfling"), 30, listOf(NIMBLENESS))).built()

/** The eight squares round the fighter's 4,7 on the field. */
val ROUND_THE_FIGHTER = listOf(3 to 6, 4 to 6, 5 to 6, 3 to 7, 5 to 7, 3 to 8, 4 to 8, 5 to 8).map { (x, y) -> Square(x, y) }

/** The three squares round the first goblin's 0,0 on the field. */
val ROUND_THE_FIRST_GOBLIN = listOf(1 to 0, 0 to 1, 1 to 1).map { (x, y) -> Square(x, y) }

/** A foe of [size] made up on each of [squares]. */
fun foesOfSize(size: Size, squares: List<Square>): Array<Pair<Actor, Square>> =
    squares.mapIndexed { n, square -> fighter(ActorId("foe-$n"), Actor.Side.Enemy, statBlock = OF_SIZE.getValue(size)) to square }.toTypedArray()

/** An ape foe on each of [squares]. */
fun apesOn(squares: List<Square>): Array<Pair<Actor, Square>> =
    squares.mapIndexed { n, square -> fighter(ActorId("ape-$n"), Actor.Side.Enemy, hp = 19, statBlock = SRD_APE) to square }.toTypedArray()

/** A goblin foe on each of [squares]. */
fun goblinsOn(squares: List<Square>): Array<Pair<Actor, Square>> =
    squares.mapIndexed { n, square -> goblin(ActorId("foe-$n")) to square }.toTypedArray()

/** A party member standing on each of [squares]. */
fun partyOn(squares: List<Square>): Array<Pair<Actor, Square>> =
    squares.mapIndexed { n, square -> fighter(ActorId("ally-$n")) to square }.toTypedArray()

/** The same fight with the first goblin's stat block the passer's, having taken the Disengage so no way provokes. */
fun DndState.withThePasser(): DndState = DndState(
    actors.values.map {
        if (it.id != ROADSIDE_GOBLIN_1) it else fighter(it.id, Actor.Side.Enemy, statBlock = A_PASSER, effects = listOf(tookThe(Tactic.Disengage, by = it.id)))
    },
    gold, difficulty, combat,
)

/** Where [actor] can move in [state] by the rulebook with the passer, each square written as "x,y/feet/path". */
fun DndState.passesOf(actor: ActorId = ActorId.PLAYER): List<String> =
    actors.getValue(actor).squaresToMove(this, MOVE_THROUGH_RULEBOOK).map { it.reach.text() }

/** The id of the mover on a walled map, the incorporeal unless the test says otherwise. */
val INCORPOREAL = ActorId("incorporeal")

/**
 * A fight on the map whose [rows] of codes run from the top, with the [mover] (the incorporeal unless given) on the
 * square [at], having taken the Disengage so no way provokes.
 */
fun aWalledMap(vararg rows: String, at: Square = Square(0, 0), mover: ContentId = AN_INCORPOREAL): DndState {
    fun squares(code: Char) = rows.withIndex().flatMap { (y, row) -> row.withIndex().filter { it.value == code }.map { Square(it.index, y) } }
    val walker = fighter(INCORPOREAL, Actor.Side.Enemy, statBlock = mover, effects = listOf(tookThe(Tactic.Disengage, by = INCORPOREAL)))
    val goblins = squares('G').mapIndexed { n, square -> goblin(ActorId("goblin-$n")) to square }
    val fighters = squares('F').mapIndexed { n, square -> fighter(ActorId("fighter-$n")) to square }
    val standing = listOf(walker to at) + goblins + fighters
    val width = rows.first().length
    val terrain = Terrain(GridSize(width, rows.size), Walls(squares('#').toSet(), emptySet()), squares('~').toSet(), emptySet(), emptySet())
    val combat = Combat(
        A_FIGHT, standing.map { it.first.id }, 0, 1, placed(width, rows.size, *standing.map { (actor, square) -> actor.id to square }.toTypedArray()),
        terrain, NO_WAY_OUT, null, 0, emptyMap(), null, emptyList(),
    )
    return DndState(standing.map { it.first }, combat = combat)
}

/** A fight on the strip [codes], one row of [aWalledMap], with the [mover] on its square [at]. */
fun aWalledStrip(codes: String, at: Int = 0, mover: ContentId = AN_INCORPOREAL): DndState =
    aWalledMap(codes, at = Square(at, 0), mover = mover)

/** Where the mover on a walled map can move, each square written as "x,y/feet/path". */
fun DndState.mapPassesOf(): List<String> =
    actors.getValue(INCORPOREAL).squaresToMove(this, MOVE_THROUGH_RULEBOOK).map { it.reach.text() }

/** Where the incorporeal can move on a strip, each square as its column and the feet it costs, "x/feet", left to right. */
fun DndState.stripPassesOf(): List<String> =
    actors.getValue(INCORPOREAL).squaresToMove(this, MOVE_THROUGH_RULEBOOK).map { it.reach }.sortedBy { it.square.x }
        .map { "${it.square.x}/${it.feet}" }
