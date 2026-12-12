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
            // The commands and screens as JSON lines, the black-box contract's wire format, which `play --script` speaks.
            api(libs.kotlinx.serialization.json)
        }
        commonTest.dependencies {
            implementation(kotlin("test"))
            // The fakes several modules' tests share.
            implementation(project(":reroll-fixtures:test-kit"))
        }
    }
}

tasks.withType<Test> { useJUnitPlatform() }
