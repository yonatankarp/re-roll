// The build's shared setup, as convention plugins each module applies by id. The one build the root's settings include,
// and the only build logic in code the architecture check allows: it reads every file here for an opt-in.
dependencyResolutionManagement {
    repositories {
        gradlePluginPortal()
        mavenCentral()
        google()
    }
    // The root build's catalog, so the plugins here are built against the versions the modules use.
    versionCatalogs { create("libs") { from(files("../gradle/libs.versions.toml")) } }
}

rootProject.name = "build-logic"
