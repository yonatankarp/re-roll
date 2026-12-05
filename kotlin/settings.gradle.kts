// The Kotlin rewrite of Re-roll. Self-contained: when it replaces the TypeScript game, this folder becomes the repo root.
//
// Each layer is a Gradle module, so the compiler enforces which way dependencies point (inwards only):
//   kernel            Domain core: ids, versions, dice. Depends on nothing.
// To come, in this order, each with the tests that prove it:
//   story             Domain: scenes, clocks, secrets. Depends on kernel.
//   run               Application: plugin registry, turn loop, saves, and the ports (Storage, ContentSource) they need.
//   sdk               The only module a plugin may depend on. Re-exports kernel and story.
//   plugins/dnd       The D&D 5.5e rules as a GameSystem plugin. Depends on sdk only.
//   adapters/*        Driven adapters for run's ports: YAML content, file storage.
//   app/desktop       Compose Multiplatform UI, and the one place that wires adapters and plugins together.
pluginManagement {
    repositories {
        gradlePluginPortal()
        mavenCentral()
    }
}
dependencyResolutionManagement {
    repositories { mavenCentral() }
}
rootProject.name = "re-roll"
include(":kernel")
