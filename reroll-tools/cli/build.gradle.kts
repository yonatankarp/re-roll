plugins {
    id("reroll.kotlin-jvm")
}

dependencies {
    // The app's own install check, which every Store package must pass, and its reading and writing of documents.
    implementation(project(":reroll-adapters:output:content-yaml"))
    implementation(libs.onnxruntime)
}

// ./gradlew :reroll-tools:cli:storePack --args="<root> --out <dir> [--publish <owner/repo>]"
tasks.register<JavaExec>("storePack") {
    description = "Packs a content root into Store packages, and publishes them if asked."
    group = "application"
    classpath = sourceSets.main.get().runtimeClasspath
    mainClass = "com.yonatankarp.reroll.tools.store.StorePackKt"
    workingDir = rootDir.parentFile
}

// ./gradlew :reroll-tools:cli:narrate --args="<adventure> [--voice=af_heart|bm_george|bf_emma] [--root=<folder>] [--out=<folder>]"
tasks.register<JavaExec>("narrate") {
    description = "Reads an adventure's scenes aloud into its narration folder. Needs ffmpeg and espeak-ng."
    group = "application"
    classpath = sourceSets.main.get().runtimeClasspath
    mainClass = "com.yonatankarp.reroll.tools.narration.NarrateKt"
    workingDir = rootDir.parentFile
}
