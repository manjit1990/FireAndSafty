package com.yoga.firesafety.shared.presentation.inspection

import androidx.compose.foundation.background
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun InspectionFormScreen(
    orderId: String = "",
    formType: String,
    currentUserName: String = "",
    onBackClick: () -> Unit,
    onSaveClick: (Map<String, String>) -> Unit
) {
    val title = when (formType) {
        "annual" -> "Annual Inspection"
        "deficiency" -> "Monthly Deficiency"
        else -> "Monthly Inspection"
    }

    val formData = remember { mutableStateMapOf<String, String>() }
    var isSaving by remember { mutableStateOf(false) }
    
    Scaffold(
        topBar = {
            CenterAlignedTopAppBar(
                title = { 
                    Text(
                        text = title, 
                        style = MaterialTheme.typography.titleMedium, 
                        fontWeight = FontWeight.Black,
                        color = Color(0xFF131A30),
                        fontSize = 17.sp
                    ) 
                },
                navigationIcon = {
                    IconButton(onClick = onBackClick) {
                        Icon(Icons.Default.Close, contentDescription = "Close", tint = Color(0xFF131A30))
                    }
                },
                actions = {
                    IconButton(onClick = {}) {
                        Icon(Icons.Default.MoreVert, contentDescription = "More", tint = Color(0xFF131A30))
                    }
                },
                colors = TopAppBarDefaults.centerAlignedTopAppBarColors(
                    containerColor = Color(0xFFF8F9FB),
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
            // Status Header Info
            Column(modifier = Modifier.padding(horizontal = 24.dp, vertical = 16.dp)) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Column {
                        Text("Last updated", style = MaterialTheme.typography.labelSmall, color = Color(0xFF64748B), fontWeight = FontWeight.Bold)
                        Text(if (isSaving) "Saving..." else "Ready", style = MaterialTheme.typography.bodySmall, color = Color(0xFF131A30), fontWeight = FontWeight.Black)
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        Text("Status", style = MaterialTheme.typography.labelSmall, color = Color(0xFF64748B), fontWeight = FontWeight.Bold)
                        Text(if (formData.isNotEmpty()) "In Progress" else "New", style = MaterialTheme.typography.bodySmall, color = Color(0xFF10B981), fontWeight = FontWeight.Black)
                    }
                }
            }
            
            HorizontalDivider(color = Color.Black.copy(alpha = 0.05f))
            
            when (formType) {
                "deficiency" -> DeficiencyForm(formData, currentUserName)
                "annual" -> AnnualInspectionForm(formData, currentUserName)
                else -> MonthlyInspectionForm(formData, currentUserName)
            }

            // Scrollable Save Button Row
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Button(
                    onClick = {
                        if (!isSaving) {
                            isSaving = true
                            onSaveClick(formData.toMap())
                        }
                    },
                    modifier = Modifier.weight(1f).height(48.dp),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF10B981)),
                    enabled = !isSaving
                ) {
                    if (isSaving) {
                        CircularProgressIndicator(modifier = Modifier.size(20.dp), color = Color.White, strokeWidth = 2.dp)
                    } else {
                        Text("Save Inspection", fontWeight = FontWeight.Black, fontSize = 16.sp)
                    }
                }
                
                Surface(
                    modifier = Modifier.size(48.dp),
                    shape = RoundedCornerShape(12.dp),
                    color = Color.Black.copy(alpha = 0.03f),
                    border = androidx.compose.foundation.BorderStroke(1.dp, Color.Black.copy(alpha = 0.05f))
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(Icons.Default.MoreHoriz, contentDescription = null, tint = Color(0xFF131A30).copy(alpha = 0.4f))
                    }
                }
            }
            
            Spacer(modifier = Modifier.height(100.dp))
        }
    }
}

