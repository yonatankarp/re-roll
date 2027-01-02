package com.yonatankarp.reroll.dnd.state

import com.yonatankarp.reroll.dnd.ability.Ability
import com.yonatankarp.reroll.dnd.ability.Skill
import com.yonatankarp.reroll.dnd.action.KnownAction
import com.yonatankarp.reroll.dnd.character.CharacterBuild
import com.yonatankarp.reroll.dnd.character.Pregen
import com.yonatankarp.reroll.dnd.check.Dc
import com.yonatankarp.reroll.dnd.condition.Condition
import com.yonatankarp.reroll.dnd.damage.DamageType
import com.yonatankarp.reroll.dnd.dice.D20Face
import com.yonatankarp.reroll.dnd.difficulty.PartyShare
import com.yonatankarp.reroll.dnd.encounter.DndEncounter
import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.dnd.grid.battlemap.MapObject
import com.yonatankarp.reroll.dnd.grid.battlemap.Picture
import com.yonatankarp.reroll.dnd.grid.battlemap.Placement
import com.yonatankarp.reroll.dnd.grid.ground.Terrain
import com.yonatankarp.reroll.dnd.rest.Rest
import com.yonatankarp.reroll.dnd.shop.Merchant
import com.yonatankarp.reroll.dnd.spellcasting.Spell
import com.yonatankarp.reroll.dnd.treasure.Coins
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.content.ContentId
import com.yonatankarp.reroll.kernel.encounter.Encounter
import com.yonatankarp.reroll.kernel.event.SystemEvent

/** What happened to the D&D state. Each carries the outcome, never what the rules would work it out from. */
sealed interface DndEvent : SystemEvent {
    /** Something that happened to one actor: found treasure and trades also change the party's gold. */
    sealed interface ToActor : DndEvent {
        val actor: ActorId
    }

    /**
     * The [actor] took damage of [type] after its defences, as a [critical] hit or not, [massive] enough to kill
     * outright or not, leaving its Death Saving Throws [deathSaves] when it changed them; null when it left them as they
     * were. [amount] is the damage told, after Undead Fortitude's cut, what went past 0 included, and [held] the part
     * Undead Fortitude kept off, holding it at 1 Hit Point: the damage taken, which the rules weigh, is the two together.
     * A save made before damage kept them has none, and since the rules, not the fold, work the failures out, such
     * a save loads each hit on a dying party member without the Death Saving Throws it failed. The [type] is null in a
     * save from before damage kept its type.
     */
    data class Damaged(
        override val actor: ActorId,
        val amount: Int,
        val critical: Boolean,
        val massive: Boolean,
        val type: DamageType? = null,
        val deathSaves: Actor.DeathSaves? = null,
        val held: Int = 0,
    ) : ToActor {
        init {
            require(amount >= 0) { "Damage can't be $amount" }
            require(held >= 0) { "Damage held off can't be $held" }
        }
    }

    /** The [actor] regained [amount] Hit Points, already kept under its maximum. */
    data class Healed(override val actor: ActorId, val amount: Int) : ToActor {
        init {
            require(amount >= 0) { "Healing can't be $amount" }
        }
    }

    data class TempHpGained(override val actor: ActorId, val amount: Int) : ToActor {
        init {
            require(amount >= 0) { "Temporary Hit Points can't be $amount" }
        }
    }

    /**
     * The [actor] rolled a Death Saving Throw: [counts] is the roll the d20 counts as (the natural roll, or what a
     * feature turns it into), [total] that with what is added, and [setAside] the other d20 of a save with Advantage,
     * null for one die. [natural] is the face the d20 showed where it counts as a higher one, null where it counts as
     * itself.
     */
    data class DeathSaveRolled(
        override val actor: ActorId,
        val counts: D20Face,
        val total: Int,
        val setAside: D20Face? = null,
        val natural: D20Face? = null,
    ) : ToActor {
        init {
            require(natural == null || natural < counts) { "A d20 that shows $natural does not count up to $counts" }
        }
    }

    /** Someone made the dying [actor] Stable. */
    data class Stabilized(override val actor: ActorId) : ToActor

