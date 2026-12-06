package com.yonatankarp.reroll.dnd.character

import com.yonatankarp.reroll.dnd.dice.face
import com.yonatankarp.reroll.dnd.feature.Feature
import com.yonatankarp.reroll.dnd.feature.Passive
import com.yonatankarp.reroll.dnd.feature.featureId
import com.yonatankarp.reroll.dnd.progression.Level
import com.yonatankarp.reroll.kernel.content.ContentId

// Subclasses of plugins/rules/srd52/subclasses/*.yaml, as far as the rules read them: the features each grants, with
// only the passives the rules play.

/** Improved Critical: attack rolls land as Critical Hits on a 19 or 20. */
val IMPROVED_CRITICAL = Feature(featureId("improved-critical"), listOf(Passive.CriticalRange(face(19))))

/**
 * The Fighter's Champion: Improved Critical at level 3. Remarkable Athlete, granted beside it, has no passive the rules
 * play yet, so it is not here.
 */
val CHAMPION = Subclass(mapOf(Level.of(3) to listOf(IMPROVED_CRITICAL)))

/** A feature made up for a test: Critical Hits on an 18 or more. */
val KEEN = Feature(Feature.Id(requireNotNull(ContentId.parse("test:feature/keen"))), listOf(Passive.CriticalRange(face(18))))

/** A feature made up for a test: Critical Hits on a 17 or more. */
val KEENER =
    Feature(Feature.Id(requireNotNull(ContentId.parse("test:feature/keener"))), listOf(Passive.CriticalRange(face(17))))

/** A subclass made up for a test: Improved Critical then Keen at level 3, and Keener at level 5. */
val A_KEEN_SUBCLASS = Subclass(mapOf(Level.of(3) to listOf(IMPROVED_CRITICAL, KEEN), Level.of(5) to listOf(KEENER)))

/** A subclass made up for a test: Keen then Improved Critical at level 3. */
val A_KEEN_FIRST_SUBCLASS = Subclass(mapOf(Level.of(3) to listOf(KEEN, IMPROVED_CRITICAL)))
