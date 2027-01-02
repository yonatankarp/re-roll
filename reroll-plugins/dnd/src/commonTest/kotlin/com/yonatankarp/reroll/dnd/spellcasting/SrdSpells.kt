package com.yonatankarp.reroll.dnd.spellcasting

import com.yonatankarp.reroll.dnd.ability.Ability
import com.yonatankarp.reroll.dnd.ability.Skill
import com.yonatankarp.reroll.dnd.character.srdItem
import com.yonatankarp.reroll.dnd.condition.Condition
import com.yonatankarp.reroll.dnd.damage.Damage
import com.yonatankarp.reroll.dnd.damage.DamageType
import com.yonatankarp.reroll.dnd.dice.DiceExpression
import com.yonatankarp.reroll.dnd.dice.RollBonus
import com.yonatankarp.reroll.dnd.formula.Amount
import com.yonatankarp.reroll.dnd.formula.Formula
import com.yonatankarp.reroll.dnd.grid.ground.Glow
import com.yonatankarp.reroll.dnd.spellcasting.Spell.Resolution.Automatic
import com.yonatankarp.reroll.dnd.treasure.Coins
import com.yonatankarp.reroll.kernel.content.ContentId

// The spells of plugins/rules/srd52/spells/core.yaml that the cleric and wizard pregens know through level 3 and that
// play, the touch cantrips Chill Touch and Shocking Grasp, and the warlock's Eldritch Blast and Poison Spray: the spell attacks (level, damage on a hit, a cantrip's dice added at each tier, range, a levelled spell's dice
// added for each level of a higher slot, what a hit leaves and what a miss deals), Sacred Flame, Magic Missile, Bless,
// Cure Wounds and Healing Word, Sleep, Hideous Laughter, Command, Shield and Mage Armor; the Life Domain's Aid and Lesser Restoration, and Shield
// of Faith, which a cleric may learn; the ranger's Hunter's Mark, the warlock's Hex and the paladin's Divine Favor; and
// Thunderwave and Chromatic Orb, which a wizard may learn; the bard's Dissonant Whispers and the cleric's Inflict Wounds;
// and Light and Darkness, as the rules play them.

fun spellId(name: String) = Spell.Id(requireNotNull(ContentId.parse("srd52:spell/$name")))

/**
 * A spell that makes a spell attack: [dice] of [type] on a hit, a cantrip's [upgrade] at each tier, out to [range] feet,
 * a levelled spell's [upcast] dice for each level of a higher slot, what a hit leaves on its target ([onHit]), and half
 * the damage on a miss when it [halvesOnAMiss].
 */
fun spellAttack(
    id: Spell.Id,
    level: Spell.Level,
    dice: DiceExpression,
    type: DamageType,
    upgrade: DiceExpression?,
    range: Int,
    upcast: DiceExpression? = null,
    onHit: Spell.Resolution.Attack.OnHit? = null,
    halvesOnAMiss: Boolean = false,
    takesAHand: Boolean = false,
) = Spell(id, level, range, Spell.Resolution.Attack(dice, type, upgrade, upcast, onHit, halvesOnAMiss), takesAHand = takesAHand)

/** The spell attack [this] spell makes. */
val Spell.attack: Spell.Resolution.Attack
    get() = when (val resolves = resolves) {
        is Spell.Resolution.Attack -> resolves
        is Spell.Resolution.Save, is Automatic -> error("$id makes no spell attack")
    }

/** The damage a failed save against [this] spell takes. */
val Spell.failedSaveDamage: Spell.Resolution.Save.OnFail.Damages
    get() = when (val resolves = resolves) {
        is Spell.Resolution.Save -> when (val failed = resolves.onFail) {
            is Spell.Resolution.Save.OnFail.Damages -> failed
            is Spell.Resolution.Save.OnFail.Afflicts, is Spell.Resolution.Save.OnFail.Commanded, is Spell.Resolution.Save.OnFail.Modifies,
            is Spell.Resolution.Save.OnFail.Picked,
            is Spell.Resolution.Save.OnFail.Polymorphs,
            -> error("$id deals no damage")
        }
        is Spell.Resolution.Attack, is Automatic -> error("$id is saved against by no one")
    }

