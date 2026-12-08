package com.yonatankarp.reroll.save.system

import com.yonatankarp.reroll.kernel.plugin.PluginId
import com.yonatankarp.reroll.save.record.Fields
import com.yonatankarp.reroll.save.record.KIND
import com.yonatankarp.reroll.save.record.Stored

/**
 * One class of a rule system's own things, stored as records of kinds namespaced with the [system]'s id,
 * `system:name`, so no kind of the save's own and no other system's kind is ever one of them.
 */
internal class OwnKinds<T>(
    private val system: PluginId,
    private val write: (T) -> Kinded,
    private val read: (String, Fields) -> T?,
) {
    fun write(own: T): Stored.Record {
        val kinded = write.invoke(own)
        return Stored.Record(mapOf(KIND to Stored.Text("$system:${kinded.name}")) + kinded.fields.fields)
    }

    /** The thing of the [kind] read, or none when the kind is not one of the system's. */
    fun read(kind: String, fields: Fields): T? =
        kind.removePrefix("$system:").takeIf { it != kind }?.let { read.invoke(it, fields) }
}
