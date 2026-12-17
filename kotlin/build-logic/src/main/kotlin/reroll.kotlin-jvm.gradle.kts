// A Kotlin JVM module: the catalog's JDK, kotlin.test for its tests, run on JUnit Platform.
plugins {
    id("org.jetbrains.kotlin.jvm")
}

kotlin {
    jvmToolchain(catalogVersion("jdk").toInt())
}

dependencies { "testImplementation"(kotlin("test")) }

tasks.withType<Test>().configureEach { useJUnitPlatform() }