/** The id of a spell made up for a test. */
fun testSpellId(name: String) = Spell.Id(requireNotNull(ContentId.parse("test:spell/$name")))

/** A made-up cantrip of [dice] Fire that adds [upgrade] at each tier, out to 120 feet. */
fun aMadeUpCantrip(name: String, dice: String, upgrade: String) = spellAttack(
    testSpellId(name), Spell.Level.of(0), DiceExpression.of(dice), DamageType.Fire, DiceExpression.of(upgrade), 120,
)

val FIRE_BOLT = spellAttack(
    spellId("fire-bolt"), Spell.Level.of(0), DiceExpression.of("1d10"), DamageType.Fire, DiceExpression.of("1d10"),
    range = 120, takesAHand = true,
)
val RAY_OF_FROST = spellAttack(
    spellId("ray-of-frost"), Spell.Level.of(0), DiceExpression.of("1d8"), DamageType.Cold, DiceExpression.of("1d8"),
    range = 60,
)

/** A cantrip, a touch: 1d10 Necrotic, 1d10 more at each tier, and the target regains no Hit Points until the caster's next turn ends. */
val CHILL_TOUCH = spellAttack(
    spellId("chill-touch"), Spell.Level.of(0), DiceExpression.of("1d10"), DamageType.Necrotic, DiceExpression.of("1d10"),
    range = 5, onHit = Spell.Resolution.Attack.OnHit.NoHealing,
)

/** A cantrip, a touch: 1d8 Lightning, 1d8 more at each tier, and the target makes no Opportunity Attacks until its turn. */
val SHOCKING_GRASP = spellAttack(
    spellId("shocking-grasp"), Spell.Level.of(0), DiceExpression.of("1d8"), DamageType.Lightning, DiceExpression.of("1d8"),
    range = 5, onHit = Spell.Resolution.Attack.OnHit.NoOpportunityAttacks,
)

/** A cantrip, 120 feet: one beam of 1d10 Force, one beam more at each tier, each its own attack roll. */
val ELDRITCH_BLAST = Spell(
    spellId("eldritch-blast"), Spell.Level.of(0), 120,
    Spell.Resolution.Attack(DiceExpression.of("1d10"), DamageType.Force, null, beams = 1, moreBeams = 1),
)

/** A cantrip, 30 feet: 1d12 Poison, 1d12 more at each tier. */
val POISON_SPRAY = spellAttack(
    spellId("poison-spray"), Spell.Level.of(0), DiceExpression.of("1d12"), DamageType.Poison, DiceExpression.of("1d12"), range = 30,
)

/** Level 1, 120 feet: 4d6 Radiant, 1d6 more for each higher slot level, and the next attack at the target has Advantage. */
val GUIDING_BOLT = spellAttack(
    spellId("guiding-bolt"), Spell.Level.of(1), DiceExpression.of("4d6"), DamageType.Radiant, null, range = 120,
    upcast = DiceExpression.of("1d6"), onHit = Spell.Resolution.Attack.OnHit.OpenToTheNextAttack,
)

/**
 * Level 2, 90 feet: 4d4 Acid and 2d4 Acid at the end of the target's next turn, half the 4d4 on a miss, 1d4 more to
 * both for each higher slot level.
 */
val ACID_ARROW = spellAttack(
    spellId("acid-arrow"), Spell.Level.of(2), DiceExpression.of("4d4"), DamageType.Acid, null, range = 90,
    upcast = DiceExpression.of("1d4"),
    onHit = Spell.Resolution.Attack.OnHit.DamageAtItsTurnEnd(DiceExpression.of("2d4"), DamageType.Acid),
    halvesOnAMiss = true,
)

