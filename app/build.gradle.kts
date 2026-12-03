import java.net.URI

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.kotlin.serialization)
    alias(libs.plugins.ksp)
    alias(libs.plugins.hilt)
    alias(libs.plugins.room)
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
val releaseKeystorePath = providers.environmentVariable("SMARTHIRE_KEYSTORE_PATH").orNull
val releaseKeystorePassword = providers.environmentVariable("SMARTHIRE_KEYSTORE_PASSWORD").orNull
val releaseKeyAlias = providers.environmentVariable("SMARTHIRE_KEY_ALIAS").orNull
val releaseKeyPassword = providers.environmentVariable("SMARTHIRE_KEY_PASSWORD").orNull
val signingInputs = listOf(releaseKeystorePath, releaseKeystorePassword, releaseKeyAlias, releaseKeyPassword)
val signRelease = signingInputs.any { it != null }
require(!signRelease || signingInputs.all { !it.isNullOrBlank() }) {
    "Set all four Smart Hire signing environment variables together."
}
require(!signRelease || releaseApiUrl.isPresent) {
    "Set smartHireReleaseApiUrl before signing a Smart Hire release."
}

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

    signingConfigs {
        if (signRelease) {
            create("smartHireRelease") {
                storeFile = rootProject.file(checkNotNull(releaseKeystorePath))
                storePassword = releaseKeystorePassword
                keyAlias = releaseKeyAlias
                keyPassword = releaseKeyPassword
            }
        }
    }

    buildTypes {
        debug {
            buildConfigField("String", "API_BASE_URL", "\"${apiUrl(debugApiUrl.get(), allowLocalHttp = true)}\"")
        }
        release {
            val url = releaseApiUrl.orNull?.let { apiUrl(it, allowLocalHttp = false) }.orEmpty()
            buildConfigField("String", "API_BASE_URL", "\"$url\"")
            if (signRelease) signingConfig = signingConfigs.getByName("smartHireRelease")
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

room {
    schemaDirectory("$projectDir/schemas")
}

dependencies {
    implementation(libs.retrofit.serialization)
    implementation(libs.serialization.json)
    implementation(libs.hilt.android)
    ksp(libs.hilt.compiler)
    implementation(libs.room.runtime)
    ksp(libs.room.compiler)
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
    implementation(libs.androidx.navigation.compose)
    implementation(libs.androidx.datastore.preferences)
    implementation(libs.androidx.appcompat)
    implementation(libs.retrofit)
    implementation(libs.okhttp)
    testImplementation(libs.junit)
    testImplementation(libs.okhttp.mockwebserver)
    testImplementation(libs.kotlinx.coroutines.test)
    androidTestImplementation(platform(libs.androidx.compose.bom))
    androidTestImplementation(libs.androidx.compose.ui.test.junit4)
    androidTestImplementation(libs.androidx.espresso.core)
    androidTestImplementation(libs.androidx.junit)
    debugImplementation(libs.androidx.compose.ui.test.manifest)
    debugImplementation(libs.androidx.compose.ui.tooling)
}
