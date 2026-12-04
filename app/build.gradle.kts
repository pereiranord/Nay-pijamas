import java.util.Properties

plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.plugin.compose")
    id("io.github.takahirom.roborazzi")
}

// Release signing comes from environment variables (GitHub Actions secrets) or from a local
// keystore.properties that never goes into git. Without either, release builds use the debug key.
val signingProps = Properties().apply {
    val f = rootProject.file("keystore.properties")
    if (f.exists()) f.inputStream().use { load(it) }
}
fun signingValue(env: String, prop: String): String? =
    System.getenv(env)?.takeIf { it.isNotBlank() } ?: signingProps.getProperty(prop)

android {
    namespace = "com.pereiranord.ilhadinamica"
    compileSdk {
        version = release(37) { minorApiLevel = 2 }
    }

    defaultConfig {
        applicationId = "com.pereiranord.ilhadinamica"
        minSdk = 26
        targetSdk = 36
        versionCode = System.getenv("ILHA_VERSION_CODE")?.toIntOrNull() ?: 101
        versionName = System.getenv("ILHA_VERSION_NAME") ?: "0.1.1"
        // GitHub repository that hosts the releases the updater looks at, and the tag prefix that
        // marks this app's releases (the repository also holds other projects' releases).
        buildConfigField("String", "UPDATE_REPO", "\"pereiranord/Nay-pijamas\"")
        buildConfigField("String", "UPDATE_TAG_PREFIX", "\"ilha-dinamica-v\"")
    }

    signingConfigs {
        create("release") {
            val storePath = signingValue("ILHA_KEYSTORE_PATH", "storeFile")
            if (storePath != null && file(storePath).exists()) {
                storeFile = file(storePath)
                storePassword = signingValue("ILHA_KEYSTORE_PASSWORD", "storePassword")
                keyAlias = signingValue("ILHA_KEY_ALIAS", "keyAlias")
                keyPassword = signingValue("ILHA_KEY_PASSWORD", "keyPassword")
            }
        }
    }

    // "github": the version distributed by GitHub Releases, with the built-in updater.
    // "play": the version for the Play Store, with no updater, no internet and no install permission.
    flavorDimensions += "store"
    productFlavors {
        create("github") {
            dimension = "store"
            buildConfigField("boolean", "HAS_UPDATER", "true")
        }
        create("play") {
            dimension = "store"
            buildConfigField("boolean", "HAS_UPDATER", "false")
        }
    }

    buildTypes {
        getByName("debug") {
            applicationIdSuffix = ".debug"
            versionNameSuffix = "-debug"
        }
        getByName("release") {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
            val rel = signingConfigs.getByName("release")
            signingConfig = if (rel.storeFile != null) rel else signingConfigs.getByName("debug")
        }
    }

    buildFeatures {
        compose = true
        buildConfig = true
    }

    androidResources {
        generateLocaleConfig = true
    }

    testOptions {
        unitTests {
            isIncludeAndroidResources = true
            all { it.systemProperty("robolectric.pixelCopyRenderMode", "hardware") }
        }
    }

    packaging {
        resources.excludes += setOf("META-INF/AL2.0", "META-INF/LGPL2.1", "META-INF/*.kotlin_module")
    }
}

dependencies {
    implementation(platform("androidx.compose:compose-bom:2026.12.00"))
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.ui:ui-graphics")
    implementation("androidx.compose.foundation:foundation")
    implementation("androidx.compose.animation:animation")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.material:material-icons-extended:1.7.8")
    implementation("androidx.activity:activity-compose:1.13.0")
    implementation("androidx.core:core-ktx:1.19.1")
    implementation("androidx.lifecycle:lifecycle-runtime-compose:2.11.1")
    implementation("androidx.lifecycle:lifecycle-service:2.11.1")
    implementation("androidx.palette:palette-ktx:1.1.0")
    implementation("io.github.kyant0:backdrop:2.0.2")
    // QR code reader: ZXing core is plain Java and works offline (no Google Play services, no telemetry).
    implementation("com.google.zxing:core:3.5.4")
    implementation("androidx.camera:camera-camera2:1.7.0")
    implementation("androidx.camera:camera-lifecycle:1.7.0")
    implementation("androidx.camera:camera-view:1.7.0")

    debugImplementation("androidx.compose.ui:ui-tooling")
    debugImplementation("androidx.compose.ui:ui-test-manifest")

    testImplementation("junit:junit:4.13.2")
    testImplementation("org.robolectric:robolectric:4.18.1")
    testImplementation("androidx.compose.ui:ui-test-junit4")
    testImplementation("io.github.takahirom.roborazzi:roborazzi:1.81.0")
    testImplementation("io.github.takahirom.roborazzi:roborazzi-compose:1.81.0")
}