/** A cantrip, 60 feet: one foe makes a Dexterity save or takes 1d8 Radiant, 1d8 more at each tier. */
val SACRED_FLAME = Spell(
    spellId("sacred-flame"), Spell.Level.of(0), 60,
    Spell.Resolution.Save(
        Ability.Dexterity,
        Spell.Resolution.Save.OnFail.Damages(DiceExpression.of("1d8"), DamageType.Radiant, DiceExpression.of("1d8")),
    ),
    seen = true,
)

/**
 * A cantrip, 60 feet: one foe makes a Wisdom save or takes 1d6 Psychic, 1d6 more at each tier, and its next attack roll
 * before the end of the caster's next turn has Disadvantage.
 */
val VICIOUS_MOCKERY = Spell(
    spellId("vicious-mockery"), Spell.Level.of(0), 60,
    Spell.Resolution.Save(
        Ability.Wisdom,
        Spell.Resolution.Save.OnFail.Damages(
            DiceExpression.of("1d6"), DamageType.Psychic, DiceExpression.of("1d6"),
            Spell.Resolution.Save.OnFail.Damages.Rider.DisadvantageOnItsNextAttack,
        ),
    ),
)

/**
 * Level 1, 60 feet: a spell attack of 2d8 Poison, 1d8 more for each higher slot, and a hit leaves the target Poisoned
 * until the end of the caster's next turn.
 */
val RAY_OF_SICKNESS = spellAttack(
    spellId("ray-of-sickness"), Spell.Level.of(1), DiceExpression.of("2d8"), DamageType.Poison, null, range = 60,
    upcast = DiceExpression.of("1d8"),
    onHit = Spell.Resolution.Attack.OnHit.Afflicts(Condition.Poisoned),
)

/** Level 1, a touch: one of the caster's side regains 2d8 and the spellcasting modifier, 2d8 more for each higher slot. */
val CURE_WOUNDS = Spell(
    spellId("cure-wounds"), Spell.Level.of(1), 5,
    Automatic.Gives(
        Spell.Side.Allies, Spell.Targets.Creatures(1),
        Automatic.Healing(DiceExpression.of("2d8"), DiceExpression.of("2d8")),
    ),
)

/**
 * Level 1, a Bonus Action, 60 feet: one of the caster's side regains 2d4 and the spellcasting modifier, 2d4 more for
 * each higher slot.
 */
val HEALING_WORD = Spell(
    spellId("healing-word"), Spell.Level.of(1), 60,
    Automatic.Gives(
        Spell.Side.Allies, Spell.Targets.Creatures(1),
        Automatic.Healing(DiceExpression.of("2d4"), DiceExpression.of("2d4")),
    ),
    Spell.CastingTime.BonusAction,
    seen = true,
)

/** Guiding Bolt made up with 1d8 more for each higher slot level, unlike its d6s. */
val ODD_BOLT = spellAttack(
    testSpellId("odd-bolt"), Spell.Level.of(1), DiceExpression.of("4d6"), DamageType.Radiant, null, range = 120,
    upcast = DiceExpression.of("1d8"),
)

/** Guiding Bolt made up with nothing more for a higher slot. */
val FLAT_BOLT =
    spellAttack(testSpellId("flat-bolt"), Spell.Level.of(1), DiceExpression.of("4d6"), DamageType.Radiant, null, range = 120)

/** Level 1, 120 feet: three darts of 1d4 + 1 Force at foes, one more for each higher slot level. */
val MAGIC_MISSILE = Spell(
    spellId("magic-missile"), Spell.Level.of(1), 120,
    Automatic.Darts(
        Spell.Targets.Darts(3),
        Damage(Amount(Amount.Rolled(DiceExpression.of("1d4"), null), Formula(1, emptyList(), null)), DamageType.Force),
        moreTargets = 1,
    ),
    seen = true,
)

/**
 * Level 1, 30 feet: up to three of the caster's side add 1d4 to attack rolls and saves, one more for each higher slot.
 * Its Holy Symbol is worth 5 GP.
 */
