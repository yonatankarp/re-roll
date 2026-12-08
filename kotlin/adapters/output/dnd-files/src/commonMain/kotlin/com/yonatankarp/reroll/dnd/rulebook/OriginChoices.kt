package com.yonatankarp.reroll.dnd.rulebook

import com.yonatankarp.reroll.dnd.feature.OriginChoice
import com.yonatankarp.reroll.dnd.yaml.FeatEntry
import com.yonatankarp.reroll.dnd.yaml.OriginQuestion
import com.yonatankarp.reroll.kernel.content.ContentId

/**
 * What [questions], asked by [from] as a character is made, offer, in the order asked: skills or abilities as written,
 * lineages as features, or the origin feats the rules play, asked only when there is one. Null, found, when a lineage
 * is not played.
 */
internal fun originChoices(questions: List<OriginQuestion>, shelf: Shelf, feats: Feats, from: ContentId): List<OriginChoice>? =
    questions.mapNotNull { question ->
        when (question) {
            is OriginQuestion.Asked -> question.choice
            is OriginQuestion.Lineage ->
                OriginChoice.Lineage(question.id, question.options.map { shelf.feature(it, from) ?: return null })
            is OriginQuestion.OriginFeat ->
                feats.ofCategory(FeatEntry.Category.Origin).takeIf { it.isNotEmpty() }?.let { OriginChoice.Feat(question.id, it) }
        }
    }
