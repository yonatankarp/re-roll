package com.yonatankarp.reroll.dnd.yaml

import com.yonatankarp.reroll.dnd.feature.Feature
import com.yonatankarp.reroll.dnd.feature.Passive
import com.yonatankarp.reroll.dnd.formula.Amount
import com.yonatankarp.reroll.kernel.content.ContentId

/**
 * What a feature does, as far as a creature can tell: its name, what each passive gives, its uses, each activation's
 * cost, pool, label, reach and effect, and its variants by id and name, every number worked out for ACreature and every amount as its
 * doubled average, so a feature read from a file is compared with one the rules are tested with.
 */
data class FeatureSeen(
    val name: String,
    val passives: List<Any>,
    val uses: Any?,
    val activations: List<ActivationSeen>,
    val variants: List<Triple<String, String, List<Any>>>,
)

/** What [feature] does, as [FeatureSeen] sees it. */
fun seen(feature: Feature): FeatureSeen = FeatureSeen(
    feature.name,
    feature.passives.map(::seen),
    feature.uses?.let(::seen),
    feature.activations.map(::seen),
    feature.variants.map { Triple(it.id, it.name, it.passives.map(::seen)) },
)

/** What [entry] does, as [FeatureSeen] sees it. */
fun seen(entry: FeatureEntry): FeatureSeen = FeatureSeen(
    entry.name,
    entry.passives.map(::seen),
    entry.uses?.let(::seen),
    entry.activations.map(::seen),
    entry.variants.values.map { Triple(it.id, it.name, it.passives.map(::seen)) },
)

/** What [passive] gives, its numbers worked out for ACreature. */
fun seen(passive: Passive): Any = when (passive) {
    is Passive.SneakAttack -> "sneak attack" to Amount(passive.dice, null).doubledAverage(ACreature)
    is Passive.BonusTactics -> passive.tactics
    is Passive.SlotRecovery -> passive.pool to passive.budget.evaluate(ACreature)
    is Passive.UnburdenedSpeed -> "unburdened speed" to (passive.bonus.evaluate(ACreature) to passive.lostIn)
    is Passive.BloodiedHealing -> "bloodied healing" to passive.hp.evaluate(ACreature)
    is Passive.SaveProficiency -> "save proficiency" to passive.abilities
    is Passive.CheckBonus -> passive.skill to passive.bonus.evaluate(ACreature)
    is Passive.SlotHealing -> "slot healing" to passive.bonus.evaluate(ACreature)
    is Passive.PreparedSpells -> passive.spells.map { it.id.toString() }
    is Passive.FreeCasts -> "free casts" to (passive.pool to passive.spells.map { it.toString() }.toSet())
    is Passive.ArmorTraining -> passive.types
    is Passive.ToolProficiency -> passive.tools.map(ContentId::toString)
    is Passive.CantripRider -> "cantrip rider of ${passive.list}" to (passive.damage?.evaluate(ACreature) to passive.range?.evaluate(ACreature))
    is Passive.SaveAdvantage -> "save advantage" to (passive.abilities to passive.unlessIncapacitated)
    is Passive.HitRider -> "hit rider" to listOf(passive.spends, passive.does, passive.largest, passive.feet)
    is Passive.CutsAHit -> "cuts a hit" to listOf(passive.amount.diceFor(ACreature), passive.amount.bonusFor(ACreature), passive.against)
    is Passive.ReplacesACut -> "replaces the cut of ${passive.of}" to seen(passive.cut)
    is Passive.SaveAura -> "save aura" to listOf(passive.bonus.evaluate(ACreature), passive.feet, passive.wider?.let { listOf(it.characterClass, it.level, it.feet) })
    is Passive.ArmorClassInArmor, is Passive.UnarmoredDefense, Passive.ProficiencyToInitiative, Passive.SavageAttacker, is Passive.InspirationAfterRest,
    is Passive.CriticalRange, Passive.TwoWeaponFighting, is Passive.Darkvision, is Passive.Resistance, is Passive.SpeedBonus,
    Passive.HitPointPerLevel, Passive.InitiativeAdvantage, Passive.InitiativeSwap, is Passive.AdvantageOnChecks, is Passive.RescuedCheck,
    Passive.JumpsByDexterity, Passive.ClimbSpeed, Passive.SwimSpeed, Passive.WaterBreathing, Passive.PotentCantrip, Passive.MartialTraining, is Passive.LightSensitive,
    is Passive.RollAgain, is Passive.Lucky, is Passive.StrikeBack, Passive.Evasion,
    is Passive.WoundedFoeDamage, is Passive.MarkDice, Passive.ShortRestEasesExhaustion,
    Passive.StudiedAttacks, Passive.TurnInspiration, Passive.DeathSaveAdvantage, is Passive.DeathSaveTwenty, is Passive.MartialArts, is Passive.MagicalAttacks, is Passive.MovesThrough,
    Passive.HalvesAHit, Passive.AnyScroll, is Passive.AttunementSlots,
    -> passive
}

