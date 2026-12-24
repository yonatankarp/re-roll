package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.character.built
import com.yonatankarp.reroll.dnd.character.fighterPregen
import com.yonatankarp.reroll.dnd.character.srdItem
import com.yonatankarp.reroll.dnd.dice.ScriptedDice
import com.yonatankarp.reroll.dnd.encounter.DndEncounter
import com.yonatankarp.reroll.dnd.equipment.Item
import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.dnd.grid.battlemap.Battlemap
import com.yonatankarp.reroll.dnd.grid.built
import com.yonatankarp.reroll.dnd.grid.ground.Glow
import com.yonatankarp.reroll.dnd.grid.ground.LightSensitivity
import com.yonatankarp.reroll.dnd.grid.marksOf
import com.yonatankarp.reroll.dnd.monster.Monster
import com.yonatankarp.reroll.dnd.state.ActiveEffect
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.dnd.state.Modifier
import com.yonatankarp.reroll.dnd.treasure.Coins
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.content.ContentId
import com.yonatankarp.reroll.kernel.dice.Dice
import com.yonatankarp.reroll.kernel.encounter.Encounter
import com.yonatankarp.reroll.kernel.event.Occurrence

// Lights a hero carries: a torch shedding Bright Light 20 feet and Dim Light 20 feet past that, and a lamp shedding 15
// and 30 and a hooded lantern 30 and 30, each while it has Oil, in rules that know them beside the SRD's pregens and
// gear. A fight in a passage of 9 by 3 squares, the party starting on 0,1 and a goblin warrior on 8,1, in Darkness, in
// Dim Light or in Bright Light.

val TORCH: ContentId = srdItem("torch")
val LAMP: ContentId = srdItem("lamp")
val HOODED_LANTERN: ContentId = srdItem("lantern-hooded")
val SHIELD_ITEM: ContentId = srdItem("shield")
val TINDERBOX: ContentId = srdItem("tinderbox")
val OIL: ContentId = srdItem("oil")

/** What a torch sheds while it burns. */
val TORCHLIGHT = Glow.Shining(20, 20)

/** What a lamp sheds while it burns. */
val LAMPLIGHT = Glow.Shining(15, 30)

/** What a hooded lantern sheds while it burns. */
val LANTERNLIGHT = Glow.Shining(30, 30)

/** A goblin warrior made up hampered on its ability checks, Initiative among them, in Bright Light. */
val LIGHT_SHY: ContentId = testMonster("light-shy")

private val LIGHT_SHY_GOBLIN = aGoblinWarriorHamperedBy(LightSensitivity(LightSensitivity.Harmful.Bright, setOf(LightSensitivity.Roll.Checks)))

private val LIGHTS = mapOf(
    TORCH to Item("Torch", Coins.of(1), null, sheds = TORCHLIGHT),
    LAMP to Item("Lamp", Coins.of(50), null, sheds = LAMPLIGHT),
    HOODED_LANTERN to Item("Hooded Lantern", Coins.of(500), null, sheds = LANTERNLIGHT),
)

val TORCH_RULEBOOK: Rulebook = when (
    val result = Rulebook.of(
        listOf(SRD_FIGHTER, SRD_ROGUE), SRD_ARMOUR, SRD_WEAPONS, SRD_SHIELDS, SRD_MONSTERS + (Monster.Id(LIGHT_SHY) to LIGHT_SHY_GOBLIN),
        SrdItems.catalogue + LIGHTS,
    )
) {
    is Rulebook.Result.Built -> result.rulebook
    is Rulebook.Result.Refused -> error("Refused: ${result.findings}")
}

/** Rules that know the torch, the lamp and the goblin shy of light. */
val TORCH_RULES = DndSystem(TORCH_RULEBOOK)

/**
 * The rogue pregen, carrying [carried] besides its shortsword, shortbow, leather armour and thieves' tools, and a
 * Tinderbox unless [withATinderbox] is false.
 */
fun theRogueCarrying(vararg carried: ContentId, effects: List<ActiveEffect> = emptyList(), withATinderbox: Boolean = true): Actor =
    thePlayer(SRD_ROGUE, effects).let {
        val kindling = listOfNotNull(TINDERBOX.takeIf { withATinderbox })
        it.copy(inventory = Actor.Inventory(it.inventory.items + carried + kindling, it.inventory.stowed))
    }

/** The fighter pregen as a dragonborn who sees 60 feet into Darkness, with no shield, carrying a torch and a Tinderbox. */
fun theDragonbornWithATorch(): Actor = thePlayer(SRD_FIGHTER).copy(
    build = fighterPregen(1, SIGHTED_DRAGONBORN).built(),
    inventory = Actor.Inventory(listOf(srdItem("longsword"), srdItem("chain-mail"), TORCH, TINDERBOX), emptyList()),
)

/** The light [bearer] holds burning, shedding [glow]. */
fun burning(bearer: ActorId = ActorId.PLAYER, glow: Glow.Shining = TORCHLIGHT) =
    ActiveEffect(ActiveEffect.Source.of("light"), bearer, ActiveEffect.What.Changes(Modifier.Lit(glow, null, null)), ActiveEffect.Lasts.UntilEnded)

/**
 * A passage of 9 by 3 squares all of [mark] (x Darkness, d Dim Light, . Bright Light), fought in [underwater] or not,
 * against one [monster] starting on [monsterAt].
 */
fun aPassage(mark: Char, underwater: Boolean = false, monster: ContentId = GOBLIN_WARRIOR, monsterAt: Square = Square(8, 1)): DndEncounter {
    val rows = List(3) { "$mark".repeat(9) }
    val map = Battlemap.of(9, 3, marksOf(rows), listOf(Square(0, 1)), listOf(monsterAt)).built()
    val fielded = listOf(DndEncounter.Fielded(monster, 1))
    return when (val result = DndEncounter.of(Encounter.Id("passage"), fielded, map, null, underwater = underwater)) {
        is DndEncounter.Result.Built -> result.encounter
        is DndEncounter.Result.Refused -> error("Refused: ${result.findings}")
    }
}

/** The d20s rolled as [hero] starts a fight in [passage], on d20s showing [faces] in turn. */
fun initiativeRolledAsTheFightStarts(hero: Actor, passage: DndEncounter, vararg faces: Int): List<Dice.Roll> {
    val dice = ScriptedDice(faces.toList())
    TORCH_RULES.startEncounter(passage, NO_WAY_OUT, DndState(listOf(hero)), dice)
    return faces.take(faces.size - dice.left.size).map(::d20)
}

/** The lights lit as [hero] starts a fight in [passage]. */
fun lightsLitAsTheFightStarts(hero: Actor, passage: DndEncounter): List<DndEvent.EffectAdded> =
    TORCH_RULES.startEncounter(passage, NO_WAY_OUT, DndState(listOf(hero)), seeded("passage")).events
        .mapNotNull { ((it as? Occurrence.Own)?.event as? DndEvent.EffectAdded)?.takeIf { added -> added.effect.source == burning().source } }
