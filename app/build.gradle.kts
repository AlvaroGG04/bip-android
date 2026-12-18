plugins {
    alias(libs.plugins.bip.android.application)
    alias(libs.plugins.bip.android.compose)
    alias(libs.plugins.bip.android.hilt)
}

android {
    namespace = "com.alvarogg.bip"

    defaultConfig {
        applicationId = "com.alvarogg.bip"
        versionCode = 1
        versionName = "0.1.0"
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
