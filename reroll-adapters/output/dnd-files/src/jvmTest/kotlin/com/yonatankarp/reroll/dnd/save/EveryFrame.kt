package com.yonatankarp.reroll.dnd.save

import com.yonatankarp.reroll.dnd.ability.Ability
import com.yonatankarp.reroll.dnd.ability.Skill
import com.yonatankarp.reroll.dnd.action.KnownAction
import com.yonatankarp.reroll.dnd.character.CLERIC
import com.yonatankarp.reroll.dnd.character.ELF
import com.yonatankarp.reroll.dnd.character.skills
import com.yonatankarp.reroll.dnd.character.srdItem
import com.yonatankarp.reroll.dnd.character.srdMonster
import com.yonatankarp.reroll.dnd.check.Dc
import com.yonatankarp.reroll.dnd.condition.Condition
import com.yonatankarp.reroll.dnd.damage.DamageType
import com.yonatankarp.reroll.dnd.dice.D20Face
import com.yonatankarp.reroll.dnd.dice.Edge
import com.yonatankarp.reroll.dnd.feature.Feature
import com.yonatankarp.reroll.dnd.feature.SECOND_WIND
import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.dnd.rest.Rest
import com.yonatankarp.reroll.dnd.rest.RestStart
import com.yonatankarp.reroll.dnd.shop.Merchant
import com.yonatankarp.reroll.dnd.shop.Shop
import com.yonatankarp.reroll.dnd.spellcasting.CURE_WOUNDS
import com.yonatankarp.reroll.dnd.spellcasting.GUIDING_BOLT
import com.yonatankarp.reroll.dnd.spellcasting.HELLISH_REBUKE
import com.yonatankarp.reroll.dnd.spellcasting.MAGE_ARMOR
import com.yonatankarp.reroll.dnd.spellcasting.MAGIC_MISSILE
import com.yonatankarp.reroll.dnd.spellcasting.SHIELD
import com.yonatankarp.reroll.dnd.spellcasting.Spell
import com.yonatankarp.reroll.dnd.state.ActiveEffect
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.dnd.system.DndFrame
import com.yonatankarp.reroll.dnd.system.Luck
import com.yonatankarp.reroll.dnd.system.MakeHero
import com.yonatankarp.reroll.dnd.system.Reaction
import com.yonatankarp.reroll.dnd.system.SRD_CLERIC
import com.yonatankarp.reroll.dnd.system.SheetChange
import com.yonatankarp.reroll.dnd.system.THE_RULES_WITH_EVERY_SPECIES
import com.yonatankarp.reroll.dnd.system.Trigger
import com.yonatankarp.reroll.dnd.system.TurnChoice
import com.yonatankarp.reroll.dnd.system.Walk
import com.yonatankarp.reroll.dnd.system.noDice
import com.yonatankarp.reroll.dnd.treasure.Coins
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.content.ContentId
import com.yonatankarp.reroll.kernel.decision.Next

// One of every step the D&D rules run themselves: it says nothing a run could play, only what a save can hold.

private val PLAYER = ActorId.PLAYER

/** A rest the player began hurt, with no Hit Die spent, and the rogue with one spent. */
val A_REST_START = RestStart(mapOf(PLAYER to RestStart.Member(7, 0), THE_ROGUE to RestStart.Member(3, 1)))

private val A_DAGGER = KnownAction.Id.Wielded(srdItem("dagger"))

private val FIRST_LEVEL = Spell.Level.of(1)

// The sheet the rules ask about next once [frame] has run.
private fun asked(frame: DndFrame): MakeHero =
    THE_RULES_WITH_EVERY_SPECIES.runFrame(frame, DndState(emptyList()), noDice()).next
        .filterIsInstance<Next.Ask<DndFrame, *>>().map { it.decision.resume }.filterIsInstance<MakeHero>().single()

