package com.yonatankarp.reroll.dnd.save

import com.yonatankarp.reroll.dnd.ability.Ability
import com.yonatankarp.reroll.dnd.ability.Skill
import com.yonatankarp.reroll.dnd.action.KnownAction
import com.yonatankarp.reroll.dnd.character.CLERIC
import com.yonatankarp.reroll.dnd.character.CharacterClass
import com.yonatankarp.reroll.dnd.character.FIGHTER
import com.yonatankarp.reroll.dnd.character.LIFE_DOMAIN
import com.yonatankarp.reroll.dnd.character.OriginPick
import com.yonatankarp.reroll.dnd.character.Pick
import com.yonatankarp.reroll.dnd.character.TAKING_PACT_OF_THE_TOME
import com.yonatankarp.reroll.dnd.character.TOME_CANTRIPS
import com.yonatankarp.reroll.dnd.character.WOOD_ELF
import com.yonatankarp.reroll.dnd.character.feats
import com.yonatankarp.reroll.dnd.character.increase
import com.yonatankarp.reroll.dnd.character.skills
import com.yonatankarp.reroll.dnd.character.srdItem
import com.yonatankarp.reroll.dnd.character.srdMonster
import com.yonatankarp.reroll.dnd.check.Dc
import com.yonatankarp.reroll.dnd.condition.Condition
import com.yonatankarp.reroll.dnd.damage.DamageType
import com.yonatankarp.reroll.dnd.dice.D20Face
import com.yonatankarp.reroll.dnd.dice.DiceExpression
import com.yonatankarp.reroll.dnd.dice.Edge
import com.yonatankarp.reroll.dnd.disease.Disease
import com.yonatankarp.reroll.dnd.feature.ABILITY_SCORE_IMPROVEMENT
import com.yonatankarp.reroll.dnd.feature.ALERT
import com.yonatankarp.reroll.dnd.feature.DEFENSE
import com.yonatankarp.reroll.dnd.feature.DIVINE_ORDER
import com.yonatankarp.reroll.dnd.feature.GENERAL_FEATS
import com.yonatankarp.reroll.dnd.feature.Passive
import com.yonatankarp.reroll.dnd.feature.SECOND_WIND
import com.yonatankarp.reroll.dnd.feature.THAUMATURGE
import com.yonatankarp.reroll.dnd.feature.TWO_WEAPON_FIGHTING
import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.dnd.grid.ground.Terrain
import com.yonatankarp.reroll.dnd.health.Wounds
import com.yonatankarp.reroll.dnd.progression.Level
import com.yonatankarp.reroll.dnd.spellcasting.CURE_WOUNDS
import com.yonatankarp.reroll.dnd.spellcasting.GUIDING_BOLT
import com.yonatankarp.reroll.dnd.spellcasting.MAGE_ARMOR
import com.yonatankarp.reroll.dnd.spellcasting.MAGIC_MISSILE
import com.yonatankarp.reroll.dnd.spellcasting.RAY_OF_FROST
import com.yonatankarp.reroll.dnd.spellcasting.Spell
import com.yonatankarp.reroll.dnd.state.ActiveEffect
import com.yonatankarp.reroll.dnd.system.AimArea
import com.yonatankarp.reroll.dnd.system.CastOn
import com.yonatankarp.reroll.dnd.system.ChooseCharacter
import com.yonatankarp.reroll.dnd.system.ChooseCommand
import com.yonatankarp.reroll.dnd.system.ChooseCondition
import com.yonatankarp.reroll.dnd.system.ChooseForm
import com.yonatankarp.reroll.dnd.system.ChooseHindrance
import com.yonatankarp.reroll.dnd.system.ChooseLeap
import com.yonatankarp.reroll.dnd.system.ChooseOrbType
import com.yonatankarp.reroll.dnd.system.ChooseRetarget
import com.yonatankarp.reroll.dnd.system.DndEffect
import com.yonatankarp.reroll.dnd.system.DndFrame
import com.yonatankarp.reroll.dnd.system.DndResume
import com.yonatankarp.reroll.dnd.system.GearChoice
import com.yonatankarp.reroll.dnd.system.HitOffer
import com.yonatankarp.reroll.dnd.system.HitPointsChoice
import com.yonatankarp.reroll.dnd.system.InitiativeSwap
import com.yonatankarp.reroll.dnd.system.LevelChoice
import com.yonatankarp.reroll.dnd.system.Luck
import com.yonatankarp.reroll.dnd.system.LuckOffer
import com.yonatankarp.reroll.dnd.system.MissedAttack
import com.yonatankarp.reroll.dnd.system.MoveTo
import com.yonatankarp.reroll.dnd.system.PickTargets
import com.yonatankarp.reroll.dnd.system.Picking
import com.yonatankarp.reroll.dnd.system.PrepareChoice
import com.yonatankarp.reroll.dnd.system.ReactionOffer
import com.yonatankarp.reroll.dnd.system.SRD_CLERIC
import com.yonatankarp.reroll.dnd.system.SRD_FIGHTER
import com.yonatankarp.reroll.dnd.system.ShopChoice
import com.yonatankarp.reroll.dnd.system.ShortRestChoice
import com.yonatankarp.reroll.dnd.system.TurnChoice
import com.yonatankarp.reroll.dnd.system.TurnOf
import com.yonatankarp.reroll.dnd.system.Walk
import com.yonatankarp.reroll.dnd.treasure.Coins
import com.yonatankarp.reroll.kernel.actor.ActorId

