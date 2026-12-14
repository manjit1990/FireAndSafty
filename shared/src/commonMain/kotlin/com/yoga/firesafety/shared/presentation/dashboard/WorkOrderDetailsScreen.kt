package com.yoga.firesafety.shared.presentation.dashboard

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.*
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.yoga.firesafety.shared.domain.model.WorkOrder
import com.yoga.firesafety.shared.domain.model.WorkOrderNote
import com.yoga.firesafety.shared.domain.model.AssignedTechnician
import com.yoga.firesafety.shared.domain.model.WorkOrderStatus
import kotlinx.datetime.TimeZone
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Clock
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WorkOrderDetailsScreen(
    order: WorkOrder,
    onBackClick: () -> Unit,
    onStartVisit: () -> Unit,
    onCompleteVisit: () -> Unit,
    currentUserId: String,
    currentUserName: String,
    viewModel: WorkOrderViewModel,
    onChecklistClick: (String) -> Unit
) {
    val uriHandler = LocalUriHandler.current
    var selectedTab by remember { mutableStateOf(0) }
    val tabs = listOf("Visit", "Details", "Notes")

    Scaffold(
        topBar = {
            CenterAlignedTopAppBar(
                title = { Text("Visit details", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = Color(0xFF172B3A), fontSize = 17.sp) },
                navigationIcon = {
                    IconButton(onClick = onBackClick) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = Color(0xFF131A30))
                    }
                },
                colors = TopAppBarDefaults.centerAlignedTopAppBarColors(
                    containerColor = Color.White,
                    titleContentColor = Color(0xFF131A30)
                )
            )
        },
        containerColor = Color(0xFFF8F9FB)
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
        ) {
            // High-Fidelity Header Card
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 18.dp),
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White),
                elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
                border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFFE4EAF2))
            ) {
                Column(modifier = Modifier.padding(18.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Surface(color = Color(0xFF3B82F6).copy(alpha = 0.1f), shape = RoundedCornerShape(100.dp)) {
                            Row(modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Box(modifier = Modifier.size(6.dp).background(Color(0xFF3B82F6), CircleShape))
                                Text("Assigned", style = MaterialTheme.typography.labelSmall, color = Color(0xFF3B82F6), fontWeight = FontWeight.ExtraBold)
                            }
                        }
                        val displayType = when {
                            order.type.contains("MONTHLY", ignoreCase = true) -> "Monthly Inspection"
                            order.type.contains("ANNUAL", ignoreCase = true) -> "Annual Inspection"
                            else -> order.type.ifBlank { "Inspection" }.lowercase().replaceFirstChar { it.uppercase() }
                        }
                        Surface(color = Color(0xFFF1F5F9), shape = RoundedCornerShape(100.dp)) {
                            Row(modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                Icon(Icons.Default.CheckCircle, contentDescription = null, tint = Color(0xFF64748B), modifier = Modifier.size(12.dp))
                                Text(displayType, style = MaterialTheme.typography.labelSmall, color = Color(0xFF64748B), fontWeight = FontWeight.Bold)
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(18.dp))

                    Text(
                        text = "Visit for ${order.buildingName}",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF172B3A),
                        fontSize = 22.sp,
                        lineHeight = 28.sp,
                        maxLines = 2
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Default.LocationOn, contentDescription = null, tint = Color(0xFF94A3B8), modifier = Modifier.size(17.dp))
                        Text(
                            text = order.address,
                            modifier = Modifier.weight(1f),
                            style = MaterialTheme.typography.bodyMedium,
                            color = Color(0xFF64748B),
                            fontWeight = FontWeight.Medium,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    // Schedule Row (Dynamic Date & Time)
                    val scheduleText = formatVisitSchedule(order.scheduledAt, order.scheduledEnd)

                    Surface(
                        color = Color(0xFFF7F9FC),
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.fillMaxWidth().border(1.dp, Color(0xFFEBF0F6), RoundedCornerShape(16.dp))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 13.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Icon(Icons.Default.CalendarToday, contentDescription = null, tint = Color(0xFF3B82F6), modifier = Modifier.size(18.dp))
                            Text(
                                text = scheduleText,
                                modifier = Modifier.weight(1f),
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = Color(0xFF243746),
                                fontSize = 14.sp,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(18.dp))

                    // Row 1: Directions + Emergency Calls
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                        Surface(
                            onClick = {
                                val cleanAddress = order.address.replace("\n", " ").trim()
                                val encoded = cleanAddress.replace(" ", "+")
                                try {
                                    uriHandler.openUri("geo:0,0?q=$encoded")
                                } catch (e: Exception) {
                                    try {
                                        uriHandler.openUri("https://www.google.com/maps/dir/?api=1&destination=$encoded")
                                    } catch (_: Exception) {}
                                }
                            },
                            modifier = Modifier.weight(1f).height(48.dp),
                            shape = RoundedCornerShape(15.dp),
                            color = Color.White,
                            border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFFCBD5E1)),
                            shadowElevation = 1.dp
                        ) {
                            Row(modifier = Modifier.fillMaxSize(), horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.Navigation, contentDescription = null, tint = Color(0xFF334155), modifier = Modifier.size(17.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Directions", color = Color(0xFF172B3A), fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                            }
                        }

                        if (order.emergencyContacts.isNotEmpty()) {
                            order.emergencyContacts.forEach { contact ->
                                Surface(
                                    onClick = {
                                        try {
                                            uriHandler.openUri("tel:${contact.phoneNumber}")
                                        } catch (e: Exception) {}
                                    },
                                    modifier = Modifier.height(48.dp),
                                    shape = RoundedCornerShape(15.dp),
                                    color = Color.White,
                                    border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFFE2E8F0)),
                                    shadowElevation = 1.dp
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 13.dp),
                                        horizontalArrangement = Arrangement.Center,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(Icons.Default.Phone, contentDescription = "Call", tint = Color(0xFF475569), modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            text = contact.name.ifEmpty { "Call" },
                                            color = Color(0xFF334155),
                                            fontWeight = FontWeight.SemiBold,
                                            fontSize = 13.sp
                                        )
                                    }
                                }
                            }
                        } else {
                            Surface(
                                onClick = {
                                    order.technicianPhoneNumber?.let { phone ->
                                        try {
                                            uriHandler.openUri("tel:$phone")
                                        } catch (e: Exception) {}
                                    }
                                },
                                modifier = Modifier.size(48.dp),
                                shape = RoundedCornerShape(15.dp),
                                color = Color.White,
                                border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFFE2E8F0)),
                                shadowElevation = 1.dp
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(Icons.Default.PhoneEnabled, contentDescription = "Call technician", tint = Color(0xFF475569), modifier = Modifier.size(18.dp))
                                }
                            }
                        }
                    }
                }
            }

            // Start Visit Confirmation Popup Dialog
            var showStartVisitDialog by remember { mutableStateOf(false) }

            if (showStartVisitDialog) {
                StartVisitConfirmationDialog(
                    buildingName = order.buildingName,
                    technicianName = order.technicianName ?: currentUserName,
                    onConfirm = {
                        showStartVisitDialog = false
                        onStartVisit()
                    },
                    onDismiss = { showStartVisitDialog = false }
                )
            }

            // Start Visit vs Complete Visit Action Bar (Dynamic based on visit state)
            if (order.status != WorkOrderStatus.COMPLETED) {
                val isStarted = order.status.name == "STARTED" || order.status.name == "IN_PROGRESS" || order.status.name == "LIVE"
                    Box(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 10.dp)
                ) {
                    if (!isStarted) {
                        Surface(
                            onClick = { showStartVisitDialog = true },
                            modifier = Modifier.fillMaxWidth().height(56.dp),
                            shape = RoundedCornerShape(16.dp),
                            color = Color(0xFF2563EB),
                            shadowElevation = 1.dp
                        ) {
                            Row(modifier = Modifier.fillMaxSize(), horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.PlayArrow, contentDescription = null, tint = Color.White, modifier = Modifier.size(19.dp))
                                Spacer(modifier = Modifier.width(10.dp))
                                Text("Start Visit", fontWeight = FontWeight.SemiBold, color = Color.White, fontSize = 15.sp)
                            }
                        }
                    } else {
                        Surface(
                            onClick = onCompleteVisit,
                            modifier = Modifier.fillMaxWidth().height(56.dp),
                            shape = RoundedCornerShape(16.dp),
                            color = Color(0xFF10B981),
                            shadowElevation = 2.dp
                        ) {
                            Row(modifier = Modifier.fillMaxSize(), horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.CheckCircleOutline, contentDescription = null, tint = Color.White, modifier = Modifier.size(20.dp))
                                Spacer(modifier = Modifier.width(10.dp))
                                Text("Complete Visit", fontWeight = FontWeight.Black, color = Color.White, fontSize = 15.sp, letterSpacing = 0.5.sp)
                            }
                        }
                    }
                }
            }

            // Simple text tabs with a clear, persistent selection indicator.
            Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp)) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(22.dp)) {
                    tabs.forEachIndexed { index, title ->
                        val isSelected = selectedTab == index
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .clickable { selectedTab = index }
                                .height(48.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = title,
                                color = if (isSelected) Color(0xFF2563EB) else Color(0xFF94A3B8),
                                fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                                style = MaterialTheme.typography.bodyMedium,
                                fontSize = 14.sp,
                                modifier = Modifier.padding(top = 7.dp)
                            )
                            Box(
                                modifier = Modifier
                                    .width(if (isSelected) 42.dp else 1.dp)
                                    .height(2.dp)
                                    .background(if (isSelected) Color(0xFF2563EB) else Color.Transparent, RoundedCornerShape(2.dp))
                            )
                        }
                    }
                }
                HorizontalDivider(color = Color(0xFFE2E8F0))
            }

            Column(modifier = Modifier.padding(horizontal = 20.dp, vertical = 12.dp)) {
                when (selectedTab) {
                    0 -> {
                        Column(verticalArrangement = Arrangement.spacedBy(20.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("Instructions", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Black, color = Color(0xFF131A30))
                                Text("Standard Operating Proc.", style = MaterialTheme.typography.labelSmall, color = Color(0xFF64748B), fontWeight = FontWeight.Bold)
                            }

                            Surface(
                                color = Color(0xFFF1F5F9).copy(alpha = 0.4f),
                                shape = RoundedCornerShape(20.dp),
                                border = androidx.compose.foundation.BorderStroke(1.dp, Color.Black.copy(alpha = 0.04f))
                            ) {
                                Row(modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Min)) {
                                    // Blue vertical bar
                                    Box(modifier = Modifier.width(5.dp).fillMaxHeight().background(Color(0xFF3B82F6), RoundedCornerShape(100.dp)))

                                    Column(modifier = Modifier.padding(16.dp)) {
                                        Text(
                                            text = order.siteInstructions?.takeIf { it.isNotBlank() }
                                                ?: "No site instructions provided.",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = Color(0xFF131A30).copy(alpha = 0.8f),
                                            lineHeight = 22.sp,
                                            fontWeight = FontWeight.Medium
                                        )
                                        Spacer(modifier = Modifier.height(14.dp))
                                        Surface(
                                            color = Color.White,
                                            shape = RoundedCornerShape(10.dp),
                                            border = androidx.compose.foundation.BorderStroke(1.dp, Color.Black.copy(alpha = 0.05f)),
                                            modifier = Modifier.width(180.dp)
                                        ) {
                                            Row(modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                                Icon(Icons.Default.VpnKey, contentDescription = null, tint = Color(0xFF131A30).copy(alpha = 0.3f), modifier = Modifier.size(18.dp))
                                                Column {
                                                    Text("Keybox Code:", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = Color.Black.copy(alpha = 0.4f), fontSize = 10.sp)
                                                    Text(
                                                        order.keyboxCode?.takeIf { it.isNotBlank() } ?: "Not provided",
                                                        style = MaterialTheme.typography.bodyMedium,
                                                        fontWeight = FontWeight.Black,
                                                        color = Color.Black
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }

                            // Checklists Section (Matches exact user screenshot & dynamically shows filled state)
                            fun isValidPersonName(name: String?): Boolean {
                                if (name.isNullOrBlank()) return false
                                val lower = name.lowercase().trim()
                                return lower.length > 2 && !lower.contains("hi") && !lower.contains("dsf") && !lower.contains("test") && !lower.contains("abc")
                            }

                            val isAnnual = order.type.contains("ANNUAL", ignoreCase = true)
                            val isDeficiencyFilled = order.completionQuestions["form_deficiency_saved"] == "true" || order.completionQuestions.containsKey("deficiency_techName")
                            val deficiencyBy = order.completionQuestions["deficiency_techName"]?.takeIf { isValidPersonName(it) } ?: order.completionQuestions["deficiency_inspectorName"]?.takeIf { isValidPersonName(it) }
                            val deficiencySubtitle = if (isDeficiencyFilled) "Completed${if (!deficiencyBy.isNullOrBlank()) " (${deficiencyBy.removePrefix("A - ").removePrefix("A-").trim()})" else ""}" else "Not filled"

                            val isMonthlyFilled = order.completionQuestions["form_monthly_saved"] == "true" || order.completionQuestions.containsKey("monthly_inspectorName")
                            val monthlyBy = order.completionQuestions["monthly_inspectorName"]?.takeIf { isValidPersonName(it) }
                            val monthlySubtitle = if (isMonthlyFilled) "Completed${if (!monthlyBy.isNullOrBlank()) " (${monthlyBy.removePrefix("A - ").removePrefix("A-").trim()})" else ""}" else "Not filled"

                            val isAnnualFilled = order.completionQuestions["form_annual_saved"] == "true" || order.completionQuestions.containsKey("annual_inspectorName")
                            val annualBy = order.completionQuestions["annual_inspectorName"]?.takeIf { isValidPersonName(it) }
                            val annualSubtitle = if (isAnnualFilled) "Completed${if (!annualBy.isNullOrBlank()) " (${annualBy.removePrefix("A - ").removePrefix("A-").trim()})" else ""}" else "Not filled"

                            Column {
                                Text("Checklists", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Black, color = Color(0xFF131A30))
                                Spacer(modifier = Modifier.height(8.dp))

                                Surface(
                                    color = Color.White,
                                    shape = RoundedCornerShape(16.dp),
                                    border = androidx.compose.foundation.BorderStroke(1.dp, Color.Black.copy(alpha = 0.05f))
                                ) {
                                    Column {
                                        if (isAnnual) {
                                            MockupChecklistItem(
                                                title = "Annual Fire Protection System Testing & Inspection",
                                                subtitle = annualSubtitle,
                                                onClick = { onChecklistClick("annual") }
                                            )
                                            HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp), color = Color.Black.copy(alpha = 0.05f))
                                            MockupChecklistItem(
                                                title = "Monthly Deficiency Report",
                                                subtitle = deficiencySubtitle,
                                                hasSync = false,
                                                onClick = { onChecklistClick("deficiency") }
                                            )
                                        } else {
                                            MockupChecklistItem(
                                                title = "Monthly Deficiency Report",
                                                subtitle = deficiencySubtitle,
                                                hasSync = false,
                                                onClick = { onChecklistClick("deficiency") }
                                            )
                                            HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp), color = Color.Black.copy(alpha = 0.05f))
                                            MockupChecklistItem(
                                                title = "Monthly Fire Alarm, Sprinkler, Extinguisher, Emergency Lighting Testing & Inspection",
                                                subtitle = monthlySubtitle,
                                                onClick = { onChecklistClick("monthly") }
                                            )
                                        }
                                    }
                                }
                            }

                            // Product / Service & Line Items Section
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text("Product / Service", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, color = Color(0xFF64748B))
                                Text("Line items", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Black, color = Color(0xFF131A30))

                                Surface(
                                    color = Color.White,
                                    shape = RoundedCornerShape(16.dp),
                                    border = androidx.compose.foundation.BorderStroke(1.dp, Color.Black.copy(alpha = 0.05f)),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier.padding(16.dp).fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.Top
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = order.type.replace('_', ' ').lowercase().replaceFirstChar { it.uppercase() },
                                                style = MaterialTheme.typography.titleSmall,
                                                fontWeight = FontWeight.Black,
                                                color = Color(0xFF131A30)
                                            )
                                            Spacer(modifier = Modifier.height(4.dp))
                                            Text(
                                                text = order.dispatcherNotes?.takeIf { it.isNotBlank() }
                                                    ?: "No service details provided.",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = Color(0xFF64748B),
                                                lineHeight = 18.sp
                                            )
                                        }
                                        Spacer(modifier = Modifier.width(12.dp))
                                        Text("× 1", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold, color = Color(0xFF64748B))
                                    }
                                }
                            }

                            // Schedule Section
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text("Schedule", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, color = Color(0xFF64748B))

                                Surface(
                                    color = Color.White,
                                    shape = RoundedCornerShape(16.dp),
                                    border = androidx.compose.foundation.BorderStroke(1.dp, Color.Black.copy(alpha = 0.05f)),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier.padding(16.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(Icons.Default.CalendarToday, contentDescription = null, tint = Color(0xFF131A30), modifier = Modifier.size(20.dp))
                                        Spacer(modifier = Modifier.width(12.dp))
                                        Text(
                                            text = formatWorkOrderDateTimeRange(order.scheduledAt, order.scheduledEnd),
                                            style = MaterialTheme.typography.bodyLarge,
                                            fontWeight = FontWeight.Black,
                                            color = Color(0xFF131A30)
                                        )
                                    }
                                }
                            }

                            // Team Section (With Call Option)
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text("Team", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, color = Color(0xFF64748B))

                                Surface(
                                    color = Color.White,
                                    shape = RoundedCornerShape(16.dp),
                                    border = androidx.compose.foundation.BorderStroke(1.dp, Color.Black.copy(alpha = 0.05f)),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                        val assignedList = order.assignedTechnicians.ifEmpty {
                                            order.technicianName?.takeIf { it.isNotBlank() }?.let { name ->
                                                listOf(
                                                    AssignedTechnician(
                                                        id = order.technicianId.orEmpty(),
                                                        name = name,
                                                        phoneNumber = order.technicianPhoneNumber.orEmpty()
                                                    )
                                                )
                                            }.orEmpty()
                                        }

                                        if (assignedList.isEmpty()) {
                                            Text("No technician assigned yet.", color = Color(0xFF64748B), style = MaterialTheme.typography.bodyMedium)
                                        }

                                        assignedList.forEach { tech ->
                                            val cleanName = tech.name.removePrefix("A - ").removePrefix("A-").trim()
                                            val phone = tech.phoneNumber.ifBlank { order.technicianPhoneNumber.orEmpty() }

                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Row(verticalAlignment = Alignment.CenterVertically) {
                                                    Icon(Icons.Default.Group, contentDescription = null, tint = Color(0xFF64748B), modifier = Modifier.size(20.dp))
                                                    Spacer(modifier = Modifier.width(12.dp))
                                                    Text("A - $cleanName", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold, color = Color(0xFF131A30))
                                                }

                                                if (phone.isNotBlank()) {
                                                    Surface(
                                                        onClick = { runCatching { uriHandler.openUri("tel:$phone") } },
                                                        shape = CircleShape,
                                                        color = Color(0xFF10B981).copy(alpha = 0.1f),
                                                        modifier = Modifier.size(36.dp)
                                                    ) {
                                                        Box(contentAlignment = Alignment.Center) {
                                                            Icon(
                                                                imageVector = Icons.Default.Phone,
                                                                contentDescription = "Call $cleanName",
                                                                tint = Color(0xFF10B981),
                                                                modifier = Modifier.size(18.dp)
                                                            )
                                                        }
                                                    }
                                                } else {
                                                    Text("Phone not provided", color = Color(0xFF64748B), style = MaterialTheme.typography.labelSmall)
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                    1 -> DetailsTabContent(order)
                    2 -> NotesTabContent(order, viewModel, currentUserId, currentUserName)
                }
                Spacer(modifier = Modifier.height(100.dp))
            }
        }
    }
}