// [hero] changed by the last change it offers of the kind [kind] picks out.
private fun changed(hero: MakeHero, kind: (SheetChange) -> Boolean): MakeHero =
    asked(DndFrame.ChangeSheet(hero.sheet, hero.changes.last(kind)))

/**
 * A hero made from nothing, an elf, with the last of what the species' and the class's first choices offer in place of
 * what the sheet recommends, as the rules then ask about it, and the changes they offer.
 */
val A_HERO_BEING_MADE: MakeHero = asked(DndFrame.StartSheet(null))
    .let { hero -> changed(hero) { it == SheetChange.ChooseSpecies(ELF) } }
    .let { hero -> changed(hero) { it is SheetChange.ChooseOriginPicks } }
    .let { hero -> changed(hero) { it is SheetChange.ChoosePicks } }

/** A merchant's shop, one ware at its own price and in a count, another at its list price. */
val A_SHOP = Shop(
    Merchant.of("Elmar Barthen"),
    listOf(Shop.Stock(srdItem("dagger"), Coins.of(150), 2), Shop.Stock(srdItem("rope"))),
    discount = 10,
)

val THE_GEAR_STEP = DndFrame.GearStep(1, Coins.of(300), listOf(srdItem("shortbow")))

val THE_SHOP_STEP = DndFrame.ShopStep(2, A_SHOP)

/** Every step the rules ran when the first golden save was written, in the order they are declared. */
val EVERY_FRAME_AS_FIRST_SAVED: List<DndFrame> = listOf(
    DndFrame.CharacterChosen(SRD_CLERIC),
    DndFrame.StartSheet(CLERIC),
    DndFrame.StartSheet(null),
) + A_HERO_BEING_MADE.changes.distinctBy { it::class }.map { DndFrame.ChangeSheet(A_HERO_BEING_MADE.sheet, it) } + listOf(
    DndFrame.TakeAction(PLAYER, TurnChoice.Pass),
    DndFrame.Move(PLAYER, Square(3, 6)),
    DndFrame.FinishMove(PLAYER, Square(3, 6), 10, listOf(Walk.Dragged(THE_GOBLIN, Square(4, 6)))),
    DndFrame.Escape(PLAYER),
    DndFrame.Stay(PLAYER),
    DndFrame.AttackRoll(PLAYER, A_DAGGER, THE_GOBLIN),
    DndFrame.AttackRoll(PLAYER, KnownAction.Id.Cast(GUIDING_BOLT.id), THE_GOBLIN, withoutModifier = true, slot = FIRST_LEVEL),
    DndFrame.ApplyHit(PLAYER, KnownAction.Id.UnarmedStrike, THE_GOBLIN, critical = true, edge = Edge.Advantage),
    DndFrame.ApplyHit(PLAYER, A_DAGGER, THE_GOBLIN, false, Edge.Disadvantage, withoutModifier = true, slot = FIRST_LEVEL),
    DndFrame.ThrowWeapon(THE_ROGUE, srdItem("javelin"), THE_GOBLIN),
    DndFrame.Reroll(PLAYER, KnownAction.Id.Thrown(srdItem("dagger")), THE_GOBLIN, withoutModifier = true, slot = FIRST_LEVEL),
    DndFrame.KeepTheMiss(PLAYER, A_DAGGER, THE_GOBLIN),
    DndFrame.ApplyMiss(PLAYER, KnownAction.Id.Printed(0), THE_GOBLIN, FIRST_LEVEL),
    DndFrame.MasteryMiss(PLAYER, A_DAGGER, THE_GOBLIN),
    DndFrame.MasteryHit(PLAYER, A_DAGGER, THE_GOBLIN, 4),
    DndFrame.ChooseTargets(PLAYER, MAGIC_MISSILE.id, FIRST_LEVEL, listOf(THE_GOBLIN, THE_GOBLIN)),
    DndFrame.CastAt(PLAYER, MAGIC_MISSILE.id, null, listOf(THE_GOBLIN)),
    DndFrame.ChooseFeatureTargets(PLAYER, SECOND_WIND.id, 1, listOf(THE_ROGUE)),
    DndFrame.UseFeatureOn(PLAYER, SECOND_WIND.id, 0, emptyList()),
    DndFrame.AimingArea(PLAYER, MAGIC_MISSILE.id, null),
    DndFrame.CastInArea(PLAYER, MAGIC_MISSILE.id, FIRST_LEVEL, Square(6, 2)),
    DndFrame.Dart(PLAYER, MAGIC_MISSILE.id, DndFrame.Dart.Aimed.At(THE_GOBLIN)),
    DndFrame.ConcentrationSave(PLAYER, Dc.of(10)),
    DndFrame.ChooseSomethingElse,
    DndFrame.AfterAction(PLAYER),
    DndFrame.EndTurn,
    DndFrame.TurnEndDamage(PLAYER, ActiveEffect.Source.of("acid-arrow")),
    DndFrame.FinishTurn,
    DndFrame.CheckCombatEnd,
    THE_GEAR_STEP,
    DndFrame.GearAtRest(0),
    DndFrame.Equip(srdItem("shortbow"), THE_GEAR_STEP),
    DndFrame.Stow(srdItem("shield"), DndFrame.GearAtRest(3)),
    DndFrame.CarryOn,
    THE_SHOP_STEP,
    DndFrame.Buy(srdItem("dagger"), THE_SHOP_STEP),
    DndFrame.Sell(srdItem("mace"), THE_SHOP_STEP),
    DndFrame.LeaveShop,
    DndFrame.ShortRestStep(A_REST_START),
    DndFrame.SpendHitDie(A_REST_START),
    DndFrame.GearWhileResting(A_REST_START),
    DndFrame.CompanionsSpend(A_REST_START),
    DndFrame.FinishRest(Rest.Long, A_REST_START),
    DndFrame.AdvanceParty,
    DndFrame.BuildStep(PLAYER, listOf(skills(Skill.Insight)) + A_WOOD_ELF_THIEF.levels.flatMap { it.answers }),
)

