package com.yonatankarp.reroll.dnd.save

import com.yonatankarp.reroll.dnd.ability.Ability
import com.yonatankarp.reroll.dnd.ability.Skill
import com.yonatankarp.reroll.dnd.action.Deed
import com.yonatankarp.reroll.dnd.action.KnownAction
import com.yonatankarp.reroll.dnd.character.CharacterBuild
import com.yonatankarp.reroll.dnd.character.TAKING_ELDRITCH_MIND
import com.yonatankarp.reroll.dnd.character.TAKING_PACT_OF_THE_TOME
import com.yonatankarp.reroll.dnd.character.level
import com.yonatankarp.reroll.dnd.character.srdItem
import com.yonatankarp.reroll.dnd.check.Dc
import com.yonatankarp.reroll.dnd.condition.Condition
import com.yonatankarp.reroll.dnd.damage.DamageType
import com.yonatankarp.reroll.dnd.dice.D20Face
import com.yonatankarp.reroll.dnd.dice.DiceExpression
import com.yonatankarp.reroll.dnd.dice.RollBonus
import com.yonatankarp.reroll.dnd.difficulty.PartyShare
import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.dnd.grid.battlemap.MapObject
import com.yonatankarp.reroll.dnd.rest.Rest
import com.yonatankarp.reroll.dnd.shop.Merchant
import com.yonatankarp.reroll.dnd.spellcasting.BANE
import com.yonatankarp.reroll.dnd.spellcasting.GUIDING_BOLT
import com.yonatankarp.reroll.dnd.spellcasting.MAGIC_MISSILE
import com.yonatankarp.reroll.dnd.spellcasting.SHIELD
import com.yonatankarp.reroll.dnd.state.ActiveEffect
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.AttackOutcome
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.dnd.state.Modifier
import com.yonatankarp.reroll.dnd.state.PendingCondition
import com.yonatankarp.reroll.dnd.state.Retreat
import com.yonatankarp.reroll.dnd.system.SRD_CLERIC
import com.yonatankarp.reroll.dnd.treasure.Coins
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.dnd.state.DndEvent.RollReported.Against.Check.Made as CheckMade

// One of every D&D event, and of every alternative an event holds: it says nothing a run could play, only what a
// save can hold.

// The cleric's gear as the golden saves wrote it, before the pregen carried its Holy Symbol.
private val CLERIC_GEAR_AS_SAVED = listOf("mace", "shortbow", "scale-mail", "shield").map(::srdItem)

private val PLAYER = ActorId.PLAYER

private val HOLD_PERSON = EVERY_EFFECT.first()

private val RAGING = EVERY_EFFECT_ADDED_SINCE.first { it.lasts == ActiveEffect.Lasts.UntilCastersNextTurnEnds }

/**
 * The rearguard as the party ran from it: the goblin standing hurt, with Temporary Hit Points, a use spent, a Blinded
 * lingering three hours and a level of Exhaustion, and the chief still to arrive.
 */
private val THE_RETREAT = Retreat(
    mapOf(
        THE_GOBLIN to Retreat.Foe(
            3, 2, Actor.Spent(mapOf(Actor.Resource.of("monster:srd52:monster/goblin-warrior:1") to 1)),
            EVERY_EFFECT_ADDED_SINCE.filter { it.lingers is ActiveEffect.Lingers.Hours }, Actor.Exhaustion.of(1),
        ),
    ),
    setOf(ActorId("rearguard:chief-1")),
)

