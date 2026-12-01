package com.yoga.firesafety.shared.data.local

import app.cash.sqldelight.db.SqlDriver
import app.cash.sqldelight.driver.worker.WebWorkerDriver
import org.w3c.dom.Worker

fun createWorker(): Worker = js("new Worker(new URL('@cashapp/sqldelight-sqljs-worker/sqljs.worker.js', import.meta.url))") as Worker

actual class DriverFactory {
    actual fun createDriver(): SqlDriver {
        return sharedDriver ?: WebWorkerDriver(createWorker()).also { sharedDriver = it }
    }

    private companion object {
        var sharedDriver: SqlDriver? = null
    }
}