/** The hero being made, named "Ash" by the player, as the rules then ask about it. */
val A_HERO_NAMED: MakeHero = asked(DndFrame.ChangeSheet(A_HERO_BEING_MADE.sheet, SheetChange.Name("Ash")))

/** A Spell Scroll, read since the first golden save. */
internal val A_SCROLL = srdItem("spell-scroll-magic-missile")

/** A spell attack leaping on from the goblin, and its roll, hit and reroll at the next creature, since the first golden save. */
private val LEAPING_FRAMES: List<DndFrame> = listOf(
    DndFrame.Leap(PLAYER, KnownAction.Id.Cast(GUIDING_BOLT.id), THE_GOBLIN, FIRST_LEVEL, listOf(THE_ROGUE)),
    DndFrame.AttackRoll(PLAYER, KnownAction.Id.Cast(GUIDING_BOLT.id), THE_GOBLIN, slot = FIRST_LEVEL, leapt = listOf(THE_ROGUE)),
    DndFrame.ApplyHit(PLAYER, KnownAction.Id.Cast(GUIDING_BOLT.id), THE_GOBLIN, false, Edge.None, slot = FIRST_LEVEL, leapt = listOf(THE_ROGUE)),
    DndFrame.Reroll(PLAYER, KnownAction.Id.Cast(GUIDING_BOLT.id), THE_GOBLIN, slot = FIRST_LEVEL, leapt = listOf(THE_ROGUE)),
)

