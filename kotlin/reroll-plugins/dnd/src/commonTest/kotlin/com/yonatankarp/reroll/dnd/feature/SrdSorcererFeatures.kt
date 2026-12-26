package com.yonatankarp.reroll.dnd.feature

import com.yonatankarp.reroll.dnd.formula.Formula
import com.yonatankarp.reroll.dnd.rest.Rest
import com.yonatankarp.reroll.dnd.spellcasting.CHROMATIC_ORB
import com.yonatankarp.reroll.dnd.spellcasting.COMMAND
import com.yonatankarp.reroll.kernel.content.ContentId

// The Sorcerer's Innate Sorcery and Draconic Spells of plugins/rules/srd52 (features/sorcerer.yaml), as far as the
// rules read them.

/**
 * Innate Sorcery: as a Bonus Action, for 1 minute, Advantage on the attack rolls of the sorcerer's spells and 1 more to
 * their save DC. Two uses, all back on a Long Rest.
 */
val INNATE_SORCERY = Feature(
    featureId("innate-sorcery"),
    "Innate Sorcery",
    emptyList(),
    Feature.Uses(Pool.of("innate-sorcery"), Formula(2, emptyList(), null), mapOf(Rest.Long to Feature.Uses.Recharge.All)),
    listOf(
        Feature.Activation(
            Feature.Activation.Cost.BonusAction,
            Pool.of("innate-sorcery"),
            Feature.Activation.Effect.Lasting(
                listOf(
                    Feature.Activation.Effect.Lasting.Change.AdvantageOnSpellAttacks,
                    Feature.Activation.Effect.Lasting.Change.SpellSaveDcBonus(Formula(1, emptyList(), null)),
                ),
                minutes = 1, endsConcentration = false, extended = false,
            ),
            null,
            Feature.Activation.Reach.Itself,
        ),
    ),
)

/** Font of Magic: as far as Sorcery Incarnate reads it, the seven Sorcery Points of a level 7 sorcerer, back on a Long Rest. */
val FONT_OF_MAGIC = Feature(
    featureId("font-of-magic"),
    "Font of Magic",
    emptyList(),
    Feature.Uses(Pool.of("sorcery-points"), Formula(7, emptyList(), null), mapOf(Rest.Long to Feature.Uses.Recharge.All)),
    emptyList(),
)

/**
 * Sorcery Incarnate: with no use of Innate Sorcery left, Innate Sorcery for the Bonus Action and 2 Sorcery Points, with
 * all its changes.
 */
val SORCERY_INCARNATE = Feature(
    featureId("sorcery-incarnate"),
    "Sorcery Incarnate",
    emptyList(),
    null,
    listOf(
        Feature.Activation(
            Feature.Activation.Cost.BonusAction,
            listOf(Feature.Activation.Spend(Pool.of("sorcery-points"), 2)),
            INNATE_SORCERY.activations.single().effect,
            null,
            Feature.Activation.Reach.Itself,
            insteadOf = Pool.of("innate-sorcery"),
        ),
    ),
)

/** Draconic Spells: of its level 3 spells, Chromatic Orb and Command, the ones the rules play, always prepared. */
val DRACONIC_SPELLS = Feature(
    featureId("draconic-spells"),
    "Draconic Spells",
    listOf(Passive.PreparedSpells(listOf(CHROMATIC_ORB, COMMAND))),
    null,
    emptyList(),
)

/** A feat made up for a test, whose feature keeps Command always prepared. */
val A_COMMANDING_FEAT = Feat(
    Feat.Id(requireNotNull(ContentId.parse("test:feat/commanding"))),
    Feature(
        Feature.Id(requireNotNull(ContentId.parse("test:feature/commanding"))), "Commanding",
        listOf(Passive.PreparedSpells(listOf(COMMAND))), null, emptyList(),
    ),
)
