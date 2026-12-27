plugins {
    id("reroll.kotlin-multiplatform")
}

kotlin {
    sourceSets {
        commonMain.dependencies {
            // The player's stores on GitHub, through the application's ports StoreList, StoreTokens and StoreShelves.
            // Only the ports are read, never the use cases. A store's store.json is read with the JSON library's tree,
            // which is no part of the port.
            api(project(":reroll-application:port"))
            implementation(libs.kotlinx.serialization.json)
        }
        jvmMain.dependencies {
            // The desktop's keychain on each of its systems, which the stores' tokens are kept in.
            implementation(libs.java.keyring)
        }
    }
}
