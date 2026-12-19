import org.gradle.api.Project
import org.gradle.api.artifacts.VersionCatalogsExtension
import org.gradle.api.tasks.testing.Test
import org.gradle.kotlin.dsl.configure
import org.gradle.kotlin.dsl.getByType
import org.gradle.kotlin.dsl.withType
import org.jetbrains.kotlin.gradle.dsl.KotlinMultiplatformExtension

/** The version the root build's catalog names [name], such as the JDK's. */
fun Project.catalogVersion(name: String): String =
    extensions.getByType<VersionCatalogsExtension>().named("libs").findVersion(name).get().requiredVersion

/**
 * The repository's [paths] (folders or files, relative to the repository, the folder above `kotlin/`) this module's
 * tests read: each test task is told where the repository is, as `reroll.repository`, and takes the paths as inputs, so
 * a changed file reruns the tests instead of taking the build cache's verdict.
 */
fun Project.testsReadRepository(vararg paths: String) {
    val repository = rootDir.parentFile
    tasks.withType<Test>().configureEach {
        systemProperty("reroll.repository", repository.path)
        paths.map(repository::resolve).forEach { if (it.isFile) inputs.file(it) else inputs.dir(it) }
    }
}

/**
 * The D&D rules' own test fixtures, shared with this module's JVM tests as sources, so they test the very runs the
 * rules are tested on. The rules' tests stay theirs, and of the fixtures that play the rules (`system` and `state`) only
 * [sharedPlaying] are shared, paths under the rules' package such as `system/RunFixture.kt`, since the others reach
 * into their internals.
 */
fun Project.sharesDndFixtures(vararg sharedPlaying: String) {
    val fixtures = rootDir.resolve("reroll-plugins/dnd/src/commonTest/kotlin")
    val playing = listOf("system", "state").map { "com/yonatankarp/reroll/dnd/$it/" }
    val shared = sharedPlaying.map { "com/yonatankarp/reroll/dnd/$it" }
    fun shares(path: String) = !path.endsWith("Test.kt") && (playing.none { path.startsWith(it) } || path in shared)
    extensions.configure<KotlinMultiplatformExtension> {
        sourceSets.named("jvmTest") {
            kotlin.srcDir(fixtures)
            kotlin.include { it.isDirectory || !it.file.startsWith(fixtures) || shares(it.relativePath.pathString) }
        }
    }
}
