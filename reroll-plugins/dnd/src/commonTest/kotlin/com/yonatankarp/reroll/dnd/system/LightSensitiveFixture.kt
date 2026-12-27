package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.ability.abilityScores
import com.yonatankarp.reroll.dnd.character.Species
import com.yonatankarp.reroll.dnd.character.built
import com.yonatankarp.reroll.dnd.character.fighterPregen
import com.yonatankarp.reroll.dnd.character.srdSpecies
import com.yonatankarp.reroll.dnd.creature.type.CreatureType
import com.yonatankarp.reroll.dnd.damage.DamageResponse
import com.yonatankarp.reroll.dnd.damage.DamageType
import com.yonatankarp.reroll.dnd.feature.Feature
import com.yonatankarp.reroll.dnd.feature.Passive
import com.yonatankarp.reroll.dnd.feature.featureId
import com.yonatankarp.reroll.dnd.grid.ground.LightSensitivity
import com.yonatankarp.reroll.dnd.grid.ground.LightSensitivity.Harmful
import com.yonatankarp.reroll.dnd.grid.ground.LightSensitivity.Roll
import com.yonatankarp.reroll.dnd.monster.Monster
import com.yonatankarp.reroll.dnd.monster.action
import com.yonatankarp.reroll.dnd.monster.printed
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.kernel.actor.ActorId

// Goblin warriors made up sensitive to light (Scimitar +4, Dexterity +2, Wisdom -1, Initiative +2): one hampered on
// attack rolls and ability checks in sunlight, as the SRD's Sunlight Sensitivity prints, one on its saving throws too,
// one hampered on attack rolls in any Bright Light, and one that also burns in sunlight.

/** Hampered on attack rolls and ability checks while in sunlight. */
val SUN_SHY = LightSensitivity(Harmful.Sunlight, setOf(Roll.Attacks, Roll.Checks))

/** A goblin warrior hampered as [sensitivity] says. */
fun aGoblinWarriorHamperedBy(sensitivity: LightSensitivity) = Monster(
    15, 10, abilityScores(8, 15, 10, 10, 8, 8), 2, 1,
    listOf(
        action("Scimitar", 4, 5, printed("1d6", 2, DamageType.Slashing)),
        action("Shortbow", 4, 80, printed("1d6", 2, DamageType.Piercing)),
    ),
    null,
    initiative = 2,
    speed = 30,
    damageResponse = DamageResponse.None,
    advantageDamage = null,
    bonusTactics = emptySet(),
    creatureType = CreatureType.Fey,
    lightSensitivity = sensitivity,
)

private val LIGHT_SHY_GOBLINS = mapOf(
    "sun-shy" to SUN_SHY,
    "sun-shy-saving" to LightSensitivity(Harmful.Sunlight, setOf(Roll.Attacks, Roll.Saves, Roll.Checks)),
    "bright-shy" to LightSensitivity(Harmful.Bright, setOf(Roll.Attacks)),
    "sun-burnt" to LightSensitivity(Harmful.Sunlight, setOf(Roll.Attacks, Roll.Checks), burns = true),
).map { (name, sensitivity) -> Monster.Id(testMonster(name)) to aGoblinWarriorHamperedBy(sensitivity) }.toMap()

/** The rules' book with the SRD's pregens, monsters and gear, and the goblins made up sensitive to light. */
val LIGHT_RULEBOOK: Rulebook = when (
    val result = Rulebook.of(
        listOf(SRD_FIGHTER), SRD_ARMOUR, SRD_WEAPONS, SRD_SHIELDS, SRD_MONSTERS + LIGHT_SHY_GOBLINS, items = emptyMap(),
    )
) {
    is Rulebook.Result.Built -> result.rulebook
    is Rulebook.Result.Refused -> error("Refused: ${result.findings}")
}

val LIGHT_RULES = DndSystem(LIGHT_RULEBOOK)

/** The goblin made up as [name] (sun-shy, sun-shy-saving, bright-shy or sun-burnt). */
fun aLightShyGoblin(name: String, id: ActorId = GOBLIN): Actor = aGoblin(id, statBlock = testMonster(name))

/** A species whose one trait hampers attack rolls and ability checks in sunlight. */
private val SUN_SHY_FOLK = Species(
    srdSpecies("sun-shy-folk"),
    30,
    listOf(Feature(featureId("sun-shy"), "Sunlight Sensitivity", listOf(Passive.LightSensitive(SUN_SHY)), null, emptyList())),
)

/** The fighter as one of the sun-shy folk. */
fun theSunShyFighter(): Actor = thePlayer(SRD_FIGHTER).copy(build = fighterPregen(1, SUN_SHY_FOLK).built())