@Composable
fun MonthlyInspectionForm(formData: MutableMap<String, String>, currentUserName: String = "") {
    Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Text(
            text = "Monthly Fire Alarm Test and Inspection", 
            style = MaterialTheme.typography.titleMedium, 
            color = Color(0xFF131A30), 
            fontWeight = FontWeight.Black
        )
        
        var selectedMonth by remember { mutableStateOf(formData["selectedMonth"] ?: "") }
        DropdownField(
            label = "Month of Inspection:",
            selectedValue = selectedMonth,
            options = listOf("January", "February", "March", "April", "May", "June", "July", "August", "September", "October", "November", "December"),
            onOptionSelected = { selectedMonth = it; formData["selectedMonth"] = it }
        )
        
        var acPower by remember { mutableStateOf(formData["acPower"] ?: "") }
        DropdownField(
            label = "AC Power Light On Upon Arrival?",
            selectedValue = acPower,
            options = listOf("Yes", "No", "N/A"),
            onOptionSelected = { acPower = it; formData["acPower"] = it }
        )
        
        var systemNormal by remember { mutableStateOf(formData["systemNormal"] ?: "") }
        DropdownField(
            label = "System Normal Upon Arrival?",
            selectedValue = systemNormal,
            options = listOf("Yes", "No", "N/A"),
            onOptionSelected = { systemNormal = it; formData["systemNormal"] = it }
        )
        
        var condition by remember { mutableStateOf(formData["condition"] ?: "") }
        FormField("If No, Explain Condition of system", condition) { condition = it; formData["condition"] = it }
        
        var alarmDeviceLoc by remember { mutableStateOf(formData["alarmDeviceLoc"] ?: "") }
        FormField("Location of Alarm Initiating Device Tested:", alarmDeviceLoc) { alarmDeviceLoc = it; formData["alarmDeviceLoc"] = it }
        
        var deviceFunctioned by remember { mutableStateOf(formData["deviceFunctioned"] ?: "") }
        DropdownField(
            label = "Tested device functioned correctly?",
            selectedValue = deviceFunctioned,
            options = listOf("Yes", "No", "N/A"),
            onOptionSelected = { deviceFunctioned = it; formData["deviceFunctioned"] = it }
        )
        
        var audibleSignal by remember { mutableStateOf(formData["audibleSignal"] ?: "") }
        DropdownField(
            label = "Operation of common audible signal confirmed:",
            selectedValue = audibleSignal,
            options = listOf("Yes", "No", "N/A"),
            onOptionSelected = { audibleSignal = it; formData["audibleSignal"] = it }
        )
        
        var standbyPower by remember { mutableStateOf(formData["standbyPower"] ?: "") }
        DropdownField(
            label = "Inspection completed on standby power?",
            selectedValue = standbyPower,
            options = listOf("Yes", "No", "N/A"),
            onOptionSelected = { standbyPower = it; formData["standbyPower"] = it }
        )
        
        var voiceTested by remember { mutableStateOf(formData["voiceTested"] ?: "") }
        DropdownField(
            label = "Voice communication system tested?",
            selectedValue = voiceTested,
            options = listOf("Yes", "No", "N/A"),
            onOptionSelected = { voiceTested = it; formData["voiceTested"] = it }
        )
        
        var phoneLoc by remember { mutableStateOf(formData["phoneLoc"] ?: "") }
        FormField("Location of telephone tested:", phoneLoc) { phoneLoc = it; formData["phoneLoc"] = it }
        
        var facpClear by remember { mutableStateOf(formData["facpClear"] ?: "") }
        DropdownField(
            label = "FACP Clear Upon Departure:",
            selectedValue = facpClear,
            options = listOf("Yes", "No", "N/A"),
            onOptionSelected = { facpClear = it; formData["facpClear"] = it }
        )
        
        var sprinklerTested by remember { mutableStateOf(formData["sprinklerTested"] ?: "") }
        DropdownField(
            label = "Was the sprinkler system alarm tested?",
            selectedValue = sprinklerTested,
            options = listOf("Yes", "No", "N/A"),
            onOptionSelected = { sprinklerTested = it; formData["sprinklerTested"] = it }
        )
        
        var sprinklerReason by remember { mutableStateOf(formData["sprinklerReason"] ?: "") }
        FormField("If no, list reason why:", sprinklerReason) { sprinklerReason = it; formData["sprinklerReason"] = it }
        
        var valvesInspected by remember { mutableStateOf(formData["valvesInspected"] ?: "") }
        DropdownField(
            label = "Were all sprinkler control valves inspected?",
            selectedValue = valvesInspected,
            options = listOf("Yes", "No", "N/A"),
            onOptionSelected = { valvesInspected = it; formData["valvesInspected"] = it }
        )
        
        var valvesReason by remember { mutableStateOf(formData["valvesReason"] ?: "") }
        FormField("If no, list locations not checked and reason why:", valvesReason) { valvesReason = it; formData["valvesReason"] = it }
        
        var extinguishersChecked by remember { mutableStateOf(formData["extinguishersChecked"] ?: "") }
        DropdownField(
            label = "Were all fire extinguishers on site checked during inspection?",
            selectedValue = extinguishersChecked,
            options = listOf("Yes", "No", "N/A"),
            onOptionSelected = { extinguishersChecked = it; formData["extinguishersChecked"] = it }
        )
        
        var extinguishersReason by remember { mutableStateOf(formData["extinguishersReason"] ?: "") }
        FormField("If no, list locations not checked and reason why:", extinguishersReason) { extinguishersReason = it; formData["extinguishersReason"] = it }
        
        var hoseChecked by remember { mutableStateOf(formData["hoseChecked"] ?: "") }
        DropdownField(
            label = "Were all fire hose stations ( cabinets) checked during inspection?",
            selectedValue = hoseChecked,
            options = listOf("Yes", "No", "N/A"),
            onOptionSelected = { hoseChecked = it; formData["hoseChecked"] = it }
        )
        
        var hoseReason by remember { mutableStateOf(formData["hoseReason"] ?: "") }
        FormField("If no, list locations not checked and reason why:", hoseReason) { hoseReason = it; formData["hoseReason"] = it }
        
        var emergencyTested by remember { mutableStateOf(formData["emergencyTested"] ?: "") }
        DropdownField(
            label = "Were all emergency lighting units tested for transfer to battery power?",
            selectedValue = emergencyTested,
            options = listOf("Yes", "No", "N/A"),
            onOptionSelected = { emergencyTested = it; formData["emergencyTested"] = it }
        )
        
        var emergencyReason by remember { mutableStateOf(formData["emergencyReason"] ?: "") }
        FormField("If no, list locations not tested and reason why:", emergencyReason) { emergencyReason = it; formData["emergencyReason"] = it }
        
        var inspectorName by remember { mutableStateOf(formData["inspectorName"]?.takeIf { it.isNotBlank() && it != "dsfdsf" } ?: currentUserName) }
        LaunchedEffect(currentUserName) {
            if (formData["inspectorName"].isNullOrBlank() && currentUserName.isNotBlank()) {
                inspectorName = currentUserName
                formData["inspectorName"] = currentUserName
            }
        }
        FormField("Name(s) of inspector(s) & Team Members:", inspectorName) { inspectorName = it; formData["inspectorName"] = it }
        
        var comments by remember { mutableStateOf(formData["comments"] ?: "") }
        FormField("COMMENTS", comments, isMultiline = true) { comments = it; formData["comments"] = it }
    }
}