@Composable
fun MockupChecklistItem(title: String, subtitle: String, hasSync: Boolean = false, onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        color = Color.Transparent,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.bodyMedium, color = Color(0xFF131A30), fontWeight = FontWeight.Black, fontSize = 15.sp)
                Text(subtitle, style = MaterialTheme.typography.labelSmall, color = Color(0xFF131A30).copy(alpha = 0.4f), fontWeight = FontWeight.Bold)
            }
            if (hasSync) {
                Icon(Icons.Default.Sync, contentDescription = null, tint = Color(0xFF131A30).copy(alpha = 0.3f), modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(12.dp))
            }
            Icon(Icons.Default.ChevronRight, contentDescription = null, tint = Color(0xFF131A30).copy(alpha = 0.2f), modifier = Modifier.size(20.dp))
        }
    }
}

@Composable
fun DetailsTabContent(order: WorkOrder) {
    val assignedTeam = order.assignedTechnicians.ifEmpty {
        order.technicianName?.takeIf { it.isNotBlank() }?.let { name ->
            listOf(
                AssignedTechnician(
                    id = order.technicianId.orEmpty(),
                    name = name,
                    phoneNumber = order.technicianPhoneNumber.orEmpty()
                )
            )
        }.orEmpty()
    }
    val assignedBy = order.assignedByName?.takeIf { it.isNotBlank() } ?: "Not recorded"

    Surface(
        color = Color.White,
        shape = RoundedCornerShape(24.dp),
        border = androidx.compose.foundation.BorderStroke(1.dp, Color.Black.copy(alpha = 0.05f)),
        shadowElevation = 1.dp,
        modifier = Modifier.padding(bottom = 100.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            AssignedTeamInfoRow(assignedTeam)
            LuxuryInfoRow(
                Icons.Default.CalendarToday,
                "Assigned On",
                order.assignedAt?.takeIf { it.isNotBlank() }?.let(::formatNoteTimestamp) ?: "Not recorded"
            )
            LuxuryInfoRow(Icons.Default.Person, "Assigned By", assignedBy)
            LuxuryInfoRow(Icons.Default.Flag, "Priority Level", order.priority)
            LuxuryInfoRow(Icons.Default.ConfirmationNumber, "Work Order ID", "#${order.id.take(8)}")
            if (order.status == WorkOrderStatus.COMPLETED) {
                LuxuryInfoRow(
                    Icons.Default.CheckCircle,
                    "Completed On",
                    order.completedAt?.takeIf { it.isNotBlank() }?.let(::formatNoteTimestamp) ?: "Not recorded"
                )
            }
        }
    }
}

