import com.alvarogg.bip.buildlogic.BipBuildConfig
import com.alvarogg.bip.buildlogic.addUnitTestDependencies
import com.alvarogg.bip.buildlogic.configureKotlinJvmTarget
import com.android.build.api.dsl.ApplicationExtension
import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.kotlin.dsl.configure

class AndroidApplicationConventionPlugin : Plugin<Project> {
    override fun apply(target: Project) {
        with(target) {
            pluginManager.apply("com.android.application")

            extensions.configure<ApplicationExtension> {
                compileSdk = BipBuildConfig.COMPILE_SDK
                compileSdkMinor = BipBuildConfig.COMPILE_SDK_MINOR
                defaultConfig {
                    minSdk = BipBuildConfig.MIN_SDK
                    targetSdk = BipBuildConfig.TARGET_SDK
                    testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
                }
                compileOptions {
                    sourceCompatibility = BipBuildConfig.javaVersion
                    targetCompatibility = BipBuildConfig.javaVersion
                }
                testOptions {
                    unitTests.isReturnDefaultValues = true
                }
            }

            configureKotlinJvmTarget()
            addUnitTestDependencies()
        }
    }
}
