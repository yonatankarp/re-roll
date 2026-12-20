plugins {
    id("reroll.kotlin-jvm")
}

dependencies {
    // D&D's library coverage over the content roots, which the books' fidelity checks start from.
    implementation(project(":reroll-app:installed"))
    // The importer's YAML reader and its in-place rewriter, which sets a scene's text keeping the file's layout, and
    // its JavaScript-flavoured patterns, which read the saved page.
    implementation(project(":reroll-tools:importer"))
}

// The books' fidelity tools, run from the repository:
//   ./gradlew -q :reroll-tools:fidelity:headings --args="<out.json>"
//   ./gradlew -q :reroll-tools:fidelity:readAloud --args="<book.html> <scenes.yaml> <map.json>"
tasks.register<JavaExec>("headings") {
    description = "Writes every library heading with its body and its entity, and every entity's library headings, as JSON."
    group = "application"
    classpath = sourceSets.main.get().runtimeClasspath
    mainClass = "com.yonatankarp.reroll.fidelity.MainKt"
    workingDir = rootDir.parentFile
}

tasks.register<JavaExec>("readAloud") {
    description = "Copies read-aloud boxes from a book's saved page into an adventure's scenes, keeping the file's layout."
    group = "application"
    classpath = sourceSets.main.get().runtimeClasspath
    mainClass = "com.yonatankarp.reroll.fidelity.readaloud.MainKt"
    workingDir = rootDir.parentFile
}
