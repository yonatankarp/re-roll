package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.ability.Skill.Arcana
import com.yonatankarp.reroll.dnd.character.SAGE
import com.yonatankarp.reroll.dnd.character.WIZARD
import com.yonatankarp.reroll.dnd.character.buildOf
import com.yonatankarp.reroll.dnd.character.built
import com.yonatankarp.reroll.dnd.character.expertise
import com.yonatankarp.reroll.dnd.character.level
import com.yonatankarp.reroll.dnd.character.spells
import com.yonatankarp.reroll.dnd.character.wizardFirstLevelKnowing
import com.yonatankarp.reroll.dnd.character.wizardIncrease
import com.yonatankarp.reroll.dnd.character.wizardScores
import com.yonatankarp.reroll.dnd.grid.GridSize
import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.dnd.grid.terrainOf
import com.yonatankarp.reroll.dnd.grid.ground.Glow
import com.yonatankarp.reroll.dnd.grid.ground.Light
import com.yonatankarp.reroll.dnd.grid.ground.Terrain
import com.yonatankarp.reroll.dnd.grid.ground.Walls
import com.yonatankarp.reroll.dnd.sight.lightAt
import com.yonatankarp.reroll.dnd.spellcasting.DARKNESS
import com.yonatankarp.reroll.dnd.spellcasting.FIRE_BOLT
import com.yonatankarp.reroll.dnd.spellcasting.LIGHT
import com.yonatankarp.reroll.dnd.spellcasting.Spell
import com.yonatankarp.reroll.dnd.state.ActiveEffect
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.dnd.state.Modifier
import com.yonatankarp.reroll.kernel.actor.ActorId

// The wizard pregen at level 3 knowing the Light cantrip and Darkness, learnt at its third level, fighting on ground of 30
// by 30 squares.

/** Where the Light spell's source reads in effects. */
val LIGHTING = ActiveEffect.Source.ofSpell(LIGHT.id)

/** Where the Darkness spell's source reads in effects. */
val DARKENING = ActiveEffect.Source.ofSpell(DARKNESS.id)

/** The far corner of [UNLIT_GROUND], out of every light and darkness cast round its middle. */
val FAR_OFF = Square(29, 29)

/** Ground of 30 by 30 squares in Darkness, with no light of its own. */
val UNLIT_GROUND = Terrain(
    GridSize(30, 30), Walls(emptySet(), emptySet()), emptySet(), emptySet(), emptySet(),
    dark = (0..29).flatMap { y -> (0..29).map { x -> Square(x, y) } }.toSet(),
)

/** The wizard pregen at level 3, knowing Light and Fire Bolt and, from its third level, Darkness. */
fun theShadowWizard(): Actor = thePlayer(SRD_WIZARD).copy(
    build = buildOf(
        wizardScores, SAGE, wizardIncrease,
        listOf(
            wizardFirstLevelKnowing(cantrips = listOf(LIGHT, FIRE_BOLT)),
            level(WIZARD, expertise(Arcana)),
            level(WIZARD, spells(DARKNESS)),
        ),
    ).built(),
)

/** What [caster]'s spell from [source] of [level] leaves on it for [glow], shed from [at] or from where it stands, until the fight ends. */
fun litBy(
    caster: ActorId,
    glow: Glow = Glow.Shining(20, 20),
    at: Square? = null,
    level: Int = 0,
    source: ActiveEffect.Source = LIGHTING,
    lasts: ActiveEffect.Lasts = ActiveEffect.Lasts.UntilEnded,
) = ActiveEffect(source, caster, ActiveEffect.What.Changes(Modifier.Lit(glow, at, Spell.Level.of(level))), lasts)

/** What the player's Darkness cast on [at] leaves on it while it keeps Concentration, until round 101 at most. */
fun darkenedFrom(at: Square) = ActiveEffect(
    DARKENING, ActorId.PLAYER, ActiveEffect.What.Changes(Modifier.Lit(Glow.Darkness(15), at, Spell.Level.of(2))),
    ActiveEffect.Lasts.WhileConcentrating, ActiveEffect.RunsOut(ActorId.PLAYER, 101),
)

/** The player casting [spell] at itself, with no higher slot. */
fun castingOnItself(spell: Spell) = DndFrame.CastAt(ActorId.PLAYER, spell.id, null, listOf(ActorId.PLAYER))

/** The light on each of [squares] in this fight. */
fun DndState.lightOn(vararg squares: Square): List<Light> = squares.map(::lightAt)

/** A wall down column [x] of 30 by 30 squares in Darkness. */
fun unlitGroundWalledAt(x: Int): Terrain = terrainOf(List(30) { ".".repeat(x) + "#" + ".".repeat(29 - x) }).let {
    Terrain(it.grid, it.walls, emptySet(), emptySet(), emptySet(), dark = UNLIT_GROUND.dark)
}
