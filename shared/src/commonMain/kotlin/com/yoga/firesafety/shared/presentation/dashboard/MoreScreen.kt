package com.yoga.firesafety.shared.presentation.dashboard

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

enum class LeaveStatus {
    PENDING, APPROVED, REJECTED
}

data class LeaveRequestItem(
    val id: String,
    val type: String,
    val reason: String?,
    val status: LeaveStatus,
    val dateStr: String
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MoreScreen(
    onLogout: () -> Unit,
    onProfileClick: () -> Unit = {},
    timesheetViewModel: TimesheetViewModel? = null,
    onOpenSupportChat: () -> Unit = {}
) {
    val scrollState = rememberScrollState()
    var showLogoutDialog by remember { mutableStateOf(false) }

    var showLeaveRequestDialog by remember { mutableStateOf(false) }
    var showMyLeavesDialog by remember { mutableStateOf(false) }
    var selectedLeaveType by remember { mutableStateOf("2 Hours") }
    var customDateText by remember { mutableStateOf("") }
    var leaveReasonText by remember { mutableStateOf("") }
    var showLeaveSubmittedSuccess by remember { mutableStateOf(false) }

    var customMode by remember { mutableStateOf("range") } // "range" or "multiple"
    var startDateText by remember { mutableStateOf("2026-12-10") }
    var endDateText by remember { mutableStateOf("2026-12-15") }
    val multipleDatesList = remember { mutableStateListOf("2026-12-10", "2026-12-12") }
    var newDateInput by remember { mutableStateOf("") }

    val leaveRequestsList = remember {
        mutableStateListOf(
            LeaveRequestItem(
                id = "1",
                type = "2 Hours Leave",
                reason = "Doctor Appointment",
                status = LeaveStatus.APPROVED,
                dateStr = "2026-11-01"
            ),
            LeaveRequestItem(
                id = "2",
                type = "Half Day Leave",
                reason = "Personal Emergency",
                status = LeaveStatus.PENDING,
                dateStr = "2026-11-03"
            ),
            LeaveRequestItem(
                id = "3",
                type = "Full Day Today",
                reason = "Family Event",
                status = LeaveStatus.REJECTED,
                dateStr = "2026-10-28"
            )
        )
    }

    val activeEntry = timesheetViewModel?.activeEntry?.collectAsState()?.value
    val elapsedSeconds = timesheetViewModel?.elapsedSeconds?.collectAsState()?.value ?: 0L
    val isOnline = activeEntry != null && activeEntry.clockOutTime == null

    // Leave Request Dialog
    if (showLeaveRequestDialog) {
        AlertDialog(
            onDismissRequest = { showLeaveRequestDialog = false },
            title = {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.DateRange,
                        contentDescription = null,
                        tint = Color(0xFF2563EB),
                        modifier = Modifier.size(26.dp)
                    )
                    Text(
                        text = "Request for Leave",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF131A30)
                    )
                }
            },
            text = {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 400.dp)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Text(
                        text = "Select Leave Duration:",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF475569)
                    )

                    val leaveOptions = listOf("2 Hours", "Half Day", "Today", "Custom Date")

                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        leaveOptions.forEach { option ->
                            val isSelected = selectedLeaveType == option
                            Surface(
                                onClick = { selectedLeaveType = option },
                                shape = RoundedCornerShape(10.dp),
                                color = if (isSelected) Color(0xFF2563EB).copy(alpha = 0.08f) else Color(0xFFF8FAFC),
                                border = androidx.compose.foundation.BorderStroke(
                                    1.dp,
                                    if (isSelected) Color(0xFF2563EB) else Color(0xFFE2E8F0)
                                ),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    RadioButton(
                                        selected = isSelected,
                                        onClick = { selectedLeaveType = option },
                                        colors = RadioButtonDefaults.colors(selectedColor = Color(0xFF2563EB))
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = option,
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                        color = if (isSelected) Color(0xFF2563EB) else Color(0xFF1E293B),
                                        fontSize = 14.sp
                                    )
                                }
                            }
                        }
                    }

                    if (selectedLeaveType == "Custom Date") {
                        Surface(
                            color = Color(0xFFF8FAFC),
                            shape = RoundedCornerShape(14.dp),
                            border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFFE2E8F0)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                // Mode selector (Date Range vs Multiple Dates)
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .background(Color(0xFFE2E8F0), RoundedCornerShape(10.dp))
                                        .padding(3.dp)
                                ) {
                                    Surface(
                                        onClick = { customMode = "range" },
                                        shape = RoundedCornerShape(8.dp),
                                        color = if (customMode == "range") Color.White else Color.Transparent,
                                        shadowElevation = if (customMode == "range") 1.dp else 0.dp,
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Box(
                                            contentAlignment = Alignment.Center,
                                            modifier = Modifier.padding(vertical = 6.dp)
                                        ) {
                                            Text(
                                                "Date Range",
                                                style = MaterialTheme.typography.labelMedium,
                                                fontWeight = FontWeight.Bold,
                                                color = if (customMode == "range") Color(0xFF2563EB) else Color(0xFF64748B)
                                            )
                                        }
                                    }

                                    Surface(
                                        onClick = { customMode = "multiple" },
                                        shape = RoundedCornerShape(8.dp),
                                        color = if (customMode == "multiple") Color.White else Color.Transparent,
                                        shadowElevation = if (customMode == "multiple") 1.dp else 0.dp,
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Box(
                                            contentAlignment = Alignment.Center,
                                            modifier = Modifier.padding(vertical = 6.dp)
                                        ) {
                                            Text(
                                                "Multiple Dates",
                                                style = MaterialTheme.typography.labelMedium,
                                                fontWeight = FontWeight.Bold,
                                                color = if (customMode == "multiple") Color(0xFF2563EB) else Color(0xFF64748B)
                                            )
                                        }
                                    }
                                }

                                if (customMode == "range") {
                                    // Range Mode: Start Date & End Date
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        OutlinedTextField(
                                            value = startDateText,
                                            onValueChange = { startDateText = it },
                                            label = { Text("From Date", fontSize = 11.sp, fontWeight = FontWeight.Bold) },
                                            placeholder = { Text("YYYY-MM-DD") },
                                            modifier = Modifier.weight(1f),
                                            singleLine = true,
                                            textStyle = androidx.compose.ui.text.TextStyle(color = Color.Black, fontSize = 13.sp, fontWeight = FontWeight.Bold),
                                            shape = RoundedCornerShape(10.dp),
                                            colors = OutlinedTextFieldDefaults.colors(
                                                focusedBorderColor = Color(0xFF2563EB),
                                                unfocusedBorderColor = Color(0xFFCBD5E1)
                                            )
                                        )

                                        OutlinedTextField(
                                            value = endDateText,
                                            onValueChange = { endDateText = it },
                                            label = { Text("To Date", fontSize = 11.sp, fontWeight = FontWeight.Bold) },
                                            placeholder = { Text("YYYY-MM-DD") },
                                            modifier = Modifier.weight(1f),
                                            singleLine = true,
                                            textStyle = androidx.compose.ui.text.TextStyle(color = Color.Black, fontSize = 13.sp, fontWeight = FontWeight.Bold),
                                            shape = RoundedCornerShape(10.dp),
                                            colors = OutlinedTextFieldDefaults.colors(
                                                focusedBorderColor = Color(0xFF2563EB),
                                                unfocusedBorderColor = Color(0xFFCBD5E1)
                                            )
                                        )
                                    }

                                    Surface(
                                        color = Color(0xFFEFF6FF),
                                        shape = RoundedCornerShape(8.dp),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Icon(Icons.Default.DateRange, contentDescription = null, tint = Color(0xFF2563EB), modifier = Modifier.size(16.dp))
                                            Text(
                                                text = "Range: $startDateText to $endDateText",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = Color(0xFF1E40AF),
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                    }
                                } else {
                                    // Multiple Dates Mode
                                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            OutlinedTextField(
                                                value = newDateInput,
                                                onValueChange = { newDateInput = it },
                                                label = { Text("Add Date (YYYY-MM-DD)", fontSize = 11.sp) },
                                                placeholder = { Text("2026-12-18") },
                                                modifier = Modifier.weight(1f),
                                                singleLine = true,
                                                textStyle = androidx.compose.ui.text.TextStyle(color = Color.Black, fontSize = 13.sp, fontWeight = FontWeight.Bold),
                                                shape = RoundedCornerShape(10.dp),
                                                colors = OutlinedTextFieldDefaults.colors(
                                                    focusedBorderColor = Color(0xFF2563EB),
                                                    unfocusedBorderColor = Color(0xFFCBD5E1)
                                                )
                                            )

                                            Button(
                                                onClick = {
                                                    if (newDateInput.isNotBlank() && !multipleDatesList.contains(newDateInput.trim())) {
                                                        multipleDatesList.add(newDateInput.trim())
                                                        newDateInput = ""
                                                    }
                                                },
                                                shape = RoundedCornerShape(10.dp),
                                                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF2563EB)),
                                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp)
                                            ) {
                                                Icon(Icons.Default.Add, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                                                Spacer(modifier = Modifier.width(4.dp))
                                                Text("Add", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                            }
                                        }

                                        // Scrollable row showing selected dates
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .horizontalScroll(rememberScrollState()),
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            multipleDatesList.forEach { d ->
                                                Surface(
                                                    color = Color(0xFFEFF6FF),
                                                    shape = RoundedCornerShape(100.dp),
                                                    border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFF2563EB).copy(alpha = 0.3f))
                                                ) {
                                                    Row(
                                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                                        verticalAlignment = Alignment.CenterVertically,
                                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                                    ) {
                                                        Text(d, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = Color(0xFF1E40AF))
                                                        Icon(
                                                            imageVector = Icons.Default.Close,
                                                            contentDescription = "Remove",
                                                            tint = Color(0xFF1E40AF),
                                                            modifier = Modifier.size(14.dp).clickable { multipleDatesList.remove(d) }
                                                        )
                                                    }
                                                }
                                            }
                                        }

                                        Text(
                                            text = "Total Selected Dates: ${multipleDatesList.size}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = Color(0xFF64748B),
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                            }
                        }
                    }

                    OutlinedTextField(
                        value = leaveReasonText,
                        onValueChange = { leaveReasonText = it },
                        label = { Text("Reason for Leave (Optional)") },
                        placeholder = { Text("Personal work, doctor appointment, etc.") },
                        modifier = Modifier.fillMaxWidth().height(90.dp),
                        minLines = 2,
                        maxLines = 3,
                        textStyle = androidx.compose.ui.text.TextStyle(color = Color.Black, fontSize = 15.sp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = Color.Black,
                            unfocusedTextColor = Color.Black,
                            focusedBorderColor = Color(0xFF2563EB),
                            unfocusedBorderColor = Color(0xFFCBD5E1)
                        ),
                        shape = RoundedCornerShape(8.dp)
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val targetDate = if (selectedLeaveType == "Custom Date") {
                            if (customMode == "range") "$startDateText to $endDateText"
                            else if (multipleDatesList.isNotEmpty()) multipleDatesList.joinToString(", ")
                            else "2026-12-10"
                        } else "Today"

                        leaveRequestsList.add(
                            0,
                            LeaveRequestItem(
                                id = "leave_${leaveRequestsList.size + 1}",
                                type = "$selectedLeaveType Leave",
                                reason = leaveReasonText.ifBlank { null },
                                status = LeaveStatus.PENDING,
                                dateStr = targetDate
                            )
                        )
                        showLeaveRequestDialog = false
                        showLeaveSubmittedSuccess = true
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF2563EB)),
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Text("Submit Request", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                OutlinedButton(
                    onClick = { showLeaveRequestDialog = false },
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Text("Cancel")
                }
            },
            shape = RoundedCornerShape(16.dp),
            containerColor = Color.White
        )
    }

    // Success Dialog
    if (showLeaveSubmittedSuccess) {
        AlertDialog(
            onDismissRequest = { showLeaveSubmittedSuccess = false },
            icon = {
                Icon(
                    Icons.Default.CheckCircle,
                    contentDescription = null,
                    tint = Color(0xFF16A34A),
                    modifier = Modifier.size(48.dp)
                )
            },
            title = {
                Text("Leave Request Submitted", fontWeight = FontWeight.Bold, color = Color(0xFF131A30))
            },
            text = {
                val detail = if (selectedLeaveType == "Custom Date" && customDateText.isNotBlank()) "on $customDateText" else selectedLeaveType
                Text(
                    "Your leave request for '$detail' has been successfully submitted to management. Current Status: PENDING",
                    color = Color(0xFF475569)
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showLeaveSubmittedSuccess = false
                        leaveReasonText = ""
                        customDateText = ""
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF16A34A)),
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Text("OK", fontWeight = FontWeight.Bold)
                }
            },
            shape = RoundedCornerShape(16.dp),
            containerColor = Color.White
        )
    }

    // My Leaves Status Dialog
    if (showMyLeavesDialog) {
        AlertDialog(
            onDismissRequest = { showMyLeavesDialog = false },
            title = {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.CheckCircle,
                        contentDescription = null,
                        tint = Color(0xFF2563EB),
                        modifier = Modifier.size(26.dp)
                    )
                    Text(
                        text = "My Leave Requests",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF131A30)
                    )
                }
            },
            text = {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (leaveRequestsList.isEmpty()) {
                        Text(
                            text = "No leave requests submitted yet.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = Color(0xFF64748B)
                        )
                    } else {
                        leaveRequestsList.forEach { item ->
                            LeaveRequestStatusCard(item = item)
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = { showMyLeavesDialog = false },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF2563EB)),
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Text("Close", fontWeight = FontWeight.Bold)
                }
            },
            shape = RoundedCornerShape(16.dp),
            containerColor = Color.White
        )
    }

    if (showLogoutDialog) {
        AlertDialog(
            onDismissRequest = { showLogoutDialog = false },
            title = { Text("Logout", fontWeight = FontWeight.Bold) },
            text = { Text("Are you sure you want to logout from the FireSafety Portal?") },
            confirmButton = {
                TextButton(onClick = {
                    showLogoutDialog = false
                    onLogout()
                }) {
                    Text("Logout", color = MaterialTheme.colorScheme.error, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showLogoutDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.White)
            .verticalScroll(scrollState)
            .padding(horizontal = 24.dp)
    ) {
        Spacer(modifier = Modifier.height(48.dp))

        // Title
        Text(
            text = "More",
            style = MaterialTheme.typography.headlineLarge,
            fontWeight = FontWeight.Black,
            color = Color(0xFF131A30),
            fontSize = 32.sp
        )

        Spacer(modifier = Modifier.height(24.dp))

        // Company Name
        Text(
            text = "Fire Safty",
            style = MaterialTheme.typography.bodyLarge,
            color = Color(0xFF131A30).copy(alpha = 0.5f),
            fontWeight = FontWeight.Medium
        )

        Spacer(modifier = Modifier.height(16.dp))

        // Status Card
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            color = Color(0xFFF6F5F2),
            border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFFE2E8F0))
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Status",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF131A30)
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .clip(CircleShape)
                                .background(if (isOnline) Color(0xFF2E7D32) else Color(0xFF94A3B8))
                        )
                        Text(
                            text = if (isOnline) "Online" else "Offline",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = if (isOnline) Color(0xFF2E7D32) else Color(0xFF64748B)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))
                HorizontalDivider(color = Color.Black.copy(alpha = 0.05f))
                Spacer(modifier = Modifier.height(12.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Check,
                            contentDescription = null,
                            tint = Color(0xFF2E7D32),
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = "Up to date",
                            style = MaterialTheme.typography.bodyMedium,
                            color = Color(0xFF131A30),
                            fontWeight = FontWeight.Medium
                        )
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Online for",
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color(0xFF64748B)
                    )
                    Text(
                        text = if (isOnline) timesheetViewModel.formatSecondsToHHMMSS(elapsedSeconds) else "00:00:00",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF131A30)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(24.dp))

        // Leave Requests Section Header & Cards (Shows ONLY 1 Upcoming Leave)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Upcoming Leave",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Black,
                color = Color(0xFF131A30)
            )
            Text(
                text = "View All (${leaveRequestsList.size})",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color = Color(0xFF2563EB),
                modifier = Modifier.clickable { showMyLeavesDialog = true }
            )
        }

        Spacer(modifier = Modifier.height(12.dp))

        val upcomingLeave = remember(leaveRequestsList.size, leaveRequestsList.toList()) {
            leaveRequestsList.firstOrNull { it.status == LeaveStatus.PENDING }
                ?: leaveRequestsList.firstOrNull { it.status == LeaveStatus.APPROVED }
                ?: leaveRequestsList.firstOrNull()
        }

        if (upcomingLeave != null) {
            LeaveRequestStatusCard(item = upcomingLeave)
        } else {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                color = Color(0xFFF8FAFC),
                border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFFE2E8F0))
            ) {
                Text(
                    text = "No upcoming leave requests",
                    modifier = Modifier.padding(16.dp),
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color(0xFF64748B)
                )
            }
        }

        Spacer(modifier = Modifier.height(24.dp))

        // Navigation Items
        MoreNavItem(
            icon = Icons.Default.DateRange,
            label = "Request for Leave",
            iconColor = Color(0xFF2563EB),
            onClick = { showLeaveRequestDialog = true }
        )

        MoreNavItem(
            icon = Icons.Default.FactCheck,
            label = "My Leave Status",
            iconColor = Color(0xFF2563EB),
            onClick = { showMyLeavesDialog = true }
        )

        Spacer(modifier = Modifier.height(8.dp))
        HorizontalDivider(color = Color.Black.copy(alpha = 0.05f))
        Spacer(modifier = Modifier.height(8.dp))

        MoreNavItem(
            icon = Icons.Default.ChatBubbleOutline,
            label = "Support & Dispatch Chat",
            iconColor = Color(0xFF2563EB),
            onClick = onOpenSupportChat
        )
        MoreNavItem(
            icon = Icons.Default.HelpOutline,
            label = "About",
            onClick = {}
        )

        Spacer(modifier = Modifier.height(8.dp))
        HorizontalDivider(color = Color.Black.copy(alpha = 0.05f))
        Spacer(modifier = Modifier.height(8.dp))

        MoreNavItem(
            icon = Icons.Default.AccountCircle,
            label = "Profile",
            onClick = onProfileClick
        )

        Spacer(modifier = Modifier.height(16.dp))

        MoreNavItem(
            icon = Icons.Default.Logout,
            label = "Logout",
            iconColor = Color(0xFFE53935),
            labelColor = Color(0xFFE53935),
            onClick = { showLogoutDialog = true }
        )

        Spacer(modifier = Modifier.height(120.dp))
    }
}