    /** The [actor] came under [effect], after any it is already under. */
    data class EffectAdded(override val actor: ActorId, val effect: ActiveEffect) : ToActor

    /** Every effect [source] left on the [actor] ended: only [caster]'s when one is named. */
    data class EffectEnded(override val actor: ActorId, val source: ActiveEffect.Source, val caster: ActorId?) :
        ToActor

    /**
     * The [effect] on the [actor] ran out, every copy of it and nothing else: its time was up, or the creature took damage
     * that ends it; told to no one.
     */
    data class EffectRanOut(override val actor: ActorId, val effect: ActiveEffect) : ToActor

    /**
     * The [effect] on the [actor], lasting until the end of its caster's next turn, lasts until the end of this one, as
     * that turn has started.
     */
    data class EffectNarrowed(override val actor: ActorId, val effect: ActiveEffect) : ToActor {
        init {
            require(effect.lasts == ActiveEffect.Lasts.UntilCastersNextTurnEnds) {
                "Only an effect lasting until the end of its caster's next turn narrows, not one lasting ${effect.lasts}"
            }
        }
    }

    /**
     * The halt [caster]'s command left on the [actor] ended, as the turn it held ended; anything else the command left,
     * as a grovelling creature's Prone, stays.
     */
    data class HaltEnded(override val actor: ActorId, val caster: ActorId) : ToActor

    /**
     * The effects [source] left on the [actor], which it extends turn by turn itself, as Rage, last until the end of its
     * next turn again.
     */
    data class EffectExtended(override val actor: ActorId, val source: ActiveEffect.Source) : ToActor

    /** The [actor] began to concentrate on the spell that is the [source] of the effects it keeps up. */
    data class ConcentrationStarted(override val actor: ActorId, val source: ActiveEffect.Source) : ToActor

    /** The [actor]'s Concentration ended, and every effect it kept up with it, on whichever creature. */
    data class ConcentrationEnded(val actor: ActorId) : DndEvent

    /** The [actor] no longer has [condition], whatever gave it. */
    data class ConditionRemoved(override val actor: ActorId, val condition: Condition) : ToActor

    /** The [actor] gained [levels] of Exhaustion, or lost them when below 0. */
    data class ExhaustionChanged(override val actor: ActorId, val levels: Int) : ToActor

    /**
     * The [actor]'s Hit Points fell to [hp], its maximum, as what had raised that maximum ended with the fight; told to no
     * one.
     */
    data class HitPointsLowered(override val actor: ActorId, val hp: Int) : ToActor {
        init {
            require(hp >= 0) { "Hit Points can't be $hp" }
        }
    }

    /** The [actor]'s ordeal of coming back from the dead now takes [penalty] off its D20 Tests: 0 when it is over. */
    data class OrdealChanged(override val actor: ActorId, val penalty: Int) : ToActor {
        init {
            require(penalty >= 0) { "An ordeal's penalty can't be $penalty" }
        }
    }

    /**
     * The dead [actor] returned to life with [hp] Hit Points, its Death Saving Throws reset; it is attuned to no magic
     * item, since attunement ended when it died.
     */
    data class Revived(override val actor: ActorId, val hp: Int) : ToActor {
        init {
            require(hp >= 1) { "A creature revives with 1 or more Hit Points, not $hp" }
        }
    }

    /** The sixth level of Exhaustion killed the [actor]. */
    data class ExhaustedToDeath(override val actor: ActorId) : ToActor

    /**
     * The [actor] used up its turn's [part]: its Reaction taken on its own to cast [spell], as Shield, which is told;
     * null for any other part spent, and in a save from before the spell was kept. A stat block's Reaction spent on its
     * action printed at [place], as a Parry, is told too; null for any other, and in a save from before it was kept.
     */
    data class BudgetSpent(
        override val actor: ActorId,
        val part: Actor.Budget.Part,
        val spell: Spell.Id? = null,
        val place: Int? = null,
    ) : ToActor {
        init {
            require(place == null || place >= 0) { "A printed action's place is 0 or more, not $place" }
            require(spell == null || place == null) { "A Reaction is spent on a spell or a printed action, not both" }
        }
    }

