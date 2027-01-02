package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.ability.Ability
import com.yonatankarp.reroll.dnd.ability.abilityScores
import com.yonatankarp.reroll.dnd.check.Dc
import com.yonatankarp.reroll.dnd.condition.Condition
import com.yonatankarp.reroll.dnd.creature.type.CreatureType
import com.yonatankarp.reroll.dnd.damage.DamageResponse
import com.yonatankarp.reroll.dnd.damage.DamageType
import com.yonatankarp.reroll.dnd.dice.DiceExpression
import com.yonatankarp.reroll.dnd.feature.Pool
import com.yonatankarp.reroll.dnd.formula.Amount
import com.yonatankarp.reroll.dnd.formula.Formula
import com.yonatankarp.reroll.dnd.monster.Monster
import com.yonatankarp.reroll.dnd.monster.action
import com.yonatankarp.reroll.dnd.monster.printed
import com.yonatankarp.reroll.dnd.spellcasting.MAGIC_MISSILE
import com.yonatankarp.reroll.kernel.content.ContentId

// A stat block made up to take actions that land with no attack roll and no save: Armor Class 12, 30 Hit Points, a Claw
// at monster:0 (+4, 5 feet, 1d4 + 2 Slashing), a Bolt at monster:1 (three darts of 1d4 + 1 Force at one foe it sees
// within 60 feet), a Mend at monster:2 (its Bonus Action, once a day: 2d4 + 2 Hit Points to one of its side within 30
// feet), a Snare at monster:3 (Dexterity save DC 12, 30 feet, Restrained for 1 minute) and a Haul at monster:4 (its Bonus
// Action: a foe within 30 feet its Snare holds pulled up to 20 feet toward it). The spell mender is the same with its
// Bolt the Magic Missile its Spellcasting casts, and two more throw a Bolt of one dart and of two. Nothing here reads the other fixture files but the spells'.

/** The id of the stat block made up to take sure actions. */
val A_MENDER: ContentId = requireNotNull(ContentId.parse("test:monster/mender"))

/** The id of the mender whose Bolt is a spell. */
val A_SPELL_MENDER: ContentId = requireNotNull(ContentId.parse("test:monster/spell-mender"))

/** The id of the mender whose Bolt is one dart. */
val A_ONE_DART_MENDER: ContentId = requireNotNull(ContentId.parse("test:monster/one-dart-mender"))

/** The id of the mender whose Bolt is two darts. */
val A_TWO_DART_MENDER: ContentId = requireNotNull(ContentId.parse("test:monster/two-dart-mender"))

/** The pool the Mend's use is counted in. */
val THE_MENDS_USE: Pool = Pool.of("day:mend")

/** The stat blocks made up to take sure actions, by their ids. */
val MENDERS: Map<Monster.Id, Monster> = mapOf(
    Monster.Id(A_MENDER) to aMender(boltIsASpell = false),
    Monster.Id(A_SPELL_MENDER) to aMender(boltIsASpell = true),
    Monster.Id(A_ONE_DART_MENDER) to aMender(boltIsASpell = false, darts = 1),
    Monster.Id(A_TWO_DART_MENDER) to aMender(boltIsASpell = false, darts = 2),
)

private fun aMender(boltIsASpell: Boolean, darts: Int = 3) = Monster(
    12, 30, abilityScores(10, 12, 12, 10, 12, 10), 2, 1,
    listOf(
        action("Claw", 4, 5, printed("1d4", 2, DamageType.Slashing)),
        Monster.SureAction("Bolt", Monster.SureAction.Does.Deals(60, listOf(printed("1d4", 1, DamageType.Force)), projectiles = darts), spell = MAGIC_MISSILE.id.takeIf { boltIsASpell }),
        Monster.SureAction(
            "Mend", Monster.SureAction.Does.Heal(30, Amount(Amount.Rolled(DiceExpression.of("2d4"), null), Formula(2, emptyList(), null))), bonusAction = true,
            uses = Monster.Action.Uses.PerDay(THE_MENDS_USE, 1),
        ),
        Monster.SaveAction(
            "Snare", 30,
            Monster.Save(Ability.Dexterity, Dc.of(12), emptyList(), halved = false, listOf(Monster.Afflict(Condition.Restrained, Monster.Lasting.Minutes(1)))),
        ),
        Monster.SureAction("Haul", Monster.SureAction.Does.Pull(30, 20, "Snare"), bonusAction = true),
    ),
    null,
    initiative = 1,
    speed = 30,
    damageResponse = DamageResponse.None,
    advantageDamage = null,
    bonusTactics = emptySet(),
    creatureType = CreatureType.Aberration,
)
