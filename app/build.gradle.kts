import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.kotlin.serialization)
    alias(libs.plugins.ksp)
    alias(libs.plugins.google.services)
}

// Dev SIP credentials live outside git. Copy local.defaults.properties.example
// to local.defaults.properties and fill it in.
val devProps = Properties().apply {
    val file = rootProject.file("local.defaults.properties")
    if (file.exists()) file.inputStream().use { load(it) }
}
fun dev(key: String, fallback: String = "") = (devProps.getProperty(key) ?: fallback)

// Release signing credentials live outside git, in local.properties (already
// gitignored for sdk.dir). The keystore file itself matches *.jks in .gitignore.
val localProps = Properties().apply {
    val file = rootProject.file("local.properties")
    if (file.exists()) file.inputStream().use { load(it) }
}
fun local(key: String) = localProps.getProperty(key)
val hasReleaseSigning = local("RELEASE_STORE_FILE") != null

android {
    namespace = "com.appibrium.ipcallbd"
    compileSdk = 34

    defaultConfig {
        applicationId = "com.appibrium.ipcallbd"
        minSdk = 24
        targetSdk = 34
        versionCode = 1
        versionName = "1.0.0"
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"

        buildConfigField("String", "SIP_DOMAIN", "\"" + dev("sip.domain", "talk.ipcall.bd") + "\"")
        buildConfigField("String", "SIP_WS_URL", "\"" + dev("sip.wsUrl", "wss://talk.ipcall.bd/ws") + "\"")
        buildConfigField("int", "SIP_UDP_PORT", dev("sip.udpPort", "5060"))
        buildConfigField("String", "DEV_USER", "\"" + dev("dev.user") + "\"")
        buildConfigField("String", "DEV_PASS", "\"" + dev("dev.pass") + "\"")
        buildConfigField("String", "DEV_TRANSPORT", "\"" + dev("dev.transport", "wss") + "\"")

        // IPCall BD login API — see docs/IPCall_BD_Login_API_Documentation.pdf.
        // The token is committed here (not read from the gitignored
        // local.defaults.properties) so the login API works on any checkout
        // without needing that file set up first — local.defaults.properties
        // can still override it locally if the token ever needs to rotate.
        buildConfigField("String", "API_BASE_URL", "\"" + dev("api.baseUrl", "https://ipcall.bd/") + "\"")
        buildConfigField(
            "String", "API_LOGIN_TOKEN",
            "\"" + dev(
                "api.loginToken",
                "ZPSbeTWqYR_Pz8OssBq8srUecOnVWqUkEDCDRRui18psGAKKksqZ-bFWbw43e7KRkkvHZ1H1-WIKOauFp36U45jjnnTItX05LEV2"
            ) + "\""
        )
    }

    signingConfigs {
        if (hasReleaseSigning) {
            create("release") {
                storeFile = rootProject.file(local("RELEASE_STORE_FILE")!!)
                storePassword = local("RELEASE_STORE_PASSWORD")
                keyAlias = local("RELEASE_KEY_ALIAS")
                keyPassword = local("RELEASE_KEY_PASSWORD")
            }
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = true
            if (hasReleaseSigning) signingConfig = signingConfigs.getByName("release")
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
            // liblinphone ships native libraries for every ABI, which is the bulk
            // of the ~152 MB universal APK. Real handsets are arm; dropping x86
            // roughly quarters the release download. Debug keeps every ABI so
            // x86_64 emulators still work.
            //
            // Prefer `./gradlew :app:bundleRelease` for Play — the bundle splits
            // per-ABI on its own and makes this filter redundant.
            ndk { abiFilters += listOf("arm64-v8a", "armeabi-v7a") }
        }
        // No applicationIdSuffix on debug: google-services.json carries a single
        // client, com.appibrium.ipcallbd, so a suffixed debug build fails the
        // google-services plugin's package check and ships without FCM — which is
        // exactly the configuration that needs testing. Add a second client in the
        // Firebase console if side-by-side installs are wanted back.
        debug { isMinifyEnabled = false }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions { jvmTarget = "17" }
    buildFeatures { compose = true; buildConfig = true }
    packaging { resources.excludes += "/META-INF/{AL2.0,LGPL2.1}" }
}

ksp { arg("room.schemaLocation", "$projectDir/schemas") }

dependencies {
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.lifecycle.service)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.navigation.compose)
    implementation(platform(libs.compose.bom))
    implementation(libs.compose.ui)
    implementation(libs.compose.ui.graphics)
    implementation(libs.compose.ui.tooling.preview)
    implementation(libs.compose.material3)
    implementation(libs.compose.material.icons)
    debugImplementation(libs.compose.ui.tooling)

    implementation(libs.room.runtime)
    implementation(libs.room.ktx)
    ksp(libs.room.compiler)

    implementation(libs.datastore.preferences)
    implementation(libs.security.crypto)
    implementation(libs.coroutines.android)
    implementation(libs.accompanist.permissions)

    // SIP / media: liblinphone covers UDP, TLS and WSS (WebRTC-compatible) + SRTP
    implementation(libs.linphone.sdk)

    implementation(platform(libs.firebase.bom))
    implementation(libs.firebase.messaging)

    // Login API (docs/IPCall_BD_Login_API_Documentation.pdf).
    implementation(libs.retrofit)
    implementation(libs.retrofit.converter.kotlinx.serialization)
    implementation(libs.okhttp)
    implementation(libs.kotlinx.serialization.json)

    testImplementation(libs.junit)
    testImplementation(libs.kotlinx.serialization.json)
    testImplementation(libs.okhttp.mockwebserver)
    testImplementation(libs.coroutines.test)
    androidTestImplementation(libs.junit)
    androidTestImplementation(libs.androidx.test.junit)
    androidTestImplementation(libs.androidx.test.runner)
}
