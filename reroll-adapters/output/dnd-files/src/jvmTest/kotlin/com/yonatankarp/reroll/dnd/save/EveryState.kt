package com.yonatankarp.reroll.dnd.save

import com.yonatankarp.reroll.dnd.ability.Ability
import com.yonatankarp.reroll.dnd.ability.Skill
import com.yonatankarp.reroll.dnd.action.KnownAction
import com.yonatankarp.reroll.dnd.action.Tactic
import com.yonatankarp.reroll.dnd.character.CharacterBuild
import com.yonatankarp.reroll.dnd.character.ELF
import com.yonatankarp.reroll.dnd.character.Pregen
import com.yonatankarp.reroll.dnd.character.ROGUE
import com.yonatankarp.reroll.dnd.character.SORCERER
import com.yonatankarp.reroll.dnd.character.THIEF
import com.yonatankarp.reroll.dnd.character.WOOD_ELF
import com.yonatankarp.reroll.dnd.character.buildOf
import com.yonatankarp.reroll.dnd.character.built
import com.yonatankarp.reroll.dnd.character.expertise
import com.yonatankarp.reroll.dnd.character.feats
import com.yonatankarp.reroll.dnd.character.increase
import com.yonatankarp.reroll.dnd.character.level
import com.yonatankarp.reroll.dnd.character.lineage
import com.yonatankarp.reroll.dnd.character.skills
import com.yonatankarp.reroll.dnd.character.spellAbility
import com.yonatankarp.reroll.dnd.character.srdItem
import com.yonatankarp.reroll.dnd.character.subclass
import com.yonatankarp.reroll.dnd.character.weaponMastery
import com.yonatankarp.reroll.dnd.check.Dc
import com.yonatankarp.reroll.dnd.condition.Condition
import com.yonatankarp.reroll.dnd.creature.form.Kept
import com.yonatankarp.reroll.dnd.creature.type.CreatureType
import com.yonatankarp.reroll.dnd.damage.DamageType
import com.yonatankarp.reroll.dnd.dice.DiceExpression
import com.yonatankarp.reroll.dnd.dice.Die
import com.yonatankarp.reroll.dnd.dice.RollBonus
import com.yonatankarp.reroll.dnd.difficulty.Difficulty
import com.yonatankarp.reroll.dnd.difficulty.PartyShare
import com.yonatankarp.reroll.dnd.disease.Disease
import com.yonatankarp.reroll.dnd.encounter.Arrives
import com.yonatankarp.reroll.dnd.encounter.Break
import com.yonatankarp.reroll.dnd.encounter.DndEncounter
import com.yonatankarp.reroll.dnd.feature.DEFENSE
import com.yonatankarp.reroll.dnd.grid.GridSize
import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.dnd.grid.battlemap.MapObject
import com.yonatankarp.reroll.dnd.grid.battlemap.Picture
import com.yonatankarp.reroll.dnd.grid.battlemap.Placement
import com.yonatankarp.reroll.dnd.grid.ground.Glow
import com.yonatankarp.reroll.dnd.grid.ground.Terrain
import com.yonatankarp.reroll.dnd.grid.ground.Walls
import com.yonatankarp.reroll.dnd.monster.Monster
import com.yonatankarp.reroll.dnd.progression.LevelUpHp
import com.yonatankarp.reroll.dnd.progression.Xp
import com.yonatankarp.reroll.dnd.shop.Merchant
import com.yonatankarp.reroll.dnd.spellcasting.MAGIC_MISSILE
import com.yonatankarp.reroll.dnd.spellcasting.SHIELD
import com.yonatankarp.reroll.dnd.spellcasting.Spell
import com.yonatankarp.reroll.dnd.state.ActiveEffect
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.Combat
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.dnd.state.FightPlan
import com.yonatankarp.reroll.dnd.state.Modifier
import com.yonatankarp.reroll.dnd.state.PendingCondition
import com.yonatankarp.reroll.dnd.system.GOBLIN_CHIEF
import com.yonatankarp.reroll.dnd.system.GOBLIN_WARRIOR
import com.yonatankarp.reroll.dnd.system.SRD_CLERIC
import com.yonatankarp.reroll.dnd.system.SRD_WIZARD
import com.yonatankarp.reroll.dnd.treasure.Coins
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.content.ContentId
import com.yonatankarp.reroll.kernel.encounter.Encounter

