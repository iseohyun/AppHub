plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
}

// 릴리스 서명 키: 내 모든 앱이 같은 키를 쓴다(그래야 허브에서 업데이트가 이어진다).
// 값은 저장소가 아니라 사용자 gradle.properties(%USERPROFILE%\.gradle\gradle.properties)에 둔다.
val releaseStoreFile = providers.gradleProperty("ISEOHYUN_RELEASE_STORE_FILE").orNull

android {
    namespace = "com.iseohyun.hub"
    compileSdk {
        version = release(37)
    }

    defaultConfig {
        applicationId = "com.iseohyun.hub"
        minSdk = 26
        targetSdk = 37
        versionCode = 5
        versionName = "1.4.0"
        // 빌드 표시(YYYYMMDDvN): 배포할 때마다 날짜와 N을 고친다. 문서 정보 · 서랍 하단에 보인다
        buildConfigField("String", "BUILD_MARK", "\"20261219v4\"")
    }

    signingConfigs {
        if (releaseStoreFile != null) {
            create("release") {
                storeFile = file(releaseStoreFile)
                storePassword = providers.gradleProperty("ISEOHYUN_RELEASE_STORE_PASSWORD").get()
                keyAlias = providers.gradleProperty("ISEOHYUN_RELEASE_KEY_ALIAS").get()
                keyPassword = providers.gradleProperty("ISEOHYUN_RELEASE_KEY_PASSWORD").get()
            }
        }
    }

    buildTypes {
        release {
            optimization {
                enable = false
            }
            if (releaseStoreFile != null) {
                signingConfig = signingConfigs.getByName("release")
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
    // 앱 아이콘(홈페이지 홍보 페이지의 svg · png)을 주소에서 받아 그린다
    implementation(libs.coil.compose)
    implementation(libs.coil.svg)
    implementation(libs.coil.network)
    debugImplementation(libs.androidx.compose.ui.tooling)
}
