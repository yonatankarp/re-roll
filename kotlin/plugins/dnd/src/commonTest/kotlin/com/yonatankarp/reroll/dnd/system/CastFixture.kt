package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.dice.DiceExpression
import com.yonatankarp.reroll.dnd.dice.RollBonus
import com.yonatankarp.reroll.dnd.dice.ScriptedDice
import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.dnd.grid.marked
import com.yonatankarp.reroll.dnd.grid.terrainOf
import com.yonatankarp.reroll.dnd.spellcasting.BLESS
import com.yonatankarp.reroll.dnd.spellcasting.MAGIC_MISSILE
import com.yonatankarp.reroll.dnd.spellcasting.Spell
import com.yonatankarp.reroll.dnd.state.ActiveEffect
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.dnd.state.Modifier
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.decision.Decision
import com.yonatankarp.reroll.kernel.decision.Next
import com.yonatankarp.reroll.kernel.decision.Option

// The options a turn offers for the spells cast without an attack roll: Magic Missile's darts, Bless, Sacred Flame,
// Cure Wounds, Healing Word, Sleep and Mage Armor.

const val MAGIC_MISSILE_KEY = "spell:srd52:spell/magic-missile"
const val BLESS_KEY = "spell:srd52:spell/bless"
const val SACRED_FLAME_KEY = "spell:srd52:spell/sacred-flame"
const val CURE_WOUNDS_KEY = "spell:srd52:spell/cure-wounds"
const val HEALING_WORD_KEY = "spell:srd52:spell/healing-word"
const val SLEEP_KEY = "spell:srd52:spell/sleep"
const val MAGE_ARMOR_KEY = "spell:srd52:spell/mage-armor"

/** Sleep's offer: casting it, its area aimed next. */
val SLEEP_OFFER = castOption(SLEEP_KEY, "aim", "aim it")

/** The option that casts the spell of [key] at [creature], which looks as [looks] says, with a higher [slot] when named. */
fun castAt(key: String, creature: ActorId, looks: String, slot: Int? = null) =
    castOption(key, creature.value, "${creature.value} ($looks)", slot)

/** The option that casts the spell of [key] as [aim] (an id) says, in [words], with a higher [slot] when one is named. */
fun castOption(key: String, aim: String, words: String, slot: Int? = null) = Option(
    Option.Id("$key|$aim" + slot?.let { "|$it" }.orEmpty()),
    "$key: $words" + slot?.let { " (level $it slot)" }.orEmpty(),
)

/** Magic Missile's option to send all its darts at [foe], looking [looks], with a higher [slot] when one is named. */
fun magicMissileAt(foe: ActorId, looks: String = "unhurt", slot: Int? = null) =
    castOption(MAGIC_MISSILE_KEY, foe.value, "${foe.value} ($looks)", slot)

/** Magic Missile's option to choose where its [darts] go. */
fun choosingDarts(darts: Int = 3, slot: Int? = null) = castOption(MAGIC_MISSILE_KEY, "pick", "choose where $darts go", slot)

/** Magic Missile's option to send each dart at the foe with the fewest Hit Points. */
fun dartsAtTheWeakest(slot: Int? = null) = castOption(MAGIC_MISSILE_KEY, "all", "lowest HP first", slot)

/** Magic Missile's offers with the slot it would spend at one unhurt [foe], its three darts. */
fun magicMissileOffers(foe: ActorId) = listOf(magicMissileAt(foe), choosingDarts(), dartsAtTheWeakest())

/** Bless's offer: choosing up to [targets] creatures. */
fun blessOffer(targets: Int = 3, slot: Int? = null) = castOption(BLESS_KEY, "pick", "choose up to $targets targets", slot)

/** Magic Missile as the player's spell, by its id. */
val MAGIC_MISSILE_ID: Spell.Id = MAGIC_MISSILE.id

/** Bless as the player's spell, by its id. */
val BLESS_ID: Spell.Id = BLESS.id

/** The player casting the spell of [id] at [creature] on its turn, with a higher [slot] when one is named. */
fun castingAt(id: Spell.Id, creature: ActorId, slot: Int? = null): DndFrame =
    castingSpell(id, TurnChoice.Cast.Aim.At(creature, TurnChoice.Use.Looks.HitPoints(0)), slot)

/** The player choosing, on its turn, to cast [spell] as [aim] says, with a higher [slot] when one is named. */
fun castingSpell(spell: Spell.Id, aim: TurnChoice.Cast.Aim, slot: Int? = null): DndFrame =
    DndFrame.TakeAction(ActorId.PLAYER, TurnChoice.Cast(spell, aim, slot?.let(Spell.Level::of)))

/** The player choosing whom [spell] strikes, with a higher [slot] when one is named, having [picked] those so far. */
fun choosingTargets(spell: Spell.Id, picked: List<ActorId> = emptyList(), slot: Int? = null): DndFrame =
    DndFrame.ChooseTargets(ActorId.PLAYER, spell, slot?.let(Spell.Level::of), picked)

/** The decision [frame] asks in this state. */
fun DndState.askedBy(frame: DndFrame): Decision<DndFrame, DndResume> =
    when (val next = ARENA_RULES.runFrame(frame, this, ScriptedDice(emptyList())).next.single()) {
        is Next.Ask -> next.decision
        is Next.Run -> error("$frame asks nothing")
    }

/**
 * What Bless leaves on a creature it blesses, cast by [caster]: 1d4 to attack rolls, and 1d4 to saving throws, until
 * [runsOut], a minute on from the caster's turn in the first round unless the test says otherwise.
 */
fun blessedBy(caster: ActorId, runsOut: ActiveEffect.RunsOut? = ActiveEffect.RunsOut(caster, 11)): List<ActiveEffect> =
    listOf(RollBonus.Roll.AttackRolls, RollBonus.Roll.SavingThrows).map {
        ActiveEffect(
            BLESSING, caster, ActiveEffect.What.Changes(Modifier.Adds(RollBonus(it, DiceExpression.of("1d4")))),
            ActiveEffect.Lasts.WhileConcentrating, runsOut,
        )
    }

/** Bless as the source of what it leaves. */
val BLESSING: ActiveEffect.Source = ActiveEffect.Source.of(BLESS_KEY)

/** Open ground of 30 by 30 with a wall down column 3 from row 0 to row 4, between 1,2 and 5,2. */
val A_WALL_BETWEEN = terrainOf(List(30) { ".".repeat(30) }.marked('#', *(0..4).map { Square(3, it) }.toTypedArray()))
