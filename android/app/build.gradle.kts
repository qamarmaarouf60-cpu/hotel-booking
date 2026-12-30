plugins {
    alias(libs.plugins.android.application)
}

android {
    namespace = "com.emsi.smartbooking"
    compileSdk = 36

    defaultConfig {
        applicationId = "com.emsi.smartbooking"
        minSdk = 24          // Android 7.0
        targetSdk = 36
        versionCode = 2
        versionName = "2.0"
    }

    buildTypes {
        release {
            isMinifyEnabled = false
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
}

dependencies {
    implementation(libs.appcompat)
    implementation(libs.material)
    implementation(libs.constraintlayout)
}
