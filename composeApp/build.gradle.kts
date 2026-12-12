import org.jetbrains.compose.desktop.application.dsl.TargetFormat
import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    alias(libs.plugins.kotlinMultiplatform)
    alias(libs.plugins.androidApplication)
    alias(libs.plugins.composeMultiplatform)
    alias(libs.plugins.composeCompiler)
    alias(libs.plugins.composeHotReload)
    alias(libs.plugins.kotlinSerialization)
}

val localApiBaseUrl = providers.gradleProperty("AGRIFLOW_LOCAL_API_BASE_URL")
    .orElse("http://10.0.2.2:8080")
val uatApiBaseUrl = providers.gradleProperty("AGRIFLOW_UAT_API_BASE_URL")
    .orElse("https://uat.api.agriflow.example")
val prodApiBaseUrl = providers.gradleProperty("AGRIFLOW_PROD_API_BASE_URL")
    .orElse("https://api.agriflow.example")
val localSupabaseUrl = providers.gradleProperty("AGRIFLOW_LOCAL_SUPABASE_URL")
    .orElse("https://your-local-project.supabase.co")
val uatSupabaseUrl = providers.gradleProperty("AGRIFLOW_UAT_SUPABASE_URL")
    .orElse("https://your-uat-project.supabase.co")
val prodSupabaseUrl = providers.gradleProperty("AGRIFLOW_PROD_SUPABASE_URL")
    .orElse("https://your-prod-project.supabase.co")
val localSupabaseApiKey = providers.gradleProperty("AGRIFLOW_LOCAL_SUPABASE_API_KEY")
    .orElse("YOUR_LOCAL_SUPABASE_PUBLISHABLE_KEY")
val uatSupabaseApiKey = providers.gradleProperty("AGRIFLOW_UAT_SUPABASE_API_KEY")
    .orElse("YOUR_UAT_SUPABASE_PUBLISHABLE_KEY")
val prodSupabaseApiKey = providers.gradleProperty("AGRIFLOW_PROD_SUPABASE_API_KEY")
    .orElse("YOUR_PROD_SUPABASE_PUBLISHABLE_KEY")

fun quoted(value: String) = "\"$value\""

kotlin {
    androidTarget {
        compilerOptions {
            jvmTarget.set(JvmTarget.JVM_11)
        }
    }

    listOf(
        iosArm64(),
        iosSimulatorArm64()
    ).forEach { iosTarget ->
        iosTarget.binaries.framework {
            baseName = "ComposeApp"
            isStatic = true
        }
    }

    jvm()

    js {
        browser()
        binaries.executable()
    }

    sourceSets {
        androidMain.dependencies {
            implementation(libs.compose.uiToolingPreview)
            implementation(libs.androidx.activity.compose)
        }
        commonMain.dependencies {
            implementation(libs.compose.runtime)
            implementation(libs.compose.foundation)
            implementation(libs.compose.material3)
            implementation(compose.materialIconsExtended)
            implementation(libs.compose.ui)
            implementation(libs.compose.components.resources)
            implementation(libs.compose.uiToolingPreview)
            implementation(libs.androidx.lifecycle.viewmodelCompose)
            implementation(libs.androidx.lifecycle.runtimeCompose)
            implementation(libs.koin.core)
            implementation(libs.koin.compose)
            implementation(libs.koin.compose.viewmodel)
            implementation(libs.androidx.navigation.compose)
            implementation(libs.kotlinx.datetime)
            implementation(libs.kotlinx.serialization.json)
            implementation(projects.shared)
        }
        commonTest.dependencies {
            implementation(libs.kotlin.test)
        }
        jvmMain.dependencies {
            implementation(compose.desktop.currentOs)
            implementation(libs.kotlinx.coroutinesSwing)
        }
        jvmTest.dependencies {
            implementation(compose.desktop.uiTestJUnit4)
            implementation(libs.kotlin.testJunit)
            implementation(libs.koin.test)
            implementation(libs.multiplatform.settings)
            implementation(libs.ktor.client.core)
        }
    }
}