// A D&D state holding something of every kind the state keeps: it says nothing a run could play, only what a save
// can hold.

val THE_GOBLIN = ActorId("rearguard:goblin-warrior-1")

val THE_ROGUE = ActorId("ally")

/** A wood elf thief, of every answer the cleric pregen does not give. */
val A_WOOD_ELF_THIEF: CharacterBuild = buildOf(
    species = ELF,
    levels = listOf(
        level(
            ROGUE, lineage(WOOD_ELF), spellAbility(Ability.Wisdom), skills(Skill.Stealth),
            expertise(Skill.Stealth), weaponMastery("dagger"),
        ),
        level(ROGUE, feats(DEFENSE)),
        level(ROGUE, subclass(THIEF)),
        level(ROGUE, increase(Ability.Dexterity to 2, cap = CharacterBuild.Answer.Abilities.Cap.Thirty)),
    ),
).built()

/**
 * An effect of each [ActiveEffect.What], each [Modifier] the first golden save held and each way of lasting, some running
 * out or saved against.
 */
val EVERY_EFFECT: List<ActiveEffect> = listOf(
    ActiveEffect(
        ActiveEffect.Source.of("hold-person"), THE_ROGUE, ActiveEffect.What.Has(Condition.Paralyzed),
        ActiveEffect.Lasts.WhileConcentrating, ActiveEffect.RunsOut(THE_ROGUE, 11), endsOnDamage = true, shaken = false,
        repeats = ActiveEffect.RepeatedSave(Ability.Wisdom, Dc.of(13), Condition.Unconscious),
    ),
    ActiveEffect(
        ActiveEffect.Source.of("grapple"), THE_ROGUE, ActiveEffect.What.Has(Condition.Grappled), ActiveEffect.Lasts.UntilEnded,
        shaken = true,
    ),
    ActiveEffect(ActiveEffect.Source.of("dodge"), THE_ROGUE, ActiveEffect.What.Took(Tactic.Dodge), ActiveEffect.Lasts.UntilCastersNextTurn),
    ActiveEffect(ActiveEffect.Source.of("hide"), THE_ROGUE, ActiveEffect.What.Hidden(Dc.of(17)), ActiveEffect.Lasts.UntilEnded),
) + listOf(
    Modifier.NoHealing, Modifier.OpenToTheNextAttack, Modifier.AdvantageOnChecks, Modifier.AdvantageOnItsNextAttack,
    Modifier.DisadvantageOnItsNextAttack, Modifier.Slowed, Modifier.CannotMove,
    Modifier.Adds(RollBonus(RollBonus.Roll.SavingThrows, DiceExpression.of("1d4"))), Modifier.ArmorClassBase(13),
    Modifier.ArmorClassBonus(2), Modifier.MaxHpBonus(5), Modifier.DamageAtTurnEnd(DiceExpression.of("2d4"), DamageType.Acid),
).zip(ActiveEffect.Lasts.entries.let { lasts -> List(12) { lasts[it % lasts.size] } }) { modifier, lasts ->
    // Each source is named as the golden save was written, before a bonus's dice could subtract.
    val named = modifier.toString().replace(", subtracts=false", "")
    ActiveEffect(ActiveEffect.Source.of("source-$named"), ActorId.PLAYER, ActiveEffect.What.Changes(modifier), lasts)
}

/** A disease that blinds at once those it catches, a story exposing them to it. */
val A_DISEASE = Disease(
    requireNotNull(ContentId.parse("test:disease/eye-rot")), setOf(CreatureType.Humanoid), emptySet(),
    Disease.Save(Ability.Constitution, Dc.of(15)), 0, Disease.Symptoms(blinded = true), null,
)

