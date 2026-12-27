plugins {
    alias(libs.plugins.bip.android.feature)
}

android {
    namespace = "com.alvarogg.bip.feature.nfc"

    // The fakes are shared by the unit tests and the tests on a device.
    sourceSets {
        getByName("test").kotlin.directories += "src/sharedTest/kotlin"
        getByName("androidTest").kotlin.directories += "src/sharedTest/kotlin"
    }
}

dependencies {
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.core.ktx)

    // The screen with a fake reader: ./gradlew :feature:nfc:connectedDebugAndroidTest
    androidTestImplementation(libs.androidx.test.ext.junit)
    androidTestImplementation(libs.androidx.test.espresso.core)
}
