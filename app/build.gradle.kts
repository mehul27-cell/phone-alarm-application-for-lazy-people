import java.net.URI
plugins { id("com.android.application"); id("org.jetbrains.kotlin.android") }

android {
    namespace = "com.example.taskalarm"
    compileSdk = 34
    defaultConfig {
        applicationId = "com.example.taskalarm"
        minSdk = 24
        targetSdk = 34
        versionCode = 1
        versionName = "1.0"
    }
    compileOptions { sourceCompatibility = JavaVersion.VERSION_17; targetCompatibility = JavaVersion.VERSION_17 }
    kotlinOptions { jvmTarget = "17" }
}

dependencies {
    implementation("androidx.activity:activity-ktx:1.9.2")
    implementation("androidx.core:core-ktx:1.13.1")
    implementation("com.google.mediapipe:tasks-vision:0.10.14")
}

// Downloads the object-recognition model on first build
val model = file("src/main/assets/efficientnet_lite0.tflite")
if (!model.exists()) {
    model.parentFile.mkdirs()
    val url = "https://storage.googleapis.com/mediapipe-models/image_classifier/efficientnet_lite0/float32/1/efficientnet_lite0.tflite"
    java.net.URI(url).toURL().openStream().use { i -> model.outputStream().use { i.copyTo(it) } }
}
