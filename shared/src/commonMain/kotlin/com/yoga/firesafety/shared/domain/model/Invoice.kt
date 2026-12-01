package com.yoga.firesafety.shared.domain.model

import kotlinx.serialization.Serializable
import kotlin.time.Clock
import kotlin.time.Instant
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime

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
    val customerName: String = "Building Management / Client",
    val customerEmail: String = "",
    val issueDate: String = "",
    val dueDate: String = "",
    val items: List<InvoiceItem> = emptyList(),
    val subtotal: Double = 0.0,
    val taxRate: Double = 0.13,
    val taxAmount: Double = subtotal * taxRate,
    val totalAmount: Double = subtotal + taxAmount,
    val status: InvoiceStatus = InvoiceStatus.DRAFT,
    val notes: String = "Payment due within 30 days of invoice date. Thank you for choosing Torbram Safety Platform."
)

fun WorkOrder.createDefaultInvoice(): Invoice {
    val nowMs = Clock.System.now().toEpochMilliseconds()
    val instant = Instant.fromEpochMilliseconds(nowMs)
    val today = instant.toLocalDateTime(TimeZone.currentSystemDefault()).date.toString()
    
    val items = mutableListOf<InvoiceItem>()
    
    when {
        type.contains("Inspection", ignoreCase = true) -> {
            items.add(InvoiceItem("ITEM-1", "Fire Safety & Extinguisher Annual Inspection Service", 1, 185.0, 185.0))
            items.add(InvoiceItem("ITEM-2", "On-Site Technician Compliance Certification & Tagging", 1, 65.0, 65.0))
        }
        type.contains("Maintenance", ignoreCase = true) || type.contains("Repair", ignoreCase = true) -> {
            items.add(InvoiceItem("ITEM-1", "Standard Alarm / Suppression System Maintenance Labor", 2, 95.0, 190.0))
            items.add(InvoiceItem("ITEM-2", "Replacement Valves, Batteries & Hardware Materials", 1, 85.0, 85.0))
        }
        type.contains("Installation", ignoreCase = true) -> {
            items.add(InvoiceItem("ITEM-1", "Fire Alarm & Control Unit Installation Labor", 3, 110.0, 330.0))
            items.add(InvoiceItem("ITEM-2", "Commercial Smoke Detector & Horn Strobe Units", 2, 140.0, 280.0))
        }
        else -> {
            items.add(InvoiceItem("ITEM-1", "Fire Safety Service & Maintenance Call-Out", 1, 200.0, 200.0))
            items.add(InvoiceItem("ITEM-2", "System Diagnostics & Compliance Sign-Off", 1, 75.0, 75.0))
        }
    }
    
    val subtotal = items.sumOf { it.totalAmount }
    val taxRate = 0.13
    val taxAmount = subtotal * taxRate
    val total = subtotal + taxAmount

    return Invoice(
        id = "INV-" + (nowMs.toString().takeLast(6)),
        workOrderId = id,
        buildingName = buildingName,
        address = address,
        customerName = emergencyContacts.firstOrNull()?.name ?: "Valued Customer",
        customerEmail = "",
        issueDate = completedAt?.take(10) ?: today,
        dueDate = today,
        items = items,
        subtotal = subtotal,
        taxRate = taxRate,
        taxAmount = taxAmount,
        totalAmount = total,
        status = InvoiceStatus.DRAFT,
        notes = "Thank you for your business. Payment terms: Net 30 days."
    )
}

fun Invoice.toMailToUri(): String {
    val subject = encodeUriComponent("Invoice $id - Fire Safety Service (#$workOrderId)")
    val bodyText = buildString {
        append("INVOICE STATEMENT\n")
        append("====================================\n")
        append("Invoice ID: $id\n")
        append("Work Order ID: #$workOrderId\n")
        append("Building: $buildingName\n")
        append("Address: $address\n")
        append("Date: $issueDate\n\n")
        
        append("ITEMIZED CHARGES:\n")
        items.forEachIndexed { index, item ->
            append("${index + 1}. ${item.description}\n")
            append("   Qty: ${item.quantity} x \$${formatCurrency(item.unitPrice)} = \$${formatCurrency(item.totalAmount)}\n")
        }
        append("------------------------------------\n")
        append("Subtotal: \$${formatCurrency(subtotal)}\n")
        append("Tax (13% HST): \$${formatCurrency(taxAmount)}\n")
        append("TOTAL AMOUNT DUE: \$${formatCurrency(totalAmount)}\n")
        append("====================================\n\n")
        append("Notes / Terms:\n$notes\n\n")
        append("Torbram Fire & Safety Management Services")
    }
    
    val encodedBody = encodeUriComponent(bodyText)
    return if (customerEmail.isNotBlank()) {
        "mailto:$customerEmail?subject=$subject&body=$encodedBody"
    } else {
        "mailto:?subject=$subject&body=$encodedBody"
    }
}

fun formatCurrency(amount: Double): String {
    val rounded = (amount * 100).toLong() / 100.0
    val str = rounded.toString()
    val parts = str.split(".")
    val whole = parts[0]
    val dec = (parts.getOrNull(1) ?: "00").padEnd(2, '0').take(2)
    return "$whole.$dec"
}

private fun encodeUriComponent(value: String): String {
    return value
        .replace("%", "%25")
        .replace(" ", "%20")
        .replace("\n", "%0D%0A")
        .replace("#", "%23")
        .replace("&", "%26")
        .replace("=", "%3D")
        .replace("?", "%3F")
        .replace(":", "%3A")
        .replace("/", "%2F")
}
