plugins {
    alias(libs.plugins.bip.jvm.library)
}

dependencies {
    api(projects.core.model)
    api(libs.kotlinx.coroutines.core)
    // Use cases get @Inject constructors without depending on Hilt or Android.
    implementation(libs.javax.inject)

    testImplementation(projects.core.testing)
}
