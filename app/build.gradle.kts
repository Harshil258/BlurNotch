plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.kotlin.serialization)
    id("com.google.gms.google-services")
    id("com.google.firebase.crashlytics")
    alias(libs.plugins.roborazzi)
}

// HotSwan's debug interpreter rewrites method bodies that JVM unit tests then run (it broke
// ActivityGlanceCollapseTest). Skip it only when the requested tasks are unit tests; every other build is unchanged.
// ponytail: task-name sniff; switch to a HotSwan opt-out flag if the plugin ever ships one.
val unitTestsOnly = gradle.startParameter.taskNames.let { names ->
    // Also catches Gradle's abbreviated names, e.g. ":app:tDUT" for testDebugUnitTest.
    names.any { name ->
        val task = name.substringAfterLast(':')
        task.contains("UnitTest", ignoreCase = true) || Regex("^t[A-Z]?.*UT$").matches(task)
    } &&
        names.none { Regex("(?i)(assemble|install|bundle|hotReload)").containsMatchIn(it) }
}
if (!unitTestsOnly) apply(plugin = "com.github.skydoves.compose.hotswan.compiler")

// Debug uses Google's sample AdMob app id; release uses ours unless -PadmobAppId overrides it (D-63).
val testAdmobAppId = "ca-app-pub-3940256099942544~3347511713"
val releaseAdmobAppId = (findProperty("admobAppId") as String?)?.takeIf { it.isNotBlank() } ?: "ca-app-pub-4518596944765612~8681950426"
val admobTestDeviceIds = (findProperty("admobTestDeviceIds") as String?).orEmpty()

android {
    namespace = "com.blur.notch.notificationbar"
    compileSdk = 36

    defaultConfig {
        applicationId = "com.blur.notch.notificationbar"
        minSdk = 24
        targetSdk = 36
        versionCode = 10
        versionName = "1.8"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
        multiDexKeepProguard = file("multidex-config.pro")
        buildConfigField("String", "ADMOB_TEST_DEVICE_IDS", "\"$admobTestDeviceIds\"")
    }

    testOptions {
        unitTests.isReturnDefaultValues = true
        unitTests.isIncludeAndroidResources = true
    }

    val releaseStoreFile = providers.environmentVariable("ANDROID_KEYSTORE_PATH").orNull
    val releaseStorePassword = providers.environmentVariable("ANDROID_KEYSTORE_PASSWORD").orNull
    val releaseKeyAlias = providers.environmentVariable("ANDROID_KEY_ALIAS").orNull
    val releaseKeyPassword = providers.environmentVariable("ANDROID_KEY_PASSWORD").orNull

    val releaseSigning = if (releaseStoreFile != null && releaseStorePassword != null &&
        releaseKeyAlias != null && releaseKeyPassword != null
    ) {
        signingConfigs.create("release") {
            storeFile = file(releaseStoreFile)
            storePassword = releaseStorePassword
            keyAlias = releaseKeyAlias
            keyPassword = releaseKeyPassword
        }
    } else {
        null
    }

    buildTypes {
        debug {
            manifestPlaceholders["admobAppId"] = testAdmobAppId
            buildConfigField("String", "ADMOB_APP_ID", "\"$testAdmobAppId\"")
            buildConfigField("boolean", "ADS_IN_BUILD", project.hasProperty("ads").toString())
        }
        release {
            manifestPlaceholders["admobAppId"] = releaseAdmobAppId
            buildConfigField("String", "ADMOB_APP_ID", "\"$releaseAdmobAppId\"")
            buildConfigField("boolean", "ADS_IN_BUILD", "true")
            isMinifyEnabled = true
            isShrinkResources = true
            signingConfig = releaseSigning
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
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
}

dependencies {
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.compose.material3)
    implementation(libs.haze)
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation("com.airbnb.android:lottie-compose:6.6.0")
    implementation(libs.androidx.core.ktx)
    implementation("androidx.media:media:1.7.0")
    implementation(libs.androidx.browser)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.lifecycle.viewmodel.navigation3)
    implementation(libs.androidx.navigation3.runtime)
    implementation(libs.androidx.navigation3.ui)
    implementation(libs.kotlinx.serialization.json)
    implementation(libs.androidx.datastore.preferences)
    implementation(libs.google.play.billing)
    implementation(libs.google.mobile.ads)
    implementation(libs.google.ump)
    implementation(libs.google.play.review)
    implementation(platform("com.google.firebase:firebase-bom:33.7.0"))
    implementation("com.google.firebase:firebase-config")
    implementation("com.google.firebase:firebase-messaging")
    implementation("com.google.firebase:firebase-analytics")
    implementation("com.google.firebase:firebase-crashlytics")
    testImplementation(libs.junit)
    testImplementation("org.jetbrains.kotlinx:kotlinx-coroutines-test:1.8.1")
    testImplementation(platform(libs.androidx.compose.bom))
    testImplementation(libs.androidx.compose.ui.test.junit4)
    testImplementation(libs.robolectric)
    testImplementation(libs.roborazzi)
    testImplementation(libs.roborazzi.compose)
    androidTestImplementation(platform(libs.androidx.compose.bom))
    androidTestImplementation(libs.androidx.compose.ui.test.junit4)
    androidTestImplementation(libs.androidx.espresso.core)
    androidTestImplementation(libs.androidx.junit)
    debugImplementation(libs.androidx.compose.ui.test.manifest)
    debugImplementation(libs.androidx.compose.ui.tooling)
}