@Composable
fun DeficiencyForm(formData: MutableMap<String, String>, currentUserName: String = "") {
    Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Text("Fire Alarm Deficiency", style = MaterialTheme.typography.titleMedium, color = Color(0xFF131A30), fontWeight = FontWeight.Black)
        
        var techName by remember { mutableStateOf(formData["techName"]?.takeIf { it.isNotBlank() && it != "dsfdsf" } ?: currentUserName) }
        LaunchedEffect(currentUserName) {
            if (formData["techName"].isNullOrBlank() && currentUserName.isNotBlank()) {
                techName = currentUserName
                formData["techName"] = currentUserName
                formData["inspectorName"] = currentUserName
            }
        }
        FormField("Technician Name & Team Members", techName) { techName = it; formData["techName"] = it; formData["inspectorName"] = it }
        
        var fireDef by remember { mutableStateOf(formData["fireDef"] ?: "") }
        FormField("Fire Alarm Deficiency", fireDef) { fireDef = it; formData["fireDef"] = it }
        
        var sprinklerDef by remember { mutableStateOf(formData["sprinklerDef"] ?: "") }
        FormField("Sprinkler Deficiency", sprinklerDef) { sprinklerDef = it; formData["sprinklerDef"] = it }
        
        var extDef by remember { mutableStateOf(formData["extDef"] ?: "") }
        FormField("Fire Extinguishers & Hoses Deficiency", extDef) { extDef = it; formData["extDef"] = it }
        
        var lightDef by remember { mutableStateOf(formData["lightDef"] ?: "") }
        FormField("Emergency Light Deficiency", lightDef) { lightDef = it; formData["lightDef"] = it }
    }
}

