package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.ability.Ability
import com.yonatankarp.reroll.dnd.ability.abilityScores
import com.yonatankarp.reroll.dnd.character.CharacterBuild
import com.yonatankarp.reroll.dnd.character.DWARF
import com.yonatankarp.reroll.dnd.character.Species
import com.yonatankarp.reroll.dnd.character.buildOf
import com.yonatankarp.reroll.dnd.character.built
import com.yonatankarp.reroll.dnd.character.characterClass
import com.yonatankarp.reroll.dnd.character.levels
import com.yonatankarp.reroll.dnd.condition.Condition
import com.yonatankarp.reroll.dnd.creature.form.Kept
import com.yonatankarp.reroll.dnd.damage.DamageResponse
import com.yonatankarp.reroll.dnd.damage.DamageType
import com.yonatankarp.reroll.dnd.feature.Feature
import com.yonatankarp.reroll.dnd.feature.Passive
import com.yonatankarp.reroll.dnd.feature.featureId
import com.yonatankarp.reroll.dnd.monster.Monster
import com.yonatankarp.reroll.dnd.monster.SrdMonsters
import com.yonatankarp.reroll.dnd.progression.Level
import com.yonatankarp.reroll.dnd.state.ActiveEffect
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.Modifier
import com.yonatankarp.reroll.kernel.actor.ActorId

// A druid's numbers in a form (#238 SH3): a dwarf druid of level 5 (Strength 8, Dexterity 12, Constitution 14,
// Intelligence 10, Wisdom 16, Charisma 10; proficiency bonus 3; proficient in Intelligence and Wisdom saves, and in
// Athletics and Intimidation as a soldier), whose class feature resists Fire and sees 30 feet in the dark, in the
// fighter's chain mail with its shield, given a form directly. The SRD's wolf: Armor Class 12, Strength 14, Dexterity
// 15, Constitution 12, Intelligence 3, Wisdom 12, Charisma 6, proficiency bonus 2, Speed 40 feet, a Bite of +4, its
// senses not printed here. The swarm of rats: Dexterity 11. A goblin warrior made up to resist Cold and swim 30 feet.

val WOLF_FORM = Monster.Id(SRD_WOLF)
val SWARM_FORM = Monster.Id(A_SWARM)
val DEXTERITY_SAVING_FORM = Monster.Id(testMonster("dexterity-saving"))
val POISON_PROOF_FORM = Monster.Id(immuneTo(Condition.Poisoned))
val DARK_SEEING_FORM = Monster.Id(testMonster("darkvision"))
val FROST_SWIMMING_FORM = Monster.Id(testMonster("frost-swimmer"))

private val A_FROST_SWIMMING_GOBLIN = SrdMonsters.goblinWarrior.let { goblin ->
    Monster(
        15, 10, abilityScores(8, 15, 10, 10, 8, 8), 2, 1, goblin.actions, null,
        initiative = 2, speed = 30, damageResponse = DamageResponse.None.resisting(setOf(DamageType.Cold)), advantageDamage = null,
        bonusTactics = emptySet(), creatureType = goblin.creatureType, speeds = mapOf(Monster.Movement.Swim to 30),
    )
}

/**
 * The forms the druid takes: the wolf, the swarm of rats, a goblin proficient in Dexterity saves, one immune to
 * Poisoned, one printing Darkvision 60 ft. and the frost-swimming goblin; and the Ring of Protection (+1 to Armor
 * Class and saves).
 */
val FORMS_RULEBOOK: Rulebook =
    when (
        val result = Rulebook.of(
            listOf(SRD_FIGHTER), SRD_ARMOUR, SRD_WEAPONS, SRD_SHIELDS,
            SRD_MONSTERS + SENSING_GOBLINS + listOf(WOLF_FORM, SWARM_FORM, DEXTERITY_SAVING_FORM, POISON_PROOF_FORM)
                .associateWith { requireNotNull(ARENA_RULEBOOK.monster(it)) } + (FROST_SWIMMING_FORM to A_FROST_SWIMMING_GOBLIN),
            items = SrdItems.catalogue.filterKeys { it == SrdItems.ringOfProtection },
        )
    ) {
        is Rulebook.Result.Built -> result.rulebook
        is Rulebook.Result.Refused -> error("Refused: ${result.findings}")
    }

/** The druid's class feature, resisting Fire and seeing [darkvision] feet in the dark. */
fun hideOfEmbers(darkvision: Int = 30) = Feature(
    featureId("test-hide-of-embers"), "Hide of Embers", listOf(Passive.Resistance(DamageType.Fire), Passive.Darkvision(darkvision)), null, emptyList(),
)

/** The druid of level 5 of [species], a dwarf unless told, its class feature seeing [darkvision] feet in the dark, and its class's [others] too. */
fun aDruid(darkvision: Int = 30, others: List<Feature> = emptyList(), species: Species = DWARF): CharacterBuild = buildOf(
    base = abilityScores(8, 12, 14, 10, 16, 10),
    levels = levels(
        characterClass(
            "srd52:class/druid", savingThrows = setOf(Ability.Intelligence, Ability.Wisdom),
            grants = mapOf(Level.of(1) to listOf(hideOfEmbers(darkvision)) + others),
        ),
        5,
    ),
    species = species,
).built()

/** The druid, its class feature seeing 30 feet in the dark. */
val THE_DRUID = aDruid()

/** What Wild Shape keeps: the druid's mind, its features and its proficiencies. */
val WILD_SHAPED = setOf(Kept.Mind, Kept.Features, Kept.Proficiencies)

/** [this] creature, its other effects kept, in the SRD wolf's form, keeping [keeps]. */
fun Actor.inAWolfsForm(keeps: Set<Kept>): Actor = copy(
    effects = effects + ActiveEffect(
        ActiveEffect.Source.of("test:effect"), id, ActiveEffect.What.Changes(Modifier.Form(WOLF_FORM, keeps)), ActiveEffect.Lasts.UntilEnded,
    ),
)

/** [build] (the druid) at [hp] in the fighter's gear, in [form], keeping [keeps]. */
fun theDruidIn(form: Monster.Id, keeps: Set<Kept> = WILD_SHAPED, hp: Int = THE_DRUID.maxHp, build: CharacterBuild = THE_DRUID): Actor {
    val effect = ActiveEffect(
        ActiveEffect.Source.of("test:effect"), ActorId.PLAYER, ActiveEffect.What.Changes(Modifier.Form(form, keeps)),
        ActiveEffect.Lasts.UntilEnded,
    )
    return thePlayer(SRD_FIGHTER).copy(build = build, hp = hp, effects = listOf(effect))
}
