package com.yoga.firesafety.shared.presentation.admin

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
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
import com.yoga.firesafety.shared.domain.model.WorkOrder
import com.yoga.firesafety.shared.domain.model.WorkOrderStatus
import com.yoga.firesafety.shared.domain.model.AssignedTechnician
import com.yoga.firesafety.shared.domain.model.EmergencyContact
import com.yoga.firesafety.shared.domain.model.User
import com.yoga.firesafety.shared.presentation.dashboard.WorkOrderViewModel
import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.request.get
import io.ktor.client.request.parameter
import io.ktor.client.request.header
import io.ktor.http.HttpHeaders
import io.ktor.http.isSuccess
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.delay
import org.koin.compose.viewmodel.koinViewModel
import org.koin.compose.koinInject
import kotlin.random.Random
import kotlin.time.Clock
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import kotlinx.datetime.atStartOfDayIn
import kotlin.time.Instant
import kotlinx.serialization.Serializable
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeout

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CreateWorkOrderScreen(
    onBackClick: () -> Unit,
    onOrderCreated: () -> Unit,
    viewModel: WorkOrderViewModel = koinViewModel()
) {
    var buildingName by remember { mutableStateOf("") }
    var streetAddress by remember { mutableStateOf("") }
    var city by remember { mutableStateOf("") }
    var province by remember { mutableStateOf("ON") }
    var postalCode by remember { mutableStateOf("") }
    var siteInstructions by remember { mutableStateOf("") }
    var keyboxCode by remember { mutableStateOf("") }
    var siteCoordinates by remember { mutableStateOf<SiteCoordinates?>(null) }
    var geocodingStatus by remember { mutableStateOf("") }
    var isGeocoding by remember { mutableStateOf(false) }
    val httpClient = koinInject<HttpClient>()
    var type by remember { mutableStateOf("MONTHLY INSPECTION") }
    var priority by remember { mutableStateOf("MEDIUM") }
    var notes by remember { mutableStateOf("") }
    var requiredCertificationsText by remember { mutableStateOf("") }
    var isSubmitting by remember { mutableStateOf(false) }
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    var assignMode by remember { mutableStateOf("later") } // "later" or "now"
    var selectedTechId by remember { mutableStateOf<String?>(null) }
    var selectedTechName by remember { mutableStateOf<String?>(null) }
    var selectedTechPhone by remember { mutableStateOf<String?>(null) }

    val nowLocal = remember {
        Clock.System.now().toLocalDateTime(TimeZone.currentSystemDefault())
    }

    var showDatePicker by remember { mutableStateOf(false) }
    var showStartTimePicker by remember { mutableStateOf(false) }
    var showEndTimePicker by remember { mutableStateOf(false) }

    val initialDateMillis = remember(nowLocal) {
        nowLocal.date.atStartOfDayIn(TimeZone.UTC).toEpochMilliseconds()
    }

    val datePickerState = rememberDatePickerState(
        initialSelectedDateMillis = initialDateMillis,
        selectableDates = object : SelectableDates {
            override fun isSelectableDate(utcTimeMillis: Long): Boolean {
                val todayStartUtc = nowLocal.date.atStartOfDayIn(TimeZone.UTC).toEpochMilliseconds()
                return utcTimeMillis >= todayStartUtc - 86400000L
            }
        }
    )

    val startTimePickerState = rememberTimePickerState(
        initialHour = nowLocal.hour,
        initialMinute = (nowLocal.minute / 5) * 5
    )

    val endTimePickerState = rememberTimePickerState(
        initialHour = (nowLocal.hour + 1) % 24,
        initialMinute = (nowLocal.minute / 5) * 5
    )

    // Schedule Date & Time states initialized dynamically with current local time
    var scheduleDateText by remember { mutableStateOf(nowLocal.date.toString()) }
    var startTimeText by remember {
        val h = nowLocal.hour.toString().padStart(2, '0')
        val m = ((nowLocal.minute / 5) * 5).toString().padStart(2, '0')
        mutableStateOf("$h:$m")
    }
    var endTimeText by remember {
        val nextH = ((nowLocal.hour + 1) % 24).toString().padStart(2, '0')
        val m = ((nowLocal.minute / 5) * 5).toString().padStart(2, '0')
        mutableStateOf("$nextH:$m")
    }

    // Emergency / Important Contacts states
    var newContactName by remember { mutableStateOf("") }
    var newContactPhone by remember { mutableStateOf("") }
    val emergencyContactsList = remember {
        mutableStateListOf<EmergencyContact>()
    }

    val allUsers by viewModel.allUsers.collectAsState()
    val workOrders by viewModel.workOrders.collectAsState()
    val technicians = remember(allUsers) {
        allUsers.filter { it.role == com.yoga.firesafety.shared.domain.model.Role.TECHNICIAN && it.isActive }
    }

    val completeAddress = listOf(streetAddress.trim(), city.trim(), province.trim(), postalCode.trim(), "Canada")
        .filter(String::isNotBlank)
        .joinToString(", ")
    val hasCompleteAddress = streetAddress.isNotBlank() &&
        city.isNotBlank() &&
        postalCode.filter(Char::isLetterOrDigit).length == 6

    LaunchedEffect(completeAddress, hasCompleteAddress) {
        siteCoordinates = null
        if (!hasCompleteAddress) {
            geocodingStatus = ""
            isGeocoding = false
            return@LaunchedEffect
        }

        // Resolve once the complete Canadian address has been entered, rather
        // than issuing a lookup for every partial keystroke.
        isGeocoding = true
        geocodingStatus = "Finding map location…"
        try {
            delay(1_200)
            val response = withTimeout(12_000) {
                httpClient.get("https://nominatim.openstreetmap.org/search") {
                    parameter("q", completeAddress)
                    parameter("format", "jsonv2")
                    parameter("limit", "1")
                    parameter("countrycodes", "ca")
                    header(HttpHeaders.UserAgent, "FireSafetyServiceApp/1.0")
                    header(HttpHeaders.AcceptLanguage, "en-CA")
                }
            }
            if (!response.status.isSuccess()) error("Address lookup failed")
            val match = response.body<List<NominatimLocation>>().firstOrNull()
            val latitude = match?.lat?.toDoubleOrNull()
            val longitude = match?.lon?.toDoubleOrNull()
            siteCoordinates = if (latitude != null && longitude != null &&
                latitude in -90.0..90.0 && longitude in -180.0..180.0
            ) SiteCoordinates(latitude, longitude) else null
            geocodingStatus = if (siteCoordinates != null) {
                "Map location detected automatically."
            } else {
                "Address not found. The work order can still be created without a map pin."
            }
        } catch (_: TimeoutCancellationException) {
            siteCoordinates = null
            geocodingStatus = "Address lookup timed out. The work order can still be created without a map pin."
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (_: Exception) {
            siteCoordinates = null
            geocodingStatus = "Address lookup unavailable. The work order can still be created without a map pin."
        } finally {
            isGeocoding = false
        }
    }

    val provinces = listOf("AB", "BC", "MB", "NB", "NL", "NS", "NT", "NU", "ON", "PE", "QC", "SK", "YT")

    Box(modifier = Modifier.fillMaxSize()) {
        Scaffold(
            snackbarHost = { SnackbarHost(snackbarHostState) },
            topBar = {
                CenterAlignedTopAppBar(
                    title = {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("New Work Order", fontWeight = FontWeight.Black, fontSize = 20.sp)
                            Text(
                                "Create & Dispatch Service Order",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f),
                                fontWeight = FontWeight.Bold
                            )
                        }
                    },
                    navigationIcon = {
                        IconButton(onClick = onBackClick, enabled = !isSubmitting) {
                            Icon(Icons.Default.Close, contentDescription = "Cancel", tint = MaterialTheme.colorScheme.onSurface)
                        }
                    },
                    colors = TopAppBarDefaults.centerAlignedTopAppBarColors(
                        containerColor = MaterialTheme.colorScheme.surface,
                        titleContentColor = MaterialTheme.colorScheme.onSurface
                    )
                )
            },
            bottomBar = {
                Surface(
                    color = MaterialTheme.colorScheme.surface, 
                    tonalElevation = 8.dp,
                    shadowElevation = 8.dp
                ) {
                    Button(
                        onClick = {
                            if (!isSubmitting) {
                                isSubmitting = true
                                val fullAddress = "$streetAddress, $city, $province $postalCode".trim()
                                val isAssignedNow = assignMode == "now" && !selectedTechId.isNullOrBlank()

                                val formattedScheduledAt = if (isAssignedNow && scheduleDateText.isNotBlank() && startTimeText.isNotBlank()) {
                                    "${scheduleDateText.trim()}T${startTimeText.trim()}:00"
                                } else null

                                val formattedScheduledEnd = if (isAssignedNow && scheduleDateText.isNotBlank() && endTimeText.isNotBlank()) {
                                    "${scheduleDateText.trim()}T${endTimeText.trim()}:00"
                                } else null

                                val newOrder = WorkOrder(
                                    id = "WO-${Clock.System.now().toEpochMilliseconds()}-${Random.nextInt(1000, 9999)}",
                                    buildingName = buildingName,
                                    address = fullAddress,
                                    type = type,
                                    status = if (isAssignedNow) WorkOrderStatus.ASSIGNED else WorkOrderStatus.NEW,
                                    priority = priority,
                                    scheduledAt = formattedScheduledAt,
                                    scheduledEnd = formattedScheduledEnd,
                                    technicianId = if (isAssignedNow) selectedTechId else null,
                                    technicianName = if (isAssignedNow) selectedTechName else null,
                                    technicianPhoneNumber = if (isAssignedNow) selectedTechPhone else null,
                                    assignedTechnicians = if (isAssignedNow && selectedTechId != null && selectedTechName != null) {
                                        listOf(AssignedTechnician(id = selectedTechId!!, name = selectedTechName!!, phoneNumber = selectedTechPhone ?: ""))
                                    } else emptyList(),
                                    assignedTechnicianIds = if (isAssignedNow) listOfNotNull(selectedTechId) else emptyList(),
                                    emergencyContacts = if (isAssignedNow) emergencyContactsList.toList() else emptyList(),
                                    dispatcherNotes = notes,
                                    siteInstructions = siteInstructions.trim().takeIf(String::isNotEmpty),
                                    keyboxCode = keyboxCode.trim().takeIf(String::isNotEmpty),
                                    latitude = siteCoordinates?.latitude,
                                    longitude = siteCoordinates?.longitude,
                                    requiredCertifications = requiredCertificationsText.split(',')
                                        .map(String::trim)
                                        .filter(String::isNotEmpty)
                                        .distinct(),
                                    scheduledTimeZone = if (isAssignedNow) TimeZone.currentSystemDefault().id else null
                                )
                                viewModel.createOrder(newOrder) { error ->
                                    if (error == null) {
                                        onOrderCreated()
                                    } else {
                                        isSubmitting = false
                                        scope.launch { snackbarHostState.showSnackbar(error) }
                                    }
                                }
                            }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 12.dp)
                            .height(56.dp),
                        shape = RoundedCornerShape(18.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary
                        ),
                        enabled = !isSubmitting && !isGeocoding && buildingName.isNotBlank() && streetAddress.isNotBlank() && city.isNotBlank() && postalCode.isNotBlank() && (assignMode != "now" || !selectedTechId.isNullOrBlank()),
                        elevation = ButtonDefaults.buttonElevation(defaultElevation = 4.dp)
                    ) {
                        if (isSubmitting) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(22.dp),
                                color = MaterialTheme.colorScheme.onPrimary,
                                strokeWidth = 2.5.dp
                            )
                        } else {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(Icons.Default.AddTask, contentDescription = null, modifier = Modifier.size(20.dp))
                                Text("CREATE WORK ORDER", fontWeight = FontWeight.Black, letterSpacing = 1.sp, fontSize = 15.sp)
                            }
                        }
                    }
                }
            },
            containerColor = MaterialTheme.colorScheme.background
        ) { padding ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .verticalScroll(rememberScrollState())
                    .padding(vertical = 8.dp)
            ) {
                // Section 1: Building & Location
                Card(
                    modifier = Modifier
                        .widthIn(max = 1000.dp)
                        .fillMaxWidth()
                        .align(Alignment.CenterHorizontally)
                        .padding(horizontal = 10.dp, vertical = 6.dp),
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                    border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.15f))
                ) {
                    Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 16.dp)) {
                        SectionHeader(title = "Building & Location", icon = Icons.Default.LocationCity)
                        Spacer(modifier = Modifier.height(12.dp))

                        SleekInputField(
                            label = "Building / Property Name",
                            value = buildingName,
                            placeholder = "Enter the site name",
                            icon = Icons.Default.Domain,
                            enabled = !isSubmitting,
                            onValueChange = { buildingName = it }
                        )

                        SleekInputField(
                            label = "Street Address",
                            value = streetAddress,
                            placeholder = "Enter the site address",
                            icon = Icons.Default.HomeWork,
                            enabled = !isSubmitting,
                            onValueChange = { streetAddress = it }
                        )
                        
                        BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                            if (maxWidth < 520.dp) {
                                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    SleekInputField(
                                        label = "City",
                                        value = city,
                                        placeholder = "e.g. Brampton",
                                        icon = Icons.Default.LocationOn,
                                        enabled = !isSubmitting,
                                        onValueChange = { city = it }
                                    )
                                    SleekDropdownField(
                                        label = "Province",
                                        selectedValue = province,
                                        options = provinces,
                                        icon = Icons.Default.Explore,
                                        enabled = !isSubmitting,
                                        onOptionSelected = { province = it }
                                    )
                                }
                            } else {
                                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                    Box(modifier = Modifier.weight(1.5f)) {
                                        SleekInputField(
                                            label = "City",
                                            value = city,
                                            placeholder = "e.g. Brampton",
                                            icon = Icons.Default.LocationOn,
                                            enabled = !isSubmitting,
                                            onValueChange = { city = it }
                                        )
                                    }
                                    Box(modifier = Modifier.weight(1f)) {
                                        SleekDropdownField(
                                            label = "Province",
                                            selectedValue = province,
                                            options = provinces,
                                            icon = Icons.Default.Explore,
                                            enabled = !isSubmitting,
                                            onOptionSelected = { province = it }
                                        )
                                    }
                                }
                            }
                        }
                        
                        SleekInputField(
                            label = "Postal Code",
                            value = postalCode,
                            placeholder = "e.g. L6T 3T2",
                            icon = Icons.Default.MarkunreadMailbox,
                            enabled = !isSubmitting,
                            onValueChange = { postalCode = it }
                        )

                        SleekInputField(
                            label = "Site instructions (optional)",
                            value = siteInstructions,
                            placeholder = "Access steps or site-specific inspection notes",
                            icon = Icons.Default.Description,
                            isMultiline = true,
                            enabled = !isSubmitting,
                            onValueChange = { siteInstructions = it }
                        )
                        SleekInputField(
                            label = "Keybox / access code (optional)",
                            value = keyboxCode,
                            placeholder = "Enter the verified site code",
                            icon = Icons.Default.VpnKey,
                            enabled = !isSubmitting,
                            onValueChange = { keyboxCode = it }
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 6.dp),
                            verticalAlignment = Alignment.Top,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.MyLocation,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.padding(top = 2.dp)
                            )
                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(
                                    when {
                                        isGeocoding -> "Finding map location…"
                                        siteCoordinates != null -> "Map location detected automatically."
                                        geocodingStatus.isNotBlank() -> geocodingStatus
                                        else -> "Map location is detected automatically after you enter the full address."
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    "© OpenStreetMap contributors",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.75f)
                                )
                            }
                        }
                    }
                }
                
                // Section 2: Service Configuration
                Card(
                    modifier = Modifier
                        .widthIn(max = 1000.dp)
                        .fillMaxWidth()
                        .align(Alignment.CenterHorizontally)
                        .padding(horizontal = 10.dp, vertical = 6.dp),
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                    border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.15f))
                ) {
                    Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 16.dp)) {
                        SectionHeader(title = "Service Details & Priority", icon = Icons.Default.Build)
                        Spacer(modifier = Modifier.height(18.dp))

                        SleekInputField(
                            label = "Required certifications (optional)",
                            value = requiredCertificationsText,
                            placeholder = "Comma separated, e.g. CFAA, NFPA 72",
                            icon = Icons.Default.Verified,
                            enabled = !isSubmitting,
                            onValueChange = { requiredCertificationsText = it }
                        )
                        
                        SleekDropdownField(
                            label = "Service Type",
                            selectedValue = type,
                            options = listOf("MONTHLY INSPECTION", "ANNUAL INSPECTION", "INSPECTION", "REPAIR", "MAINTENANCE", "EMERGENCY"),
                            icon = Icons.Default.Construction,
                            enabled = !isSubmitting,
                            onOptionSelected = { type = it }
                        )
                        
                        SleekDropdownField(
                            label = "Priority Level",
                            selectedValue = priority,
                            options = listOf("LOW", "MEDIUM", "HIGH", "CRITICAL"),
                            icon = Icons.Default.Flag,
                            enabled = !isSubmitting,
                            onOptionSelected = { priority = it }
                        )
                        
                        SleekInputField(
                            label = "Dispatcher Notes (Optional)",
                            value = notes,
                            placeholder = "Add special instructions or access codes...",
                            icon = Icons.Default.Description,
                            isMultiline = true,
                            enabled = !isSubmitting,
                            onValueChange = { notes = it }
                        )
                    }
                }

                // Section 3: Technician Assignment / Do Later
                Card(
                    modifier = Modifier
                        .widthIn(max = 1000.dp)
                        .fillMaxWidth()
                        .align(Alignment.CenterHorizontally)
                        .padding(horizontal = 10.dp, vertical = 6.dp),
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                    border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.15f))
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        SectionHeader(title = "Technician Assignment", icon = Icons.Default.Group)

                        // Mode Selector: Do Later (Unassigned) vs Assign Now
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Surface(
                                onClick = {
                                    assignMode = "later"
                                    selectedTechId = null
                                    selectedTechName = null
                                    selectedTechPhone = null
                                },
                                shape = RoundedCornerShape(12.dp),
                                color = if (assignMode == "later") Color(0xFFEFF6FF) else Color(0xFFF8FAFC),
                                border = BorderStroke(1.dp, if (assignMode == "later") Color(0xFF2563EB) else Color(0xFFE2E8F0)),
                                modifier = Modifier.weight(1f)
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    RadioButton(
                                        selected = assignMode == "later",
                                        onClick = {
                                            assignMode = "later"
                                            selectedTechId = null
                                            selectedTechName = null
                                            selectedTechPhone = null
                                        },
                                        colors = RadioButtonDefaults.colors(selectedColor = Color(0xFF2563EB))
                                    )
                                    Column {
                                        Text("Do Later", fontWeight = FontWeight.Black, fontSize = 14.sp, color = Color(0xFF0F172A))
                                        Text("Save as Unassigned", style = MaterialTheme.typography.labelSmall, color = Color(0xFF64748B))
                                    }
                                }
                            }

                            Surface(
                                onClick = { if (technicians.isNotEmpty()) assignMode = "now" },
                                shape = RoundedCornerShape(12.dp),
                                color = if (assignMode == "now") Color(0xFFEFF6FF) else Color(0xFFF8FAFC),
                                border = BorderStroke(1.dp, if (assignMode == "now") Color(0xFF2563EB) else Color(0xFFE2E8F0)),
                                modifier = Modifier.weight(1f)
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    RadioButton(
                                        selected = assignMode == "now",
                                        onClick = { assignMode = "now" },
                                        colors = RadioButtonDefaults.colors(selectedColor = Color(0xFF2563EB))
                                    )
                                    Column {
                                        Text("Assign Now", fontWeight = FontWeight.Black, fontSize = 14.sp, color = Color(0xFF0F172A))
                                        Text("Select Technician", style = MaterialTheme.typography.labelSmall, color = Color(0xFF64748B))
                                    }
                                }
                            }
                        }

                        if (assignMode == "now") {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text("Select Field Technician:", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, color = Color(0xFF475569))

                                if (technicians.isEmpty()) {
                                    Text(
                                        "No active technicians are available. Add or activate a technician before assigning this work order.",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = Color(0xFF64748B)
                                    )
                                }

                                technicians.forEach { tech ->
                                    val techFullName = "${tech.firstName} ${tech.lastName}".trim().ifEmpty { tech.firstName }
                                    val isTechSelected = selectedTechId == tech.id

                                    val todayTaskCount = remember(workOrders, tech.id, scheduleDateText) {
                                        val dateToCheck = if (scheduleDateText.isNotBlank()) scheduleDateText else nowLocal.date.toString()
                                        workOrders.count { order ->
                                            val isAssignedToTech = order.technicianId == tech.id || order.assignedTechnicians.any { it.id == tech.id }
                                            val isForDate = order.scheduledAt?.startsWith(dateToCheck) == true ||
                                                (order.scheduledAt.isNullOrBlank() && order.assignedAt?.startsWith(dateToCheck) == true)
                                            isAssignedToTech && isForDate
                                        }
                                    }

                                    Surface(
                                        onClick = {
                                            selectedTechId = tech.id
                                            selectedTechName = techFullName
                                            selectedTechPhone = tech.phoneNumber
                                        },
                                        shape = RoundedCornerShape(12.dp),
                                        color = if (isTechSelected) Color(0xFFECFDF5) else Color(0xFFF8FAFC),
                                        border = BorderStroke(1.dp, if (isTechSelected) Color(0xFF10B981) else Color(0xFFE2E8F0)),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp).fillMaxWidth(),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                                Surface(
                                                    modifier = Modifier.size(34.dp),
                                                    shape = CircleShape,
                                                    color = if (isTechSelected) Color(0xFF10B981).copy(alpha = 0.15f) else Color(0xFFF1F5F9)
                                                ) {
                                                    Box(contentAlignment = Alignment.Center) {
                                                        Icon(
                                                            Icons.Default.Person,
                                                            contentDescription = null,
                                                            tint = if (isTechSelected) Color(0xFF059669) else Color(0xFF64748B),
                                                            modifier = Modifier.size(18.dp)
                                                        )
                                                    }
                                                }
                                                Column {
                                                    Text(
                                                        text = "A - $techFullName",
                                                        fontWeight = FontWeight.Black,
                                                        fontSize = 14.sp,
                                                        color = Color(0xFF0F172A)
                                                    )
                                                    Row(
                                                        verticalAlignment = Alignment.CenterVertically,
                                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                                    ) {
                                                        Text(
                                                            text = tech.phoneNumber.ifBlank { "No phone listed" },
                                                            style = MaterialTheme.typography.labelSmall,
                                                            color = Color(0xFF64748B)
                                                        )
                                                        Surface(
                                                            color = if (todayTaskCount > 0) Color(0xFFEFF6FF) else Color(0xFFF8FAFC),
                                                            shape = RoundedCornerShape(100.dp),
                                                            border = BorderStroke(1.dp, if (todayTaskCount > 0) Color(0xFF2563EB).copy(alpha = 0.3f) else Color(0xFFCBD5E1))
                                                        ) {
                                                            Row(
                                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                                                verticalAlignment = Alignment.CenterVertically,
                                                                horizontalArrangement = Arrangement.spacedBy(3.dp)
                                                            ) {
                                                                Icon(
                                                                    imageVector = Icons.Default.Event,
                                                                    contentDescription = null,
                                                                    tint = if (todayTaskCount > 0) Color(0xFF2563EB) else Color(0xFF64748B),
                                                                    modifier = Modifier.size(10.dp)
                                                                )
                                                                Text(
                                                                    text = if (todayTaskCount == 1) "1 Task Today" else "$todayTaskCount Tasks Today",
                                                                    style = MaterialTheme.typography.labelSmall,
                                                                    color = if (todayTaskCount > 0) Color(0xFF1D4ED8) else Color(0xFF64748B),
                                                                    fontWeight = FontWeight.Bold,
                                                                    fontSize = 9.5.sp,
                                                                    maxLines = 1,
                                                                    softWrap = false
                                                                )
                                                            }
                                                        }
                                                    }
                                                }
                                            }

                                            RadioButton(
                                                selected = isTechSelected,
                                                onClick = {
                                                    selectedTechId = tech.id
                                                    selectedTechName = techFullName
                                                    selectedTechPhone = tech.phoneNumber
                                                },
                                                colors = RadioButtonDefaults.colors(selectedColor = Color(0xFF10B981))
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // Section 4: Schedule Date & Time Window (Only shown when Assign Now is selected)
                if (assignMode == "now") {
                    Card(
                        modifier = Modifier
                            .widthIn(max = 1000.dp)
                            .fillMaxWidth()
                            .align(Alignment.CenterHorizontally)
                            .padding(horizontal = 10.dp, vertical = 6.dp),
                        shape = RoundedCornerShape(20.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.15f))
                    ) {
                        Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            SectionHeader(title = "Schedule Date & Time Window", icon = Icons.Default.Event)

                            SleekPickerField(
                                label = "Scheduled Date",
                                value = scheduleDateText,
                                placeholder = "Choose Date",
                                icon = Icons.Default.CalendarToday,
                                onClick = { showDatePicker = true }
                            )

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Box(modifier = Modifier.weight(1f)) {
                                    SleekPickerField(
                                        label = "Start Time",
                                        value = formatTimeForDisplay(startTimeText),
                                        placeholder = "Start Time",
                                        icon = Icons.Default.AccessTime,
                                        onClick = { showStartTimePicker = true }
                                    )
                                }

                                Box(modifier = Modifier.weight(1f)) {
                                    SleekPickerField(
                                        label = "End Time",
                                        value = formatTimeForDisplay(endTimeText),
                                        placeholder = "End Time",
                                        icon = Icons.Default.Schedule,
                                        onClick = { showEndTimePicker = true }
                                    )
                                }
                            }
                        }
                    }
                }

                // Section 5: Important / Emergency Contacts (Only shown when Assign Now is selected)
                if (assignMode == "now") {
                    Card(
                        modifier = Modifier
                            .widthIn(max = 1000.dp)
                            .fillMaxWidth()
                            .align(Alignment.CenterHorizontally)
                            .padding(horizontal = 10.dp, vertical = 6.dp),
                        shape = RoundedCornerShape(20.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.15f))
                    ) {
                        Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                            SectionHeader(title = "Important Site Contacts", icon = Icons.Default.PhoneInTalk)

                            // Clean Stacked Inputs for Contact Details
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                SleekInputField(
                                    label = "Contact Name / Title",
                                    value = newContactName,
                                    placeholder = "e.g. Site Security, Property Manager",
                                    icon = Icons.Default.Person,
                                    enabled = !isSubmitting,
                                    onValueChange = { newContactName = it }
                                )

                                SleekInputField(
                                    label = "Phone Number",
                                    value = newContactPhone,
                                    placeholder = "Enter contact phone number",
                                    icon = Icons.Default.Phone,
                                    enabled = !isSubmitting,
                                    onValueChange = { newContactPhone = it }
                                )

                                Button(
                                    onClick = {
                                        if (newContactName.isNotBlank() && newContactPhone.isNotBlank()) {
                                            emergencyContactsList.add(EmergencyContact(name = newContactName.trim(), phoneNumber = newContactPhone.trim()))
                                            newContactName = ""
                                            newContactPhone = ""
                                        }
                                    },
                                    modifier = Modifier.fillMaxWidth().height(44.dp),
                                    shape = RoundedCornerShape(12.dp),
                                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF2563EB)),
                                    enabled = newContactName.isNotBlank() && newContactPhone.isNotBlank()
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        Icon(Icons.Default.Add, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
                                        Text("Add Site Contact", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                                    }
                                }
                            }

                            // List of added contacts
                            if (emergencyContactsList.isNotEmpty()) {
                                HorizontalDivider(color = Color.Black.copy(alpha = 0.05f))
                                Text("ADDED SITE CONTACTS", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Black, color = Color(0xFF64748B), letterSpacing = 1.sp)

                                emergencyContactsList.forEach { contact ->
                                    Surface(
                                        shape = RoundedCornerShape(14.dp),
                                        color = Color(0xFFF8FAFC),
                                        border = BorderStroke(1.dp, Color(0xFFE2E8F0)),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp).fillMaxWidth(),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                                Surface(
                                                    modifier = Modifier.size(36.dp),
                                                    shape = CircleShape,
                                                    color = Color(0xFFEFF6FF)
                                                ) {
                                                    Box(contentAlignment = Alignment.Center) {
                                                        Icon(Icons.Default.PhoneEnabled, contentDescription = null, tint = Color(0xFF2563EB), modifier = Modifier.size(18.dp))
                                                    }
                                                }
                                                Column {
                                                    Text(contact.name, fontWeight = FontWeight.Black, color = Color(0xFF0F172A), fontSize = 14.sp)
                                                    Text(contact.phoneNumber, style = MaterialTheme.typography.labelSmall, color = Color(0xFF2563EB), fontWeight = FontWeight.Bold)
                                                }
                                            }

                                            IconButton(
                                                onClick = { emergencyContactsList.remove(contact) },
                                                modifier = Modifier.size(32.dp)
                                            ) {
                                                Icon(Icons.Default.DeleteOutline, contentDescription = "Remove", tint = Color(0xFFEF4444), modifier = Modifier.size(18.dp))
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(80.dp))
            }
        }

        if (isSubmitting) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.45f))
                    .clickable(enabled = false) {},
                contentAlignment = Alignment.Center
            ) {
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    elevation = CardDefaults.cardElevation(defaultElevation = 8.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(28.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        CircularProgressIndicator(
                            color = MaterialTheme.colorScheme.primary,
                            strokeWidth = 3.dp,
                            modifier = Modifier.size(44.dp)
                        )
                        Spacer(modifier = Modifier.height(16.dp))
                        Text(
                            text = "Creating Work Order...",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }
        }

        if (showDatePicker) {
            DatePickerDialog(
                onDismissRequest = { showDatePicker = false },
                confirmButton = {
                    TextButton(onClick = {
                        datePickerState.selectedDateMillis?.let {
                            val date = Instant.fromEpochMilliseconds(it)
                                .toLocalDateTime(TimeZone.UTC)
                                .date
                            scheduleDateText = date.toString()
                        }
                        showDatePicker = false
                    }) { Text("OK", fontWeight = FontWeight.ExtraBold) }
                },
                dismissButton = {
                    TextButton(onClick = { showDatePicker = false }) {
                        Text("Cancel")
                    }
                }
            ) {
                DatePicker(
                    state = datePickerState,
                    colors = DatePickerDefaults.colors(
                        titleContentColor = MaterialTheme.colorScheme.primary,
                        headlineContentColor = MaterialTheme.colorScheme.primary,
                        selectedDayContainerColor = MaterialTheme.colorScheme.primary
                    )
                )
            }
        }

        if (showStartTimePicker) {
            TimePickerDialog(
                onDismissRequest = { showStartTimePicker = false },
                confirmButton = {
                    TextButton(onClick = {
                        val hour = if (startTimePickerState.hour < 10) "0${startTimePickerState.hour}" else "${startTimePickerState.hour}"
                        val minute = if (startTimePickerState.minute < 10) "0${startTimePickerState.minute}" else "${startTimePickerState.minute}"
                        startTimeText = "$hour:$minute"
                        showStartTimePicker = false
                    }) { Text("OK", fontWeight = FontWeight.ExtraBold) }
                }
            ) {
                TimePicker(state = startTimePickerState)
            }
        }

        if (showEndTimePicker) {
            TimePickerDialog(
                onDismissRequest = { showEndTimePicker = false },
                confirmButton = {
                    TextButton(onClick = {
                        val hour = if (endTimePickerState.hour < 10) "0${endTimePickerState.hour}" else "${endTimePickerState.hour}"
                        val minute = if (endTimePickerState.minute < 10) "0${endTimePickerState.minute}" else "${endTimePickerState.minute}"
                        endTimeText = "$hour:$minute"
                        showEndTimePicker = false
                    }) { Text("OK", fontWeight = FontWeight.ExtraBold) }
                }
            ) {
                TimePicker(state = endTimePickerState)
            }
        }
    }
}

