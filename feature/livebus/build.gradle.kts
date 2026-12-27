plugins {
    alias(libs.plugins.bip.android.feature)
}

android {
    namespace = "com.alvarogg.bip.feature.livebus"
}

dependencies {
    implementation(libs.maps.compose)
}
