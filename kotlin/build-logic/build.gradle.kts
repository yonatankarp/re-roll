plugins {
    `kotlin-dsl`
}

// The Gradle plugins the conventions apply, at the versions the root build's catalog names.
dependencies {
    implementation(libs.kotlin.gradle.plugin)
    implementation(libs.compose.compiler.gradle.plugin)
    implementation(libs.compose.gradle.plugin)
    implementation(libs.ktlint.gradle.plugin)
}
