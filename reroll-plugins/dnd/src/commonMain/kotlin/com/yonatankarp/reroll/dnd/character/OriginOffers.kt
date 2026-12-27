package com.yonatankarp.reroll.dnd.character

import com.yonatankarp.reroll.dnd.feature.OriginChoice

/**
 * What [choice] offers this character as it is made, in the order offered, every answer given so far counted: the
 * skills of the choice it isn't proficient in, the lineages it hasn't picked, the feats it hasn't taken, its
 * background's among them, and may take ([mayTake]), or every ability the choice lists. An offer can be empty, and the choice is then passed over.
 */
internal fun CharacterBuild.offered(choice: OriginChoice): List<OriginPick> = when (choice) {
    is OriginChoice.Skills -> choice.from.filter { it !in skills }.map(OriginPick::Proficiency)
    is OriginChoice.Lineage -> choice.lineages.filter { lineage -> features.none { it.id == lineage.id } }
        .map(OriginPick::Lineage)
    is OriginChoice.Feat -> choice.feats.filter { feat -> feats.none { it.id == feat.id } && mayTake(feat) }.map(OriginPick::OriginFeat)
    is OriginChoice.SpellAbility -> choice.from.map(OriginPick::SpellAbility)
}
