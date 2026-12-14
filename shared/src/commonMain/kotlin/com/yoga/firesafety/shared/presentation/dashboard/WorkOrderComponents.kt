package com.yoga.firesafety.shared.presentation.dashboard

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccessTime
import androidx.compose.material.icons.filled.Engineering
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.material.icons.automirrored.filled.*
import androidx.compose.material.icons.filled.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.yoga.firesafety.shared.domain.model.WorkOrder
import com.yoga.firesafety.shared.domain.model.WorkOrderStatus
import kotlin.time.Clock
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toInstant
import kotlinx.datetime.LocalDateTime
import kotlin.time.Instant as KotlinxInstant
import kotlinx.datetime.*
import kotlinx.coroutines.delay
import kotlin.time.Duration.Companion.seconds

import androidx.compose.foundation.border
import androidx.compose.foundation.BorderStroke
import com.yoga.firesafety.shared.presentation.theme.AppColors

import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.automirrored.filled.Comment
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.CameraAlt

@Composable
fun WorkOrderScheduleItem(
    order: WorkOrder, 
    hasLiveTask: Boolean = false,
    isAdmin: Boolean = false,
    customButtonText: String? = null,
    onClick: () -> Unit
) {
    val isLive = order.status.name == "STARTED" || order.status.name == "IN_PROGRESS" || order.status.name == "LIVE"
    val isCompleted = order.status == com.yoga.firesafety.shared.domain.model.WorkOrderStatus.COMPLETED
    
    var currentTime by remember { mutableStateOf<KotlinxInstant>(KotlinxInstant.fromEpochMilliseconds(Clock.System.now().toEpochMilliseconds())) }
    LaunchedEffect(Unit) {
        while(true) {
            delay(30.seconds) // Update every 30 seconds
            currentTime = KotlinxInstant.fromEpochMilliseconds(Clock.System.now().toEpochMilliseconds())
        }
    }

    val priorityColor = when(order.priority.uppercase()) {
        "HIGH" -> Color(0xFFFF4B66)
        "MEDIUM" -> Color(0xFFF59E0B) // Amber
        else -> Color(0xFF3B82F6) // Blue
    }

    val uriHandler = androidx.compose.ui.platform.LocalUriHandler.current
    var showCallDialog by remember { mutableStateOf(false) }

    if (showCallDialog) {
        val assignedList = if (order.assignedTechnicians.isNotEmpty()) {
            order.assignedTechnicians
        } else if (!order.technicianName.isNullOrBlank()) {
            order.technicianName.split(",").mapIndexed { idx, nameStr ->
                com.yoga.firesafety.shared.domain.model.AssignedTechnician(
                    id = "$idx",
                    name = nameStr.trim(),
                    phoneNumber = order.technicianPhoneNumber.orEmpty()
                )
            }
        } else {
            emptyList()
        }

        AlertDialog(
            onDismissRequest = { showCallDialog = false },
            title = {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Default.Group, contentDescription = null, tint = Color(0xFF3B82F6))
                    Text("Assigned Team & Contacts", fontWeight = FontWeight.Black, fontSize = 18.sp, color = Color(0xFF131A30))
                }
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    if (assignedList.isEmpty() && order.emergencyContacts.isEmpty()) {
                        Text("No technician or site contact has been provided for this work order.", color = Color(0xFF64748B), style = MaterialTheme.typography.bodyMedium)
                    }
                    if (assignedList.isNotEmpty()) {
                        Text("ASSIGNED TEAM MEMBERS", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Black, color = Color(0xFF64748B))
                        
                        assignedList.forEach { tech ->
                            val cleanName = tech.name.removePrefix("A - ").removePrefix("A-").trim()
                            val phone = tech.phoneNumber.ifBlank { order.technicianPhoneNumber.orEmpty() }

                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = Color(0xFFF8FAFC),
                                border = BorderStroke(1.dp, Color(0xFFE2E8F0)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp).fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text("A - $cleanName", fontWeight = FontWeight.Black, color = Color(0xFF131A30), fontSize = 15.sp)
                                        Text(phone.ifBlank { "Phone not provided" }, style = MaterialTheme.typography.bodySmall, color = Color(0xFF64748B))
                                    }

                                    if (phone.isNotBlank()) {
                                        Button(
                                            onClick = {
                                                showCallDialog = false
                                                runCatching { uriHandler.openUri("tel:$phone") }
                                            },
                                            shape = RoundedCornerShape(10.dp),
                                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF10B981)),
                                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                                        ) {
                                            Icon(Icons.Default.Phone, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text("Call", fontWeight = FontWeight.Bold, fontSize = 13.sp, color = Color.White)
                                        }
                                    }
                                }
                            }
                        }
                    }

                    if (order.emergencyContacts.isNotEmpty()) {
                        Text("EMERGENCY CONTACTS", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Black, color = Color(0xFF64748B))
                        
                        order.emergencyContacts.forEach { contact ->
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = Color(0xFFF8FAFC),
                                border = BorderStroke(1.dp, Color(0xFFE2E8F0)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp).fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(contact.name.ifEmpty { "Contact" }, fontWeight = FontWeight.Black, color = Color(0xFF131A30), fontSize = 15.sp)
                                        Text(contact.phoneNumber.ifBlank { "Phone not provided" }, style = MaterialTheme.typography.bodySmall, color = Color(0xFF64748B))
                                    }

                                    if (contact.phoneNumber.isNotBlank()) {
                                        Button(
                                            onClick = {
                                                showCallDialog = false
                                                runCatching { uriHandler.openUri("tel:${contact.phoneNumber}") }
                                            },
                                            shape = RoundedCornerShape(10.dp),
                                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF10B981)),
                                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                                        ) {
                                            Icon(Icons.Default.Phone, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text("Call", fontWeight = FontWeight.Bold, fontSize = 13.sp, color = Color.White)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showCallDialog = false }) {
                    Text("Close", fontWeight = FontWeight.Bold, color = Color(0xFF64748B))
                }
            },
            shape = RoundedCornerShape(20.dp),
            containerColor = Color.White
        )
    }

    // Clean, Crisp, Professional Light Theme Card Design with Horizontal Margins
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp)
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        border = BorderStroke(1.dp, Color.Black.copy(alpha = 0.06f))
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Min)
        ) {
            // Left vertical accent bar
            Box(
                modifier = Modifier
                    .width(6.dp)
                    .fillMaxHeight()
                    .background(
                        when {
                            isCompleted -> Color(0xFF94A3B8)
                            isLive -> Color(0xFF10B981)
                            else -> priorityColor
                        }
                    )
            )
            
            Column(
                modifier = Modifier.padding(16.dp).weight(1f),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        Surface(
                            color = Color(0xFFECFDF5),
                            shape = RoundedCornerShape(100.dp),
                            border = BorderStroke(1.dp, Color(0xFF10B981).copy(alpha = 0.2f))
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Box(modifier = Modifier.size(6.dp).background(Color(0xFF10B981), CircleShape))
                                Text(
                                    text = order.type.lowercase().replaceFirstChar { it.uppercase() },
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFF059669),
                                    fontSize = 11.sp
                                )
                            }
                        }

                        if (isLive) {
                            Surface(
                                color = Color(0xFFD1FAE5),
                                shape = RoundedCornerShape(100.dp)
                            ) {
                                Text(
                                    text = "LIVE NOW",
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Black,
                                    color = Color(0xFF065F46),
                                    fontSize = 9.sp
                                )
                            }
                        }
                        
                        if (isCompleted) {
                            Surface(
                                color = Color(0xFFF1F5F9),
                                shape = RoundedCornerShape(100.dp)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(Icons.Default.CheckCircleOutline, contentDescription = null, tint = Color(0xFF64748B), modifier = Modifier.size(12.dp))
                                    Text(
                                        text = "Completed",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = Color(0xFF64748B),
                                        fontSize = 11.sp
                                    )
                                }
                            }
                        }
                    }
                    
                    if (!isCompleted && !isLive) {
                        Surface(
                            color = priorityColor.copy(alpha = 0.1f),
                            shape = RoundedCornerShape(100.dp),
                            border = BorderStroke(1.dp, priorityColor.copy(alpha = 0.3f))
                        ) {
                            Text(
                                text = "${order.priority.lowercase().replaceFirstChar { it.uppercase() }} Priority",
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp),
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = priorityColor,
                                fontSize = 10.sp
                            )
                        }
                    }
                }

                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    val titleParts = order.address.split(",").take(2)
                    val mainTitle = if (titleParts.size >= 2) "${titleParts[0]} • ${titleParts[1]}" else order.buildingName
                    
                    Text(
                        text = mainTitle,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Black,
                        color = Color(0xFF131A30),
                        fontSize = 17.sp,
                        lineHeight = 22.sp
                    )
                    Text(
                        text = order.buildingName,
                        style = MaterialTheme.typography.bodySmall,
                        color = Color(0xFF64748B),
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Surface(
                        color = Color(0xFFF8FAFC),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.border(1.dp, Color(0xFFE2E8F0), RoundedCornerShape(10.dp))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(Icons.Default.AccessTime, contentDescription = null, tint = Color(0xFF3B82F6), modifier = Modifier.size(16.dp))
                            val startStr = order.scheduledAt?.substringAfter("T")?.take(5) ?: "00:00"
                            val endStr = order.scheduledEnd?.substringAfter("T")?.take(5) ?: "00:00"
                            Text(
                                text = "$startStr – $endStr",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Black,
                                color = Color(0xFF131A30),
                                fontSize = 14.sp
                            )
                            Text(
                                text = "(${calculateDurationString(order.scheduledAt, order.scheduledEnd)})",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color(0xFF64748B),
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                    
                    if (!isCompleted && !isLive) {
                        val timeText = remember<String?>(order.scheduledAt) {
                            calculateStartsIn(order.scheduledAt)
                        }
                        
                        timeText?.let { text ->
                            Surface(
                                color = Color(0xFFECFDF5),
                                shape = RoundedCornerShape(8.dp),
                                border = BorderStroke(1.dp, Color(0xFF10B981).copy(alpha = 0.2f))
                            ) {
                                Text(
                                    text = text,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = Color(0xFF059669),
                                    fontSize = 11.sp,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        }
                    }
                }

                HorizontalDivider(color = Color.Black.copy(alpha = 0.05f))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Assigned To dropdown trigger (Prevents squishing button)
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .clickable { showCallDialog = true },
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Surface(
                            modifier = Modifier.size(36.dp),
                            shape = CircleShape,
                            color = Color(0xFFF1F5F9)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(Icons.Default.Person, contentDescription = null, tint = Color(0xFF3B82F6), modifier = Modifier.size(18.dp))
                            }
                        }

                        val compactDisplayName = remember(order) {
                            if (order.assignedTechnicians.isNotEmpty()) {
                                val firstName = order.assignedTechnicians[0].name.removePrefix("A - ").removePrefix("A-").trim().substringBefore(" ")
                                val total = order.assignedTechnicians.size
                                if (total > 1) "$firstName (+${total - 1})" else firstName
                            } else if (!order.technicianName.isNullOrBlank()) {
                                val names = order.technicianName.split(",")
                                if (names.size > 1) {
                                    val firstName = names[0].removePrefix("A - ").removePrefix("A-").trim().substringBefore(" ")
                                    "$firstName (+${names.size - 1})"
                                } else {
                                    names[0].removePrefix("A - ").removePrefix("A-").trim()
                                }
                            } else {
                                "Unassigned"
                            }
                        }

                        val displayLabel = when {
                            !order.technicianName.isNullOrBlank() || order.assignedTechnicians.isNotEmpty() -> "Assigned to ▾"
                            !order.assignedByName.isNullOrBlank() -> "Assigned by"
                            else -> "Status"
                        }

                        Column {
                            Text(
                                text = compactDisplayName,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.ExtraBold,
                                color = Color(0xFF131A30),
                                fontSize = 14.sp,
                                maxLines = 1,
                                overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
                            )
                            Text(
                                text = displayLabel,
                                style = MaterialTheme.typography.labelSmall,
                                color = Color(0xFF3B82F6),
                                fontWeight = FontWeight.Bold,
                                fontSize = 11.sp
                            )
                        }
                    }
                    
                    Spacer(modifier = Modifier.width(6.dp))

                    if (!isCompleted) {
                        Button(
                            onClick = onClick,
                            modifier = Modifier.height(40.dp),
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (isLive) Color(0xFF10B981) else Color(0xFF3B82F6)
                            ),
                                contentPadding = PaddingValues(horizontal = 14.dp),
                                elevation = ButtonDefaults.buttonElevation(defaultElevation = 2.dp),
                                enabled = !hasLiveTask || isLive
                            ) {
                                val buttonText = customButtonText ?: if (isAdmin || order.technicianId.isNullOrBlank()) "Assign Task" else if (isLive) "View Task" else "Start Task"
                                Text(
                                    text = buttonText,
                                    fontWeight = FontWeight.Black,
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontSize = 14.sp,
                                    color = Color.White,
                                    maxLines = 1,
                                    softWrap = false
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null, modifier = Modifier.size(16.dp))
                            }
                        }
                }
            }
        }
    }
}

