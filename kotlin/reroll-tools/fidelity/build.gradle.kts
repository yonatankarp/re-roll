plugins {
    id("reroll.kotlin-jvm")
}

dependencies {
    // D&D's library coverage over the content roots, which the books' fidelity checks start from.
    implementation(project(":reroll-app:installed"))
}

// The books' fidelity tools, run from the repository:
//   ./gradlew -q :reroll-tools:fidelity:headings --args="<out.json>"
tasks.register<JavaExec>("headings") {
    description = "Writes every library heading with its body and its entity, and every entity's library headings, as JSON."
    group = "application"
    classpath = sourceSets.main.get().runtimeClasspath
    mainClass = "com.yonatankarp.reroll.fidelity.MainKt"
    workingDir = rootDir.parentFile
}
