// A Kotlin Multiplatform module: the JVM target on the catalog's JDK, kotlin.test for its tests, run on JUnit Platform.
// An iOS target goes here once, for every module.
plugins {
    id("org.jetbrains.kotlin.multiplatform")
    id("reroll.ktlint")
}

kotlin {
    jvmToolchain(catalogVersion("jdk").toInt())
    jvm()
    // A warning fails the build, so a deprecation or an unused result is dealt with when it appears.
    compilerOptions { allWarningsAsErrors = true }
    sourceSets.commonTest.dependencies { implementation(kotlin("test")) }
}

tasks.withType<Test>().configureEach { useJUnitPlatform() }
