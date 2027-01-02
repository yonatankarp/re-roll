package com.yonatankarp.reroll.dnd.monster

import com.yonatankarp.reroll.dnd.ability.Ability
import com.yonatankarp.reroll.dnd.ability.abilityScores
import com.yonatankarp.reroll.dnd.action.Attack
import com.yonatankarp.reroll.dnd.action.Tactic
import com.yonatankarp.reroll.dnd.check.Dc
import com.yonatankarp.reroll.dnd.condition.Condition
import com.yonatankarp.reroll.dnd.creature.size.Size
import com.yonatankarp.reroll.dnd.creature.type.CreatureType
import com.yonatankarp.reroll.dnd.damage.Damage
import com.yonatankarp.reroll.dnd.damage.DamageResponse
import com.yonatankarp.reroll.dnd.damage.DamageType
import com.yonatankarp.reroll.dnd.dice.DiceExpression
import com.yonatankarp.reroll.dnd.feature.Pool
import com.yonatankarp.reroll.dnd.formula.Amount
import com.yonatankarp.reroll.dnd.formula.Formula

/** Damage as a stat block prints it: dice, a flat bonus, or both. */
fun printed(dice: String?, bonus: Int?, type: DamageType) = Damage(
    Amount(dice?.let { Amount.Rolled(DiceExpression.of(it), null) }, bonus?.let { Formula(it, emptyList(), null) }),
    type,
)

/** A printed action: its name and the attack it makes, reaching [range] feet with no long range. */
fun action(name: String, bonus: Int, range: Int, vararg damage: Damage) =
    Monster.Action(name, Attack(bonus, damage.toList(), Attack.Range(range, normal = null)))

/** Immunity to [types] of damage, and no other defence. */
private fun immuneTo(vararg types: DamageType) =
    DamageResponse(emptyList(), emptySet(), emptySet(), types.toSet(), emptySet())

// The stat blocks of the shipped srd52 and goblin-ambush YAML (CC-BY) that D8 plays, transcribed by hand: the numbers,
// the attacks with their reach or range, the Multiattack, Initiative, walking speed, damage immunities, the goblin
// warrior's 1d4 more with Advantage and its Nimble Escape's Disengage and Hide, the condition immunities, the ape's Rock
// that recharges, the creature type, the size (other passives, speeds and the rest arrive with the slices that read them; the
// xorn's Charge, a move straight toward an enemy it senses, is left out of the YAML until such a move plays).
// A printed text is kept from its actions on, where the Multiattack sentence is; a stat block without that sentence
// keeps none.
object SrdMonsters {
    val goblinWarrior = goblinWarriorPrinting(null)

