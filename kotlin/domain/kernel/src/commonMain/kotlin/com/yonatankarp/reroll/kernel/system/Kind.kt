package com.yonatankarp.reroll.kernel.system

import kotlin.reflect.KClass

/** One class of a system's own, with the [name] saves and content files will know it by. */
class Kind(val name: String, val type: KClass<*>)