private fun seen(uses: Feature.Uses): Any = Triple(uses.pool, uses.most(ACreature), uses.recharges)

/** What an activation costs, spends, is labelled, reaches and does, and whether its action is the Magic action. */
data class ActivationSeen(val cost: Any, val spends: Any?, val label: String?, val reaches: Any, val effect: Any, val magic: Boolean)

private fun seen(activation: Feature.Activation): ActivationSeen = ActivationSeen(
    activation.cost, seen(activation.spends), activation.label, activation.reaches, seen(activation.effect), activation.magic,
)

// What an activation spends: nothing, the pool it spends one use of, or each pool and count where it spends more.
private fun seen(spends: List<Feature.Activation.Spend>): Any? =
    spends.singleOrNull()?.takeIf { it.count == 1 }?.pool ?: spends.ifEmpty { null }

private fun seen(effect: Feature.Activation.Effect): Any = when (effect) {
    is Feature.Activation.Effect.Heal -> "heal" to effect.amount.doubledAverage(ACreature)
    is Feature.Activation.Effect.TempHp -> "temporary hit points" to effect.amount.doubledAverage(ACreature)
    is Feature.Activation.Effect.SharedHeal -> "shared heal" to effect.amount.doubledAverage(ACreature)
    is Feature.Activation.Effect.SaveDamage ->
        listOf(effect.ability, effect.damage.amount.doubledAverage(ACreature), effect.damage.type)
    Feature.Activation.Effect.ExtraAction, Feature.Activation.Effect.SteadyAim, Feature.Activation.Effect.UnarmedStrike,
    is Feature.Activation.Effect.PoolHeal, is Feature.Activation.Effect.Regain,
    -> effect
    is Feature.Activation.Effect.EndConditions -> "end" to effect.conditions
    is Feature.Activation.Effect.Tactics -> "tactics" to effect.tactics
    is Feature.Activation.Effect.Lasting ->
        listOf(effect.minutes, effect.endsConcentration, effect.extended, effect.changes.map(::seen))
}

private fun seen(change: Feature.Activation.Effect.Lasting.Change): Any = when (change) {
    is Feature.Activation.Effect.Lasting.Change.DamageBonus -> "damage bonus" to (change.ability to change.bonus.evaluate(ACreature))
    is Feature.Activation.Effect.Lasting.Change.SpellSaveDcBonus -> "spell save dc bonus" to change.bonus.evaluate(ACreature)
    is Feature.Activation.Effect.Lasting.Change.Resistance, is Feature.Activation.Effect.Lasting.Change.AdvantageOnChecks,
    is Feature.Activation.Effect.Lasting.Change.AdvantageOnSaves, Feature.Activation.Effect.Lasting.Change.NoSpells,
    Feature.Activation.Effect.Lasting.Change.AdvantageOnSpellAttacks, is Feature.Activation.Effect.Lasting.Change.UntilNextTurn,
    -> change
}
