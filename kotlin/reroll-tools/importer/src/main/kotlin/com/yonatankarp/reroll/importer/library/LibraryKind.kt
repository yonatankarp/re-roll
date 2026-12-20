package com.yonatankarp.reroll.importer.library

/** What a section of a book's library is about, by the [word] the library's index names it with. */
enum class LibraryKind(val word: String) {
    Setting("setting"),
    Npc("npc"),
    Location("location"),
    Rules("rules"),
    Adventure("adventure"),
    Monster("monster"),
    Spell("spell"),
    Item("item"),
    Table("table"),
    Other("other"),
}