val BLESS = Spell(
    spellId("bless"), Spell.Level.of(1), 30,
    Automatic.Gives(
        Spell.Side.Allies, Spell.Targets.Creatures(3),
        Automatic.Bonuses(
            listOf(
                RollBonus(RollBonus.Roll.AttackRolls, DiceExpression.of("1d4")),
                RollBonus(RollBonus.Roll.SavingThrows, DiceExpression.of("1d4")),
            ),
        ),
        moreTargets = 1,
    ),
    concentration = 1,
    material = Spell.Material(Coins.of(500), items = listOf("holy-symbol", "amulet", "emblem", "reliquary").map(::srdItem).toSet()),
)

/**
 * Level 1, 30 feet: up to three foes the caster sees make a Charisma save, and each that fails takes 1d4 off its attack
 * rolls and saves while the caster concentrates, a minute at most; one more for each higher slot.
 */
val BANE = Spell(
    spellId("bane"), Spell.Level.of(1), 30,
    Spell.Resolution.Save(
        Ability.Charisma,
        Spell.Resolution.Save.OnFail.Modifies(
            listOf(
                RollBonus(RollBonus.Roll.AttackRolls, DiceExpression.of("1d4"), subtracts = true),
                RollBonus(RollBonus.Roll.SavingThrows, DiceExpression.of("1d4"), subtracts = true),
            ),
        ),
        moreTargets = 1,
        targets = 3,
    ),
    concentration = 1,
    seen = true,
)

/**
 * Level 1, from the caster: every creature in a cube of 15 feet beside it makes a Constitution save, taking 2d8 Thunder
 * and pushed 10 feet away on a failure, half on a success; 1d8 more for each level of a higher slot.
 */
val THUNDERWAVE = Spell(
    spellId("thunderwave"), Spell.Level.of(1), 15,
    Spell.Resolution.Save(
        Ability.Constitution,
        Spell.Resolution.Save.OnFail.Damages(
            DiceExpression.of("2d8"), DamageType.Thunder, null, Spell.Resolution.Save.OnFail.Damages.Rider.PushedAway(10),
            DiceExpression.of("1d8"), halved = true,
        ),
        Spell.Resolution.Save.Cube(15),
    ),
)

/**
 * Level 1, 60 feet: a foe makes a Wisdom save, taking 3d6 Psychic (1d6 more for each higher slot level) and fleeing from
 * the caster with its Reaction on a failure, half on a success.
 */
val DISSONANT_WHISPERS = Spell(
    spellId("dissonant-whispers"), Spell.Level.of(1), 60,
    Spell.Resolution.Save(
        Ability.Wisdom,
        Spell.Resolution.Save.OnFail.Damages(
            DiceExpression.of("3d6"), DamageType.Psychic, null, Spell.Resolution.Save.OnFail.Damages.Rider.FleesWithItsReaction,
            DiceExpression.of("1d6"), halved = true,
        ),
    ),
    seen = true,
)

/**
 * Level 1, a touch: a foe makes a Constitution save, taking 2d10 Necrotic (1d10 more for each higher slot level) on a
 * failure, half on a success.
 */
val INFLICT_WOUNDS = Spell(
    spellId("inflict-wounds"), Spell.Level.of(1), 5,
    Spell.Resolution.Save(
        Ability.Constitution,
        Spell.Resolution.Save.OnFail.Damages(
            DiceExpression.of("2d10"), DamageType.Necrotic, null, upcast = DiceExpression.of("1d10"), halved = true,
        ),
    ),
)

/**
 * Entangle: a cube of 20 feet round a point within 90 feet whose ground is Difficult Terrain while its caster
 * concentrates, every creature in it but the caster making a Strength save or Restrained for as long, until it breaks
 * free with a Strength (Athletics) check; a minute at most.
 */
val ENTANGLE = Spell(
    spellId("entangle"), Spell.Level.of(1), 90,
    Spell.Resolution.Save(
        Ability.Strength,
        Spell.Resolution.Save.OnFail.Afflicts(listOf(Condition.Restrained), breaksFree = Skill.Athletics),
        Spell.Resolution.Save.RoughCube(20),
    ),
    concentration = 1,
)

