package com.yonatankarp.reroll.ui.store

/** Why what the player wrote in the Store's fields added nothing, told under the field it is about, in [words]. */
enum class FieldRefusal(val words: String) {
    /** The repository written names none on GitHub. */
    NotARepo("That isn't a GitHub repo. Write it as owner/repo."),

    /** The token written cannot be a GitHub token. */
    NotAToken("That isn't a GitHub token."),
}