android {
    namespace = "com.vivek.agriflow"
    compileSdk = libs.versions.android.compileSdk.get().toInt()

    defaultConfig {
        applicationId = "com.vivek.agriflow"
        minSdk = libs.versions.android.minSdk.get().toInt()
        targetSdk = libs.versions.android.targetSdk.get().toInt()
        versionCode = 1
        versionName = "1.0"
    }
    buildFeatures {
        buildConfig = true
    }
    packaging {
        resources {
            excludes += "/META-INF/{AL2.0,LGPL2.1}"
        }
    }
    flavorDimensions += "environment"
    productFlavors {
        create("local") {
            dimension = "environment"
            applicationIdSuffix = ".local"
            versionNameSuffix = "-local"
            resValue("string", "app_name", "AgriFlow Local")
            buildConfigField("String", "AGRIFLOW_ENV_NAME", quoted("local"))
            buildConfigField("String", "APP_DISPLAY_NAME", quoted("AgriFlow Local"))
            buildConfigField("String", "API_BASE_URL", quoted(localApiBaseUrl.get()))
            buildConfigField("String", "SUPABASE_URL", quoted(localSupabaseUrl.get()))
            buildConfigField("String", "SUPABASE_API_KEY", quoted(localSupabaseApiKey.get()))
            buildConfigField("boolean", "NETWORK_LOGGING_ENABLED", "true")
        }
        create("uat") {
            dimension = "environment"
            applicationIdSuffix = ".uat"
            versionNameSuffix = "-uat"
            resValue("string", "app_name", "AgriFlow UAT")
            buildConfigField("String", "AGRIFLOW_ENV_NAME", quoted("uat"))
            buildConfigField("String", "APP_DISPLAY_NAME", quoted("AgriFlow UAT"))
            buildConfigField("String", "API_BASE_URL", quoted(uatApiBaseUrl.get()))
            buildConfigField("String", "SUPABASE_URL", quoted(uatSupabaseUrl.get()))
            buildConfigField("String", "SUPABASE_API_KEY", quoted(uatSupabaseApiKey.get()))
            buildConfigField("boolean", "NETWORK_LOGGING_ENABLED", "true")
        }
        create("prod") {
            dimension = "environment"
            resValue("string", "app_name", "AgriFlow")
            buildConfigField("String", "AGRIFLOW_ENV_NAME", quoted("prod"))
            buildConfigField("String", "APP_DISPLAY_NAME", quoted("AgriFlow"))
            buildConfigField("String", "API_BASE_URL", quoted(prodApiBaseUrl.get()))
            buildConfigField("String", "SUPABASE_URL", quoted(prodSupabaseUrl.get()))
            buildConfigField("String", "SUPABASE_API_KEY", quoted(prodSupabaseApiKey.get()))
            buildConfigField("boolean", "NETWORK_LOGGING_ENABLED", "false")
        }
    }
    buildTypes {
        getByName("release") {
            isMinifyEnabled = false
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
}

dependencies {
    debugImplementation(libs.compose.uiTooling)
}

compose.desktop {
    application {
        mainClass = "com.vivek.agriflow.MainKt"

        nativeDistributions {
            targetFormats(TargetFormat.Dmg, TargetFormat.Msi, TargetFormat.Deb)
            packageName = "com.vivek.agriflow"
            packageVersion = "1.0.0"
        }
    }
}

// Desktop demo: the real app wired to sample data (see composeApp/src/jvmTest/.../demo/DemoMain.kt).
tasks.register<JavaExec>("runDemo") {
    group = "application"
    description = "Runs the desktop app with sample farm data; no backend or Supabase needed."
    val testCompilation = kotlin.jvm().compilations.getByName("test")
    dependsOn(testCompilation.compileAllTaskName)
    classpath = files(testCompilation.output.allOutputs, testCompilation.runtimeDependencyFiles)
    mainClass.set("com.vivek.agriflow.demo.DemoMainKt")
}
