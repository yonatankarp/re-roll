package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.ability.Ability
import com.yonatankarp.reroll.dnd.ability.Skill
import com.yonatankarp.reroll.dnd.action.KnownAction
import com.yonatankarp.reroll.dnd.character.CharacterBuild
import com.yonatankarp.reroll.dnd.character.CharacterClass
import com.yonatankarp.reroll.dnd.character.Pregen
import com.yonatankarp.reroll.dnd.check.Dc
import com.yonatankarp.reroll.dnd.condition.Condition
import com.yonatankarp.reroll.dnd.damage.DamageType
import com.yonatankarp.reroll.dnd.dice.D20Face
import com.yonatankarp.reroll.dnd.dice.Edge
import com.yonatankarp.reroll.dnd.feature.Feature
import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.dnd.monster.Monster
import com.yonatankarp.reroll.dnd.rest.Rest
import com.yonatankarp.reroll.dnd.rest.RestStart
import com.yonatankarp.reroll.dnd.shop.Shop
import com.yonatankarp.reroll.dnd.spellcasting.Spell
import com.yonatankarp.reroll.dnd.state.ActiveEffect
import com.yonatankarp.reroll.dnd.treasure.Coins
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.content.ContentId
import com.yonatankarp.reroll.kernel.frame.SystemFrame

/** A step the D&D rules run themselves. */
sealed interface DndFrame : SystemFrame {
    /**
     * A step that rolls a D20 Test of a creature that may spend a Luck Point on it first: [luck] says what it chose,
     * null until it is asked, so it is asked once.
     */
    sealed interface Lucked : DndFrame {
        val luck: Luck?

        /** The same step, with what was chosen. */
        fun lucked(luck: Luck): Lucked
    }

    /** The player chose to play [pregen]. */
    data class CharacterChosen(val pregen: Pregen) : DndFrame

    /** The player starts making a hero on the sheet: a ready hero of [ready]'s class, or with none, from nothing. */
    data class StartSheet(val ready: CharacterClass?) : DndFrame

    /** The player makes [change] to [sheet]. */
    data class ChangeSheet(val sheet: Sheet, val change: SheetChange) : DndFrame

    /** [actor] does what it chose with its turn. */
    data class TakeAction(val actor: ActorId, val choice: TurnChoice, override val luck: Luck? = null) : Lucked {
        override fun lucked(luck: Luck): TakeAction = copy(luck = luck)
    }

    /**
     * [actor] moves to [to], by the way there that gives the fewest Opportunity Attacks, or by the [shorter] way that
     * gives more, where the player chose it.
     */
    data class Move(val actor: ActorId, val to: Square, val shorter: Boolean = false) : DndFrame

    /**
     * [actor] ends its walk on [to], having spent [feet] of its movement, once any Opportunity Attacks it provoked are
     * made: not when they left it down, nor with no movement left to spend. Those it [dragged] and still holds come
     * along to their squares without spending their own movement. The walk goes through the squares of [path], from
     * the one it set out from to [to], or none where they were not kept.
     */
    class FinishMove(
        val actor: ActorId,
        val to: Square,
        val feet: Int,
        dragged: List<Walk.Dragged> = emptyList(),
        path: List<Square> = emptyList(),
    ) : DndFrame {
        val dragged: List<Walk.Dragged> = dragged.toList()
        val path: List<Square> = path.toList()

        init {
            require(this.path.isEmpty() || (this.path.size > 1 && this.path.last() == to)) {
                "A walk's path runs from where it set out to $to, not ${this.path}"
            }
        }

        override fun equals(other: Any?): Boolean = other is FinishMove && other.actor == actor && other.to == to &&
            other.feet == feet && other.dragged == dragged && other.path == path

        override fun hashCode(): Int = listOf(actor, to, feet, dragged, path).hashCode()

        override fun toString(): String = "FinishMove(actor=$actor, to=$to, feet=$feet, dragged=$dragged, path=$path)"
    }

    /** [actor] has run from the fight: the party gets away unless it is down; a monster leaves it alone. */
    data class Escape(val actor: ActorId) : DndFrame

    /** [actor] chose not to move after all. */
    data class Stay(val actor: ActorId) : DndFrame

