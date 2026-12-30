package com.yoga.firesafety.shared.presentation.dashboard

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.*
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.learningapp.firesafetyservicemanagement.getPlatform
import com.yoga.firesafety.shared.domain.model.WorkOrder
import com.yoga.firesafety.shared.presentation.MainViewModel
import com.yoga.firesafety.shared.presentation.AuthState
import com.yoga.firesafety.shared.presentation.dashboard.MoreScreen
import kotlinx.coroutines.launch
import kotlin.time.Clock
import kotlinx.datetime.TimeZone
import kotlinx.datetime.atStartOfDayIn
import kotlinx.datetime.toLocalDateTime
import kotlinx.datetime.LocalDate
import kotlinx.datetime.DatePeriod
import kotlinx.datetime.plus
import kotlin.time.Instant as KotlinxInstant
import kotlinx.datetime.*
import org.koin.compose.viewmodel.koinViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WorkOrderListScreen(
    onWorkOrderClick: (WorkOrder) -> Unit,
    onLogout: () -> Unit,
    viewModel: WorkOrderViewModel = koinViewModel(),
    mainViewModel: MainViewModel = koinViewModel(),
    timesheetViewModel: TimesheetViewModel = koinViewModel()
) {
    val authState by mainViewModel.authState.collectAsState()
    val userId = (authState as? AuthState.Authenticated)?.session?.userId ?: ""
    val workOrders by viewModel.technicianWorkOrders.collectAsState()
    val selectedTabIndex by viewModel.selectedTabIndex.collectAsState()
    
    val fullName = remember(authState) {
        (authState as? AuthState.Authenticated)?.session?.let {
            "${it.firstName ?: ""} ${it.lastName ?: ""}".trim().ifEmpty { it.email }
        } ?: "Technician"
    }
    
    LaunchedEffect(userId) {
        if (userId.isNotEmpty()) {
            viewModel.setTechnicianFilter(userId)
            viewModel.refresh()
        }
    }
    
    val today = remember { 
        KotlinxInstant.fromEpochMilliseconds(Clock.System.now().toEpochMilliseconds())
            .toLocalDateTime(TimeZone.currentSystemDefault())
            .date 
    }
    val scope = rememberCoroutineScope()
    val viewModelSelectedDate by viewModel.selectedDate.collectAsState()
    val selectedDate = viewModelSelectedDate ?: today
    var showLogoutDialog by remember { mutableStateOf(false) }
    
    // Luxury custom inner tab filter state: 0 = All Tasks, 1 = Live, 2 = Upcoming
    var selectedTaskFilterIndex by remember { mutableStateOf(0) }
    
    // Full-screen map state
    var isFullScreenMapOpen by remember { mutableStateOf(false) }
    
    // Schedule specific toggle: 0 = Day, 1 = List, 2 = Map
    var scheduleViewType by remember { mutableStateOf(0) }
    
    val datePickerState = rememberDatePickerState(
        initialSelectedDateMillis = selectedDate.atStartOfDayIn(TimeZone.currentSystemDefault()).toEpochMilliseconds()
    )
    var showDatePicker by remember { mutableStateOf(false) }

    // Calendar Scrolling State
    val dateRange = remember { 
        (-60..60).map { today.plus(DatePeriod(days = it)) } 
    }
    val calendarScrollState = rememberLazyListState(initialFirstVisibleItemIndex = 57)
    
    LaunchedEffect(selectedDate) {
        val dateIndex = dateRange.indexOf(selectedDate)
        if (dateIndex != -1) {
            calendarScrollState.scrollToItem((dateIndex - 2).coerceAtLeast(0))
        }
    }
    
    val visibleMonthDate by remember {
        derivedStateOf {
            val index = calendarScrollState.firstVisibleItemIndex
            if (index in dateRange.indices) dateRange[index] else today
        }
    }

    LaunchedEffect(Unit) {
        val todayIndex = dateRange.indexOf(today)
        if (todayIndex != -1) {
            calendarScrollState.scrollToItem(todayIndex - 2)
        }
    }

    val hasLiveTask = remember(workOrders) {
        workOrders.any { it.status.name == "STARTED" || it.status.name == "IN_PROGRESS" || it.status.name == "LIVE" }
    }

    LaunchedEffect(userId) {
        if (userId.isNotEmpty()) {
            viewModel.setTechnicianFilter(userId)
        }
    }

    val messages by viewModel.messages.collectAsState()
    val allUsers by viewModel.allUsers.collectAsState()
    val unreadCount = messages.count { !it.isRead && it.senderId != userId && (it.recipientId == userId || it.recipientId == "ALL" || it.recipientId == "ADMIN") }
    var showChatDialog by remember { mutableStateOf(false) }



    val currentViewWorkOrders = remember(workOrders, selectedDate, selectedTabIndex) {
        when (selectedTabIndex) {
            0 -> { // Home Tab: Show all active work orders assigned to technician
                workOrders.filter { it.status != com.yoga.firesafety.shared.domain.model.WorkOrderStatus.COMPLETED && it.status != com.yoga.firesafety.shared.domain.model.WorkOrderStatus.CANCELLED }
            }
            1 -> { // Schedule (Both Day View, List Agenda and Map filter by selected date)
                workOrders.filter { it.scheduledAt?.startsWith(selectedDate.toString()) == true }
            }
            2 -> { // Timesheet/Archive
                workOrders.filter { it.status == com.yoga.firesafety.shared.domain.model.WorkOrderStatus.COMPLETED }
            }
            else -> workOrders
        }
    }

    val filteredList = remember(currentViewWorkOrders, selectedTaskFilterIndex) {
        currentViewWorkOrders.filter { order ->
            when (selectedTaskFilterIndex) {
                1 -> order.status.name == "STARTED" || order.status.name == "IN_PROGRESS" || order.status.name == "LIVE"
                2 -> order.status.name != "STARTED" && order.status.name != "IN_PROGRESS" && order.status.name != "LIVE" && order.status != com.yoga.firesafety.shared.domain.model.WorkOrderStatus.COMPLETED
                3 -> order.status == com.yoga.firesafety.shared.domain.model.WorkOrderStatus.COMPLETED
                else -> true
            }
        }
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

    Scaffold(
        topBar = {
            if (selectedTabIndex == 1) {
                Surface(
                    color = if (selectedTabIndex == 3) Color.Transparent else Color(0xFFF8F9FB),
                    shadowElevation = 0.dp
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .statusBarsPadding()
                            .padding(horizontal = 20.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Start
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.clickable { showDatePicker = true },
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = "${visibleMonthDate.month.name.lowercase().replaceFirstChar { it.uppercase() }} ${visibleMonthDate.year}",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Black,
                                color = Color(0xFF131A30),
                                fontSize = 16.sp
                            )
                            Icon(
                                Icons.Default.KeyboardArrowDown,
                                contentDescription = null,
                                tint = Color(0xFF131A30).copy(alpha = 0.4f),
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
            }
        },
        containerColor = if (selectedTabIndex == 3) Color(0xFF070A13) else Color(0xFFF8F9FB)
    ) { padding ->
        Box(modifier = Modifier.fillMaxSize().background(if (selectedTabIndex == 3) Color(0xFF070A13) else Color(0xFFF8F9FB))) {
            Column(modifier = Modifier.padding(padding)) {
                if (selectedTabIndex == 1) {
                    // Schedule Specific Header Features
                    LuxuryDayListToggle(
                        selected = scheduleViewType,
                        onSelected = { scheduleViewType = it }
                    )
                    
                    Box(modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp)) {
                        Text(
                            "Go to Today",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF3B82F6),
                            modifier = Modifier.align(Alignment.CenterStart).clickable { 
                                viewModel.updateSelectedDate(today)
                                val todayIndex = dateRange.indexOf(today)
                                if (todayIndex != -1) {
                                    scope.launch {
                                        calendarScrollState.animateScrollToItem(maxOf(0, todayIndex - 2))
                                    }
                                }
                            }
                        )
                    }

                    CalendarRibbon(
                        selectedDate = selectedDate, 
                        dateRange = dateRange,
                        scrollState = calendarScrollState,
                        workOrders = workOrders,
                        onDateSelected = { viewModel.updateSelectedDate(it) }
                    )
                    
                    if (showDatePicker) {
                        DatePickerDialog(
                            onDismissRequest = { showDatePicker = false },
                            confirmButton = {
                                TextButton(onClick = {
                                    datePickerState.selectedDateMillis?.let {
                                        val newDate = KotlinxInstant.fromEpochMilliseconds(it).toLocalDateTime(TimeZone.UTC).date
                                        viewModel.updateSelectedDate(newDate)
                                    }
                                    showDatePicker = false
                                }) {
                                    Text("OK", fontWeight = FontWeight.Bold)
                                }
                            },
                            dismissButton = {
                                TextButton(onClick = { showDatePicker = false }) {
                                    Text("Cancel")
                                }
                            }
                        ) {
                            DatePicker(state = datePickerState)
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))
                    
                    // Premium Technician Profile Card
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp),
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = Color.White),
                        border = androidx.compose.foundation.BorderStroke(1.dp, Color.Black.copy(alpha = 0.05f)),
                        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(modifier = Modifier.size(36.dp)) {
                                Surface(
                                    modifier = Modifier.fillMaxSize(),
                                    shape = RoundedCornerShape(10.dp),
                                    color = Color(0xFFF59E0B) // Amber
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Text(
                                            text = fullName.split(" ").mapNotNull { it.firstOrNull()?.uppercase() }.joinToString("").take(2),
                                            fontWeight = FontWeight.Black,
                                            color = Color.Black,
                                            style = MaterialTheme.typography.bodyMedium
                                        )
                                    }
                                }
                                // Online status dot
                                Surface(
                                    modifier = Modifier.size(10.dp).align(Alignment.BottomEnd).offset(x = 2.dp, y = 2.dp),
                                    shape = CircleShape,
                                    color = Color(0xFF10B981),
                                    border = androidx.compose.foundation.BorderStroke(2.dp, Color.White)
                                ) {}
                            }
                            
                            Spacer(modifier = Modifier.width(12.dp))
                            
                            Column(modifier = Modifier.weight(1f)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        text = fullName.lowercase(),
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Black,
                                        color = Color(0xFF131A30),
                                        fontSize = 15.sp
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Icon(Icons.Default.CheckCircle, contentDescription = "Verified", tint = Color(0xFF3B82F6), modifier = Modifier.size(16.dp))
                                }
                                Text(
                                    text = "Senior Field Inspector • Shift: Day",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color(0xFF131A30).copy(alpha = 0.4f),
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 10.sp
                                )
                            }
                            
                            Surface(
                                color = Color(0xFFF8F9FB),
                                shape = RoundedCornerShape(8.dp),
                                border = androidx.compose.foundation.BorderStroke(1.dp, Color.Black.copy(alpha = 0.05f))
                            ) {
                                Text(
                                    text = currentViewWorkOrders.size.toString(),
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Black,
                                    color = Color(0xFF131A30),
                                    fontSize = 11.sp
                                )
                            }
                        }
                    }
                    
                    Spacer(modifier = Modifier.height(10.dp))

                    if (scheduleViewType != 2) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState())
                                .padding(horizontal = 16.dp, vertical = 4.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            val liveCount = currentViewWorkOrders.count { it.status.name == "STARTED" || it.status.name == "IN_PROGRESS" || it.status.name == "LIVE" }
                            val upcomingCount = currentViewWorkOrders.count { it.status.name != "STARTED" && it.status.name != "IN_PROGRESS" && it.status.name != "LIVE" && it.status != com.yoga.firesafety.shared.domain.model.WorkOrderStatus.COMPLETED }
                            val completedCount = currentViewWorkOrders.count { it.status == com.yoga.firesafety.shared.domain.model.WorkOrderStatus.COMPLETED }

                            FilterChipModern("All Tasks", currentViewWorkOrders.size.toString(), selectedTaskFilterIndex == 0) { selectedTaskFilterIndex = 0 }
                            FilterChipModern("Live", liveCount.toString(), selectedTaskFilterIndex == 1, showDot = true) { selectedTaskFilterIndex = 1 }
                            FilterChipModern("Upcoming", upcomingCount.toString(), selectedTaskFilterIndex == 2) { selectedTaskFilterIndex = 2 }
                            FilterChipModern("Completed", completedCount.toString(), selectedTaskFilterIndex == 3) { selectedTaskFilterIndex = 3 }
                        }
                    }
                }
                
                Box(modifier = Modifier.weight(1f)) {
                    when(selectedTabIndex) {
                        0 -> TechnicianMapHomeTab(
                            workOrders = workOrders,
                            viewModel = viewModel,
                            userId = userId,
                            fullName = fullName,
                            unreadCount = unreadCount,
                            onOpenChat = { showChatDialog = true }
                        )
                        1 -> {
                            Column(modifier = Modifier.fillMaxSize()) {
                                when (scheduleViewType) {
                                    0 -> {
                                        if (filteredList.isEmpty()) {
                                            EmptyStateView(message = "No tasks have been assigned to you for this date")
                                        } else {
                                            DayViewTimeline(
                                                workOrders = filteredList,
                                                technicianName = fullName,
                                                onOrderClick = { onWorkOrderClick(it) }
                                            )
                                        }
                                    }
                                    1 -> {
                                        if (filteredList.isEmpty()) {
                                            EmptyStateView(message = "You have no active tasks assigned at the moment")
                                        } else {
                                            LazyColumn(
                                                modifier = Modifier.fillMaxSize(),
                                                contentPadding = PaddingValues(bottom = 120.dp, top = 8.dp)
                                            ) {
                                                items(filteredList) { order ->
                                                    WorkOrderScheduleItem(order = order, onClick = { onWorkOrderClick(order) })
                                                }
                                            }
                                        }
                                    }
                                    2 -> {
                                        var selectedOrderOnMap by remember(filteredList) { mutableStateOf<WorkOrder?>(filteredList.firstOrNull()) }
                                        val uriHandler = androidx.compose.ui.platform.LocalUriHandler.current

                                        Box(modifier = Modifier.fillMaxSize()) {
                                            MapView(
                                                modifier = Modifier.fillMaxSize(),
                                                workOrders = filteredList
                                            )

                                            selectedOrderOnMap?.let { order ->
                                                val isCompleted = order.status == com.yoga.firesafety.shared.domain.model.WorkOrderStatus.COMPLETED
                                                val startStr = order.scheduledAt?.substringAfter("T")?.take(5) ?: "12:00"
                                                val endStr = order.scheduledEnd?.substringAfter("T")?.take(5) ?: "13:00"

                                                Surface(
                                                    onClick = { onWorkOrderClick(order) },
                                                    modifier = Modifier
                                                        .align(Alignment.BottomCenter)
                                                        .padding(start = 16.dp, end = 16.dp, bottom = 105.dp)
                                                        .fillMaxWidth(),
                                                    color = Color.White,
                                                    shape = RoundedCornerShape(20.dp),
                                                    border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFF3B82F6).copy(alpha = 0.3f)),
                                                    shadowElevation = 8.dp
                                                ) {
                                                    Row(
                                                        modifier = Modifier.padding(16.dp),
                                                        verticalAlignment = Alignment.CenterVertically,
                                                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                                                    ) {
                                                        Icon(
                                                            imageVector = if (isCompleted) Icons.Default.Check else Icons.Default.AccessTime,
                                                            contentDescription = null,
                                                            tint = if (isCompleted) Color(0xFF10B981) else Color(0xFF3B82F6),
                                                            modifier = Modifier.size(24.dp)
                                                        )
                                                        Column(modifier = Modifier.weight(1f)) {
                                                            Text(
                                                                text = "$startStr - $endStr",
                                                                style = MaterialTheme.typography.titleMedium,
                                                                fontWeight = FontWeight.Black,
                                                                color = Color(0xFF131A30)
                                                            )
                                                            Text(
                                                                text = "${order.type.lowercase().replaceFirstChar { it.uppercase() }} • ${order.buildingName}",
                                                                style = MaterialTheme.typography.bodyMedium,
                                                                fontWeight = FontWeight.Bold,
                                                                color = Color(0xFF131A30).copy(alpha = 0.8f),
                                                                maxLines = 1
                                                            )
                                                            Text(
                                                                text = order.address,
                                                                style = MaterialTheme.typography.bodySmall,
                                                                color = Color(0xFF131A30).copy(alpha = 0.5f),
                                                                maxLines = 1
                                                            )
                                                        }
                                                        IconButton(
                                                            onClick = {
                                                                val query = "${order.buildingName}, ${order.address}".replace("\n", " ").trim().replace(" ", "+")
                                                                try {
                                                                    uriHandler.openUri("geo:0,0?q=$query")
                                                                } catch (e: Exception) {
                                                                    try { uriHandler.openUri("https://www.google.com/maps/search/?api=1&query=$query") } catch (_: Exception) {}
                                                                }
                                                            },
                                                            modifier = Modifier.size(40.dp).background(Color(0xFF3B82F6).copy(alpha = 0.1f), CircleShape)
                                                        ) {
                                                            Icon(Icons.Default.Directions, contentDescription = "Navigate", tint = Color(0xFF3B82F6), modifier = Modifier.size(20.dp))
                                                        }
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                        2 -> TimesheetScreen(viewModel = timesheetViewModel)
                        3 -> MoreScreen(
                            onLogout = onLogout,
                            timesheetViewModel = timesheetViewModel,
                            onOpenSupportChat = { showChatDialog = true }
                        )
                    }
                }

            }

            FloatingBottomNav(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 32.dp),
                selectedIndex = selectedTabIndex,
                onTabSelected = { viewModel.updateSelectedTab(it) }
            )
        }
    }

    if (showChatDialog) {
        LaunchedEffect(messages) {
            messages.filter { !it.isRead && it.senderId != userId }.forEach { msg ->
                viewModel.markMessageAsRead(msg.id)
            }
        }

        DispatchChatScreen(
            messages = messages,
            userId = userId,
            fullName = fullName,
            allUsers = allUsers,
            onDismiss = { showChatDialog = false },
            onSendMessage = { messageId, text, recipientId, mediaUrl, mediaType, mediaUrls, mediaTypes ->
                viewModel.sendMessage(
                    messageId = messageId,
                    senderId = userId,
                    senderName = fullName,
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

    if (isFullScreenMapOpen) {
        Box(modifier = Modifier.fillMaxSize().background(Color.Black)) {
            MapView(
                modifier = Modifier.fillMaxSize(),
                workOrders = workOrders
            )
            
            Surface(
                onClick = { isFullScreenMapOpen = false },
                modifier = Modifier.padding(24.dp).align(Alignment.TopEnd).size(44.dp),
                shape = CircleShape,
                color = Color.Black.copy(alpha = 0.5f),
                border = androidx.compose.foundation.BorderStroke(1.dp, Color.White.copy(alpha = 0.2f))
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(Icons.Default.Close, contentDescription = "Close", tint = Color.White)
                }
            }
            
            Text(
                text = "FLEET MAP VIEW",
                modifier = Modifier.padding(24.dp).align(Alignment.TopStart),
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Black,
                color = Color.White,
                letterSpacing = 2.sp
            )
        }
    }
}

@Composable
fun DayViewTimeline(
    workOrders: List<WorkOrder>,
    technicianName: String,
    onOrderClick: (WorkOrder) -> Unit
) {
    val completedCount = workOrders.count { it.status == com.yoga.firesafety.shared.domain.model.WorkOrderStatus.COMPLETED }
    val totalCount = workOrders.size
    val hourHeight = 80.dp

    val use24HourClock = getPlatform().name.startsWith("Web")
    val hours = (0..23).map { h ->
        when {
            use24HourClock -> "${h.toString().padStart(2, '0')}:00"
            h == 0 -> "12 AM"
            h < 12 -> "$h AM"
            h == 12 -> "12 PM"
            else -> "${h - 12} PM"
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 8.dp)
    ) {
        // Personnel Header Row
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "A - $technicianName",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Black,
                color = Color(0xFF131A30),
                fontSize = 16.sp
            )
            Text(
                text = "$completedCount/$totalCount",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Black,
                color = Color(0xFF131A30).copy(alpha = 0.6f),
                fontSize = 16.sp
            )
        }

        HorizontalDivider(color = Color.Black.copy(alpha = 0.08f))

        // Each appointment is positioned and sized by its actual start and end times.
        val timelineItems = workOrders.mapNotNull { order ->
            val startMinute = parseTimelineMinute(order.scheduledAt) ?: return@mapNotNull null
            val endMinute = parseTimelineMinute(order.scheduledEnd)
            val durationMinutes = ((endMinute ?: (startMinute + 60)) - startMinute)
                .takeIf { it > 0 }
                ?.coerceAtMost(24 * 60 - startMinute)
                ?: 60
            TimelineItem(order, startMinute, durationMinutes)
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(hourHeight * 24)
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                hours.forEachIndexed { hour, hourLabel ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(hourHeight),
                        verticalAlignment = Alignment.Top
                    ) {
                        Text(
                            text = hourLabel,
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF131A30).copy(alpha = 0.4f),
                            modifier = Modifier.width(56.dp).padding(top = 4.dp),
                            fontSize = 12.sp
                        )

                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .padding(start = 8.dp)
                        ) {
                            HorizontalDivider(
                                color = Color.Black.copy(alpha = 0.04f),
                                modifier = Modifier.align(Alignment.TopStart)
                            )
                        }
                    }
                }
            }

            timelineItems.forEach { item ->
                val order = item.order
                val startLabel = formatTimelineClock(order.scheduledAt) ?: "Time not set"
                val endLabel = formatTimelineClock(order.scheduledEnd)
                val timeRange = if (endLabel != null) {
                    "$startLabel – $endLabel · ${formatTimelineDuration(item.durationMinutes)}"
                } else {
                    "$startLabel · ${formatTimelineDuration(item.durationMinutes)}"
                }
                val eventHeight = (hourHeight * (item.durationMinutes / 60f)).coerceAtLeast(64.dp)
                val isCompleted = order.status == com.yoga.firesafety.shared.domain.model.WorkOrderStatus.COMPLETED

                Surface(
                    onClick = { onOrderClick(order) },
                    modifier = Modifier
                        .offset(y = hourHeight * (item.startMinute / 60f))
                        .padding(start = 64.dp, end = 2.dp)
                        .fillMaxWidth()
                        .height(eventHeight),
                    shape = RoundedCornerShape(14.dp),
                    color = if (isCompleted) Color(0xFFF8FAFC) else Color.White,
                    border = androidx.compose.foundation.BorderStroke(
                        1.dp,
                        if (isCompleted) Color(0xFF10B981).copy(alpha = 0.25f) else Color.Black.copy(alpha = 0.06f)
                    ),
                    shadowElevation = 1.dp
                ) {
                    Row(
                        modifier = Modifier.fillMaxSize().padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Text(
                                text = timeRange,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF2563EB),
                                maxLines = 1
                            )
                            Text(
                                text = "${order.type.lowercase().replaceFirstChar { it.uppercase() }} • ${order.buildingName}",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Black,
                                color = if (isCompleted) Color(0xFF131A30).copy(alpha = 0.5f) else Color(0xFF131A30),
                                fontSize = 14.sp,
                                maxLines = 2
                            )
                            if (eventHeight >= 72.dp) {
                                Text(
                                    text = order.address,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Color(0xFF131A30).copy(alpha = 0.45f),
                                    maxLines = 2,
                                    fontSize = 11.sp
                                )
                            }
                        }

                        Spacer(modifier = Modifier.width(8.dp))
                        if (isCompleted) {
                            Icon(
                                imageVector = Icons.Default.Check,
                                contentDescription = "Completed",
                                tint = Color(0xFF10B981),
                                modifier = Modifier.size(20.dp)
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Default.ChevronRight,
                                contentDescription = null,
                                tint = Color(0xFF131A30).copy(alpha = 0.2f),
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

private data class TimelineItem(
    val order: WorkOrder,
    val startMinute: Int,
    val durationMinutes: Int
)

private fun parseTimelineMinute(dateTime: String?): Int? {
    val time = dateTime?.substringAfter("T", "")?.take(5) ?: return null
    val parts = time.split(":")
    if (parts.size != 2) return null
    val hour = parts[0].toIntOrNull() ?: return null
    val minute = parts[1].toIntOrNull() ?: return null
    if (hour !in 0..23 || minute !in 0..59) return null
    return hour * 60 + minute
}

private fun formatTimelineClock(dateTime: String?): String? {
    val minuteOfDay = parseTimelineMinute(dateTime) ?: return null
    val hour = minuteOfDay / 60
    val minute = minuteOfDay % 60
    if (getPlatform().name.startsWith("Web")) {
        return "${hour.toString().padStart(2, '0')}:${minute.toString().padStart(2, '0')}"
    }
    val displayHour = when {
        hour == 0 -> 12
        hour > 12 -> hour - 12
        else -> hour
    }
    val period = if (hour < 12) "AM" else "PM"
    return "$displayHour:${minute.toString().padStart(2, '0')} $period"
}

private fun formatTimelineDuration(durationMinutes: Int): String {
    val hours = durationMinutes / 60
    val minutes = durationMinutes % 60
    return when {
        hours > 0 && minutes > 0 -> "${hours}h ${minutes}m"
        hours > 0 -> "${hours}h"
        else -> "${minutes}m"
    }
}

@Composable
fun FilterChipModern(text: String, count: String, isSelected: Boolean, showDot: Boolean = false, onClick: () -> Unit) {
    Surface(
        modifier = Modifier.clickable(onClick = onClick),
        color = if (isSelected) Color(0xFF3B82F6) else Color.White,
        shape = RoundedCornerShape(100.dp),
        border = if (isSelected) null else androidx.compose.foundation.BorderStroke(1.dp, Color.Black.copy(alpha = 0.05f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            if (showDot) {
                Box(modifier = Modifier.size(6.dp).background(if (isSelected) Color.White else Color(0xFF10B981), CircleShape))
            }
            val displayText = if (count.isNotEmpty() && count != "0") "$text ($count)" else text
            Text(
                text = displayText,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = if (isSelected) FontWeight.ExtraBold else FontWeight.Bold,
                color = if (isSelected) Color.White else Color(0xFF131A30).copy(alpha = 0.6f),
                fontSize = 10.sp
            )
        }
    }
}

@Composable
fun LuxuryDayListToggle(selected: Int, onSelected: (Int) -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp, vertical = 4.dp)
            .height(38.dp)
            .background(Color(0xFFE2E8F0).copy(alpha = 0.5f), RoundedCornerShape(12.dp))
            .padding(3.dp)
    ) {
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight()
                .background(if (selected == 0) Color.White else Color.Transparent, RoundedCornerShape(12.dp))
                .clickable { onSelected(0) },
            contentAlignment = Alignment.Center
        ) {
            Text("Day", color = if (selected == 0) Color(0xFF131A30) else Color(0xFF131A30).copy(alpha = 0.4f), fontWeight = FontWeight.Black, style = MaterialTheme.typography.bodyMedium)
        }
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight()
                .background(if (selected == 1) Color.White else Color.Transparent, RoundedCornerShape(12.dp))
                .clickable { onSelected(1) },
            contentAlignment = Alignment.Center
        ) {
            Text("List", color = if (selected == 1) Color(0xFF131A30) else Color(0xFF131A30).copy(alpha = 0.4f), fontWeight = FontWeight.Black, style = MaterialTheme.typography.bodyMedium)
        }
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight()
                .background(if (selected == 2) Color.White else Color.Transparent, RoundedCornerShape(12.dp))
                .clickable { onSelected(2) },
            contentAlignment = Alignment.Center
        ) {
            Text("Map", color = if (selected == 2) Color(0xFF131A30) else Color(0xFF131A30).copy(alpha = 0.4f), fontWeight = FontWeight.Black, style = MaterialTheme.typography.bodyMedium)
        }
    }
}