/**
 * An effect of each [Modifier] added since the first golden save, as Rage leaves them, then Shocking Grasp's bar on
 * Opportunity Attacks until the player's turn, then one extended turn by turn, as Rage leaves them now, then Innate
 * Sorcery's, then Hideous Laughter's Prone, saved against again with no worse condition and on damage, then a mark held
 * with Concentration, as Hunter's Mark leaves, then Command's halt, running out as its creature's turn ends, then Divine
 * Favor's favor for a minute and Hex's hindrance of Wisdom checks, then Entangle's rough ground on its caster and its hold
 * on a goblin, broken free of with Athletics, then rough ground of another side, aimed elsewhere, then a goblin's
 * Blinded lingering three hours past its fight, then the cleric's Blinded by a disease, until cured, then the Vex the
 * player's hit left on the cleric, until the end of the player's next turn, then a venom's Paralyzed on the cleric,
 * lasting while it is Poisoned by the venom, then the breath the cleric holds underwater, running out in round 31, a
 * level of Exhaustion it gained suffocating, the Light spell's light and a Darkness, the light the player holds in
 * hand, Mage Armor's eight hours, and the lamp an ally holds burning with six hours of Oil left, then the immunity
 * the cleric's saves left it for 24 hours: against a goblin's own action, against its stat block's, and against
 * Imprisonment.
 */