/** Every D&D event, in the order they are declared, as the first golden save held them. */
val EVERY_EVENT_AS_FIRST_SAVED: List<DndEvent> = listOf(
    DndEvent.Damaged(PLAYER, 9, critical = true, massive = false),
    DndEvent.Healed(PLAYER, 4),
    DndEvent.TempHpGained(PLAYER, 3),
    DndEvent.DeathSaveRolled(PLAYER, D20Face.of(20), 23),
    DndEvent.Stabilized(PLAYER),
    DndEvent.EffectAdded(THE_GOBLIN, HOLD_PERSON),
    DndEvent.EffectEnded(THE_GOBLIN, HOLD_PERSON.source, THE_ROGUE),
    DndEvent.EffectEnded(THE_GOBLIN, HOLD_PERSON.source, null),
    DndEvent.ConcentrationStarted(PLAYER, HOLD_PERSON.source),
    DndEvent.ConcentrationEnded(PLAYER),
    DndEvent.ConditionRemoved(THE_GOBLIN, Condition.Prone),
    DndEvent.ExhaustionChanged(PLAYER, -1),
    DndEvent.ExhaustedToDeath(PLAYER),
    DndEvent.BudgetSpent(PLAYER, Actor.Budget.Part.BonusAction),
    DndEvent.ActionRegained(PLAYER),
    DndEvent.ReactionRegained(PLAYER),
    DndEvent.OncePerTurnUsed(PLAYER, Actor.TurnMark.LightAttack(KnownAction.Id.Printed(1))),
    DndEvent.ResourceSpent(PLAYER, Actor.Resource.of("slot:2"), 1),
    DndEvent.ResourceRestored(PLAYER, Actor.Resource.HitDice, DndEvent.ResourceRestored.Restoring.All),
    DndEvent.ResourceRestored(PLAYER, Actor.Resource.of("second-wind"), DndEvent.ResourceRestored.Restoring.Uses(1)),
    DndEvent.TreasureFound(PLAYER, Coins.of(250), listOf(srdItem("dagger"), srdItem("rope")), listOf(srdItem("rope"))),
    DndEvent.GearChanged(PLAYER, listOf(srdItem("shield"))),
    DndEvent.Traded(PLAYER, Merchant.of("Elmar Barthen"), srdItem("dagger"), Coins.of(200), bought = true, stowed = true),
    DndEvent.Traded(PLAYER, Merchant.of("Elmar Barthen"), srdItem("mace"), Coins.of(250), bought = false, stowed = false),
    DndEvent.ItemUsed(PLAYER, srdItem("potion-of-healing")),
    DndEvent.Rested(PLAYER, Rest.Long, 10, Actor.Spent(mapOf(Actor.Resource.of("channel-divinity") to 1)), 6, 0),
    DndEvent.RestFinished(Rest.Short, 1),
    DndEvent.SurpriseSet(Actor.Side.Party),
    DndEvent.GoldSpent(Coins.of(5)),
    DndEvent.CharacterChosen(PLAYER, SRD_CLERIC.build, CLERIC_GEAR_AS_SAVED, 10),
    DndEvent.CharacterAdvanced(THE_ROGUE, A_WOOD_ELF_THIEF.levels.last(), 27),
    DndEvent.XpAwarded(300),
    DndEvent.InspirationGranted(PLAYER),
    DndEvent.InspirationSpent(PLAYER),
    DndEvent.CombatStarted(
        THE_REARGUARD, listOf(THE_GOBLIN_WARRIOR), listOf(THE_GOBLIN, PLAYER, THE_ROGUE), THE_PLACEMENT, THE_GROUND,
        SOMEWHERE_TO_FLEE, THE_LOOT, PartyShare.of(1.5), THE_PICTURE,
    ),
    DndEvent.CombatStarted(
        THE_REARGUARD, emptyList(), listOf(PLAYER), THE_PLACEMENT, THE_GROUND, SOMEWHERE_TO_FLEE, null, null, null,
    ),
    DndEvent.SquaresSeen(THE_PICTURE.id, setOf(Square(3, 3), Square(3, 4))),
    DndEvent.DamageShareLowered(PartyShare.of(0.7)),
    DndEvent.Moved(PLAYER, Square(3, 6), 10),
    DndEvent.WeaponThrown(THE_ROGUE, srdItem("javelin"), Square(5, 3)),
    DndEvent.ItemPickedUp(THE_ROGUE, 0),
    DndEvent.CombatEnded,
    DndEvent.TurnAdvanced,
    DndEvent.RollReported(PLAYER, D20Face.of(12), 15, DndEvent.RollReported.Against.Check(Dc.of(15))),
    DndEvent.RollReported(THE_GOBLIN, D20Face.of(3), 5, DndEvent.RollReported.Against.Save(Ability.Wisdom, Dc.of(13))),
    DndEvent.RollReported(THE_GOBLIN, D20Face.of(1), 5, DndEvent.RollReported.Against.Attack(PLAYER, 18, AttackOutcome.Miss)),
    DndEvent.RollReported(
        THE_ROGUE, D20Face.of(20), 26, DndEvent.RollReported.Against.Attack(THE_GOBLIN, 15, AttackOutcome.Hit(critical = true)),
    ),
)

