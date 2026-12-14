package com.yoga.firesafety.shared.presentation.admin

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import platform.Foundation.NSData
import platform.Foundation.NSFileManager
import platform.Foundation.NSTemporaryDirectory
import platform.Foundation.NSURL
import platform.UIKit.UIApplication
import platform.UIKit.UIActivityViewController
import platform.UIKit.UIViewController
import platform.darwin.NSObject
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.addressOf
import kotlinx.cinterop.usePinned

@Composable
actual fun rememberInvoicePdfExporter(): InvoicePdfExporter = remember {
    object : InvoicePdfExporter {
        override fun export(fileName: String, pdfBytes: ByteArray) {
            val path = NSTemporaryDirectory() + fileName
            val data = pdfBytes.toNSData()
            if (!data.writeToFile(path, atomically = true)) return
            val fileUrl = NSURL.fileURLWithPath(path)
            var presenter = UIApplication.sharedApplication.keyWindow?.rootViewController
            while (presenter?.presentedViewController != null) presenter = presenter?.presentedViewController
            presenter?.presentViewController(
                UIActivityViewController(listOf(fileUrl), null),
                animated = true,
                completion = null
            )
        }
    }
}

@OptIn(ExperimentalForeignApi::class)
private fun ByteArray.toNSData(): NSData = usePinned { pinned ->
    NSData.create(bytes = pinned.addressOf(0), length = size.toULong())
}

