package com.yoga.firesafety.shared.presentation.admin

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember

@Composable
actual fun rememberInvoicePdfExporter(): InvoicePdfExporter = remember {
    object : InvoicePdfExporter {
        override fun export(fileName: String, pdfBytes: ByteArray) {
            val bytes: dynamic = js("new Uint8Array(pdfBytes.length)")
            pdfBytes.forEachIndexed { index, value -> bytes[index] = value.toInt() and 0xFF }
            val blob: dynamic = js("new Blob([bytes], { type: 'application/pdf' })")
            val url: dynamic = js("URL.createObjectURL(blob)")
            val link: dynamic = js("document.createElement('a')")
            link.href = url
            link.download = fileName
            link.click()
            js("URL.revokeObjectURL(url)")
        }
    }
}
