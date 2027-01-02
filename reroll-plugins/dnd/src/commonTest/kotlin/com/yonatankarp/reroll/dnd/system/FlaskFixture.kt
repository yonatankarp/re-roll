package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.ability.Ability
import com.yonatankarp.reroll.dnd.creature.type.CreatureType
import com.yonatankarp.reroll.dnd.damage.Damage
import com.yonatankarp.reroll.dnd.damage.DamageType
import com.yonatankarp.reroll.dnd.dice.DiceExpression
import com.yonatankarp.reroll.dnd.equipment.Item
import com.yonatankarp.reroll.dnd.formula.Amount
import com.yonatankarp.reroll.dnd.formula.Formula
import com.yonatankarp.reroll.dnd.monster.Monster
import com.yonatankarp.reroll.kernel.content.ContentId

// Flasks made up, thrown as Acid and Holy Water are: a stinging vial at one creature within 20 feet, a Dexterity save
// against 8 plus the thrower's Dexterity modifier and Proficiency Bonus or 2d6 Acid damage; and a blessed flask the
// same but for 2d8 Radiant damage and its targets, a Fiend or an Undead alone.

/** The stinging vial, thrown as Acid. */
val A_STINGING_VIAL: ContentId = requireNotNull(ContentId.parse("a:item/stinging-vial"))

/** The blessed flask, thrown as Holy Water. */
val A_BLESSED_FLASK: ContentId = requireNotNull(ContentId.parse("a:item/blessed-flask"))

private val EIGHT_PLUS_DEXTERITY_AND_PROFICIENCY = Formula(8, listOf(Formula.Term.AbilityMod(Ability.Dexterity), Formula.Term.Proficiency), null)

private fun aFlask(name: String, dice: String, type: DamageType, creatureTypes: Set<CreatureType> = emptySet()) = Item(
    name, null, null,
    thrown = Item.Thrown(
        Ability.Dexterity, EIGHT_PLUS_DEXTERITY_AND_PROFICIENCY, Damage(Amount(Amount.Rolled(DiceExpression.of(dice), null), null), type), 20,
        creatureTypes,
    ),
)

/** The two flasks, by their ids. */
val THE_FLASKS: Map<ContentId, Item> = mapOf(
    A_STINGING_VIAL to aFlask("Stinging Vial", "2d6", DamageType.Acid),
    A_BLESSED_FLASK to aFlask("Blessed Flask", "2d8", DamageType.Radiant, setOf(CreatureType.Fiend, CreatureType.Undead)),
)

/** The book of the SRD's pregens and gear with the two flasks, and [monsters], the SRD's unless said. */
fun aFlaskRulebook(monsters: Map<Monster.Id, Monster> = SRD_MONSTERS): Rulebook = when (
    val result = Rulebook.of(
        listOf(SRD_CLERIC, SRD_FIGHTER, SRD_ROGUE, SRD_WIZARD), SRD_ARMOUR, SRD_WEAPONS, SRD_SHIELDS, monsters,
        SrdItems.catalogue + THE_FLASKS,
    )
) {
    is Rulebook.Result.Built -> result.rulebook
    is Rulebook.Result.Refused -> error("Refused: ${result.findings}")
}
