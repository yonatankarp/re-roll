package com.yonatankarp.reroll.dnd.feature

import com.yonatankarp.reroll.dnd.ability.Ability
import com.yonatankarp.reroll.dnd.ability.Skill
import com.yonatankarp.reroll.dnd.damage.Damage
import com.yonatankarp.reroll.dnd.damage.DamageType
import com.yonatankarp.reroll.dnd.dice.DiceExpression
import com.yonatankarp.reroll.dnd.equipment.Armor
import com.yonatankarp.reroll.dnd.formula.Amount
import com.yonatankarp.reroll.dnd.formula.Formula
import com.yonatankarp.reroll.dnd.formula.ScalingKey
import com.yonatankarp.reroll.dnd.formula.SrdFormulas
import com.yonatankarp.reroll.dnd.rest.Rest
import com.yonatankarp.reroll.dnd.spellcasting.AID
import com.yonatankarp.reroll.dnd.spellcasting.BLESS
import com.yonatankarp.reroll.dnd.spellcasting.CURE_WOUNDS
import com.yonatankarp.reroll.dnd.spellcasting.LESSER_RESTORATION

// The Cleric's features of plugins/rules/srd52 (features/core.yaml) through level 3, and the Life Domain's, as far as
// the rules read them.

/** The Wisdom modifier, at least 1, as Thaumaturge adds it. */
private val WISDOM_AT_LEAST_ONE = Formula(0, listOf(Formula.Term.AbilityMod(Ability.Wisdom)), 1)

/** Protector: training with Martial weapons and Heavy armour. */
val PROTECTOR = Feature.Variant("protector", "Protector", listOf(Passive.MartialTraining, Passive.ArmorTraining(setOf(Armor.Type.Heavy))))

/** Thaumaturge: the Wisdom modifier, at least 1, added to Arcana and Religion checks. */
val THAUMATURGE = Feature.Variant(
    "thaumaturge",
    "Thaumaturge",
    listOf(Passive.CheckBonus(Skill.Arcana, WISDOM_AT_LEAST_ONE), Passive.CheckBonus(Skill.Religion, WISDOM_AT_LEAST_ONE)),
)

/** Divine Order: Protector or Thaumaturge, Protector when no answer picks one. */
val DIVINE_ORDER = Feature(featureId("divine-order"), "Divine Order", emptyList(), null, emptyList(), listOf(PROTECTOR, THAUMATURGE))

/** Channel Divinity's uses, counted in their own pool. */
private val CHANNEL_DIVINITY_USES = Pool.of("cleric-channel-divinity")

/** 1d8 for each of the divineSpark scaling number, plus the Wisdom modifier: what each of Divine Spark's ways deals or heals. */
private val DIVINE_SPARK = Amount(
    Amount.Rolled(DiceExpression.of("1d8"), ScalingKey.of("divineSpark")),
    Formula(0, listOf(Formula.Term.AbilityMod(Ability.Wisdom)), null),
)

/**
 * One of Divine Spark's ways, as the Magic action spending a use of Channel Divinity: [effect], known by [label], on whom
 * [reaches].
 */
private fun divineSpark(effect: Feature.Activation.Effect, label: String, reaches: Feature.Activation.Reach) =
    Feature.Activation(Feature.Activation.Cost.Action, CHANNEL_DIVINITY_USES, effect, label, reaches, magic = true)

/** A spark at a foe within 30 feet it sees: a Constitution save against the cleric's spell save DC, for half on a success. */
private fun sparkAtAFoe(type: DamageType, label: String) = divineSpark(
    Feature.Activation.Effect.SaveDamage(Ability.Constitution, Damage(DIVINE_SPARK, type)),
    label,
    Feature.Activation.Reach.Foe(30, seen = true),
)

/**
 * Channel Divinity: as many uses as the channelDivinity scaling number, one back on a Short Rest and all on a Long Rest.
 * Its Divine Spark, as the Magic action, heals another creature of the cleric's side it sees within 30 feet by 1d8 for
 * each of the divineSpark scaling number plus the Wisdom modifier, or deals that much Radiant or Necrotic damage to a foe
 * it sees within 30 feet, halved on a successful Constitution save. Turn Undead plays nothing yet.
 */
val CHANNEL_DIVINITY = Feature(
    featureId("channel-divinity"),
    "Channel Divinity",
    emptyList(),
    Feature.Uses(
        CHANNEL_DIVINITY_USES,
        Formula(0, listOf(Formula.Term.Scaling(ScalingKey.of("channelDivinity"))), null),
        mapOf(Rest.Short to Feature.Uses.Recharge.One, Rest.Long to Feature.Uses.Recharge.All),
    ),
    listOf(
        divineSpark(Feature.Activation.Effect.Heal(DIVINE_SPARK), "Divine Spark", Feature.Activation.Reach.Ally(30, notSelf = true, seen = true)),
        sparkAtAFoe(DamageType.Radiant, "Divine Spark, Radiant"),
        sparkAtAFoe(DamageType.Necrotic, "Divine Spark, Necrotic"),
    ),
)

/** Disciple of Life: a healing spell cast with a slot heals 2 more and the slot's level. */
val DISCIPLE_OF_LIFE =
    Feature(featureId("disciple-of-life"), "Disciple of Life", listOf(Passive.SlotHealing(Formula(2, emptyList(), null))), null, emptyList())

/** Life Domain Spells: Aid, Bless, Cure Wounds and Lesser Restoration always prepared from level 3. */
val LIFE_DOMAIN_SPELLS = Feature(
    featureId("life-domain-spells"),
    "Life Domain Spells",
    listOf(Passive.PreparedSpells(listOf(AID, BLESS, CURE_WOUNDS, LESSER_RESTORATION))),
    null,
    emptyList(),
)

/**
 * Preserve Life: as the Magic action spending a use of Channel Divinity, five times the Cleric level shared out among up to 20
 * Bloodied creatures of the cleric's side within 30 feet, each healed up to half its Hit Point maximum.
 */
val PRESERVE_LIFE = Feature(
    featureId("preserve-life"),
    "Preserve Life",
    emptyList(),
    null,
    listOf(
        Feature.Activation(
            Feature.Activation.Cost.Action,
            CHANNEL_DIVINITY_USES,
            Feature.Activation.Effect.SharedHeal(SrdFormulas.preserveLife),
            null,
            Feature.Activation.Reach.BloodiedAllies(30, 20),
            magic = true,
        ),
    ),
)
