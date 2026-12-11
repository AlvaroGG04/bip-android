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

    // Exception types the repositories map to DataError.
    implementation(libs.kotlinx.serialization.core)
    implementation(libs.retrofit)

    // Device location: Fused Location Provider, awaited as a cancellable coroutine.
    implementation(libs.androidx.core.ktx)
    implementation(libs.play.services.location)
    implementation(libs.kotlinx.coroutines.play.services)

    // Tests read EMT fixtures with the production EmtJson configuration.
    testImplementation(libs.kotlinx.serialization.json)
}
