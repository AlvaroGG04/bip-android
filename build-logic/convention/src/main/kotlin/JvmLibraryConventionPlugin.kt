import com.alvarogg.bip.buildlogic.BipBuildConfig
import com.alvarogg.bip.buildlogic.addUnitTestDependencies
import com.alvarogg.bip.buildlogic.configureKotlinJvmTarget
import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.api.plugins.JavaPluginExtension
import org.gradle.kotlin.dsl.configure

/** Pure Kotlin/JVM module (no Android dependencies), e.g. :core:model and :core:domain. */
class JvmLibraryConventionPlugin : Plugin<Project> {
    override fun apply(target: Project) {
        with(target) {
            pluginManager.apply("org.jetbrains.kotlin.jvm")

            extensions.configure<JavaPluginExtension> {
                sourceCompatibility = BipBuildConfig.javaVersion
                targetCompatibility = BipBuildConfig.javaVersion
            }

            configureKotlinJvmTarget()
            addUnitTestDependencies()
        }
    }
}