private data class SiteCoordinates(
    val latitude: Double,
    val longitude: Double
)

@Serializable
private data class NominatimLocation(
    val lat: String,
    val lon: String
)

@Composable
private fun SectionHeader(title: String, icon: ImageVector) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Box(
            modifier = Modifier
                .width(4.dp)
                .height(20.dp)
                .clip(RoundedCornerShape(2.dp))
                .background(MaterialTheme.colorScheme.primary)
        )
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(20.dp)
        )
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.primary,
            fontWeight = FontWeight.Black
        )
    }
}

@Composable
private fun SleekInputField(
    label: String,
    value: String,
    placeholder: String,
    icon: ImageVector,
    enabled: Boolean = true,
    isMultiline: Boolean = false,
    onValueChange: (String) -> Unit
) {
    Column(modifier = Modifier.padding(vertical = 6.dp)) {
        Text(
            text = label, 
            style = MaterialTheme.typography.labelMedium, 
            color = MaterialTheme.colorScheme.onSurface, 
            fontWeight = FontWeight.ExtraBold, 
            modifier = Modifier.padding(start = 2.dp, bottom = 6.dp)
        )
        OutlinedTextField(
            value = value,
            onValueChange = onValueChange,
            enabled = enabled,
            placeholder = {
                Text(
                    text = placeholder,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.35f),
                    style = MaterialTheme.typography.bodyMedium
                )
            },
            leadingIcon = {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp)
                )
            },
            modifier = Modifier
                .fillMaxWidth()
                .then(if (isMultiline) Modifier.height(110.dp) else Modifier),
            shape = RoundedCornerShape(16.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = MaterialTheme.colorScheme.primary,
                unfocusedBorderColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f),
                focusedContainerColor = MaterialTheme.colorScheme.surface,
                unfocusedContainerColor = MaterialTheme.colorScheme.surface,
                focusedTextColor = MaterialTheme.colorScheme.onSurface,
                unfocusedTextColor = MaterialTheme.colorScheme.onSurface
            ),
            textStyle = MaterialTheme.typography.bodyMedium.copy(
                color = MaterialTheme.colorScheme.onSurface,
                fontWeight = FontWeight.SemiBold
            ),
            singleLine = !isMultiline
        )
    }
}