// One of every question the D&D rules ask, of every turn choice and pick they offer, and of every effect a story makes
// them do: it says nothing a run could play, only what a save can hold.

private val PLAYER = ActorId.PLAYER

private val A_DAGGER = KnownAction.Id.Wielded(srdItem("dagger"))

private val FIRST_LEVEL = Spell.Level.of(1)

private val AT_SEVEN_HP = TurnChoice.Use.Looks.HitPoints(7)

private val BLOODIED = TurnChoice.Use.Looks.Hurt(Wounds.Bloodied)

/** Every choice a creature can make of its turn, and every alternative one holds. */
val EVERY_TURN_CHOICE: List<TurnChoice> = listOf(
    TurnChoice.Pass,
    TurnChoice.DeathSave,
    TurnChoice.Move(25),
    TurnChoice.StandUp(15),
    TurnChoice.Dash(30, TurnChoice.Spending.Action),
    TurnChoice.Disengage(TurnChoice.Spending.BonusAction),
    TurnChoice.Dodge(TurnChoice.Spending.BonusAction),
    TurnChoice.Hide(TurnChoice.Spending.Action),
    TurnChoice.Search,
    TurnChoice.Study(THE_GOBLIN, Skill.Nature),
    TurnChoice.HelpAttack(THE_GOBLIN),
    TurnChoice.HelpCheck(THE_ROGUE),
    TurnChoice.Shake(THE_ROGUE),
    TurnChoice.Stabilise(THE_ROGUE),
    TurnChoice.PickUp(0, srdItem("javelin")),
    TurnChoice.Grapple(THE_GOBLIN, Dc.of(12)),
    TurnChoice.Shove(THE_GOBLIN, TurnChoice.Shove.How.Away, Dc.of(12)),
    TurnChoice.Escape(THE_GOBLIN, ActiveEffect.Source.of("grapple"), Dc.of(11), present = true),
    TurnChoice.OffHand(A_DAGGER, THE_GOBLIN, BLOODIED, nick = true),
    TurnChoice.Flee(2),
    TurnChoice.Drink(THE_ROGUE, srdItem("potion-of-healing"), "Potion of Healing"),
    TurnChoice.UseFeature(PLAYER, SECOND_WIND.id, 0, "Second Wind"),
    TurnChoice.UseFeature(PLAYER, SECOND_WIND.id, 1, "Second Wind", TurnChoice.UseFeature.Aim.At(THE_ROGUE, AT_SEVEN_HP)),
    TurnChoice.UseFeature(PLAYER, SECOND_WIND.id, 2, "Second Wind", TurnChoice.UseFeature.Aim.Choose(3)),
    TurnChoice.Use(A_DAGGER, THE_GOBLIN, AT_SEVEN_HP),
    TurnChoice.Use(KnownAction.Id.Cast(GUIDING_BOLT.id), THE_GOBLIN, BLOODIED, FIRST_LEVEL),
    TurnChoice.Cast(GUIDING_BOLT.id, TurnChoice.Cast.Aim.At(THE_GOBLIN, AT_SEVEN_HP), FIRST_LEVEL),
    TurnChoice.Cast(MAGIC_MISSILE.id, TurnChoice.Cast.Aim.Choose(Spell.Targets.Darts(3))),
    TurnChoice.Cast(MAGIC_MISSILE.id, TurnChoice.Cast.Aim.Choose(Spell.Targets.Creatures(2))),
    TurnChoice.Cast(MAGIC_MISSILE.id, TurnChoice.Cast.Aim.LowestHitPoints),
    TurnChoice.Cast(MAGIC_MISSILE.id, TurnChoice.Cast.Aim.Area),
)