@Composable
fun AnnualInspectionForm(formData: MutableMap<String, String>, currentUserName: String = "") {
    Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Text(
            text = "Annual Fire Protection System Inspection & Testing", 
            style = MaterialTheme.typography.titleMedium, 
            color = Color(0xFF131A30), 
            fontWeight = FontWeight.Black
        )

        var inspectionYear by remember { mutableStateOf(formData["inspectionYear"] ?: "2026") }
        FormField("Year of Annual Inspection:", inspectionYear) { inspectionYear = it; formData["inspectionYear"] = it }

        var facpModel by remember { mutableStateOf(formData["facpModel"] ?: "") }
        FormField("Fire Alarm Control Panel (FACP) Make & Model:", facpModel) { facpModel = it; formData["facpModel"] = it }

        var facpPower by remember { mutableStateOf(formData["facpPower"] ?: "") }
        DropdownField(
            label = "Primary AC Power & Secondary Battery Test Passed?",
            selectedValue = facpPower,
            options = listOf("Passed", "Failed", "Deficiency Noted", "N/A"),
            onOptionSelected = { facpPower = it; formData["facpPower"] = it }
        )

        var initiatingDevices by remember { mutableStateOf(formData["initiatingDevices"] ?: "") }
        DropdownField(
            label = "All Initiating Devices (Smoke, Heat, Duct) Tested?",
            selectedValue = initiatingDevices,
            options = listOf("100% Tested - Passed", "Tested with Deficiencies", "Not Completed", "N/A"),
            onOptionSelected = { initiatingDevices = it; formData["initiatingDevices"] = it }
        )

        var notificationDevices by remember { mutableStateOf(formData["notificationDevices"] ?: "") }
        DropdownField(
            label = "Audible & Visual Notification Appliances (Horns/Strobes):",
            selectedValue = notificationDevices,
            options = listOf("100% Operational", "Deficiencies Noted", "N/A"),
            onOptionSelected = { notificationDevices = it; formData["notificationDevices"] = it }
        )

        var mainDrainTest by remember { mutableStateOf(formData["mainDrainTest"] ?: "") }
        FormField("Sprinkler Main Drain Static & Residual Pressure (PSI):", mainDrainTest) { mainDrainTest = it; formData["mainDrainTest"] = it }

        var flowSwitches by remember { mutableStateOf(formData["flowSwitches"] ?: "") }
        DropdownField(
            label = "Waterflow & Tamper Switches Annual Inspection:",
            selectedValue = flowSwitches,
            options = listOf("Passed", "Failed", "N/A"),
            onOptionSelected = { flowSwitches = it; formData["flowSwitches"] = it }
        )

        var firePumpTest by remember { mutableStateOf(formData["firePumpTest"] ?: "") }
        DropdownField(
            label = "Fire Pump Annual Flow Test (if applicable):",
            selectedValue = firePumpTest,
            options = listOf("Passed", "Failed", "No Fire Pump On Site", "N/A"),
            onOptionSelected = { firePumpTest = it; formData["firePumpTest"] = it }
        )

        var extinguishersAnnual by remember { mutableStateOf(formData["extinguishersAnnual"] ?: "") }
        DropdownField(
            label = "Fire Extinguishers Annual Inspection & Tagging Complete?",
            selectedValue = extinguishersAnnual,
            options = listOf("Yes - All Tagged", "Partial - Deficiencies Noted", "No", "N/A"),
            onOptionSelected = { extinguishersAnnual = it; formData["extinguishersAnnual"] = it }
        )

        var emergencyLighting90min by remember { mutableStateOf(formData["emergencyLighting90min"] ?: "") }
        DropdownField(
            label = "Emergency Lighting 90-Minute Battery Discharge Test:",
            selectedValue = emergencyLighting90min,
            options = listOf("100% Passed (90 min)", "Deficiencies Noted", "N/A"),
            onOptionSelected = { emergencyLighting90min = it; formData["emergencyLighting90min"] = it }
        )

        var overallStatus by remember { mutableStateOf(formData["overallStatus"] ?: "") }
        DropdownField(
            label = "Overall Annual System Certification Status:",
            selectedValue = overallStatus,
            options = listOf("PASSED - System Fully Operational", "PASSED WITH DEFICIENCIES", "FAILED - Non-Compliant"),
            onOptionSelected = { overallStatus = it; formData["overallStatus"] = it }
        )

        var inspectorName by remember { mutableStateOf(formData["inspectorName"] ?: currentUserName) }
        FormField("Lead Inspector Name & Certification # / Team:", inspectorName) { inspectorName = it; formData["inspectorName"] = it }

        var annualComments by remember { mutableStateOf(formData["annualComments"] ?: "") }
        FormField("ANNUAL INSPECTION REMARKS & SUMMARY", annualComments, isMultiline = true) { annualComments = it; formData["annualComments"] = it }
    }
}

