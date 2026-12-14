package com.yoga.firesafety.shared.presentation.admin

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.yoga.firesafety.shared.domain.model.WorkOrderStatus
import com.yoga.firesafety.shared.presentation.dashboard.WorkOrderViewModel
import com.yoga.firesafety.shared.presentation.dashboard.WorkOrderScheduleItem
import com.yoga.firesafety.shared.presentation.dashboard.CalendarRibbon
import com.yoga.firesafety.shared.presentation.dashboard.DispatchChatScreen
import org.koin.compose.viewmodel.koinViewModel
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import kotlinx.datetime.DatePeriod
import kotlinx.datetime.plus
import kotlin.time.Clock
import kotlin.time.Instant as KotlinxInstant

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdminDashboardScreen(
    currentUserId: String,
    currentUserName: String,
    onLogout: () -> Unit,
    onCreateOrderClick: () -> Unit,
    onManageUsersClick: () -> Unit,
    onWorkOrderClick: (String) -> Unit,
    viewModel: WorkOrderViewModel = koinViewModel()
) {
    val workOrders by viewModel.workOrders.collectAsState()
    val activeEntries by viewModel.activeEntries.collectAsState()
    val allUsers by viewModel.allUsers.collectAsState()
    val messages by viewModel.messages.collectAsState()
    val onlineTechCount = activeEntries.map { it.userId }.distinct().size

    var showLogoutDialog by remember { mutableStateOf(false) }
    var showMessageDialog by remember { mutableStateOf(false) }
    var selectedTabIndex by remember { mutableStateOf(0) }
    var filterByDate by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        viewModel.setTechnicianFilter(currentUserId, isAdmin = true)
        viewModel.refresh()
    }

    val today = remember { 
        KotlinxInstant.fromEpochMilliseconds(Clock.System.now().toEpochMilliseconds())
            .toLocalDateTime(TimeZone.currentSystemDefault())
            .date 
    }
    val viewModelSelectedDate by viewModel.selectedDate.collectAsState()
    val selectedDate = viewModelSelectedDate ?: today

    val dateRange = remember { 
        (-60..60).map { today.plus(DatePeriod(days = it)) } 
    }
    val calendarScrollState = rememberLazyListState(initialFirstVisibleItemIndex = 57)

    LaunchedEffect(selectedDate) {
        val todayIndex = dateRange.indexOf(selectedDate)
        if (todayIndex != -1) {
            calendarScrollState.scrollToItem((todayIndex - 2).coerceAtLeast(0))
        }
    }

    val unassignedOrders = remember(workOrders, selectedDate, filterByDate) {
        workOrders.filter { order ->
            order.status == WorkOrderStatus.NEW && (
                !filterByDate || 
                order.scheduledAt.isNullOrBlank() || 
                order.scheduledAt.startsWith(selectedDate.toString())
            )
        }
    }

    val assignedOrders = remember(workOrders, selectedDate, filterByDate) {
        workOrders.filter { order ->
            val isAssignedStatus = order.status == WorkOrderStatus.ASSIGNED || 
                order.status == WorkOrderStatus.STARTED || 
                order.status == WorkOrderStatus.IN_PROGRESS ||
                order.status == WorkOrderStatus.ACCEPTED ||
                order.status == WorkOrderStatus.EN_ROUTE ||
                order.status == WorkOrderStatus.ON_SITE

            isAssignedStatus && (!filterByDate || order.scheduledAt?.startsWith(selectedDate.toString()) == true)
        }
    }

    val completedOrders = remember(workOrders, selectedDate, filterByDate) {
        workOrders.filter { order ->
            val isClosedStatus = order.status == WorkOrderStatus.COMPLETED || order.status == WorkOrderStatus.CANCELLED
            isClosedStatus && (!filterByDate || order.scheduledAt?.startsWith(selectedDate.toString()) == true || order.completedAt?.startsWith(selectedDate.toString()) == true)
        }
    }

    val filteredOrders = when (selectedTabIndex) {
        0 -> unassignedOrders
        1 -> assignedOrders
        2 -> completedOrders
        else -> emptyList()
    }

    Box(modifier = Modifier.fillMaxSize()) {
        Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = "Admin Portal",
                        fontWeight = FontWeight.Black,
                        fontSize = 22.sp,
                        color = Color(0xFF0F172A)
                    )
                },
                navigationIcon = {
                    Box(modifier = Modifier.padding(start = 16.dp, end = 12.dp)) {
                        Surface(
                            onClick = onManageUsersClick,
                            shape = CircleShape,
                            color = Color(0xFFEFF6FF),
                            border = BorderStroke(2.dp, Color(0xFF0284C7)),
                            modifier = Modifier.size(44.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Default.Person,
                                    contentDescription = "Profile",
                                    tint = Color(0xFF0284C7),
                                    modifier = Modifier.size(24.dp)
                                )
                            }
                        }
                        // Online indicator dot
                        Box(
                            modifier = Modifier
                                .size(10.dp)
                                .align(Alignment.TopEnd)
                                .background(Color(0xFF10B981), CircleShape)
                                .border(1.5.dp, Color.White, CircleShape)
                        )
                    }
                },
                actions = {
                    val unreadCount = messages.count { !it.isRead && it.senderId != "ADMIN" }

                    Row(
                        modifier = Modifier.padding(end = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box {
                            Surface(
                                onClick = {
                                    println("AdminDashboard: Message icon tapped!")
                                    showMessageDialog = true
                                },
                                shape = RoundedCornerShape(12.dp),
                                color = Color.White,
                                border = BorderStroke(1.dp, Color(0xFFE2E8F0)),
                                shadowElevation = 1.dp,
                                modifier = Modifier.size(42.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Default.Email,
                                        contentDescription = "Dispatch Console",
                                        tint = Color(0xFF0284C7),
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }

                            if (unreadCount > 0) {
                                Surface(
                                    onClick = {
                                        println("AdminDashboard: Badge tapped!")
                                        showMessageDialog = true
                                    },
                                    color = Color(0xFFEF4444),
                                    shape = CircleShape,
                                    border = BorderStroke(1.5.dp, Color.White),
                                    modifier = Modifier
                                        .align(Alignment.TopEnd)
                                        .offset(x = 4.dp, y = (-4).dp)
                                        .sizeIn(minWidth = 18.dp, minHeight = 18.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 4.dp)) {
                                        Text(
                                            text = if (unreadCount > 9) "9+" else unreadCount.toString(),
                                            color = Color.White,
                                            fontWeight = FontWeight.Black,
                                            fontSize = 10.sp
                                        )
                                    }
                                }
                            }
                        }

                        IconButton(
                            onClick = { showLogoutDialog = true },
                            modifier = Modifier
                                .size(42.dp)
                                .background(Color(0xFFFEF2F2), RoundedCornerShape(12.dp))
                                .border(1.dp, Color(0xFFFCA5A5).copy(alpha = 0.4f), RoundedCornerShape(12.dp))
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ExitToApp,
                                contentDescription = "Logout",
                                tint = Color(0xFFEF4444),
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = Color(0xFFF8FAFC),
                    titleContentColor = Color(0xFF0F172A)
                )
            )
        },
        floatingActionButton = {
            Button(
                onClick = onCreateOrderClick,
                shape = RoundedCornerShape(100.dp),
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF0284C7)),
                elevation = ButtonDefaults.buttonElevation(defaultElevation = 6.dp),
                modifier = Modifier
                    .fillMaxWidth(0.88f)
                    .height(54.dp)
            ) {
                Row(
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Default.Add,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(22.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "NEW WORK ORDER",
                        color = Color.White,
                        fontWeight = FontWeight.Black,
                        fontSize = 15.sp,
                        letterSpacing = 1.2.sp
                    )
                }
            }
        },
        floatingActionButtonPosition = FabPosition.Center,
        containerColor = Color(0xFFF8FAFC)
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(Color(0xFFF8FAFC))
                .padding(padding)
        ) {
            Spacer(modifier = Modifier.height(8.dp))

            // Metrics Row (Matching reference screenshot)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Left Stat Card: Active Orders
                ExactMetricCard(
                    value = workOrders.count { it.status != WorkOrderStatus.COMPLETED && it.status != WorkOrderStatus.CANCELLED }.toString(),
                    line1 = "Active",
                    line2 = "Orders",
                    icon = Icons.Default.AssignmentTurnedIn,
                    iconBgColor = Color(0xFFEFF6FF),
                    iconTint = Color(0xFF0284C7),
                    modifier = Modifier.weight(1f)
                )

                // Right Stat Card: Techs Online
                ExactMetricCard(
                    value = onlineTechCount.toString(),
                    line1 = "Techs",
                    line2 = "Online",
                    icon = Icons.Default.Group,
                    iconBgColor = Color(0xFFF1F5F9),
                    iconTint = Color(0xFF475569),
                    modifier = Modifier.weight(1f)
                )
            }

            Spacer(modifier = Modifier.height(20.dp))

            // Schedule Timeline Header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Schedule Timeline",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Black,
                    color = Color(0xFF0F172A),
                    fontSize = 20.sp
                )
                Text(
                    text = "Today",
                    color = Color(0xFF0284C7),
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp,
                    modifier = Modifier.clickable {
                        viewModel.updateSelectedDate(today)
                        filterByDate = true
                    }
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Calendar Strip (Light Mode)
            CalendarRibbon(
                selectedDate = selectedDate,
                dateRange = dateRange,
                scrollState = calendarScrollState,
                workOrders = workOrders,
                isLightTheme = true,
                onDateSelected = { 
                    viewModel.updateSelectedDate(it)
                    filterByDate = true
                }
            )

            Spacer(modifier = Modifier.height(20.dp))

            // Custom Tab Filters Row
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                ExactTabPill(
                    title = "UNASSIGNED",
                    count = unassignedOrders.size,
                    isSelected = selectedTabIndex == 0,
                    onClick = { selectedTabIndex = 0 },
                    modifier = Modifier.weight(1f)
                )
                ExactTabPill(
                    title = "ASSIGNED",
                    count = assignedOrders.size,
                    isSelected = selectedTabIndex == 1,
                    onClick = { selectedTabIndex = 1 },
                    modifier = Modifier.weight(1f)
                )
                ExactTabPill(
                    title = "CLOSED",
                    count = completedOrders.size,
                    isSelected = selectedTabIndex == 2,
                    onClick = { selectedTabIndex = 2 },
                    modifier = Modifier.weight(1f)
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Work Orders List / Empty State
            if (filteredOrders.isEmpty()) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .padding(bottom = 60.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Surface(
                        modifier = Modifier.size(64.dp),
                        shape = CircleShape,
                        color = Color(0xFFF1F5F9),
                        border = BorderStroke(1.dp, Color(0xFFE2E8F0))
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Default.ContentPaste,
                                contentDescription = null,
                                tint = Color(0xFF94A3B8),
                                modifier = Modifier.size(28.dp)
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(16.dp))
                    Text(
                        text = "No work orders found",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF0F172A),
                        fontSize = 17.sp
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "Tap + New Work Order to create\nand assign a task",
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color(0xFF64748B),
                        textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                        fontSize = 14.sp
                    )
                }
            } else {
                LazyColumn(
                    modifier = Modifier.weight(1f),
                    contentPadding = PaddingValues(bottom = 80.dp, top = 4.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(filteredOrders) { order ->
                        WorkOrderScheduleItem(
                            order = order,
                            isAdmin = true,
                            onClick = { onWorkOrderClick(order.id) }
                        )
                    }
                }
            }
        }

    }

    if (showMessageDialog) {
        LaunchedEffect(messages) {
            messages.filter { !it.isRead && it.senderId != currentUserId }.forEach { msg ->
                viewModel.markMessageAsRead(msg.id)
            }
        }

        DispatchChatScreen(
            messages = messages,
            userId = currentUserId,
            fullName = currentUserName,
            allUsers = allUsers,
            isAdmin = true,
            onDismiss = { showMessageDialog = false },
            onSendMessage = { messageId, text, recipientId, mediaUrl, mediaType, mediaUrls, mediaTypes ->
                viewModel.sendMessage(
                    messageId = messageId,
                    senderId = currentUserId,
                    senderName = currentUserName,
                    recipientId = recipientId,
                    text = text,
                    mediaUrl = mediaUrl,
                    mediaType = mediaType,
                    mediaUrls = mediaUrls,
                    mediaTypes = mediaTypes
                )
            },
            onMarkAsRead = { messageId ->
                viewModel.markMessageAsRead(messageId)
            }
        )
    }

    if (showLogoutDialog) {
        AlertDialog(
            onDismissRequest = { showLogoutDialog = false },
            title = { Text("Logout Confirmation", fontWeight = FontWeight.Bold) },
            text = { Text("Are you sure you want to logout from Admin Portal?") },
            confirmButton = {
                Button(
                    onClick = {
                        showLogoutDialog = false
                        onLogout()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFEF4444))
                ) {
                    Text("Logout", fontWeight = FontWeight.Bold, color = Color.White)
                }
            },
            dismissButton = {
                TextButton(onClick = { showLogoutDialog = false }) {
                    Text("Cancel", color = Color(0xFF64748B))
                }
            },
            containerColor = Color.White,
            shape = RoundedCornerShape(20.dp)
        )
    }
}
}