/** Every pick a level's choice offers. */
val EVERY_PICK: List<Pick> = listOf(
    Pick.Subclass(LIFE_DOMAIN),
    Pick.LearnedSpell(GUIDING_BOLT),
    Pick.Proficiency(Skill.Medicine),
    Pick.Expertise(Skill.Stealth),
    Pick.Mastery(srdItem("dagger")),
    Pick.FightingStyle(DEFENSE),
    Pick.Variant(THAUMATURGE),
)

/** Every pick an origin choice offers. */
val EVERY_ORIGIN_PICK: List<OriginPick> = listOf(
    OriginPick.Proficiency(Skill.Perception),
    OriginPick.Lineage(WOOD_ELF),
    OriginPick.OriginFeat(ALERT),
    OriginPick.SpellAbility(Ability.Intelligence),
)

/** Every choice a class asks at a level. */
val EVERY_CLASS_CHOICE: List<CharacterClass.Choice> = listOf(
    CharacterClass.Choice.Subclass,
    CharacterClass.Choice.Cantrips(2),
    CharacterClass.Choice.Spells(4),
    CharacterClass.Choice.Skills(2, listOf(Skill.History, Skill.Insight)),
    CharacterClass.Choice.Expertise(1, listOf(Skill.Stealth)),
    CharacterClass.Choice.WeaponMastery(3),
    CharacterClass.Choice.FightingStyle(listOf(DEFENSE, TWO_WEAPON_FIGHTING)),
    CharacterClass.Choice.Variant(DIVINE_ORDER),
)

/**
 * The questions asked since the first golden save: an invocation, Primal Order with what the Magician asks, and the
 * Book of Shadows' cantrips, each offering an invocation and a cantrip.
 */
val RESUMES_ASKED_SINCE: List<DndResume> = listOf(TWO_INVOCATIONS, PRIMAL_ORDER_ASKING, TOME_CANTRIPS).map { choice ->
    LevelChoice(
        PLAYER, listOf(skills(Skill.Insight)), Level.of(1), choice,
        listOf(Pick.Invocation(TAKING_PACT_OF_THE_TOME), Pick.LearnedSpell(RAY_OF_FROST)),
    )
}

/** An area aimed: the goblin caught on one square and nobody on the other. */
private val AIMED = anAim(listOf(THE_GOBLIN))

private fun anAim(caught: List<ActorId>) = AimArea(
    PLAYER, MAGIC_MISSILE.id, FIRST_LEVEL, listOf(AimArea.Aim(Square(4, 4), caught), AimArea.Aim(Square(5, 4), emptyList())),
)

