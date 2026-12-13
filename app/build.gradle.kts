plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.kotlin.kapt)
}

android {
    namespace = "com.qiongge.callassistant"
    compileSdk = 36

    defaultConfig {
        applicationId = "com.qiongge.callassistant.dev"
        minSdk = 28
        targetSdk = 36
        versionCode = 4
        versionName = "0.3.0"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    splits {
        abi {
            isEnable = true
            reset()
            include("arm64-v8a")
            isUniversalApk = false
        }
    }

    packaging {
        resources {
            excludes += setOf(
                "data/dictionary/organization/**",
                "data/dictionary/place/**",
                "data/dictionary/pinyin/**",
                "data/dictionary/synonym/**",
                "data/dictionary/tc/**",
            )
        }
    }

    buildTypes {
        release {
            signingConfig = signingConfigs.getByName("debug")
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro",
            )
        }
    }

    buildFeatures {
        compose = true
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    testOptions {
        unitTests.isReturnDefaultValues = true
    }
}

kotlin {
    compilerOptions {
        jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_17)
    }
}

kapt {
    correctErrorTypes = true
    arguments {
        arg("room.schemaLocation", "$projectDir/schemas")
    }
}

dependencies {
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.compose.animation)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.lifecycle.viewmodel.compose)

    implementation(libs.androidx.room.runtime)
    implementation(libs.androidx.room.ktx)
    kapt(libs.androidx.room.compiler)
    implementation(libs.androidx.datastore.preferences)
    implementation(libs.androidx.core)
    implementation(libs.onnxruntime.android)
    implementation(libs.opencv.android)
    implementation(libs.hanlp)

    testImplementation(libs.junit)
    debugImplementation(libs.androidx.compose.ui.tooling)
}

// The APK intentionally carries no ONNX weights. Ship this archive separately.
tasks.register<Zip>("ocrModelPack") {
    from(rootProject.file("ocr-pack"))
    from("src/main/assets/licenses/LICENSE-PaddleOCR-Apache-2.0.txt")
    archiveFileName.set("libreCRM-ocr-v1.zip")
    destinationDirectory.set(layout.buildDirectory.dir("outputs/ocr"))
    isPreserveFileTimestamps = false
    isReproducibleFileOrder = true
}

tasks.withType<Test>().configureEach {
    val pack = tasks.named<Zip>("ocrModelPack").flatMap { it.archiveFile }
    inputs.file(pack)
    systemProperty("librecrm.ocrPack", pack.get().asFile.absolutePath)
}
