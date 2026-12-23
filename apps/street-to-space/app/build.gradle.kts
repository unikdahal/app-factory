import java.util.Properties

plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.plugin.compose")
}

val ads = Properties().apply { file("../ads.properties").inputStream().use { load(it) } }

// Live ads only when the release workflow builds for production. Everything else gets Google's test ads,
// so you and your testers can never click a real ad by accident.
val liveAds = System.getenv("ADS_MODE") == "live"

fun adId(key: String, test: String): String {
    if (!liveAds) return test
    return ads.getProperty(key).orEmpty().ifBlank { error("ads.properties: $key is empty, but ADS_MODE=live") }
}

val admobAppId = adId("appId", "ca-app-pub-3940256099942544~3347511713")

android {
    namespace = "com.inkfernstudio.streettospace"
    compileSdk { version = release(37) { minorApiLevel = 1 } }

    defaultConfig {
        applicationId = "com.inkfernstudio.streettospace"
        minSdk = 26
        targetSdk = 36
        versionCode = (System.getenv("VERSION_CODE") ?: "1").toInt()
        versionName = "1.0.$versionCode"
        manifestPlaceholders["admobAppId"] = admobAppId
        buildConfigField("String", "ADMOB_APP_ID", "\"$admobAppId\"")
        buildConfigField("String", "BANNER_UNIT", "\"${adId("bannerUnit", "ca-app-pub-3940256099942544/9214589741")}\"")
        // The page that jumps to any place. Never in a build with live ads.
        buildConfigField("boolean", "TESTING", "${!liveAds}")
        // Optional: without a live ID the offers of a gift video simply don't appear.
        buildConfigField("String", "REWARDED_UNIT", "\"${if (liveAds) ads.getProperty("rewardedUnit").orEmpty() else "ca-app-pub-3940256099942544/5224354917"}\"")
        buildConfigField("String", "INTERSTITIAL_UNIT", "\"${adId("interstitialUnit", "ca-app-pub-3940256099942544/1033173712")}\"")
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
            // Play asks for at least 25% code optimization from 15 Feb 2027.
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"))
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
        checkDependencies = true
        textReport = true
    }
}

dependencies {
    implementation(project(":core:ui"))
    implementation(project(":apps:street-to-space:logic"))
    implementation(libs.gma)
}