    /**
     * [attacker] makes an attack roll with its [action] at [target]; one [withoutModifier], as Cleave's, deals no
     * damage from the ability's modifier when it is above 0, and a levelled spell is cast with a [slot] of that level.
     * An attack that leapt to [target] has [leapt] from the creatures it struck before, the first first. A spell attack
     * whose caster picks its damage type deals the [type] picked as it was cast, or with none picked yet the one its
     * target takes the most from. An [opportunity] attack is an Opportunity Attack [target] provoked, standing on
     * [provokedFrom] (none for a creature with no square), where it stood as it set out: the walk's Opportunity Attacks
     * come before it moves. Its [luck] is what was chosen of a Luck Point before it is rolled: the attacker's for
     * Advantage, or the target's to give it Disadvantage ([Luck.Imposed]). A roll made [again] is the reroll of one already
     * made, which spent the Reaction an Opportunity Attack costs on the first roll.
     */
    data class AttackRoll(
        val attacker: ActorId,
        val action: KnownAction.Id,
        val target: ActorId,
        val withoutModifier: Boolean = false,
        val slot: Spell.Level? = null,
        val leapt: List<ActorId> = emptyList(),
        val type: DamageType? = null,
        val opportunity: Boolean = false,
        val provokedFrom: Square? = null,
        override val luck: Luck? = null,
        val again: Boolean = false,
    ) : Lucked {
        override fun lucked(luck: Luck): AttackRoll = copy(luck = luck)
    }

    /**
     * [attacker]'s hit with its [action] on [target] is dealt: a [critical] one, rolled with [edge] (Advantage only when
     * Disadvantage did not cancel it), a levelled spell's with the [slot] it was cast with, one that [leapt] to it from
     * the creatures it struck before, of the damage [type] picked for it, with the features [riding] on it, picked in that
     * order, once the attacker has [settled] on them.
     */
    data class ApplyHit(
        val attacker: ActorId,
        val action: KnownAction.Id,
        val target: ActorId,
        val critical: Boolean,
        val edge: Edge,
        val withoutModifier: Boolean = false,
        val slot: Spell.Level? = null,
        val leapt: List<ActorId> = emptyList(),
        val type: DamageType? = null,
        val riding: List<Feature.Id> = emptyList(),
        val settled: Boolean = false,
    ) : DndFrame {
        init {
            require(riding.distinct().size == riding.size) { "A feature rides a hit once" }
        }
    }

    /**
     * [attacker]'s attack with its [action], a levelled spell's cast with a [slot] of that level, leaps on from [from], the
     * creature it just hit, having [leapt] to it from those it struck before, keeping the damage [type] it dealt.
     */
    data class Leap(
        val attacker: ActorId,
        val action: KnownAction.Id,
        val from: ActorId,
        val slot: Spell.Level?,
        val leapt: List<ActorId> = emptyList(),
        val type: DamageType? = null,
    ) : DndFrame

    /** [thrower]'s [weapon], thrown at [target], leaves its hand and lands on the ground, hit or miss. */
    data class ThrowWeapon(val thrower: ActorId, val weapon: ContentId, val target: ActorId) : DndFrame

    /**
     * [attacker] spends its Heroic Inspiration to roll its missed attack with [action] at [target] again, a levelled
     * spell with the [slot] already spent on it, one that [leapt] to it from the creatures it struck before, of the
     * damage [type] picked for it, an [opportunity] attack still the Opportunity Attack [target] provoked from
     * [provokedFrom], keeping the higher of its two d20s ([kept], null for one die) and what its effects' dice [added],
     * and the Luck Point chosen before its first roll ([luck]), so it is not asked again.
     */
    data class Reroll(
        val attacker: ActorId,
        val action: KnownAction.Id,
        val target: ActorId,
        val withoutModifier: Boolean = false,
        val slot: Spell.Level? = null,
        val leapt: List<ActorId> = emptyList(),
        val type: DamageType? = null,
        val opportunity: Boolean = false,
        val provokedFrom: Square? = null,
        val kept: D20Face? = null,
        val added: Int = 0,
        val luck: Luck? = null,
    ) : DndFrame

