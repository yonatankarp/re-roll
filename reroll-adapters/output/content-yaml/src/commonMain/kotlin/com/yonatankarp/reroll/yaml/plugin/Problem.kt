package com.yonatankarp.reroll.yaml.plugin

/** What is wrong with one value of a plugin's file, in the words its author is told. */
sealed interface Problem {
    val message: String

    /**
     * Whether a value with this problem is no value of the kind asked for at all, rather than one that breaks a rule
     * about such values. Where a value may be read more than one way, a way it stops is passed over.
     */
    val stops: Boolean

    data class WrongShape(val expected: Shape, val received: Shape) : Problem {
        init {
            require(expected != received) { "A value of the shape expected is of the right shape" }
        }

        override val message: String get() = shapeWrong(expected, received)
        override val stops: Boolean get() = true
    }

    /** A key that must be written, whatever its value. */
    data object Missing : Problem {
        override val message: String get() = "missing, expected a value"
        override val stops: Boolean get() = true
    }

    /** A map from names to values that is not a map. */
    data class NotRecord(val received: Shape) : Problem {
        init {
            require(received != Shape.Map) { "A map is a record" }
        }

        override val message: String get() = shapeWrong(Shape.Map, received)
        override val stops: Boolean get() = true
    }

    /** A number that is not whole. */
    data object NotWhole : Problem {
        override val message: String get() = "must be a whole number"
        override val stops: Boolean get() = true
    }

    /** A whole number above the largest a whole number can be here. */
    data object AboveWhole : Problem {
        override val message: String get() = "must be at most ${Int.MAX_VALUE}"
        override val stops: Boolean get() = false
    }

    /** A whole number below the smallest a whole number can be here. */
    data object BelowWhole : Problem {
        override val message: String get() = "must be at least ${Int.MIN_VALUE}"
        override val stops: Boolean get() = false
    }

    data class TooSmall(val least: Int) : Problem {
        override val message: String get() = "must be at least $least"
        override val stops: Boolean get() = false
    }

    data object NotPositive : Problem {
        override val message: String get() = "must be more than 0"
        override val stops: Boolean get() = false
    }

    data class TooBig(val most: Int) : Problem {
        override val message: String get() = "must be at most $most"
        override val stops: Boolean get() = false
    }

    /** Text of nothing but spaces where there must be words. */
    data object Blank : Problem {
        override val message: String get() = "must not be blank"
        override val stops: Boolean get() = false
    }

    data class TooShort(val least: Int) : Problem {
        override val message: String get() = "must be at least $least character${if (least == 1) "" else "s"} long"
        override val stops: Boolean get() = false
    }

    data class TooFew(val least: Int) : Problem {
        override val message: String get() = "must list at least $least item${if (least == 1) "" else "s"}"
        override val stops: Boolean get() = false
    }

    data object NotPluginId : Problem {
        override val message: String get() = "must be lowercase letters, digits, dots and dashes, starting with a letter or digit"
        override val stops: Boolean get() = false
    }

    /** Text that is no content id. */
    data object NotContentId : Problem {
        override val message: String get() = "must look like plugin:kind/name"
        override val stops: Boolean get() = false
    }

    /** Text that is no adventure's own name for one of its things. */
    data object NotSlug : Problem {
        override val message: String get() = "must be lowercase words with dashes"
        override val stops: Boolean get() = false
    }

    /** A choice's id that is a number, which would read as the choice's place. */
    data object ChoicePlace : Problem {
        override val message: String get() = "must not be a number, which would read as a choice's place"
        override val stops: Boolean get() = false
    }

    /** A picture's path that does not lead inside the plugin's `assets/`. */
    data object OutsideAssets : Problem {
        override val message: String get() = "must be a relative path inside assets/"
        override val stops: Boolean get() = false
    }

    data object DotSegments : Problem {
        override val message: String get() = "must not contain . or .. segments"
        override val stops: Boolean get() = false
    }

    /** A condition on a number with neither end of it. */
    data object NeedsBound : Problem {
        override val message: String get() = "needs atLeast or atMost"
        override val stops: Boolean get() = false
    }

