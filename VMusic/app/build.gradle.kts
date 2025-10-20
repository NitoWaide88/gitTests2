plugins {
    id("com.android.application")
}

android {
    namespace = "com.example.vmusic"
    compileSdk = 34

    defaultConfig {
        applicationId = "com.example.vmusic"
        minSdk = 24
        targetSdk = 34

        versionCode = 1
        versionName = "1.0"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"

        // SUAS CREDENCIAIS REAIS DO ACRCLOUD - PRODUÇÃO
        buildConfigField("String", "ACR_CLOUD_HOST", "\"identify-eu-west-1.acrcloud.com\"")
        buildConfigField("String", "ACR_CLOUD_ACCESS_KEY", "\"31d940b7d80ef62fdd59eb3756c73708\"")
        buildConfigField("String", "ACR_CLOUD_ACCESS_SECRET", "\"WWrD5ngL8sl0aqLbasyINBG0fwm15q8mUgI83ol\"")

        // Configurações de ambiente
        buildConfigField("boolean", "IS_DEBUG", "true")
        buildConfigField("String", "APP_ENVIRONMENT", "\"PRODUCTION\"")
    }

    buildTypes {
        release {
            isMinifyEnabled = false
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )

            // Configurações específicas para release
            buildConfigField("boolean", "IS_DEBUG", "false")
            buildConfigField("String", "APP_ENVIRONMENT", "\"PRODUCTION\"")
        }

        debug {
            isDebuggable = true
            applicationIdSuffix = ".debug"

            // Configurações específicas para debug
            buildConfigField("boolean", "IS_DEBUG", "true")
            buildConfigField("String", "APP_ENVIRONMENT", "\"DEBUG\"")
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_1_8
        targetCompatibility = JavaVersion.VERSION_1_8
    }

    buildFeatures {
        viewBinding = true
        buildConfig = true
    }

    // Configurações de packaging para evitar conflitos
    packagingOptions {
        resources {
            excludes += listOf(
                "META-INF/DEPENDENCIES",
                "META-INF/LICENSE",
                "META-INF/LICENSE.txt",
                "META-INF/NOTICE",
                "META-INF/NOTICE.txt",
                "META-INF/INDEX.LIST",
                "**/module-info.class"
            )
        }
    }
}

dependencies {
    // Bibliotecas Padrão do AndroidX
    implementation("androidx.appcompat:appcompat:1.6.1")
    implementation("com.google.android.material:material:1.10.0")
    implementation("androidx.constraintlayout:constraintlayout:2.1.4")
    implementation("androidx.activity:activity:1.8.0")
    implementation("androidx.fragment:fragment:1.6.1")

    // Room Database
    val roomVersion = "2.6.0"
    implementation("androidx.room:room-runtime:$roomVersion")
    annotationProcessor("androidx.room:room-compiler:$roomVersion")

    // ExoPlayer para reprodução de áudio
    implementation("androidx.media3:media3-exoplayer:1.1.1")
    implementation("androidx.media3:media3-exoplayer-dash:1.1.1")
    implementation("androidx.media3:media3-session:1.1.1")
    implementation("androidx.media3:media3-ui:1.1.1")
    implementation("androidx.media3:media3-common:1.1.1")

    // RecyclerView
    implementation("androidx.recyclerview:recyclerview:1.3.2")

    // Lifecycle
    implementation("androidx.lifecycle:lifecycle-viewmodel:2.7.0")
    implementation("androidx.lifecycle:lifecycle-livedata:2.7.0")
    implementation("androidx.lifecycle:lifecycle-common-java8:2.7.0")

    // Media e Áudio
    implementation("androidx.media:media:1.6.0")

    // Para ACRCloud - HTTP Client
    implementation("com.squareup.okhttp3:okhttp:4.11.0")

    // JSON parsing
    implementation("com.google.code.gson:gson:2.10.1")
    // Para processamento de áudio e datas
    implementation("androidx.core:core:1.12.0")
    implementation("com.jakewharton.threetenabp:threetenabp:1.4.6")

    implementation (files("libs/acrcloud-universal-sdk-1.3.30.jar"))
    // Testes
    testImplementation("junit:junit:4.13.2")
    androidTestImplementation("androidx.test.ext:junit:1.1.5")
    androidTestImplementation("androidx.test.espresso:espresso-core:3.5.1")
}