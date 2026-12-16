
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
        versionCode = 9
        versionName = "1.5.0"

        fun readBuildOption(name: String, defaultValue: String = ""): String {
            val fromProp = (project.findProperty(name) as? String)?.trim()?.ifEmpty { null }
            val fromEnv = System.getenv(name)?.trim()?.ifEmpty { null }
            return fromProp ?: fromEnv ?: defaultValue
        }

        fun escapeBuildConfigString(value: String): String =
            value
                .replace("\\", "\\\\")
                .replace("\"", "\\\"")
                .replace("\r", "")
                .replace("\n", "\\n")

        val billingStore = readBuildOption("KARBAN_BILLING_STORE", "bazaar").lowercase()
        val playProProductId = readBuildOption("KARBAN_PLAY_PRO_PRODUCT_ID")
        val bazaarProProductId = readBuildOption("KARBAN_BAZAAR_PRO_PRODUCT_ID", "karban_pro_lifetime")
        val bazaarRsaPublicKey = readBuildOption("KARBAN_BAZAAR_RSA_PUBLIC_KEY")
        val updateJsonUrl = readBuildOption(
            "KARBAN_UPDATE_JSON_URL",
            "https://raw.githubusercontent.com/aliarshia90-cyber/karban/main/update.json",
        )
        val bazaarAppUrl = readBuildOption("KARBAN_BAZAAR_APP_URL")
        val isPersonalProBuild = readBuildOption("KARBAN_PERSONAL_PRO", "false")
            .equals("true", ignoreCase = true)

        buildConfigField(
            "boolean",
            "KARBAN_PERSONAL_PRO",
            isPersonalProBuild.toString()
        )
        buildConfigField(
            "String",
            "KARBAN_BILLING_STORE",
            "\"${escapeBuildConfigString(billingStore)}\""
        )
        buildConfigField(
            "String",
            "KARBAN_PLAY_PRO_PRODUCT_ID",
            "\"${escapeBuildConfigString(playProProductId)}\""
        )
        buildConfigField(
            "String",
            "KARBAN_BAZAAR_PRO_PRODUCT_ID",
            "\"${escapeBuildConfigString(bazaarProProductId)}\""
        )
        buildConfigField(
            "String",
            "KARBAN_BAZAAR_RSA_PUBLIC_KEY",
            "\"${escapeBuildConfigString(bazaarRsaPublicKey)}\""
        )
        buildConfigField(
            "String",
            "KARBAN_UPDATE_JSON_URL",
            "\"${escapeBuildConfigString(updateJsonUrl)}\""
        )
        buildConfigField(
            "String",
            "KARBAN_BAZAAR_APP_URL",
            "\"${escapeBuildConfigString(bazaarAppUrl)}\""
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
    implementation(libs.poolakey)

    testImplementation(libs.junit)
    testImplementation(libs.robolectric)
    testImplementation(libs.androidx.test.core.ktx)
    testImplementation(platform(libs.androidx.compose.bom))
    testImplementation(libs.androidx.compose.ui.test.junit4)

    debugImplementation(libs.androidx.compose.ui.test.manifest)
}
