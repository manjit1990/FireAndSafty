import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    alias(libs.plugins.kotlinMultiplatform)
    alias(libs.plugins.androidMultiplatformLibrary)
    alias(libs.plugins.composeMultiplatform)
    alias(libs.plugins.composeCompiler)
    alias(libs.plugins.kotlinxSerialization)
    alias(libs.plugins.sqldelight)
    kotlin("native.cocoapods")
}

sqldelight {
    databases {
        create("FireSafetyDatabase") {
            packageName.set("com.yoga.firesafety.shared.db")
            dialect(libs.sqldelight.sqlite.dialect)
            generateAsync.set(true)
        }
    }
}

kotlin {
    iosArm64()
    iosSimulatorArm64()

    sourceSets.all {
        languageSettings.optIn("kotlin.time.ExperimentalTime")
        languageSettings.optIn("kotlinx.coroutines.ExperimentalCoroutinesApi")
    }

    cocoapods {
        summary = "Shared module for Fire Safety Service Management"
        homepage = "https://github.com/firebase/firebase-ios-sdk"
        version = "1.0"
        ios.deploymentTarget = "15.0"

        framework {
            baseName = "Shared"
            isStatic = true
            linkerOpts("-lsqlite3")
        }

        pod("FirebaseCore")
        pod("FirebaseAuth")
        pod("FirebaseFirestore")
        pod("FirebaseStorage")
    }

    js {
        browser {
            val projectDir = project.projectDir.parentFile

            commonWebpackConfig {
                devServer = (devServer
                    ?: org.jetbrains.kotlin.gradle.targets.js.webpack.KotlinWebpackConfig.DevServer()
                        ).apply {
                        static = (static ?: mutableListOf()).apply {
                            add(projectDir.path)
                        }
                    }
            }
        }
    }

    androidLibrary {
        namespace = "com.learningapp.firesafetyservicemanagement.shared"
        compileSdk = libs.versions.android.compileSdk.get().toInt()
        minSdk = libs.versions.android.minSdk.get().toInt()

        compilerOptions {
            jvmTarget.set(JvmTarget.JVM_17)
        }

        withHostTest {
            isIncludeAndroidResources = true
        }
    }

    sourceSets {
        androidMain.dependencies {
            api(project.dependencies.platform("com.google.firebase:firebase-bom:33.9.0"))
            implementation("com.google.firebase:firebase-storage")
            implementation(libs.compose.uiToolingPreview)
            implementation(libs.compose.uiTooling)
            implementation(libs.ktor.client.okhttp)
            implementation(libs.sqldelight.android.driver)
            implementation(libs.koin.android)
            implementation(libs.google.maps.compose)
            implementation(libs.play.services.maps)
        }
        iosMain.dependencies {
            implementation("dev.gitlive:firebase-storage:2.1.0")
            implementation(libs.ktor.client.darwin)
            implementation(libs.sqldelight.native.driver)
        }
        val jsMain by getting {
            dependencies {
                implementation("dev.gitlive:firebase-storage:2.1.0")
                implementation(libs.ktor.client.js)
                implementation(libs.sqldelight.web.worker.driver)
                implementation(npm("@cashapp/sqldelight-sqljs-worker", "2.3.2"))
                implementation(npm("sql.js", "1.12.0"))
            }
        }
        commonMain.dependencies {
            api(compose.runtime)
            api(compose.foundation)
            api(compose.material3)
            api(compose.ui)
            api(compose.materialIconsExtended)
            api(compose.components.resources)
            api(libs.androidx.lifecycle.viewmodelCompose)
            api(libs.androidx.lifecycle.runtimeCompose)
            // api(libs.androidx.lifecycle.viewmodelSavedstate)
            // api(libs.androidx.savedstate)
            api(libs.androidx.navigation.compose)

            api(libs.kotlinx.coroutines.core)
            api(libs.kotlinx.serialization.json)
            api(libs.kotlinx.datetime)
            api(libs.ktor.client.core)
            api(libs.ktor.client.content.negotiation)
            api(libs.ktor.serialization.kotlinx.json)
            api(libs.ktor.client.auth)
            api(libs.ktor.client.logging)
            api(libs.sqldelight.runtime)
            api(libs.sqldelight.coroutines.extensions)
            api(libs.sqldelight.primitive.adapters)
            api(libs.koin.core)
            api(libs.koin.compose)
            api(libs.koin.compose.viewmodel)
            api(libs.firebase.auth)
            api(libs.firebase.firestore)
        }
        commonTest.dependencies {
            implementation(libs.kotlin.test)
        }
    }
}

dependencies {
    androidRuntimeClasspath(libs.compose.uiTooling)
}

compose.resources {
    publicResClass = true
    packageOfResClass = "firesafetyservicemanagement.shared.generated.resources"
}

tasks.register("copyComposeResourcesToAndroidAssets", Copy::class.java) {
    from(layout.projectDirectory.dir("src/commonMain/composeResources"))
    into(layout.buildDirectory.dir("generated/assets/composeResources/composeResources/firesafetyservicemanagement.shared.generated.resources"))
}