val EVERY_EFFECT_ADDED_SINCE: List<ActiveEffect> = listOf(
    Modifier.Resists(DamageType.Slashing), Modifier.DamageBonus(Ability.Strength, 2),
    Modifier.AdvantageOnChecksWith(Ability.Strength), Modifier.AdvantageOnSavesWith(Ability.Constitution), Modifier.NoSpells,
).map { modifier ->
    ActiveEffect(
        ActiveEffect.Source.of("feature:srd52:feature/rage:0"), ActorId.PLAYER, ActiveEffect.What.Changes(modifier),
        ActiveEffect.Lasts.UntilEnded, ActiveEffect.RunsOut(ActorId.PLAYER, 102),
    )
} + ActiveEffect(
    ActiveEffect.Source.of("spell:srd52:spell/shocking-grasp"), THE_GOBLIN, ActiveEffect.What.Changes(Modifier.NoOpportunityAttacks),
    ActiveEffect.Lasts.UntilEnded, ActiveEffect.RunsOut(ActorId.PLAYER, 2),
) + ActiveEffect(
    ActiveEffect.Source.of("feature:srd52:feature/rage:0"), ActorId.PLAYER, ActiveEffect.What.Changes(Modifier.NoSpells),
    ActiveEffect.Lasts.UntilCastersNextTurnEnds, ActiveEffect.RunsOut(ActorId.PLAYER, 102), extendable = true,
) + listOf(Modifier.AdvantageOnSpellAttacksOf(SORCERER.id), Modifier.SpellSaveDcBonusFor(SORCERER.id, 2)).map { modifier ->
    ActiveEffect(
        ActiveEffect.Source.of("feature:srd52:feature/innate-sorcery:0"), ActorId.PLAYER, ActiveEffect.What.Changes(modifier),
        ActiveEffect.Lasts.UntilEnded, ActiveEffect.RunsOut(ActorId.PLAYER, 13),
    )
} + ActiveEffect(
    ActiveEffect.Source.of("spell:srd52:spell/hideous-laughter"), THE_GOBLIN, ActiveEffect.What.Has(Condition.Prone),
    ActiveEffect.Lasts.WhileConcentrating, ActiveEffect.RunsOut(THE_GOBLIN, 11),
    repeats = ActiveEffect.RepeatedSave(Ability.Wisdom, Dc.of(12)), savesOnDamage = true,
) + ActiveEffect(
    ActiveEffect.Source.of("spell:srd52:spell/hunter-s-mark"), THE_GOBLIN,
    ActiveEffect.What.Changes(Modifier.Marked(DiceExpression.of("2d4"), DamageType.Force)), ActiveEffect.Lasts.WhileConcentrating,
    ActiveEffect.RunsOut(THE_GOBLIN, 601),
) + ActiveEffect(
    ActiveEffect.Source.of("spell:srd52:spell/command"), ActorId.PLAYER, ActiveEffect.What.Changes(Modifier.Halted),
    ActiveEffect.Lasts.UntilEnded, ActiveEffect.RunsOut(THE_GOBLIN, 3, atItsTurnEnd = true),
) + ActiveEffect(
    ActiveEffect.Source.of("spell:srd52:spell/divine-favor"), ActorId.PLAYER,
    ActiveEffect.What.Changes(Modifier.Favored(DiceExpression.of("1d4"), DamageType.Radiant)), ActiveEffect.Lasts.UntilEnded,
    ActiveEffect.RunsOut(ActorId.PLAYER, 11),
) + ActiveEffect(
    ActiveEffect.Source.of("spell:srd52:spell/hex"), THE_GOBLIN, ActiveEffect.What.Changes(Modifier.DisadvantageOnChecksWith(Ability.Wisdom)),
    ActiveEffect.Lasts.WhileConcentrating, ActiveEffect.RunsOut(THE_GOBLIN, 601),
) + ActiveEffect(
    ActiveEffect.Source.of("spell:srd52:spell/entangle"), ActorId.PLAYER, ActiveEffect.What.Changes(Modifier.RoughGround(Square(12, 5), 20)),
    ActiveEffect.Lasts.WhileConcentrating, ActiveEffect.RunsOut(ActorId.PLAYER, 11),
) + ActiveEffect(
    ActiveEffect.Source.of("spell:srd52:spell/entangle"), THE_GOBLIN, ActiveEffect.What.Has(Condition.Restrained),
    ActiveEffect.Lasts.WhileConcentrating, ActiveEffect.RunsOut(THE_GOBLIN, 11), escape = ActiveEffect.Escape(Skill.Athletics, Dc.of(13)),
) + ActiveEffect(
    ActiveEffect.Source.of("spell:srd52:spell/entangle"), THE_GOBLIN, ActiveEffect.What.Changes(Modifier.RoughGround(Square(3, 4), 15)),
    ActiveEffect.Lasts.WhileConcentrating, ActiveEffect.RunsOut(THE_GOBLIN, 12),
) + ActiveEffect(
    ActiveEffect.Source.of("spell:srd52:spell/blindness-deafness"), THE_GOBLIN, ActiveEffect.What.Has(Condition.Blinded),
    ActiveEffect.Lasts.UntilEnded, lingers = ActiveEffect.Lingers.Hours(3),
) + ActiveEffect(
    ActiveEffect.Source.ofDisease(A_DISEASE.id), ActorId.PLAYER, ActiveEffect.What.Has(Condition.Blinded),
    ActiveEffect.Lasts.UntilEnded, lingers = ActiveEffect.Lingers.UntilCured,
) + ActiveEffect(
    ActiveEffect.Source.of("mastery:vex"), ActorId.PLAYER, ActiveEffect.What.Changes(Modifier.Vexed),
    ActiveEffect.Lasts.UntilCastersNextTurnEnds,
) + ActiveEffect(
    ActiveEffect.Source.of("test:venom"), THE_GOBLIN, ActiveEffect.What.Has(Condition.Paralyzed),
    ActiveEffect.Lasts.UntilEnded, endsWith = Condition.Poisoned,
) + ActiveEffect(
    ActiveEffect.Source.of("breath"), ActorId.PLAYER, ActiveEffect.What.HoldingBreath, ActiveEffect.Lasts.UntilEnded,
    ActiveEffect.RunsOut(ActorId.PLAYER, 31),
) + ActiveEffect(ActiveEffect.Source.of("suffocation"), ActorId.PLAYER, ActiveEffect.What.Suffocated, ActiveEffect.Lasts.UntilEnded) + ActiveEffect(
    ActiveEffect.Source.of("light"), ActorId.PLAYER,
    ActiveEffect.What.Changes(Modifier.Lit(Glow.Shining(5, 5), null, null, fuelLeft = 1)), ActiveEffect.Lasts.UntilEnded,
) + ActiveEffect(
    ActiveEffect.Source.of("spell:srd52:spell/mage-armor"), ActorId.PLAYER, ActiveEffect.What.Changes(Modifier.ArmorClassBase(13)),
    ActiveEffect.Lasts.UntilEnded, lingers = ActiveEffect.Lingers.Lasting(8),
) + ActiveEffect(
    ActiveEffect.Source.of("light"), THE_ROGUE,
    ActiveEffect.What.Changes(Modifier.Lit(Glow.Shining(15, 30), null, null, fuelLeft = 6)), ActiveEffect.Lasts.UntilEnded,
) + ActiveEffect(
    ActiveEffect.Source.of("spell:srd52:spell/polymorph"), ActorId.PLAYER,
    ActiveEffect.What.Changes(
        Modifier.Form(Monster.Id(requireNotNull(ContentId.parse("srd52:monster/frog"))), setOf(Kept.Type), untilNoTempHp = true, tempHpVanish = true),
    ),
    ActiveEffect.Lasts.WhileConcentrating,
) + listOf(
    Modifier.ImmuneAfterSave.Of.Giver(0),
    Modifier.ImmuneAfterSave.Of.Kin(Monster.Id(requireNotNull(ContentId.parse("srd52:monster/mummy"))), 0),
    Modifier.ImmuneAfterSave.Of.Spell(requireNotNull(ContentId.parse("srd52:spell/imprisonment")).let(Spell::Id)),
).map { of ->
    ActiveEffect(
        if (of is Modifier.ImmuneAfterSave.Of.Spell) ActiveEffect.Source.ofSpell(of.spell) else ActiveEffect.Source.ofPrinted(0), THE_GOBLIN,
        ActiveEffect.What.Changes(Modifier.ImmuneAfterSave(of)), ActiveEffect.Lasts.UntilEnded, lingers = ActiveEffect.Lingers.Lasting(24),
    )
}

