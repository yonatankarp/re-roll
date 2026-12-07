package com.yonatankarp.reroll.json.save

import com.yonatankarp.reroll.kernel.plugin.PluginId
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive

/**
 * One class of a rule system's own things, saved as objects of kinds namespaced with the [system]'s id, `system:name`,
 * so no kind of the save's own and no other system's kind is ever one of them.
 */
internal class OwnKinds<T>(
    private val system: PluginId,
    private val write: (T) -> Kinded,
    private val read: (String, Fields) -> T?,
) {
    fun write(own: T): JsonObject {
        val kinded = write.invoke(own)
        return JsonObject(mapOf(KIND to JsonPrimitive("$system:${kinded.name}")) + kinded.fields)
    }

    /** The thing of the [kind] read, or none when the kind is not one of the system's. */
    fun read(kind: String, fields: Fields): T? =
        kind.removePrefix("$system:").takeIf { it != kind }?.let { read.invoke(it, fields) }
}
