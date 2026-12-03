import java.net.URI

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
}

fun apiUrl(raw: String, allowLocalHttp: Boolean): String {
    val url = URI(raw)
    val localHttp = allowLocalHttp && url.scheme == "http" &&
        url.host in setOf("10.0.2.2", "127.0.0.1", "localhost")
    require((url.scheme == "https" || localHttp) && url.host != null &&
        url.userInfo == null && url.query == null && url.fragment == null &&
        url.rawPath.orEmpty() in setOf("", "/")) {
        "Smart Hire API URL must be an HTTPS origin or a supported local debug origin."
    }
    return raw.trimEnd('/') + "/"
}

val debugApiUrl = providers.gradleProperty("smartHireDebugApiUrl")
    .orElse("http://10.0.2.2:5085")
val releaseApiUrl = providers.gradleProperty("smartHireReleaseApiUrl")

android {
    namespace = "com.example.mobileapp"
    compileSdk {
        version = release(37)
    }

    defaultConfig {
        applicationId = "com.example.mobileapp"
        minSdk = 26
        targetSdk = 37
        versionCode = 1
        versionName = "0.1.0"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    buildTypes {
        debug {
            buildConfigField("String", "API_BASE_URL", "\"${apiUrl(debugApiUrl.get(), allowLocalHttp = true)}\"")
        }
        release {
            val url = releaseApiUrl.orNull?.let { apiUrl(it, allowLocalHttp = false) }.orEmpty()
            buildConfigField("String", "API_BASE_URL", "\"$url\"")
            optimization {
                enable = true
                packageScope = setOf("androidx.**", "kotlin.**", "kotlinx.**")
            }
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
    buildFeatures {
        compose = true
        buildConfig = true
    }
}

dependencies {
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.lifecycle.viewmodel)
    implementation(libs.retrofit)
    implementation(libs.okhttp)
    testImplementation(libs.junit)
    testImplementation(libs.okhttp.mockwebserver)
    androidTestImplementation(platform(libs.androidx.compose.bom))
    androidTestImplementation(libs.androidx.compose.ui.test.junit4)
    androidTestImplementation(libs.androidx.espresso.core)
    androidTestImplementation(libs.androidx.junit)
    debugImplementation(libs.androidx.compose.ui.test.manifest)
    debugImplementation(libs.androidx.compose.ui.tooling)
}
