plugins {
    id("reroll.kotlin-jvm")
}

dependencies {
    // The importer that names no rule system, which D&D's fills.
    implementation(project(":reroll-tools:importer"))
}

// The importer's command line, run from the repository: ./gradlew -q :reroll-tools:importer-dnd:import --args="<command> …".
tasks.register<JavaExec>("import") {
    description = "Imports a book the owner bought into rules files."
    group = "application"
    classpath = sourceSets.main.get().runtimeClasspath
    mainClass = "com.yonatankarp.reroll.importer.dnd.MainKt"
    workingDir = rootDir.parentFile
}