    /** [attacker] keeps its miss with [action] at [target]. */
    data class KeepTheMiss(val attacker: ActorId, val action: KnownAction.Id, val target: ActorId) : DndFrame

    /** [actor] swaps Initiative with [ally], right after Initiative is rolled. */
    data class SwapInitiative(val actor: ActorId, val ally: ActorId) : DndFrame

    /** The one asked to swap Initiative keeps its place in the order. */
    data object KeepPlace : DndFrame

    /** Between fights, [caster] casts its [spell] on [target], as a ritual where [ritual] says. */
    data class CastBetween(val caster: ActorId, val spell: Spell.Id, val ritual: Boolean, val target: ActorId) : DndFrame

    /** [reactor] takes [reaction] with its Reaction to what [trigger] tells of. */
    data class React(val reactor: ActorId, val reaction: Reaction, val trigger: Trigger) : DndFrame

    /** [reactor] lets what [trigger] tells of pass, keeping its Reaction. */
    data class LetPass(val reactor: ActorId, val trigger: Trigger) : DndFrame

    /**
     * The [targets] still to save against [caster]'s [spell], one after another, against damage already [rolled], each
     * keeping Concentration through its damage before the next saves, then what the failures before them [released] (a
     * flight), once a target before them was offered a Reaction or made its Concentration save.
     */
    class SavesAgainst(
        val caster: ActorId,
        val spell: Spell.Id,
        rolled: Map<DamageType, Int>,
        targets: List<ActorId>,
        released: List<DndFrame>,
        override val luck: Luck? = null,
    ) : Lucked {
        val rolled: Map<DamageType, Int> = rolled.toMap()
        val targets: List<ActorId> = targets.toList()
        val released: List<DndFrame> = released.toList()

        override fun lucked(luck: Luck): SavesAgainst = SavesAgainst(caster, spell, rolled, targets, released, luck)

        override fun equals(other: Any?): Boolean = other is SavesAgainst && other.caster == caster && other.spell == spell &&
            other.rolled == rolled && other.targets == targets && other.released == released && other.luck == luck

        override fun hashCode(): Int = listOf(caster, spell, rolled, targets, released, luck).hashCode()

        override fun toString(): String =
            "SavesAgainst(caster=$caster, spell=$spell, rolled=$rolled, targets=$targets, released=$released, luck=$luck)"
    }

    /**
     * [actor]'s save action printed at [place] forced on [targets] still to save, one after another, against damage
     * already [rolled], then what an earlier step [released], once a target before them was offered a Reaction, made its
     * Concentration save or was asked about a Luck Point. Its [luck] is the first one's choice.
     */
    class SavesAgainstAction(
        val actor: ActorId,
        val place: Int,
        rolled: Map<DamageType, Int>,
        targets: List<ActorId>,
        released: List<DndFrame>,
        override val luck: Luck? = null,
    ) : Lucked {
        val rolled: Map<DamageType, Int> = rolled.toMap()
        val targets: List<ActorId> = targets.toList()
        val released: List<DndFrame> = released.toList()

        init {
            require(place >= 0) { "An action is printed at a place of 0 or more, not $place" }
            require(this.targets.isNotEmpty()) { "A save action is forced on someone" }
            require(this.rolled.values.all { it >= 0 }) { "Damage rolled is never negative: ${this.rolled}" }
        }

        override fun lucked(luck: Luck): SavesAgainstAction = SavesAgainstAction(actor, place, rolled, targets, released, luck)

        override fun equals(other: Any?): Boolean = other is SavesAgainstAction && other.actor == actor && other.place == place &&
            other.rolled == rolled && other.targets == targets && other.released == released && other.luck == luck

        override fun hashCode(): Int = listOf(actor, place, rolled, targets, released, luck).hashCode()

        override fun toString(): String =
            "SavesAgainstAction(actor=$actor, place=$place, rolled=$rolled, targets=$targets, released=$released, luck=$luck)"
    }