// Every question the rules asked when the first golden save was written.
private val RESUMES_FIRST_SAVED: List<DndResume> = listOf(
    GearChoice(
        THE_GEAR_STEP,
        listOf(GearChoice.Change.Equip(srdItem("shortbow"), "Shortbow"), GearChoice.Change.Stow(srdItem("shield"), "Shield")),
    ),
    GearChoice(DndFrame.GearAtRest(2), emptyList()),
    ShortRestChoice(CharacterClass.HitDie.D8, gear = true, A_REST_START),
    ShortRestChoice(null, gear = false, A_REST_START),
    ChooseCharacter(listOf(SRD_CLERIC, SRD_FIGHTER), listOf(CLERIC, FIGHTER)),
) + EVERY_CLASS_CHOICE.mapIndexed { nth, choice ->
    LevelChoice(PLAYER, listOf(skills(Skill.Insight)), Level.of(3), choice, EVERY_PICK, nth)
} + listOf(
    AIMED,
    AimArea(PLAYER, MAGIC_MISSILE.id, null, emptyList()),
    TurnOf(PLAYER, EVERY_TURN_CHOICE),
    A_HERO_BEING_MADE,
    ShopChoice(
        THE_SHOP_STEP,
        listOf(ShopChoice.Offer(srdItem("dagger"), "Dagger", Coins.of(135))),
        listOf(ShopChoice.Offer(srdItem("mace"), "Mace", Coins.of(250))),
    ),
    MoveTo(
        PLAYER,
        listOf(
            Walk(requireNotNull(Terrain.Reach.parse(Square(3, 6), 10, listOf(Square(2, 6), Square(3, 6)))), emptyList()),
            Walk(requireNotNull(Terrain.Reach.parse(Square(4, 6), 15, listOf(Square(4, 6)))), listOf(Walk.Dragged(THE_GOBLIN, Square(5, 6)))),
        ),
    ),
    PickTargets(PLAYER, Picking.OfSpell(MAGIC_MISSILE.id, FIRST_LEVEL), listOf(PickTargets.Candidate(THE_GOBLIN, 7)), 3, true, listOf(THE_GOBLIN)),
    PickTargets(PLAYER, Picking.OfFeature(SECOND_WIND.id, 1, "Second Wind"), emptyList(), 1, false, emptyList()),
    MissedAttack(PLAYER, A_DAGGER, THE_GOBLIN),
    MissedAttack(PLAYER, KnownAction.Id.Cast(GUIDING_BOLT.id), THE_GOBLIN, withoutModifier = true, slot = FIRST_LEVEL),
)

/** Gear at rest offering to attune to one magic item and to end the attunement to another, asked since the first golden save. */
private val ATTUNING = GearChoice(
    DndFrame.GearAtRest(1),
    listOf(
        GearChoice.Change.Attune(srdItem("ring-of-protection"), "Ring of Protection"),
        GearChoice.Change.Unattune(srdItem("cloak-of-protection"), "Cloak of Protection"),
    ),
)

/** A turn offering to extend what a feature left, asked since the first golden save. */
private val EXTENDING = TurnOf(PLAYER, listOf(TurnChoice.Extend(PLAYER, SECOND_WIND.id, 1, "Second Wind"), TurnChoice.Pass))

/** A turn offering to cast a spell without a slot, asked since the first golden save. */
private val CASTING_FREELY =
    TurnOf(PLAYER, listOf(TurnChoice.Cast(GUIDING_BOLT.id, TurnChoice.Cast.Aim.At(THE_GOBLIN, AT_SEVEN_HP), free = true), TurnChoice.Pass))

/** A turn offering to light a torch carried and to put a light out, asked since the first golden save. */
private val LIGHTING = TurnOf(PLAYER, listOf(TurnChoice.LightUp(A_TORCH, "Torch", TORCHLIGHT), TurnChoice.Douse, TurnChoice.Pass))

/** A turn offering to throw a vial at the goblin, asked since items were first used on a turn. */
private val THROWING = TurnOf(
    PLAYER,
    listOf(TurnChoice.UseItem(PLAYER, A_STINGING_VIAL, "Stinging Vial", TurnChoice.Cast.Aim.At(THE_GOBLIN, AT_SEVEN_HP)), TurnChoice.Pass),
)

/** A turn offering to move a mark, asked since the first golden save. */
private val SMASHING = TurnOf(PLAYER, listOf(TurnChoice.Smash(A_DAGGER, A_CRATE.id), TurnChoice.Pass))

