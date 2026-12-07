plugins { id("com.android.application"); id("org.jetbrains.kotlin.android") }
android {
    namespace = "com.arman.ocrscanner"
    compileSdk = 34
    defaultConfig { applicationId = "com.arman.ocrscanner"; minSdk = 24; targetSdk = 34; versionCode = 1; versionName = "1.0" }
    compileOptions { sourceCompatibility = JavaVersion.VERSION_17; targetCompatibility = JavaVersion.VERSION_17 }
    kotlinOptions { jvmTarget = "17" }
    androidResources { noCompress += listOf("gz", "wasm", "js") }
}
dependencies { implementation("androidx.webkit:webkit:1.11.0") }