@Composable
private fun SleekDropdownField(
    label: String,
    selectedValue: String,
    options: List<String>,
    icon: ImageVector,
    enabled: Boolean = true,
    onOptionSelected: (String) -> Unit
) {
    var expanded by remember { mutableStateOf(false) }

    Column(modifier = Modifier.padding(vertical = 6.dp)) {
        Text(
            text = label, 
            style = MaterialTheme.typography.labelMedium, 
            color = MaterialTheme.colorScheme.onSurface, 
            fontWeight = FontWeight.ExtraBold, 
            modifier = Modifier.padding(start = 2.dp, bottom = 6.dp)
        )
        Box {
            Surface(
                onClick = { if (enabled) expanded = true },
                modifier = Modifier.fillMaxWidth().height(54.dp),
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surface,
                border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.25f))
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp).fillMaxSize(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = icon,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp)
                        )
                        Text(
                            text = selectedValue.ifEmpty { "Select..." },
                            color = if (selectedValue.isEmpty()) MaterialTheme.colorScheme.onSurface.copy(alpha = 0.35f) else MaterialTheme.colorScheme.onSurface,
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                    Icon(
                        imageVector = Icons.Default.KeyboardArrowDown,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f),
                        modifier = Modifier.size(22.dp)
                    )
                }
            }
            DropdownMenu(
                expanded = expanded,
                onDismissRequest = { expanded = false },
                modifier = Modifier
                    .fillMaxWidth(0.85f)
                    .background(MaterialTheme.colorScheme.surface)
            ) {
                options.forEach { option ->
                    val isSelected = option == selectedValue
                    DropdownMenuItem(
                        text = {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = option,
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = if (isSelected) FontWeight.ExtraBold else FontWeight.Medium,
                                    color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                                )
                                if (isSelected) {
                                    Icon(
                                        imageVector = Icons.Default.Check,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        },
                        onClick = {
                            onOptionSelected(option)
                            expanded = false
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun SleekPickerField(
    label: String,
    value: String,
    placeholder: String,
    icon: ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        Surface(
            onClick = onClick,
            shape = RoundedCornerShape(12.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.3f)),
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp)
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(12.dp))
                Text(
                    text = if (value.isBlank()) placeholder else value,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Bold,
                    color = if (value.isBlank()) MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f) else MaterialTheme.colorScheme.onSurface
                )
            }
        }
    }
}