@Composable
fun SectionHeader(title: String, count: Int) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp, vertical = 20.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            title,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.ExtraBold,
            color = Color(0xFF131A30).copy(alpha = 0.3f),
            letterSpacing = 1.5.sp
        )
        if (count > 0) {
            Text(
                "$count TOTAL",
                style = MaterialTheme.typography.labelSmall,
                color = Color(0xFF131A30).copy(alpha = 0.3f),
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
fun EmptyStateView(message: String) {
    Column(
        modifier = Modifier.fillMaxSize().padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Surface(
            modifier = Modifier.size(64.dp),
            shape = CircleShape,
            color = Color(0xFF3B82F6).copy(alpha = 0.05f)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    Icons.Default.AssignmentLate, 
                    contentDescription = null, 
                    tint = Color(0xFF3B82F6).copy(alpha = 0.3f),
                    modifier = Modifier.size(32.dp)
                )
            }
        }
        Spacer(modifier = Modifier.height(16.dp))
        Text(
            text = message, 
            color = Color(0xFF131A30).copy(alpha = 0.4f), 
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Bold,
            textAlign = androidx.compose.ui.text.style.TextAlign.Center,
            fontSize = 14.sp
        )
    }
}

@Composable
fun FloatingBottomNav(
    modifier: Modifier = Modifier,
    selectedIndex: Int,
    onTabSelected: (Int) -> Unit
) {
    Surface(
        modifier = modifier
            .widthIn(max = 420.dp)
            .fillMaxWidth(0.92f)
            .height(50.dp)
            .shadow(16.dp, RoundedCornerShape(20.dp)),
        color = Color.White,
        shape = RoundedCornerShape(20.dp),
        border = androidx.compose.foundation.BorderStroke(1.dp, Color.Black.copy(alpha = 0.03f))
    ) {
        Row(
            modifier = Modifier.fillMaxSize().padding(horizontal = 8.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            NavTabIcon("Home", Icons.Default.Home, selectedIndex == 0) { onTabSelected(0) }
            NavTabIcon("Schedule", Icons.Default.DateRange, selectedIndex == 1) { onTabSelected(1) }
            NavTabIcon("Timesheet", Icons.Default.AccessTime, selectedIndex == 2) { onTabSelected(2) }
            NavTabIcon("More", Icons.Default.MoreHoriz, selectedIndex == 3) { onTabSelected(3) }
        }
    }
}

@Composable
fun NavTabIcon(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    isSelected: Boolean,
    onClick: () -> Unit
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
        modifier = Modifier
            .clickable(
                interactionSource = remember { androidx.compose.foundation.interaction.MutableInteractionSource() },
                indication = null,
                onClick = onClick
            )
            .padding(vertical = 2.dp, horizontal = 8.dp)
    ) {
        Icon(
            icon, 
            contentDescription = label, 
            tint = if (isSelected) Color(0xFF3B82F6) else Color.Black.copy(alpha = 0.3f),
            modifier = Modifier.size(18.dp)
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = if (isSelected) FontWeight.Black else FontWeight.Bold,
            color = if (isSelected) Color(0xFF3B82F6) else Color.Black.copy(alpha = 0.3f),
            fontSize = 8.sp
        )
        if (isSelected) {
            Box(
                modifier = Modifier
                    .padding(top = 1.dp)
                    .width(12.dp)
                    .height(2.dp)
                    .background(Color(0xFF3B82F6), RoundedCornerShape(100.dp))
            )
        }
    }
}

