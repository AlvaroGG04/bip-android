plugins {
    alias(libs.plugins.bip.android.library)
    alias(libs.plugins.bip.android.hilt)
    alias(libs.plugins.bip.android.room)
}

android {
    namespace = "com.alvarogg.bip.core.database"
}

dependencies {
    implementation(projects.core.model)
}