    /**
     * [attacker]'s spell attack with its [action] at [target] going off in its burst, hit or miss: the [caught]
     * creatures still to save, one after another, in the Initiative order, against damage already [rolled], each with
     * the cover it has from [target]'s square, each keeping Concentration through its damage before the next saves,
     * then what an earlier step [released], once a creature before them was offered a Reaction, made its Concentration
     * save or was asked about a Luck Point. Its [luck] is the first one's choice. A stat block's save action that fills
     * an area aimed at [target] goes off in one too, the foe it is meant to catch first, its cone, line or emanation
     * with the cover had from the [attacker]'s square.
     */
    class Burst(
        val attacker: ActorId,
        val action: KnownAction.Id,
        val target: ActorId,
        rolled: Map<DamageType, Int>,
        caught: List<ActorId>,
        released: List<DndFrame>,
        override val luck: Luck? = null,
    ) : Lucked {
        val rolled: Map<DamageType, Int> = rolled.toMap()
        val caught: List<ActorId> = caught.toList()
        val released: List<DndFrame> = released.toList()

        init {
            require(this.caught.isNotEmpty()) { "A burst catches someone" }
            require(this.rolled.values.all { it >= 0 }) { "Damage rolled is never negative: ${this.rolled}" }
        }

        override fun lucked(luck: Luck): Burst = Burst(attacker, action, target, rolled, caught, released, luck)

        override fun equals(other: Any?): Boolean = other is Burst && other.attacker == attacker && other.action == action &&
            other.target == target && other.rolled == rolled && other.caught == caught && other.released == released &&
            other.luck == luck

        override fun hashCode(): Int = listOf(attacker, action, target, rolled, caught, released, luck).hashCode()

        override fun toString(): String =
            "Burst(attacker=$attacker, action=$action, target=$target, rolled=$rolled, caught=$caught, released=$released, luck=$luck)"
    }

    /**
     * Whether the one [trigger] befell may react to it, looked at once what set it off has landed, or, for a spell that
     * targets it, before any of the spell lands.
     */
    data class OfferReaction(val trigger: Trigger.Queued) : DndFrame

    /** [actor]'s sure action [action] doing what it does to [target], after any Reaction to it was answered. */
    data class SureDone(val actor: ActorId, val action: KnownAction.Id.Printed, val target: ActorId) : DndFrame

    /**
     * What [attacker]'s miss with its [action] at [target] still deals: half its damage, as Potent Cantrip or the spell
     * itself gives, a levelled spell's cast with a slot of [slot], of the damage [type] picked for it.
     */
    data class ApplyMiss(
        val attacker: ActorId,
        val action: KnownAction.Id,
        val target: ActorId,
        val slot: Spell.Level? = null,
        val type: DamageType? = null,
    ) : DndFrame

    /** What [attacker]'s miss with its [action] at [target] does by its mastery. */
    data class MasteryMiss(val attacker: ActorId, val action: KnownAction.Id, val target: ActorId) : DndFrame

    /** What [attacker]'s hit with its [action] on [target], having [dealt] that much damage, adds by its mastery. */
    data class MasteryHit(val attacker: ActorId, val action: KnownAction.Id, val target: ActorId, val dealt: Int) :
        DndFrame

    /**
     * [actor] chooses, one by one, the creatures its [spell] strikes, cast with the higher [slot] chosen or else the
     * lowest that will do, having [picked] those so far (a creature once for each dart aimed at it).
     */
    class ChooseTargets(val actor: ActorId, val spell: Spell.Id, val slot: Spell.Level?, picked: List<ActorId>) : DndFrame {
        val picked: List<ActorId> = picked.toList()

        override fun equals(other: Any?): Boolean = other is ChooseTargets && other.actor == actor &&
            other.spell == spell && other.slot == slot && other.picked == picked

        override fun hashCode(): Int = listOf(actor, spell, slot, picked).hashCode()

        override fun toString(): String = "ChooseTargets(actor=$actor, spell=$spell, slot=$slot, picked=$picked)"
    }

    /** [actor] casts its [spell] at the creatures it [picked], with the higher [slot] chosen or else the lowest that will do. */
    class CastAt(val actor: ActorId, val spell: Spell.Id, val slot: Spell.Level?, picked: List<ActorId>) : DndFrame {
        val picked: List<ActorId> = picked.toList()

