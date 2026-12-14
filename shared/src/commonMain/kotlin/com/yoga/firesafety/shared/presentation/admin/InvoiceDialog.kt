package com.yoga.firesafety.shared.presentation.admin

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Receipt
import androidx.compose.material.icons.filled.RemoveCircleOutline
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.yoga.firesafety.shared.domain.model.Invoice
import com.yoga.firesafety.shared.domain.model.InvoiceItem
import com.yoga.firesafety.shared.domain.model.InvoiceStatus
import com.yoga.firesafety.shared.domain.model.WorkOrder
import com.yoga.firesafety.shared.domain.model.formatCurrency
import com.yoga.firesafety.shared.domain.model.formatPercent
import com.yoga.firesafety.shared.domain.model.recalculate
import com.yoga.firesafety.shared.domain.model.toMailToUri
import com.yoga.firesafety.shared.domain.model.toPdfBytes
import com.yoga.firesafety.shared.domain.repository.InvoiceRepository
import kotlinx.coroutines.launch
import org.koin.compose.koinInject

@Composable
fun InvoiceDialog(
    workOrder: WorkOrder,
    onDismiss: () -> Unit
) {
    val repository = koinInject<InvoiceRepository>()
    val pdfExporter = rememberInvoicePdfExporter()
    val scope = rememberCoroutineScope()
    val uriHandler = androidx.compose.ui.platform.LocalUriHandler.current
    var invoice by remember(workOrder.id) { mutableStateOf<Invoice?>(null) }
    var isLoading by remember(workOrder.id) { mutableStateOf(true) }
    var isWorking by remember { mutableStateOf(false) }
    var saveTaxAsDefault by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(workOrder.id) {
        isLoading = true
        runCatching { repository.getOrCreateInvoice(workOrder) }
            .onSuccess { invoice = it }
            .onFailure { errorMessage = it.message ?: "Unable to load this invoice." }
        isLoading = false
    }

    Dialog(
        onDismissRequest = { if (!isWorking) onDismiss() },
        properties = DialogProperties(usePlatformDefaultWidth = false, dismissOnBackPress = !isWorking, dismissOnClickOutside = !isWorking)
    ) {
        Surface(
            modifier = Modifier.fillMaxWidth(0.95f).fillMaxHeight(0.94f),
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 6.dp
        ) {
            val current = invoice
            if (isLoading || current == null) {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(32.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    if (isLoading) CircularProgressIndicator()
                    Text(errorMessage ?: "Loading invoice…")
                    errorMessage?.let {
                        Button(onClick = {
                            errorMessage = null
                            scope.launch {
                                isLoading = true
                                runCatching { repository.getOrCreateInvoice(workOrder) }
                                    .onSuccess { invoice = it }
                                    .onFailure { errorMessage = it.message ?: "Unable to load this invoice." }
                                isLoading = false
                            }
                        }) { Text("Retry") }
                    }
                    TextButton(onClick = onDismiss) { Text("Close") }
                }
            } else {
                val editable = current.status == InvoiceStatus.DRAFT
                fun updateInvoice(transform: (Invoice) -> Invoice) {
                    invoice = transform(current).recalculate()
                    errorMessage = null
                }
                fun updateItem(itemId: String, transform: (InvoiceItem) -> InvoiceItem) {
                    updateInvoice { value ->
                        value.copy(items = value.items.map { item -> if (item.id == itemId) transform(item) else item })
                    }
                }
                fun saveDraft(onSuccess: (Invoice) -> Unit) {
                    if (!editable || isWorking) return
                    scope.launch {
                        isWorking = true
                        errorMessage = null
                        runCatching {
                            val saved = repository.saveDraft(current.recalculate())
                            if (saveTaxAsDefault) repository.saveBillingSettings(saved.taxName, saved.taxRate)
                            saved
                        }.onSuccess {
                            invoice = it
                            onSuccess(it)
                        }.onFailure {
                            errorMessage = it.message ?: "Unable to save the invoice."
                        }
                        isWorking = false
                    }
                }

                Column(modifier = Modifier.fillMaxHeight().padding(18.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Surface(shape = RoundedCornerShape(12.dp), color = MaterialTheme.colorScheme.primaryContainer) {
                            Icon(Icons.Default.Receipt, contentDescription = null, modifier = Modifier.padding(10.dp), tint = MaterialTheme.colorScheme.primary)
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Invoice", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Black)
                            Text(if (current.id.isBlank()) "Preparing number…" else current.id, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        InvoiceStatusPill(current.status)
                    }

                    HorizontalDivider(modifier = Modifier.padding(vertical = 12.dp))

                    Column(
                        modifier = Modifier.weight(1f).verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        InvoiceSectionTitle("Billing profile")
                        OutlinedTextField(
                            value = current.customerName,
                            onValueChange = { value -> updateInvoice { it.copy(customerName = value) } },
                            label = { Text("Customer / billing name") },
                            modifier = Modifier.fillMaxWidth(),
                            enabled = editable && !isWorking,
                            singleLine = true
                        )
                        OutlinedTextField(
                            value = current.customerEmail,
                            onValueChange = { value -> updateInvoice { it.copy(customerEmail = value) } },
                            label = { Text("Billing email") },
                            leadingIcon = { Icon(Icons.Default.Email, contentDescription = null) },
                            modifier = Modifier.fillMaxWidth(),
                            enabled = editable && !isWorking,
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email)
                        )
                        OutlinedTextField(
                            value = current.customerAddress,
                            onValueChange = { value -> updateInvoice { it.copy(customerAddress = value) } },
                            label = { Text("Billing address") },
                            modifier = Modifier.fillMaxWidth(),
                            enabled = editable && !isWorking,
                            minLines = 2
                        )

                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(
                                value = current.issueDate,
                                onValueChange = { value -> updateInvoice { it.copy(issueDate = value) } },
                                label = { Text("Issue date") },
                                modifier = Modifier.weight(1f),
                                enabled = editable && !isWorking,
                                singleLine = true
                            )
                            OutlinedTextField(
                                value = current.dueDate,
                                onValueChange = { value -> updateInvoice { it.copy(dueDate = value) } },
                                label = { Text("Due date") },
                                modifier = Modifier.weight(1f),
                                enabled = editable && !isWorking,
                                singleLine = true
                            )
                        }

                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text("Line items", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                            TextButton(
                                enabled = editable && !isWorking,
                                onClick = {
                                    val next = (current.items.maxOfOrNull { it.id.substringAfterLast('-').toIntOrNull() ?: 0 } ?: 0) + 1
                                    updateInvoice { it.copy(items = it.items + InvoiceItem("ITEM-" + next, "", 1, 0.0, 0.0)) }
                                }
                            ) {
                                Icon(Icons.Default.Add, contentDescription = null)
                                Text("Add item")
                            }
                        }

                        current.items.forEach { item ->
                            Card(
                                shape = RoundedCornerShape(14.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        OutlinedTextField(
                                            value = item.description,
                                            onValueChange = { value -> updateItem(item.id) { it.copy(description = value) } },
                                            label = { Text("Description") },
                                            modifier = Modifier.weight(1f),
                                            enabled = editable && !isWorking,
                                            singleLine = true
                                        )
                                        IconButton(
                                            enabled = editable && !isWorking && current.items.size > 1,
                                            onClick = { updateInvoice { it.copy(items = it.items.filterNot { row -> row.id == item.id }) } }
                                        ) {
                                            Icon(Icons.Default.RemoveCircleOutline, contentDescription = "Remove line item")
                                        }
                                    }
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        OutlinedTextField(
                                            value = item.quantity.toString(),
                                            onValueChange = { value ->
                                                value.toIntOrNull()?.let { count -> updateItem(item.id) { it.copy(quantity = count.coerceAtLeast(0)) } }
                                            },
                                            label = { Text("Qty") },
                                            modifier = Modifier.weight(0.7f),
                                            enabled = editable && !isWorking,
                                            singleLine = true,
                                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                                        )
                                        OutlinedTextField(
                                            value = formatCurrency(item.unitPrice),
                                            onValueChange = { value ->
                                                value.toDoubleOrNull()?.let { rate -> updateItem(item.id) { it.copy(unitPrice = rate.coerceAtLeast(0.0)) } }
                                            },
                                            label = { Text("Rate") },
                                            modifier = Modifier.weight(1.3f),
                                            enabled = editable && !isWorking,
                                            singleLine = true,
                                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal)
                                        )
                                        Column(horizontalAlignment = Alignment.End, modifier = Modifier.weight(1f).padding(top = 8.dp)) {
                                            Text("Amount", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                            Text(formatCurrency(item.totalAmount), fontWeight = FontWeight.Bold)
                                        }
                                    }
                                }
                            }
                        }

                        InvoiceSectionTitle("Tax and totals")
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(
                                value = current.taxName,
                                onValueChange = { value -> updateInvoice { it.copy(taxName = value) } },
                                label = { Text("Tax name") },
                                modifier = Modifier.weight(1.2f),
                                enabled = editable && !isWorking,
                                singleLine = true
                            )
                            OutlinedTextField(
                                value = formatPercent(current.taxRate).removeSuffix("%"),
                                onValueChange = { value ->
                                    value.toDoubleOrNull()?.let { percent -> updateInvoice { it.copy(taxRate = percent / 100.0) } }
                                },
                                label = { Text("Tax rate (%)") },
                                modifier = Modifier.weight(0.8f),
                                enabled = editable && !isWorking,
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal)
                            )
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Checkbox(checked = saveTaxAsDefault, onCheckedChange = { saveTaxAsDefault = it }, enabled = editable && !isWorking)
                            Text("Use this tax setting for future invoices", style = MaterialTheme.typography.bodySmall)
                        }
                        InvoiceTotals(current)
                        OutlinedTextField(
                            value = current.notes,
                            onValueChange = { value -> updateInvoice { it.copy(notes = value) } },
                            label = { Text("Payment terms / notes") },
                            modifier = Modifier.fillMaxWidth(),
                            enabled = editable && !isWorking,
                            minLines = 2,
                            maxLines = 4
                        )
                        errorMessage?.let { Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall) }
                    }

                    HorizontalDivider(modifier = Modifier.padding(vertical = 10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        OutlinedButton(
                            onClick = {
                                if (editable) {
                                    saveDraft { saved ->
                                        runCatching { pdfExporter.export(saved.id + ".pdf", saved.toPdfBytes()) }
                                            .onFailure { errorMessage = it.message ?: "Unable to export the PDF." }
                                    }
                                } else {
                                    runCatching { pdfExporter.export(current.id + ".pdf", current.toPdfBytes()) }
                                        .onFailure { errorMessage = it.message ?: "Unable to export the PDF." }
                                }
                            },
                            enabled = !isWorking && current.id.isNotBlank(),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Default.PictureAsPdf, contentDescription = null)
                            Spacer(Modifier.width(5.dp))
                            Text("PDF")
                        }
                        OutlinedButton(
                            onClick = { saveDraft { } },
                            enabled = editable && !isWorking,
                            modifier = Modifier.weight(1.2f)
                        ) {
                            Text("Save draft")
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        TextButton(onClick = onDismiss, enabled = !isWorking, modifier = Modifier.weight(1f)) { Text("Close") }
                        when (current.status) {
                            InvoiceStatus.DRAFT -> {
                                OutlinedButton(
                                    onClick = {
                                        saveDraft { saved ->
                                            runCatching { uriHandler.openUri(saved.toMailToUri()) }
                                                .onFailure { errorMessage = it.message ?: "Unable to open the email app." }
                                        }
                                    },
                                    enabled = !isWorking,
                                    modifier = Modifier.weight(1.4f)
                                ) {
                                    Icon(Icons.AutoMirrored.Filled.Send, contentDescription = null)
                                    Spacer(Modifier.width(5.dp))
                                    Text("Prepare email")
                                }
                                Button(
                                    onClick = {
                                        saveDraft { saved ->
                                            scope.launch {
                                                isWorking = true
                                                runCatching { repository.markSent(saved.workOrderId) }
                                                    .onSuccess { invoice = it }
                                                    .onFailure { errorMessage = it.message ?: "Unable to update invoice status." }
                                                isWorking = false
                                            }
                                        }
                                    },
                                    enabled = !isWorking,
                                    modifier = Modifier.weight(1.1f)
                                ) { Text("Mark sent") }
                            }
                            InvoiceStatus.SENT -> Button(
                                onClick = {
                                    scope.launch {
                                        isWorking = true
                                        runCatching { repository.markPaid(current.workOrderId) }
                                            .onSuccess { invoice = it }
                                            .onFailure { errorMessage = it.message ?: "Unable to record payment." }
                                        isWorking = false
                                    }
                                },
                                enabled = !isWorking,
                                modifier = Modifier.weight(1.2f)
                            ) {
                                Icon(Icons.Default.CheckCircle, contentDescription = null)
                                Spacer(Modifier.width(5.dp))
                                Text("Mark paid")
                            }
                            else -> Text("Payment recorded", modifier = Modifier.weight(2f), color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                        }
                    }
                    if (isWorking) {
                        Row(modifier = Modifier.fillMaxWidth().padding(top = 6.dp), horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
                            CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                            Spacer(Modifier.width(8.dp))
                            Text("Saving invoice…", style = MaterialTheme.typography.labelMedium)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun InvoiceSectionTitle(title: String) {
    Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
}

@Composable
private fun InvoiceTotals(invoice: Invoice) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.3f))
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            TotalRow("Subtotal", formatCurrency(invoice.subtotal))
            TotalRow(invoice.taxName + " (" + formatPercent(invoice.taxRate) + ")", formatCurrency(invoice.taxAmount))
            HorizontalDivider()
            TotalRow("Total due", formatCurrency(invoice.totalAmount), emphasized = true)
        }
    }
}

@Composable
private fun TotalRow(label: String, value: String, emphasized: Boolean = false) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, fontWeight = if (emphasized) FontWeight.Black else FontWeight.Normal)
        Text(value, fontWeight = if (emphasized) FontWeight.Black else FontWeight.Bold, color = if (emphasized) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface)
    }
}

@Composable
private fun InvoiceStatusPill(status: InvoiceStatus) {
    Surface(
        shape = RoundedCornerShape(50),
        color = when (status) {
            InvoiceStatus.DRAFT -> MaterialTheme.colorScheme.surfaceVariant
            InvoiceStatus.SENT -> MaterialTheme.colorScheme.secondaryContainer
            InvoiceStatus.PAID -> MaterialTheme.colorScheme.primaryContainer
            InvoiceStatus.CANCELLED -> MaterialTheme.colorScheme.errorContainer
        }
    ) {
        Text(status.name, modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp), style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
    }
}
