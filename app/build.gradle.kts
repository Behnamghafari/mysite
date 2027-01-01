plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}

fun buildConfigString(value: String): String {
    val escaped = value
        .replace("\\", "\\\\")
        .replace("\"", "\\\"")
        .replace("\n", "\\n")
    return "\"$escaped\""
}

android {
    namespace = "ir.behnamghafari.mysite"
    compileSdk = 35

    defaultConfig {
        val customName = providers.gradleProperty("customAppName").orElse("وب‌ساز").get()
        val customUrl = providers.gradleProperty("customSiteUrl").orElse("").get()
        val customIcon = providers.gradleProperty("customIcon").orElse("general").get()
        val builderApiUrl = providers.gradleProperty("builderApiUrl").orElse("").get()
        val packageSuffix = providers.gradleProperty("customPackageSuffix").orNull

        applicationId = if (packageSuffix.isNullOrBlank()) {
            "ir.behnamghafari.mysite"
        } else {
            "ir.behnamghafari.generated.$packageSuffix"
        }
        minSdk = 26
        targetSdk = 35
        versionCode = 1
        versionName = "1.0.0"
        resValue("string", "app_name", customName)
        buildConfigField("String", "DEFAULT_APP_NAME", buildConfigString(customName))
        buildConfigField("String", "DEFAULT_SITE_URL", buildConfigString(customUrl))
        buildConfigField("String", "DEFAULT_ICON_ID", buildConfigString(customIcon))
        buildConfigField("String", "BUILDER_API_URL", buildConfigString(builderApiUrl))
    }

    buildFeatures {
        buildConfig = true
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_21
        targetCompatibility = JavaVersion.VERSION_21
    }

    kotlinOptions {
        jvmTarget = "21"
    }

    signingConfigs {
        create("release") {
            val storeFilePath = System.getenv("ANDROID_KEYSTORE_FILE")
            if (!storeFilePath.isNullOrBlank()) {
                storeFile = file(storeFilePath)
                storePassword = System.getenv("ANDROID_KEYSTORE_PASSWORD")
                keyAlias = System.getenv("ANDROID_KEY_ALIAS")
                keyPassword = System.getenv("ANDROID_KEY_PASSWORD")
            }
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = false
            val hasSigning = !System.getenv("ANDROID_KEYSTORE_FILE").isNullOrBlank()
            if (hasSigning) signingConfig = signingConfigs.getByName("release")
        }
    }
}