/** A turn offering to open, shut and force a door. */
private val DOORS = TurnOf(
    PLAYER,
    TurnChoice.Door.How.entries.map { TurnChoice.Door(A_DOOR.id, it) } + TurnChoice.Pass,
)

private val MOVING_A_MARK = TurnOf(PLAYER, listOf(TurnChoice.MoveMark(GUIDING_BOLT.id, THE_GOBLIN, AT_SEVEN_HP), TurnChoice.Pass))

/** A turn offering to break free of what holds the creature, asked since the first golden save. */
private val BREAKING_FREE = TurnOf(
    PLAYER,
    listOf(TurnChoice.BreakFree(THE_GOBLIN, ActiveEffect.Source.of("spell:srd52:spell/entangle"), Skill.Athletics, Dc.of(13)), TurnChoice.Pass),
)

/** A turn offering to read a Spell Scroll, each way its darts may go, and where they go, asked since the first golden save. */
private val READING = listOf(
    TurnOf(
        PLAYER,
        listOf(
            TurnChoice.Read(A_SCROLL, "Spell Scroll (Magic Missile)", TurnChoice.Cast.Aim.At(THE_GOBLIN, AT_SEVEN_HP)),
            TurnChoice.Read(A_SCROLL, "Spell Scroll (Magic Missile)", TurnChoice.Cast.Aim.Choose(Spell.Targets.Darts(3))),
            TurnChoice.Read(A_SCROLL, "Spell Scroll (Magic Missile)", TurnChoice.Cast.Aim.LowestHitPoints),
            TurnChoice.Pass,
        ),
    ),
    PickTargets(PLAYER, Picking.OfScroll(A_SCROLL), listOf(PickTargets.Candidate(THE_GOBLIN, 7)), 3, true, listOf(THE_GOBLIN)),
)

/** A choice of skills and one of Expertise under the ids their classes write, asked by those ids since the first golden save. */
private val WRITTEN_IDS = listOf(
    CharacterClass.Choice.Skills(1, listOf(Skill.Insight), "primal-knowledge"),
    CharacterClass.Choice.Expertise(1, listOf(Skill.Arcana), "scholar"),
).map { LevelChoice(PLAYER, emptyList(), Level.of(2), it, EVERY_PICK, 0) }

/** A level's general feat and Ability Score Improvement's second increase, asked since the feats a level asks. */
val LEVEL_FEATS: List<DndResume> = listOf(
    LevelChoice(PLAYER, emptyList(), Level.of(4), CharacterClass.Choice.GeneralFeat(GENERAL_FEATS), GENERAL_FEATS.map(Pick::GeneralFeat)),
    LevelChoice(
        PLAYER, listOf(feats(ABILITY_SCORE_IMPROVEMENT), increase(Ability.Strength to 1)), Level.of(4),
        CharacterClass.Choice.AbilityIncrease(ABILITY_SCORE_IMPROVEMENT), listOf(Ability.Dexterity, Ability.Wisdom).map(Pick::Increase), 1,
    ),
)

/**
 * Every question the rules ask, then those added since the first golden save, and every alternative one holds, every
 * hit die and every look of a hurt foe among them, an attack on an object, each way of asking what to prepare, and the
 * form a failed save leaves its caster to pick.
 */
