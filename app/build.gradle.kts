import java.util.Properties

plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}

fun properties(name: String) = Properties().apply {
    val file = rootProject.file(name)
    if (file.exists()) file.inputStream().use { load(it) }
}

// version.properties, or -PversionName from the release action. 1.2.8 becomes versionCode 10208.
val appVersion = ((findProperty("versionName") as String?)?.takeIf { it.isNotBlank() }
    ?: properties("version.properties").getProperty("versionName") ?: "1.0.0").trim()
val appVersionCode = appVersion.split(".").map { part -> part.filter(Char::isDigit).toIntOrNull() ?: 0 }
    .let { it.getOrElse(0) { 0 } * 10000 + it.getOrElse(1) { 0 } * 100 + it.getOrElse(2) { 0 } }
    .coerceAtLeast(1)

// Signing: keystore.properties on this computer, environment variables on GitHub.
val keys = properties("keystore.properties")
fun key(property: String, variable: String): String? =
    keys.getProperty(property) ?: System.getenv(variable)?.takeIf { it.isNotBlank() }
val keystore = key("storeFile", "KEYSTORE_FILE")

android {
    namespace = "com.dskmusic.navtap"
    compileSdk = 36
    defaultConfig {
        applicationId = "com.dskmusic.navtap"
        minSdk = 30
        targetSdk = 36
        versionCode = appVersionCode
        versionName = appVersion
    }
    signingConfigs {
        if (keystore != null) create("dsk") {
            storeFile = rootProject.file(keystore)
            storePassword = key("storePassword", "KEYSTORE_PASSWORD")
            keyAlias = key("keyAlias", "KEY_ALIAS")
            keyPassword = key("keyPassword", "KEY_PASSWORD")
        }
    }
    // Same key for debug and release: switching keys would force an uninstall and lose permissions.
    buildTypes {
        val signing = signingConfigs.findByName("dsk") ?: signingConfigs.getByName("debug")
        debug { signingConfig = signing }
        release { signingConfig = signing }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions { jvmTarget = "17" }
}

dependencies {
    testImplementation("junit:junit:4.13.2")
}