    /** The [actor] has its action again, as Action Surge gives. */
    data class ActionRegained(override val actor: ActorId) : ToActor

    /** The [actor] has its Reaction again. */
    data class ReactionRegained(override val actor: ActorId) : ToActor

    /** The [actor] did what it may do only once a turn. */
    data class OncePerTurnUsed(override val actor: ActorId, val mark: Actor.TurnMark) : ToActor

    /** The [actor] spent [amount] of [resource]. */
    data class ResourceSpent(override val actor: ActorId, val resource: Actor.Resource, val amount: Int) : ToActor {
        init {
            require(amount >= 1) { "A resource is spent at least once, not $amount times" }
        }
    }

    /** The [actor] got back what [restoring] says of [resource]. */
    data class ResourceRestored(override val actor: ActorId, val resource: Actor.Resource, val restoring: Restoring) :
        ToActor {
        sealed interface Restoring {
            /** Everything spent of it. */
            data object All : Restoring

            /** This many uses of it, at most what was spent. */
            data class Uses(val count: Int) : Restoring {
                init {
                    require(count >= 1) { "A resource comes back at least once, not $count times" }
                }
            }
        }
    }

    /**
     * The party found [gold], and the [actor] took the [items], putting the [stowed] ones in its pack and keeping the
     * rest at hand; or, [held], the loot of a fight won without the player's character while the party was split, which
     * lies where it was won until no living member is left set apart.
     */
    class TreasureFound(
        override val actor: ActorId,
        val gold: Coins,
        items: List<ContentId>,
        stowed: List<ContentId>,
        val held: Boolean = false,
    ) : ToActor {
        val items: List<ContentId> = items.toList()
        val stowed: List<ContentId> = stowed.toList()

        override fun equals(other: Any?): Boolean = other is TreasureFound && other.actor == actor &&
            other.gold == gold && other.items == items && other.stowed == stowed && other.held == held

        override fun hashCode(): Int = listOf(actor, gold, items, stowed, held).hashCode()

        override fun toString(): String = "TreasureFound(actor=$actor, gold=$gold, items=$items, stowed=$stowed, held=$held)"
    }

    /**
     * The [actor] now keeps [stowed] in its pack and everything else it carries at hand, and is attuned to [attuned], in
     * the order it attuned to them.
     */
    class GearChanged(override val actor: ActorId, stowed: List<ContentId>, attuned: List<ContentId> = emptyList()) : ToActor {
        val stowed: List<ContentId> = stowed.toList()
        val attuned: List<ContentId> = attuned.toList()

        override fun equals(other: Any?): Boolean =
            other is GearChanged && other.actor == actor && other.stowed == stowed && other.attuned == attuned

        override fun hashCode(): Int = listOf(actor, stowed, attuned).hashCode()

        override fun toString(): String = "GearChanged(actor=$actor, stowed=$stowed, attuned=$attuned)"
    }

    /**
     * The [actor] traded [item] with [merchant] for [price]: [bought] it, putting it in its pack when [stowed], as found
     * gear goes, or sold it, a copy in the pack before one at hand, the first copy of a charged item taking its charges
     * with it. Buying spends the party's gold and counts against the merchant's stock; selling adds to the gold.
     */
    data class Traded(
        override val actor: ActorId,
        val merchant: Merchant,
        val item: ContentId,
        val price: Coins,
        val bought: Boolean,
        val stowed: Boolean,
    ) : ToActor {
        init {
            require(bought || !stowed) { "Only what is bought goes in the pack" }
        }
    }

    /**
     * The [actor] used up one [item] it carried, as a potion drunk, the [copy] it carries of a charged item, as a wand
     * destroyed with its last charge, taking its charges with it (the first, 0, for any other).
     */
    data class ItemUsed(override val actor: ActorId, val item: ContentId, val copy: Int = 0) : ToActor {
        init {
            require(copy >= 0) { "A copy is counted from 0, not $copy" }
        }
    }

