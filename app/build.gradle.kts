plugins {
    id("com.android.application")
}

android {
    namespace = "br.com.pitinga.widgetweather"
    compileSdk = 36

    defaultConfig {
        applicationId = "br.com.pitinga.widgetweather"
        minSdk = 26
        targetSdk = 36
        versionCode = 34
        versionName = "1.0.1"
    }

    fun firstNonBlank(vararg values: String?): String? =
        values.firstOrNull { !it.isNullOrBlank() }

    val ksPath = System.getenv("KEYSTORE_PATH")
    val ksPass = System.getenv("KEYSTORE_PASSWORD")
    val ksAlias = System.getenv("KEY_ALIAS")
    val keyPass = System.getenv("KEY_PASSWORD")
    val hasCustomKeystore = !ksPath.isNullOrBlank() &&
        !ksPass.isNullOrBlank() &&
        !ksAlias.isNullOrBlank() &&
        !keyPass.isNullOrBlank() &&
        file(ksPath).exists()

    val relKsPath = firstNonBlank(System.getenv("RELEASE_KEYSTORE_PATH"), ksPath)
    val relKsPass = firstNonBlank(System.getenv("RELEASE_KEYSTORE_PASSWORD"), ksPass)
    val relKsAlias = firstNonBlank(System.getenv("RELEASE_KEY_ALIAS"), ksAlias)
    val relKeyPass = firstNonBlank(System.getenv("RELEASE_KEY_PASSWORD"), keyPass)
    val hasReleaseKeystore = !relKsPath.isNullOrBlank() &&
        !relKsPass.isNullOrBlank() &&
        !relKsAlias.isNullOrBlank() &&
        !relKeyPass.isNullOrBlank() &&
        file(relKsPath).exists()

    signingConfigs {
        if (hasCustomKeystore) {
            create("stableDebug") {
                storeFile = file(ksPath!!)
                storePassword = ksPass
                keyAlias = ksAlias
                keyPassword = keyPass
            }
        }
        if (hasReleaseKeystore) {
            create("release") {
                storeFile = file(relKsPath!!)
                storePassword = relKsPass
                keyAlias = relKsAlias
                keyPassword = relKeyPass
            }
        }
    }

    buildTypes {
        debug {
            if (hasCustomKeystore) {
                signingConfig = signingConfigs.getByName("stableDebug")
            }
        }
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            isDebuggable = false
            if (hasReleaseKeystore) {
                signingConfig = signingConfigs.getByName("release")
            }
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    testOptions {
        unitTests.isReturnDefaultValues = true
    }
}

dependencies {
    implementation("androidx.core:core-ktx:1.13.1")
    implementation("androidx.appcompat:appcompat:1.7.0")
    implementation("androidx.recyclerview:recyclerview:1.3.2")
    implementation("androidx.work:work-runtime-ktx:2.9.1")
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.8.1")

    testImplementation("junit:junit:4.13.2")
    testImplementation("org.json:json:20240303")
}