val EVERY_RESUME: List<DndResume> =
    RESUMES_FIRST_SAVED + InitiativeSwap(PLAYER, listOf(THE_ROGUE, THE_GOBLIN)) + RESUMES_ASKED_SINCE + EXTENDING + ATTUNING +
        EVERY_RESUME_OF_EVERY_NAME + CASTING_FREELY +
        ChooseCommand(PLAYER, MAGIC_MISSILE.id, THE_GOBLIN, Spell.Resolution.Save.OnFail.Commanded.Command.entries) +
        ChooseHindrance(PLAYER, ActiveEffect.Source.of("spell:srd52:spell/hex"), THE_GOBLIN, Ability.entries) + MOVING_A_MARK +
        BREAKING_FREE + READING + WRITTEN_IDS +
        MissedAttack(PLAYER, KnownAction.Id.Cast(GUIDING_BOLT.id), THE_GOBLIN, slot = FIRST_LEVEL, leapt = listOf(THE_ROGUE)) +
        MissedAttack(PLAYER, KnownAction.Id.Cast(GUIDING_BOLT.id), THE_GOBLIN, slot = FIRST_LEVEL, type = DamageType.Cold) +
        ChooseOrbType(PLAYER, KnownAction.Id.Cast(GUIDING_BOLT.id), THE_GOBLIN, FIRST_LEVEL, DamageType.entries) +
        ChooseLeap(PLAYER, KnownAction.Id.Cast(GUIDING_BOLT.id), FIRST_LEVEL, listOf(THE_GOBLIN), DamageType.Poison, listOf(THE_ROGUE, PLAYER)) +
        MissedAttack(PLAYER, KnownAction.Id.Printed(0), THE_GOBLIN, opportunity = true, provokedFrom = Square(3, 6)) +
        MissedAttack(PLAYER, A_DAGGER, THE_GOBLIN, kept = D20Face.of(14), added = 3) +
        SMASHING + DOORS + LIGHTING +
        ChooseRetarget(PLAYER, KnownAction.Id.Cast(GUIDING_BOLT.id), FIRST_LEVEL, DamageType.Fire, true, listOf(THE_GOBLIN, THE_ROGUE)) +
        ReactionOffer(PLAYER, A_HIT_OFFERED, listOf(SHIELD_CAST)) + ReactionOffer(PLAYER, A_DAMAGE_OFFERED, listOf(REBUKE_CAST)) +
        ReactionOffer(PLAYER, A_HIT_OFFERED, listOf(SHIELD_CAST, ROLLING_AGAIN)) +
        LuckOffer(PLAYER, Passive.Lucky.Test.Check, ESCAPING_LUCKY, 3) + LuckOffer(PLAYER, Passive.Lucky.Test.Save, CONCENTRATING_LUCKY, 2) +
        LuckOffer(THE_ROGUE, Passive.Lucky.Test.Save, SAVING_LUCKY, 1) +
        LuckOffer(PLAYER, Passive.Lucky.Test.Attack, ATTACKING_LUCKY, 3) + LuckOffer(PLAYER, Passive.Lucky.Test.Attacked, ATTACKED_LUCKY, 1) +
        MissedAttack(PLAYER, A_DAGGER, THE_GOBLIN, kept = D20Face.of(9), luck = Luck.Spent) +
        listOf(PrepareChoice.Mode.Fill, PrepareChoice.Mode.Change, PrepareChoice.Mode.Replace(GUIDING_BOLT.id)).map { PrepareChoice(PLAYER, it) } +
        CastOn(PLAYER, CURE_WOUNDS.id, ritual = false, listOf(PLAYER, THE_ROGUE)) + CastOn(THE_ROGUE, MAGE_ARMOR.id, ritual = true, listOf(PLAYER)) +
        ChooseCondition(PLAYER, MAGIC_MISSILE.id, THE_GOBLIN, listOf(Condition.Blinded, Condition.Deafened)) +
        LuckOffer(PLAYER, Passive.Lucky.Test.Save, LEGENDARY_LUCKY, 3) +
        LuckOffer(PLAYER, Passive.Lucky.Test.Save, BURST_LUCKY, 2) +
        // Added last, so no question before them is numbered anew.
        ChooseForm(PLAYER, ActiveEffect.Source.of("spell:srd52:spell/polymorph"), THE_GOBLIN, listOf("frog", "rat").map(::srdMonster)) +
        HitPointsChoice(PLAYER, listOf(skills(Skill.Insight))) +
        LuckOffer(PLAYER, Passive.Lucky.Test.Save, SAVES_AGAINST_AN_ACTION_LUCKY, 2) +
        ReactionOffer(PLAYER, A_SPELL_OFFERED, listOf(SHIELD_AT_A_SPELL)) + LEVEL_FEATS +
        // The features a hit offers its attacker, one already riding it, since #310.
        HitOffer(PLAYER, DndFrame.ApplyHit(PLAYER, A_DAGGER, THE_GOBLIN, false, Edge.None, riding = listOf(anAncestry("fire"))), listOf(anAncestry("hill"), anAncestry("frost"))) +
        // A hit's damage rolled offered to be dodged, since #310.
        ReactionOffer(THE_ROGUE, A_HIT_ROLLED, listOf(UNCANNY_DODGE)) + THROWING

