package com.yonatankarp.reroll.yaml.plugin

/** What a YAML value is, in the words a plugin's author is told when a value is not what was expected there. */
enum class Shape(val word: String) {
    Text("text"),
    Number("a number"),
    NotANumber(".nan"),
    Infinity(".inf"),
    MinusInfinity("-.inf"),
    TrueOrFalse("true or false"),
    Nothing("null"),
    List("a list"),
    Map("a map"),

    /** A key the map does not have. */
    Absent("nothing"),
}
