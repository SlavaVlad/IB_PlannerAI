plugins {
    id("com.android.application") version "9.5.1"
}

android {
    namespace = "dev.tishe.openjev.probe"
    compileSdk = 37
    defaultConfig {
        applicationId = "dev.tishe.openjev.probe"
        minSdk = 31
        targetSdk = 37
        versionCode = 1
        versionName = "0.1"
        ndk { abiFilters += "arm64-v8a" }
    }
    sourceSets["main"].java.srcDir("src/main/kotlin")
    sourceSets["main"].jniLibs.srcDir("../results/android/jniLibs")
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
}
