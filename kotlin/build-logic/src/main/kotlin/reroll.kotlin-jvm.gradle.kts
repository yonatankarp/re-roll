// A Kotlin JVM module: the catalog's JDK, kotlin.test for its tests, run on JUnit Platform.
plugins {
    id("org.jetbrains.kotlin.jvm")
    id("reroll.ktlint")
}

kotlin {
    jvmToolchain(catalogVersion("jdk").toInt())
    // A warning fails the build, so a deprecation or an unused result is dealt with when it appears.
    compilerOptions { allWarningsAsErrors = true }
}

dependencies { "testImplementation"(kotlin("test")) }

tasks.withType<Test>().configureEach { useJUnitPlatform() }