/**
 * Level 1, from the caster: every creature in a cone of 15 feet, the caster's own side too, makes a Dexterity save,
 * taking 3d6 Fire on a failure, half on a success; 1d6 more for each level of a higher slot.
 */
val BURNING_HANDS = Spell(
    spellId("burning-hands"), Spell.Level.of(1), 15,
    Spell.Resolution.Save(
        Ability.Dexterity,
        Spell.Resolution.Save.OnFail.Damages(DiceExpression.of("3d6"), DamageType.Fire, null, null, DiceExpression.of("1d6"), halved = true),
        Spell.Resolution.Save.Cone(15),
    ),
)

/**
 * Level 5, from the caster: every creature in a cone of 60 feet, the caster's own side too, makes a Constitution save,
 * taking 8d8 Cold on a failure, half on a success; 1d8 more for each level of a higher slot.
 */
val CONE_OF_COLD = Spell(
    spellId("cone-of-cold"), Spell.Level.of(5), 60,
    Spell.Resolution.Save(
        Ability.Constitution,
        Spell.Resolution.Save.OnFail.Damages(DiceExpression.of("8d8"), DamageType.Cold, null, null, DiceExpression.of("1d8"), halved = true),
        Spell.Resolution.Save.Cone(60),
    ),
)

/**
 * Level 3, from the caster: every creature in a line 100 feet long and 5 wide, the caster's own side too, makes a
 * Dexterity save, taking 8d6 Lightning on a failure, half on a success; 1d6 more for each level of a higher slot.
 */
val LIGHTNING_BOLT = Spell(
    spellId("lightning-bolt"), Spell.Level.of(3), 100,
    Spell.Resolution.Save(
        Ability.Dexterity,
        Spell.Resolution.Save.OnFail.Damages(DiceExpression.of("8d6"), DamageType.Lightning, null, null, DiceExpression.of("1d6"), halved = true),
        Spell.Resolution.Save.Line(100, 5),
    ),
)

/**
 * Level 3, 150 feet: every creature in a sphere of 20 feet, its caster and the caster's own side too, makes a Dexterity
 * save, taking 8d6 Fire on a failure, half on a success; 1d6 more for each level of a higher slot.
 */
val FIREBALL = Spell(
    spellId("fireball"), Spell.Level.of(3), 150,
    Spell.Resolution.Save(
        Ability.Dexterity,
        Spell.Resolution.Save.OnFail.Damages(DiceExpression.of("8d6"), DamageType.Fire, null, null, DiceExpression.of("1d6"), halved = true),
        Spell.Resolution.Save.Sphere(20, chosen = false),
    ),
)

/**
 * Level 1, 60 feet: every foe in a sphere of 5 feet makes a Wisdom save or is Incapacitated, then Unconscious on a
 * second failure, while its caster concentrates, a minute at most; elves and those immune to Exhaustion succeed without
 * a roll.
 */
val SLEEP = Spell(
    spellId("sleep"), Spell.Level.of(1), 60,
    Spell.Resolution.Save(
        Ability.Wisdom,
        Spell.Resolution.Save.OnFail.Afflicts(
            listOf(Condition.Incapacitated), Condition.Unconscious, endsOnDamage = true, shaken = true,
            sparedPeoples = setOf("elf"), sparesExhaustionImmune = true,
        ),
        Spell.Resolution.Save.Sphere(5, chosen = true),
    ),
    concentration = 1,
)

/**
 * Level 1, 30 feet: a foe, and one more for each higher slot level, makes a Wisdom save or is Prone and Incapacitated
 * while its caster concentrates, a minute at most, saving again at the end of each of its turns and, with Advantage,
 * when damage hurts it.
 */
val HIDEOUS_LAUGHTER = Spell(
    spellId("hideous-laughter"), Spell.Level.of(1), 30,
    Spell.Resolution.Save(
        Ability.Wisdom,
        Spell.Resolution.Save.OnFail.Afflicts(listOf(Condition.Prone, Condition.Incapacitated), savesOnDamage = true),
        moreTargets = 1,
    ),
    concentration = 1,
    seen = true,
)

