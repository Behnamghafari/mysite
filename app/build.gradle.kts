plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}
android {
    namespace = "ir.behnamghafari.mysite"
    compileSdk = 35
    defaultConfig {
        applicationId = "ir.behnamghafari.mysite"
        minSdk = 26
        targetSdk = 35
        versionCode = 1
        versionName = "1.0.0"
    }
}