/** An environmental effect whose exposure asks saves, and one whose ice breaks. */
val EXTREME_COLD = requireNotNull(ContentId.parse("test:environmental-effect/extreme-cold"))
val THIN_ICE = requireNotNull(ContentId.parse("test:environmental-effect/thin-ice"))

/** A supernatural gift a story grants. */
val A_GIFT = requireNotNull(ContentId.parse("test:supernatural-gift/blessing-of-health"))

/**
 * The player's cleric, dying, under [effects], having done once-a-turn things and spent of each resource, playing
 * the [pregen] it was chosen as, attuned to [attuned], going by [name], granted [granted], sick with [diseases], under an
 * [ordeal] of coming back from the dead, carrying [items] (a potion of healing of them stowed), its Death Saving Throws [deathSaves], at [exhaustion],
 * having spent [chargesSpent] from its charged items' copies.
 */
fun theDyingCleric(
    pregen: Pregen.Id?,
    effects: List<ActiveEffect> = EVERY_EFFECT,
    attuned: List<ContentId> = emptyList(),
    name: String? = null,
    granted: List<ContentId> = emptyList(),
    diseases: List<Actor.Infection> = emptyList(),
    ordeal: Int = 0,
    items: List<ContentId> = listOf(srdItem("mace"), srdItem("shield"), srdItem("potion-of-healing")),
    deathSaves: Actor.DeathSaves = Actor.DeathSaves(2, 1),
    exhaustion: Actor.Exhaustion = Actor.Exhaustion.of(2),
    fuelKept: Map<ContentId, Int> = emptyMap(),
    chargesSpent: Map<ContentId, List<Int>> = emptyMap(),
) = Actor(
    ActorId.PLAYER, Actor.Side.Party, 0, 3, deathSaves, effects, exhaustion,
    Actor.Budget(action = false, bonusAction = true, reaction = false),
    listOf(Actor.TurnMark.of("attacked"), Actor.TurnMark.LightAttack(KnownAction.Id.Wielded(srdItem("dagger")))),
    Actor.Spent(mapOf(Actor.Resource.HitDice to 1, Actor.Resource.of("slot:1") to 2, Actor.Resource.of("channel-divinity") to 1)),
    Actor.Inventory(items, listOf(srdItem("potion-of-healing"))),
    SRD_CLERIC.build, heroicInspiration = true, monster = null, concentratingOn = ActiveEffect.Source.of("bless"),
    pregen = pregen, attuned = attuned, name = name, granted = granted, diseases = diseases, ordeal = ordeal,
    fuelKept = fuelKept, chargesSpent = chargesSpent,
)

/**
 * The dying cleric, chosen as the cleric pregen, under every effect, attuned to two magic items, going by its hero,
 * granted a gift, sick with a disease a Long Rest from its symptoms, under an ordeal of 3, and carrying the candle it
 * holds burning and the lamp its ally lit for it, put out with four hours of Oil kept in it.
 */
