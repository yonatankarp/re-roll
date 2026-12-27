plugins {
    id("reroll.kotlin-jvm")
}

dependencies {
    // The importer that names no rule system, which D&D's fills.
    implementation(project(":reroll-tools:importer"))
    // D&D's own reader of its files, which an entry the importer writes must read.
    implementation(project(":reroll-adapters:output:dnd-files"))
    // The installed game's check of the plugins, which approve runs after it writes.
    implementation(project(":reroll-app:installed"))
}

// The importer's command line, run from the repository: ./gradlew -q :reroll-tools:importer-dnd:import --args="<command> …".
tasks.register<JavaExec>("import") {
    description = "Imports a book the owner bought into rules files."
    group = "application"
    classpath = sourceSets.main.get().runtimeClasspath
    mainClass = "com.yonatankarp.reroll.importer.dnd.MainKt"
    workingDir = rootDir.parentFile
}

dependencies {
    // The library coverage reader, which reads the libraries the importer writes.
    testImplementation(project(":reroll-adapters:output:content-yaml"))
}

// The pages written for the importer's tests, and what reading them gives.
testsReadRepository("kotlin/testing/importer", "plugins/rules/srd52", "sources/srd52/text")
