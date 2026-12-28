package com.yonatankarp.reroll.yaml.library

/** What a book's heading is: linked to an entity, structural, or missing the entity of the [kind] it should have. */
sealed interface Verdict {
    val heading: Heading

    /** The kind of the entity linked, `structural`, or the kind the heading should have. */
    val kind: String

    /** Linked to the [entity], of its [kind], and to the [others] where it states several entries' rules. */
    data class Linked(override val heading: Heading, val entity: Entity, val others: List<Entity> = emptyList()) : Verdict {
        override val kind: String get() = entity.kind

        /** Every entity the heading is linked to, the [entity] first. */
        val entities: List<Entity> get() = listOf(entity) + others
    }

    /** No entity: the heading is part of the book's structure. */
    data class Structural(override val heading: Heading) : Verdict {
        override val kind: String get() = STRUCTURAL
    }

    /** Missing an entity of the [kind] the heading should have, `unclassified` when no rule says. */
    data class Missing(override val heading: Heading, override val kind: String) : Verdict
}

/** What a rule calls a heading that is part of the book's structure, and names no entity. */
const val STRUCTURAL = "structural"
