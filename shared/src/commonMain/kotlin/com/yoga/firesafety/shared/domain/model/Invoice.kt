package com.yoga.firesafety.shared.domain.model

import kotlinx.datetime.DatePeriod
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.plus
import kotlinx.datetime.toLocalDateTime
import kotlinx.serialization.Serializable
import kotlin.time.Clock
import kotlin.time.Instant

@Serializable
enum class InvoiceStatus {
    DRAFT,
    SENT,
    PAID,
    CANCELLED
}

@Serializable
data class InvoiceItem(
    val id: String,
    val description: String,
    val quantity: Int = 1,
    val unitPrice: Double,
    val totalAmount: Double = quantity * unitPrice
)

@Serializable
data class Invoice(
    val id: String,
    val workOrderId: String,
    val buildingName: String,
    val address: String,
    val customerName: String = "",
    val customerEmail: String = "",
    val customerAddress: String = "",
    val issueDate: String = "",
    val dueDate: String = "",
    val items: List<InvoiceItem> = emptyList(),
    val subtotal: Double = 0.0,
    val taxName: String = "Tax",
    /** Fractional rate: 0.13 means 13 percent. */
    val taxRate: Double = 0.0,
    val taxAmount: Double = subtotal * taxRate,
    val totalAmount: Double = subtotal + taxAmount,
    val status: InvoiceStatus = InvoiceStatus.DRAFT,
    val notes: String = "",
    val createdAt: Long? = null,
    val updatedAt: Long? = null,
    val sentAt: Long? = null,
    val paidAt: Long? = null
)

fun Invoice.recalculate(): Invoice {
    val normalizedItems = items.map { item ->
        item.copy(
            quantity = item.quantity.coerceAtLeast(0),
            unitPrice = item.unitPrice.coerceAtLeast(0.0),
            totalAmount = item.quantity.coerceAtLeast(0) * item.unitPrice.coerceAtLeast(0.0)
        )
    }
    val safeTaxRate = taxRate.coerceIn(0.0, 1.0)
    val newSubtotal = normalizedItems.sumOf { it.totalAmount }
    val newTax = newSubtotal * safeTaxRate
    return copy(
        items = normalizedItems,
        subtotal = newSubtotal,
        taxRate = safeTaxRate,
        taxAmount = newTax,
        totalAmount = newSubtotal + newTax
    )
}

fun WorkOrder.createDefaultInvoice(
    taxName: String = "Tax",
    taxRate: Double = 0.0
): Invoice {
    val now = Clock.System.now()
    val today = now.toLocalDateTime(TimeZone.currentSystemDefault()).date
    val dueDate = today.plus(DatePeriod(days = 30))
    val line = InvoiceItem(
        id = "ITEM-1",
        description = type.ifBlank { "Fire safety service" },
        quantity = 1,
        unitPrice = 0.0,
        totalAmount = 0.0
    )
    return Invoice(
        id = "",
        workOrderId = id,
        buildingName = buildingName,
        address = address,
        customerName = buildingName,
        customerAddress = address,
        issueDate = completedAt?.take(10)?.takeIf(String::isNotBlank) ?: today.toString(),
        dueDate = dueDate.toString(),
        items = listOf(line),
        taxName = taxName,
        taxRate = taxRate.coerceIn(0.0, 1.0),
        status = InvoiceStatus.DRAFT,
        notes = ""
    ).recalculate()
}

fun Invoice.toMailToUri(): String {
    val subject = encodeUriComponent("Invoice " + id + " - Fire Safety Service (#" + workOrderId + ")")
    val body = buildString {
        append("INVOICE\n")
        append("Invoice number: " + id + "\n")
        append("Work order: #" + workOrderId + "\n")
        append("Building: " + buildingName + "\n")
        append("Service address: " + address + "\n")
        append("Bill to: " + customerName + "\n")
        append("Billing address: " + customerAddress + "\n")
        append("Date issued: " + issueDate + "\n")
        append("Due date: " + dueDate + "\n\n")
        append("ITEMIZED CHARGES\n")
        items.forEachIndexed { index, item ->
            append((index + 1).toString() + ". " + item.description + "\n")
            append("   " + item.quantity + " x " + formatCurrency(item.unitPrice) + " = " + formatCurrency(item.totalAmount) + "\n")
        }
        append("\nSubtotal: " + formatCurrency(subtotal) + "\n")
        append(taxName + " (" + formatPercent(taxRate) + "): " + formatCurrency(taxAmount) + "\n")
        append("TOTAL DUE: " + formatCurrency(totalAmount) + "\n")
        if (notes.isNotBlank()) append("\nNotes / Terms:\n" + notes + "\n")
    }
    val encodedBody = encodeUriComponent(body)
    val email = customerEmail.trim()
    return if (email.isNotBlank()) {
        "mailto:" + email + "?subject=" + subject + "&body=" + encodedBody
    } else {
        "mailto:?subject=" + subject + "&body=" + encodedBody
    }
}