    /** The [actor] spent [count] charges of the [copy] it carries of the charged [item], as a wand's to cast its spell. */
    data class ChargesSpent(override val actor: ActorId, val item: ContentId, val copy: Int, val count: Int) : ToActor {
        init {
            require(copy >= 0 && count >= 1) { "At least one charge is spent from a copy counted from 0" }
        }
    }

    /** The [copy] the [actor] carries of the charged [item] regained [count] of its spent charges, as a wand's at dawn. */
    data class ChargesRegained(override val actor: ActorId, val item: ContentId, val copy: Int, val count: Int) : ToActor {
        init {
            require(copy >= 0 && count >= 1) { "At least one charge is regained by a copy counted from 0" }
        }
    }

    /**
     * The [actor]'s [item], a light that burns fuel, as a lamp burns Oil, keeps [hours] of it while it is out, or, with
     * null, keeps none apart, as it is lit again and burns it.
     */
    data class FuelKept(override val actor: ActorId, val item: ContentId, val hours: Int?) : ToActor {
        init {
            require(hours == null || hours >= 1) { "A light kept out keeps some fuel" }
        }
    }

    /**
     * The [actor] took a [rest], after which it has [spent] what is still spent. A Long Rest also heals it to its [maxHp],
     * unless a disease has it [keepHp], and takes away its Temporary Hit Points, its Death Saving Throws and a level of
     * Exhaustion, unless a disease has it [keepExhaustion]. Over the whole rest it [healed] Hit Points and spent
     * [hitDiceSpent] Hit Dice, which the rest's events before this one already gave it.
     */
    data class Rested(
        override val actor: ActorId,
        val rest: Rest,
        val maxHp: Int,
        val spent: Actor.Spent,
        val healed: Int,
        val hitDiceSpent: Int,
        val keepHp: Boolean = false,
        val keepExhaustion: Boolean = false,
    ) : ToActor {
        init {
            require(maxHp >= 1) { "A creature has 1 or more Hit Points at most, not $maxHp" }
            require(healed >= 0) { "A rest heals 0 or more Hit Points, not $healed" }
            require(hitDiceSpent >= 0) { "A rest spends 0 or more Hit Dice, not $hitDiceSpent" }
        }
    }

    /** [hours] passed outside a fight, as the party went on to another scene: what lingers runs down by them. */
    data class TimePassed(val hours: Int) : DndEvent {
        init {
            require(hours >= 1) { "Time passes an hour or more, not $hours" }
        }
    }

    /** The party's [rest] is over, [hours] after it began. */
    data class RestFinished(val rest: Rest, val hours: Int) : DndEvent {
        init {
            require(hours >= 1) { "A rest lasts an hour or more, not $hours" }
        }
    }

    /** The story caught the [caught] side unaware in the party's next fight, as after a Stealth check. */
    data class SurpriseSet(val caught: Actor.Side) : DndEvent

    /**
     * The story set the party's [actor] apart from the rest of it, or brought it back when not [apart], only between
     * fights: one apart is not placed in the party's fights, but only in those for the members set apart, caught by a
     * scene's damage aimed at the party or resting with the party until it rejoins, unless every living member is
     * apart, when those apart are the party and none is away from it. Damage aimed at the player's character catches it
     * apart. The rejoin that leaves no living member apart releases the loot held meanwhile.
     */
    data class ApartChanged(override val actor: ActorId, val apart: Boolean) : ToActor

    /** The story left the [pending] condition on its bearer for the party's next fight. */
    data class ConditionPending(val pending: PendingCondition) : ToActor {
        override val actor: ActorId get() = pending.actor
    }

    /** The party paid [gold], or all it had when that was less. */
    data class GoldSpent(val gold: Coins) : DndEvent

    /**
     * The party is in the environmental [effects] from now on, as the story puts it there, and out of any it was in
     * before: none leaves them otherwise.
     */
    class EnvironmentEntered(effects: List<ContentId>) : DndEvent {
        val effects: List<ContentId> = effects.toList()

        override fun equals(other: Any?): Boolean = other is EnvironmentEntered && other.effects == effects