    /** A party whose companions are fewer than its places but the player's. */
    data object FewerCompanions : Problem {
        override val message: String get() = "names fewer companions than the party needs"
        override val stops: Boolean get() = false
    }

    /** A coverage rule's sections that are no range of four-digit section numbers. */
    data object NotSectionRange : Problem {
        override val message: String get() = "must look like 0001-0099"
        override val stops: Boolean get() = false
    }

    /** A rule of a book's manifest that leaves items not played without saying why. */
    data object NotPlayedWithoutReason : Problem {
        override val message: String get() = "a not-played rule says why"
        override val stops: Boolean get() = false
    }

    data object NotVersion : Problem {
        override val message: String get() = "must be x.y.z"
        override val stops: Boolean get() = false
    }

    data object NotCaretRange : Problem {
        override val message: String get() = "must be a caret range such as ^1"
        override val stops: Boolean get() = false
    }

    /** A licence that is no SPDX licence expression. */
    data object NotSpdxExpression : Problem {
        override val message: String get() = "must be an SPDX licence expression such as GPL-3.0-or-later"
        override val stops: Boolean get() = false
    }

    data object NotSystemRequirement : Problem {
        override val message: String get() = "must look like system-id@^1"
        override val stops: Boolean get() = false
    }

    /** A value that is none of [options]. */
    data class NotOneOf(val options: List<String>) : Problem {
        override val message: String
            get() = if (options.size == 1) "must be ${quoted(options)}" else "must be one of ${quoted(options)}"
        override val stops: Boolean get() = true
    }

    /** A map whose `kind` is none of [kinds], which say what else it holds. */
    data class NoSuchKind(val kinds: List<String>) : Problem {
        override val message: String
            get() = "must be one of ${quoted(kinds)}"
        override val stops: Boolean get() = true
    }

    /** A value that can be read none of the ways it may be, or more than one. */
    data object InvalidInput : Problem {
        override val message: String get() = "not written in any way allowed here"
        override val stops: Boolean get() = true
    }

    /** A key of a map from names to values that is no name. */
    data object InvalidKey : Problem {
        override val message: String get() = "not a key allowed here"
        override val stops: Boolean get() = true
    }

    /** A die that is none, as a table's: a d100 or a 2d6 is one. */
    data object NotADie : Problem {
        override val message: String get() = "must be a die, such as d100 or 2d6"
        override val stops: Boolean get() = true
    }

    /** A path that is no book's picture, which lies in the books' own assets. */
    data object NotABookPicture : Problem {
        override val message: String get() = "must be a book's picture, such as books/assets/<book>/<file>.webp"
        override val stops: Boolean get() = true
    }

    /** A table's [row], counted from 1, whose results run backwards or whose cells are not one under each column. */
    data class RowMisfit(val row: Int) : Problem {
        override val message: String get() = "row $row doesn't fit the table"
        override val stops: Boolean get() = false
    }

    /** Keys a map may not have, in the order written: one or more, kept as they were handed over. */
    class UnknownKeys(keys: List<String>) : Problem {
        val keys: List<String> = keys.toList()

        init {
            require(this.keys.isNotEmpty()) { "A map has a key it may not have, or nothing is wrong with its keys" }
        }

        override val message: String
            get() = "unknown key${if (keys.size > 1) "s" else ""} ${quoted(keys)}"
        override val stops: Boolean get() = false

        override fun equals(other: Any?): Boolean = other is UnknownKeys && other.keys == keys

        override fun hashCode(): Int = keys.hashCode()

        override fun toString(): String = "UnknownKeys($keys)"
    }
}

// A value of the shape [received] where one of the shape [expected] belongs, or none where one must be written.
private fun shapeWrong(expected: Shape, received: Shape): String =
    if (received == Shape.Absent) "missing, expected ${expected.word}" else "expected ${expected.word}, found ${received.word}"

// Each of [words] in quotes, joined by commas.
private fun quoted(words: List<String>): String = words.joinToString(", ") { "\"$it\"" }