/**
 * The events with what they have kept since the first golden save: damage's type, the spell a Reaction cast, the
 * pregen chosen, what a check was made with and for, the action an attack was made with, and the magic items attuned
 * to as the gear changed; and a level taken with two invocations.
 */
val EVERY_EVENT_TOLD_SINCE: List<DndEvent> = listOf(
    DndEvent.GearChanged(PLAYER, listOf(srdItem("shield")), listOf(srdItem("ring-of-protection"), srdItem("cloak-of-protection"))),
    DndEvent.CharacterAdvanced(
        THE_ROGUE,
        level(AN_INVOKING_DRUID, CharacterBuild.Answer.Invocation(TAKING_ELDRITCH_MIND), CharacterBuild.Answer.Invocation(TAKING_PACT_OF_THE_TOME)),
        9,
    ),
    DndEvent.Damaged(PLAYER, 9, critical = true, massive = false, type = DamageType.Necrotic),
    DndEvent.BudgetSpent(PLAYER, Actor.Budget.Part.Reaction, SHIELD.id),
    DndEvent.BudgetSpent(THE_GOBLIN, Actor.Budget.Part.Reaction, place = 2),
    DndEvent.CharacterChosen(PLAYER, SRD_CLERIC.build, CLERIC_GEAR_AS_SAVED, 10, SRD_CLERIC.id, "Dara Wynn"),
    DndEvent.RollReported(
        PLAYER, D20Face.of(12), 15, DndEvent.RollReported.Against.Check(Dc.of(15), CheckMade.WithSkill(Skill.Perception)),
    ),
    DndEvent.RollReported(
        PLAYER, D20Face.of(9), 8, DndEvent.RollReported.Against.Check(Dc.of(10), CheckMade.OfAbility(Ability.Strength)),
    ),
    DndEvent.RollReported(
        PLAYER, D20Face.of(7), 9, DndEvent.RollReported.Against.Check(Dc.of(13), CheckMade.ToEscape(Skill.Acrobatics)),
    ),
    DndEvent.RollReported(
        PLAYER, D20Face.of(14), 16, DndEvent.RollReported.Against.Check(Dc.of(15), CheckMade.ToStudy(Skill.Arcana, THE_GOBLIN)),
    ),
    DndEvent.RollReported(
        THE_GOBLIN, D20Face.of(1), 5, DndEvent.RollReported.Against.Attack(PLAYER, 18, AttackOutcome.Miss, KnownAction.Id.Printed(1)),
    ),
    DndEvent.RollReported(
        PLAYER, D20Face.of(11), 16,
        DndEvent.RollReported.Against.Attack(
            THE_GOBLIN, 15, AttackOutcome.Hit(critical = false), KnownAction.Id.Cast(GUIDING_BOLT.id),
        ),
    ),
)

/**
 * The events added since the first golden save: two creatures trading places in the Initiative order, a Rage
 * extended, a command's halt ended, Hit Points lowered to a maximum that fell, damage with the Death Saving Throws
 * it left, damage Undead Fortitude held off, a hold that ran out, a Rage narrowed to the turn it started, the party put in two environmental effects,
 * a supernatural gift granted, a tool missing, three hours passing, a disease caught, fought and cured, a Long
 * Rest a disease hampered, the thief's ordeal eased to 3 and the thief revived with 2 Hit Points, a fight begun under
 * a plan keeping monsters out, a fight begun among objects, attacks on them, one damaged and destroyed, a fear left for the
 * next fight, the party running from the rearguard, two spells prepared, a blind Search, a goblin turned Invisible
 * until a deed of its own ends it, and the goblin in a wolf shape its own Shape-Shift gave it.
 */
