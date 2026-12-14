import org.jetbrains.kotlin.gradle.targets.js.webpack.KotlinWebpackConfig
import groovy.json.JsonOutput
import groovy.json.JsonSlurper

plugins {
    alias(libs.plugins.kotlinMultiplatform)
    alias(libs.plugins.composeMultiplatform)
    alias(libs.plugins.composeCompiler)
}

val firebaseConfigFile = rootProject.file("androidApp/google-services.json")
val firebaseWebConfigFile = rootProject.file("webApp/firebase-config.json")
val generatedFirebaseConfigDir = layout.buildDirectory.dir("generated/sources/firebaseConfig/jsMain")
val generateFirebaseConfig by tasks.registering {
    inputs.file(firebaseConfigFile)
    if (firebaseWebConfigFile.isFile) inputs.file(firebaseWebConfigFile)
    outputs.dir(generatedFirebaseConfigDir)

    doLast {
        fun requiredString(map: Map<*, *>, key: String, source: String): String =
            map[key] as? String ?: throw GradleException("Firebase field '$key' is missing from $source.")

        val applicationId: String
        val apiKey: String
        val projectId: String
        val senderId: String
        val storageBucket: String
        val authDomain: String

        if (firebaseWebConfigFile.isFile) {
            val config = JsonSlurper().parse(firebaseWebConfigFile) as Map<*, *>
            val source = "webApp/firebase-config.json"
            applicationId = requiredString(config, "appId", source)
            apiKey = requiredString(config, "apiKey", source)
            projectId = requiredString(config, "projectId", source)
            senderId = requiredString(config, "messagingSenderId", source)
            storageBucket = requiredString(config, "storageBucket", source)
            authDomain = config["authDomain"] as? String ?: "$projectId.firebaseapp.com"
        } else {
            if (!firebaseConfigFile.isFile) {
                throw GradleException(
                    "Add webApp/firebase-config.json from your Firebase web app, or provide androidApp/google-services.json as a fallback."
                )
            }

            val config = JsonSlurper().parse(firebaseConfigFile) as Map<*, *>
            val source = "androidApp/google-services.json"
            val projectInfo = config["project_info"] as? Map<*, *>
                ?: throw GradleException("Firebase project_info is missing from $source.")
            val client = (config["client"] as? List<*>)?.firstOrNull() as? Map<*, *>
                ?: throw GradleException("Firebase client configuration is missing from $source.")
            val clientInfo = client["client_info"] as? Map<*, *>
                ?: throw GradleException("Firebase client_info is missing from $source.")
            val apiKeyEntry = (client["api_key"] as? List<*>)?.firstOrNull() as? Map<*, *>
                ?: throw GradleException("Firebase API key is missing from $source.")

            applicationId = requiredString(clientInfo, "mobilesdk_app_id", source)
            apiKey = requiredString(apiKeyEntry, "current_key", source)
            projectId = requiredString(projectInfo, "project_id", source)
            senderId = requiredString(projectInfo, "project_number", source)
            storageBucket = requiredString(projectInfo, "storage_bucket", source)
            authDomain = "$projectId.firebaseapp.com"
        }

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
                const val authDomain = ${JsonOutput.toJson(authDomain)}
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

val copyDevelopmentWebResources by tasks.registering(Copy::class) {
    from(layout.buildDirectory.dir("processedResources/js/main"))
    into(layout.buildDirectory.dir("kotlin-webpack/js/developmentExecutable"))
}

val copyProductionWebResources by tasks.registering(Copy::class) {
    from(layout.buildDirectory.dir("processedResources/js/main"))
    into(layout.buildDirectory.dir("kotlin-webpack/js/productionExecutable"))
}

tasks.named("jsBrowserDevelopmentWebpack").configure {
    finalizedBy(copyDevelopmentWebResources)
}

tasks.named("jsBrowserProductionWebpack").configure {
    finalizedBy(copyProductionWebResources)
}
