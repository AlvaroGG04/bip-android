plugins {
    alias(libs.plugins.bip.android.feature)
}

android {
    namespace = "com.alvarogg.bip.feature.nfc"

    // Robolectric runs the reader and the screen on the JVM with a simulated NFC adapter.
    testOptions.unitTests.isIncludeAndroidResources = true

    // The fakes are shared by the unit tests and the tests on a device.
    sourceSets {
        getByName("test").kotlin.directories += "src/sharedTest/kotlin"
        getByName("androidTest").kotlin.directories += "src/sharedTest/kotlin"
    }
}

dependencies {
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.core.ktx)

    testImplementation(platform(libs.androidx.compose.bom))
    testImplementation(libs.androidx.compose.ui.test.junit4)
    testImplementation(libs.androidx.test.ext.junit)
    testImplementation(libs.robolectric)

    // The screen with a fake reader: ./gradlew :feature:nfc:connectedDebugAndroidTest
    androidTestImplementation(libs.androidx.test.ext.junit)
    androidTestImplementation(libs.androidx.test.espresso.core)
}
