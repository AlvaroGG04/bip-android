import com.alvarogg.bip.buildlogic.localSecret

plugins {
    alias(libs.plugins.bip.android.library)
    alias(libs.plugins.bip.android.hilt)
    alias(libs.plugins.kotlin.serialization)
}

android {
    namespace = "com.alvarogg.bip.core.network"

    buildFeatures {
        buildConfig = true
    }

    defaultConfig {
        // EMT MobilityLabs credentials: local.properties or, on CI, environment variables.
        // Empty when missing, so the project still builds.
        buildConfigField("String", "EMT_CLIENT_ID", "\"${localSecret("emt.clientId", "EMT_CLIENT_ID")}\"")
        buildConfigField("String", "EMT_PASS_KEY", "\"${localSecret("emt.passKey", "EMT_PASS_KEY")}\"")
    }
}

dependencies {
    implementation(projects.core.model)

    implementation(libs.kotlinx.serialization.json)
    implementation(libs.okhttp)
    implementation(libs.okhttp.logging.interceptor)
    implementation(libs.retrofit)
    implementation(libs.retrofit.kotlinx.serialization)

    testImplementation(libs.okhttp.mockwebserver)
}