@Composable
private fun AssignedTeamInfoRow(technicians: List<AssignedTechnician>) {
    val uriHandler = LocalUriHandler.current
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp),
        verticalAlignment = Alignment.Top
    ) {
        Surface(
            modifier = Modifier.size(36.dp),
            shape = RoundedCornerShape(10.dp),
            color = Color(0xFFEFF6FF)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(Icons.Default.Group, contentDescription = null, modifier = Modifier.size(18.dp), tint = Color(0xFF2563EB))
            }
        }
        Spacer(modifier = Modifier.width(16.dp))
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Assigned Team", style = MaterialTheme.typography.labelSmall, color = Color(0xFF64748B), fontWeight = FontWeight.SemiBold)
            if (technicians.isEmpty()) {
                Text("Unassigned", style = MaterialTheme.typography.bodyLarge, color = Color(0xFF172B3A), fontWeight = FontWeight.Bold)
            } else {
                technicians.forEach { technician ->
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            technician.name.ifBlank { "Technician" },
                            modifier = Modifier.weight(1f),
                            style = MaterialTheme.typography.bodyLarge,
                            color = Color(0xFF172B3A),
                            fontWeight = FontWeight.Bold
                        )
                        if (technician.phoneNumber.isNotBlank()) {
                            IconButton(
                                onClick = { runCatching { uriHandler.openUri("tel:${technician.phoneNumber}") } },
                                modifier = Modifier.size(34.dp)
                            ) {
                                Icon(
                                    Icons.Default.Phone,
                                    contentDescription = "Call ${technician.name}",
                                    tint = Color(0xFF2563EB),
                                    modifier = Modifier.size(17.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun LuxuryInfoRow(icon: androidx.compose.ui.graphics.vector.ImageVector, label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Surface(
            modifier = Modifier.size(36.dp),
            shape = RoundedCornerShape(10.dp),
            color = Color.Black.copy(alpha = 0.03f)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(icon, contentDescription = null, modifier = Modifier.size(18.dp), tint = Color(0xFF131A30).copy(alpha = 0.4f))
            }
        }
        Spacer(modifier = Modifier.width(16.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(label, style = MaterialTheme.typography.labelSmall, color = Color(0xFF64748B), fontWeight = FontWeight.SemiBold)
            Text(value, style = MaterialTheme.typography.bodyLarge, color = Color(0xFF172B3A), fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
fun NotesTabContent(
    order: WorkOrder,
    viewModel: WorkOrderViewModel,
    currentUserId: String,
    currentUserName: String
) {
    val notesFlow = remember(order.id, viewModel) { viewModel.getWorkOrderNotes(order.id) }
    val notes by notesFlow.collectAsState(initial = emptyList())
    val legacyNotes = remember(order.id, order.dispatcherNotes, order.technicianNotes, order.completionNotes, order.completionPhotos) {
        listOfNotNull(
            order.dispatcherNotes?.takeIf { it.isNotBlank() }?.let {
                WorkOrderNote(
                    id = "legacy_dispatcher",
                    authorId = order.assignedById.orEmpty(),
                    authorName = order.assignedByName ?: "Dispatcher",
                    createdAt = order.assignedAt.orEmpty(),
                    text = it
                )
            },
            order.technicianNotes?.takeIf { it.isNotBlank() }?.let {
                WorkOrderNote(
                    id = "legacy_technician",
                    authorId = order.technicianId.orEmpty(),
                    authorName = order.technicianName ?: "Technician",
                    createdAt = order.assignedAt.orEmpty(),
                    text = it
                )
            },
            if (!order.completionNotes.isNullOrBlank() || order.completionPhotos.isNotEmpty()) {
                WorkOrderNote(
                    id = "legacy_completion",
                    authorId = order.technicianId.orEmpty(),
                    authorName = order.technicianName ?: "Technician",
                    createdAt = order.completedAt.orEmpty(),
                    text = order.completionNotes.orEmpty(),
                    photos = order.completionPhotos,
                    videos = order.completionVideos
                )
            } else null
        )
    }
    val displayedNotes = (notes + legacyNotes.filterNot { old -> notes.any { it.id == old.id } })
        .sortedByDescending { it.updatedAt ?: it.createdAt }
    var isEditorOpen by remember(order.id) { mutableStateOf(false) }
    var editingNote by remember(order.id) { mutableStateOf<WorkOrderNote?>(null) }
    var draftText by remember(order.id) { mutableStateOf("") }
    var draftMedia by remember(order.id) { mutableStateOf(emptyList<MediaItem>()) }
    var isSaving by remember(order.id) { mutableStateOf(false) }
    var saveError by remember(order.id) { mutableStateOf<String?>(null) }
    var showVideoSourceDialog by remember(order.id) { mutableStateOf(false) }
    val mediaPicker = rememberMediaPicker(MediaUploadTarget.WorkOrder(order.id)) { selected ->
        draftMedia = draftMedia + selected
    }

    fun openNewNote() {
        editingNote = null
        draftText = ""
        draftMedia = emptyList()
        saveError = null
        isEditorOpen = true
    }

    fun openEditor(note: WorkOrderNote?) {
        editingNote = note
        draftText = note?.text.orEmpty()
        draftMedia = note?.photos.orEmpty().map { MediaItem(it, MediaType.PHOTO) } +
            note?.videos.orEmpty().map { MediaItem(it, MediaType.VIDEO) }
        saveError = null
        isEditorOpen = true
    }

    if (isEditorOpen) {
        Dialog(
            onDismissRequest = { if (!isSaving) isEditorOpen = false },
            properties = DialogProperties(usePlatformDefaultWidth = false)
        ) {
            Surface(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp).widthIn(max = 520.dp),
                shape = RoundedCornerShape(24.dp),
                color = Color.White,
                shadowElevation = 18.dp
            ) {
                Column(modifier = Modifier.fillMaxWidth().heightIn(max = 680.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(start = 20.dp, top = 18.dp, end = 12.dp, bottom = 16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(shape = RoundedCornerShape(14.dp), color = Color(0xFFEAF3F2)) {
                            Icon(
                                if (editingNote == null) Icons.Default.Add else Icons.Default.Edit,
                                contentDescription = null,
                                tint = Color(0xFF1B6B61),
                                modifier = Modifier.padding(12.dp).size(22.dp)
                            )
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                if (editingNote == null) "Add a work note" else "Update work note",
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF172B3A)
                            )
                            Text(
                                if (editingNote == null) "Share an update with your team" else "Keep the team informed",
                                style = MaterialTheme.typography.bodySmall,
                                color = Color(0xFF64748B)
                            )
                        }
                        IconButton(onClick = { if (!isSaving) isEditorOpen = false }, enabled = !isSaving) {
                            Icon(Icons.Default.Close, contentDescription = "Close note editor", tint = Color(0xFF64748B))
                        }
                    }
                    HorizontalDivider(color = Color(0xFFE8EDF2))

                    Column(
                        modifier = Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState())
                            .padding(horizontal = 20.dp, vertical = 18.dp),
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(14.dp),
                            color = Color(0xFFF4F7FA)
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Default.LocationOn, contentDescription = null, tint = Color(0xFF3973A8))
                                Spacer(Modifier.width(10.dp))
                                Column {
                                    Text(order.buildingName, fontWeight = FontWeight.SemiBold, color = Color(0xFF243746))
                                    Text(order.address, style = MaterialTheme.typography.bodySmall, color = Color(0xFF64748B), maxLines = 1)
                                }
                            }
                        }

                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("Note", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold, color = Color(0xFF334155))
                            OutlinedTextField(
                                value = draftText,
                                onValueChange = { draftText = it },
                                modifier = Modifier.fillMaxWidth().heightIn(min = 112.dp),
                                enabled = !isSaving,
                                placeholder = { Text("Describe what you observed or completed…", color = Color(0xFF94A3B8)) },
                                shape = RoundedCornerShape(14.dp),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = Color(0xFF1B6B61),
                                    unfocusedBorderColor = Color(0xFFD8E1E8),
                                    focusedContainerColor = Color.White,
                                    unfocusedContainerColor = Color.White,
                                    focusedTextColor = Color(0xFF172B3A),
                                    unfocusedTextColor = Color(0xFF172B3A),
                                    cursorColor = Color(0xFF1B6B61)
                                )
                            )
                        }

                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text("Attachments", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold, color = Color(0xFF334155))
                                Spacer(Modifier.weight(1f))
                                Text("${draftMedia.size} added", style = MaterialTheme.typography.labelSmall, color = Color(0xFF64748B))
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                OutlinedButton(
                                    onClick = { if (!isSaving) mediaPicker.pickPhoto(false) },
                                    enabled = !isSaving,
                                    modifier = Modifier.weight(1f).height(44.dp),
                                    shape = RoundedCornerShape(12.dp),
                                    border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFFD8E1E8)),
                                    contentPadding = PaddingValues(horizontal = 8.dp)
                                ) {
                                    Icon(Icons.Default.PhotoCamera, contentDescription = null, modifier = Modifier.size(18.dp), tint = Color(0xFF1B6B61))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Photo", color = Color(0xFF334155), maxLines = 1)
                                }
                                OutlinedButton(
                                    onClick = { if (!isSaving) showVideoSourceDialog = true },
                                    enabled = !isSaving,
                                    modifier = Modifier.weight(1f).height(44.dp),
                                    shape = RoundedCornerShape(12.dp),
                                    border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFFD8E1E8)),
                                    contentPadding = PaddingValues(horizontal = 8.dp)
                                ) {
                                    Icon(Icons.Default.Videocam, contentDescription = null, modifier = Modifier.size(18.dp), tint = Color(0xFF1B6B61))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Video", color = Color(0xFF334155), maxLines = 1)
                                }
                                IconButton(
                                    onClick = { if (!isSaving) mediaPicker.pickPhoto(true) },
                                    enabled = !isSaving,
                                    modifier = Modifier.size(44.dp).border(1.dp, Color(0xFFD8E1E8), RoundedCornerShape(12.dp))
                                ) {
                                    Icon(Icons.Default.CameraAlt, contentDescription = "Take photo", tint = Color(0xFF1B6B61))
                                }
                            }
                            if (draftMedia.isNotEmpty()) {
                                androidx.compose.foundation.lazy.LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                    items(draftMedia.size) { index ->
                                        NoteMediaTile(
                                            item = draftMedia[index],
                                            onRemove = { draftMedia = draftMedia.filterIndexed { mediaIndex, _ -> mediaIndex != index } },
                                            enabled = !isSaving
                                        )
                                    }
                                }
                            }
                        }

                        saveError?.let { error ->
                            Surface(color = Color(0xFFFFF1F2), shape = RoundedCornerShape(12.dp)) {
                                Text(error, modifier = Modifier.padding(12.dp), color = Color(0xFFB42318), style = MaterialTheme.typography.bodySmall)
                            }
                        }
                    }

                    HorizontalDivider(color = Color(0xFFE8EDF2))
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 14.dp),
                        horizontalArrangement = Arrangement.End,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        TextButton(onClick = { if (!isSaving) isEditorOpen = false }, enabled = !isSaving) {
                            Text("Cancel", color = Color(0xFF64748B), fontWeight = FontWeight.SemiBold)
                        }
                        Spacer(Modifier.width(8.dp))
                        Button(
                            enabled = !isSaving && (draftText.isNotBlank() || draftMedia.isNotEmpty()),
                            onClick = {
                                val now = Clock.System.now().toString()
                                val previous = editingNote
                                val note = WorkOrderNote(
                                    id = previous?.id ?: "${Clock.System.now().toEpochMilliseconds()}-${currentUserId.takeLast(6)}",
                                    authorId = previous?.authorId?.ifBlank { currentUserId } ?: currentUserId,
                                    authorName = previous?.authorName?.ifBlank { currentUserName } ?: currentUserName,
                                    createdAt = previous?.createdAt?.ifBlank { now } ?: now,
                                    updatedAt = if (previous == null) null else now,
                                    updatedByName = if (previous == null) null else currentUserName,
                                    text = draftText.trim(),
                                    photos = draftMedia.filter { it.type == MediaType.PHOTO }.map { it.uri },
                                    videos = draftMedia.filter { it.type == MediaType.VIDEO }.map { it.uri }
                                )
                                isSaving = true
                                saveError = null
                                isEditorOpen = false
                                viewModel.saveWorkOrderNote(order.id, note) { error ->
                                    isSaving = false
                                    if (error != null) {
                                        editingNote = note
                                        draftText = note.text
                                        draftMedia = note.photos.map { MediaItem(it, MediaType.PHOTO) } +
                                            note.videos.map { MediaItem(it, MediaType.VIDEO) }
                                        saveError = error
                                        isEditorOpen = true
                                    }
                                }
                            },
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF1B6B61)),
                            contentPadding = PaddingValues(horizontal = 18.dp, vertical = 10.dp)
                        ) {
                            if (isSaving) {
                                CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = Color.White)
                                Spacer(Modifier.width(8.dp))
                                Text("Saving…")
                            } else {
                                Text(if (editingNote == null) "Save note" else "Update note", fontWeight = FontWeight.SemiBold)
                            }
                        }
                    }
                }
            }
        }
    }

    if (showVideoSourceDialog) {
        AlertDialog(
            onDismissRequest = { showVideoSourceDialog = false },
            title = { Text("Add a video", fontWeight = FontWeight.Bold) },
            text = { Text("Record a video now or choose one from your gallery.") },
            confirmButton = {
                TextButton(onClick = {
                    showVideoSourceDialog = false
                    mediaPicker.pickVideo(true)
                }) { Text("Record video") }
            },
            dismissButton = {
                TextButton(onClick = {
                    showVideoSourceDialog = false
                    mediaPicker.pickVideo(false)
                }) { Text("Choose video") }
            },
            shape = RoundedCornerShape(20.dp),
            containerColor = Color.White
        )
    }

    Column(verticalArrangement = Arrangement.spacedBy(18.dp)) {
        Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text("Field notes", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = Color(0xFF172B3A))
                    Text("Updates and media from the visit", style = MaterialTheme.typography.bodySmall, color = Color(0xFF64748B), fontSize = 12.sp)
                }
                Text(
                    "${displayedNotes.size} ${if (displayedNotes.size == 1) "note" else "notes"}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color(0xFF64748B),
                    fontWeight = FontWeight.Medium
                )
            }
            if (isSaving) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp, color = Color(0xFF1B6B61))
                    Spacer(Modifier.width(8.dp))
                    Text("Saving note…", style = MaterialTheme.typography.bodySmall, color = Color(0xFF526A75))
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Button(
                    onClick = { if (!isSaving) openNewNote() },
                    enabled = !isSaving,
                    modifier = Modifier.weight(1f).height(52.dp),
                    shape = RoundedCornerShape(15.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color(0xFFEFF6FF),
                        contentColor = Color(0xFF2563EB),
                        disabledContainerColor = Color(0xFFF1F5F9),
                        disabledContentColor = Color(0xFF94A3B8)
                    ),
                    border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFFBFDBFE)),
                    contentPadding = PaddingValues(horizontal = 16.dp)
                ) {
                    Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Add note", fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                }
                OutlinedButton(
                    onClick = {
                        if (!isSaving) {
                            openNewNote()
                            mediaPicker.pickPhoto(true)
                        }
                    },
                    enabled = !isSaving,
                    modifier = Modifier.size(52.dp),
                    contentPadding = PaddingValues(0.dp),
                    shape = RoundedCornerShape(15.dp),
                    border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFFE2E8F0)),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = Color(0xFF475569))
                ) {
                    Icon(Icons.Default.PhotoCamera, contentDescription = "Take note photo", modifier = Modifier.size(20.dp))
                }
            }

            if (displayedNotes.isEmpty()) {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp),
                    color = Color.White,
                    border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFFE8EDF2))
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Surface(shape = CircleShape, color = Color(0xFFEFF6FF)) {
                            Icon(Icons.Default.Description, contentDescription = null, tint = Color(0xFF2563EB), modifier = Modifier.padding(10.dp).size(20.dp))
                        }
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text("No notes yet", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold, color = Color(0xFF243746))
                            Text("Add a note or photo to keep your team informed.", style = MaterialTheme.typography.bodySmall, color = Color(0xFF64748B))
                        }
                    }
                }
            } else {
                displayedNotes.forEach { note ->
                    WorkOrderNoteCard(note = note, onEdit = { if (!isSaving) openEditor(note) })
                }
            }
        }

    }
}

