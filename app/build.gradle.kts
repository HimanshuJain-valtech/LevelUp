plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.kotlin.serialization)
    alias(libs.plugins.ksp)
}

val buildNumber = System.getenv("VERSION_CODE")?.toIntOrNull() ?: 1
val keystorePath = System.getenv("KEYSTORE_FILE")?.takeIf { it.isNotBlank() }

android {
    namespace = "com.levelup2027"
    compileSdk {
        version = release(37) { minorApiLevel = 1 }
    }

    defaultConfig {
        applicationId = "com.levelup2027"
        minSdk = 34
        targetSdk = 37
        versionCode = buildNumber
        versionName = "0.1.$buildNumber"
    }

    // Signing comes only from the environment. Without it the release APK is unsigned.
    val releaseSigning = keystorePath?.let { path ->
        signingConfigs.create("release") {
            storeFile = file(path)
            storePassword = System.getenv("KEYSTORE_PASSWORD")
            keyAlias = System.getenv("KEY_ALIAS")
            keyPassword = System.getenv("KEY_PASSWORD")
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = false
            signingConfig = releaseSigning
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    // The AI SDKs' libraries each ship these files.
    packaging {
        resources {
            excludes += setOf(
                "META-INF/{AL2.0,LGPL2.1}",
                "META-INF/DEPENDENCIES",
                "META-INF/INDEX.LIST",
                "META-INF/LICENSE*",
                "META-INF/NOTICE*",
                "META-INF/*-LICENSE",
                "META-INF/*-NOTICE",
                "META-INF/versions/9/OSGI-INF/MANIFEST.MF",
            )
        }
    }

    buildFeatures {
        compose = true
        buildConfig = true
    }
}

ksp {
    arg("room.schemaLocation", "$projectDir/schemas")
}

// The auto-migration reads the version 1 schema. Declaring it keeps the build cache honest.
tasks.matching { it.name.startsWith("ksp") }.configureEach {
    inputs.files(fileTree("$projectDir/schemas") { include("**/1.json") })
        .withPropertyName("roomPreviousSchema")
        .withPathSensitivity(PathSensitivity.RELATIVE)
}

// Both variants write the same Room schema file, so they must not run at the same time.
tasks.matching { it.name == "kspReleaseKotlin" }.configureEach {
    mustRunAfter("kspDebugKotlin")
}

dependencies {
    implementation(platform(libs.compose.bom))
    implementation(libs.compose.ui)
    implementation(libs.compose.material3)
    implementation(libs.activity.compose)
    implementation(libs.navigation.compose)
    implementation(libs.lifecycle.runtime.compose)
    implementation(libs.lifecycle.viewmodel.compose)
    implementation(libs.room.runtime)
    implementation(libs.room.ktx)
    ksp(libs.room.compiler)
    implementation(libs.datastore.preferences)
    implementation(libs.work.runtime)
    implementation(libs.health.connect)
    implementation(libs.serialization.json)
    implementation(libs.coroutines.android)
    implementation(libs.anthropic.java)
    implementation(libs.openai.java)

    testImplementation(libs.junit)
}
