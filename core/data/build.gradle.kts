plugins {
    alias(libs.plugins.bip.android.library)
    alias(libs.plugins.bip.android.hilt)
}

android {
    namespace = "com.alvarogg.bip.core.data"
}

dependencies {
    api(projects.core.domain)
    implementation(projects.core.database)
    implementation(projects.core.network)
}