/** A spell attack's steps of the damage type its caster picked, since the first golden save. */
private val TYPED_FRAMES: List<DndFrame> = listOf(
    DndFrame.AttackRoll(PLAYER, KnownAction.Id.Cast(GUIDING_BOLT.id), THE_GOBLIN, slot = FIRST_LEVEL, type = DamageType.Fire),
    DndFrame.ApplyHit(PLAYER, KnownAction.Id.Cast(GUIDING_BOLT.id), THE_GOBLIN, false, Edge.None, slot = FIRST_LEVEL, type = DamageType.Fire),
    DndFrame.Leap(PLAYER, KnownAction.Id.Cast(GUIDING_BOLT.id), THE_GOBLIN, FIRST_LEVEL, listOf(THE_ROGUE), DamageType.Fire),
    DndFrame.Reroll(PLAYER, KnownAction.Id.Cast(GUIDING_BOLT.id), THE_GOBLIN, slot = FIRST_LEVEL, type = DamageType.Fire),
    DndFrame.ApplyMiss(PLAYER, KnownAction.Id.Cast(GUIDING_BOLT.id), THE_GOBLIN, FIRST_LEVEL, DamageType.Fire),
)

/**
 * An Opportunity Attack at a player provoked from its square, and one at a player with no square, since #331 and #334;
 * then the player's reroll of one, since slice A's fix.
 */
private val OPPORTUNITY_ATTACKS: List<DndFrame> = listOf(
    DndFrame.AttackRoll(THE_GOBLIN, KnownAction.Id.Printed(0), PLAYER, opportunity = true, provokedFrom = Square(3, 6)),
    DndFrame.AttackRoll(THE_GOBLIN, KnownAction.Id.Printed(0), PLAYER, opportunity = true),
    DndFrame.Reroll(PLAYER, KnownAction.Id.Printed(0), THE_GOBLIN, opportunity = true, provokedFrom = Square(3, 6)),
)

/** A goblin's hit on the player, as the player is offered Shield against it, since D31a. */
internal val A_HIT_OFFERED: Trigger =
    Trigger.Hit(DndFrame.ApplyHit(THE_GOBLIN, KnownAction.Id.Printed(0), PLAYER, false, Edge.Disadvantage), 14, 12)

/** Shield cast with a level 2 slot, as offered and taken since D31a. */
internal val SHIELD_CAST: Reaction = Reaction.Cast(SHIELD.id, Spell.Level.of(2))

/** The player's Reaction to that hit taken, and a hit let pass by another, since D31a. */
private val REACTING: List<DndFrame> = listOf(DndFrame.React(PLAYER, SHIELD_CAST, A_HIT_OFFERED), DndFrame.LetPass(THE_ROGUE, A_HIT_OFFERED))

/** A goblin's 7 damage to the player, as the player is offered a strike back at it, since D31c1. */
internal val A_DAMAGE_OFFERED: Trigger.Damaged = Trigger.Damaged(PLAYER, THE_GOBLIN, 7)

/** Hellish Rebuke cast with a level 1 slot, as offered and taken since D31c1. */
internal val REBUKE_CAST: Reaction = Reaction.Cast(HELLISH_REBUKE.id, Spell.Level.of(1))

/** The offer of a strike back, the player's taken, and another's let pass, since D31c1. */
private val STRIKING_BACK: List<DndFrame> = listOf(
    DndFrame.OfferReaction(A_DAMAGE_OFFERED), DndFrame.React(PLAYER, REBUKE_CAST, A_DAMAGE_OFFERED),
    DndFrame.LetPass(THE_ROGUE, Trigger.Damaged(THE_ROGUE, PLAYER, 3)),
)

/** A goblin's Magic Missile at the player, as the player is offered Shield against it, since #285. */
internal val A_SPELL_OFFERED: Trigger.Targeted = Trigger.Targeted(PLAYER, THE_GOBLIN, MAGIC_MISSILE.id)

/** Shield cast with a level 1 slot, as offered against a spell and taken since #285. */
internal val SHIELD_AT_A_SPELL: Reaction = Reaction.Cast(SHIELD.id, Spell.Level.of(1))

/**
 * The offer of a ward against a spell, the player's taken, another's let pass, and the goblin's sure action done once
 * they were answered, since #285.
 */