/**
 * Level 1, 60 feet: a foe, and one more for each higher slot level, makes a Wisdom save or follows the command its
 * caster picks on its next turn: to halt, or to grovel.
 */
val COMMAND = Spell(
    spellId("command"), Spell.Level.of(1), 60,
    Spell.Resolution.Save(
        Ability.Wisdom,
        Spell.Resolution.Save.OnFail.Commanded(
            listOf(Spell.Resolution.Save.OnFail.Commanded.Command.Halt, Spell.Resolution.Save.OnFail.Commanded.Command.Grovel),
        ),
        moreTargets = 1,
    ),
    seen = true,
)

/**
 * Level 1, a Reaction to being hit by an attack roll or targeted by Magic Missile: the caster's Armor Class is 5 higher
 * until its next turn starts.
 */
val SHIELD = Spell(
    spellId("shield"), Spell.Level.of(1), 5,
    Automatic.Gives(
        Spell.Side.Itself, Spell.Targets.Creatures(1),
        Automatic.Ward.RaisedArmorClass(5),
    ),
    Spell.CastingTime.Reaction,
    trigger = Spell.Trigger(Spell.Trigger.On.Hit, targetedBy = MAGIC_MISSILE.id),
    takesAHand = true,
)

/**
 * Level 1, 60 feet, cast with the Reaction on taking damage from a creature the caster can see: that creature makes a
 * Dexterity save, taking 2d10 Fire (1d10 more for each higher slot level) on a failure, half on a success.
 */
val HELLISH_REBUKE = Spell(
    spellId("hellish-rebuke"), Spell.Level.of(1), 60,
    Spell.Resolution.Save(
        Ability.Dexterity,
        Spell.Resolution.Save.OnFail.Damages(DiceExpression.of("2d10"), DamageType.Fire, null, upcast = DiceExpression.of("1d10"), halved = true),
    ),
    Spell.CastingTime.Reaction,
    trigger = Spell.Trigger(Spell.Trigger.On.Damaged, seen = true),
)

/** Level 1, a touch: one of the caster's side wearing no armour has a base Armor Class of 13 plus its Dexterity modifier for 8 hours. */
val MAGE_ARMOR = Spell(
    spellId("mage-armor"), Spell.Level.of(1), 5,
    Automatic.Gives(
        Spell.Side.Allies, Spell.Targets.Creatures(1),
        Automatic.Ward.BaseArmorClass(13, minutes = 480),
    ),
)

/**
 * Level 2, 30 feet: up to three of the caster's side have their Hit Point maximum raised by 5 and regain 5 Hit Points,
 * 5 more of both for each higher slot level.
 */
val AID = Spell(
    spellId("aid"), Spell.Level.of(2), 30,
    Automatic.Gives(Spell.Side.Allies, Spell.Targets.Creatures(3), Automatic.Toughness(5, upcast = 5)),
)

/** Level 2, 120 feet: three rays at one foe, each a spell attack of 2d6 Fire, and one more ray for each higher slot level. */
val SCORCHING_RAY = Spell(
    spellId("scorching-ray"), Spell.Level.of(2), 120,
    Spell.Resolution.Attack(DiceExpression.of("2d6"), DamageType.Fire, null, beams = 3, upcastBeams = 1),
)

/** Level 2, a touch, the Bonus Action: one of the caster's side is rid of Blinded, Deafened, Paralyzed or Poisoned. */
val LESSER_RESTORATION = Spell(
    spellId("lesser-restoration"), Spell.Level.of(2), 5,
    Automatic.Gives(
        Spell.Side.Allies, Spell.Targets.Creatures(1),
        Automatic.Cure(setOf(Condition.Blinded, Condition.Deafened, Condition.Paralyzed, Condition.Poisoned)),
    ),
    Spell.CastingTime.BonusAction,
)

