plugins {
    alias(libs.plugins.bip.android.feature)
}

android {
    namespace = "com.alvarogg.bip.feature.nearby"
}

dependencies {
    // Location permission request (rememberLauncherForActivityResult) and permission checks.
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.core.ktx)
}