private val WARDING: List<DndFrame> = listOf(
    DndFrame.OfferReaction(A_SPELL_OFFERED), DndFrame.React(PLAYER, SHIELD_AT_A_SPELL, A_SPELL_OFFERED),
    DndFrame.LetPass(THE_ROGUE, Trigger.Targeted(THE_ROGUE, THE_GOBLIN, MAGIC_MISSILE.id)),
    DndFrame.SureDone(THE_GOBLIN, KnownAction.Id.Printed(0), PLAYER),
)

/** The saves left after a target struck back, holding two damage types and a step released before them, since D31c2. */
private val SAVES_LEFT: DndFrame = DndFrame.SavesAgainst(
    PLAYER, MAGIC_MISSILE.id, mapOf(DamageType.Fire to 7, DamageType.Thunder to 2), listOf(THE_GOBLIN, THE_ROGUE),
    listOf(DndFrame.FleeFrom(THE_GOBLIN, PLAYER), DndFrame.CheckCombatEnd),
)

/** The three steps a Luck Point is asked before, each as asked and with what was chosen, since L2. */
internal val ESCAPING_LUCKY = DndFrame.TakeAction(
    PLAYER, TurnChoice.Escape(THE_GOBLIN, ActiveEffect.Source.of("grapple"), Dc.of(11), present = true),
)
internal val CONCENTRATING_LUCKY = DndFrame.ConcentrationSave(PLAYER, Dc.of(12))
internal val SAVING_LUCKY = DndFrame.SavesAgainst(PLAYER, MAGIC_MISSILE.id, mapOf(DamageType.Fire to 7), listOf(THE_GOBLIN), emptyList())

internal val ATTACKING_LUCKY = DndFrame.AttackRoll(PLAYER, KnownAction.Id.Printed(0), THE_GOBLIN)
internal val ATTACKED_LUCKY = DndFrame.AttackRoll(THE_GOBLIN, KnownAction.Id.Printed(0), PLAYER, opportunity = true)

private val LUCKED: List<DndFrame> = listOf(
    ESCAPING_LUCKY.lucked(Luck.Spent), CONCENTRATING_LUCKY.lucked(Luck.Declined), SAVING_LUCKY.lucked(Luck.Spent),
)

/** A spell attack's burst with creatures still to save, as asked about a Luck Point, since #278 S2. */
internal val BURST_LUCKY = DndFrame.Burst(
    THE_GOBLIN, KnownAction.Id.Printed(0), PLAYER, mapOf(DamageType.Cold to 7), listOf(PLAYER, THE_ROGUE), emptyList(),
)

/** The same burst once a creature before them held a Concentration save back and the first's point was spent. */
private val BURSTS: List<DndFrame> = listOf(
    BURST_LUCKY,
    DndFrame.Burst(
        THE_GOBLIN, KnownAction.Id.Printed(0), PLAYER, mapOf(DamageType.Cold to 7), listOf(THE_ROGUE),
        listOf(DndFrame.ConcentrationSave(PLAYER, Dc.of(10))), Luck.Spent,
    ),
)

/** A stat block's save action at its place 2 with foes still to save, as asked about a Luck Point, since #285. */
internal val SAVES_AGAINST_AN_ACTION_LUCKY = DndFrame.SavesAgainstAction(
    THE_GOBLIN, 2, mapOf(DamageType.Lightning to 9), listOf(PLAYER, THE_ROGUE), emptyList(),
)

/** The same saves once a foe before them was offered a Reaction and the first's point was spent. */
private val SAVES_AGAINST_AN_ACTION: List<DndFrame> = listOf(
    SAVES_AGAINST_AN_ACTION_LUCKY,
    DndFrame.SavesAgainstAction(
        THE_GOBLIN, 2, mapOf(DamageType.Lightning to 9, DamageType.Thunder to 0), listOf(THE_ROGUE),
        listOf(DndFrame.ConcentrationSave(PLAYER, Dc.of(10)), DndFrame.CheckCombatEnd), Luck.Spent,
    ),
)

