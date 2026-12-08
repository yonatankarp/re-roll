// Concentus, the BSD-licensed Java port of libopus, vendored unmodified from its upstream source (README.md pins the
// commit). The desktop decodes the game's Ogg Opus sounds with it.
plugins {
    `java-library`
}

java {
    toolchain { languageVersion = JavaLanguageVersion.of(libs.versions.jdk.get().toInt()) }
}

tasks.withType<JavaCompile>().configureEach {
    // The upstream code is kept as written, so its lint warnings are not ours to fix.
    options.compilerArgs.add("-Xlint:none")
    options.isWarnings = false
}
