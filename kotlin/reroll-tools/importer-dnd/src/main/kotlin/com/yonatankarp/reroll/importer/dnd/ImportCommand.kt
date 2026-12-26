package com.yonatankarp.reroll.importer.dnd

/** A command of the importer's command line, by its [word], with the arguments it takes. */
enum class ImportCommand(val word: String, val arguments: String) {
    Library("library", "--plugin <id> (--input <book.html> [--system <id>] | --from <older library folder>)"),
    Srd("srd", "[--input <text folder>] [--output <library folder>]"),
    Parse("parse", "--plugin <id> --kind <folder> (--input <book.html> | --library <book>) [--requires <id,id,…>]"),
    Extract("extract", "--input <book.html> --output <file>"),
    Split("split", "--kind <folder> --input <file>"),
    Draft("draft", "--plugin <id> --kind <folder> --input <file> [--encodings <file> [--check [--show]]] [--requires <id,id,…>] [--no-own-reuse] [--server <url> [--allow-remote]]"),
    Approve("approve", "--plugin <id> --kind <folder> (--all | --slugs a,b,c) [--base <draft folder>] [--dry-run]"),
    Glossary("glossary", ""),
    World("world", ""),
    Eval("eval", "[--input <file>] [--output <folder>] [--sample <n> | --all] [--requires <id>] [--server <url> [--allow-remote]]"),
    Webp("webp", ""),
}