@Composable
private fun ExactMetricCard(
    value: String,
    line1: String,
    line2: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    iconBgColor: Color,
    iconTint: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.height(96.dp),
        shape = RoundedCornerShape(20.dp),
        color = Color.White,
        border = BorderStroke(1.dp, Color(0xFFE2E8F0)),
        shadowElevation = 1.dp
    ) {
        Row(
            modifier = Modifier
                .padding(horizontal = 16.dp)
                .fillMaxSize(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                color = iconBgColor,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.size(48.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(icon, contentDescription = null, tint = iconTint, modifier = Modifier.size(24.dp))
                }
            }
            Spacer(modifier = Modifier.width(16.dp))
            Column {
                Text(
                    text = value,
                    color = Color(0xFF0F172A),
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Black,
                    fontSize = 28.sp
                )
                Text(
                    text = line1,
                    color = Color(0xFF64748B),
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    fontSize = 12.sp,
                    lineHeight = 14.sp
                )
                Text(
                    text = line2,
                    color = Color(0xFF64748B),
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    fontSize = 12.sp,
                    lineHeight = 14.sp
                )
            }
        }
    }
}

@Composable
private fun ExactTabPill(
    title: String,
    count: Int,
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .clickable(onClick = onClick)
            .padding(vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Text(
                text = title,
                color = if (isSelected) Color(0xFF0284C7) else Color(0xFF64748B),
                fontWeight = FontWeight.ExtraBold,
                fontSize = 13.sp,
                maxLines = 1
            )
            Spacer(modifier = Modifier.width(6.dp))
            Surface(
                color = if (isSelected) Color(0xFFEFF6FF) else Color(0xFFF1F5F9),
                shape = RoundedCornerShape(100.dp)
            ) {
                Text(
                    text = count.toString(),
                    color = if (isSelected) Color(0xFF0284C7) else Color(0xFF64748B),
                    fontWeight = FontWeight.Black,
                    fontSize = 11.sp,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                )
            }
        }

        Spacer(modifier = Modifier.height(6.dp))

        // Active Underline Indicator
        Box(
            modifier = Modifier
                .fillMaxWidth(0.85f)
                .height(3.dp)
                .background(if (isSelected) Color(0xFF0284C7) else Color.Transparent, RoundedCornerShape(2.dp))
        )
    }
}
