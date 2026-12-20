plugins {
    alias(libs.plugins.android.application)
}

android {
    namespace = "dev.nasuta.stm.lab5"
    compileSdk {
        version = release(37)
    }

    defaultConfig {
        applicationId = "dev.nasuta.stm.lab5"
        minSdk = 33
        targetSdk = 37
        versionCode = 1
        versionName = "1.0"
    }

    buildTypes {
        release {
            optimization {
                enable = true
                packageScope = setOf("androidx.**", "kotlin.**", "kotlinx.**")
            }
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
}

dependencies {
    implementation(project(":shared"))
    implementation(libs.androidx.activity.ktx)
    implementation(libs.androidx.appcompat)
    implementation(libs.androidx.core.ktx)
    implementation(libs.grpc.okhttp)
    implementation(libs.kotlinx.coroutines.android)
    implementation(libs.material)
}
