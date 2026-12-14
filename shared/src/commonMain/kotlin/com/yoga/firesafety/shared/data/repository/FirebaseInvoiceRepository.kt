package com.yoga.firesafety.shared.data.repository

import com.yoga.firesafety.shared.domain.model.Invoice
import com.yoga.firesafety.shared.domain.model.InvoiceStatus
import com.yoga.firesafety.shared.domain.model.WorkOrder
import com.yoga.firesafety.shared.domain.model.createDefaultInvoice
import com.yoga.firesafety.shared.domain.model.recalculate
import com.yoga.firesafety.shared.domain.repository.InvoiceRepository
import dev.gitlive.firebase.Firebase
import dev.gitlive.firebase.firestore.firestore
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Clock

class FirebaseInvoiceRepository : InvoiceRepository {
    private val firestore = Firebase.firestore
    private val invoices = firestore.collection("invoices")
    private val counters = firestore.collection("billing_counters")
    private val settings = firestore.collection("billing_settings")

    override suspend fun getOrCreateInvoice(workOrder: WorkOrder): Invoice {
        val invoiceRef = invoices.document(workOrder.id)
        val counterRef = counters.document("invoice_numbers")
        val settingsRef = settings.document("default")
        return firestore.runTransaction {
            val invoiceSnapshot = get(invoiceRef)
            if (invoiceSnapshot.exists) return@runTransaction invoiceSnapshot.data<Invoice>()

            val settingsSnapshot = get(settingsRef)
            val settingData = if (settingsSnapshot.exists) {
                runCatching { settingsSnapshot.data<Map<String, Any?>>() }.getOrDefault(emptyMap())
            } else emptyMap()
            val configuredTaxRate = (settingData["taxRate"] as? Number)?.toDouble()?.coerceIn(0.0, 1.0) ?: 0.0
            val configuredTaxName = settingData["taxName"]?.toString()?.takeIf(String::isNotBlank) ?: "Tax"

            val counterSnapshot = get(counterRef)
            val counterData = if (counterSnapshot.exists) {
                runCatching { counterSnapshot.data<Map<String, Any?>>() }.getOrDefault(emptyMap())
            } else emptyMap()
            val nextNumber = ((counterData["lastNumber"] as? Number)?.toLong() ?: 0L) + 1L
            val now = Clock.System.now().toEpochMilliseconds()
            val today = Clock.System.now().toLocalDateTime(kotlinx.datetime.TimeZone.currentSystemDefault()).date
            val invoiceNumber = "INV-" + today.year + "-" + nextNumber.toString().padStart(6, '0')
            val created = workOrder.createDefaultInvoice(configuredTaxName, configuredTaxRate).copy(
                id = invoiceNumber,
                createdAt = now,
                updatedAt = now
            ).recalculate()

            set(counterRef, mapOf("lastNumber" to nextNumber))
            set(invoiceRef, created)
            created
        }
    }

    override suspend fun saveDraft(invoice: Invoice): Invoice {
        require(invoice.id.isNotBlank()) { "Create the invoice draft before saving it." }
        require(invoice.status == InvoiceStatus.DRAFT) { "Only draft invoices can be edited." }
        val saved = invoice.recalculate().copy(updatedAt = Clock.System.now().toEpochMilliseconds())
        val invoiceRef = invoices.document(invoice.workOrderId)
        return firestore.runTransaction {
            val snapshot = get(invoiceRef)
            require(snapshot.exists) { "Invoice draft was not found." }
            val current = snapshot.data<Invoice>()
            require(current.status == InvoiceStatus.DRAFT && current.id == saved.id) {
                "This invoice has changed. Reload it before editing."
            }
            set(invoiceRef, saved)
            saved
        }
    }

    override suspend fun markSent(workOrderId: String): Invoice = updateStatus(workOrderId, InvoiceStatus.SENT)

    override suspend fun markPaid(workOrderId: String): Invoice = updateStatus(workOrderId, InvoiceStatus.PAID)

    override suspend fun saveBillingSettings(taxName: String, taxRate: Double) {
        require(taxName.isNotBlank()) { "Enter a tax name." }
        require(taxRate in 0.0..1.0) { "Tax rate must be between 0% and 100%." }
        settings.document("default").set(mapOf("taxName" to taxName.trim(), "taxRate" to taxRate))
    }

    private suspend fun updateStatus(workOrderId: String, target: InvoiceStatus): Invoice {
        val invoiceRef = invoices.document(workOrderId)
        return firestore.runTransaction {
            val snapshot = get(invoiceRef)
            require(snapshot.exists) { "Save the invoice draft before updating its status." }
            val current = snapshot.data<Invoice>()
            val now = Clock.System.now().toEpochMilliseconds()
            val next = when (target) {
                InvoiceStatus.SENT -> {
                    require(current.status == InvoiceStatus.DRAFT || current.status == InvoiceStatus.SENT) {
                        "Only a draft can be marked as sent."
                    }
                    current.copy(status = InvoiceStatus.SENT, sentAt = current.sentAt ?: now, updatedAt = now)
                }
                InvoiceStatus.PAID -> {
                    require(current.status == InvoiceStatus.SENT || current.status == InvoiceStatus.PAID) {
                        "Mark the invoice as sent before recording payment."
                    }
                    current.copy(status = InvoiceStatus.PAID, sentAt = current.sentAt ?: now, paidAt = current.paidAt ?: now, updatedAt = now)
                }
                else -> error("Unsupported invoice status.")
            }
            set(invoiceRef, next)
            next
        }
    }
}
