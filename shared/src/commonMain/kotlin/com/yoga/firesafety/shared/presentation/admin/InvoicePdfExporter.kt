package com.yoga.firesafety.shared.presentation.admin

import androidx.compose.runtime.Composable

interface InvoicePdfExporter {
    fun export(fileName: String, pdfBytes: ByteArray)
}

@Composable
expect fun rememberInvoicePdfExporter(): InvoicePdfExporter
