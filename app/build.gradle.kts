import com.google.gms.googleservices.GoogleServicesPlugin.MissingGoogleServicesStrategy
import java.util.Properties

fun resolveEnvSecret(
  root: File,
  key: String,
  gradleProp: String?,
  envVar: String?,
  placeholders: Set<String> = emptySet(),
  defaultValue: String = ""
): String {
  fun readKeyFromFile(file: File): String? {
    if (!file.exists()) return null
    val props = Properties()
    file.inputStream().use { props.load(it) }
    return props.getProperty(key)?.trim()?.trim('"', '\'')?.takeIf { it.isNotBlank() }
  }
  val candidates = listOfNotNull(
    readKeyFromFile(File(root, ".env")),
    gradleProp?.trim()?.trim('"', '\'')?.takeIf { it.isNotBlank() },
    envVar?.trim()?.trim('"', '\'')?.takeIf { it.isNotBlank() },
    readKeyFromFile(File(root, ".env.example"))
  )
  return candidates.firstOrNull { it !in placeholders }
    ?: candidates.firstOrNull()
    ?: defaultValue
}

val resolvedMapsApiKey = resolveEnvSecret(
  root = rootDir,
  key = "MAPS_API_KEY",
  gradleProp = providers.gradleProperty("MAPS_API_KEY").orNull,
  envVar = providers.environmentVariable("MAPS_API_KEY").orNull,
  placeholders = setOf("MY_MAPS_API_KEY", "MAPS_API_KEY_DEFAULT_VALUE", "YOUR_API_KEY"),
  defaultValue = "MY_MAPS_API_KEY"
)

val resolvedAppCheckDebugToken = resolveEnvSecret(
  root = rootDir,
  key = "FIREBASE_APPCHECK_DEBUG_TOKEN",
  gradleProp = providers.gradleProperty("FIREBASE_APPCHECK_DEBUG_TOKEN").orNull,
  envVar = providers.environmentVariable("FIREBASE_APPCHECK_DEBUG_TOKEN").orNull,
  placeholders = setOf("YOUR_APPCHECK_DEBUG_TOKEN", "MY_APPCHECK_DEBUG_TOKEN"),
  defaultValue = ""
)

val resolvedRecaptchaSiteKey = resolveEnvSecret(
  root = rootDir,
  key = "RECAPTCHA_SITE_KEY",
  gradleProp = providers.gradleProperty("RECAPTCHA_SITE_KEY").orNull,
  envVar = providers.environmentVariable("RECAPTCHA_SITE_KEY").orNull,
  placeholders = setOf("YOUR_RECAPTCHA_SITE_KEY", "MY_RECAPTCHA_SITE_KEY"),
  defaultValue = ""
)

val resolvedTurnServerUrls = resolveEnvSecret(
  root = rootDir,
  key = "TURN_SERVER_URLS",
  gradleProp = providers.gradleProperty("TURN_SERVER_URLS").orNull,
  envVar = providers.environmentVariable("TURN_SERVER_URLS").orNull,
  placeholders = setOf("YOUR_TURN_SERVER_URLS", "MY_TURN_SERVER_URLS"),
  defaultValue = ""
)

val resolvedTurnUsername = resolveEnvSecret(
  root = rootDir,
  key = "TURN_USERNAME",
  gradleProp = providers.gradleProperty("TURN_USERNAME").orNull,
  envVar = providers.environmentVariable("TURN_USERNAME").orNull,
  placeholders = setOf("YOUR_TURN_USERNAME", "MY_TURN_USERNAME"),
  defaultValue = ""
)

val resolvedTurnCredential = resolveEnvSecret(
  root = rootDir,
  key = "TURN_CREDENTIAL",
  gradleProp = providers.gradleProperty("TURN_CREDENTIAL").orNull,
  envVar = providers.environmentVariable("TURN_CREDENTIAL").orNull,
  placeholders = setOf("YOUR_TURN_CREDENTIAL", "MY_TURN_CREDENTIAL"),
  defaultValue = ""
)

val resolvedCloudflareTurnKeyId = resolveEnvSecret(
  root = rootDir,
  key = "CLOUDFLARE_TURN_KEY_ID",
  gradleProp = providers.gradleProperty("CLOUDFLARE_TURN_KEY_ID").orNull,
  envVar = providers.environmentVariable("CLOUDFLARE_TURN_KEY_ID").orNull,
  placeholders = setOf("YOUR_CLOUDFLARE_TURN_KEY_ID", "MY_CLOUDFLARE_TURN_KEY_ID"),
  defaultValue = ""
)

val resolvedCloudflareTurnApiToken = resolveEnvSecret(
  root = rootDir,
  key = "CLOUDFLARE_TURN_API_TOKEN",
  gradleProp = providers.gradleProperty("CLOUDFLARE_TURN_API_TOKEN").orNull,
  envVar = providers.environmentVariable("CLOUDFLARE_TURN_API_TOKEN").orNull,
  placeholders = setOf("YOUR_CLOUDFLARE_TURN_API_TOKEN", "MY_CLOUDFLARE_TURN_API_TOKEN"),
  defaultValue = ""
)

