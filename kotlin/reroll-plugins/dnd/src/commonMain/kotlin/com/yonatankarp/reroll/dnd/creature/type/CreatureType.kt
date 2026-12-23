package com.yonatankarp.reroll.dnd.creature.type

import com.yonatankarp.reroll.dnd.ability.Skill

/**
 * The kind of creature a stat block or a character's species is, with the skill a Study of it checks: Arcana for the
 * magical and the unnatural, Nature for beasts, oozes and plants, Religion for the divine and the dead, and History for
 * the rest.
 */
enum class CreatureType(val studiedWith: Skill) {
    Aberration(Skill.Arcana),
    Beast(Skill.Nature),
    Celestial(Skill.Religion),
    Construct(Skill.Arcana),
    Dragon(Skill.Arcana),
    Elemental(Skill.Arcana),
    Fey(Skill.Arcana),
    Fiend(Skill.Religion),
    Giant(Skill.History),
    Humanoid(Skill.History),
    Monstrosity(Skill.Arcana),
    Ooze(Skill.Nature),
    Plant(Skill.Nature),
    Undead(Skill.Religion),
}
