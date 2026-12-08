import java.util.Properties

plugins {
    alias(libs.plugins.androidApplication)
    alias(libs.plugins.composeCompiler)
}

/*
 * Per-developer settings live in local.properties at the project root (gitignored):
 *   carvolf.apiBaseUrl=http://10.0.2.2:6001          # debug API; default is the local console app
 *   carvolf.vercelBypass=<Vercel bypass secret>       # unused: staging is no longer deployed (8 Dec 2026)
 * Release builds always use production and never carry the bypass secret.
 */
val local = Properties().apply {
    rootProject.file("local.properties").takeIf { it.exists() }?.inputStream()?.use { load(it) }
}
fun quoted(value: String) = "\"" + value.replace("\\", "\\\\").replace("\"", "\\\"") + "\""

android {
    namespace = "com.carvolf.volfconsole.android"
    compileSdk {
        // Compose 1.13 needs API 37.1 to compile against; targetSdk stays separate.
        version = release(libs.versions.android.compileSdk.get().toInt()) { minorApiLevel = 1 }
    }

    defaultConfig {
        applicationId = "com.carvolf.volfconsole"
        minSdk = libs.versions.android.minSdk.get().toInt()
        targetSdk = libs.versions.android.targetSdk.get().toInt()
        versionCode = 1
        versionName = "0.1.0"
    }

    buildTypes {
        debug {
            applicationIdSuffix = ".debug"
            buildConfigField("String", "API_BASE_URL", quoted(local.getProperty("carvolf.apiBaseUrl", "http://10.0.2.2:6001")))
            buildConfigField("String", "VERCEL_BYPASS", quoted(local.getProperty("carvolf.vercelBypass", "")))
        }
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
            buildConfigField("String", "API_BASE_URL", quoted("https://volfconsole.carvolf.com"))
            buildConfigField("String", "VERCEL_BYPASS", quoted(""))
        }
    }

    buildFeatures {
        buildConfig = true
        compose = true
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    packaging {
        resources.excludes += "/META-INF/{AL2.0,LGPL2.1}"
    }
}

dependencies {
    implementation(project(":composeApp"))
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.core.splashscreen)
    implementation(libs.koin.android)
    implementation(libs.kotlinx.coroutines.android)
}