/** Level 1, 60 feet, the Bonus Action: one of the caster's side has an Armor Class 2 higher while the caster concentrates. */
val SHIELD_OF_FAITH = Spell(
    spellId("shield-of-faith"), Spell.Level.of(1), 60,
    Automatic.Gives(Spell.Side.Allies, Spell.Targets.Creatures(1), Automatic.Ward.HeldArmorClass(2)),
    Spell.CastingTime.BonusAction,
    concentration = 10,
)

/**
 * Level 1, a Bonus Action, 90 feet: one foe is marked while its caster keeps Concentration, an hour at most, and each
 * hit its caster lands on it deals 1d6 Force more.
 */
val HUNTERS_MARK = Spell(
    spellId("hunter-s-mark"), Spell.Level.of(1), 90,
    Automatic.Gives(
        Spell.Side.Foes, Spell.Targets.Creatures(1),
        Automatic.Mark(DiceExpression.of("1d6"), DamageType.Force, moves = true),
    ),
    Spell.CastingTime.BonusAction,
    concentration = 60,
    seen = true,
)

/**
 * Level 1, a Bonus Action, 90 feet: one foe is cursed while its caster keeps Concentration, an hour at most; each hit its
 * caster lands on it deals 1d6 Necrotic more, and its checks with the ability its caster picks have Disadvantage. The
 * curse moves with the Bonus Action once no creature still standing bears it, on a turn after the one its bearer dropped
 * on.
 */
val HEX = Spell(
    spellId("hex"), Spell.Level.of(1), 90,
    Automatic.Gives(
        Spell.Side.Foes, Spell.Targets.Creatures(1),
        Automatic.Mark(DiceExpression.of("1d6"), DamageType.Necrotic, Ability.entries, moves = true, laterTurn = true),
    ),
    Spell.CastingTime.BonusAction,
    concentration = 60,
    seen = true,
)

/** Level 1, a Bonus Action, on its caster alone: its hits with weapons deal 1d4 Radiant more for a minute, with no Concentration. */
val DIVINE_FAVOR = Spell(
    spellId("divine-favor"), Spell.Level.of(1), 5,
    Automatic.Gives(Spell.Side.Itself, Spell.Targets.Creatures(1), Automatic.Favor(DiceExpression.of("1d4"), DamageType.Radiant, 1)),
    Spell.CastingTime.BonusAction,
)

/**
 * Level 1, 90 feet: a spell attack of 3d8 of Acid, Cold, Fire, Lightning, Poison or Thunder, whichever the target takes
 * the most from, 1d8 more for each higher slot level; a hit whose dice show the same number twice leaps to another
 * creature within 30 feet of the one hit, as often as the slot's level. Its diamond is worth 50 GP.
 */
val CHROMATIC_ORB = Spell(
    spellId("chromatic-orb"), Spell.Level.of(1), 90,
    Spell.Resolution.Attack(
        DiceExpression.of("3d8"), DamageType.Acid, null, DiceExpression.of("1d8"),
        types = listOf(DamageType.Acid, DamageType.Cold, DamageType.Fire, DamageType.Lightning, DamageType.Poison, DamageType.Thunder),
        leap = Spell.Resolution.Attack.Leap(30),
    ),
    material = Spell.Material(Coins.of(5_000)),
)

/** A cantrip, its caster's own: Bright Light 20 feet round its caster and Dim Light 20 feet past that, going where it goes, until the fight ends. */
val LIGHT = Spell(
    spellId("light"), Spell.Level.of(0), 5,
    Automatic.Gives(Spell.Side.Itself, Spell.Targets.Creatures(1), Automatic.Glows(Glow.Shining(20, 20), follows = true, lingers = false)),
)

/** Level 2: magical Darkness 15 feet round its caster's square while it keeps Concentration, 10 minutes at most. */
val DARKNESS = Spell(
    spellId("darkness"), Spell.Level.of(2), 60,
    Automatic.Gives(Spell.Side.Itself, Spell.Targets.Creatures(1), Automatic.Glows(Glow.Darkness(15), follows = false, lingers = true)),
    concentration = 10,
)
