package com.yonatankarp.reroll.yaml.plugin

/** What is wrong with one value of a plugin's file, in the words its author is told. */
sealed interface Problem {
    val message: String

    data class WrongShape(val expected: Shape, val received: Shape) : Problem {
        init {
            require(expected != received) { "A value of the shape expected is of the right shape" }
        }

        override val message: String get() = "Invalid input: expected ${expected.word}, received ${received.word}"
    }

    data object NotPluginId : Problem {
        override val message: String get() = "Invalid string: must match pattern /^[a-z0-9][a-z0-9.-]*$/"
    }

    /** Text that is no content id. */
    data object NotContentId : Problem {
        override val message: String get() = "must look like plugin:kind/name"
    }

    data object NotVersion : Problem {
        override val message: String get() = "must be x.y.z"
    }

    data object NotCaretRange : Problem {
        override val message: String get() = "must be a caret range such as ^1"
    }

    data object NotSystemRequirement : Problem {
        override val message: String get() = "must look like system-id@^1"
    }

    data object NotDistribution : Problem {
        override val message: String get() = "Invalid option: expected one of \"shipped\"|\"private\""
    }

    data object NoSuchKind : Problem {
        override val message: String
            get() = "Invalid discriminator value. Expected ${Kind.entries.joinToString(" | ") { "'${it.word}'" }}"
    }

    /** Keys a map may not have, in the order written. */
    @ConsistentCopyVisibility
    data class UnknownKeys internal constructor(val keys: List<String>) : Problem {
        override val message: String
            get() = "Unrecognized key${if (keys.size > 1) "s" else ""}: ${keys.joinToString(", ") { "\"$it\"" }}"
    }
}
