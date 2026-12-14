package com.yoga.firesafety.shared.presentation.admin

import android.content.Intent
import android.widget.Toast
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.FileProvider
import java.io.File

@Composable
actual fun rememberInvoicePdfExporter(): InvoicePdfExporter {
    val context = LocalContext.current
    return remember(context) {
        object : InvoicePdfExporter {
            override fun export(fileName: String, pdfBytes: ByteArray) {
                runCatching {
                    val file = File(context.cacheDir, fileName).apply { writeBytes(pdfBytes) }
                    val uri = FileProvider.getUriForFile(context, context.packageName + ".fileprovider", file)
                    val intent = Intent(Intent.ACTION_VIEW).apply {
                        setDataAndType(uri, "application/pdf")
                        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    }
                    context.startActivity(intent)
                }.onFailure {
                    Toast.makeText(context, "Unable to open the invoice PDF: " + (it.message ?: "no PDF viewer found"), Toast.LENGTH_LONG).show()
                }
            }
        }
    }
}