        override fun hashCode(): Int = effects.hashCode()

        override fun toString(): String = "EnvironmentEntered($effects)"
    }

    /**
     * The [actor] now plays the character of [build], at [hp] Hit Points, carrying [inventory] in place of what it
     * carried. What it had stowed stays stowed. The [pregen] it is, when it is one; null for a hero built on the sheet,
     * and in a save from before the pregen was kept. The [name] it goes by from now on; null for a hero whose class
     * gives it no name of its own, which is then called by its species and class, and in a save from before names were
     * kept.
     */
    class CharacterChosen(
        override val actor: ActorId,
        val build: CharacterBuild,
        inventory: List<ContentId>,
        val hp: Int,
        val pregen: Pregen.Id? = null,
        val name: String? = null,
    ) : ToActor {
        val inventory: List<ContentId> = inventory.toList()

        init {
            require(hp >= 1) { "A character starts with 1 or more Hit Points, not $hp" }
        }

        override fun equals(other: Any?): Boolean = other is CharacterChosen && other.actor == actor &&
            other.build == build && other.inventory == inventory && other.hp == hp && other.pregen == pregen &&
            other.name == name

        override fun hashCode(): Int = listOf(actor, build, inventory, hp, pregen, name).hashCode()

        override fun toString(): String =
            "CharacterChosen(actor=$actor, build=$build, inventory=$inventory, hp=$hp, pregen=$pregen, name=$name)"
    }

    /** The [actor] went up a level, taking [entry], and now has [hp] Hit Points: what it had and what the level added. */
    data class CharacterAdvanced(
        override val actor: ActorId,
        val entry: CharacterBuild.LevelEntry,
        val hp: Int,
    ) : ToActor {
        init {
            require(hp >= 0) { "Hit Points can't be $hp" }
        }
    }

    /** The player's character earned [amount] Experience Points. */
    data class XpAwarded(val amount: Int) : DndEvent {
        init {
            require(amount >= 1) { "An award is 1 Experience Point or more, not $amount" }
        }
    }

    /** The [companion] thinks [by] better of the player's choice, or worse when it is below 0. */
    data class Approved(val companion: ActorId, val by: Int) : DndEvent {
        init {
            require(by != 0) { "Approval moves by more or less than 0" }
        }
    }

    /** The [actor] now has [spells] of its spellbook prepared, in the order it prepared them: all it has prepared. */
    class SpellsPrepared(override val actor: ActorId, spells: List<Spell.Id>) : ToActor {
        val spells: List<Spell.Id> = spells.toList()

        override fun equals(other: Any?): Boolean = other is SpellsPrepared && other.actor == actor && other.spells == spells

        override fun hashCode(): Int = listOf(actor, spells).hashCode()

        override fun toString(): String = "SpellsPrepared(actor=$actor, spells=$spells)"
    }

    /** The [actor] has Heroic Inspiration, whether or not it had it already. */
    data class InspirationGranted(override val actor: ActorId) : ToActor

    /** The story granted the [actor] the character [option], as a supernatural gift. */
    data class OptionGranted(override val actor: ActorId, val option: ContentId) : ToActor

    /** The [actor] could not even try a check made with [tool], as it carries no such tool. */
    data class ToolMissing(override val actor: ActorId, val tool: ContentId) : ToActor

    /** The [actor] caught a disease, as [infection] has it. */
    data class DiseaseCaught(override val actor: ActorId, val infection: Actor.Infection) : ToActor

    /** A disease the [actor] has came a Long Rest nearer to its symptoms, or was fought, and is now as [infection] has it. */
    data class DiseaseChanged(override val actor: ActorId, val infection: Actor.Infection) : ToActor

    /** The [actor] is cured of [disease], and what its symptoms left on it ends. */
    data class DiseaseCured(override val actor: ActorId, val disease: ContentId) : ToActor

    /** The [actor] spent its Heroic Inspiration. */
    data class InspirationSpent(override val actor: ActorId) : ToActor

