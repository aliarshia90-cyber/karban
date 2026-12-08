
plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.kotlin.serialization)
    alias(libs.plugins.ksp)
}

android {
    namespace = "com.example"
    compileSdk = 36

    defaultConfig {
        applicationId = "com.aistudio.karban.hrxmpq"
        minSdk = 26
        targetSdk = 36
        versionCode = 6
        versionName = "1.3.1"

        val playProProductId =
            (project.findProperty("KARBAN_PLAY_PRO_PRODUCT_ID") as? String)
                ?.trim() ?: ""

        val updateJsonUrl =
            (project.findProperty("KARBAN_UPDATE_JSON_URL") as? String)
                ?.trim()
                ?.ifEmpty { null }
                ?: "https://raw.githubusercontent.com/aliarshia90-cyber/karban/main/update.json"

        val bazaarAppUrl =
            (project.findProperty("KARBAN_BAZAAR_APP_URL") as? String)
                ?.trim() ?: ""

        buildConfigField(
            "String",
            "KARBAN_PLAY_PRO_PRODUCT_ID",
            "\"$playProProductId\""
        )
        buildConfigField(
            "String",
            "KARBAN_UPDATE_JSON_URL",
            "\"$updateJsonUrl\""
        )
        buildConfigField(
            "String",
            "KARBAN_BAZAAR_APP_URL",
            "\"$bazaarAppUrl\""
        )
    }

    signingConfigs {
        create("debugConfig") {
            storeFile = file("${rootDir}/debug.keystore")
            storePassword = "android"
            keyAlias = "androiddebugkey"
            keyPassword = "android"
        }

        create("releaseConfig") {
            val keystorePath =
                System.getenv("KARBAN_KEYSTORE_FILE")
                    ?: "release-keystore.jks"

            storeFile = file(keystorePath)
            storePassword =
                System.getenv("KARBAN_KEYSTORE_PASSWORD") ?: ""
            keyAlias =
                System.getenv("KARBAN_KEY_ALIAS") ?: ""
            keyPassword =
                System.getenv("KARBAN_KEY_PASSWORD") ?: ""
        }
    }

    buildTypes {
        release {
            signingConfig =
                signingConfigs.getByName("releaseConfig")

            isMinifyEnabled = false

            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
        }

        debug {
            signingConfig =
                signingConfigs.getByName("debugConfig")
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    buildFeatures {
        compose = true
        buildConfig = true
    }

    testOptions {
        unitTests.isIncludeAndroidResources = true

        unitTests.all {
            it.maxHeapSize = "1536m"
        }
    }
}

dependencies {
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.activity.compose)

    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.material.icons.extended)

    implementation(libs.androidx.navigation.compose)
    implementation(libs.androidx.room.runtime)
    implementation(libs.androidx.room.ktx)

    ksp(libs.androidx.room.compiler)

    implementation(libs.androidx.datastore.preferences)
    implementation(libs.androidx.biometric)
    implementation(libs.kotlinx.serialization.json)
    implementation(libs.play.billing.ktx)

    testImplementation(libs.junit)
    testImplementation(libs.robolectric)
    testImplementation(libs.androidx.test.core.ktx)
    testImplementation(platform(libs.androidx.compose.bom))
    testImplementation(libs.androidx.compose.ui.test.junit4)

    debugImplementation(libs.androidx.compose.ui.test.manifest)
}
