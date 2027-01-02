package com.yonatankarp.reroll.dnd.yaml

import com.yonatankarp.reroll.dnd.damage.Damage
import com.yonatankarp.reroll.dnd.spellcasting.CantripTier
import com.yonatankarp.reroll.dnd.spellcasting.Spell

/**
 * What a spell does, as far as a caster can tell: its level, its range, the part of the turn it takes, its
 * Concentration, whether a higher slot adds to it, whether it strikes only creatures its caster sees, and how it
 * resolves, its damage seen at every cantrip tier and every slot from its own level up, as doubled averages for
 * ACreature, so a spell read from a file is compared with one the rules are tested with.
 */
data class SpellSeen(
    val level: Int,
    val range: Int,
    val castingTime: Spell.CastingTime,
    val concentration: Int?,
    val upcasts: Boolean,
    val seen: Boolean,
    val resolves: List<Any?>,
)

/** What [spell] does, as [SpellSeen] sees it. */
fun seen(spell: Spell): SpellSeen =
    SpellSeen(spell.level.value, spell.range, spell.castingTime, spell.concentration, spell.upcasts, spell.seen, resolves(spell))

/** What the spell [entry] reads to does, as [SpellSeen] sees it, or null when it reads to none. */
fun seen(entry: SpellEntry): SpellSeen? = entry.spell?.let(::seen)

// The levels above its own a spell is seen cast at.
private const val HIGHER = 3

private fun resolves(spell: Spell): List<Any?> = when (val resolves = spell.resolves) {
    is Spell.Resolution.Attack -> listOf(
        "attack",
        CantripTier.entries.map { seen(resolves.damageAt(it)) },
        slots(spell).map { seen(resolves.damageWith(spell.levelsAbove(it))) },
        slots(spell).map { resolves.laterDamageWith(spell.levelsAbove(it)) },
        resolves.onHit,
        resolves.halvesOnAMiss,
        resolves.types,
        resolves.leap,
        slots(spell).map { spell.beamsAt(CantripTier.BelowFive, spell.levelsAbove(it)) },
    )
    is Spell.Resolution.Save -> listOf(
        "save",
        resolves.ability,
        resolves.area,
        when (val failed = resolves.onFail) {
            is Spell.Resolution.Save.OnFail.Afflicts, is Spell.Resolution.Save.OnFail.Commanded, is Spell.Resolution.Save.OnFail.Modifies,
            is Spell.Resolution.Save.OnFail.Picked,
            is Spell.Resolution.Save.OnFail.Polymorphs,
            -> failed
            is Spell.Resolution.Save.OnFail.Damages -> listOf(
                CantripTier.entries.map { seen(failed.damageAt(it)) },
                slots(spell).map { seen(failed.damageWith(spell.levelsAbove(it))) },
                failed.rider,
                failed.halved,
            )
        },
        (0..HIGHER).map(resolves::targetsAbove),
        resolves.together,
    )
    is Spell.Resolution.Automatic.Darts -> listOf(
        "darts",
        resolves.side,
        (0..HIGHER).map(resolves::targetsAbove),
        seen(resolves.damage),
    )
    is Spell.Resolution.Automatic.Gives -> listOf(
        "gives",
        resolves.side,
        (0..HIGHER).map(resolves::targetsAbove),
        seen(resolves.gift),
    )
}

private fun seen(gift: Spell.Resolution.Automatic.Gift): Any = when (gift) {
    is Spell.Resolution.Automatic.Bonuses -> gift.bonuses
    is Spell.Resolution.Automatic.Guidance -> gift.dice to gift.skills
    is Spell.Resolution.Automatic.Healing -> (0..HIGHER).map(gift::diceAbove)
    is Spell.Resolution.Automatic.Cure -> gift.conditions
    is Spell.Resolution.Automatic.Ward, is Spell.Resolution.Automatic.Toughness, is Spell.Resolution.Automatic.Mark,
    is Spell.Resolution.Automatic.Favor, is Spell.Resolution.Automatic.Revival, is Spell.Resolution.Automatic.Glows,
    Spell.Resolution.Automatic.Stabilize,
    -> gift
}

private fun slots(spell: Spell): List<Spell.Level> = (spell.level.value..9).map(Spell.Level::of)

private fun seen(damage: Damage): Pair<Int, Any> = damage.amount.doubledAverage(ACreature) to damage.type
