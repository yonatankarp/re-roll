// ktlint over a module's Kotlin and its build script, in ./gradlew check, by the rules kotlin/.editorconfig sets. What
// broke them before ktlint came in is in the module's config/ktlint/baseline.xml (./gradlew ktlintGenerateBaseline
// rewrites it), so it fails on new code only.
plugins {
    id("org.jlleitschuh.gradle.ktlint")
}

ktlint {
    version = catalogVersion("ktlint")
    baseline = file("config/ktlint/baseline.xml")
    // What the build generates, such as Compose's resource accessors, is not ours to format.
    filter { exclude { it.file.invariantSeparatorsPath.contains("/build/") } }
}
