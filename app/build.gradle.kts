import com.alvarogg.bip.buildlogic.localSecret

plugins {
    alias(libs.plugins.bip.android.application)
    alias(libs.plugins.bip.android.compose)
    alias(libs.plugins.bip.android.hilt)
}

// Google Maps key: local.properties (maps.apiKey) or, on CI, the MAPS_API_KEY environment variable.
// Without it the app still builds and works, but hides the map and shows only the list.
val mapsApiKey = localSecret("maps.apiKey", "MAPS_API_KEY")

android {
    namespace = "com.alvarogg.bip"

    buildFeatures {
        buildConfig = true
    }

    defaultConfig {
        applicationId = "com.alvarogg.bip"
        versionCode = 2
        versionName = "1.1.0"

        manifestPlaceholders["MAPS_API_KEY"] = mapsApiKey
        buildConfigField("boolean", "HAS_MAPS_KEY", mapsApiKey.isNotBlank().toString())
    }

    buildTypes {
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro",
            )
        }
    }
}

dependencies {
    implementation(projects.core.data)
    implementation(projects.core.designsystem)

    implementation(projects.feature.arrivals)
    implementation(projects.feature.favorites)
    implementation(projects.feature.livebus)
    implementation(projects.feature.nearby)
    implementation(projects.feature.nfc)

    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.navigation.compose)

    androidTestImplementation(libs.androidx.navigation.testing)
    androidTestImplementation(libs.androidx.test.ext.junit)
    androidTestImplementation(libs.androidx.test.espresso.core)
}
