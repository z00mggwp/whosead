plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}

android {
    namespace = "io.github.z00mggwp.whosead"
    compileSdk = 35
    defaultConfig {
        applicationId = "io.github.z00mggwp.whosead"
        minSdk = 26
        targetSdk = 35
        versionCode = 1
        versionName = "0.1.0"
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions { jvmTarget = "17"; allWarningsAsErrors = true }
    // Any app that can show a window can be the culprit, so all of them have to be visible.
    lint { disable += "QueryAllPackagesPermission" }
}

dependencies { testImplementation("junit:junit:4.13.2") }