/** An attack roll a Luck Point was spent on, by its attacker or against it by its target, or declined, since L1. */
private val LUCKY_ATTACKS: List<DndFrame> = listOf(
    ATTACKING_LUCKY.lucked(Luck.Spent), ATTACKED_LUCKY.lucked(Luck.Imposed), ATTACKING_LUCKY.lucked(Luck.Declined),
    DndFrame.Reroll(PLAYER, KnownAction.Id.Printed(0), THE_GOBLIN, kept = D20Face.of(12), luck = Luck.Spent),
)

/** The reroll of an Opportunity Attack, marked as one so it spends no second Reaction, since #392. */
private val MARKED_REROLLS: List<DndFrame> = listOf(
    DndFrame.AttackRoll(PLAYER, KnownAction.Id.Printed(0), THE_GOBLIN, opportunity = true, provokedFrom = Square(3, 6), again = true),
)

/**
 * The moment Legendary Actions are taken in after the goblin's turn, since #362 S2, and with the Luck Point its next
 * save's foe chose, since #310, and the turn passing after it.
 */
internal val LEGENDARY_LUCKY = DndFrame.LegendaryMoment(THE_GOBLIN)
private val LEGENDARY_MOMENTS: List<DndFrame> = listOf(LEGENDARY_LUCKY, LEGENDARY_LUCKY.lucked(Luck.Spent), DndFrame.PassTurn)

/** A feature that makes a foe roll again, as offered and taken since D31a2. */
internal val ROLLING_AGAIN: Reaction = Reaction.Feature(Feature.Id(requireNotNull(ContentId.parse("test:feature/second-chance"))))

/** A reroll keeping the higher of its two d20s and what its effects' dice added, since #359. */
private val REROLLS_KEEPING: List<DndFrame> = listOf(
    DndFrame.Reroll(PLAYER, KnownAction.Id.Printed(0), THE_GOBLIN, kept = D20Face.of(14), added = 3),
)

/** A goliath ancestry's feature of the SRD, by the part of its id after `goliath-`. */
fun anAncestry(giant: String): Feature.Id = Feature.Id(requireNotNull(ContentId.parse("srd52:feature/goliath-$giant-giant-ancestry")))

/** A hit with features riding it, the attacker still choosing, and one it has settled on, since #310's hit offer. */
val RIDDEN_HITS: List<DndFrame> = listOf(
    DndFrame.ApplyHit(PLAYER, A_DAGGER, THE_GOBLIN, false, Edge.None, riding = listOf(anAncestry("fire"), anAncestry("hill"))),
    DndFrame.ApplyHit(PLAYER, A_DAGGER, THE_GOBLIN, true, Edge.Advantage, riding = listOf(anAncestry("frost")), settled = true),
)

/** Uncanny Dodge, as the rogue takes it. */
val UNCANNY_DODGE: Reaction = Reaction.Feature(Feature.Id(requireNotNull(ContentId.parse("srd52:feature/uncanny-dodge"))))

/** The goblin's scimitar hitting the rogue for 6 Slashing and a mark's 3 Force, rolled before either is dealt, since #310. */
internal val A_HIT_ROLLED: Trigger.DamageRolled = Trigger.DamageRolled(
    THE_ROGUE, THE_GOBLIN, listOf(Trigger.DamageRolled.Part(DamageType.Slashing, 6), Trigger.DamageRolled.Part(DamageType.Force, 3)),
    DndFrame.ApplyHit(THE_GOBLIN, KnownAction.Id.Printed(0), THE_ROGUE, true, Edge.Advantage),
)

/** A hit's damage rolled offered to be dodged, dodged and let pass. */
private val DODGING: List<DndFrame> = listOf(
    DndFrame.OfferReaction(A_HIT_ROLLED), DndFrame.React(THE_ROGUE, UNCANNY_DODGE, A_HIT_ROLLED), DndFrame.LetPass(THE_ROGUE, A_HIT_ROLLED),
)

