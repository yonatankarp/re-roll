plugins {
    alias(libs.plugins.kotlin.multiplatform)
}

kotlin {
    jvmToolchain(libs.versions.jdk.get().toInt())
    jvm()
    sourceSets {
        commonMain.dependencies {
            // The black box plays a case's commands through the application's use cases, StartRun, AnswerDecision,
            // SaveRun and LoadRun, and shows what a session shows. Only the ports are read, never the use cases.
            api(project(":reroll-application:port"))
        }
        commonTest.dependencies { implementation(kotlin("test")) }
    }
}

tasks.withType<Test> { useJUnitPlatform() }
