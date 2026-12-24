package com.yonatankarp.reroll.dnd.spellcasting

// Spells of plugins/rules/srd52/spells/core.yaml the rules don't cast yet, each learned for the story only, and whether
// what it does counts.

/** Light, a cantrip that lights a place: it acts. */
val LIGHT = StorySpell(spellId("light"), Spell.Level.of(0), acts = true)

/** Mage Hand, a cantrip whose hand moves things the rules don't follow: it only tells. */
val MAGE_HAND = StorySpell(spellId("mage-hand"), Spell.Level.of(0), acts = false)

/** Charm Person, a level 1 spell that befriends a humanoid the rules don't follow: it acts. */
val CHARM_PERSON = StorySpell(spellId("charm-person"), Spell.Level.of(1), acts = true)
