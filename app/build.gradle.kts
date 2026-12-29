plugins {
 id("com.android.application")
 id("org.jetbrains.kotlin.android")
 id("org.jetbrains.kotlin.plugin.compose")
}
android {
 namespace = "id.kotakita.app2"
 compileSdk = 35
 defaultConfig { applicationId = "id.kotakita.app2"; minSdk = 26; targetSdk = 35; versionCode = 14; versionName = "1.0.13" }
 buildFeatures { compose = true }
 // Kunci rilis asli diberikan lewat environment (GitHub Secrets), tidak disimpan di repo.
 val keystorePath = System.getenv("KOTA_KEYSTORE_PATH")
 if (!keystorePath.isNullOrBlank()) signingConfigs.create("kota") {
  storeFile = file(keystorePath)
  storePassword = System.getenv("KOTA_KEYSTORE_PASSWORD")
  keyAlias = System.getenv("KOTA_KEY_ALIAS")
  keyPassword = System.getenv("KOTA_KEY_PASSWORD")
 }
 buildTypes {
  release {
   signingConfig = signingConfigs.findByName("kota") ?: signingConfigs.getByName("debug")
   isMinifyEnabled = true
   isShrinkResources = true
   proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
  }
 }
 compileOptions { sourceCompatibility = JavaVersion.VERSION_17; targetCompatibility = JavaVersion.VERSION_17 }
 kotlinOptions { jvmTarget = "17" }
}
dependencies {
 implementation(platform("androidx.compose:compose-bom:2024.12.01"))
 implementation("androidx.activity:activity-compose:1.10.0")
 implementation("androidx.compose.material3:material3")
 implementation("androidx.compose.ui:ui")
 implementation("androidx.compose.material:material-icons-extended")
}
