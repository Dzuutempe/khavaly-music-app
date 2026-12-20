plugins {
  id("com.android.application")
}
android {
  namespace = "id.khavayz"
  compileSdk = 35
  defaultConfig { applicationId = "id.khavayz"; minSdk = 26; targetSdk = 35; versionCode = 6; versionName = "0.6" }
  compileOptions { sourceCompatibility = JavaVersion.VERSION_17; targetCompatibility = JavaVersion.VERSION_17; isCoreLibraryDesugaringEnabled = true }
}
dependencies {
  coreLibraryDesugaring("com.android.tools:desugar_jdk_libs_nio:2.1.4")
  implementation("androidx.core:core:1.15.0")
  implementation("androidx.activity:activity:1.9.3")
  implementation("androidx.media3:media3-exoplayer:1.5.1")
  implementation("androidx.media3:media3-session:1.5.1")
  implementation("androidx.media3:media3-datasource:1.5.1")
  implementation("androidx.media3:media3-database:1.5.1")
  implementation("androidx.palette:palette:1.0.0")
  implementation("com.github.bumptech.glide:glide:4.16.0")
  implementation("com.squareup.okhttp3:okhttp:4.12.0")
  implementation("com.github.teamnewpipe:NewPipeExtractor:v0.26.5")
}