        override fun equals(other: Any?): Boolean = other is CastAt && other.actor == actor && other.spell == spell &&
            other.slot == slot && other.picked == picked

        override fun hashCode(): Int = listOf(actor, spell, slot, picked).hashCode()

        override fun toString(): String = "CastAt(actor=$actor, spell=$spell, slot=$slot, picked=$picked)"
    }

    /**
     * [actor] chooses, one by one, the creatures its [feature]'s way of being used at [activation] works on, having
     * [picked] those so far.
     */
    class ChooseFeatureTargets(val actor: ActorId, val feature: Feature.Id, val activation: Int, picked: List<ActorId>) :
        DndFrame {
        val picked: List<ActorId> = picked.toList()

        override fun equals(other: Any?): Boolean = other is ChooseFeatureTargets && other.actor == actor &&
            other.feature == feature && other.activation == activation && other.picked == picked

        override fun hashCode(): Int = listOf(actor, feature, activation, picked).hashCode()

        override fun toString(): String =
            "ChooseFeatureTargets(actor=$actor, feature=$feature, activation=$activation, picked=$picked)"
    }

    /** [actor] uses its [feature]'s way of being used at [activation] on the creatures it [picked]. */
    class UseFeatureOn(val actor: ActorId, val feature: Feature.Id, val activation: Int, picked: List<ActorId>) : DndFrame {
        val picked: List<ActorId> = picked.toList()

        override fun equals(other: Any?): Boolean = other is UseFeatureOn && other.actor == actor &&
            other.feature == feature && other.activation == activation && other.picked == picked

        override fun hashCode(): Int = listOf(actor, feature, activation, picked).hashCode()

        override fun toString(): String = "UseFeatureOn(actor=$actor, feature=$feature, activation=$activation, picked=$picked)"
    }

    /** [actor] chooses, one by one, where the darts of the Spell Scroll [scroll] it reads go, having [picked] those so far. */
    class ChooseReadTargets(val actor: ActorId, val scroll: ContentId, picked: List<ActorId>) : DndFrame {
        val picked: List<ActorId> = picked.toList()

        override fun equals(other: Any?): Boolean = other is ChooseReadTargets && other.actor == actor &&
            other.scroll == scroll && other.picked == picked

        override fun hashCode(): Int = listOf(actor, scroll, picked).hashCode()

        override fun toString(): String = "ChooseReadTargets(actor=$actor, scroll=$scroll, picked=$picked)"
    }

    /** [actor] reads the Spell Scroll [scroll], its darts at the creatures it [picked]. */
    class ReadAt(val actor: ActorId, val scroll: ContentId, picked: List<ActorId>) : DndFrame {
        val picked: List<ActorId> = picked.toList()

        override fun equals(other: Any?): Boolean = other is ReadAt && other.actor == actor && other.scroll == scroll &&
            other.picked == picked

        override fun hashCode(): Int = listOf(actor, scroll, picked).hashCode()

        override fun toString(): String = "ReadAt(actor=$actor, scroll=$scroll, picked=$picked)"
    }

    /** [actor]'s [item], whose spell is done, used up. */
    data class UsedUp(val actor: ActorId, val item: ContentId) : DndFrame

    /** [actor] aims its [spell]'s area, cast with the higher [slot] chosen or else the lowest that will do. */
    data class AimingArea(val actor: ActorId, val spell: Spell.Id, val slot: Spell.Level?) : DndFrame

    /** [actor] casts its [spell] with its area aimed at [square], with the higher [slot] chosen or else the lowest that will do. */
    data class CastInArea(val actor: ActorId, val spell: Spell.Id, val slot: Spell.Level?, val square: Square) : DndFrame

    /** [caster]'s [spell] gives [target], which failed its save, the [command] picked. */
    data class GiveCommand(
        val caster: ActorId,
        val spell: Spell.Id,
        val target: ActorId,
        val command: Spell.Resolution.Save.OnFail.Commanded.Command,
    ) : DndFrame

    /** [caster]'s [spell] gives [target], which failed its save, the [condition] picked. */
    data class GiveCondition(val caster: ActorId, val spell: Spell.Id, val target: ActorId, val condition: Condition) : DndFrame

