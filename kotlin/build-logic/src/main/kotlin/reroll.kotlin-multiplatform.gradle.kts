// A Kotlin Multiplatform module: the JVM target on the catalog's JDK, kotlin.test for its tests, run on JUnit Platform.
// An iOS target goes here once, for every module.
plugins {
    id("org.jetbrains.kotlin.multiplatform")
}

kotlin {
    jvmToolchain(catalogVersion("jdk").toInt())
    jvm()
    sourceSets.commonTest.dependencies { implementation(kotlin("test")) }
}

tasks.withType<Test>().configureEach { useJUnitPlatform() }
