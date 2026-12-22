// Not part of the release: an app without an icon that shows a pretended ad, for the test in the emulator.
plugins { id("com.android.application") }

android {
    namespace = "io.github.z00mggwp.badapp"
    compileSdk = 35
    defaultConfig { applicationId = "io.github.z00mggwp.badapp"; minSdk = 26; targetSdk = 35 }
}
