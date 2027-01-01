plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}

val appName = providers.gradleProperty("APP_NAME").orElse("MySite").get()
val appId = providers.gradleProperty("APP_ID").orElse("ir.behnamghafari.mysite").get()
val siteUrl = providers.gradleProperty("SITE_URL").orElse("").get()
val escapedSiteUrl = siteUrl.replace("\\", "\\\\").replace("\"", "\\\"")

require(appId.matches(Regex("[a-zA-Z][a-zA-Z0-9_]*(\\.[a-zA-Z][a-zA-Z0-9_]*)+"))) {
    "APP_ID must be a valid Android application ID"
}

android {
    namespace = "ir.behnamghafari.mysite"
    compileSdk = 35

    defaultConfig {
        applicationId = appId
        minSdk = 26
        targetSdk = 35
        versionCode = 1
        versionName = "1.0.0"
        resValue("string", "app_name", appName)
        buildConfigField("String", "SITE_URL", "\"$escapedSiteUrl\"")
    }

    buildFeatures {
        buildConfig = true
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
