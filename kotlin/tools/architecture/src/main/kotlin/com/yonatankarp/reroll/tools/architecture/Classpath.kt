package com.yonatankarp.reroll.tools.architecture

import java.io.File
import java.net.URI
import java.util.jar.JarFile
import kotlin.reflect.KClass

/**
 * The Kotlin classes of a package found on the classpath. File facades, lambdas and anonymous or local classes are not
 * classes a reader declared, and are left out.
 */
fun classesOf(packageName: String, loader: ClassLoader = Thread.currentThread().contextClassLoader): List<KClass<*>> {
    val folder = packageName.replace('.', '/')
    val names = loader.getResources(folder).toList().flatMap { url ->
        when (url.protocol) {
            "jar" -> JarFile(File(URI(url.path.substringBefore("!/")))).use { jar ->
                jar.entries().toList().map { it.name }.filter { it.substringBeforeLast('/') == folder }
            }
            else -> File(url.toURI()).list().orEmpty().map { "$folder/$it" }
        }
    }
    return names.filter { it.endsWith(".class") }
        .map { Class.forName(it.removeSuffix(".class").replace('/', '.'), false, loader) }
        .filter { it.getAnnotation(Metadata::class.java)?.kind == CLASS && !it.isAnonymousClass && !it.isLocalClass }
        .map { it.kotlin }
        .sortedBy { it.java.name }
}

/** `Metadata.kind` of a class, as opposed to a file facade or a synthetic class. */
private const val CLASS = 1
