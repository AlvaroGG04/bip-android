import java.util.Properties

plugins {
    alias(libs.plugins.bip.android.library)
    alias(libs.plugins.bip.android.hilt)
    alias(libs.plugins.kotlin.serialization)
}

// EMT MobilityLabs credentials come from local.properties (git-ignored) or, on CI,
// from environment variables. They are empty when missing so the project still builds.
val localProperties = Properties().apply {
    providers.fileContents(rootProject.layout.projectDirectory.file("local.properties"))
        .asText.orNull
        ?.let { load(it.reader()) }
}

fun secret(propertyKey: String, envKey: String): String =
    localProperties.getProperty(propertyKey)
        ?: providers.environmentVariable(envKey).orNull
        ?: ""

android {
    namespace = "com.alvarogg.bip.core.network"

    buildFeatures {
        buildConfig = true
    }

    defaultConfig {
        buildConfigField("String", "EMT_CLIENT_ID", "\"${secret("emt.clientId", "EMT_CLIENT_ID")}\"")
        buildConfigField("String", "EMT_PASS_KEY", "\"${secret("emt.passKey", "EMT_PASS_KEY")}\"")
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