    /** A goblin warrior with [text] printed, as one made up with senses. */
    fun goblinWarriorPrinting(text: String?) = Monster(
        15, 10, abilityScores(8, 15, 10, 10, 8, 8), 2, 1,
        listOf(
            action("Scimitar", 4, 5, printed("1d6", 2, DamageType.Slashing)),
            Monster.Action("Shortbow", Attack(4, listOf(printed("1d6", 2, DamageType.Piercing)), Attack.Range(320, normal = 80))),
        ),
        text,
        initiative = 2,
        speed = 30,
        size = Size.Small,
        damageResponse = DamageResponse.None,
        advantageDamage = DiceExpression.of("1d4"),
        bonusTactics = setOf(Tactic.Disengage, Tactic.Hide),
        creatureType = CreatureType.Fey,
    )
    val goblinChief = Monster(
        15, 15, abilityScores(10, 15, 10, 10, 8, 10), 2, 1,
        listOf(action("Scimitar", 4, 5, printed("1d6", 2, DamageType.Slashing))),
        null,
        initiative = 2,
        speed = 30,
        size = Size.Small,
        damageResponse = DamageResponse.None,
        advantageDamage = null,
        bonusTactics = emptySet(),
        creatureType = CreatureType.Fey,
    )
    val commoner = Monster(
        10, 4, abilityScores(10, 10, 10, 10, 10, 10), 2, 1,
        listOf(action("Club", 2, 5, printed("1d4", null, DamageType.Bludgeoning))),
        null,
        initiative = 0,
        speed = 30,
        size = Size.Medium,
        damageResponse = DamageResponse.None,
        advantageDamage = null,
        bonusTactics = emptySet(),
        creatureType = CreatureType.Humanoid,
    )
    val giantFly =
        Monster(11, 19, abilityScores(14, 13, 13, 2, 10, 3), 2, 1, emptyList(), null, initiative = 1, speed = 30, damageResponse = DamageResponse.None, advantageDamage = null, bonusTactics = emptySet(), creatureType = CreatureType.Beast, size = Size.Large)
    val apparatusOfTheCrab = Monster(
        20, 200, abilityScores(10, 10, 10, 10, 10, 10), 0, 2,
        listOf(action("Claw", 8, 5, printed("2d6", null, DamageType.Bludgeoning))),
        null,
        initiative = 0,
        speed = 30,
        size = Size.Large,
        damageResponse = immuneTo(DamageType.Poison, DamageType.Psychic),
        advantageDamage = null,
        bonusTactics = emptySet(),
        creatureType = CreatureType.Construct,
    )
    val avatarOfDeath = Monster(
        20, 1, abilityScores(16, 16, 16, 16, 16, 16), 2, 1,
        listOf(
            Monster.Action(
                "Reaping Scythe",
                Attack(
                    30, listOf(printed("1d8", 3, DamageType.Slashing), printed("1d8", null, DamageType.Necrotic)),
                    Attack.Range(5, normal = null), canCrit = false,
                ),
            ),
        ),
        null,
        initiative = 3,
        speed = 60,
        size = Size.Medium,
        damageResponse = immuneTo(DamageType.Necrotic, DamageType.Poison),
        advantageDamage = null,
        bonusTactics = emptySet(),
        creatureType = CreatureType.Undead,
        conditionImmunities = setOf(
            Condition.Charmed, Condition.Frightened, Condition.Paralyzed, Condition.Petrified, Condition.Poisoned,
        ),
    )
    val xorn = Monster(
        19, 84, abilityScores(17, 10, 22, 11, 10, 11), 3, 4,
        listOf(
            action("Bite", 6, 5, printed("4d6", 3, DamageType.Piercing)),
            action("Claw", 6, 5, printed("1d10", 3, DamageType.Slashing)),
        ),
        "Actions Multiattack. The xorn makes one Bite attack and three Claw attacks. Bite. Melee Attack Roll: +6, " +
            "reach 5 ft. Hit: 17 (4d6 + 3) Piercing damage. Claw. Melee Attack Roll: +6, reach 5 ft. Hit: 8 " +
            "(1d10 + 3) Slashing damage.\nBonus Actions Charge. The xorn moves up to its Speed or Burrow Speed " +
            "straight toward an enemy it can sense.",
        initiative = 0,
        speed = 20,
        size = Size.Medium,
        damageResponse = immuneTo(DamageType.Poison),
        advantageDamage = null,
        bonusTactics = emptySet(),
        creatureType = CreatureType.Elemental,
        conditionImmunities = setOf(Condition.Paralyzed, Condition.Petrified, Condition.Poisoned),
    )
    val roc = Monster(
        15, 248, abilityScores(28, 10, 20, 3, 10, 9), 4, 2,
        listOf(
            action("Beak", 13, 10, printed("3d12", 9, DamageType.Piercing)),
            action("Talons", 13, 5, printed("4d6", 9, DamageType.Slashing)).let {
                Monster.Action(it.name, it.attack, grapple = Monster.Action.Grapple(Dc.of(19), Size.Huge, setOf(Condition.Restrained)))
            },
        ),
        "Actions\nMultiattack. The roc makes two Beak attacks. It can replace one attack with a Talons attack.",
        initiative = 8,
        speed = 20,
        size = Size.Gargantuan,
        damageResponse = DamageResponse.None,
        advantageDamage = null,
        bonusTactics = emptySet(),
        creatureType = CreatureType.Monstrosity,
        saves = setOf(Ability.Dexterity, Ability.Wisdom),
        speeds = mapOf(Monster.Movement.Fly to 120),
    )
    val ape = Monster(
        12, 19, abilityScores(16, 14, 14, 6, 12, 7), 2, 2,
        listOf(
            action("Fist", 5, 5, printed("1d4", 3, DamageType.Bludgeoning)),
            Monster.Action(
                "Rock",
                Attack(5, listOf(printed("2d6", 3, DamageType.Bludgeoning)), Attack.Range(50, normal = 25)),
                Monster.Action.Uses.Recharge(Pool.of("recharge:rock"), 6),
            ),
        ),
        "Actions Multiattack. The ape makes two Fist attacks. Fist. Melee Attack Roll: +5, reach 5 ft. Hit: 5 (1d4 + 3) " +
            "Bludgeoning damage. Rock (Recharge 6). Ranged Attack Roll: +5, range 25/50 ft. Hit: 10 (2d6 + 3) " +
            "Bludgeoning damage.",
        initiative = 2,
        speed = 30,
        size = Size.Medium,
        damageResponse = DamageResponse.None,
        advantageDamage = null,
        bonusTactics = emptySet(),
        creatureType = CreatureType.Beast,
    )

