package com.yonatankarp.reroll.dnd.yaml

import com.yonatankarp.reroll.dnd.damage.Damage
import com.yonatankarp.reroll.dnd.spellcasting.CantripTier
import com.yonatankarp.reroll.dnd.spellcasting.Spell

/**
 * What a spell does, as far as a caster can tell: its level, its range, the part of the turn it takes, its
 * Concentration, whether a higher slot adds to it, and how it resolves, its damage seen at every cantrip tier and every
 * slot from its own level up, as doubled averages for ACreature, so a spell read from a file is compared with one the
 * rules are tested with.
 */
data class SpellSeen(
    val level: Int,
    val range: Int,
    val castingTime: Spell.CastingTime,
    val concentration: Int?,
    val upcasts: Boolean,
    val resolves: List<Any?>,
)

/** What [spell] does, as [SpellSeen] sees it. */
fun seen(spell: Spell): SpellSeen =
    SpellSeen(spell.level.value, spell.range, spell.castingTime, spell.concentration, spell.upcasts, resolves(spell))

/** What the spell [entry] reads to does, as [SpellSeen] sees it, or null when it reads to none. */
fun seen(entry: SpellEntry): SpellSeen? = entry.spell?.let(::seen)

// The levels above its own a spell is seen cast at.
private const val HIGHER = 3

private fun resolves(spell: Spell): List<Any?> = when (val resolves = spell.resolves) {
    is Spell.Resolution.Attack -> listOf(
        "attack",
        CantripTier.entries.map { seen(spell.damageAt(it)) },
        slots(spell).map { seen(spell.damageWith(it)) },
        slots(spell).map { spell.laterDamageWith(it) },
        resolves.onHit,
        resolves.halvesOnAMiss,
    )
    is Spell.Resolution.Save -> listOf(
        "save",
        resolves.ability,
        resolves.area,
        when (val failed = resolves.onFail) {
            is Spell.Resolution.Save.OnFail.Afflicts, is Spell.Resolution.Save.OnFail.Commanded -> failed
            is Spell.Resolution.Save.OnFail.Damages -> CantripTier.entries.map { seen(spell.damageAt(it)) }
        },
    )
    is Spell.Resolution.Automatic -> listOf(
        "automatic",
        resolves.side,
        (0..HIGHER).map(resolves::targetsAbove),
        resolves.damage?.let(::seen),
        resolves.bonuses,
        resolves.healing?.let { healing -> (0..HIGHER).map(healing::diceAbove) },
        resolves.ward,
        resolves.toughness,
        resolves.cure?.conditions,
        resolves.mark,
    )
}

private fun slots(spell: Spell): List<Spell.Level> = (spell.level.value..9).map(Spell.Level::of)

private fun seen(damage: Damage): Pair<Int, Any> = damage.amount.doubledAverage(ACreature) to damage.type
