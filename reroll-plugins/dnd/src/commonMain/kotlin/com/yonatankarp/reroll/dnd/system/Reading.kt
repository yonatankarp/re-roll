package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.ability.Skill
import com.yonatankarp.reroll.dnd.check.Dc
import com.yonatankarp.reroll.dnd.check.DndCheck
import com.yonatankarp.reroll.dnd.feature.Passive
import com.yonatankarp.reroll.dnd.spellcasting.Spell
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.content.ContentId
import com.yonatankarp.reroll.kernel.decision.Decision
import com.yonatankarp.reroll.kernel.decision.Next
import com.yonatankarp.reroll.kernel.dice.Dice
import com.yonatankarp.reroll.kernel.event.Occurrence
import com.yonatankarp.reroll.kernel.system.SystemResult

// Reading a Spell Scroll in a fight: the spell it holds cast without a slot, and the scroll used up once it is done.

/**
 * The Spell Scrolls [this] creature can read, each kind once, in the order it has them at hand, with the spell each
 * holds: a character in armour it is trained with ([trainedInItsArmour]) reads a scroll whose spell is on one of its
 * classes' lists, or any scroll with Use Magic Device ([Passive.AnyScroll]). The rules read a scroll whose spell makes
 * darts; one of any other spell is not offered yet.
 */
internal fun Actor.scrollsToRead(rulebook: Rulebook): List<Pair<ContentId, Spell>> {
    if (!trainedInItsArmour(rulebook)) return emptyList()
    return atHand().distinct().mapNotNull { scroll ->
        rulebook.item(scroll)?.spell?.takeIf { it.resolves is Spell.Resolution.Automatic.Darts && (readsAnyScroll || lists(it)) }
            ?.let { scroll to it }
    }
}

private val Actor.readsAnyScroll: Boolean get() = build?.passives.orEmpty().any { it is Passive.AnyScroll }

private fun Actor.lists(spell: Spell): Boolean = build?.classes.orEmpty().any { list -> list.spellList.any { it.id == spell.id } }

/**
 * The ways [this] creature can read each Spell Scroll it can ([scrollsToRead]) on its turn, with the part of its turn
 * the spell's casting time spends left, nothing barring it from spells and a creature in the spell's reach: all the
 * darts at each creature in reach, chosen one by one, or spread as it is read by its foes' Hit Points ([scrollPicksOf]).
 */
internal fun Actor.reads(state: DndState, rulebook: Rulebook): List<TurnChoice.Read> =
    scrollsToRead(rulebook).flatMap { (scroll, spell) ->
        val reached = if (canReadNow(spell)) state.inReachOf(this, spell, spell.side, rulebook) else emptyList()
        if (reached.isEmpty()) return@flatMap emptyList()
        val name = rulebook.itemNamed(scroll).name
        reached.map { TurnChoice.Read(scroll, name, TurnChoice.Cast.Aim.At(it.id, it.looks(rulebook))) } +
            TurnChoice.Read(scroll, name, TurnChoice.Cast.Aim.Choose(spell.targetsAbove(0))) +
            TurnChoice.Read(scroll, name, TurnChoice.Cast.Aim.LowestHitPoints)
    }

private fun Actor.canReadNow(spell: Spell): Boolean = when (spell.castingTime) {
    Spell.CastingTime.Action -> budget.action && !onSurgedAction
    Spell.CastingTime.BonusAction -> budget.bonusAction
    Spell.CastingTime.Reaction -> false
} && !barredFromSpells

/** The spell the Spell Scroll [scroll] holds. */
internal fun Rulebook.spellOfScroll(scroll: ContentId): Spell = checkNotNull(item(scroll)?.spell) { "$scroll holds no spell" }

/**
 * The check [this] creature makes before reading [spell] from a scroll, against 10 plus the spell's level: where the
 * spell is on its list and of a level above every spell slot it has, of its spellcasting ability; where it reads the
 * scroll by Use Magic Device instead, an Intelligence (Arcana) check for a spell above level 1. Null for a spell on its
 * list of a level it has a slot of, or a cantrip or level 1 spell read by Use Magic Device.
 */
// shortcut: a creature with Use Magic Device reading a spell on its own list above its slots checks Arcana, never its
// spellcasting ability, though printed it may pick either (weaker where that ability beats Intelligence (Arcana));
// upgrade when a reader can be asked which.
internal fun Actor.readingCheck(spell: Spell, rulebook: Rulebook): DndCheck.Rolled? {
    val highest = build?.spellSlots?.counts.orEmpty().indexOfLast { it > 0 } + 1
    val dc = Dc.of(READING_DC + spell.level.value)
    return when {
        lists(spell) && spell.level.value <= highest -> null
        readsAnyScroll -> DndCheck.OfSkill(Skill.Arcana, dc).takeIf { spell.level.value > RELIABLY_READ }
        else -> DndCheck.OfAbility(checkNotNull(spellAbility(rulebook)) { "${id.value} casts no spells" }, dc)
    }
}

/**
 * [reader] reads its Spell Scroll [scroll], whose spell's darts go as [aimed] puts them: first the check it needs
 * ([readingCheck]), whose failure wastes the scroll, used up then; otherwise the reader's hiding given away, the wards
 * against the spell offered, the darts striking one at a time, and the scroll used up once they have.
 */
internal fun DndState.read(
    reader: ActorId,
    scroll: ContentId,
    rulebook: Rulebook,
    dice: Dice,
    aimed: (Int) -> List<DndFrame.Dart.Aimed>,
): SystemResult<DndEvent, DndFrame, DndResume> {
    val reading = actors.getValue(reader)
    val spell = rulebook.spellOfScroll(scroll)
    val checked = reading.readingCheck(spell, rulebook)?.let { checkedInAFight(reading, it, rulebook, dice) }
    if (checked?.success == false) return SystemResult(events = checked.events + Occurrence.Own(DndEvent.ItemUsed(reader, scroll)))
    val aims = aimed(spell.targetsAbove(0).count)
    val targets = aims.map { aim ->
        when (aim) {
            is DndFrame.Dart.Aimed.At -> aim.target
        }
    }
    val darts = (wardsOffered(reader, spell.id, targets, rulebook) + aims.map { DndFrame.Dart(reader, spell.id, it) }).map { Next.Run(it) }
    return SystemResult(
        events = checked?.events.orEmpty() + reading.givenAway().map { Occurrence.Own(it) } + wardedAlready(spell.id, targets, rulebook),
        next = darts + Next.Run(DndFrame.UsedUp(reader, scroll)),
    )
}

/**
 * Where [frame]'s reader adds or takes back a dart of its scroll's spell, among the creatures in reach now; the decision
 * is told apart by the round, the scroll, how many darts it makes and those picked.
 */
internal fun DndState.readTargetsToPick(frame: DndFrame.ChooseReadTargets, rulebook: Rulebook): Decision<DndFrame, DndResume> {
    val reader = actors.getValue(frame.actor)
    val spell = rulebook.spellOfScroll(frame.scroll)
    val candidates = inReachOf(reader, spell, spell.side, rulebook).map { PickTargets.Candidate(it.id, it.hp) }
    return pickDecision(PickTargets(frame.actor, Picking.OfScroll(frame.scroll), candidates, spell.targetsAbove(0).count, true, frame.picked))
}

/** The part of its turn reading [scroll] spends: the part its spell's casting time spends. */
internal fun Rulebook.readingCost(scroll: ContentId): TurnCost = TurnCost.Part(spellOfScroll(scroll).castingTime.part)

private const val READING_DC = 10

// The highest spell level Use Magic Device reads with no check.
private const val RELIABLY_READ = 1
