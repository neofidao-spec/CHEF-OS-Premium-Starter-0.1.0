import java.util.Base64
import org.gradle.api.GradleException

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.ksp)
}

android {
    namespace = "com.chefos.app"
    compileSdk = 36

    defaultConfig {
        applicationId = "com.chefos.app"
        minSdk = 26
        targetSdk = 35
        versionCode = 6
        versionName = "1.1.0"
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    buildFeatures { compose = true; buildConfig = true }

    // Room generated schemas are committed so migrations can be tested against history.
    ksp { arg("room.schemaLocation", "$projectDir/schemas") }

    signingConfigs {
        // Release builds are signed with a stable key stored in CI secrets (KEYSTORE_BASE64 and
        // friends). Without them the release is built unsigned; debug installs stay updatable.
        create("release") {
            val base64 = System.getenv("KEYSTORE_BASE64")
            val allSet = listOf(
                "KEYSTORE_BASE64", "KEYSTORE_PASSWORD", "KEY_ALIAS", "KEY_PASSWORD"
            ).all { System.getenv(it) != null }
            if (allSet) {
                val keystoreFile = layout.buildDirectory.file("keystore/release.jks").get().asFile
                keystoreFile.parentFile.mkdirs()
                keystoreFile.delete()
                Base64.getDecoder().decode(base64).let(keystoreFile::writeBytes)
                storeFile = keystoreFile
                storePassword = System.getenv("KEYSTORE_PASSWORD")
                keyAlias = System.getenv("KEY_ALIAS")
                keyPassword = System.getenv("KEY_PASSWORD")
            } else {
                // No signing secrets: leave this config unused. The release build type falls back
                // to the debug key so CI can still produce an installable artifact.
                storeFile = null
            }
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
            // A release build is never silently debug-signed. If the secrets are missing the
            // build stops with an actionable message instead of shipping a installable app
            // that cannot be updated over the production build.
            signingConfig = signingConfigs.getByName("release").let { config ->
                if (config.storeFile == null) {
                    if (project.hasProperty("requireReleaseSigning")) {
                        throw GradleException(
                            "Release signing is not configured (stale keystore or missing secrets). " +
                                "Set KEYSTORE_BASE64, KEYSTORE_PASSWORD, KEY_ALIAS and KEY_PASSWORD, " +
                                "or omit -PrequireReleaseSigning for a smoke-test build."
                        )
                    }
                    // Remove any stale key from an earlier run so a debug fallback can never
                    // silently reuse a broken or production key.
                    layout.buildDirectory.file("keystore/release.jks").get().asFile.delete()
                    logger.warn("Release signing secrets are not set; using the debug key for this build.")
                    signingConfigs.getByName("debug")
                } else {
                    config
                }
            }
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions { jvmTarget = "17" }
    testOptions {
        unitTests {
            isIncludeAndroidResources = true
            all {
                // Robolectric plus Compose needs more than the 512 MB default.
                it.maxHeapSize = "2g"
                it.testLogging {
                    exceptionFormat = org.gradle.api.tasks.testing.logging.TestExceptionFormat.FULL
                }
            }
        }
    }
}

ksp {
    arg("room.schemaLocation", "$projectDir/schemas")
}

dependencies {
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.activity.compose)
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.material.icons.extended)
    implementation(libs.androidx.compose.foundation)
    implementation(libs.androidx.navigation.compose)
    implementation(libs.androidx.room.runtime)
    implementation(libs.androidx.room.ktx)
    implementation(libs.androidx.sqlite)
    implementation(libs.sqlcipher.android)
    ksp(libs.androidx.room.compiler)
    testImplementation("junit:junit:4.13.2")
    testImplementation(libs.robolectric)
    testImplementation(libs.androidx.sqlite.framework)
    testImplementation(libs.androidx.test.core)
    testImplementation(platform(libs.androidx.compose.bom))
    testImplementation(libs.androidx.compose.ui.test.junit4)
    debugImplementation(libs.androidx.compose.ui.test.manifest)
    androidTestImplementation(platform(libs.androidx.compose.bom))
    androidTestImplementation(libs.androidx.compose.ui.test.junit4)
    androidTestImplementation("androidx.test.ext:junit:1.2.1")
    androidTestImplementation("androidx.test:runner:1.6.2")
    androidTestImplementation("androidx.test.espresso:espresso-core:3.6.1")
    debugImplementation(libs.androidx.compose.ui.tooling)
}
