plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.google.devtools.ksp)
    id("com.google.dagger.hilt.android")
}

android {
    namespace = "com.p4mindset.tutorials"
    compileSdk = 34

    defaultConfig {
        applicationId = "com.p4mindset.tutorials"
        minSdk = 24
        targetSdk = 34
        versionCode = 1
        versionName = "1.0"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
        vectorDrawables {
            useSupportLibrary = true
        }

        // Room schema export configuration for migration tracking
        ksp {
            arg("room.schemaLocation", "$projectDir/schemas")
        }

        // Default API base URL (can be overridden in build types)
        buildConfigField("String", "API_BASE_URL", "\"http://ec2-3-24-66-195.ap-southeast-2.compute.amazonaws.com/\"")
    }

    // Room migration tests read the exported schemas
    sourceSets.getByName("androidTest").assets.srcDir("$projectDir/schemas")

    buildTypes {
        release {
            // Enable code shrinking, obfuscation, and optimization for release builds
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )

            // Production API URL
            buildConfigField("String", "API_BASE_URL", "\"http://ec2-3-24-66-195.ap-southeast-2.compute.amazonaws.com/\"")
        }

        debug {
            // Development API URL - use emulator localhost or your local IP
            // For Android Emulator: "http://10.0.2.2:8000/"
            // For Physical Device: "http://192.168.x.x:8000/" (your computer's IP)
            buildConfigField("String", "API_BASE_URL", "\"http://ec2-3-24-66-195.ap-southeast-2.compute.amazonaws.com/\"")
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
    kotlinOptions {
        jvmTarget = "11"
    }
    buildFeatures {
        buildConfig = true  // Enable BuildConfig generation
    }

    lint {
        abortOnError = false  // Don't fail build on lint errors
        checkReleaseBuilds = true
        // Disable checks for IDs we create programmatically with fallback
        disable += "MissingInflatedId"
        // We use default locale intentionally for consistency
        disable += "DefaultLocale"
    }
    packaging {
        resources {
            excludes += "/META-INF/{AL2.0,LGPL2.1}"
        }
    }
}

dependencies {
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.appcompat)
    implementation(libs.material)

    // Room
    implementation(libs.androidx.room.runtime)
    implementation(libs.androidx.room.ktx)
    ksp(libs.androidx.room.compiler)
    
    // Lifecycle
    implementation(libs.androidx.lifecycle.viewmodel.ktx)
    implementation(libs.androidx.lifecycle.livedata.ktx)

    // PDF Generation
    implementation("com.itextpdf:itext7-core:7.2.5")

    // Retrofit for API calls
    implementation("com.squareup.retrofit2:retrofit:2.9.0")
    implementation("com.squareup.retrofit2:converter-gson:2.9.0")
    implementation("com.squareup.okhttp3:logging-interceptor:4.11.0")

    // Gson for JSON parsing
    implementation("com.google.code.gson:gson:2.10.1")

    // WorkManager for background sync
    implementation("androidx.work:work-runtime-ktx:2.9.0")

    // SwipeRefreshLayout for pull-to-refresh
    implementation("androidx.swiperefreshlayout:swiperefreshlayout:1.1.0")

    // Security - Encrypted SharedPreferences
    implementation("androidx.security:security-crypto:1.1.0-alpha06")

    // Hilt Dependency Injection
    implementation("com.google.dagger:hilt-android:2.48")
    ksp("com.google.dagger:hilt-compiler:2.48")

    // Hilt ViewModel integration
    implementation("androidx.hilt:hilt-navigation-fragment:1.1.0")

    testImplementation(libs.junit)
    androidTestImplementation(libs.androidx.junit)
    androidTestImplementation(libs.androidx.room.testing)
    androidTestImplementation(libs.androidx.espresso.core)
}
