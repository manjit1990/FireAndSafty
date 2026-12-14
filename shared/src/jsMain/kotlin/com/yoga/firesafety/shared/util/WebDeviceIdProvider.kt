package com.yoga.firesafety.shared.util

import kotlinx.browser.window

class WebDeviceIdProvider : DeviceIdProvider {
    private var cachedDeviceId: String? = null

    override fun getDeviceId(): String {
        cachedDeviceId?.let { return it }

        val storedId = runCatching { window.localStorage.getItem(DEVICE_ID_KEY) }.getOrNull()
        if (!storedId.isNullOrBlank()) {
            cachedDeviceId = storedId
            return storedId
        }

        val generatedId = js("globalThis.crypto && typeof globalThis.crypto.randomUUID === 'function' ? globalThis.crypto.randomUUID() : 'web-' + Date.now().toString(36) + '-' + Math.random().toString(36).slice(2)") as String
        runCatching { window.localStorage.setItem(DEVICE_ID_KEY, generatedId) }
        cachedDeviceId = generatedId
        return generatedId
    }

    private companion object {
        const val DEVICE_ID_KEY = "firesafety.device.id"
    }
}
