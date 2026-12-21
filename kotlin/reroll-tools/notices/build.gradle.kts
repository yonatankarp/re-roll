plugins {
    id("reroll.kotlin-jvm")
}

dependencies {
    // The YAML reader each credits.json is read with, as JSON is YAML.
    implementation(project(":reroll-app:installed"))
}

// The third-party notices the installers carry, written and checked from the repository:
//   ./gradlew :reroll-tools:notices:notices        rewrite THIRD_PARTY_NOTICES.md
//   ./gradlew :reroll-tools:notices:checkNotices   fail if it would change (part of check, so CI runs it)
fun noticesTask(name: String, description: String, vararg args: String) = tasks.register<JavaExec>(name) {
    this.description = description
    group = "verification"
    classpath = sourceSets.main.get().runtimeClasspath
    mainClass = "com.yonatankarp.reroll.notices.MainKt"
    workingDir = rootDir.parentFile
    args(*args)
}

noticesTask("notices", "Writes THIRD_PARTY_NOTICES.md, the third-party work the installers carry and its licences.")
val checkNotices = noticesTask("checkNotices", "Fails when THIRD_PARTY_NOTICES.md is not what the notices task would write.", "--check")
tasks.named("check") { dependsOn(checkNotices) }
