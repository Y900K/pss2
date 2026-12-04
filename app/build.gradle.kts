import java.util.Properties

plugins {
  alias(libs.plugins.android.application)
  alias(libs.plugins.kotlin.compose)
}

android {
  namespace = "com.aistudio.hrhandbook"
  compileSdk { version = release(36) { minorApiLevel = 1 } }

  defaultConfig {
    applicationId = "com.aistudio.hrhandbook.reader"
    minSdk = 26
    targetSdk = 36
    val ciBuildNumber = (project.findProperty("appVersionCode") as String?)?.toIntOrNull()
      ?: System.getenv("GITHUB_RUN_NUMBER")?.toIntOrNull()
      ?: 1
    versionCode = ciBuildNumber
    versionName = if (ciBuildNumber > 1) "1.0.$ciBuildNumber" else "1.0"

    testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"

    val envFile = rootProject.file(".env").takeIf { it.exists() } ?: rootProject.file(".env.example")
    val envProps = Properties().apply {
      if (envFile.exists()) envFile.inputStream().use { load(it) }
    }
    fun envSecret(key: String): String {
      val raw = (envProps.getProperty(key) ?: System.getenv(key) ?: "").trim()
        .removeSurrounding("\"")
        .replace("\\", "\\\\")
        .replace("\"", "\\\"")
      return "\"$raw\""
    }
    buildConfigField("String", "PRIMARY_AI_API_KEY", envSecret("PRIMARY_AI_API_KEY"))
    buildConfigField("String", "SECONDARY_AI_API_KEY", envSecret("SECONDARY_AI_API_KEY"))
  }

  signingConfigs {
    create("debugConfig") {
      storeFile = file("${rootDir}/debug.keystore")
      storePassword = "android"
      keyAlias = "androiddebugkey"
      keyPassword = "android"
    }
  }

  buildTypes {
    release {
      isCrunchPngs = false
      isMinifyEnabled = false
      proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
    }
    debug {
      signingConfig = signingConfigs.getByName("debugConfig")
    }
  }

  compileOptions {
    sourceCompatibility = JavaVersion.VERSION_17
    targetCompatibility = JavaVersion.VERSION_17
  }

  buildFeatures {
    compose = true
    buildConfig = true
  }

  testOptions {
    unitTests {
      isIncludeAndroidResources = true
    }
  }

  lint {
    abortOnError = false
    checkReleaseBuilds = false
  }
}

dependencies {
  implementation(platform(libs.androidx.compose.bom))
  implementation(libs.androidx.activity.compose)
  implementation(libs.androidx.compose.material.icons.core)
  implementation(libs.androidx.compose.material.icons.extended)
  implementation(libs.androidx.compose.material3)
  implementation(libs.androidx.compose.ui)
  implementation(libs.androidx.compose.ui.graphics)
  implementation(libs.androidx.compose.ui.tooling.preview)
  implementation(libs.androidx.core.ktx)
  implementation(libs.androidx.datastore.preferences)
  implementation(libs.androidx.lifecycle.runtime.compose)
  implementation(libs.androidx.lifecycle.runtime.ktx)
  implementation(libs.androidx.lifecycle.viewmodel.compose)
  implementation(libs.androidx.work.runtime.ktx)
  implementation(libs.kotlinx.coroutines.android)
  implementation(libs.kotlinx.coroutines.core)
  implementation(libs.okhttp)

  testImplementation(libs.androidx.compose.ui.test.junit4)
  testImplementation(libs.androidx.core)
  testImplementation(libs.androidx.junit)
  testImplementation(libs.junit)
  testImplementation(libs.kotlinx.coroutines.test)
  testImplementation(libs.robolectric)

  androidTestImplementation(platform(libs.androidx.compose.bom))
  androidTestImplementation(libs.androidx.compose.ui.test.junit4)
  androidTestImplementation(libs.androidx.espresso.core)
  androidTestImplementation(libs.androidx.junit)
  androidTestImplementation(libs.androidx.runner)

  debugImplementation(libs.androidx.compose.ui.test.manifest)
  debugImplementation(libs.androidx.compose.ui.tooling)
}
