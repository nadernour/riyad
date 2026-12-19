// The release build's main journeys, driven from outside the app with UI Automator: they never
// touch its code, so they run against the real APK, minified and signed with the Play key, as
// uploaded ("Test the optimization", developer.android.com). `dev.py test all release` runs them.
plugins {
    alias(libs.plugins.android.test)
}

android {
    namespace = "com.nad.riyadalsalheen.releasetest"
    compileSdk = 37
    compileSdkMinor = 1

    defaultConfig {
        minSdk = 24
        targetSdk = 36
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    targetProjectPath = ":app"
    // The tests instrument themselves, not the app, so the app can carry another signature
    // (the Play key's): the setup of Google's Macrobenchmark module template.
    experimentalProperties["android.experimental.self-instrumenting"] = true

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
}

dependencies {
    implementation(libs.androidx.junit)
    implementation(libs.androidx.test.runner)
    implementation(libs.androidx.uiautomator)
}
