package com.yonatankarp.reroll.dnd.character

import com.yonatankarp.reroll.dnd.ability.Ability
import com.yonatankarp.reroll.dnd.ability.Ability.Strength
import com.yonatankarp.reroll.dnd.ability.Skill.Arcana
import com.yonatankarp.reroll.dnd.spellcasting.ACID_ARROW
import com.yonatankarp.reroll.dnd.spellcasting.Spell
import com.yonatankarp.reroll.dnd.spellcasting.spellId
import com.yonatankarp.reroll.dnd.state.ActiveEffect

// A spell of any form, as True Polymorph's creature into creature, made a level 4 spell here so a level 7 wizard knows
// it: a foe failing a Wisdom save takes the form of a stat block of any creature type at a Challenge Rating no higher
// than its own, keeping nothing of its own but its Hit Points, with the form's Hit Points as Temporary Hit Points; the
// form lasts while the wizard concentrates, once none are left as well. And the wizard who knows it.

/** The spell of any form, 60 feet, concentration up to an hour. */
val ANY_FORM = Spell(
    spellId("any-form"), Spell.Level.of(4), 60,
    Spell.Resolution.Save(Ability.Wisdom, Spell.Resolution.Save.OnFail.Polymorphs(emptySet(), emptySet(), untilNoTempHp = false)),
    seen = true,
    concentration = 60,
)

/** What the spell of any form leaves on its target. */
val ANY_FORMING = ActiveEffect.Source.ofSpell(ANY_FORM.id)

/** A level 7 sage wizard who learned the spell of any form at level 7. */
val anyFormingBuild = buildOf(
    wizardScores, SAGE, wizardIncrease,
    listOf(
        wizardFirstLevelKnowing(),
        level(WIZARD, expertise(Arcana)),
        level(WIZARD, spells(ACID_ARROW)),
        level(WIZARD, increase(Strength to 2)),
        level(WIZARD),
        level(WIZARD),
        level(WIZARD, spells(ANY_FORM)),
    ),
).built()