@Composable
fun FormField(label: String, value: String, isMultiline: Boolean = false, onValueChange: (String) -> Unit) {
    Column(modifier = Modifier.padding(vertical = 4.dp)) {
        Text(
            text = label, 
            style = MaterialTheme.typography.labelMedium, 
            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f), 
            fontWeight = FontWeight.Bold, 
            modifier = Modifier.padding(start = 2.dp, bottom = 8.dp)
        )
        OutlinedTextField(
            value = value,
            onValueChange = onValueChange,
            modifier = Modifier.fillMaxWidth().then(if (isMultiline) Modifier.height(120.dp) else Modifier),
            shape = RoundedCornerShape(12.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = MaterialTheme.colorScheme.primary,
                unfocusedBorderColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.3f),
                focusedContainerColor = MaterialTheme.colorScheme.surface,
                unfocusedContainerColor = MaterialTheme.colorScheme.surface,
                focusedTextColor = MaterialTheme.colorScheme.onSurface,
                unfocusedTextColor = MaterialTheme.colorScheme.onSurface
            ),
            textStyle = MaterialTheme.typography.bodyMedium.copy(
                color = MaterialTheme.colorScheme.onSurface,
                fontWeight = FontWeight.Medium
            ),
            singleLine = !isMultiline
        )
    }
}

@Composable
fun DropdownField(
    label: String,
    selectedValue: String,
    options: List<String>,
    onOptionSelected: (String) -> Unit
) {
    var expanded by remember { mutableStateOf(false) }

    Column(modifier = Modifier.padding(vertical = 4.dp)) {
        Text(
            text = label, 
            style = MaterialTheme.typography.labelMedium, 
            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f), 
            fontWeight = FontWeight.Bold, 
            modifier = Modifier.padding(start = 2.dp, bottom = 8.dp)
        )
        Box {
            Surface(
                onClick = { expanded = true },
                modifier = Modifier.fillMaxWidth().height(48.dp),
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surface,
                border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.3f))
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 16.dp).fillMaxSize(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (selectedValue.isEmpty()) "Select..." else selectedValue,
                        color = if (selectedValue.isEmpty()) MaterialTheme.colorScheme.onSurface.copy(alpha = 0.4f) else MaterialTheme.colorScheme.onSurface,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Medium
                    )
                    Icon(
                        Icons.Default.KeyboardArrowDown, 
                        contentDescription = null, 
                        modifier = Modifier.size(20.dp), 
                        tint = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                    )
                }
            }
            DropdownMenu(
                expanded = expanded,
                onDismissRequest = { expanded = false },
                modifier = Modifier.fillMaxWidth(0.9f).background(MaterialTheme.colorScheme.surface)
            ) {
                options.forEach { option ->
                    DropdownMenuItem(
                        text = { Text(option, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurface) },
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
