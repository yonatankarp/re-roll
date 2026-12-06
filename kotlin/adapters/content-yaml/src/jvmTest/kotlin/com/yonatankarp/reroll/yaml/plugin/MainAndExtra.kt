package com.yonatankarp.reroll.yaml.plugin

/**
 * Two roots, main and extra. Main's rules are a0, a, a.b and a-b, which their paths list a-b, a.b, a, a0, since `-`
 * and `.` come before `/`; its adventures quest (requiring a-b) and heist (requiring a). Extra holds version 2.0.0
 * of a and of heist as rules, and of a0 as an adventure, beside the adventure tale (requiring a0, heist and a).
 */
internal fun mainAndExtra() = aStorage {
    plugin("main/rules/a0")
    plugin("main/rules/a")
    plugin("main/rules/a.b")
    plugin("main/rules/a-b")
    plugin("main/adventures/quest", kind = "adventure", requires = listOf("a-b"))
    plugin("main/adventures/heist", kind = "adventure", requires = listOf("a"))
    plugin("extra/rules/a", version = "2.0.0")
    plugin("extra/rules/heist", version = "2.0.0")
    plugin("extra/adventures/tale", kind = "adventure", requires = listOf("a0", "heist", "a"))
    plugin("extra/adventures/a0", kind = "adventure", version = "2.0.0")
}