val EVERY_EVENT_ADDED_SINCE: List<DndEvent> = listOf(
    DndEvent.Approved(THE_ROGUE, -2),
    DndEvent.InitiativeSwapped(PLAYER, THE_ROGUE),
    DndEvent.EffectExtended(PLAYER, ActiveEffect.Source.of("feature:srd52:feature/rage:0")),
    DndEvent.HaltEnded(PLAYER, THE_ROGUE),
    DndEvent.HitPointsLowered(PLAYER, 24),
    DndEvent.Damaged(PLAYER, 4, critical = false, massive = false, type = DamageType.Slashing, deathSaves = Actor.DeathSaves(1, 2)),
    DndEvent.Damaged(THE_GOBLIN, 0, critical = false, massive = false, type = DamageType.Slashing, held = 8),
    DndEvent.EffectRanOut(THE_GOBLIN, HOLD_PERSON),
    DndEvent.EffectNarrowed(PLAYER, RAGING),
    DndEvent.EnvironmentEntered(listOf(EXTREME_COLD, THIN_ICE)),
    DndEvent.OptionGranted(PLAYER, A_GIFT),
    DndEvent.ToolMissing(PLAYER, srdItem("thieves-tools")),
    DndEvent.TimePassed(3),
    DndEvent.DiseaseCaught(THE_ROGUE, Actor.Infection(A_DISEASE.id, onset = 1)),
    DndEvent.DiseaseChanged(THE_ROGUE, Actor.Infection(A_DISEASE.id, onset = 0, saved = 2, failed = 1, streak = 1)),
    DndEvent.DiseaseCured(PLAYER, A_DISEASE.id),
    DndEvent.Rested(PLAYER, Rest.Long, 10, Actor.Spent.Nothing, 0, 0, keepHp = true, keepExhaustion = true),
    DndEvent.ConditionPending(
        PendingCondition(THE_ROGUE, Condition.Frightened, GOBLIN_WARRIORS, rounds = 10, repeats = ActiveEffect.RepeatedSave(Ability.Wisdom, Dc.of(13))),
    ),
    DndEvent.OrdealChanged(THE_ROGUE, 3),
    DndEvent.Revived(THE_ROGUE, 2),
    DndEvent.RollReported(
        PLAYER, D20Face.of(11), 15,
        DndEvent.RollReported.Against.Check(Dc.of(15), CheckMade.WithTool(srdItem("thieves-tools"), Skill.SleightOfHand)),
    ),
    DndEvent.RollReported(
        PLAYER, D20Face.of(6), 8, DndEvent.RollReported.Against.Check(Dc.of(10), CheckMade.WithTool(srdItem("gaming-set"), null)),
    ),
    DndEvent.CombatStarted(
        THE_REARGUARD, listOf(THE_GOBLIN_WARRIOR), listOf(THE_GOBLIN, PLAYER, THE_ROGUE), THE_PLACEMENT, THE_GROUND,
        SOMEWHERE_TO_FLEE, THE_LOOT, PartyShare.of(1.5), THE_PICTURE, THE_PLAN, lair = THE_GOBLIN,
    ),
    DndEvent.CombatStarted(
        THE_REARGUARD, emptyList(), listOf(PLAYER), THE_PLACEMENT, THE_GROUND, SOMEWHERE_TO_FLEE, null, null, null,
        objects = listOf(A_BARRICADE, A_CRATE, A_DOOR),
    ),
    DndEvent.RollReported(
        PLAYER, D20Face.of(20), 25,
        DndEvent.RollReported.Against.Object(A_CRATE.id, 13, AttackOutcome.Hit(critical = true), KnownAction.Id.UnarmedStrike),
    ),
    DndEvent.RollReported(
        PLAYER, D20Face.of(4), 9,
        DndEvent.RollReported.Against.Object(A_BARRICADE.id, 15, AttackOutcome.Miss, KnownAction.Id.Wielded(srdItem("longsword"))),
    ),
    DndEvent.ObjectDamaged(A_BARRICADE.id, PLAYER, 14),
    DndEvent.ObjectDestroyed(A_BARRICADE.id, setOf(Square(6, 4), Square(6, 5))),
    DndEvent.DoorChanged(A_DOOR.id, MapObject.Door.Open),
    DndEvent.DoorChanged(A_DOOR.id, MapObject.Door.Closed),
    DndEvent.MonstersArrived(listOf(THE_GOBLIN_WARRIOR), mapOf(THE_GOBLIN to Square(4, 1)), THE_ROGUE),
    DndEvent.SpellsPrepared(PLAYER, listOf(GUIDING_BOLT.id, MAGIC_MISSILE.id)),
    DndEvent.FuelKept(PLAYER, srdItem("lamp"), 4),
    DndEvent.FuelKept(PLAYER, srdItem("lamp"), null),
) + DndEvent.AttackLost.Why.entries.map { why -> DndEvent.AttackLost(PLAYER, KnownAction.Id.Thrown(srdItem("dagger")), THE_GOBLIN, why) } +
    DndEvent.Retreated(THE_REARGUARD, THE_RETREAT) +
    DndEvent.SearchedBlind(PLAYER) +
    DndEvent.Warded(THE_ROGUE, MAGIC_MISSILE.id) +
    DndEvent.DieRolled(PLAYER, DndEvent.DieRolled.What.HitDie, 10, 7, 2, 9) +
    DndEvent.EffectAdded(
        THE_GOBLIN,
        ActiveEffect(
            ActiveEffect.Source.ofPrinted(1), THE_GOBLIN, ActiveEffect.What.Has(Condition.Invisible), ActiveEffect.Lasts.WhileConcentrating,
            ActiveEffect.RunsOut(THE_GOBLIN, 601), endedBy = Deed.entries.toSet(),
        ),
    ) +
    DndEvent.EffectAdded(
        THE_GOBLIN,
        ActiveEffect(ActiveEffect.Source.ofPrinted(3), THE_GOBLIN, ActiveEffect.What.Changes(Modifier.Shape("wolf")), ActiveEffect.Lasts.UntilEnded),
    )

