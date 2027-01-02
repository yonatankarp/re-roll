package com.yonatankarp.reroll.dnd.view.line

import com.yonatankarp.reroll.dnd.feature.Passive
import com.yonatankarp.reroll.dnd.grid.battlemap.MapObject
import com.yonatankarp.reroll.dnd.state.ActiveEffect
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.dnd.state.Modifier
import com.yonatankarp.reroll.dnd.state.PendingCondition
import com.yonatankarp.reroll.dnd.system.LEGENDARY
import com.yonatankarp.reroll.dnd.system.Rulebook
import com.yonatankarp.reroll.dnd.system.armorClass
import com.yonatankarp.reroll.dnd.system.attacksRecklesslyBy
import com.yonatankarp.reroll.dnd.system.legendaryOptionNamed
import com.yonatankarp.reroll.dnd.treasure.Coins
import com.yonatankarp.reroll.dnd.view.words.Names
import com.yonatankarp.reroll.dnd.view.words.coins
import com.yonatankarp.reroll.dnd.view.words.reads
import com.yonatankarp.reroll.dnd.view.words.words
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.content.ContentId

/** The lines for what happens to the D&D state, told against the run [before] it happened. */
internal class OwnLines(private val rulebook: Rulebook, private val names: Names, private val before: DndState) {
    fun of(event: DndEvent): String? = when (event) {
        is DndEvent.CharacterChosen -> chosen(event)
        is DndEvent.XpAwarded -> "The party earns ${event.amount} XP."
        is DndEvent.Approved -> "${name(event.companion)} ${if (event.by > 0) "approves" else "disapproves"}."
        is DndEvent.Rested -> "${name(event.actor)} finishes a ${event.rest.name.lowercase()} rest."
        is DndEvent.RollReported -> rolled(event)
        is DndEvent.ResourceSpent -> spent(event.actor, event.resource)
        is DndEvent.Damaged -> "${name(event.actor)} takes ${event.amount} ${event.type?.let { "${it.words} " }.orEmpty()}" +
            "damage${if (event.critical) " from a critical hit" else ""}."
        is DndEvent.Healed -> "${name(event.actor)} regains ${event.amount} HP."
        is DndEvent.TempHpGained -> "${name(event.actor)} gains ${event.amount} temporary HP."
        is DndEvent.EffectAdded -> (event.effect.modifier as? Modifier.RoughGround)?.let { ground ->
            "${names.sourceOf(event.effect.source)} takes hold in a ${ground.side / 2}-foot radius."
        } ?: takingHold(event) ?: "${name(event.actor)} is ${effect(event)}."
        is DndEvent.EffectEnded -> "${names.sourceOf(event.source)} ends on ${name(event.actor)}."
        is DndEvent.HaltEnded -> "${name(event.actor)} is no longer halted."
        is DndEvent.EffectExtended -> "${name(event.actor)} keeps up ${names.sourceOf(event.source)}."
        is DndEvent.ExhaustionChanged -> exhaustion(event)
        is DndEvent.ExhaustedToDeath -> "${name(event.actor)} dies of Exhaustion."
        is DndEvent.Revived -> "${name(event.actor)} is revived."
        is DndEvent.ConditionRemoved -> "${name(event.actor)} is no longer ${event.condition.reads}."
        is DndEvent.ConcentrationStarted ->
            "${name(event.actor)} is concentrating on ${names.sourceOf(event.source)}."
        is DndEvent.ConcentrationEnded -> "${name(event.actor)} stops concentrating."
        is DndEvent.DeathSaveRolled -> "${name(event.actor)} rolls a death saving throw: ${event.natural?.let { "rolled $it (counts as ${event.counts})" } ?: event.counts}."
        is DndEvent.Stabilized -> "${name(event.actor)} is stable."
        is DndEvent.InspirationGranted -> "${name(event.actor)} gains Heroic Inspiration."
        is DndEvent.TreasureFound -> found(event)
        is DndEvent.ItemUsed -> "${name(event.actor)} uses ${names.nameOf(event.item)}."
        is DndEvent.ToolMissing -> "${name(event.actor)} has no ${names.nameOf(event.tool)} to do it with."
        is DndEvent.DiseaseCaught -> "${name(event.actor)} catches ${names.nameOf(event.infection.disease)}."
        is DndEvent.DiseaseCured -> "${name(event.actor)} is cured of ${names.nameOf(event.disease)}."
        is DndEvent.GoldSpent -> "The party pays ${coins(event.gold)}."
        is DndEvent.Traded -> "${name(event.actor)} ${if (event.bought) "buys" else "sells"} " +
            "${names.nameOf(event.item)} for ${coins(event.price)}."
        is DndEvent.GearChanged -> "${name(event.actor)} changes gear."
        is DndEvent.AttackLost -> lost(event)
        is DndEvent.SearchedBlind ->
            if (event.searcher == ActorId.PLAYER) "You search, but can see nothing." else "${name(event.searcher)} searches, but can see nothing."
        is DndEvent.MonstersArrived -> arrived(event)
        is DndEvent.ObjectDamaged -> if (event.amount == 0) {
            "${thing(event.thing)} shrugs it off."
        } else {
            "${thing(event.thing)} takes ${event.amount} damage."
        }
        is DndEvent.ObjectDestroyed -> "${thing(event.thing)} is destroyed."
        is DndEvent.DoorChanged -> "${thing(event.thing)} ${if (event.to == MapObject.Door.Open) "opens" else "shuts"}."
        is DndEvent.ConditionPending -> waiting(event.pending)
        is DndEvent.ApartChanged -> apart(event)
        is DndEvent.CombatStarted -> shakenOff(event)
        is DndEvent.LeftFight -> when (event.way) {
            DndEvent.LeftFight.Way.Fled -> "${name(event.actor)} flees the fight."
            DndEvent.LeftFight.Way.Surrendered -> "${name(event.actor)} surrenders."
        }
        // Told by the line of the level gained after it.
        is DndEvent.CharacterAdvanced -> null
        // The sheet's Spells and Spellbook show what is prepared; the choice itself is the line.
        is DndEvent.SpellsPrepared -> null
        // The Healed after a Hit Die tells what it did; showing the die is the roll view's.
        is DndEvent.DieRolled -> null
        // A Reaction taken on its own to cast a spell, or spent on a stat block's printed action, says which it was.
        is DndEvent.BudgetSpent -> event.spell?.let { "${name(event.actor)} uses ${names.nameOf(it.content)}." }
            ?: event.place?.let { place -> names.printedOf(event.actor, place, before)?.let { "${name(event.actor)} uses $it." } }
        // A turn's marks are silent, but for the decision to attack recklessly.
        is DndEvent.OncePerTurnUsed ->
            if (before.actors[event.actor]?.attacksRecklesslyBy(event.mark) == true) "${name(event.actor)} attacks recklessly." else null
        is DndEvent.ActionRegained, is DndEvent.ReactionRegained,
        is DndEvent.ResourceRestored, is DndEvent.RestFinished, is DndEvent.TimePassed, is DndEvent.SurpriseSet,
        is DndEvent.InspirationSpent, is DndEvent.SquaresSeen,
        is DndEvent.DamageShareLowered, is DndEvent.Moved, is DndEvent.WeaponThrown, is DndEvent.ItemPickedUp,
        DndEvent.CombatEnded, is DndEvent.Retreated, DndEvent.TurnAdvanced, is DndEvent.InitiativeSwapped, is DndEvent.HitPointsLowered, is DndEvent.EffectRanOut, is DndEvent.EffectNarrowed,
        // An environment entered and an option granted are silent, as the story tells them; a disease nearer to its
        // symptoms or fought is told by its save and what the save did.
        is DndEvent.EnvironmentEntered, is DndEvent.OptionGranted, is DndEvent.DiseaseChanged,
        // An ordeal is kept off the lines and the sheet; the rolls it lowers show it.
        is DndEvent.OrdealChanged,
        // The fuel a light keeps while it is out is told by the light's going out.
        is DndEvent.FuelKept,
        // Charges spent and regained have no words yet.
        is DndEvent.ChargesSpent, is DndEvent.ChargesRegained,
        // A ward that stops a spell has no words yet.
        is DndEvent.Warded,
        -> null
    }