val THE_DYING_CLERIC = theDyingCleric(
    SRD_CLERIC.id, EVERY_EFFECT + EVERY_EFFECT_ADDED_SINCE, listOf(srdItem("ring-of-protection"), srdItem("cloak-of-protection")),
    "Dara Wynn", listOf(A_GIFT), listOf(Actor.Infection(A_DISEASE.id, onset = 1, saved = 2, failed = 1, streak = 1)), ordeal = 3,
    items = listOf(srdItem("mace"), srdItem("shield"), srdItem("potion-of-healing"), A_CANDLE, A_LAMP),
    fuelKept = mapOf(A_LAMP to 4),
)

/**
 * A wizard of the party that died in the fight's first round, out of the Initiative order, playing [build], the wizard
 * pregen's unless it says otherwise, having chosen to prepare [prepared].
 */
fun theWizard(prepared: List<Spell.Id>, build: CharacterBuild? = SRD_WIZARD.build) = Actor(
    ActorId("wizard"), Actor.Side.Party, 0, 0, Actor.DeathSaves(0, 3), emptyList(), Actor.Exhaustion.of(0), Actor.Budget.Whole,
    emptyList(), Actor.Spent.Nothing, Actor.Inventory(emptyList(), emptyList()), build, false, null, prepared = prepared,
)

/** The wizard, having chosen to prepare two spells of the four its book holds, the second before the first. */
val THE_WIZARD = theWizard(listOf(SHIELD.id, MAGIC_MISSILE.id))

/** The wood elf thief, its third level's Hit Points rolled: a 5 on its Hit Die. */
val A_ROLLED_WOOD_ELF_THIEF: CharacterBuild = buildOf(
    species = ELF,
    levels = A_WOOD_ELF_THIEF.levels.mapIndexed { index, entry ->
        if (index == 2) CharacterBuild.LevelEntry(entry.characterClass, entry.answers, hitDie = 5) else entry
    },
).built()

/** A member of the party that died in the fight's first round, out of the Initiative order. */
val THE_FALLEN = Actor(
    ActorId("fallen"), Actor.Side.Party, 0, 0, Actor.DeathSaves(0, 3), emptyList(), Actor.Exhaustion.of(0), Actor.Budget.Whole,
    emptyList(), Actor.Spent.Nothing, Actor.Inventory(emptyList(), emptyList()), A_ROLLED_WOOD_ELF_THIEF, false, null,
)

/** The wood elf thief beside the cleric. */
val THE_THIEF = Actor(
    THE_ROGUE, Actor.Side.Party, 21, 0, Actor.DeathSaves.None, emptyList(), Actor.Exhaustion.of(0), Actor.Budget.Whole,
    emptyList(), Actor.Spent.Nothing, Actor.Inventory(emptyList(), emptyList()), A_WOOD_ELF_THIEF, false, null,
)

/** A goblin warrior, a monster of the SRD. */
val THE_GOBLIN_WARRIOR = Actor(
    THE_GOBLIN, Actor.Side.Enemy, 7, 0, Actor.DeathSaves.None, emptyList(), Actor.Exhaustion.of(0), Actor.Budget.Whole,
    emptyList(), Actor.Spent.Nothing, Actor.Inventory(emptyList(), emptyList()), null, false, Monster.Id(GOBLIN_WARRIOR),
)

/**
 * The goblin warrior holding the light of a Light spell it cast and the darkness of a Darkness spell it cast: a
 * monster's spells are its stat block's, which no character's knowing holds to.
 */
val THE_GOBLIN_HOLDING_SPELLS_LIGHT = Actor(
    THE_GOBLIN, Actor.Side.Enemy, 7, 0, Actor.DeathSaves.None,
    listOf(
        ActiveEffect(
            ActiveEffect.Source.of("spell:srd52:spell/light"), THE_GOBLIN,
            ActiveEffect.What.Changes(Modifier.Lit(Glow.Shining(20, 10), null, Spell.Level.of(0))), ActiveEffect.Lasts.UntilEnded,
        ),
        ActiveEffect(
            ActiveEffect.Source.of("spell:srd52:spell/darkness"), THE_GOBLIN,
            ActiveEffect.What.Changes(Modifier.Lit(Glow.Darkness(15), Square(4, 2), Spell.Level.of(3))), ActiveEffect.Lasts.WhileConcentrating,
            ActiveEffect.RunsOut(THE_GOBLIN, 101),
        ),
    ),
    Actor.Exhaustion.of(0), Actor.Budget.Whole, emptyList(), Actor.Spent.Nothing, Actor.Inventory(emptyList(), emptyList()), null, false,
    Monster.Id(GOBLIN_WARRIOR),
)