val resolvedTurnCredentialsUrl = resolveEnvSecret(
  root = rootDir,
  key = "TURN_CREDENTIALS_URL",
  gradleProp = providers.gradleProperty("TURN_CREDENTIALS_URL").orNull,
  envVar = providers.environmentVariable("TURN_CREDENTIALS_URL").orNull,
  placeholders = setOf("YOUR_TURN_CREDENTIALS_URL", "MY_TURN_CREDENTIALS_URL"),
  defaultValue = ""
)

plugins {
  alias(libs.plugins.android.application)
  alias(libs.plugins.kotlin.compose)
  alias(libs.plugins.kotlin.serialization)
  alias(libs.plugins.google.devtools.ksp)
  alias(libs.plugins.secrets)
  alias(libs.plugins.google.services)
}

android {
  namespace = "com.example"
  compileSdk { version = release(36) { minorApiLevel = 1 } }

  defaultConfig {
    applicationId = "com.aistudio.vyb.krxmvp"
    minSdk = 24
    targetSdk = 36
    val resolvedVersionCode = (
      providers.environmentVariable("VYB_VERSION_CODE").orNull
        ?: providers.gradleProperty("VYB_VERSION_CODE").orNull
      )?.trim()?.toIntOrNull()?.coerceAtLeast(3) ?: 3
    val resolvedVersionName = (
      providers.environmentVariable("VYB_VERSION_NAME").orNull
        ?: providers.gradleProperty("VYB_VERSION_NAME").orNull
      )?.trim()?.takeIf { it.isNotEmpty() } ?: "1.2.46"
    versionCode = resolvedVersionCode
    versionName = resolvedVersionName

    val escapedMapsKey = resolvedMapsApiKey.replace("\\", "\\\\").replace("\"", "\\\"")
    val escapedDebugToken = resolvedAppCheckDebugToken.replace("\\", "\\\\").replace("\"", "\\\"")
    val escapedRecaptchaKey = resolvedRecaptchaSiteKey.replace("\\", "\\\\").replace("\"", "\\\"")
    val escapedTurnUrls = resolvedTurnServerUrls.replace("\\", "\\\\").replace("\"", "\\\"")
    val escapedTurnUsername = resolvedTurnUsername.replace("\\", "\\\\").replace("\"", "\\\"")
    val escapedTurnCredential = resolvedTurnCredential.replace("\\", "\\\\").replace("\"", "\\\"")
    val escapedCfTurnKeyId = resolvedCloudflareTurnKeyId.replace("\\", "\\\\").replace("\"", "\\\"")
    val escapedCfTurnApiToken = resolvedCloudflareTurnApiToken.replace("\\", "\\\\").replace("\"", "\\\"")
    val escapedTurnCredentialsUrl = resolvedTurnCredentialsUrl.replace("\\", "\\\\").replace("\"", "\\\"")
    manifestPlaceholders["MAPS_API_KEY"] = resolvedMapsApiKey
    buildConfigField("String", "MAPS_API_KEY", "\"$escapedMapsKey\"")
    buildConfigField("String", "FIREBASE_APPCHECK_DEBUG_TOKEN", "\"$escapedDebugToken\"")
    buildConfigField("String", "RECAPTCHA_SITE_KEY", "\"$escapedRecaptchaKey\"")
    buildConfigField("String", "TURN_SERVER_URLS", "\"$escapedTurnUrls\"")
    buildConfigField("String", "TURN_USERNAME", "\"$escapedTurnUsername\"")
    buildConfigField("String", "TURN_CREDENTIAL", "\"$escapedTurnCredential\"")
    buildConfigField("String", "CLOUDFLARE_TURN_KEY_ID", "\"$escapedCfTurnKeyId\"")
    buildConfigField("String", "CLOUDFLARE_TURN_API_TOKEN", "\"$escapedCfTurnApiToken\"")
    buildConfigField("String", "TURN_CREDENTIALS_URL", "\"$escapedTurnCredentialsUrl\"")
    testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
  }

  // Do not remove or modify these signingConfigs. They are necessary for building, installing,
  // and updating Android apps in AI Studio.
  signingConfigs {
    create("release") {
      val keystorePath = System.getenv("KEYSTORE_PATH") ?: "${rootDir}/my-upload-key.jks"
      storeFile = file(keystorePath)
      storePassword = System.getenv("STORE_PASSWORD")
      keyAlias = "upload"
      keyPassword = System.getenv("KEY_PASSWORD")
    }
    create("debugConfig") {
      val rootDebugKeystore = file("${rootDir}/debug.keystore")
      val userHomeDebugKeystore = file(System.getProperty("user.home") + "/.android/debug.keystore")
      storeFile = if (rootDebugKeystore.exists()) rootDebugKeystore else userHomeDebugKeystore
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
      // Do not remove or modify this signingConfig assignment. It is necessary for Android apps in
      // AI Studio.
      signingConfig = signingConfigs.getByName("release")
    }
    debug {
      // Do not remove or modify this signingConfig assignment. It is necessary for Android apps in
      // AI Studio.
      signingConfig = signingConfigs.getByName("debugConfig")
    }
  }
  compileOptions {
    sourceCompatibility = JavaVersion.VERSION_11
    targetCompatibility = JavaVersion.VERSION_11
  }
  buildFeatures {
    compose = true
    buildConfig = true
  }
  testOptions { unitTests { isIncludeAndroidResources = true } }
  dependenciesInfo {
    includeInApk = false
    includeInBundle = true
  }
}

