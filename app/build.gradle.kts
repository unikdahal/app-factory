plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.plugin.compose")
}

// Real ad IDs come from the environment of a production build. Every other build uses Google's test IDs.
fun adId(name: String, test: String): String {
    if (System.getenv("ADS_MODE") != "live") return test
    return System.getenv(name).orEmpty().ifBlank { error("$name is empty, but ADS_MODE=live") }
}

val admobAppId = adId("ADMOB_APP_ID", "ca-app-pub-3940256099942544~3347511713")

android {
    namespace = "com.inkfernstudio.shiftcalendar"
    compileSdk { version = release(37) { minorApiLevel = 1 } }

    defaultConfig {
        applicationId = "com.inkfernstudio.shiftcalendar"
        minSdk = 26
        targetSdk = 36
        versionCode = (System.getenv("VERSION_CODE") ?: "1").toInt()
        versionName = "1.0.$versionCode"
        manifestPlaceholders["admobAppId"] = admobAppId
        buildConfigField("String", "BANNER_UNIT", "\"${adId("ADMOB_BANNER", "ca-app-pub-3940256099942544/9214589741")}\"")
        buildConfigField("String", "INTERSTITIAL_UNIT", "\"${adId("ADMOB_INTERSTITIAL", "ca-app-pub-3940256099942544/1033173712")}\"")
    }

    signingConfigs {
        create("upload") {
            System.getenv("KEYSTORE_PATH")?.let {
                storeFile = file(it)
                storePassword = System.getenv("KEYSTORE_PASSWORD")
                keyAlias = System.getenv("KEY_ALIAS")
                keyPassword = System.getenv("KEY_PASSWORD")
            }
        }
    }

    buildTypes {
        debug { applicationIdSuffix = ".debug" }
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
            if (System.getenv("KEYSTORE_PATH") != null) signingConfig = signingConfigs.getByName("upload")
        }
    }

    buildFeatures {
        compose = true
        buildConfig = true
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    lint {
        abortOnError = true
        textReport = true
    }
}

dependencies {
    implementation(project(":domain"))
    implementation(platform(libs.compose.bom))
    implementation(libs.compose.material3)
    implementation(libs.compose.foundation)
    implementation(libs.activity.compose)
    implementation(libs.gma)
    implementation(libs.ump)
    implementation(libs.coroutines.android)
}
