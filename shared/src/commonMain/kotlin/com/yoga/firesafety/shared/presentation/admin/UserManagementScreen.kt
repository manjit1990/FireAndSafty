package com.yoga.firesafety.shared.presentation.admin

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.*
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.yoga.firesafety.shared.domain.model.Role
import com.yoga.firesafety.shared.domain.model.User
import org.koin.compose.viewmodel.koinViewModel

import com.yoga.firesafety.shared.presentation.dashboard.WorkOrderViewModel
import kotlin.time.Clock
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun UserManagementScreen(
    onBackClick: () -> Unit,
    viewModel: UserManagementViewModel = koinViewModel(),
    workOrderViewModel: WorkOrderViewModel = koinViewModel()
) {
    val users by viewModel.users.collectAsState()
    val activeEntries by viewModel.activeEntries.collectAsState()
    val workOrders by workOrderViewModel.workOrders.collectAsState()
    val currentUser by viewModel.currentUser.collectAsState()
    val isLoading by viewModel.isLoading.collectAsState()
    val error by viewModel.error.collectAsState()

    val todayStr = remember {
        kotlin.time.Instant.fromEpochMilliseconds(Clock.System.now().toEpochMilliseconds())
            .toLocalDateTime(TimeZone.currentSystemDefault())
            .date.toString()
    }

    val canManageRoles = remember(currentUser) {
        val role = currentUser?.role
        role == Role.SUPER_ADMIN || role == Role.SUPERADMIN
    }
    val canManageSchedule = currentUser?.role?.let { it in setOf(
        Role.SUPER_ADMIN, Role.SUPERADMIN, Role.ADMIN, Role.SUBADMIN, Role.SUB_ADMIN, Role.DISPATCHER
    ) } == true

    var userToManageRole by remember { mutableStateOf<User?>(null) }
    var selectedTargetRole by remember { mutableStateOf<Role>(Role.ADMIN) }
    var technicianToConfigure by remember { mutableStateOf<User?>(null) }
    var scheduleDaysText by remember { mutableStateOf("") }
    var scheduleTimeZoneText by remember { mutableStateOf("") }
    var scheduleStartText by remember { mutableStateOf("") }
    var scheduleEndText by remember { mutableStateOf("") }
    var unavailableDatesText by remember { mutableStateOf("") }
    var certificationsText by remember { mutableStateOf("") }
    var travelBufferText by remember { mutableStateOf("30") }
    var scheduleConfigError by remember { mutableStateOf<String?>(null) }

    // Role Management Dialog (Super Admin Privilege)
    userToManageRole?.let { targetUser ->
        val currentRole = targetUser.role
        val fullName = "${targetUser.firstName} ${targetUser.lastName}".trim()

        AlertDialog(
            onDismissRequest = { userToManageRole = null },
            shape = RoundedCornerShape(24.dp),
            containerColor = Color.White,
            title = {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Surface(
                        modifier = Modifier.size(44.dp),
                        shape = CircleShape,
                        color = Color(0xFFEFF6FF)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(Icons.Default.AdminPanelSettings, contentDescription = null, tint = Color(0xFF2563EB), modifier = Modifier.size(24.dp))
                        }
                    }
                    Column {
                        Text("Manage Role & Privileges", fontWeight = FontWeight.Black, fontSize = 18.sp, color = Color(0xFF0F172A))
                        Text(fullName, style = MaterialTheme.typography.bodySmall, color = Color(0xFF64748B), fontWeight = FontWeight.Bold)
                    }
                }
            },
            text = {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = "Select new role for $fullName:",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF475569)
                    )

                    // Role Option 1: ADMIN (Sub-Admin)
                    RoleOptionTile(
                        title = "Sub-Admin / Dispatcher 🛡️",
                        description = "Can manage work orders, assign tasks, and access field dispatch console.",
                        isSelected = selectedTargetRole == Role.ADMIN,
                        accentColor = Color(0xFF10B981),
                        onClick = { selectedTargetRole = Role.ADMIN }
                    )

                    // Role Option 2: TECHNICIAN
                    RoleOptionTile(
                        title = "Field Technician 👷‍♂️",
                        description = "Can access assigned field visits, inspection forms, and time tracking.",
                        isSelected = selectedTargetRole == Role.TECHNICIAN,
                        accentColor = Color(0xFF2563EB),
                        onClick = { selectedTargetRole = Role.TECHNICIAN }
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.updateUserRole(targetUser.id, selectedTargetRole)
                        userToManageRole = null
                    },
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (selectedTargetRole == Role.ADMIN) Color(0xFF10B981) else Color(0xFF2563EB)
                    ),
                    modifier = Modifier.fillMaxWidth().height(46.dp)
                ) {
                    Text("Confirm Role Change", fontWeight = FontWeight.Black, fontSize = 14.sp, color = Color.White)
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { userToManageRole = null },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Cancel", fontWeight = FontWeight.Bold, color = Color(0xFF64748B))
                }
            }
        )
    }

    technicianToConfigure?.let { technician ->
        AlertDialog(
            onDismissRequest = { technicianToConfigure = null },
            title = { Text("Technician availability", fontWeight = FontWeight.Black) },
            text = {
                Column(
                    modifier = Modifier.fillMaxWidth().heightIn(max = 520.dp).verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text("${technician.firstName} ${technician.lastName}".trim(), color = Color(0xFF64748B))
                    OutlinedTextField(
                        value = scheduleDaysText,
                        onValueChange = { scheduleDaysText = it; scheduleConfigError = null },
                        label = { Text("Available weekdays") },
                        placeholder = { Text("1,2,3,4,5 (Mon=1 … Sun=7); blank = any day") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = scheduleTimeZoneText,
                        onValueChange = { scheduleTimeZoneText = it; scheduleConfigError = null },
                        label = { Text("Availability time zone") },
                        placeholder = { Text("America/Toronto") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = scheduleStartText,
                            onValueChange = { scheduleStartText = it; scheduleConfigError = null },
                            label = { Text("Shift starts") },
                            placeholder = { Text("08:00") },
                            modifier = Modifier.weight(1f),
                            singleLine = true
                        )
                        OutlinedTextField(
                            value = scheduleEndText,
                            onValueChange = { scheduleEndText = it; scheduleConfigError = null },
                            label = { Text("Shift ends") },
                            placeholder = { Text("17:00") },
                            modifier = Modifier.weight(1f),
                            singleLine = true
                        )
                    }
                    OutlinedTextField(
                        value = unavailableDatesText,
                        onValueChange = { unavailableDatesText = it; scheduleConfigError = null },
                        label = { Text("Unavailable dates") },
                        placeholder = { Text("YYYY-MM-DD, YYYY-MM-DD") },
                        modifier = Modifier.fillMaxWidth(),
                        minLines = 2
                    )
                    OutlinedTextField(
                        value = certificationsText,
                        onValueChange = { certificationsText = it; scheduleConfigError = null },
                        label = { Text("Certifications") },
                        placeholder = { Text("CFAA, NFPA 72") },
                        modifier = Modifier.fillMaxWidth(),
                        minLines = 2
                    )
                    OutlinedTextField(
                        value = travelBufferText,
                        onValueChange = { travelBufferText = it.filter(Char::isDigit); scheduleConfigError = null },
                        label = { Text("Travel buffer (minutes)") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true
                    )
                    scheduleConfigError?.let { Text(it, color = Color(0xFFB42318), style = MaterialTheme.typography.bodySmall) }
                }
            },
            confirmButton = {
                Button(onClick = {
                    val days = if (scheduleDaysText.isBlank()) emptyList() else scheduleDaysText.split(',').mapNotNull { it.trim().toIntOrNull() }
                    val buffer = travelBufferText.toIntOrNull()
                    val hasValidHours = (scheduleStartText.isBlank() && scheduleEndText.isBlank()) ||
                        (scheduleStartText.matches(Regex("(?:[01]\\d|2[0-3]):[0-5]\\d")) && scheduleEndText.matches(Regex("(?:[01]\\d|2[0-3]):[0-5]\\d")))
                    val timeZoneValid = scheduleTimeZoneText.isBlank() || runCatching { TimeZone.of(scheduleTimeZoneText.trim()) }.isSuccess
                    when {
                        days.size != (if (scheduleDaysText.isBlank()) 0 else scheduleDaysText.split(',').size) || days.any { it !in 1..7 } -> scheduleConfigError = "Use weekday numbers 1–7, separated by commas."
                        !hasValidHours -> scheduleConfigError = "Enter both shift times in 24-hour HH:mm format, or leave both blank."
                        !timeZoneValid -> scheduleConfigError = "Enter a valid IANA time zone, such as America/Toronto."
                        buffer == null || buffer !in 0..240 -> scheduleConfigError = "Travel buffer must be between 0 and 240 minutes."
                        else -> viewModel.updateTechnicianSchedule(
                            userId = technician.id,
                            availabilityDays = days.distinct(),
                            availabilityTimeZone = scheduleTimeZoneText.trim().takeIf(String::isNotEmpty),
                            availabilityStart = scheduleStartText.trim().takeIf(String::isNotEmpty),
                            availabilityEnd = scheduleEndText.trim().takeIf(String::isNotEmpty),
                            unavailableDates = unavailableDatesText.split(',').map(String::trim).filter(String::isNotEmpty),
                            certifications = certificationsText.split(',').map(String::trim).filter(String::isNotEmpty),
                            travelBufferMinutes = buffer
                        ) { error ->
                            if (error == null) technicianToConfigure = null else scheduleConfigError = error
                        }
                    }
                }, modifier = Modifier.fillMaxWidth()) { Text("Save availability") }
            },
            dismissButton = { TextButton(onClick = { technicianToConfigure = null }) { Text("Cancel") } }
        )
    }

    Scaffold(
        topBar = {
            CenterAlignedTopAppBar(
                title = { Text("User & Role Management", fontWeight = FontWeight.Black, fontSize = 20.sp, color = Color(0xFF0F172A)) },
                navigationIcon = {
                    IconButton(onClick = onBackClick) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "Back", tint = Color(0xFF0F172A))
                    }
                },
                actions = {
                    IconButton(onClick = { viewModel.loadUsers() }) {
                        Icon(Icons.Default.Refresh, contentDescription = "Refresh", tint = Color(0xFF0F172A))
                    }
                },
                colors = TopAppBarDefaults.centerAlignedTopAppBarColors(
                    containerColor = Color(0xFFF8FAFC),
                    titleContentColor = Color(0xFF0F172A)
                )
            )
        },
        containerColor = Color(0xFFF8FAFC)
    ) { padding ->
        Box(modifier = Modifier.fillMaxSize().padding(padding)) {
            if (isLoading) {
                CircularProgressIndicator(modifier = Modifier.align(Alignment.Center), color = Color(0xFF2563EB))
            } else if (error != null) {
                Column(
                    modifier = Modifier.fillMaxSize().padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Icon(Icons.Default.Error, contentDescription = null, tint = Color(0xFFEF4444), modifier = Modifier.size(48.dp))
                    Spacer(modifier = Modifier.height(16.dp))
                    Text(error!!, color = Color(0xFFEF4444), textAlign = androidx.compose.ui.text.style.TextAlign.Center)
                    Spacer(modifier = Modifier.height(24.dp))
                    Button(
                        onClick = { viewModel.loadUsers() },
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF2563EB))
                    ) {
                        Text("Retry", fontWeight = FontWeight.Bold)
                    }
                }
            } else if (users.isEmpty()) {
                Column(
                    modifier = Modifier.fillMaxSize().padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Icon(Icons.Default.Person, contentDescription = null, tint = Color(0xFF94A3B8), modifier = Modifier.size(48.dp))
                    Spacer(modifier = Modifier.height(16.dp))
                    Text("No users found in database.", color = Color(0xFF64748B), fontWeight = FontWeight.Bold)
                }
            } else {
                Column(
                    modifier = Modifier
                        .widthIn(max = 960.dp)
                        .fillMaxWidth()
                        .align(Alignment.TopCenter)
                        .padding(horizontal = 16.dp)
                ) {
                    if (!canManageRoles) {
                        Surface(
                            color = Color(0xFFEFF6FF),
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, Color(0xFF2563EB).copy(alpha = 0.2f)),
                            modifier = Modifier.fillMaxWidth().padding(top = 12.dp, bottom = 4.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(Icons.Default.Info, contentDescription = null, tint = Color(0xFF2563EB), modifier = Modifier.size(18.dp))
                                Text(
                                    text = "Viewing as Sub-Admin. Role changes require Super Admin privileges.",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color(0xFF1E40AF),
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }

                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(vertical = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items(users) { user ->
                            val isOnline = activeEntries.any { it.userId == user.id }
                            val isSelf = user.id == currentUser?.id || (currentUser?.email != null && user.email.equals(currentUser?.email, ignoreCase = true))

                            val todayTaskCount = remember(workOrders, user.id, todayStr, user.role) {
                                if (user.role != Role.TECHNICIAN || user.isAdmin) {
                                    0
                                } else {
                                    workOrders.count { order ->
                                        val isAssignedToUser = order.technicianId == user.id || order.assignedTechnicians.any { it.id == user.id }
                                        val isToday = order.scheduledAt?.startsWith(todayStr) == true ||
                                            (order.scheduledAt.isNullOrBlank() && order.assignedAt?.startsWith(todayStr) == true)
                                        isAssignedToUser && isToday
                                    }
                                }
                            }

                            UserItem(
                                user = user,
                                isOnline = isOnline,
                                isSelf = isSelf,
                                todayTaskCount = todayTaskCount,
                                canManageRoles = canManageRoles,
                                canManageSchedule = canManageSchedule,
                                onRoleManageClick = {
                                    if (!isSelf) {
                                        selectedTargetRole = if (user.role == Role.TECHNICIAN) Role.ADMIN else if (user.role == Role.ADMIN) Role.TECHNICIAN else Role.ADMIN
                                        userToManageRole = user
                                    }
                                },
                                onScheduleConfigClick = {
                                    scheduleDaysText = user.availabilityDays.joinToString(",")
                                    scheduleTimeZoneText = user.availabilityTimeZone ?: ""
                                    scheduleStartText = user.availabilityStart ?: ""
                                    scheduleEndText = user.availabilityEnd ?: ""
                                    unavailableDatesText = user.unavailableDates.joinToString(", ")
                                    certificationsText = user.certifications.joinToString(", ")
                                    travelBufferText = user.travelBufferMinutes.toString()
                                    scheduleConfigError = null
                                    technicianToConfigure = user
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun UserItem(
    user: User, 
    isOnline: Boolean, 
    isSelf: Boolean = false,
    todayTaskCount: Int = 0,
    canManageRoles: Boolean = true,
    canManageSchedule: Boolean = false,
    onRoleManageClick: () -> Unit,
    onScheduleConfigClick: () -> Unit = {}
) {
    val uriHandler = LocalUriHandler.current
    val dialablePhoneNumber = user.phoneNumber.filter { it.isDigit() || it == '+' }
    val isSuperAdmin = user.role == Role.SUPER_ADMIN || user.role == Role.SUPERADMIN
    val isAdmin = isSuperAdmin || user.role == Role.ADMIN || user.role == Role.SUBADMIN || user.role == Role.SUB_ADMIN || user.isAdmin
    val isCallTarget = !isSelf && user.role in setOf(Role.TECHNICIAN, Role.ADMIN, Role.SUBADMIN, Role.SUB_ADMIN)

    val roleBadgeColor = when {
        isSuperAdmin -> Color(0xFF7C3AED)
        isAdmin -> Color(0xFF10B981)
        else -> Color(0xFF64748B)
    }

    val roleBadgeBg = when {
        isSuperAdmin -> Color(0xFFF3E8FF)
        isAdmin -> Color(0xFFECFDF5)
        else -> Color(0xFFF1F5F9)
    }

    val roleTitleText = when {
        isSuperAdmin -> "SUPER ADMIN"
        isAdmin -> "ADMIN"
        else -> "TECHNICIAN"
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        border = BorderStroke(1.dp, Color(0xFFE2E8F0))
    ) {
        Row(
            modifier = Modifier.padding(16.dp).fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box {
                Surface(
                    modifier = Modifier.size(52.dp),
                    shape = RoundedCornerShape(16.dp),
                    color = roleBadgeBg
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = when {
                                isSuperAdmin -> Icons.Default.VerifiedUser
                                isAdmin -> Icons.Default.Shield
                                else -> Icons.Default.Person
                            },
                            contentDescription = null,
                            tint = roleBadgeColor,
                            modifier = Modifier.size(26.dp)
                        )
                    }
                }
                if (isOnline) {
                    Box(
                        modifier = Modifier
                            .size(12.dp)
                            .clip(CircleShape)
                            .background(Color(0xFF10B981))
                            .border(1.5.dp, Color.White, CircleShape)
                            .align(Alignment.TopEnd)
                    )
                }
            }
            
            Spacer(modifier = Modifier.width(14.dp))
            
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "${user.firstName} ${user.lastName}".trim().ifEmpty { "User" },
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Black,
                    color = Color(0xFF0F172A),
                    fontSize = 16.sp
                )
                Text(
                    text = user.email.ifBlank { "No email" },
                    style = MaterialTheme.typography.bodySmall,
                    color = Color(0xFF64748B),
                    fontWeight = FontWeight.Medium
                )
                Spacer(modifier = Modifier.height(6.dp))
                
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Surface(
                        color = roleBadgeBg,
                        shape = RoundedCornerShape(100.dp),
                        border = BorderStroke(1.dp, roleBadgeColor.copy(alpha = 0.3f))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = when {
                                    isSuperAdmin -> Icons.Default.Shield
                                    isAdmin -> Icons.Default.Shield
                                    else -> Icons.Default.Engineering
                                },
                                contentDescription = null,
                                tint = roleBadgeColor,
                                modifier = Modifier.size(12.dp)
                            )
                            Text(
                                text = roleTitleText,
                                style = MaterialTheme.typography.labelSmall,
                                color = roleBadgeColor,
                                fontWeight = FontWeight.Black,
                                fontSize = 10.sp,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }

                    if (isOnline) {
                        Surface(
                            color = Color(0xFFECFDF5),
                            shape = RoundedCornerShape(100.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(6.dp)
                                        .clip(CircleShape)
                                        .background(Color(0xFF10B981))
                                )
                                Text(
                                    text = "Online",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color(0xFF059669),
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 10.sp,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        }
                    }

                    if (user.role == Role.TECHNICIAN && !isAdmin) {
                        Surface(
                            color = if (todayTaskCount > 0) Color(0xFFEFF6FF) else Color(0xFFF8FAFC),
                            shape = RoundedCornerShape(100.dp),
                            border = BorderStroke(1.dp, if (todayTaskCount > 0) Color(0xFF2563EB).copy(alpha = 0.3f) else Color(0xFFCBD5E1))
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Event,
                                    contentDescription = null,
                                    tint = if (todayTaskCount > 0) Color(0xFF2563EB) else Color(0xFF64748B),
                                    modifier = Modifier.size(11.dp)
                                )
                                Text(
                                    text = if (todayTaskCount == 1) "1 Task Today" else "$todayTaskCount Tasks Today",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (todayTaskCount > 0) Color(0xFF1D4ED8) else Color(0xFF64748B),
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 10.sp,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        }
                    }
                }
            }

            // Keep card actions aligned at the lower-right edge.
            Column(
                horizontalAlignment = Alignment.End,
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (isSelf) {
                    Surface(
                        color = Color(0xFFF1F5F9),
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, Color(0xFFE2E8F0))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(Icons.Default.Person, contentDescription = null, tint = Color(0xFF64748B), modifier = Modifier.size(14.dp))
                            Text(
                                text = "You",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF64748B)
                            )
                        }
                    }
                } else if (canManageRoles) {
                    Surface(
                        onClick = onRoleManageClick,
                        shape = RoundedCornerShape(12.dp),
                        color = if (isAdmin) Color(0xFFFEF2F2) else Color(0xFFEFF6FF),
                        border = BorderStroke(1.dp, if (isAdmin) Color(0xFFFCA5A5).copy(alpha = 0.5f) else Color(0xFF2563EB).copy(alpha = 0.3f))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = if (isAdmin) Icons.Default.TrendingDown else Icons.Default.TrendingUp,
                                contentDescription = "Change Role",
                                tint = if (isAdmin) Color(0xFFEF4444) else Color(0xFF2563EB),
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = if (isSuperAdmin) "Manage" else if (isAdmin) "Demote" else "Promote",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = if (isAdmin) Color(0xFFEF4444) else Color(0xFF2563EB)
                            )
                        }
                    }
                }

                if (isCallTarget) {
                    val hasPhoneNumber = dialablePhoneNumber.isNotBlank()
                    val callColor = if (hasPhoneNumber) Color(0xFF059669) else Color(0xFF94A3B8)

                    Surface(
                        onClick = {
                            if (hasPhoneNumber) {
                                runCatching { uriHandler.openUri("tel:$dialablePhoneNumber") }
                            }
                        },
                        enabled = hasPhoneNumber,
                        color = if (hasPhoneNumber) Color(0xFFECFDF5) else Color(0xFFF1F5F9),
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, callColor.copy(alpha = 0.3f)),
                        modifier = Modifier.heightIn(min = 40.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Call,
                                contentDescription = null,
                                tint = callColor,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = if (hasPhoneNumber) "Call" else "No phone",
                                style = MaterialTheme.typography.labelSmall,
                                color = callColor,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun RoleOptionTile(
    title: String,
    description: String,
    isSelected: Boolean,
    accentColor: Color,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(14.dp),
        color = if (isSelected) accentColor.copy(alpha = 0.08f) else Color(0xFFF8FAFC),
        border = BorderStroke(1.dp, if (isSelected) accentColor else Color(0xFFE2E8F0)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            RadioButton(
                selected = isSelected,
                onClick = onClick,
                colors = RadioButtonDefaults.colors(selectedColor = accentColor)
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(title, fontWeight = FontWeight.Black, fontSize = 14.sp, color = Color(0xFF0F172A))
                Text(description, style = MaterialTheme.typography.labelSmall, color = Color(0xFF64748B), lineHeight = 16.sp)
            }
        }
    }
}
