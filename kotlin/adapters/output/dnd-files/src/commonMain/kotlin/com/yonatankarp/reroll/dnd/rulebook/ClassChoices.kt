package com.yonatankarp.reroll.dnd.rulebook

import com.yonatankarp.reroll.dnd.ability.Skill
import com.yonatankarp.reroll.dnd.character.CharacterClass
import com.yonatankarp.reroll.dnd.formula.ScalingKey
import com.yonatankarp.reroll.dnd.progression.Level
import com.yonatankarp.reroll.dnd.yaml.ClassEntry
import com.yonatankarp.reroll.dnd.yaml.FeatEntry

private val WEAPON_MASTERY = ScalingKey.of("weaponMastery")
private val CANTRIPS = ScalingKey.of("cantrips")
private val PREPARED_SPELLS = ScalingKey.of("preparedSpells")

/**
 * What reaching [level] of the class [entry] asks: the choices its file states, then what the level's grants and table
 * ask besides, each unless the level states a choice of the same id, in this order: any two skills at the first level,
 * its subclass, a Fighting Style feat, the weapons it masters more of, the cantrips and the spells it learns more of,
 * the spells only once it has a slot, and which variant of each feature granted there that has some and follows no
 * other's pick.
 */
internal fun choicesOf(entry: ClassEntry, level: ClassEntry.AtLevel, shelf: Shelf, feats: Feats): List<CharacterClass.Choice> {
    val before = entry.levels.find { it.level.value == level.level.value - 1 }?.scaling.orEmpty()
    fun gained(key: ScalingKey) = maxOf(0, (level.scaling[key] ?: 0) - (before[key] ?: 0))
    val inferred = buildList<Pair<String, CharacterClass.Choice>> {
        if (level.level == Level.of(1)) add("skills" to CharacterClass.Choice.Skills(2, Skill.entries))
        for (grant in level.grants) {
            val styled = shelf.features[grant]?.variants.orEmpty().isNotEmpty()
            when {
                grant.name.endsWith("subclass") -> add("subclass" to CharacterClass.Choice.Subclass)
                grant.name.endsWith("fighting-style") && !styled ->
                    add("fighting-style" to CharacterClass.Choice.FightingStyle(feats.ofCategory(FeatEntry.Category.FightingStyle)))
            }
        }
        if (gained(WEAPON_MASTERY) > 0) add("weapon-mastery" to CharacterClass.Choice.WeaponMastery(gained(WEAPON_MASTERY)))
        if (gained(CANTRIPS) > 0) add("cantrips" to CharacterClass.Choice.Cantrips(gained(CANTRIPS)))
        if (gained(PREPARED_SPELLS) > 0 && level.slots.levelsLeft { 0 }.isNotEmpty()) {
            add("spells" to CharacterClass.Choice.Spells(gained(PREPARED_SPELLS)))
        }
        for (grant in level.grants) {
            val feature = shelf.features[grant] ?: continue
            if (feature.variants.isNotEmpty() && !feature.follows) {
                shelf.feature(grant, entry.id)?.let { add("variant:$grant" to CharacterClass.Choice.Variant(it)) }
            }
        }
    }
    return level.choices + inferred.filter { (id, _) -> id !in level.stated }.map { (_, choice) -> choice }
}