    private fun name(id: ActorId): String = names.of(id, before)

    /** "Fighter's attack with Longsword is lost: Goblin Warrior 2 is down." */
    private fun lost(event: DndEvent.AttackLost): String {
        val why = when (event.why) {
            DndEvent.AttackLost.Why.Down -> "is down"
            DndEvent.AttackLost.Why.OutOfReach -> "is out of reach"
            DndEvent.AttackLost.Why.Moved -> "was moved out of reach"
        }
        return "${name(event.attacker)}'s attack with ${names.actionOf(event.attacker, event.action, before)} is lost: ${name(event.target)} $why."
    }

    // An object as a sentence begins with it: "The line north".
    private fun thing(id: MapObject.Id): String = names.objectOf(id, before).replaceFirstChar(Char::uppercaseChar)

    // Each numbered among its kind as the run knows them once they are in it.
    private fun arrived(event: DndEvent.MonstersArrived): String {
        val after = DndState(before.actors.values + event.monsters)
        val each = event.monsters.map { names.of(it.id, after) }
        val all = if (each.size == 1) each.single() else each.dropLast(1).joinToString(", ") + " and " + each.last()
        return "$all ${if (each.size == 1) "arrives" else "arrive"}."
    }

    /**
     * A character named for what it is reads "the Human Fighter"; one with its own name says what it is. Its name is
     * the one it is chosen under, or, in a save from before names were kept, the hero of the pregen chosen, or, from
     * before that was kept, of the pregen its build is.
     */
    private fun chosen(event: DndEvent.CharacterChosen): String {
        val kind = names.kindOf(event.build)
        val hero = event.name ?: event.pregen?.let(names::heroOf) ?: names.heroOf(event.build) ?: kind
        if (hero == kind) return "You are playing the $hero."
        val article = if (kind.first().uppercaseChar() in VOWELS) "an" else "a"
        return "You are playing $hero, $article $kind."
    }

