plugins {
    alias(libs.plugins.bip.jvm.library)
}

// Test helpers shared by the modules' unit tests. Only ever a testImplementation dependency.
dependencies {
    api(projects.core.domain)
    api(libs.junit)
    api(libs.kotlinx.coroutines.test)
}