val THE_REARGUARD = Encounter.Id("rearguard")

val THE_PICTURE = Picture.of("maps/rearguard.png", Picture.Crop(140, 70, 840, 630), 12, 9)

val THE_GROUND = Terrain(
    GridSize(12, 9),
    Walls(setOf(Square(0, 0), Square(1, 0)), setOf(Walls.Corner(3, 3))),
    setOf(Square(4, 4)),
    setOf(Square(5, 5)),
    setOf(Square(6, 6)),
    dim = setOf(Square(7, 7)),
    dark = setOf(Square(8, 8)),
)

val THE_PLACEMENT: Placement = requireNotNull(
    Placement.parse(GridSize(12, 9), mapOf(ActorId.PLAYER to Square(2, 7), THE_ROGUE to Square(3, 7), THE_GOBLIN to Square(9, 1))),
)

val THE_LOOT = DndEncounter.Loot(Coins.of(1500), listOf(srdItem("shortbow")))

val SOMEWHERE_TO_FLEE = Encounter.Options(canFlee = true, standOffWins = true, defeatContinues = false)

/**
 * The rearguard fight in its second round, at the goblin's turn, a third of the damage to the party, under [plan],
 * with the [objects] on its map, the members of the party who [died] in it, and the monster whose [lair] it is fought in.
 */
private fun theFight(
    plan: FightPlan = FightPlan.NONE,
    objects: List<Combat.Thing> = emptyList(),
    died: Map<ActorId, Int> = emptyMap(),
    lair: ActorId? = null,
) = Combat(
    THE_REARGUARD, listOf(ActorId.PLAYER, THE_GOBLIN, THE_ROGUE), 1, 2, THE_PLACEMENT, THE_GROUND, SOMEWHERE_TO_FLEE,
    THE_LOOT, 1, mapOf(THE_GOBLIN to 15), PartyShare.of(1.0 / 3),
    listOf(Combat.Dropped(srdItem("javelin"), Square(5, 3), THE_ROGUE)), THE_PICTURE, plan, objects, died, lair = lair,
)

/** A barricade on the rearguard's map, with all an object can be written with. */
val A_BARRICADE = MapObject(
    MapObject.Id("barricade"), setOf(Square(6, 4), Square(6, 5)), 15, 27, setOf(DamageType.Fire), setOf(DamageType.Piercing),
    setOf(DamageType.Thunder), 5, fills = true,
    burst = MapObject.Burst(10, Ability.Dexterity, Dc.of(15), DiceExpression(4, Die.D6), DamageType.Lightning, half = true),
    name = "the rearguard's barricade",
)

/** A crate on the rearguard's map, with nothing written of its defences or its name. */
val A_CRATE = MapObject(MapObject.Id("crate"), setOf(Square(8, 8)), 13, 5, emptySet(), emptySet(), emptySet(), null, fills = false)

/** A locked door on the rearguard's map, forced at DC 15. */
val A_DOOR = MapObject(
    MapObject.Id("door"), setOf(Square(10, 8)), 15, 18, emptySet(), emptySet(), emptySet(), null, fills = true,
    door = MapObject.Door.Locked, forceDc = Dc.of(15),
)

/** The rearguard fight with the barricade half broken, the crate destroyed and the door standing open, under no plan. */
val THE_FIGHT_AMONG_OBJECTS = theFight(
    objects = listOf(
        Combat.Thing(A_BARRICADE, 13), Combat.Thing(A_CRATE, 0),
        Combat.Thing(MapObject(A_DOOR.id, A_DOOR.at, 15, 18, emptySet(), emptySet(), emptySet(), null, fills = true, door = MapObject.Door.Open), 18),
    ),
)

/** The rearguard fight, as a fight under no plan. */
val THE_FIGHT = theFight()