@Composable
fun LeaveRequestStatusCard(item: LeaveRequestItem) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        color = Color(0xFFF8FAFC),
        border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFFE2E8F0))
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = item.type,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF1E293B),
                        fontSize = 15.sp
                    )
                    Text(
                        text = "• ${item.dateStr}",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color(0xFF64748B)
                    )
                }
                if (!item.reason.isNullOrBlank()) {
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Reason: ${item.reason}",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color(0xFF475569)
                    )
                }
            }

            Spacer(modifier = Modifier.width(12.dp))

            val (bgColor, textColor, label) = when (item.status) {
                LeaveStatus.PENDING -> Triple(Color(0xFFFEF3C7), Color(0xFFB45309), "PENDING")
                LeaveStatus.APPROVED -> Triple(Color(0xFFDCFCE7), Color(0xFF15803D), "APPROVED")
                LeaveStatus.REJECTED -> Triple(Color(0xFFFEE2E2), Color(0xFFB91C1C), "REJECTED")
            }

            Surface(
                shape = RoundedCornerShape(20.dp),
                color = bgColor
            ) {
                Text(
                    text = label,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Black,
                    color = textColor,
                    fontSize = 11.sp
                )
            }
        }
    }
}

@Composable
fun MoreNavItem(
    icon: ImageVector,
    label: String,
    iconColor: Color = Color(0xFF131A30).copy(alpha = 0.7f),
    labelColor: Color = Color(0xFF131A30),
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = iconColor,
            modifier = Modifier.size(24.dp)
        )
        Spacer(modifier = Modifier.width(20.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.bodyLarge,
            color = labelColor,
            fontWeight = FontWeight.Bold,
            fontSize = 15.sp
        )
    }
}