@Composable
private fun WorkOrderNoteCard(note: WorkOrderNote, onEdit: () -> Unit) {
    val uriHandler = LocalUriHandler.current
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFFE2EAF3)),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                val author = note.authorName.removePrefix("A - ").ifBlank { "Team Member" }
                val initials = author.split(" ").filter { it.isNotBlank() }.take(2).joinToString("") { it.first().uppercase() }
                Surface(modifier = Modifier.size(42.dp), shape = CircleShape, color = Color(0xFFEFF6FF)) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(initials.ifBlank { "TM" }, style = MaterialTheme.typography.labelLarge, color = Color(0xFF2563EB), fontWeight = FontWeight.Bold)
                    }
                }
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text("A - $author", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = Color(0xFF172B3A), maxLines = 1, overflow = TextOverflow.Ellipsis)
                    val updatedAt = note.updatedAt ?: note.createdAt
                    val isEdited = !note.updatedAt.isNullOrBlank()
                    val updatedBy = (note.updatedByName ?: note.authorName)
                        .removePrefix("A - ")
                        .ifBlank { "Team Member" }
                    Text(
                        "${if (isEdited) "Updated" else "Added"} ${formatNoteTimestamp(updatedAt)} by $updatedBy",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color(0xFF64748B),
                        lineHeight = 17.sp,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                IconButton(onClick = onEdit, modifier = Modifier.size(36.dp)) {
                    Icon(Icons.Default.Edit, contentDescription = "Edit note", tint = Color(0xFF94A3B8), modifier = Modifier.size(17.dp))
                }
            }
            if (note.text.isNotBlank()) {
                Text(note.text, style = MaterialTheme.typography.bodyLarge, color = Color(0xFF334155), lineHeight = 25.sp)
            }
            val attachments = remember(note.photos, note.videos) {
                note.photos.map { MediaItem(it, MediaType.PHOTO) } + note.videos.map { MediaItem(it, MediaType.VIDEO) }
            }
            if (attachments.isNotEmpty()) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    attachments.forEach { item ->
                        WorkOrderAttachmentCard(
                            item = item,
                            onClick = if (item.type == MediaType.VIDEO) {
                                { runCatching { uriHandler.openUri(item.uri) } }
                            } else null
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun WorkOrderAttachmentCard(item: MediaItem, onClick: (() -> Unit)?) {
    val shape = RoundedCornerShape(16.dp)
    Surface(
        modifier = Modifier.fillMaxWidth().then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier),
        shape = shape,
        color = Color(0xFFF8FAFC),
        border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFFE2E8F0))
    ) {
        Column {
            Box(
                modifier = Modifier.fillMaxWidth().height(120.dp).clip(RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp)),
                contentAlignment = Alignment.Center
            ) {
                if (item.type == MediaType.PHOTO) {
                    if (item.thumbnail != null) {
                        androidx.compose.foundation.Image(
                            bitmap = item.thumbnail,
                            contentDescription = "Note photo attachment",
                            contentScale = androidx.compose.ui.layout.ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    } else {
                        RemoteOrLocalImage(
                            url = item.uri,
                            contentDescription = "Note photo attachment",
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                } else {
                    Box(modifier = Modifier.fillMaxSize().background(Color(0xFF1E293B)))
                    Icon(Icons.Default.PlayCircle, contentDescription = "Play video attachment", tint = Color.White, modifier = Modifier.size(48.dp))
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        if (item.type == MediaType.VIDEO) "Video attachment" else "Photo attachment",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = Color(0xFF243746),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        if (item.type == MediaType.VIDEO) "Video" else "Image",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color(0xFF64748B)
                    )
                }
                Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null, tint = Color(0xFF94A3B8), modifier = Modifier.size(20.dp))
            }
        }
    }
}