    /**
     * A roll names who rolled and against whom by name, seen or not, since the party saw the roll made, and what was
     * rolled: the check's skill or ability, and the attack's weapon, spell or action, never the DC or Armor Class it had to
     * reach, which stays behind the DM's screen. A save from before rolls kept that tells a plain check, and an attack
     * without its weapon.
     */
    private fun rolled(event: DndEvent.RollReported): String? {
        val rolled = "rolled ${event.natural}, total ${event.total}"
        return when (val against = event.against) {
            is DndEvent.RollReported.Against.Check -> "${against.made?.let { checked(it, event.success) } ?: "Check"}: " +
                "$rolled, ${if (event.success) "success" else "failure"}."
            is DndEvent.RollReported.Against.Attack -> {
                val attacks = against.action?.let { "uses ${names.actionOf(event.actor, it, before)} on" } ?: "attacks"
                "${name(event.actor)} $attacks ${name(against.target)}: $rolled, ${if (event.success) "hit" else "miss"}."
            }
            is DndEvent.RollReported.Against.Object ->
                "${name(event.actor)} uses ${names.actionOf(event.actor, against.action, before)} on ${names.objectOf(against.thing, before)}: " +
                    "$rolled, ${if (event.success) "hit" else "miss"}."
            is DndEvent.RollReported.Against.Save -> null
        }
    }

    /** What a check was made with and for, "Perception check"; a study that succeeds tells what the foe is. */
    private fun checked(made: DndEvent.RollReported.Against.Check.Made, success: Boolean): String = when (made) {
        is DndEvent.RollReported.Against.Check.Made.WithSkill -> "${made.skill.words} check"
        is DndEvent.RollReported.Against.Check.Made.OfAbility -> "${made.ability.words} check"
        is DndEvent.RollReported.Against.Check.Made.WithTool ->
            "${names.nameOf(made.tool)}${made.skill?.let { " (${it.words})" }.orEmpty()} check"
        is DndEvent.RollReported.Against.Check.Made.ToEscape -> "Escape (${made.skill.words}) check"
        is DndEvent.RollReported.Against.Check.Made.ToStudy -> if (success) {
            "${made.skill.words} (${name(made.foe)}: ${lore(made.foe)}) check"
        } else {
            "${made.skill.words} check"
        }
    }

    /** What studying [foe] tells of it: its Armor Class. */
    private fun lore(foe: ActorId): String = "AC ${before.actors.getValue(foe).armorClass(rulebook)}"

    /** Spells that never roll have no other line saying who cast them. */
    private fun spent(actor: ActorId, resource: Actor.Resource): String = when (resource) {
        is Actor.Resource.SpellSlot -> "${name(actor)} spends a level ${resource.level} spell slot."
        Actor.Resource.HitDice -> "${name(actor)} spends a Hit Die."
        is Actor.Resource.Pool -> if (resource == LEGENDARY) {
            "${name(actor)} takes a Legendary Action."
        } else {
            before.actors[actor]?.legendaryOptionNamed(resource, rulebook)?.let { "${name(actor)} uses $it." }
                ?: riderSpending(actor, resource)?.let { "${name(actor)} uses $it." }
                ?: "${name(actor)} uses ${resource.toString().replace(SEPARATORS, " ")}."
        }
    }

