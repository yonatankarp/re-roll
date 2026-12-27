package com.yonatankarp.reroll.dnd.creature.form

/**
 * What a creature in another creature's form keeps of its own, beside its Hit Points, its Hit Point Dice and what is
 * on it: its creature type, its Intelligence, Wisdom and Charisma (its mind), its class features and feats, its skill
 * and save proficiencies, or its spellcasting. All else comes from the form's stat block.
 */
// shortcut: only the creature type plays; a form keeping its mind, features, proficiencies or spells is never made, as
// the content reader tells each of those words; upgrade with D38a2's character routing.
enum class Kept { Type, Mind, Features, Proficiencies, Spells }