/**
 * Monsters the rearguard fight keeps out: the chief until round 3, a second goblin until a goblin warrior is Bloodied,
 * and a third until Initiative count 10 of round 4, ahead of the rogue, who rolled below it; the goblin fleeing once
 * Bloodied and surrendering once the barricade and the crate are destroyed, and the chief, with its whole line,
 * fleeing at 3 Hit Points or surrendering once a goblin warrior falls.
 */
val THE_PLAN = FightPlan(
    listOf(
        FightPlan.Arrival(Arrives.Round(3), ActorId("rearguard:chief-1"), Monster.Id(GOBLIN_CHIEF), Square(10, 7)),
        FightPlan.Arrival(Arrives.Bloodied(GOBLIN_WARRIOR), ActorId("rearguard:goblin-warrior-2"), Monster.Id(GOBLIN_WARRIOR), null),
        FightPlan.Arrival(Arrives.Count(4, 10), ActorId("rearguard:goblin-warrior-3"), Monster.Id(GOBLIN_WARRIOR), Square(11, 7), setOf(THE_ROGUE)),
    ),
    mapOf(
        THE_GOBLIN to FightPlan.Breaks(Break.Bloodied(), Break.Destroyed(listOf(A_BARRICADE.id, A_CRATE.id), count = 2)),
        ActorId("rearguard:chief-1") to FightPlan.Breaks(
            Break.AtHp(3, group = true), Break.Falls(listOf(GOBLIN_WARRIOR), group = true),
        ),
    ),
    emptyList(),
)

/**
 * A state holding something of every kind it keeps, its creatures [actors], in the environmental effects [ambient], in
 * [fight].
 */
private fun aStateOfEveryKind(
    actors: List<Actor>,
    ambient: List<ContentId> = emptyList(),
    fight: Combat = THE_FIGHT,
    pending: List<PendingCondition> = emptyList(),
    levelUpHp: LevelUpHp = LevelUpHp.Average,
    apart: Set<ActorId> = emptySet(),
    approval: Map<ActorId, Int> = emptyMap(),
    held: DndState.Held? = null,
) = DndState(
    actors,
    Coins.of(12345),
    Difficulty.Hard,
    fight,
    mapOf(Merchant.of("Elmar Barthen") to listOf(srdItem("dagger"), srdItem("dagger"))),
    sinceLongRest = 9,
    surprise = Actor.Side.Enemy,
    revealed = mapOf(THE_PICTURE.id to setOf(Square(1, 1), Square(2, 2))),
    xp = Xp.of(450),
    ambient = ambient,
    pending = pending,
    levelUpHp = levelUpHp,
    apart = apart,
    approval = approval,
    held = held,
)

/**
 * A state holding something of every kind it keeps, the fallen thief, dead since the fight's first round, set apart from
 * the party since, and the dying cleric, the player's character, set apart too, with loot held for it.
 */
val EVERY_STATE = aStateOfEveryKind(
    listOf(THE_DYING_CLERIC, THE_THIEF, THE_GOBLIN_HOLDING_SPELLS_LIGHT, THE_FALLEN, THE_WIZARD), listOf(EXTREME_COLD),
    theFight(THE_PLAN, THE_FIGHT_AMONG_OBJECTS.objects, died = mapOf(THE_FALLEN.id to 1, THE_WIZARD.id to 1), lair = THE_GOBLIN),
    listOf(PendingCondition(THE_ROGUE, Condition.Poisoned)),
    LevelUpHp.Roll,
    setOf(THE_FALLEN.id, ActorId.PLAYER),
    mapOf(THE_THIEF.id to 3, THE_WIZARD.id to -1),
    DndState.Held(Coins.of(300), listOf(srdItem("dagger"), srdItem("rope")), listOf(srdItem("rope"))),
)

/** The goblin warriors' stat block, which a fear the story leaves may be of. */
val GOBLIN_WARRIORS = Monster.Id(GOBLIN_WARRIOR)

/** That state as the first golden save held it, when a creature kept no pregen and was under none of the effects added since. */
val EVERY_STATE_AS_FIRST_SAVED = aStateOfEveryKind(listOf(theDyingCleric(pregen = null), THE_THIEF, THE_GOBLIN_WARRIOR))