@Composable
fun StatusIndicator(status: String) {
    val isLive = status == "STARTED" || status == "IN PROGRESS" || status == "LIVE"
    val color = if (isLive) Color(0xFF10B981) else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f)
    
    Row(verticalAlignment = Alignment.CenterVertically) {
        if (isLive) {
            Box(
                modifier = Modifier
                    .size(6.dp)
                    .background(color, CircleShape)
            )
            Spacer(modifier = Modifier.width(6.dp))
        }
        Text(
            text = if (isLive) "LIVE NOW" else status,
            style = MaterialTheme.typography.labelSmall,
            color = color,
            fontWeight = FontWeight.Black,
            fontSize = 9.sp,
            letterSpacing = 1.0.sp
        )
    }
}

fun formatWorkOrderDateTimeRange(scheduledAt: String?, scheduledEnd: String?): String {
    if (scheduledAt.isNullOrBlank()) return "Unscheduled"

    val date = scheduledAt.substringBefore("T")
    val start = scheduledAt.substringAfter("T", "").take(5)
    val end = scheduledEnd?.substringAfter("T", "")?.take(5).orEmpty()

    return when {
        start.isNotBlank() && end.isNotBlank() -> "$date, $start - $end"
        start.isNotBlank() -> "$date, $start"
        else -> date
    }
}

