package com.yonatankarp.reroll.yaml.plugin

/** What a YAML value is, in the words a plugin's author is told when a value is not what was expected there. */
enum class Shape(val word: String) {
    Text("string"),
    Number("number"),
    NotANumber("NaN"),
    Infinity("Infinity"),
    MinusInfinity("-Infinity"),
    TrueOrFalse("boolean"),
    Nothing("null"),
    List("array"),
    Map("object"),

    /** A key the map does not have. */
    Absent("undefined"),
}
