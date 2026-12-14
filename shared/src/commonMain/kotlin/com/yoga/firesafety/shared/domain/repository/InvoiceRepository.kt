package com.yoga.firesafety.shared.domain.repository

import com.yoga.firesafety.shared.domain.model.Invoice
import com.yoga.firesafety.shared.domain.model.WorkOrder

interface InvoiceRepository {
    suspend fun getOrCreateInvoice(workOrder: WorkOrder): Invoice
    suspend fun saveDraft(invoice: Invoice): Invoice
    suspend fun markSent(workOrderId: String): Invoice
    suspend fun markPaid(workOrderId: String): Invoice
    suspend fun saveBillingSettings(taxName: String, taxRate: Double)
}