fun formatIsoDateTime(value: String?): String {
    if (value.isNullOrBlank()) return "Not available"

    val date = value.substringBefore("T")
    val time = value.substringAfter("T", "").take(5)

    return if (time.isBlank()) date else "$date $time"
}

fun calculateDurationString(start: String?, end: String?): String {
    if (start.isNullOrBlank() || end.isNullOrBlank()) return "2 hrs window"
    return try {
        val startInst = LocalDateTime.parse(start).toInstant(TimeZone.currentSystemDefault())
        val endInst = LocalDateTime.parse(end).toInstant(TimeZone.currentSystemDefault())
        val diffMins = (endInst.toEpochMilliseconds() - startInst.toEpochMilliseconds()) / 60000L
        if (diffMins <= 0) return "1 hr window"
        val hrs = diffMins / 60
        val mins = diffMins % 60
        when {
            hrs > 0 && mins > 0 -> "${hrs}h ${mins}m window"
            hrs > 0 -> "${hrs}h window"
            else -> "${mins}m window"
        }
    } catch (e: Exception) {
        "2 hrs window"
    }
}

fun calculateStartsIn(scheduledAt: String?): String? {
    if (scheduledAt.isNullOrBlank()) return null
    return try {
        val scheduledInstant = LocalDateTime.parse(scheduledAt).toInstant(TimeZone.currentSystemDefault())
        val now = KotlinxInstant.fromEpochMilliseconds(Clock.System.now().toEpochMilliseconds())
        val diffMillis: Long = scheduledInstant.toEpochMilliseconds() - now.toEpochMilliseconds()
        
        val totalMinutes: Long = diffMillis / 60000L
        if (totalMinutes <= 0L) return null
        
        val days = totalMinutes / (24L * 60L)
        val remainingMinutesAfterDays = totalMinutes % (24L * 60L)
        val hours = remainingMinutesAfterDays / 60L
        val minutes = remainingMinutesAfterDays % 60L
        
        when {
            days > 0L -> "Starts in ${days}d ${hours}h"
            hours > 0L -> "Starts in ${hours}h ${minutes}m"
            else -> "Starts in ${minutes}m"
        }
    } catch (e: Exception) {
        null
    }
}
