package com.yonatankarp.reroll.dnd.yaml

import com.yonatankarp.reroll.dnd.character.CharacterBuild

/** What a build picked at a level, in words: the kind of pick, and the skills, content or variant picked. */
fun seen(answer: CharacterBuild.Answer): String = when (answer) {
    is CharacterBuild.Answer.Skills -> "skills ${answer.values.sorted()}"
    is CharacterBuild.Answer.Expertise -> "expertise ${answer.values.sorted()}"
    is CharacterBuild.Answer.Spells -> "spells ${answer.spells.map { it.id.toString() }}"
    is CharacterBuild.Answer.Feats -> "feats ${answer.feats.map { it.id.toString() }}"
    is CharacterBuild.Answer.WeaponMastery -> "weapon mastery ${answer.weapons.map { it.toString() }}"
    is CharacterBuild.Answer.Variant -> "variant ${answer.variant.name}"
    is CharacterBuild.Answer.Subclass -> "subclass ${answer.subclass.id}"
    is CharacterBuild.Answer.Lineage -> "lineage ${answer.lineage.name}"
    is CharacterBuild.Answer.Invocation -> "invocation ${answer.invocation.feature.id}"
    is CharacterBuild.Answer.SpellAbility -> "spell ability ${answer.ability}"
    is CharacterBuild.Answer.Abilities -> "abilities ${answer.increases}"
}

/** What a pregen's file says it picked at a level, in the words [seen] gives a build's picks. */
fun seen(answer: PregenEntry.Answer): String = when (answer) {
    is PregenEntry.Answer.Skills -> "skills ${answer.skills.sorted()}"
    is PregenEntry.Answer.Expertise -> "expertise ${answer.skills.sorted()}"
    is PregenEntry.Answer.Spells -> "spells ${answer.spells.map { it.toString() }}"
    is PregenEntry.Answer.Feats -> "feats ${answer.feats.map { it.toString() }}"
    is PregenEntry.Answer.WeaponMastery -> "weapon mastery ${answer.weapons.map { it.toString() }}"
    is PregenEntry.Answer.Variant -> "variant ${answer.feature} ${answer.variant}"
}