/** Every effect a story could make the rules do when the first golden save was written. */
val EVERY_EFFECT_AS_FIRST_SAVED: List<DndEffect> = listOf(
    DndEffect.GrantInspiration,
    DndEffect.Treasure(Coins.of(1000), listOf(srdItem("rope")), Coins.of(15000)),
    DndEffect.SpendGold(Coins.of(500)),
    DndEffect.VisitShop(A_SHOP),
    DndEffect.ShortRest,
    DndEffect.LongRest,
    DndEffect.Surprise(com.yonatankarp.reroll.dnd.state.Actor.Side.Enemy),
    DndEffect.AwardXp(150),
    DndEffect.LevelUp,
    DndEffect.Drink(srdItem("potion-of-healing")),
)

/**
 * Every effect a story can make the rules do, then those added since the first golden save: a change of gear, a
 * trap's damage with rolled hits and a save, and a hazard's with fixed hits and none, an environment for hours and
 * minutes, a gift granted, the player exposed to a disease, and a fear left on the party for its next fight, then the
 * ally set apart from the party and brought back.
 */
val EVERY_EFFECT_OF_A_STORY: List<DndEffect> = EVERY_EFFECT_AS_FIRST_SAVED + listOf(
    DndEffect.ChangeGear(GearChoice.Change.Attune(srdItem("ring-of-protection"), "Ring of Protection")),
    DndEffect.ChangeGear(GearChoice.Change.Stow(srdItem("shield"), "Shield")),
    DndEffect.SceneDamage(
        DiceExpression.of("4d6"), 0, DndEffect.SceneDamage.Hits.Rolled(1, 3), DamageType.Poison, DndEffect.SceneDamage.Whom.Player,
        DndEffect.SceneDamage.Save(Ability.Dexterity, Dc.of(15), half = false),
    ),
    DndEffect.SceneDamage(
        DiceExpression.of("5d8"), -1, DndEffect.SceneDamage.Hits.Fixed(2), DamageType.Force, DndEffect.SceneDamage.Whom.Party, null,
    ),
    DndEffect.Environment(listOf(EXTREME_COLD, THIN_ICE), hours = 2, minutes = 30),
    DndEffect.GrantOption(A_GIFT),
    DndEffect.Contagion(A_DISEASE.id, DndEffect.Contagion.Who.Player),
    DndEffect.Contagion(A_DISEASE.id, DndEffect.Contagion.Who.Party, Disease.Save(Ability.Constitution, Dc.of(10))),
    DndEffect.StoryCondition(
        Condition.Frightened, GOBLIN_WARRIORS, DndEffect.Contagion.Who.Party, Disease.Save(Ability.Wisdom, Dc.of(15)), rounds = 10,
        repeats = ActiveEffect.RepeatedSave(Ability.Wisdom, Dc.of(15)),
    ),
    DndEffect.CastBetween(PLAYER, CURE_WOUNDS.id, ritual = false),
    DndEffect.CastBetween(THE_ROGUE, MAGE_ARMOR.id, ritual = true),
    DndEffect.Douse(PLAYER),
    DndEffect.SetApart(THE_ROGUE),
    DndEffect.Rejoin(THE_ROGUE),
    DndEffect.Approval(-2),
)

/** Every question as the first golden save held them, when an area's squares kept only words for whom they caught. */
val EVERY_RESUME_AS_FIRST_SAVED: List<DndResume> = RESUMES_FIRST_SAVED.map { if (it == AIMED) anAim(emptyList()) else it }
