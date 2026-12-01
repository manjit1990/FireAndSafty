package com.yoga.firesafety.shared.util

class WebDeviceIdProvider : DeviceIdProvider {
    override fun getDeviceId(): String = "web_browser_device_id"
}