@Composable
private fun NoteMediaTile(
    item: MediaItem,
    onRemove: (() -> Unit)? = null,
    enabled: Boolean = true,
    onClick: (() -> Unit)? = null
) {
    Box {
        Surface(
            modifier = Modifier.size(width = 82.dp, height = 72.dp).then(
                if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier
            ),
            shape = RoundedCornerShape(10.dp),
            color = if (item.type == MediaType.VIDEO) Color(0xFF1E293B) else Color(0xFFE2E8F0)
        ) {
            if (item.type == MediaType.PHOTO && item.thumbnail != null) {
                androidx.compose.foundation.Image(
                    bitmap = item.thumbnail,
                    contentDescription = "Note photo",
                    contentScale = androidx.compose.ui.layout.ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            } else if (item.type == MediaType.PHOTO) {
                RemoteOrLocalImage(url = item.uri, contentDescription = "Note photo", modifier = Modifier.fillMaxSize())
            } else {
                Column(
                    modifier = Modifier.fillMaxSize().padding(6.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Icon(Icons.Default.PlayCircle, contentDescription = "Video attachment", tint = Color.White, modifier = Modifier.size(28.dp))
                    Text("VIDEO", style = MaterialTheme.typography.labelSmall, color = Color.White, fontWeight = FontWeight.Bold)
                }
            }
        }
        if (onRemove != null) {
            IconButton(
                onClick = onRemove,
                enabled = enabled,
                modifier = Modifier.align(Alignment.TopEnd).offset(x = 6.dp, y = (-6).dp).size(24.dp)
                    .background(Color.White, CircleShape).border(1.dp, Color(0xFFE2E8F0), CircleShape)
            ) {
                Icon(Icons.Default.Close, contentDescription = "Remove attachment", tint = Color(0xFF64748B), modifier = Modifier.size(14.dp))
            }
        }
    }
}

private fun formatVisitSchedule(startValue: String?, endValue: String?): String {
    val start = startValue?.takeIf { it.isNotBlank() }?.let { value ->
        runCatching { LocalDateTime.parse(value.take(19)) }.getOrNull()
    } ?: return "Schedule not set"
    val end = endValue?.takeIf { it.isNotBlank() }?.let { value ->
        runCatching { LocalDateTime.parse(value.take(19)) }.getOrNull()
    }
    val months = listOf("Jan", "Feb", "Mar", "Apr", "May", "Jun", "Jul", "Aug", "Sep", "Oct", "Nov", "Dec")
    fun dateLabel(value: LocalDateTime): String = "${months[value.monthNumber - 1]} ${value.day}, ${value.year}"
    fun timeLabel(value: LocalDateTime): String {
        val hour = when {
            value.hour == 0 -> 12
            value.hour > 12 -> value.hour - 12
            else -> value.hour
        }
        val amPm = if (value.hour >= 12) "PM" else "AM"
        return "$hour:${value.minute.toString().padStart(2, '0')} $amPm"
    }
    val range = when {
        end == null -> timeLabel(start)
        end.date == start.date -> "${timeLabel(start)} – ${timeLabel(end)}"
        else -> "${timeLabel(start)} – ${dateLabel(end)} ${timeLabel(end)}"
    }
    return "${dateLabel(start)}  ·  $range"
}

private fun formatNoteTimestamp(value: String): String {
    if (value.isBlank()) return "Date not recorded"
    val localDateTime = runCatching {
        kotlin.time.Instant.parse(value).toLocalDateTime(TimeZone.currentSystemDefault())
    }.getOrNull()
    val date = localDateTime?.let {
        "${it.year}-${it.monthNumber.toString().padStart(2, '0')}-${it.day.toString().padStart(2, '0')}"
    } ?: value.substringBefore('T')
    val time = localDateTime?.let {
        "${it.hour.toString().padStart(2, '0')}:${it.minute.toString().padStart(2, '0')}"
    } ?: value.substringAfter('T', "").take(5)
    val dateParts = date.split('-')
    if (dateParts.size != 3) return value.replace('T', ' ')
    val month = listOf("Jan", "Feb", "Mar", "Apr", "May", "Jun", "Jul", "Aug", "Sep", "Oct", "Nov", "Dec")
        .getOrNull(dateParts[1].toIntOrNull()?.minus(1) ?: -1) ?: return value.replace('T', ' ')
    val day = dateParts[2].toIntOrNull()?.toString() ?: dateParts[2]
    if (time.isBlank()) return "$month $day, ${dateParts[0]}"
    val hour = localDateTime?.hour ?: time.substringBefore(':').toIntOrNull() ?: return value.replace('T', ' ')
    val minute = time.substringAfter(':', "00").padStart(2, '0')
    val amPm = if (hour >= 12) "PM" else "AM"
    val hour12 = when {
        hour == 0 -> 12
        hour > 12 -> hour - 12
        else -> hour
    }
    return "$month $day, ${dateParts[0]} $hour12:$minute $amPm"
}

@Composable
fun StartVisitConfirmationDialog(
    buildingName: String,
    technicianName: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    var signedName by remember { mutableStateOf(technicianName.removePrefix("A - ").removePrefix("A-").trim()) }

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(24.dp),
        containerColor = Color.White,
        title = {
            Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
                Surface(
                    modifier = Modifier.size(56.dp),
                    shape = CircleShape,
                    color = Color(0xFF10B981).copy(alpha = 0.12f)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Default.PlayCircle,
                            contentDescription = null,
                            tint = Color(0xFF10B981),
                            modifier = Modifier.size(32.dp)
                        )
                    }
                }
                Spacer(modifier = Modifier.height(14.dp))
                Text(
                    text = "Start On-Site Visit",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Black,
                    color = Color(0xFF131A30),
                    fontSize = 20.sp
                )
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 380.dp)
                    .verticalScroll(rememberScrollState()),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Text(
                    text = "Your on-site visit for $buildingName is about to start. Please confirm your on-site sign-in below:",
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color(0xFF64748B),
                    textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                    lineHeight = 20.sp
                )

                OutlinedTextField(
                    value = signedName,
                    onValueChange = { signedName = it },
                    label = { Text("Technician Digital Sign / Name", fontWeight = FontWeight.Bold) },
                    leadingIcon = { Icon(Icons.Default.Draw, contentDescription = null, tint = Color(0xFF3B82F6)) },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = Color(0xFF3B82F6),
                        unfocusedBorderColor = Color.Black.copy(alpha = 0.1f)
                    )
                )

                Surface(
                    color = Color(0xFFEFF6FF),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(Icons.Default.Info, contentDescription = null, tint = Color(0xFF3B82F6), modifier = Modifier.size(18.dp))
                        Text(
                            text = "Timer & location check will activate upon confirmation.",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color(0xFF1E40AF),
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = onConfirm,
                modifier = Modifier.fillMaxWidth().height(48.dp),
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF10B981)),
                enabled = signedName.isNotBlank()
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Default.Check, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
                    Text("CONFIRM & START VISIT", fontWeight = FontWeight.Black, fontSize = 14.sp)
                }
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Cancel", color = Color(0xFF64748B), fontWeight = FontWeight.Bold)
            }
        }
    )
}