    /** [chooser] gives [target], which failed its save against what [source] does, the [form] picked. */
    data class TakeForm(val chooser: ActorId, val source: ActiveEffect.Source, val target: ActorId, val form: Monster.Id) : DndFrame

    /**
     * [actor], having failed its save against [from]'s spell, flees from it with its Reaction, its way chosen where the
     * creatures stand once those that fled before it have moved.
     */
    data class FleeFrom(val actor: ActorId, val from: ActorId) : DndFrame

    /** [caster]'s mark from [source] on [target] hinders its checks with the [ability] picked. */
    data class Hinder(val caster: ActorId, val source: ActiveEffect.Source, val target: ActorId, val ability: Ability) : DndFrame

    /** [caster]'s [spell] adds its dice to [target]'s checks with the [skill] picked. */
    data class Guide(val caster: ActorId, val spell: Spell.Id, val target: ActorId, val skill: Skill) : DndFrame

    /** One dart of [caster]'s [spell] strikes where it is [aimed], dealing the spell's damage. */
    data class Dart(val caster: ActorId, val spell: Spell.Id, val aimed: Aimed) : DndFrame {
        /** Where a dart goes. */
        sealed interface Aimed {
            /** At [target]; once an earlier dart dropped it, its damage is lost on it. */
            data class At(val target: ActorId) : Aimed
        }
    }

    /** [actor] makes a Constitution save against [dc] to keep its Concentration through the damage it just took. */
    data class ConcentrationSave(val actor: ActorId, val dc: Dc, override val luck: Luck? = null) : Lucked {
        override fun lucked(luck: Luck): ConcentrationSave = copy(luck = luck)
    }

    /** The creature whose turn it is chose to do something else after all. */
    data object ChooseSomethingElse : DndFrame

    /**
     * [actor] has done what it chose: whoever's turn it is ends it when nothing is left for it to do, or when it is
     * down or Incapacitated.
     */
    data class AfterAction(val actor: ActorId) : DndFrame

    /** The turn of whoever's turn it is ends, and the next one's begins. */
    data object EndTurn : DndFrame

    /** What the effect from [source] on [actor] deals it as its turn ends. */
    data class TurnEndDamage(val actor: ActorId, val source: ActiveEffect.Source) : DndFrame

    /** The turn of whoever's turn it is ends, once what its end deals is dealt, and the next one's begins. */
    data object FinishTurn : DndFrame

    /**
     * The moment right after the turn of whoever's turn it is ended, when the monsters after [after] in the Initiative
     * order, round to that one, may each take a Legendary Action: [after] is the one whose turn ended as the moment
     * opens, and then the last that took one. [luck] is what the foe of the save the next one forces chose of a Luck
     * Point; the moment is rerun with it, and picks the same option and foe, as nothing has changed since it was asked.
     */
    data class LegendaryMoment(val after: ActorId, override val luck: Luck? = null) : Lucked {
        override fun lucked(luck: Luck): LegendaryMoment = copy(luck = luck)
    }

    /** The turn of whoever's turn it is, ended, passes to the next one's. */
    data object PassTurn : DndFrame

    /** Whether the fight is over: one side beaten, or the player's character dead. */
    data object CheckCombatEnd : DndFrame

    /** A moment the player's character chooses what to put on or take off, having chosen [step] times already. */
    sealed interface ChoosingGear : DndFrame {
        val step: Int
    }

    /** The player's character chooses what to put on of what was just found, the [gold] and the [items]. */
    class GearStep(override val step: Int, val gold: Coins, items: List<ContentId>) : ChoosingGear {
        val items: List<ContentId> = items.toList()

        init {
            require(step >= 0) { "A choice has been made no times or more, not $step" }
        }

        override fun equals(other: Any?): Boolean =
            other is GearStep && other.step == step && other.gold == gold && other.items == items

        override fun hashCode(): Int = listOf(step, gold, items).hashCode()

        override fun toString(): String = "GearStep(step=$step, gold=$gold, items=$items)"
    }

    /** The player's character, resting, chooses what to put on or take off of everything it carries. */
    data class GearAtRest(override val step: Int) : ChoosingGear {
        init {
            require(step >= 0) { "A choice has been made no times or more, not $step" }
        }
    }

