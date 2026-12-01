package com.learningapp.firesafetyservicemanagement

class JsPlatform : Platform {
    override val name: String = "Web (JavaScript)"
}

actual fun getPlatform(): Platform = JsPlatform()