    /**
     * A fight began: the [monsters] it fields joined the run, the [order] is everyone's Initiative, highest first,
     * [placement] is where each stood, [terrain] the ground it is fought on, [options] what the adventure planned for
     * how it may end, [loot] what the party finds if it wins, and [picture] the picture its map is cropped from, which
     * hides from the party what it has not seen (null: nothing is hidden), [plan] what the encounter said of how
     * it goes on, and [objects] what stands on its map that can be broken, each whole.
     */
    class CombatStarted(
        val encounter: Encounter.Id,
        monsters: List<Actor>,
        order: List<ActorId>,
        val placement: Placement,
        val terrain: Terrain,
        val options: Encounter.Options,
        val loot: DndEncounter.Loot?,
        /** The share of damage the party takes in this fight, as it was weighed at the start: null for the difficulty's. */
        val partyShare: PartyShare?,
        val picture: Picture? = null,
        val plan: FightPlan = FightPlan.NONE,
        objects: List<MapObject> = emptyList(),
        /** Whether the fight is fought wholly underwater. */
        val underwater: Boolean = false,
        /** The monster whose lair the fight is fought in; null outside any lair. */
        val lair: ActorId? = null,
    ) : DndEvent {
        val monsters: List<Actor> = monsters.toList()
        val order: List<ActorId> = order.toList()
        val objects: List<MapObject> = objects.toList()

        init {
            require(this.order.isNotEmpty()) { "A fight has someone in it" }
        }

        override fun equals(other: Any?): Boolean = other is CombatStarted && other.encounter == encounter &&
            other.monsters == monsters && other.order == order && other.placement.grid == placement.grid &&
            other.placement.positions == placement.positions && other.terrain == terrain &&
            other.options == options && other.loot == loot && other.partyShare == partyShare &&
            other.picture == picture && other.plan == plan && other.objects == objects && other.underwater == underwater &&
            other.lair == lair

        override fun hashCode(): Int = listOf(
            encounter, monsters, order, placement.grid, placement.positions, terrain, options, loot, partyShare, picture,
            plan, objects, underwater, lair,
        ).hashCode()

        override fun toString(): String = "CombatStarted(encounter=$encounter, monsters=$monsters, order=$order, " +
            "grid=${placement.grid}, positions=${placement.positions}, terrain=$terrain, options=$options, loot=$loot, " +
            "partyShare=$partyShare, picture=$picture, plan=$plan, objects=$objects, underwater=$underwater, lair=$lair)"
    }

    /** The object [thing] on the fight's map took [amount] damage from [by], 0 or more, its defences and threshold had. */
    data class ObjectDamaged(val thing: MapObject.Id, val by: ActorId, val amount: Int) : DndEvent {
        init {
            require(amount >= 0) { "An object takes 0 damage or more, not $amount" }
        }
    }

    /** The object [thing] on the fight's map is destroyed, and the squares it filled ([opened]) are open ground. */
    class ObjectDestroyed(val thing: MapObject.Id, opened: Set<Square>) : DndEvent {
        val opened: Set<Square> = opened.toSet()

        override fun equals(other: Any?): Boolean = other is ObjectDestroyed && other.thing == thing && other.opened == opened

        override fun hashCode(): Int = listOf(thing, opened).hashCode()

        override fun toString(): String = "ObjectDestroyed(thing=$thing, opened=$opened)"
    }

    /** The door [thing] on the fight's map now stands [to]: open, or shut. */
    data class DoorChanged(val thing: MapObject.Id, val to: MapObject.Door) : DndEvent

    /** The party saw the [cells] of [picture]'s grid for the first time. */
    class SquaresSeen(val picture: Picture.Id, cells: Set<Square>) : DndEvent {
        val cells: Set<Square> = cells.toSet()

        init {
            require(this.cells.isNotEmpty()) { "Seeing squares sees at least one" }
        }

        override fun equals(other: Any?): Boolean = other is SquaresSeen && other.picture == picture && other.cells == cells

        override fun hashCode(): Int = listOf(picture, cells).hashCode()

        override fun toString(): String = "SquaresSeen(picture=$picture, cells=$cells)"
    }

