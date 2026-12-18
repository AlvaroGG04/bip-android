import com.alvarogg.bip.buildlogic.libs
import com.alvarogg.bip.buildlogic.library
import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.kotlin.dsl.dependencies

/**
 * A feature module: Android library + Compose + Hilt + type-safe navigation routes.
 * Features depend on the domain layer and the design system, never on :core:data.
 */
class AndroidFeatureConventionPlugin : Plugin<Project> {
    override fun apply(target: Project) {
        with(target) {
            pluginManager.apply("bip.android.library")
            pluginManager.apply("bip.android.compose")
            pluginManager.apply("bip.android.hilt")
            pluginManager.apply("org.jetbrains.kotlin.plugin.serialization")

            dependencies {
                add("implementation", project(":core:designsystem"))
                add("implementation", project(":core:domain"))
                add("implementation", project(":core:model"))

                add("implementation", libs.library("androidx-hilt-lifecycle-viewmodel-compose"))
                add("implementation", libs.library("androidx-lifecycle-runtime-compose"))
                add("implementation", libs.library("androidx-lifecycle-viewmodel-compose"))
                add("implementation", libs.library("androidx-navigation-compose"))
                add("implementation", libs.library("kotlinx-serialization-core"))

                // ViewModel tests run on a test Main dispatcher (MainDispatcherRule).
                add("testImplementation", project(":core:testing"))
            }
        }
    }
}