// Configure the Secrets Gradle Plugin to use .env and .env.example files
// to match the convention used in Web projects.
secrets {
  propertiesFileName = ".env"
  defaultPropertiesFileName = ".env.example"
  ignoreList.add("FIREBASE_APPCHECK_DEBUG_TOKEN")
  ignoreList.add("RECAPTCHA_SITE_KEY")
  ignoreList.add("MAPS_API_KEY")
  ignoreList.add("TURN_SERVER_URLS")
  ignoreList.add("TURN_USERNAME")
  ignoreList.add("TURN_CREDENTIAL")
  ignoreList.add("CLOUDFLARE_TURN_KEY_ID")
  ignoreList.add("CLOUDFLARE_TURN_API_TOKEN")
  ignoreList.add("TURN_CREDENTIALS_URL")
}

googleServices { missingGoogleServicesStrategy = MissingGoogleServicesStrategy.WARN }

// Some unused dependencies are commented out below instead of being removed.
// This makes it easy to add them back in the future if needed.
dependencies {
  implementation(platform(libs.androidx.compose.bom))
  implementation(platform(libs.firebase.bom))
  // implementation(libs.accompanist.permissions)
  implementation(libs.androidx.activity.compose)
  implementation(libs.androidx.appcompat)
  // implementation(libs.androidx.camera.camera2)
  // implementation(libs.androidx.camera.core)
  // implementation(libs.androidx.camera.lifecycle)
  // implementation(libs.androidx.camera.view)
  implementation(libs.androidx.compose.material.icons.core)
  implementation(libs.androidx.compose.material.icons.extended)
  implementation(libs.androidx.compose.material3)
  implementation(libs.androidx.compose.material3.window.size)
  implementation(libs.androidx.compose.ui)
  implementation(libs.androidx.compose.ui.graphics)
  implementation(libs.androidx.compose.ui.tooling.preview)
  implementation(libs.androidx.core.ktx)
  implementation(libs.androidx.datastore.preferences)
  implementation(libs.androidx.lifecycle.runtime.compose)
  implementation(libs.androidx.lifecycle.runtime.ktx)
  implementation(libs.androidx.lifecycle.viewmodel.compose)
  implementation(libs.androidx.navigation.compose)
  // implementation(libs.androidx.room.ktx)
  // implementation(libs.androidx.room.runtime)
  implementation(libs.coil.compose)
  // implementation(libs.converter.moshi)
  implementation(libs.firebase.ai)
  implementation(libs.firebase.firestore)
  implementation(libs.firebase.auth)
  implementation(libs.firebase.messaging)
  implementation(libs.firebase.appdistribution.api)
  implementation(libs.firebase.appdistribution)
  implementation(libs.androidx.work.runtime.ktx)
  implementation(libs.androidx.credentials)
  implementation(libs.androidx.credentials.play.services)
  implementation(libs.googleid)
  implementation(libs.firebase.appcheck.recaptcha)
  implementation(libs.firebase.appcheck.playintegrity)
  implementation(libs.firebase.appcheck.debug)
  implementation(libs.kotlinx.coroutines.android)
  implementation(libs.kotlinx.coroutines.core)
  implementation(libs.kotlinx.serialization.json)
  // implementation(libs.logging.interceptor)
  // implementation(libs.moshi.kotlin)
  // implementation(libs.okhttp)
  implementation(libs.play.services.location)
  // implementation(libs.retrofit)
  implementation(libs.stream.webrtc.android)
  implementation(libs.maps.compose)
  implementation(libs.androidx.media3.exoplayer)
  implementation(libs.androidx.media3.ui)
  implementation(libs.androidx.media3.common)
  implementation(libs.androidx.media3.effect)
  implementation(libs.androidx.media3.transformer)
  testImplementation(libs.androidx.compose.ui.test.junit4)
  testImplementation(libs.androidx.core)
  testImplementation(libs.androidx.junit)
  testImplementation(libs.junit)
  testImplementation(libs.kotlinx.coroutines.test)
  testImplementation("org.robolectric:robolectric:4.14")
  androidTestImplementation(platform(libs.androidx.compose.bom))
  androidTestImplementation(libs.androidx.compose.ui.test.junit4)
  androidTestImplementation(libs.androidx.espresso.core)
  androidTestImplementation(libs.androidx.junit)
  androidTestImplementation(libs.androidx.runner)
  debugImplementation(libs.androidx.compose.ui.test.manifest)
  debugImplementation(libs.androidx.compose.ui.tooling)
  // "ksp"(libs.androidx.room.compiler)
  // "ksp"(libs.moshi.kotlin.codegen)
}
