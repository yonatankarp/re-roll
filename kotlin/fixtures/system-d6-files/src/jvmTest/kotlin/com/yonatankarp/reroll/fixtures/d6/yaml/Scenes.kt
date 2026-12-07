package com.yonatankarp.reroll.fixtures.d6.yaml

import java.nio.file.Path

// The scenes of the adventure a as the tests write them: a start with one choice, L, and an end it leads to.

private fun startWith(choice: String) = "- id: start\n  text: S\n  choices:\n    - label: L\n$choice\n- id: end\n  text: E\n"

/** The adventure a whose choice L gives d6's luck with [args] as written, then goes to the end. */
internal fun gainingLuck(args: String, name: String = "d6:gainLuck"): Path = anAdventure(
    mapOf(
        "scenes.yaml" to startWith(
            "      effects:\n        - { kind: system, effect: \"$name\", args: $args }\n        - { kind: goto, scene: end }",
        ),
    ),
)

/** The adventure a whose choice L is open only where d6 says the player has luck, asked with [args] as written. */
internal fun askingLuck(args: String, name: String = "d6:hasLuck"): Path = anAdventure(
    mapOf(
        "scenes.yaml" to startWith(
            "      when: { kind: system, predicate: \"$name\", args: $args }\n      effects:\n" +
                "        - { kind: goto, scene: end }",
        ),
    ),
)

/** The adventure a whose choice L asks d6 for the check [check], as written; every outcome goes to the end. */
internal fun checking(check: String): Path = anAdventure(
    mapOf(
        "scenes.yaml" to startWith(
            "      check: $check\n      results:\n        hit: [{ kind: goto, scene: end }]\n" +
                "        mixed: [{ kind: goto, scene: end }]\n        miss: [{ kind: goto, scene: end }]",
        ),
    ),
)

/** The adventure a whose choice L starts the encounter e, one of [encounters], and goes to the end; its foe is x. */
internal fun fighting(vararg encounters: String, foes: String = items(A_FOE)): Path = anAdventure(
    mapOf(
        FOES to foes,
        "encounters.yaml" to items(*encounters),
        "scenes.yaml" to startWith(
            "      effects:\n        - { kind: startEncounter, encounter: e }\n        - { kind: goto, scene: end }",
        ),
    ),
)
