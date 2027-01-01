import java.util.Properties

plugins {
  alias(libs.plugins.android.application)
  alias(libs.plugins.compose.compiler)
  alias(libs.plugins.kotlin.serialization)
  alias(libs.plugins.ksp)
  alias(libs.plugins.hilt)
}

// 本机签名配置（keystore 路径与口令），由 local.properties 注入，不入库（AGENTS.md 安全要求）。
val localProperties =
    Properties().apply {
        val file = rootProject.file("local.properties")
        if (file.exists()) file.inputStream().use { load(it) }
    }
val releaseKeystoreFile = localProperties.getProperty("keystore.path")?.let { rootProject.file(it) }
val hasReleaseKeystore = releaseKeystoreFile != null && releaseKeystoreFile.exists()

android {
  namespace = "pro.junjie.kiwipocket"
  // Compose 1.13 起要求 compileSdk >= 37.1；targetSdk 保持 37 不变。
  compileSdk {
    version = release(37) {
      minorApiLevel = 2
    }
  }
  defaultConfig {
    applicationId = "pro.junjie.kiwipocket"
    minSdk = 24
    targetSdk = 37
    versionCode = 19
    versionName = "1.11.2"
  }

  signingConfigs {
    // 仅在 local.properties 配置了可用 keystore 时生效；未配置的机器（如 CI）回退为未签名构建。
    if (hasReleaseKeystore) {
      create("release") {
        storeFile = releaseKeystoreFile
        storePassword = localProperties.getProperty("keystore.storePassword")
        keyAlias = localProperties.getProperty("keystore.keyAlias")
        keyPassword = localProperties.getProperty("keystore.keyPassword")
      }
    }
  }

  buildTypes {
    release {
      // R8 代码压缩 + 资源收缩（kotlinx.serialization / Hilt / Room / OkHttp 均自带 consumer rules）
      isMinifyEnabled = true
      isShrinkResources = true
      proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
      if (hasReleaseKeystore) {
        signingConfig = signingConfigs.getByName("release")
      }
    }
  }
  compileOptions {
    sourceCompatibility = JavaVersion.VERSION_17
    targetCompatibility = JavaVersion.VERSION_17
  }
  buildFeatures {
    compose = true
    aidl = false
    buildConfig = true
    shaders = false
  }

  packaging {
    resources {
      excludes += "/META-INF/{AL2.0,LGPL2.1}"
    }
  }
}

kotlin {
  jvmToolchain(17)
}

dependencies {
  val composeBom = platform(libs.androidx.compose.bom)
  implementation(composeBom)
  androidTestImplementation(composeBom)

  // Core Android dependencies
  implementation(libs.androidx.core.ktx)
  implementation(libs.androidx.lifecycle.runtime.ktx)
  implementation(libs.androidx.activity.compose)

  // Arch Components
  implementation(libs.androidx.lifecycle.runtime.compose)
  implementation(libs.androidx.lifecycle.viewmodel.compose)

  // Compose
  implementation(libs.androidx.compose.ui)
  implementation(libs.androidx.compose.ui.tooling.preview)
  implementation(libs.androidx.compose.material3)
  implementation(libs.androidx.compose.material.icons.core)
  // Tooling
  debugImplementation(libs.androidx.compose.ui.tooling)
  // Instrumented tests
  androidTestImplementation(libs.androidx.compose.ui.test.junit4)
  debugImplementation(libs.androidx.compose.ui.test.manifest)

  // Local tests: jUnit, coroutines, Android runner
  testImplementation(libs.junit)
  testImplementation(libs.kotlinx.coroutines.test)

  // Instrumented tests: jUnit rules and runners
  androidTestImplementation(libs.androidx.test.core)
  androidTestImplementation(libs.androidx.test.ext.junit)
  androidTestImplementation(libs.androidx.test.runner)
  androidTestImplementation(libs.androidx.test.espresso.core)

  // Navigation
  implementation(libs.androidx.navigation3.ui)
  implementation(libs.androidx.navigation3.runtime)
  implementation(libs.androidx.lifecycle.viewmodel.navigation3)

  // Coroutines (Android main dispatcher)
  implementation(libs.kotlinx.coroutines.android)

  // Dependency injection (Hilt)
  implementation(libs.hilt.android)
  ksp(libs.hilt.compiler)
  implementation(libs.androidx.hilt.lifecycle.viewmodel.compose)

  // Persistence (Room)
  implementation(libs.room.runtime)
  implementation(libs.room.ktx)
  ksp(libs.room.compiler)

  // Preferences (DataStore)
  implementation(libs.androidx.datastore.preferences)

  // Networking (Retrofit + OkHttp + kotlinx.serialization)
  implementation(libs.kotlinx.serialization.json)
  implementation(libs.retrofit)
  implementation(libs.okhttp.logging.interceptor)
}
