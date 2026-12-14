package com.yoga.firesafety.shared.util

import kotlinx.browser.document
import kotlinx.browser.window
import org.w3c.dom.HTMLElement

class WebNotificationService : NotificationService {
    private var lastCounts: String? = null
    private var lastNotificationAt = 0.0
    private var permissionPromptDismissed = false
    private var permissionPrompt: HTMLElement? = null

    override fun init() {
        // Permission is requested only after the user presses the web prompt.
    }

    override fun showOverdueNotification(startCount: Int, completionCount: Int) {
        if (startCount == 0 && completionCount == 0) {
            lastCounts = null
            return
        }
        if (!notificationsSupported()) return

        val notification = window.asDynamic().Notification
        if (notification.permission == "default") {
            showPermissionPrompt()
            return
        }
        if (notification.permission != "granted") return

        val counts = "$startCount:$completionCount"
        val now = js("Date.now()") as Double
        if (counts == lastCounts && now - lastNotificationAt < NOTIFICATION_REPEAT_MS) return

        val body = when {
            startCount > 0 && completionCount > 0 ->
                "You have $startCount task(s) overdue to start and $completionCount task(s) overdue to complete."
            startCount > 0 ->
                "You have $startCount task(s) overdue to start. Please start them now."
            else ->
                "You have $completionCount task(s) overdue to complete. Please finish them now."
        }
        val options = js("({ body: body, tag: 'firesafety-overdue' })")
        val displayed = runCatching {
            js("new window.Notification('Appointment Action Required', options)")
        }.isSuccess
        if (!displayed) return
        lastCounts = counts
        lastNotificationAt = now
    }

    private fun showPermissionPrompt() {
        if (permissionPromptDismissed || permissionPrompt != null) return

        val prompt = document.createElement("div") as HTMLElement
        prompt.setAttribute("role", "region")
        prompt.setAttribute("aria-label", "Browser notification settings")
        prompt.setAttribute(
            "style",
            "position:fixed;right:16px;bottom:24px;z-index:2147483000;display:flex;align-items:center;gap:12px;" +
                "max-width:calc(100vw - 32px);padding:14px 16px;border-radius:12px;background:#0b1e36;color:white;" +
                "box-shadow:0 4px 18px rgba(0,0,0,.28);font:500 14px sans-serif;"
        )

        val message = document.createElement("span")
        message.textContent = "Allow browser alerts for overdue work orders?"
        val enable = document.createElement("button") as HTMLElement
        enable.textContent = "Enable"
        enable.setAttribute("type", "button")
        enable.setAttribute(
            "style",
            "border:0;border-radius:8px;padding:9px 12px;background:#10b981;color:white;font-weight:700;cursor:pointer;"
        )
        enable.addEventListener("click", {
            window.asDynamic().Notification.requestPermission()
            removePermissionPrompt()
        })

        val dismiss = document.createElement("button") as HTMLElement
        dismiss.textContent = "Dismiss"
        dismiss.setAttribute("type", "button")
        dismiss.setAttribute(
            "style",
            "border:0;background:transparent;color:white;font-weight:600;cursor:pointer;"
        )
        dismiss.addEventListener("click", {
            permissionPromptDismissed = true
            removePermissionPrompt()
        })

        prompt.appendChild(message)
        prompt.appendChild(enable)
        prompt.appendChild(dismiss)
        document.body?.appendChild(prompt)
        permissionPrompt = prompt
    }

    private fun removePermissionPrompt() {
        permissionPrompt?.let { prompt -> prompt.parentNode?.removeChild(prompt) }
        permissionPrompt = null
    }

    private fun notificationsSupported(): Boolean =
        js("typeof window !== 'undefined' && 'Notification' in window") as Boolean

    private companion object {
        const val NOTIFICATION_REPEAT_MS = 30 * 60 * 1000.0
    }
}