    /** The party's share of damage in this fight was weighed again, on more foes seen, and came to less: [share]. */
    data class DamageShareLowered(val share: PartyShare) : DndEvent

    /**
     * In a fight, the [actor] moved to [to], spending [feet] of its movement, through the squares of [path] in order:
     * from the one it stood on to [to], or none where they were not kept, as for a move in place or a creature dragged.
     */
    class Moved(val actor: ActorId, val to: Square, val feet: Int, path: List<Square> = emptyList()) : DndEvent {
        val path: List<Square> = path.toList()

        init {
            require(feet >= 0) { "A move spends no feet or more, not $feet" }
            require(this.path.isEmpty() || (this.path.size > 1 && this.path.last() == to)) {
                "A move's path runs from where it stood to $to, not ${this.path}"
            }
        }

        override fun equals(other: Any?): Boolean =
            other is Moved && other.actor == actor && other.to == to && other.feet == feet && other.path == path

        override fun hashCode(): Int = listOf(actor, to, feet, path).hashCode()

        override fun toString(): String = "Moved(actor=$actor, to=$to, feet=$feet, path=$path)"
    }

    /** In a fight, [by] threw [item], which left its hand and landed on [at]. */
    data class WeaponThrown(val by: ActorId, val item: ContentId, val at: Square) : DndEvent

    /**
     * In a fight, the [actor] picked up the weapon at [place] among those lying where they landed, which it may do once
     * a turn.
     */
    data class ItemPickedUp(val actor: ActorId, val place: Int) : DndEvent {
        init {
            require(place >= 0) { "A weapon lies at place 0 or more, not $place" }
        }

        companion object {
            /** The mark picking something up leaves on the turn. */
            val MARK: Actor.TurnMark = Actor.TurnMark.of("pickedUp")
        }
    }

    /**
     * The fight ended: weapons lying where they landed go back to whoever threw them, the monsters leave, and the party
     * gets back its whole turn, up from 0 Hit Points at 1 unless dead, with no Death Saving Throws counted unless dead,
     * and with no effect left on it. What its encounter's monsters were kept as since the party last ran from it is
     * gone with them.
     */
    data object CombatEnded : DndEvent

    /**
     * The party ran from the fight of [encounter], and its monsters stay as [retreat] says they were until a Long Rest,
     * or until that fight ends another way.
     */
    data class Retreated(val encounter: Encounter.Id, val retreat: Retreat) : DndEvent

    /**
     * The [monsters] the fight's encounter keeps for later came into it, each on its square of [at] (none where the map
     * had no room): as a round began, or as their Initiative count came up, last in the order or just ahead of
     * [aheadOf].
     */
    data class MonstersArrived(val monsters: List<Actor>, val at: Map<ActorId, Square>, val aheadOf: ActorId? = null) : DndEvent

    /**
     * [actor], a monster, gave up the fight the [way] it did and is gone from it: out of the run, off the map and out of
     * the order, the turn staying with whoever has it.
     */
    data class LeftFight(val actor: ActorId, val way: Way) : DndEvent {
        /** How a monster gives up a fight. */
        enum class Way { Fled, Surrendered }
    }

    /**
     * The turn passed to the next in the order who is neither dead nor Stable, a new round when it came round, and that
     * creature has its whole turn to spend. What runs out with it is logged after it ([EffectRanOut], [EffectNarrowed]).
     */
    data object TurnAdvanced : DndEvent

    /** [actor] and [ally] traded places in the Initiative order, as Alert's Initiative Swap lets them. */
    data class InitiativeSwapped(val actor: ActorId, val ally: ActorId) : DndEvent

    /**
     * [searcher] searched for the foes that hid but saw none of them, in the dark or behind Total Cover, so it found no
     * one. It changes nothing.
     */
    data class SearchedBlind(val searcher: ActorId) : DndEvent

    /**
     * [target]'s ward, a spell it cast that answers [spell], stopped that spell: none of it reached [target]. It changes
     * nothing.
     */
    data class Warded(val target: ActorId, val spell: Spell.Id) : DndEvent