    /** The zombie, immune to Poison damage and the Poisoned condition, with Undead Fortitude. */
    val zombie = Monster(
        8, 15, abilityScores(13, 6, 16, 3, 6, 5), 2, 1,
        listOf(action("Slam", 3, 5, printed("1d8", 1, DamageType.Bludgeoning))),
        null,
        initiative = -2,
        speed = 20,
        size = Size.Medium,
        damageResponse = immuneTo(DamageType.Poison),
        advantageDamage = null,
        bonusTactics = emptySet(),
        creatureType = CreatureType.Undead,
        saves = setOf(Ability.Wisdom),
        conditionImmunities = setOf(Condition.Poisoned),
        immuneToExhaustion = true,
        undeadFortitude = true,
    )

    /**
     * The oni, resisting Cold damage, with Regeneration of 10: its Claw alone of its actions, the rest left out, as no
     * test here needs them.
     */
    val oni = Monster(
        17, 119, abilityScores(19, 11, 16, 14, 12, 15), 3, 2,
        listOf(action("Claw", 7, 10, printed("1d12", 4, DamageType.Slashing), printed("2d8", null, DamageType.Necrotic))),
        null,
        initiative = 0,
        speed = 30,
        size = Size.Large,
        damageResponse = DamageResponse(emptyList(), setOf(DamageType.Cold), emptySet(), emptySet(), emptySet()),
        advantageDamage = null,
        bonusTactics = emptySet(),
        creatureType = CreatureType.Fiend,
        saves = setOf(Ability.Dexterity, Ability.Constitution, Ability.Wisdom, Ability.Charisma),
        regeneration = Monster.Regeneration(10, emptySet()),
    )

    /**
     * The troll, with Regeneration of 15 that Acid or Fire damage stops on its next turn: its Rend alone of its
     * actions, and its Loathsome Limbs and Charge left out, as no test here needs them.
     */
    val troll = Monster(
        15, 94, abilityScores(18, 13, 20, 7, 9, 7), 3, 3,
        listOf(action("Rend", 7, 10, printed("2d6", 4, DamageType.Slashing))),
        null,
        initiative = 1,
        speed = 30,
        size = Size.Large,
        damageResponse = DamageResponse(emptyList(), emptySet(), emptySet(), emptySet(), emptySet()),
        advantageDamage = null,
        bonusTactics = emptySet(),
        creatureType = CreatureType.Giant,
        saves = emptySet(),
        regeneration = Monster.Regeneration(15, setOf(DamageType.Acid, DamageType.Fire)),
    )
    val guardCaptain = Monster(
        18, 75, abilityScores(18, 14, 16, 12, 14, 13), 2, 2,
        listOf(
            action("Javelin", 6, 5, printed("3d6", 4, DamageType.Piercing)),
            Monster.Action("Javelin (ranged)", Attack(6, listOf(printed("3d6", 4, DamageType.Piercing)), Attack.Range(120, normal = 30))),
            action("Longsword", 6, 5, printed("2d10", 4, DamageType.Slashing)),
        ),
        "Actions Multiattack. The guard makes two attacks, using Javelin or Longsword in any combination. " +
            "Javelin. Melee or Ranged Attack Roll: +6, reach 5 ft. or range 30/120 ft. Hit: 14 (3d6 + 4) Piercing " +
            "damage. Longsword. Melee Attack Roll: +6, reach 5 ft. Hit: 15 (2d10 + 4) Slashing damage.",
        initiative = 4,
        speed = 30,
        size = Size.Medium,
        damageResponse = DamageResponse.None,
        advantageDamage = null,
        bonusTactics = emptySet(),
        creatureType = CreatureType.Humanoid,
    )
}
