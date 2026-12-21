package com.yonatankarp.reroll.yaml.adventure

/** One of the files in an adventure's own folder that tell its story, as `[word].yaml`. */
internal enum class StoryFile(val word: String) {
    Adventure("adventure"),
    Scenes("scenes"),
    Npcs("npcs"),
    Factions("factions"),
    Secrets("secrets"),
    Encounters("encounters"),
    Variants("variants"),
    Beats("beats"),
    ;

    val fileName: String get() = "$word.yaml"

    companion object {
        /** The story file named [file] exactly, or null when it is none. */
        fun named(file: String): StoryFile? = entries.firstOrNull { it.fileName == file }
    }
}
