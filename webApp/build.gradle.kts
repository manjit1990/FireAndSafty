import org.jetbrains.kotlin.gradle.targets.js.webpack.KotlinWebpackConfig
import groovy.json.JsonOutput
import groovy.json.JsonSlurper

plugins {
    alias(libs.plugins.kotlinMultiplatform)
    alias(libs.plugins.composeMultiplatform)
    alias(libs.plugins.composeCompiler)
}

val firebaseConfigFile = rootProject.file("androidApp/google-services.json")
val generatedFirebaseConfigDir = layout.buildDirectory.dir("generated/sources/firebaseConfig/jsMain")
val generateFirebaseConfig by tasks.registering {
    inputs.file(firebaseConfigFile)
    outputs.dir(generatedFirebaseConfigDir)

    doLast {
        if (!firebaseConfigFile.isFile) {
            throw GradleException(
                "Missing androidApp/google-services.json; the web app needs the Firebase project configuration to start."
            )
        }

        val config = JsonSlurper().parse(firebaseConfigFile) as Map<*, *>
        val projectInfo = config["project_info"] as? Map<*, *>
            ?: throw GradleException("Firebase project_info is missing from google-services.json.")
        val client = (config["client"] as? List<*>)?.firstOrNull() as? Map<*, *>
            ?: throw GradleException("Firebase client configuration is missing from google-services.json.")
        val clientInfo = client["client_info"] as? Map<*, *>
            ?: throw GradleException("Firebase client_info is missing from google-services.json.")
        val apiKeyEntry = (client["api_key"] as? List<*>)?.firstOrNull() as? Map<*, *>
            ?: throw GradleException("Firebase API key is missing from google-services.json.")

        fun requiredString(map: Map<*, *>, key: String): String =
            map[key] as? String ?: throw GradleException("Firebase field '$key' is missing from google-services.json.")

        val applicationId = requiredString(clientInfo, "mobilesdk_app_id")
        val apiKey = requiredString(apiKeyEntry, "current_key")
        val projectId = requiredString(projectInfo, "project_id")
        val senderId = requiredString(projectInfo, "project_number")
        val storageBucket = requiredString(projectInfo, "storage_bucket")
        val generatedFile = generatedFirebaseConfigDir.get()
            .file("com/yoga/firesafety/web/FirebaseWebConfig.kt").asFile

        generatedFile.parentFile.mkdirs()
        generatedFile.writeText(
            """
            package com.yoga.firesafety.web

            internal object FirebaseWebConfig {
                const val applicationId = ${JsonOutput.toJson(applicationId)}
                const val apiKey = ${JsonOutput.toJson(apiKey)}
                const val projectId = ${JsonOutput.toJson(projectId)}
                const val senderId = ${JsonOutput.toJson(senderId)}
                const val storageBucket = ${JsonOutput.toJson(storageBucket)}
            }
            """.trimIndent()
        )
    }
}

kotlin {
    js {
        browser {
            commonWebpackConfig {
                outputFileName = "webApp.js"
            }
        }

        binaries.executable()
    }

    sourceSets {
        val jsMain by getting {
            kotlin.srcDir(generatedFirebaseConfigDir)
            dependencies {
                implementation(project(":shared"))
                implementation(compose.ui)
                implementation(compose.runtime)
                implementation(compose.foundation)
                implementation(compose.material3)
                implementation(npm("copy-webpack-plugin", "12.0.2"))
            }
        }
    }
}

tasks.named("compileKotlinJs").configure {
    dependsOn(generateFirebaseConfig)
}