fun Invoice.toPdfBytes(): ByteArray {
    val lines = mutableListOf<String>()
    lines += "FIRE SAFETY SERVICE"
    lines += "INVOICE " + id
    lines += "Status: " + status.name
    lines += ""
    lines += "BILL TO"
    lines += customerName
    lines += customerAddress
    if (customerEmail.isNotBlank()) lines += customerEmail
    lines += ""
    lines += "WORK ORDER #" + workOrderId + "  |  " + buildingName
    lines += address
    lines += "Issued: " + issueDate + "     Due: " + dueDate
    lines += ""
    lines += "DESCRIPTION                     QTY       UNIT        AMOUNT"
    lines += "----------------------------------------------------------------"
    items.forEach { item ->
        wrapPdfLine(item.description, 44).forEach { description ->
            lines += description
        }
        lines += "  " + item.quantity + " x " + formatCurrency(item.unitPrice) + "                          " + formatCurrency(item.totalAmount)
    }
    lines += "----------------------------------------------------------------"
    lines += "Subtotal: " + formatCurrency(subtotal)
    lines += taxName + " (" + formatPercent(taxRate) + "): " + formatCurrency(taxAmount)
    lines += "TOTAL DUE: " + formatCurrency(totalAmount)
    if (notes.isNotBlank()) {
        lines += ""
        lines += "Notes"
        wrapPdfLine(notes, 78).forEach { lines += it }
    }

    val pageLines = lines.chunked(48)
    val objects = mutableListOf<String>()
    objects += "<< /Type /Catalog /Pages 2 0 R >>"
    objects += "<< /Type /Pages /Kids [" + pageLines.indices.joinToString(" ") { (4 + it * 2).toString() + " 0 R" } + "] /Count " + pageLines.size + " >>"
    objects += "<< /Type /Font /Subtype /Type1 /BaseFont /Helvetica >>"
    pageLines.forEachIndexed { index, page ->
        val pageObjectId = 4 + index * 2
        val contentObjectId = pageObjectId + 1
        val content = buildString {
            append("BT /F1 10 Tf 48 760 Td\n")
            page.forEach { line ->
                append("(" + escapePdfText(line) + ") Tj\n0 -14 Td\n")
            }
            append("ET\n")
        }
        objects += "<< /Type /Page /Parent 2 0 R /MediaBox [0 0 612 792] /Resources << /Font << /F1 3 0 R >> >> /Contents " + contentObjectId + " 0 R >>"
        objects += "<< /Length " + content.encodeToByteArray().size + " >>\nstream\n" + content + "endstream"
    }

    val output = StringBuilder("%PDF-1.4\n")
    val offsets = mutableListOf(0)
    objects.forEachIndexed { index, body ->
        offsets += output.length
        output.append(index + 1).append(" 0 obj\n").append(body).append("\nendobj\n")
    }
    val xrefOffset = output.length
    output.append("xref\n0 ").append(objects.size + 1).append("\n")
    output.append("0000000000 65535 f \n")
    offsets.drop(1).forEach { offset ->
        output.append(offset.toString().padStart(10, '0')).append(" 00000 n \n")
    }
    output.append("trailer\n<< /Size ").append(objects.size + 1).append(" /Root 1 0 R >>\n")
    output.append("startxref\n").append(xrefOffset).append("\n%%EOF")
    return output.toString().encodeToByteArray()
}

fun formatCurrency(amount: Double): String {
    val rounded = kotlin.math.round(amount * 100.0) / 100.0
    val whole = rounded.toLong()
    val cents = (kotlin.math.abs((rounded - whole) * 100.0).toInt()).toString().padStart(2, '0')
    return whole.toString() + "." + cents
}

fun formatPercent(rate: Double): String {
    val percent = kotlin.math.round(rate * 10000.0) / 100.0
    return percent.toString() + "%"
}

private fun wrapPdfLine(text: String, maxLength: Int): List<String> {
    val words = text.split(Regex("\\s+"))
    val result = mutableListOf<String>()
    var current = ""
    words.forEach { word ->
        val candidate = if (current.isEmpty()) word else current + " " + word
        if (candidate.length > maxLength && current.isNotEmpty()) {
            result += current
            current = word
        } else current = candidate
    }
    if (current.isNotEmpty()) result += current
    return result
}

private fun escapePdfText(text: String): String = text
    .map { character ->
        when {
            character == '\\' -> "\\\\"
            character == '(' -> "\\("
            character == ')' -> "\\)"
            character.code in 32..126 -> character.toString()
            else -> "?"
        }
    }
    .joinToString("")

private fun encodeUriComponent(value: String): String =
    value
        .replace("%", "%25")
        .replace(" ", "%20")
        .replace("\n", "%0D%0A")
        .replace("#", "%23")
        .replace("&", "%26")
        .replace("=", "%3D")
        .replace("?", "%3F")
        .replace(":", "%3A")
        .replace("/", "%2F")
