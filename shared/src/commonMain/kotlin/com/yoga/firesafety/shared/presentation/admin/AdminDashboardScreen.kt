package com.yoga.firesafety.shared.presentation.admin

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.automirrored.filled.FormatListBulleted
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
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
        viewModel.setTechnicianFilter("ADMIN")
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

    if (showMessageDialog) {
        DispatchChatScreen(
            messages = messages,
            userId = "ADMIN",
            fullName = "Admin Dispatcher",
            allUsers = allUsers,
            isAdmin = true,
            onDismiss = { showMessageDialog = false },
            onSendMessage = { text, recipientId ->
                viewModel.sendMessage(
                    senderId = "ADMIN",
                    senderName = "Admin Dispatcher",
                    recipientId = recipientId,
                    text = text
                )
            }
        )
    }

    Scaffold(
        topBar = {
            CenterAlignedTopAppBar(
                title = {
                    Text("Admin Portal", fontWeight = FontWeight.Black)
                },
                navigationIcon = {
                    IconButton(onClick = onManageUsersClick) {
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.primary.copy(alpha = 0.1f),
                            modifier = Modifier.size(40.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(imageVector = Icons.Default.Person, contentDescription = "Manage Users", tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
                            }
                        }
                    }
                },
                actions = {
                    IconButton(onClick = { showMessageDialog = true }) {
                        Icon(Icons.Default.Email, contentDescription = "Dispatch Console", tint = MaterialTheme.colorScheme.primary)
                    }

                    IconButton(onClick = { showLogoutDialog = true }) {
                        Icon(Icons.AutoMirrored.Filled.ExitToApp, contentDescription = "Logout", tint = MaterialTheme.colorScheme.error)
                    }
                },
                colors = TopAppBarDefaults.centerAlignedTopAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface,
                    titleContentColor = MaterialTheme.colorScheme.onSurface
                )
            )
        },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = onCreateOrderClick,
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                shape = RoundedCornerShape(16.dp),
                icon = { Icon(Icons.Default.Add, contentDescription = null) },
                text = { Text("NEW WORK ORDER", fontWeight = FontWeight.Bold) }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
                .padding(padding)
        ) {
            // Metrics Bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                MetricCard(
                    title = "Active Orders",
                    value = workOrders.count { it.status != WorkOrderStatus.COMPLETED && it.status != WorkOrderStatus.CANCELLED }.toString(),
                    icon = Icons.Default.Assignment,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.weight(1f)
                )
                MetricCard(
                    title = "Techs Online",
                    value = onlineTechCount.toString(),
                    icon = Icons.Default.Person,
                    color = Color(0xFF10B981),
                    modifier = Modifier.weight(1f)
                )
            }

            // Calendar Strip Header
            Column(modifier = Modifier.padding(horizontal = 20.dp, vertical = 4.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Schedule Timeline",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Black,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        FilterChip(
                            selected = !filterByDate,
                            onClick = { filterByDate = !filterByDate },
                            label = { 
                                Text(
                                    text = if (!filterByDate) "ALL DATES" else "FILTER DATE", 
                                    style = MaterialTheme.typography.labelSmall, 
                                    fontWeight = FontWeight.ExtraBold
                                ) 
                            },
                            leadingIcon = {
                                Icon(
                                    if (!filterByDate) Icons.AutoMirrored.Filled.FormatListBulleted else Icons.Default.FilterList,
                                    contentDescription = null,
                                    modifier = Modifier.size(14.dp)
                                )
                            }
                        )
                        TextButton(
                            onClick = { 
                                viewModel.updateSelectedDate(today)
                                filterByDate = true 
                            }
                        ) {
                            Text("Today", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }

            // Calendar Strip
            CalendarRibbon(
                selectedDate = selectedDate,
                dateRange = dateRange,
                scrollState = calendarScrollState,
                workOrders = workOrders,
                onDateSelected = { 
                    viewModel.updateSelectedDate(it)
                    filterByDate = true
                }
            )

            Spacer(modifier = Modifier.height(12.dp))

            // Tab Filters
            TabRow(
                selectedTabIndex = selectedTabIndex,
                containerColor = MaterialTheme.colorScheme.surface,
                contentColor = MaterialTheme.colorScheme.primary,
                divider = {}
            ) {
                Tab(
                    selected = selectedTabIndex == 0,
                    onClick = { selectedTabIndex = 0 },
                    text = { Text("UNASSIGNED (${unassignedOrders.size})", fontWeight = FontWeight.Bold) }
                )
                Tab(
                    selected = selectedTabIndex == 1,
                    onClick = { selectedTabIndex = 1 },
                    text = { Text("ASSIGNED (${assignedOrders.size})", fontWeight = FontWeight.Bold) }
                )
                Tab(
                    selected = selectedTabIndex == 2,
                    onClick = { selectedTabIndex = 2 },
                    text = { Text("CLOSED (${completedOrders.size})", fontWeight = FontWeight.Bold) }
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Work Orders List
            if (filteredOrders.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = if (filterByDate) "No work orders scheduled for $selectedDate" else "No work orders found",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else {
                LazyColumn(
                    modifier = Modifier.weight(1f),
                    contentPadding = PaddingValues(horizontal = 20.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(filteredOrders) { order ->
                        WorkOrderScheduleItem(
                            order = order,
                            onClick = { onWorkOrderClick(order.id) }
                        )
                    }
                }
            }
        }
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
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) {
                    Text("Logout", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showLogoutDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }
}

@Composable
fun MetricCard(
    title: String,
    value: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    color: Color,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.1f))
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                color = color.copy(alpha = 0.12f),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.size(40.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(icon, contentDescription = null, tint = color, modifier = Modifier.size(20.dp))
                }
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column {
                Text(
                    text = value,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Black
                )
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}
