package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.ability.Ability
import com.yonatankarp.reroll.dnd.ability.abilityScores
import com.yonatankarp.reroll.dnd.action.Deed
import com.yonatankarp.reroll.dnd.check.Dc
import com.yonatankarp.reroll.dnd.condition.Condition
import com.yonatankarp.reroll.dnd.creature.type.CreatureType
import com.yonatankarp.reroll.dnd.damage.DamageResponse
import com.yonatankarp.reroll.dnd.damage.DamageType
import com.yonatankarp.reroll.dnd.monster.Monster
import com.yonatankarp.reroll.dnd.monster.action
import com.yonatankarp.reroll.dnd.monster.printed
import com.yonatankarp.reroll.dnd.spellcasting.testSpellId
import com.yonatankarp.reroll.kernel.content.ContentId

// A stat block made up to turn Invisible with no roll and no save: Armor Class 12, 30 Hit Points, a Claw at monster:0
// (+4, 5 feet, 1d4 + 2 Slashing), a Fade at monster:1 (its Bonus Action: itself Invisible for an hour while it keeps
// Concentration, until it makes an attack roll, deals damage or casts a spell), a Veil at monster:2 (its action: one of
// its side within 5 feet, itself too, Invisible the same way until the one veiled makes an attack roll), a Spark at
// monster:3 (a spell its Spellcasting casts: 1d4 + 1 Force at one foe it sees within 60 feet), a Gust at monster:4
// (Dexterity save DC 12, 30 feet, 1d6 Thunder, half on a success) and a Cloak at monster:5 (a spell its Spellcasting
// casts, as the Invisibility spell: one of its side within 5 feet, itself too, Invisible as by the Fade). Nothing here reads the other fixture files.

/** The id of the stat block made up to turn Invisible. */
val A_VEILER: ContentId = requireNotNull(ContentId.parse("test:monster/veiler"))

/** The deeds that end the Fade's Invisibility, as the Invisibility spell's. */
val THE_FADES_ENDINGS: Set<Deed> = setOf(Deed.AttackRoll, Deed.DamageDealt, Deed.SpellCast)

/** The stat blocks made up to turn Invisible, by their ids. */
val VEILERS: Map<Monster.Id, Monster> = mapOf(Monster.Id(A_VEILER) to aVeiler())

private fun aVeiler() = Monster(
    12, 30, abilityScores(10, 12, 12, 10, 12, 10), 2, 1,
    listOf(
        action("Claw", 4, 5, printed("1d4", 2, DamageType.Slashing)),
        Monster.SureAction("Fade", Monster.SureAction.Does.Gives(null, Condition.Invisible, 60, THE_FADES_ENDINGS), bonusAction = true),
        Monster.SureAction("Veil", Monster.SureAction.Does.Gives(5, Condition.Invisible, 60, setOf(Deed.AttackRoll))),
        Monster.SureAction("Spark", Monster.SureAction.Does.Deals(60, listOf(printed("1d4", 1, DamageType.Force))), spell = testSpellId("spark")),
        Monster.SaveAction("Gust", 30, Monster.Save(Ability.Dexterity, Dc.of(12), listOf(printed("1d6", 0, DamageType.Thunder)), halved = true, emptyList())),
        Monster.SureAction("Cloak", Monster.SureAction.Does.Gives(5, Condition.Invisible, 60, THE_FADES_ENDINGS), spell = testSpellId("cloak")),
    ),
    null,
    initiative = 1,
    speed = 30,
    damageResponse = DamageResponse.None,
    advantageDamage = null,
    bonusTactics = emptySet(),
    creatureType = CreatureType.Fey,
)
