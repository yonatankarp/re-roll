package com.yonatankarp.reroll.kernel.system

import com.yonatankarp.reroll.kernel.decision.Option

/**
 * Something a rule system lets the player do between a scene's choices, such as changing gear from a character's
 * sheet, offered as [option] and done by the system's [effect]; one that takes the time of a rest ([needsRest]) only
 * where the scene leaves time to rest. Its id holds a colon, so it never names one of a scene's own choices, which are
 * named by a slug or by their place.
 */
class SceneAction<out E : SystemEffect>(val option: Option, val effect: E, val needsRest: Boolean = false) {
    init {
        require(':' in option.id.value) { "A scene action's id holds a colon, not \"${option.id}\"" }
    }
}
