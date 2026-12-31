import java.util.Properties

plugins { id("com.android.application") }

// Lokasi file properti kunci diberikan lewat -PgiserKeys=... atau ~/.gradle/gradle.properties.
val keys = Properties().apply {
    providers.gradleProperty("giserKeys").orNull?.let { file(it).inputStream().use(::load) }
}

android {
    namespace = "io.github.giser"
    compileSdk = 36
    buildToolsVersion = "36.0.0"

    defaultConfig {
        applicationId = "io.github.erwinfad.giser"
        minSdk = 36
        // Sengaja 36: target 37 membuat perubahan volume setelah autostart diabaikan Android 17.
        targetSdk = 36
        versionCode = 4
        versionName = "1.0"
    }
    signingConfigs {
        if (!keys.isEmpty) create("release") {
            storeFile = file(keys.getProperty("storeFile"))
            storePassword = keys.getProperty("storePassword")
            keyAlias = keys.getProperty("keyAlias")
            keyPassword = keys.getProperty("keyPassword")
        }
    }
    buildTypes {
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles("proguard-rules.pro")
            signingConfig = signingConfigs.findByName("release")
        }
    }
    testOptions { unitTests.isIncludeAndroidResources = true }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
}

dependencies {
    testImplementation("junit:junit:4.13.2")
    testImplementation("org.robolectric:robolectric:4.18.1")
}
