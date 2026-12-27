package com.yonatankarp.reroll.yaml.library

/** The kinds world entries' ids name: lore whose names are common words, linked by another book only where asked. */
private val WORLD = WORLD_KINDS.values.toSet()

/**
 * The entities coverage reads, found by the keys of their names ([bySlug]), by the trailing words of their ids' names
 * ([bySuffix]), and by id ([byId]). An adventure's own entities are found by id only.
 */
class EntityIndex(entities: List<Entity>) {
    private val slugs = mutableMapOf<String, MutableList<Entity>>()
    private val bySuffix = mutableMapOf<String, MutableList<Entity>>()
    val byId: Map<String, Entity> = entities.associateBy { it.id }

    /** The entities each key names: a name's slug and its singular, an id's name, and a name's slug without its parentheses. */
    val bySlug: Map<String, List<Entity>> get() = slugs

    init {
        for (entity in entities) {
            if (entity.linkOnly) continue
            val tail = entity.id.substringAfter('/')
            val name = slug(entity.name)
            for (key in linkedSetOf(name, singular(name), tail, slug(entity.name.replace(PARENTHESES, "")))) slugs.add(key, entity)
            val parts = tail.split("-")
            for (i in 1 until parts.size) bySuffix.add(parts.drop(i).joinToString("-"), entity)
        }
    }

    /**
     * Where a heading is matched: in a [book] of an [edition], among entities of the [kinds] named or of any kind
     * (null), whether a rule says the heading names an entity ([asked]), and an adventure book's [adventure] kinds,
     * which other books' entities must be of, or null for a book that is no adventure.
     */
    data class Scope(val book: String, val edition: String, val kinds: List<String>?, val asked: Boolean, val adventure: List<String>?)

    /** The entity of the scope's edition the [heading] names, of its own book first, or null when none is. */
    fun match(heading: String, scope: Scope): Entity? {
        fun sameBook(entity: Entity) = entity.ofBook == scope.book
        val asked = scope.asked || scope.kinds != null
        fun fits(entity: Entity) =
            entity.edition == scope.edition &&
                (scope.kinds == null || entity.kind in scope.kinds) &&
                // Lore's names are common words (a ship's station named for a god, Encounters): another book's needs a rule asking.
                (entity.kind !in WORLD || sameBook(entity) || scope.kinds != null) &&
                // A rules glossary's names are common words (Light, Slow, Adventure): it needs a rule asking even in its own book.
                (!entity.lore || scope.kinds != null) &&
                (asked || scope.adventure == null || sameBook(entity) || entity.kind in scope.adventure)
        val variants = Variants.of(heading)

        // Of the same book first, then one whose whole name is the key.
        fun find(key: String, wide: Boolean): Entity? {
            fun rank(entity: Entity) = (if (sameBook(entity)) 0 else 2) + (if (slug(entity.name) == key) 0 else 1)
            return slugs[key].orEmpty().filter { fits(it) && (wide || sameBook(it)) }
                .fold<Entity, Entity?>(null) { best, entity -> if (best == null || rank(entity) < rank(best)) entity else best }
        }
        variants.named.firstNotNullOfOrNull { find(it, true) }?.let { return it }
        // Loose keys reach other books only where a rule says the heading names an entity.
        variants.loose.firstNotNullOfOrNull { find(it, asked) }?.let { return it }
        if (!asked) return null
        // A class feature or a lineage whose id ends with the name, when only one in the book does.
        for (key in variants.named + variants.loose) {
            if (key.length <= 3) continue
            val hits = (bySuffix[key].orEmpty() + bySuffix["$key-lineage"].orEmpty()).filter { fits(it) && sameBook(it) }
            if (hits.size == 1) return hits.single()
        }
        return null
    }

    private fun MutableMap<String, MutableList<Entity>>.add(key: String, entity: Entity) {
        if (key.isNotEmpty()) getOrPut(key) { mutableListOf() } += entity
    }

    private companion object {
        val PARENTHESES = Regex("""\([^)]*\)""")
    }
}