/**
 * Every step the rules run, then those added since, and every alternative one holds, every edge among them, every
 * kind of origin pick, and preparing spells for each reason, as one more and in place of another.
 */
val EVERY_FRAME: List<DndFrame> =
    EVERY_FRAME_AS_FIRST_SAVED + listOf(
        DndFrame.SwapInitiative(PLAYER, THE_ROGUE), DndFrame.KeepPlace,
        DndFrame.Attune(srdItem("ring-of-protection"), DndFrame.GearAtRest(1)),
        DndFrame.Unattune(srdItem("ring-of-protection"), DndFrame.GearAtRest(2)),
        DndFrame.ChangeSheet(A_HERO_NAMED.sheet, SheetChange.Name("Bram the Bold")),
    ) + EVERY_FRAME_OF_EVERY_NAME + DndFrame.ChangeSheet(A_HERO_BEING_MADE.sheet, SheetChange.ChooseOriginPicks("origin", EVERY_ORIGIN_PICK)) +
        Spell.Resolution.Save.OnFail.Commanded.Command.entries.map { DndFrame.GiveCommand(PLAYER, MAGIC_MISSILE.id, THE_GOBLIN, it) } +
        DndFrame.TakeForm(PLAYER, ActiveEffect.Source.of("spell:srd52:spell/polymorph"), THE_GOBLIN, srdMonster("frog")) +
        DndFrame.Hinder(PLAYER, ActiveEffect.Source.of("spell:srd52:spell/hex"), THE_GOBLIN, Ability.Charisma) +
        DndFrame.ChooseReadTargets(PLAYER, A_SCROLL, listOf(THE_GOBLIN)) + DndFrame.ReadAt(PLAYER, A_SCROLL, listOf(THE_GOBLIN, THE_GOBLIN)) +
        DndFrame.UsedUp(PLAYER, A_SCROLL) + DndFrame.FleeFrom(THE_GOBLIN, PLAYER) + LEAPING_FRAMES + TYPED_FRAMES + OPPORTUNITY_ATTACKS +
        REROLLS_KEEPING + REACTING + STRIKING_BACK + SAVES_LEFT + DndFrame.React(PLAYER, ROLLING_AGAIN, A_HIT_OFFERED) + LUCKED + LUCKY_ATTACKS +
        DndFrame.PrepareStep.Reason.entries.map { DndFrame.PrepareStep(PLAYER, it) } +
        DndFrame.PreparePick(PLAYER, DndFrame.PrepareStep.Reason.Levelled, MAGIC_MISSILE.id, null) +
        DndFrame.PreparePick(PLAYER, DndFrame.PrepareStep.Reason.LongRest, MAGIC_MISSILE.id, GUIDING_BOLT.id) +
        DndFrame.PrepareReplace(PLAYER, GUIDING_BOLT.id) +
        MARKED_REROLLS + BURSTS +
        DndFrame.CastBetween(PLAYER, CURE_WOUNDS.id, ritual = false, THE_ROGUE) + DndFrame.CastBetween(THE_ROGUE, MAGE_ARMOR.id, ritual = true, PLAYER) +
        LEGENDARY_MOMENTS +
        DndFrame.GiveCondition(PLAYER, MAGIC_MISSILE.id, THE_GOBLIN, Condition.Deafened) +
        DndFrame.BuildStep(PLAYER, listOf(skills(Skill.Insight)), DndFrame.BuildStep.HitPointsPick.Roll) +
        // A move by the shorter way the player chose, since #416.
        DndFrame.Move(PLAYER, Square(3, 6), shorter = true) + SAVES_AGAINST_AN_ACTION + WARDING + RIDDEN_HITS + DODGING +
        DndFrame.Guide(PLAYER, MAGIC_MISSILE.id, THE_ROGUE, Skill.SleightOfHand)