    /** The player's character takes [item] from its pack and puts it on, then chooses again after [step]. */
    data class Equip(val item: ContentId, val step: ChoosingGear) : DndFrame

    /** The player's character puts [item] it has at hand in its pack, then chooses again after [step]. */
    data class Stow(val item: ContentId, val step: ChoosingGear) : DndFrame

    /** The player's character attunes to the magic [item], then chooses again after [step]. */
    data class Attune(val item: ContentId, val step: ChoosingGear) : DndFrame

    /** The player's character ends its attunement to the magic [item], then chooses again after [step]. */
    data class Unattune(val item: ContentId, val step: ChoosingGear) : DndFrame

    /** The player's character keeps its gear, or its prepared spells, as they are. */
    data object CarryOn : DndFrame

    /** The player is shown the wares of [shop], having traded there [step] times already. */
    data class ShopStep(val step: Int, val shop: Shop) : DndFrame {
        init {
            require(step >= 0) { "A trade has been made no times or more, not $step" }
        }
    }

    /** The player buys [item] at the shop of [step], then is shown its wares again. */
    data class Buy(val item: ContentId, val step: ShopStep) : DndFrame

    /** The player sells [item] at the shop of [step], then is shown its wares again. */
    data class Sell(val item: ContentId, val step: ShopStep) : DndFrame

    /** The player leaves the shop. */
    data object LeaveShop : DndFrame

    /** The player's character rests an hour, spending Hit Dice to heal while it chooses to, or changing its gear. */
    data class ShortRestStep(val start: RestStart) : DndFrame

    /** The player's character spends its next Hit Die to heal. */
    data class SpendHitDie(val start: RestStart) : DndFrame

    /** The player's character changes its gear while resting, then goes on resting. */
    data class GearWhileResting(val start: RestStart) : DndFrame

    /** The party's other members spend their Hit Dice until healed, and the Short Rest ends. */
    data class CompanionsSpend(val start: RestStart) : DndFrame

    /** The party's [rest], begun as [start] has it, ends, and gives back what it gives. */
    data class FinishRest(val rest: Rest, val start: RestStart) : DndFrame

    /**
     * The player's character [actor] is asked what to prepare of its spellbook, for the [reason] it is asked: after a
     * level, a spell for each one more it prepares; after a Long Rest, whether to change what it has prepared.
     */
    data class PrepareStep(val actor: ActorId, val reason: Reason) : DndFrame {
        /** Going up a level, or finishing a Long Rest. */
        enum class Reason { Levelled, LongRest }
    }

    /**
     * The [actor] prepares [spell] of its spellbook in place of [replacing], or with none, as one more, then is asked
     * again for the same [reason].
     */
    data class PreparePick(
        val actor: ActorId,
        val reason: PrepareStep.Reason,
        val spell: Spell.Id,
        val replacing: Spell.Id?,
    ) : DndFrame

    /** The [actor] is asked which spell of its spellbook to prepare in place of [replacing]. */
    data class PrepareReplace(val actor: ActorId, val replacing: Spell.Id) : DndFrame

    /** Every living party member goes up a level: the player answering what it asks, the others by the policy. */
    data object AdvanceParty : DndFrame

    /**
     * The player's character goes up a level, having [answered] the level's choices so far, in the order asked: the next
     * is asked, or the level is taken once nothing is left to ask.
     */
    class BuildStep(
        val actor: ActorId,
        answered: List<CharacterBuild.Answer>,
        /** How the player picked to take the level's Hit Points when the run asks each time: null until asked. */
        val hitPoints: HitPointsPick? = null,
    ) : DndFrame {
        val answered: List<CharacterBuild.Answer> = answered.toList()

        override fun equals(other: Any?): Boolean =
            other is BuildStep && other.actor == actor && other.answered == answered && other.hitPoints == hitPoints

        override fun hashCode(): Int = listOf(actor, answered, hitPoints).hashCode()

        override fun toString(): String = "BuildStep(actor=$actor, answered=$answered, hitPoints=$hitPoints)"

        /** The fixed value or a roll of the Hit Die. */
        enum class HitPointsPick { Average, Roll }
    }
}
