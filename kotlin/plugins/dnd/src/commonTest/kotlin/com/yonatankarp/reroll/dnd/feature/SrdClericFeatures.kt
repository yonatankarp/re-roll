package com.yonatankarp.reroll.dnd.feature

import com.yonatankarp.reroll.dnd.ability.Ability
import com.yonatankarp.reroll.dnd.ability.Skill
import com.yonatankarp.reroll.dnd.equipment.Armor
import com.yonatankarp.reroll.dnd.dice.DiceExpression
import com.yonatankarp.reroll.dnd.formula.Amount
import com.yonatankarp.reroll.dnd.formula.Formula
import com.yonatankarp.reroll.dnd.formula.ScalingKey
import com.yonatankarp.reroll.dnd.rest.Rest
import com.yonatankarp.reroll.dnd.spellcasting.BLESS
import com.yonatankarp.reroll.dnd.spellcasting.CURE_WOUNDS

// The Cleric's features of plugins/rules/srd52 (features/core.yaml) through level 3, and the Life Domain's, as far as
// the rules read them.

/** The Wisdom modifier, at least 1, as Thaumaturge adds it. */
private val WISDOM_AT_LEAST_ONE = Formula(0, listOf(Formula.Term.AbilityMod(Ability.Wisdom)), 1)

/** Protector: training with Martial weapons and Heavy armour. */
val PROTECTOR = Feature.Variant(listOf(Passive.MartialTraining, Passive.ArmorTraining(setOf(Armor.Type.Heavy))))

/** Thaumaturge: the Wisdom modifier, at least 1, added to Arcana and Religion checks. */
val THAUMATURGE = Feature.Variant(
    listOf(Passive.CheckBonus(Skill.Arcana, WISDOM_AT_LEAST_ONE), Passive.CheckBonus(Skill.Religion, WISDOM_AT_LEAST_ONE)),
)

/** Divine Order: Protector or Thaumaturge, Protector when no answer picks one. */
val DIVINE_ORDER = Feature(featureId("divine-order"), "Divine Order", emptyList(), null, null, listOf(PROTECTOR, THAUMATURGE))

/** Channel Divinity's uses, counted in their own pool. */
private val CHANNEL_DIVINITY_USES = Pool.of("cleric-channel-divinity")

/**
 * Channel Divinity: as many uses as the channelDivinity scaling number, one back on a Short Rest and all on a Long Rest;
 * its Divine Spark, as an action, heals a creature of the cleric's side within 30 feet by 1d8 for each of the
 * divineSpark scaling number plus the Wisdom modifier. Its Radiant and Necrotic sparks and Turn Undead play nothing yet.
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
    Feature.Activation(
        Feature.Activation.Cost.Action,
        CHANNEL_DIVINITY_USES,
        Feature.Activation.Effect.Heal(
            Amount(
                Amount.Rolled(DiceExpression.of("1d8"), ScalingKey.of("divineSpark")),
                Formula(0, listOf(Formula.Term.AbilityMod(Ability.Wisdom)), null),
            ),
        ),
        "Divine Spark",
        Feature.Activation.Reach.Ally(30),
    ),
)

/** Disciple of Life: a healing spell cast with a slot heals 2 more and the slot's level. */
val DISCIPLE_OF_LIFE =
    Feature(featureId("disciple-of-life"), "Disciple of Life", listOf(Passive.SlotHealing(Formula(2, emptyList(), null))), null, null)

/** Life Domain Spells: Bless and Cure Wounds always prepared from level 3 (its Aid and Lesser Restoration don't play). */
val LIFE_DOMAIN_SPELLS = Feature(
    featureId("life-domain-spells"), "Life Domain Spells", listOf(Passive.PreparedSpells(listOf(BLESS, CURE_WOUNDS))), null, null,
)
