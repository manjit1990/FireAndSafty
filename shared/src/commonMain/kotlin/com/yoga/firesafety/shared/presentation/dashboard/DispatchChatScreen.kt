package com.yoga.firesafety.shared.presentation.dashboard

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.SupportAgent
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.yoga.firesafety.shared.domain.model.Message
import com.yoga.firesafety.shared.domain.model.User
import kotlin.time.Instant
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DispatchChatScreen(
    messages: List<Message>,
    userId: String,
    fullName: String,
    allUsers: List<User> = emptyList(),
    isAdmin: Boolean = false,
    onDismiss: () -> Unit,
    onSendMessage: (text: String, recipientId: String) -> Unit
) {
    var replyText by remember { mutableStateOf("") }
    var selectedRecipientId by remember { mutableStateOf(if (isAdmin) "ALL" else "ADMIN") }
    var dropdownExpanded by remember { mutableStateOf(false) }
    val listState = rememberLazyListState()

    val availableRecipients = remember(allUsers, userId, isAdmin) {
        if (isAdmin) {
            allUsers
        } else {
            allUsers.filter { it.id != userId }
        }
    }

    val selectedTargetUser = availableRecipients.find { it.id == selectedRecipientId }
    val recipientLabel = when {
        selectedRecipientId == "ALL" -> "📢 All Technicians (Broadcast)"
        selectedRecipientId == "ADMIN" -> "🛡️ Admin & Dispatch"
        selectedTargetUser != null -> "👷‍♂️ ${selectedTargetUser.firstName} ${selectedTargetUser.lastName}".trim()
        else -> "Select Recipient"
    }

    // Filter messages if Admin or user selects a specific target thread
    val filteredMessages = remember(messages, selectedRecipientId, isAdmin, userId) {
        if (selectedRecipientId == "ALL" || selectedRecipientId == "ADMIN") {
            messages
        } else {
            messages.filter {
                it.senderId == selectedRecipientId ||
                it.recipientId == selectedRecipientId ||
                it.recipientId == "ALL"
            }
        }
    }

    // Auto scroll to bottom when new messages arrive
    LaunchedEffect(filteredMessages.size) {
        if (filteredMessages.isNotEmpty()) {
            listState.animateScrollToItem(filteredMessages.size - 1)
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false
        )
    ) {
        Surface(
            modifier = Modifier.fillMaxSize(),
            color = MaterialTheme.colorScheme.background
        ) {
            Scaffold(
                topBar = {
                    TopAppBar(
                        title = {
                            Column {
                                Text(
                                    text = if (isAdmin) "Admin Dispatch Console" else "Dispatch & Team Messaging",
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 18.sp
                                )
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Surface(
                                        modifier = Modifier.size(8.dp),
                                        shape = CircleShape,
                                        color = Color(0xFF10B981)
                                    ) {}
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = if (isAdmin) "Live Field Stream & Technician Messages" else if (fullName.isNotBlank()) "Live Channel • $fullName" else "Live Channel",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        },
                        navigationIcon = {
                            IconButton(onClick = onDismiss) {
                                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                            }
                        },
                        colors = TopAppBarDefaults.topAppBarColors(
                            containerColor = MaterialTheme.colorScheme.surface,
                            titleContentColor = MaterialTheme.colorScheme.onSurface
                        )
                    )
                },
                bottomBar = {
                    Surface(
                        color = MaterialTheme.colorScheme.surface,
                        tonalElevation = 6.dp,
                        border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.12f))
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 12.dp)
                        ) {
                            // Recipient Selector Row
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(bottom = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = "Recipient Target:",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )

                                Box {
                                    OutlinedButton(
                                        onClick = { dropdownExpanded = true },
                                        shape = RoundedCornerShape(20.dp),
                                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                                        modifier = Modifier.height(36.dp)
                                    ) {
                                        Text(recipientLabel, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.ExtraBold)
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Icon(Icons.Default.ArrowDropDown, contentDescription = null, modifier = Modifier.size(18.dp))
                                    }

                                    DropdownMenu(
                                        expanded = dropdownExpanded,
                                        onDismissRequest = { dropdownExpanded = false }
                                    ) {
                                        if (isAdmin) {
                                            DropdownMenuItem(
                                                text = { Text("📢 All Technicians (Broadcast)", fontWeight = FontWeight.Bold) },
                                                onClick = {
                                                    selectedRecipientId = "ALL"
                                                    dropdownExpanded = false
                                                }
                                            )
                                            HorizontalDivider()
                                        } else {
                                            DropdownMenuItem(
                                                text = { Text("🛡️ Admin & Dispatch", fontWeight = FontWeight.Bold) },
                                                onClick = {
                                                    selectedRecipientId = "ADMIN"
                                                    dropdownExpanded = false
                                                }
                                            )
                                            HorizontalDivider()
                                        }

                                        availableRecipients.forEach { member ->
                                            DropdownMenuItem(
                                                text = { Text("👷‍♂️ ${member.firstName} ${member.lastName}".trim()) },
                                                onClick = {
                                                    selectedRecipientId = member.id
                                                    dropdownExpanded = false
                                                }
                                            )
                                        }
                                    }
                                }
                            }

                            // Quick Preset Action Chips
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(bottom = 10.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                if (isAdmin) {
                                    QuickChip("📢 Field Broadcast") { onSendMessage("Attention Technicians: Please report your status 📢", "ALL") }
                                    QuickChip("📍 Check In") { onSendMessage("Please check in with your current site location 📍", selectedRecipientId) }
                                    QuickChip("✅ Task Verified") { onSendMessage("Work order verified & approved by dispatch ✅", selectedRecipientId) }
                                } else {
                                    QuickChip("📍 On Site") { onSendMessage("Arrived on-site and starting task 📍", selectedRecipientId) }
                                    QuickChip("✅ Job Complete") { onSendMessage("Job completed successfully ✅", selectedRecipientId) }
                                    QuickChip("⚠️ Need Help") { onSendMessage("Need urgent assistance ⚠️", selectedRecipientId) }
                                    QuickChip("📞 Call Me") { onSendMessage("Please request a call-back 📞", selectedRecipientId) }
                                }
                            }

                            // Input Field Row
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                OutlinedTextField(
                                    value = replyText,
                                    onValueChange = { replyText = it },
                                    placeholder = { Text(if (isAdmin) "Type dispatch message or reply 😊..." else "Type message (emojis supported 😊)...") },
                                    modifier = Modifier.weight(1f),
                                    shape = RoundedCornerShape(24.dp),
                                    maxLines = 3,
                                    colors = OutlinedTextFieldDefaults.colors(
                                        focusedBorderColor = MaterialTheme.colorScheme.primary,
                                        unfocusedBorderColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.3f)
                                    )
                                )

                                FloatingActionButton(
                                    onClick = {
                                        if (replyText.isNotBlank()) {
                                            onSendMessage(replyText.trim(), selectedRecipientId)
                                            replyText = ""
                                        }
                                    },
                                    containerColor = MaterialTheme.colorScheme.primary,
                                    contentColor = MaterialTheme.colorScheme.onPrimary,
                                    shape = CircleShape,
                                    modifier = Modifier.size(50.dp)
                                ) {
                                    Icon(Icons.AutoMirrored.Filled.Send, contentDescription = "Send", modifier = Modifier.size(20.dp))
                                }
                            }
                        }
                    }
                }
            ) { padding ->
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(padding)
                        .background(MaterialTheme.colorScheme.background)
                ) {
                    if (filteredMessages.isEmpty()) {
                        // Empty State View
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(32.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            Surface(
                                color = MaterialTheme.colorScheme.primary.copy(alpha = 0.1f),
                                shape = CircleShape,
                                modifier = Modifier.size(80.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        Icons.Default.SupportAgent,
                                        contentDescription = null,
                                        modifier = Modifier.size(40.dp),
                                        tint = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(20.dp))
                            Text(
                                text = if (isAdmin) "No Messages Recorded" else "No Messages Yet",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.ExtraBold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = if (isAdmin) "Send a broadcast to all active field technicians or select a specific person above." else "Send a direct update or question to Admin Dispatch or a Team Member at any time.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.fillMaxWidth(0.85f),
                                textAlign = androidx.compose.ui.text.style.TextAlign.Center
                            )
                            Spacer(modifier = Modifier.height(24.dp))
                            Button(
                                onClick = {
                                    if (isAdmin) {
                                        onSendMessage("📢 Field Announcement: Please update your active job status.", "ALL")
                                    } else {
                                        onSendMessage("Hello Dispatch, checking in from the field! 👋", "ADMIN")
                                    }
                                },
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Text(if (isAdmin) "Send Field Broadcast 📢" else "Check-In with Dispatch 👋", fontWeight = FontWeight.Bold)
                            }
                        }
                    } else {
                        // Messages Stream
                        LazyColumn(
                            state = listState,
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(horizontal = 16.dp, vertical = 12.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                            contentPadding = PaddingValues(bottom = 12.dp)
                        ) {
                            items(filteredMessages) { msg ->
                                val isMe = if (isAdmin) (msg.senderId == "ADMIN" || msg.senderId == userId) else (msg.senderId == userId)
                                val isAdminMsg = msg.senderId == "ADMIN" || msg.senderName.contains("Admin", ignoreCase = true)

                                Box(
                                    modifier = Modifier.fillMaxWidth(),
                                    contentAlignment = if (isMe) Alignment.CenterEnd else Alignment.CenterStart
                                ) {
                                    Surface(
                                        shape = RoundedCornerShape(
                                            topStart = 16.dp,
                                            topEnd = 16.dp,
                                            bottomStart = if (isMe) 16.dp else 4.dp,
                                            bottomEnd = if (isMe) 4.dp else 16.dp
                                        ),
                                        color = if (isMe) {
                                            MaterialTheme.colorScheme.primary
                                        } else if (isAdminMsg) {
                                            MaterialTheme.colorScheme.surfaceVariant
                                        } else {
                                            MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.4f)
                                        },
                                        tonalElevation = if (isMe) 0.dp else 2.dp,
                                        border = if (!isMe) androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.15f)) else null,
                                        modifier = Modifier.widthIn(max = 290.dp)
                                    ) {
                                        Column(modifier = Modifier.padding(14.dp)) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                modifier = Modifier.fillMaxWidth()
                                            ) {
                                                Row(verticalAlignment = Alignment.CenterVertically) {
                                                    Icon(
                                                        if (isAdminMsg) Icons.Default.Shield else Icons.Default.Person,
                                                        contentDescription = null,
                                                        modifier = Modifier.size(14.dp),
                                                        tint = if (isMe) MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.8f) else MaterialTheme.colorScheme.primary
                                                    )
                                                    Spacer(modifier = Modifier.width(4.dp))
                                                    Text(
                                                        text = if (isMe) "You (${msg.senderName})" else msg.senderName,
                                                        style = MaterialTheme.typography.labelSmall,
                                                        fontWeight = FontWeight.Black,
                                                        color = if (isMe) MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.9f) else MaterialTheme.colorScheme.primary
                                                    )
                                                }
                                                Spacer(modifier = Modifier.width(8.dp))
                                                Text(
                                                    text = formatMessageTime(msg.timestamp),
                                                    style = MaterialTheme.typography.labelSmall,
                                                    fontSize = 10.sp,
                                                    color = if (isMe) MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.7f) else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)
                                                )
                                            }
                                            Spacer(modifier = Modifier.height(6.dp))
                                            Text(
                                                text = msg.messageText,
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = if (isMe) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun QuickChip(text: String, onClick: () -> Unit) {
    Surface(
        modifier = Modifier.clickable { onClick() },
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.4f),
        border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.3f))
    ) {
        Text(
            text = text,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary
        )
    }
}

private fun formatMessageTime(epochMs: Long): String {
    if (epochMs <= 0) return ""
    return try {
        val instant = Instant.fromEpochMilliseconds(epochMs)
        val local = instant.toLocalDateTime(TimeZone.currentSystemDefault())
        val hour = if (local.hour == 0) 12 else if (local.hour > 12) local.hour - 12 else local.hour
        val amPm = if (local.hour >= 12) "PM" else "AM"
        val min = local.minute.toString().padStart(2, '0')
        "$hour:$min $amPm"
    } catch (_: Exception) {
        ""
    }
}
