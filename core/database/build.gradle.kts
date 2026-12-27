plugins {
    alias(libs.plugins.bip.android.library)
    alias(libs.plugins.bip.android.hilt)
    alias(libs.plugins.bip.android.room)
}

android {
    namespace = "com.alvarogg.bip.core.database"
}

dependencies {
    // The SQL is tested on a device: ./gradlew :core:database:connectedDebugAndroidTest
    androidTestImplementation(libs.androidx.room.testing)
    androidTestImplementation(libs.androidx.test.ext.junit)
    androidTestImplementation(libs.androidx.test.espresso.core)
    androidTestImplementation(libs.kotlinx.coroutines.test)
}