    // The name of the one feature [actor] uses on its hit that spends [resource]; none where it has no such feature or
    // several share it.
    private fun riderSpending(actor: ActorId, resource: Actor.Resource): String? =
        before.actors[actor]?.build?.features.orEmpty().filter { feature ->
            feature.passives.filterIsInstance<Passive.HitRider>().any { Actor.Resource.of(it.spends.name) == resource }
        }.singleOrNull()?.name

    /** What an effect leaves the creature: a tactic's or a condition's word, or affected by where it came from. */
    private fun effect(event: DndEvent.EffectAdded): String = event.effect.reads(names)

    /** "Hollis Brand is frightened of the Goblin Warrior until the next fight." */
    private fun waiting(pending: PendingCondition): String =
        "${name(pending.actor)} is ${pending.condition.reads}${pending.of?.let { " of the ${names.nameOf(it.content)}" }.orEmpty()} until the next fight."

    /** A condition the story left taking hold as the fight starts: "Hollis Brand starts the fight frightened of Goblin Warrior 1." */
    private fun takingHold(event: DndEvent.EffectAdded): String? {
        val condition = (event.effect.what as? ActiveEffect.What.Has)?.condition ?: return null
        if (event.effect.source != ActiveEffect.Source.ofStory(condition)) return null
        val of = event.effect.caster.takeIf { it != event.actor }?.let { " of ${name(it)}" }.orEmpty()
        return "${name(event.actor)} starts the fight ${condition.reads}$of."
    }

    /** Each condition the story left that the fight starting drops, as no creature it was of is there. */
    private fun shakenOff(event: DndEvent.CombatStarted): String? = before.pending.mapNotNull { pending ->
        val of = pending.of?.takeIf { of -> pending.actor in event.order && event.monsters.none { it.monster == of } }
        of?.let { "${name(pending.actor)} is no longer ${pending.condition.reads}, with no ${names.nameOf(it.content)} in the fight." }
    }.joinToString(" ").ifEmpty { null }

    private fun exhaustion(event: DndEvent.ExhaustionChanged): String {
        val levels = kotlin.math.abs(event.levels)
        return "${name(event.actor)} ${if (event.levels > 0) "gains" else "loses"} $levels " +
            "level${if (levels == 1) "" else "s"} of Exhaustion."
    }

    /** Loot won while the player's character was away is kept for it: "The party keeps for Hollis Brand: 12 gp, Dagger." */
    private fun found(event: DndEvent.TreasureFound): String? = listed(event.gold, event.items)?.let {
        if (event.held) "The party keeps for ${name(event.actor)}: $it." else "Found: $it."
    }

    /**
     * A rejoining that releases the loot held has the player's character, the one the rules hold it for, take it all up:
     * "Hollis Brand rejoins the party and takes: 12 gp.", or, where a companion's rejoining releases it, "Dara Wynn rejoins
     * the party, and Hollis Brand takes: 12 gp.". It is released when the rules leave nothing held after the rejoining.
     */
    private fun apart(event: DndEvent.ApartChanged): String {
        if (event.apart) return "${name(event.actor)} is set apart from the party."
        val released = before.held?.takeIf { before.apply(event).held == null }?.let { listed(it.gold, it.items) }
        val takes = when {
            released == null -> ""
            event.actor == ActorId.PLAYER -> " and takes: $released"
            else -> ", and ${name(ActorId.PLAYER)} takes: $released"
        }
        return "${name(event.actor)} rejoins the party$takes."
    }

    /** The [gold] then each of the [items], or null for nothing. */
    private fun listed(gold: Coins, items: List<ContentId>): String? {
        val found = listOfNotNull(gold.takeIf { it.copper > 0 }?.let(::coins)) + items.map(names::nameOf)
        return if (found.isEmpty()) null else found.joinToString(", ")
    }

    private companion object {
        val VOWELS = setOf('A', 'E', 'I', 'O', 'U')
        val SEPARATORS = Regex("[-_:]")
    }
}