    /**
     * [attacker]'s attack with its [action] at [target] was lost, not made, for the reason [why]: nothing is rolled or spent
     * for it. It changes nothing.
     */
    data class AttackLost(val attacker: ActorId, val action: KnownAction.Id, val target: ActorId, val why: Why) : DndEvent {
        /** Why an attack was lost: its target [Down], standing [OutOfReach] of it, or [Moved] off where it provoked it. */
        enum class Why { Down, OutOfReach, Moved }
    }

    /**
     * The [actor] rolled one die that isn't a d20, for the log: a [sides]-sided die that showed [face], plus [bonus], for
     * [total], rolled as [what]. What the roll does is its own event after it (Healed, for a Hit Die spent on a Short
     * Rest). It changes nothing.
     */
    data class DieRolled(val actor: ActorId, val what: What, val sides: Int, val face: Int, val bonus: Int, val total: Int) : DndEvent {
        init {
            require(sides >= 2) { "A die has at least 2 sides, not $sides" }
            require(face in 1..sides) { "A d$sides can't show $face" }
            require(total == face + bonus) { "A d$sides showing $face plus $bonus totals ${face + bonus}, not $total" }
        }

        /** What a die was rolled as: a creature's Hit Die. */
        enum class What { HitDie, }
    }

    /**
     * The [actor] rolled a d20 for the log: [natural] is the die that counted, [total] that with its bonus, [against]
     * what it was rolled against, and [setAside] the other d20 of a roll with Advantage or Disadvantage, null for one die
     * and in a save from before rolls kept it. It changes nothing.
     */
    data class RollReported(
        val actor: ActorId,
        val natural: D20Face,
        val total: Int,
        val against: Against,
        val setAside: D20Face? = null,
    ) : DndEvent {
        /** A check or a saving throw reaches its DC; an attack roll succeeds when it hits. */
        val success: Boolean get() = when (against) {
            is Against.Check -> total >= against.dc.value
            is Against.Save -> total >= against.dc.value
            is Against.Attack -> against.outcome.hits
            is Against.Object -> against.outcome.hits
        }

        /** What a d20 was rolled against. */
        sealed interface Against {
            /**
             * A check, the DC it had to reach, and what it was [made] with and for; null in a save from before checks
             * kept it.
             */
            data class Check(val dc: Dc, val made: Made? = null) : Against {
                /** What a check was made with, and for what when that is told. */
                sealed interface Made {
                    /** A check with [skill]. */
                    data class WithSkill(val skill: Skill) : Made

                    /** A plain check of [ability]. */
                    data class OfAbility(val ability: Ability) : Made

                    /** A check made with [tool], beside [skill] where it names one. */
                    data class WithTool(val tool: ContentId, val skill: Skill?) : Made

                    /** A check with [skill] to escape a grapple. */
                    data class ToEscape(val skill: Skill) : Made

                    /** A check with [skill] to study [foe], which tells what the foe is on a success. */
                    data class ToStudy(val skill: Skill, val foe: ActorId) : Made
                }
            }

            /** A saving throw of [ability], and the DC it had to reach. */
            data class Save(val ability: Ability, val dc: Dc) : Against

            /**
             * An attack roll with [action] at [target], whose Armor Class with its cover was [armorClass], and what came
             * of it: a natural 1 misses and a natural 20 hits whatever the total, so the outcome is kept, not worked
             * out again. The [action] is null in a save from before attacks kept it.
             */
            data class Attack(
                val target: ActorId,
                val armorClass: Int,
                val outcome: AttackOutcome,
                val action: KnownAction.Id? = null,
            ) : Against

            /**
             * An attack roll with [action] at the object [thing] on the fight's map, whose Armor Class was [armorClass],
             * and what came of it.
             */
            data class Object(
                val thing: MapObject.Id,
                val armorClass: Int,
                val outcome: AttackOutcome,
                val action: KnownAction.Id,
            ) : Against
        }
    }
}

// Whether an attack roll with this outcome hits.
private val AttackOutcome.hits: Boolean
    get() = when (this) {
        AttackOutcome.Miss -> false
        is AttackOutcome.Hit -> true
    }