@Composable
fun CalendarRibbon(
    selectedDate: LocalDate, 
    dateRange: List<LocalDate>,
    scrollState: LazyListState,
    workOrders: List<WorkOrder>,
    isLightTheme: Boolean = false,
    onDateSelected: (LocalDate) -> Unit
) {
    LazyRow(
        state = scrollState,
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        contentPadding = PaddingValues(horizontal = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        items(dateRange) { date ->
            val isSelected = date == selectedDate
            val weekday = date.dayOfWeek.name.take(3).uppercase()
            val hasAppointments = remember(workOrders, date) {
                workOrders.any { it.scheduledAt?.startsWith(date.toString()) == true }
            }
            
            val bgColor = when {
                isSelected && isLightTheme -> Color(0xFF0284C7)
                isSelected -> Color(0xFF00E5FF)
                isLightTheme -> Color.White
                else -> Color(0xFF0D1627)
            }
            
            val textColor = when {
                isSelected && isLightTheme -> Color.White
                isSelected -> Color.Black
                isLightTheme -> Color(0xFF0F172A)
                else -> Color.White
            }

            val subTextColor = when {
                isSelected && isLightTheme -> Color.White.copy(alpha = 0.85f)
                isSelected -> Color.Black.copy(alpha = 0.8f)
                isLightTheme -> Color(0xFF64748B)
                else -> Color(0xFF8E9BAE)
            }

            val borderColor = when {
                isSelected -> Color.Transparent
                isLightTheme -> Color(0xFFE2E8F0)
                else -> Color(0xFF1B273A)
            }

            Surface(
                modifier = Modifier
                    .width(56.dp)
                    .height(68.dp)
                    .clickable { onDateSelected(date) },
                color = bgColor,
                shape = RoundedCornerShape(20.dp),
                border = androidx.compose.foundation.BorderStroke(1.dp, borderColor),
                shadowElevation = if (isSelected) 4.dp else if (isLightTheme) 1.dp else 0.dp
            ) {
                Box(modifier = Modifier.fillMaxSize()) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                        modifier = Modifier.fillMaxSize().padding(vertical = 6.dp)
                    ) {
                        Text(
                            text = weekday,
                            style = MaterialTheme.typography.labelSmall,
                            color = subTextColor,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 10.sp
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = date.dayOfMonth.toString(),
                            color = textColor,
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Black,
                            fontSize = 18.sp
                        )
                        if (isSelected) {
                            Box(
                                modifier = Modifier
                                    .padding(top = 3.dp)
                                    .size(4.dp)
                                    .background(if (isLightTheme) Color.White else Color.Black, CircleShape)
                            )
                        }
                    }

                    if (hasAppointments && !isSelected) {
                        Box(
                            modifier = Modifier
                                .size(6.dp)
                                .align(Alignment.TopEnd)
                                .offset(x = (-8).dp, y = 8.dp)
                                .background(Color(0xFF10B981), CircleShape)
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun TechnicianMapHomeTab(
    workOrders: List<WorkOrder>,
    viewModel: WorkOrderViewModel,
    userId: String,
    fullName: String,
    unreadCount: Int = 0,
    onOpenChat: () -> Unit = {}
) {
    val uriHandler = androidx.compose.ui.platform.LocalUriHandler.current
    val scrollState = rememberScrollState()

    LaunchedEffect(userId) {
        if (userId.isNotEmpty()) {
            viewModel.setTechnicianFilter(userId)
        }
    }
    
    // Dynamic Time and Date Logic
    val now = remember { 
        KotlinxInstant.fromEpochMilliseconds(Clock.System.now().toEpochMilliseconds())
            .toLocalDateTime(TimeZone.currentSystemDefault())
    }
    val greeting = remember(now.hour) {
        when (now.hour) {
            in 5..11 -> "Good morning,"
            in 12..16 -> "Good afternoon,"
            in 17..20 -> "Good evening,"
            else -> "Good night,"
        }
    }
    
    val dateString = remember(now) {
        val dayName = now.dayOfWeek.name.lowercase().replaceFirstChar { it.uppercase() }
        val monthName = now.month.name.lowercase().replaceFirstChar { it.uppercase() }
        val dayOfMonth = now.dayOfMonth
        val suffix = when {
            dayOfMonth in 11..13 -> "th"
            dayOfMonth % 10 == 1 -> "st"
            dayOfMonth % 10 == 2 -> "nd"
            dayOfMonth % 10 == 3 -> "rd"
            else -> "th"
        }
        "$dayName, $monthName $dayOfMonth$suffix"
    }

    val todayStr = now.date.toString()
    val todaysTasks = remember(workOrders, todayStr) {
        val todayFiltered = workOrders.filter { order ->
            order.scheduledAt?.startsWith(todayStr) == true &&
            order.status != com.yoga.firesafety.shared.domain.model.WorkOrderStatus.COMPLETED &&
            order.status != com.yoga.firesafety.shared.domain.model.WorkOrderStatus.CANCELLED
        }
        if (todayFiltered.isNotEmpty()) {
            todayFiltered
        } else {
            workOrders.filter { order ->
                order.status != com.yoga.firesafety.shared.domain.model.WorkOrderStatus.COMPLETED &&
                order.status != com.yoga.firesafety.shared.domain.model.WorkOrderStatus.CANCELLED
            }
        }
    }

    var selectedOrderOnMap by remember { mutableStateOf<WorkOrder?>(null) }
    
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFFF8F9FB))
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(scrollState)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            // Premium Client-Style Greeting Header Row
            Row(
                modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column {
                    Text(
                        text = dateString,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF131A30).copy(alpha = 0.4f),
                        letterSpacing = 0.5.sp
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = greeting,
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.Black,
                        color = Color(0xFF131A30)
                    )
                    Text(
                        text = "Let's get started",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF131A30).copy(alpha = 0.6f)
                    )
                }
                
                Box {
                    IconButton(
                        onClick = {
                            println("WorkOrderListScreen: Opening DispatchChatScreen!")
                            onOpenChat()
                        },
                        modifier = Modifier
                            .size(44.dp)
                            .background(Color.White, CircleShape)
                            .border(1.dp, Color.Black.copy(alpha = 0.08f), CircleShape)
                    ) {
                        Icon(
                            imageVector = Icons.Default.ChatBubble,
                            contentDescription = "Dispatch Chat",
                            tint = Color(0xFF2563EB),
                            modifier = Modifier.size(20.dp)
                        )
                    }

                    if (unreadCount > 0) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .offset(x = 4.dp, y = (-2).dp)
                                .sizeIn(minWidth = 18.dp, minHeight = 18.dp)
                                .background(Color(0xFFEF4444), CircleShape)
                                .border(1.5.dp, Color.White, CircleShape)
                                .clickable { onOpenChat() },
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = if (unreadCount > 9) "9+" else unreadCount.toString(),
                                color = Color.White,
                                fontWeight = FontWeight.Black,
                                fontSize = 10.sp,
                                modifier = Modifier.padding(horizontal = 4.dp)
                            )
                        }
                    }
                }
            }

            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(480.dp),
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White),
                border = androidx.compose.foundation.BorderStroke(1.dp, Color.Black.copy(alpha = 0.05f)),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
            ) {
                Box(modifier = Modifier.fillMaxSize()) {
                    MapView(
                        modifier = Modifier.fillMaxSize(),
                        workOrders = todaysTasks
                    )

                    selectedOrderOnMap?.let { order ->
                        Surface(
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .padding(12.dp)
                                .fillMaxWidth(0.9f),
                            color = Color.White,
                            shape = RoundedCornerShape(12.dp),
                            border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFF3B82F6).copy(alpha = 0.3f)),
                            shadowElevation = 4.dp
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Icon(Icons.Default.LocationOn, contentDescription = null, tint = Color(0xFFFF4B66), modifier = Modifier.size(20.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(order.buildingName, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, color = Color(0xFF131A30))
                                    Text(order.address, style = MaterialTheme.typography.labelSmall, color = Color(0xFF131A30).copy(alpha = 0.5f), maxLines = 1)
                                }
                                IconButton(
                                    onClick = {
                                        val query = "${order.buildingName}, ${order.address}".replace("\n", " ").trim().replace(" ", "+")
                                        try {
                                            uriHandler.openUri("geo:0,0?q=$query")
                                        } catch (e: Exception) {
                                            try { uriHandler.openUri("https://www.google.com/maps/search/?api=1&query=$query") } catch (_: Exception) {}
                                        }
                                    },
                                    modifier = Modifier.size(32.dp).background(Color(0xFF3B82F6), CircleShape)
                                ) {
                                    Icon(Icons.Default.Directions, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                                }
                                IconButton(onClick = { selectedOrderOnMap = null }) {
                                    Icon(Icons.Default.Close, contentDescription = null, tint = Color(0xFF131A30).copy(alpha = 0.4f), modifier = Modifier.size(16.dp))
                                }
                            }
                        }
                    }

                    if (selectedOrderOnMap == null) {
                        Text(
                            text = "Tracking ${todaysTasks.size} today's tasks",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color(0xFF131A30).copy(alpha = 0.4f),
                            modifier = Modifier.align(Alignment.BottomStart).padding(16.dp)
                        )
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "UP NEXT",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Black,
                    color = Color(0xFF131A30).copy(alpha = 0.3f),
                    letterSpacing = 1.5.sp
                )
                
                val nextOrder = remember(workOrders, todayStr) {
                    val todayNext = workOrders.find { order ->
                        val dateMatches = order.scheduledAt?.startsWith(todayStr) == true
                        val isLive = order.status.name == "STARTED" || order.status.name == "IN_PROGRESS" || order.status.name == "LIVE"
                        val isCompleted = order.status == com.yoga.firesafety.shared.domain.model.WorkOrderStatus.COMPLETED
                        dateMatches && !isLive && !isCompleted
                    }
                    todayNext ?: workOrders.firstOrNull { order ->
                        order.status != com.yoga.firesafety.shared.domain.model.WorkOrderStatus.COMPLETED &&
                        order.status != com.yoga.firesafety.shared.domain.model.WorkOrderStatus.CANCELLED
                    }
                }
                
                if (nextOrder != null) {
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                val url = "https://www.google.com/maps/search/?api=1&query=${nextOrder.buildingName}, ${nextOrder.address}".replace(" ", "%20")
                                try { uriHandler.openUri(url) } catch (e: Exception) {}
                            },
                        shape = RoundedCornerShape(20.dp),
                        colors = CardDefaults.cardColors(containerColor = Color.White),
                        border = androidx.compose.foundation.BorderStroke(1.dp, Color.Black.copy(alpha = 0.05f)),
                        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .width(4.dp)
                                    .height(72.dp)
                                    .background(Color(0xFF10B981), RoundedCornerShape(100.dp))
                            )
                            Spacer(modifier = Modifier.width(16.dp))
                            
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(nextOrder.buildingName, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Black, color = Color(0xFF131A30))
                                Text(
                                    text = formatWorkOrderDateTimeRange(nextOrder.scheduledAt, nextOrder.scheduledEnd).substringAfter(", "),
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFF3B82F6)
                                )
                                Text(nextOrder.address, style = MaterialTheme.typography.bodySmall, color = Color(0xFF131A30).copy(alpha = 0.5f), maxLines = 1)
                                Text(nextOrder.type + " Inspection", style = MaterialTheme.typography.labelSmall, color = Color(0xFF131A30).copy(alpha = 0.3f), fontWeight = FontWeight.Bold)
                            }
                            Icon(Icons.Default.ChevronRight, contentDescription = null, tint = Color(0xFF131A30).copy(alpha = 0.2f))
                        }
                    }
                } else {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(20.dp),
                        colors = CardDefaults.cardColors(containerColor = Color.White),
                        border = androidx.compose.foundation.BorderStroke(1.dp, Color.Black.copy(alpha = 0.05f))
                    ) {
                        Box(modifier = Modifier.fillMaxWidth().padding(24.dp), contentAlignment = Alignment.Center) {
                            Text("No upcoming tasks for today", color = Color(0xFF131A30).copy(alpha = 0.3f), style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                }
            }

            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White),
                border = androidx.compose.foundation.BorderStroke(1.dp, Color.Black.copy(alpha = 0.05f)),
                elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text("This week", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Black, color = Color(0xFF131A30))
                            Text("Sep 13 - 19", style = MaterialTheme.typography.labelSmall, color = Color(0xFF131A30).copy(alpha = 0.4f))
                        }
                        Text(
                            text = "View timesheet",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF3B82F6),
                            modifier = Modifier.clickable { }
                        )
                    }
                    HorizontalDivider(color = Color.Black.copy(alpha = 0.05f))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Total completed time", style = MaterialTheme.typography.bodyMedium, color = Color(0xFF131A30).copy(alpha = 0.6f))
                        Text("00:00", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Black, color = Color(0xFF131A30))
                    }
                }
            }

            Box(modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp), contentAlignment = Alignment.Center) {
                Text(
                    text = "Get Help",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Black,
                    color = Color(0xFF10B981),
                    modifier = Modifier.clickable { }
                )
            }
            Spacer(modifier = Modifier.height(100.dp))
        }
    }
}

@Composable
fun MapPinpoint(isSelected: Boolean, onClick: () -> Unit) {
    val color = if (isSelected) Color(0xFF3B82F6) else Color(0xFFFF4B66)
    val size = if (isSelected) 24.dp else 18.dp
    
    Box(
        modifier = Modifier
            .size(40.dp)
            .clickable(
                interactionSource = remember { androidx.compose.foundation.interaction.MutableInteractionSource() },
                indication = null,
                onClick = onClick
            ),
        contentAlignment = Alignment.Center
    ) {
        if (isSelected) {
            Box(
                modifier = Modifier
                    .size(32.dp)
                    .background(color.copy(alpha = 0.2f), CircleShape)
            )
        }
        Surface(
            modifier = Modifier.size(size),
            shape = CircleShape,
            color = color,
            border = androidx.compose.foundation.BorderStroke(2.dp, Color.White.copy(alpha = 0.8f))
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    Icons.Default.PinDrop,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(10.dp)
                )
            }
        }
    }
}