/** The ally set apart from the party, then brought back, and the loot of a fight held for the player's character apart. */
val EVERY_EVENT_PARTING: List<DndEvent> = listOf(
    DndEvent.ApartChanged(THE_ROGUE, apart = true),
    DndEvent.ApartChanged(THE_ROGUE, apart = false),
    DndEvent.TreasureFound(PLAYER, Coins.of(300), listOf(srdItem("shield")), emptyList(), held = true),
)

/** A humming wand's charge spent, its charges regained, and its second copy used up. */
val EVERY_EVENT_CHARGED: List<DndEvent> = listOf(
    DndEvent.ChargesSpent(PLAYER, A_HUMMING_WAND, 0, 1),
    DndEvent.ChargesRegained(PLAYER, A_HUMMING_WAND, 1, 3),
    DndEvent.ItemUsed(PLAYER, A_HUMMING_WAND, 1),
)

/** Bane's d4 taken off a goblin's attack rolls, the dice of a bonus that subtracts. */
val EVERY_EVENT_SUBTRACTING: List<DndEvent> = listOf(
    DndEvent.EffectAdded(
        THE_GOBLIN,
        ActiveEffect(
            ActiveEffect.Source.ofSpell(BANE.id), THE_ROGUE,
            ActiveEffect.What.Changes(Modifier.Adds(RollBonus(RollBonus.Roll.AttackRolls, DiceExpression.of("1d4"), subtracts = true))),
            ActiveEffect.Lasts.WhileConcentrating, ActiveEffect.RunsOut(THE_ROGUE, 11),
        ),
    ),
)

/**
 * Every D&D event, in the order they are declared, then each with what it has kept since the first golden save, then
 * those added since, then those naming every value of the closed sets they hold, then a bonus's dice that subtract,
 * then the ally set apart from the party and brought back, then a wand's charges.
 */
val EVERY_EVENT: List<DndEvent> =
    EVERY_EVENT_AS_FIRST_SAVED + EVERY_EVENT_TOLD_SINCE + EVERY_EVENT_ADDED_SINCE + EVERY_EVENT_OF_EVERY_NAME + EVERY_EVENT_SUBTRACTING +
        EVERY_EVENT_PARTING + EVERY_EVENT_CHARGED
