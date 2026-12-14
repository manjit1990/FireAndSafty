package com.yoga.firesafety.shared.presentation.dashboard

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.yoga.firesafety.shared.domain.model.Message
import com.yoga.firesafety.shared.domain.model.User
import kotlin.time.Instant
import kotlin.random.Random
import kotlin.time.Clock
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
    onSendMessage: (messageId: String, text: String, recipientId: String, mediaUrl: String?, mediaType: String?, mediaUrls: List<String>, mediaTypes: List<String>) -> Unit,
    onMarkAsRead: ((messageId: String) -> Unit)? = null
) {
    var replyText by remember { mutableStateOf("") }
    var draftMessageId by remember { mutableStateOf(newChatMessageId()) }
    var selectedRecipientId by remember { mutableStateOf(if (isAdmin) "ALL" else "ADMIN") }
    var dropdownExpanded by remember { mutableStateOf(false) }
    var showAttachmentMenu by remember { mutableStateOf(false) }
    
    // Multi-Media attachment states
    val attachedMediaList = remember { mutableStateListOf<MediaItem>() }
    var showSourceDialog by remember { mutableStateOf<MediaType?>(null) }
    var fullScreenMediaUrl by remember { mutableStateOf<Pair<String, String>?>(null) } // url to type

    val mediaPicker = rememberMediaPicker(MediaUploadTarget.Message(draftMessageId)) { newItems ->
        if (newItems.isNotEmpty()) {
            attachedMediaList.addAll(newItems)
        }
    }

    val listState = rememberLazyListState()
    val isKeyboardVisible = WindowInsets.ime.getBottom(LocalDensity.current) > 0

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

    // Filter messages: Broadcast messages (recipientId = "ALL") vs Private 1-on-1 Threads
    val filteredMessages = remember(messages, selectedRecipientId, isAdmin, userId) {
        if (isAdmin) {
            if (selectedRecipientId == "ALL") {
                // Admin viewing Broadcast Channel: Show all broadcast messages
                messages.filter { msg ->
                    msg.recipientId == "ALL" || msg.recipientId == "ADMIN"
                }
            } else {
                // Admin viewing specific technician thread (Dedicated 1-on-1 private channel)
                messages.filter { msg ->
                    val isSentToTech = (msg.senderId == "ADMIN" || msg.senderId == userId) && msg.recipientId == selectedRecipientId
                    val isReceivedFromTech = msg.senderId == selectedRecipientId && (msg.recipientId == "ADMIN" || msg.recipientId == userId)
                    isSentToTech || isReceivedFromTech
                }
            }
        } else {
            if (selectedRecipientId == "ADMIN" || selectedRecipientId == "ALL") {
                // Technician viewing main channel: Show broadcast messages + technician's own 1-on-1 messages with Admin
                messages.filter { msg ->
                    val isBroadcast = msg.recipientId == "ALL"
                    val isMyMessageToAdmin = msg.senderId == userId && (msg.recipientId == "ADMIN" || msg.recipientId == "ALL")
                    val isAdminSender = msg.senderId == "ADMIN" || msg.senderName.contains("Admin", ignoreCase = true) || msg.senderId != userId
                    val isAdminMessageToMe = isAdminSender && (msg.recipientId == userId || msg.recipientId == "ALL" || msg.recipientId == "ADMIN")
                    isBroadcast || isMyMessageToAdmin || isAdminMessageToMe
                }
            } else {
                // Technician viewing 1-on-1 thread with another technician
                messages.filter { msg ->
                    val isSentToTarget = msg.senderId == userId && msg.recipientId == selectedRecipientId
                    val isReceivedFromTarget = msg.senderId == selectedRecipientId && msg.recipientId == userId
                    isSentToTarget || isReceivedFromTarget
                }
            }
        }
    }

    // Auto scroll to bottom when new messages arrive
    LaunchedEffect(filteredMessages.size, isKeyboardVisible) {
        if (filteredMessages.isNotEmpty()) {
            listState.animateScrollToItem(filteredMessages.size - 1)
        }
    }

    // Automatically mark unread messages in the active thread as read when viewed
    LaunchedEffect(filteredMessages, userId, isAdmin) {
        filteredMessages.filter { msg ->
            val isFromOther = if (isAdmin) (msg.senderId != "ADMIN" && msg.senderId != userId) else (msg.senderId != userId)
            !msg.isRead && isFromOther
        }.forEach { msg ->
            onMarkAsRead?.invoke(msg.id)
        }
    }

    val headerTitle = when {
        isAdmin && selectedRecipientId == "ALL" -> "Admin Dispatch Console"
        isAdmin && selectedTargetUser != null -> "Chat with ${selectedTargetUser.firstName} ${selectedTargetUser.lastName}".trim()
        isAdmin -> "Admin Dispatch Console"
        else -> "Dispatch & Team Messaging"
    }

    val headerSubtitle = when {
        isAdmin && selectedRecipientId == "ALL" -> "📢 Live Broadcast Stream • ✓ Delivered • ✓✓ Read"
        isAdmin && selectedTargetUser != null -> "🔒 Private 1-on-1 Channel • ✓ Delivered • ✓✓ Read"
        isAdmin -> "Live Field Stream • ✓ Delivered • ✓✓ Read"
        fullName.isNotBlank() -> "Live Channel • $fullName • ✓ Delivered • ✓✓ Read"
        else -> "Live Channel • ✓ Delivered • ✓✓ Read"
    }

    // Media Source Chooser Dialog (Camera vs Gallery)
    if (showSourceDialog != null) {
        val mediaType = showSourceDialog!!
        AlertDialog(
            onDismissRequest = { showSourceDialog = null },
            shape = RoundedCornerShape(20.dp),
            containerColor = Color.White,
            title = {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(
                        imageVector = if (mediaType == MediaType.PHOTO) Icons.Default.AddPhotoAlternate else Icons.Default.Videocam,
                        contentDescription = null,
                        tint = Color(0xFF2563EB)
                    )
                    Text(
                        text = if (mediaType == MediaType.PHOTO) "Attach Photo" else "Attach Video",
                        fontWeight = FontWeight.Black,
                        fontSize = 18.sp,
                        color = Color(0xFF0F172A)
                    )
                }
            },
            text = {
                Text(
                    text = "Choose source for ${if (mediaType == MediaType.PHOTO) "photo" else "video"} attachment:",
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color(0xFF64748B)
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (mediaType == MediaType.PHOTO) mediaPicker.pickPhoto(true)
                        else mediaPicker.pickVideo(true)
                        showSourceDialog = null
                    },
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF2563EB))
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Icon(Icons.Default.PhotoCamera, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                        Text("Camera", fontWeight = FontWeight.Bold, color = Color.White)
                    }
                }
            },
            dismissButton = {
                OutlinedButton(
                    onClick = {
                        if (mediaType == MediaType.PHOTO) mediaPicker.pickPhoto(false)
                        else mediaPicker.pickVideo(false)
                        showSourceDialog = null
                    },
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Icon(Icons.Default.PhotoLibrary, contentDescription = null, tint = Color(0xFF2563EB), modifier = Modifier.size(16.dp))
                        Text("Gallery", fontWeight = FontWeight.Bold)
                    }
                }
            }
        )
    }

    // Professional Attachment Modal Sheet Dialog
    if (showAttachmentMenu) {
        Dialog(
            onDismissRequest = { showAttachmentMenu = false },
            properties = DialogProperties(usePlatformDefaultWidth = false)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.45f))
                    .clickable { showAttachmentMenu = false },
                contentAlignment = Alignment.BottomCenter
            ) {
                Surface(
                    shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
                    color = Color.White,
                    shadowElevation = 16.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(enabled = false) {}
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(20.dp)
                    ) {
                        // Drag Indicator Handle
                        Box(
                            modifier = Modifier
                                .align(Alignment.CenterHorizontally)
                                .padding(bottom = 16.dp)
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = Color(0xFFCBD5E1),
                                modifier = Modifier.size(width = 36.dp, height = 4.dp)
                            ) {}
                        }

                        // Header Row
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(bottom = 16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column {
                                Text(
                                    text = "Attach Media",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = Color(0xFF0F172A),
                                    fontSize = 18.sp
                                )
                                Text(
                                    text = "Choose a photo or video to send",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Color(0xFF64748B),
                                    fontSize = 12.sp
                                )
                            }

                            IconButton(
                                onClick = { showAttachmentMenu = false },
                                modifier = Modifier
                                    .size(32.dp)
                                    .background(Color(0xFFF1F5F9), CircleShape)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Close,
                                    contentDescription = "Close",
                                    tint = Color(0xFF64748B),
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }

                        // 2x2 Action Cards
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                AttachmentOptionCard(
                                    title = "Camera Photo",
                                    subtitle = "Take new photo",
                                    icon = Icons.Default.PhotoCamera,
                                    iconBgColor = Color(0xFFEFF6FF),
                                    iconTint = Color(0xFF2563EB),
                                    onClick = {
                                        showAttachmentMenu = false
                                        mediaPicker.pickPhoto(true)
                                    },
                                    modifier = Modifier.weight(1f)
                                )

                                AttachmentOptionCard(
                                    title = "Photo Gallery",
                                    subtitle = "From device",
                                    icon = Icons.Default.PhotoLibrary,
                                    iconBgColor = Color(0xFFECFDF5),
                                    iconTint = Color(0xFF10B981),
                                    onClick = {
                                        showAttachmentMenu = false
                                        mediaPicker.pickPhoto(false)
                                    },
                                    modifier = Modifier.weight(1f)
                                )
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                AttachmentOptionCard(
                                    title = "Record Video",
                                    subtitle = "Record video",
                                    icon = Icons.Default.Videocam,
                                    iconBgColor = Color(0xFFF3E8FF),
                                    iconTint = Color(0xFF8B5CF6),
                                    onClick = {
                                        showAttachmentMenu = false
                                        mediaPicker.pickVideo(true)
                                    },
                                    modifier = Modifier.weight(1f)
                                )

                                AttachmentOptionCard(
                                    title = "Video Gallery",
                                    subtitle = "From device",
                                    icon = Icons.Default.VideoLibrary,
                                    iconBgColor = Color(0xFFFFF7ED),
                                    iconTint = Color(0xFFF59E0B),
                                    onClick = {
                                        showAttachmentMenu = false
                                        mediaPicker.pickVideo(false)
                                    },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(10.dp))
                    }
                }
            }
        }
    }

    // Full Screen Media Viewer Modal
    fullScreenMediaUrl?.let { (url, type) ->
        val isPhoto = type == "PHOTO" || url.endsWith(".jpg") || url.endsWith(".png") || url.startsWith("content://") || url.startsWith("file://") || url.startsWith("data:image")

        Dialog(
            onDismissRequest = { fullScreenMediaUrl = null },
            properties = DialogProperties(usePlatformDefaultWidth = false)
        ) {
            Surface(
                modifier = Modifier.fillMaxSize(),
                color = Color.Black
            ) {
                Box(modifier = Modifier.fillMaxSize()) {
                    if (isPhoto) {
                        RemoteOrLocalImage(
                            url = url,
                            contentDescription = "Full Photo",
                            modifier = Modifier.fillMaxSize(),
                            contentScale = ContentScale.Fit
                        )
                    } else {
                        Column(
                            modifier = Modifier.align(Alignment.Center),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.PlayCircle,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(72.dp)
                            )
                            Spacer(modifier = Modifier.height(16.dp))
                            Text(
                                text = "Video Attachment",
                                color = Color.White,
                                fontWeight = FontWeight.Bold,
                                fontSize = 18.sp
                            )
                        }
                    }

                    IconButton(
                        onClick = { fullScreenMediaUrl = null },
                        modifier = Modifier.padding(24.dp).align(Alignment.TopEnd).background(Color.White.copy(alpha = 0.3f), CircleShape)
                    ) {
                        Icon(Icons.Default.Close, contentDescription = "Close", tint = Color.White)
                    }
                }
            }
        }
    }

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background
    ) {
            Scaffold(
                modifier = Modifier.imePadding(),
                topBar = {
                    TopAppBar(
                        title = {
                            Column {
                                Text(
                                    text = headerTitle,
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
                                        text = headerSubtitle,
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
                        color = Color.White,
                        shadowElevation = 8.dp,
                        border = BorderStroke(1.dp, Color.Black.copy(alpha = 0.06f)),
                        modifier = Modifier.navigationBarsPadding()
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
                                    color = Color(0xFF64748B)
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
                            if (!isKeyboardVisible) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .horizontalScroll(rememberScrollState())
                                        .padding(bottom = 10.dp),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    if (isAdmin) {
                                        QuickChip("📢 Field Broadcast") { onSendMessage(newChatMessageId(), "Attention Technicians: Please report your status 📢", "ALL", null, null, emptyList(), emptyList()) }
                                        QuickChip("📍 Check In") { onSendMessage(newChatMessageId(), "Please check in with your current site location 📍", selectedRecipientId, null, null, emptyList(), emptyList()) }
                                        QuickChip("✅ Task Verified") { onSendMessage(newChatMessageId(), "Work order verified & approved by dispatch ✅", selectedRecipientId, null, null, emptyList(), emptyList()) }
                                    } else {
                                        QuickChip("📍 On Site") { onSendMessage(newChatMessageId(), "Arrived on-site and starting task 📍", selectedRecipientId, null, null, emptyList(), emptyList()) }
                                        QuickChip("✅ Job Complete") { onSendMessage(newChatMessageId(), "Job completed successfully ✅", selectedRecipientId, null, null, emptyList(), emptyList()) }
                                        QuickChip("⚠️ Need Help") { onSendMessage(newChatMessageId(), "Need urgent assistance ⚠️", selectedRecipientId, null, null, emptyList(), emptyList()) }
                                        QuickChip("📞 Call Me") { onSendMessage(newChatMessageId(), "Please request a call-back 📞", selectedRecipientId, null, null, emptyList(), emptyList()) }
                                    }
                                }
                            }

                            // Multi-Media Attachment Preview Box
                            if (attachedMediaList.isNotEmpty()) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .horizontalScroll(rememberScrollState())
                                        .padding(bottom = 8.dp),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    attachedMediaList.forEachIndexed { idx, media ->
                                        Surface(
                                            shape = RoundedCornerShape(12.dp),
                                            color = Color(0xFFEFF6FF),
                                            border = BorderStroke(1.dp, Color(0xFF2563EB).copy(alpha = 0.3f))
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                                            ) {
                                                Icon(
                                                    imageVector = if (media.type == MediaType.PHOTO) Icons.Default.CameraAlt else Icons.Default.Videocam,
                                                    contentDescription = null,
                                                    tint = Color(0xFF2563EB),
                                                    modifier = Modifier.size(16.dp)
                                                )
                                                Text(
                                                    text = if (media.type == MediaType.PHOTO) "Photo #${idx + 1}" else "Video #${idx + 1}",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    fontWeight = FontWeight.Bold,
                                                    color = Color(0xFF1E40AF)
                                                )
                                                IconButton(
                                                    onClick = { attachedMediaList.removeAt(idx) },
                                                    modifier = Modifier.size(18.dp)
                                                ) {
                                                    Icon(Icons.Default.Close, contentDescription = "Remove", tint = Color(0xFFEF4444), modifier = Modifier.size(14.dp))
                                                }
                                            }
                                        }
                                    }
                                }
                            }

                            // Input Field Row with Unified + Attachment Button
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                // Unified + Attachment Button
                                Surface(
                                    onClick = { showAttachmentMenu = true },
                                    shape = CircleShape,
                                    color = Color(0xFFEFF6FF),
                                    border = BorderStroke(1.dp, Color(0xFF2563EB).copy(alpha = 0.25f)),
                                    modifier = Modifier.size(42.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = Icons.Default.Add,
                                            contentDescription = "Attach Media",
                                            tint = Color(0xFF2563EB),
                                            modifier = Modifier.size(24.dp)
                                        )
                                    }
                                }

                                OutlinedTextField(
                                    value = replyText,
                                    onValueChange = { replyText = it },
                                    placeholder = { Text("Type a message...", color = Color(0xFF94A3B8), fontSize = 14.sp) },
                                    modifier = Modifier.weight(1f),
                                    shape = RoundedCornerShape(24.dp),
                                    maxLines = 4,
                                    colors = OutlinedTextFieldDefaults.colors(
                                        focusedBorderColor = Color(0xFF2563EB),
                                        unfocusedBorderColor = Color(0xFFCBD5E1),
                                        focusedContainerColor = Color(0xFFF8FAFC),
                                        unfocusedContainerColor = Color(0xFFF8FAFC)
                                    )
                                )

                                FloatingActionButton(
                                    onClick = {
                                        if (replyText.isNotBlank() || attachedMediaList.isNotEmpty()) {
                                            val mediaUrls = attachedMediaList.map { it.uri }
                                            val mediaTypes = attachedMediaList.map { it.type.name }
                                            val singleUrl = attachedMediaList.firstOrNull()?.uri
                                            val singleType = attachedMediaList.firstOrNull()?.type?.name

                                            onSendMessage(
                                                draftMessageId,
                                                replyText.trim(),
                                                selectedRecipientId,
                                                singleUrl,
                                                singleType,
                                                mediaUrls,
                                                mediaTypes
                                            )
                                            replyText = ""
                                            attachedMediaList.clear()
                                            draftMessageId = newChatMessageId()
                                        }
                                    },
                                    containerColor = if (replyText.isNotBlank() || attachedMediaList.isNotEmpty()) Color(0xFF2563EB) else Color(0xFF94A3B8),
                                    contentColor = Color.White,
                                    shape = CircleShape,
                                    elevation = FloatingActionButtonDefaults.elevation(defaultElevation = 2.dp),
                                    modifier = Modifier.size(44.dp)
                                ) {
                                    Icon(Icons.AutoMirrored.Filled.Send, contentDescription = "Send", modifier = Modifier.size(18.dp))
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
                        .background(Color(0xFFF8FAFC))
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
                                color = Color(0xFFEFF6FF),
                                shape = CircleShape,
                                modifier = Modifier.size(80.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        Icons.Default.SupportAgent,
                                        contentDescription = null,
                                        modifier = Modifier.size(40.dp),
                                        tint = Color(0xFF2563EB)
                                    )
                                }
                            }

                            val emptyTitle = when {
                                isAdmin && selectedTargetUser != null -> "No Messages with ${selectedTargetUser.firstName}"
                                isAdmin -> "No Messages Recorded"
                                else -> "No Messages Yet"
                            }

                            val emptySubtitle = when {
                                isAdmin && selectedTargetUser != null -> "Send a private direct message to ${selectedTargetUser.firstName} ${selectedTargetUser.lastName}. Other technicians cannot see this 1-on-1 thread."
                                isAdmin -> "Send a broadcast to all active field technicians or select a specific person above."
                                else -> "Send a direct update or question to Admin Dispatch or a Team Member at any time."
                            }

                            Spacer(modifier = Modifier.height(20.dp))
                            Text(
                                text = emptyTitle,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.ExtraBold,
                                color = Color(0xFF0F172A)
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = emptySubtitle,
                                style = MaterialTheme.typography.bodyMedium,
                                color = Color(0xFF64748B),
                                modifier = Modifier.fillMaxWidth(0.85f),
                                textAlign = androidx.compose.ui.text.style.TextAlign.Center
                            )
                            Spacer(modifier = Modifier.height(24.dp))
                            Button(
                                onClick = {
                                    if (isAdmin && selectedTargetUser != null) {
                                        onSendMessage(newChatMessageId(), "Hello ${selectedTargetUser.firstName}, please check in regarding your active task. 👋", selectedTargetUser.id, null, null, emptyList(), emptyList())
                                    } else if (isAdmin) {
                                        onSendMessage(newChatMessageId(), "📢 Field Announcement: Please update your active job status.", "ALL", null, null, emptyList(), emptyList())
                                    } else {
                                        onSendMessage(
                                            newChatMessageId(),
                                            "Hello Dispatch, checking in from the field! 👋",
                                            "ADMIN",
                                            null,
                                            null,
                                            emptyList(),
                                            emptyList()
                                        )
                                    }
                                },
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF2563EB))
                            ) {
                                Text(
                                    text = if (isAdmin && selectedTargetUser != null) "Send Message to ${selectedTargetUser.firstName} 👋" else if (isAdmin) "Send Field Broadcast 📢" else "Check-In with Dispatch 👋",
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White
                                )
                            }
                        }
                    } else {
                        // Messages Stream
                        LazyColumn(
                            state = listState,
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(horizontal = 16.dp, vertical = 12.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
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
                                        color = if (isMe) Color(0xFF2563EB) else Color.White,
                                        shadowElevation = if (isMe) 1.dp else 2.dp,
                                        border = if (!isMe) BorderStroke(1.dp, Color(0xFFE2E8F0)) else null,
                                        modifier = Modifier.widthIn(max = 290.dp)
                                    ) {
                                        Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)) {
                                            // Show Sender Header for incoming messages only
                                            if (!isMe) {
                                                Row(
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    modifier = Modifier.padding(bottom = 3.dp)
                                                ) {
                                                    Icon(
                                                        imageVector = if (isAdminMsg) Icons.Default.Shield else Icons.Default.Person,
                                                        contentDescription = null,
                                                        modifier = Modifier.size(12.dp),
                                                        tint = if (isMe) Color.White.copy(alpha = 0.85f) else Color(0xFF2563EB)
                                                    )
                                                    Spacer(modifier = Modifier.width(4.dp))
                                                    Text(
                                                        text = if (isMe) "You" else msg.senderName,
                                                        style = MaterialTheme.typography.labelSmall,
                                                        fontWeight = FontWeight.Bold,
                                                        fontSize = 11.sp,
                                                        color = if (isMe) Color.White.copy(alpha = 0.9f) else Color(0xFF2563EB)
                                                    )
                                                    if (!isMe && !msg.isRead) {
                                                        Spacer(modifier = Modifier.width(6.dp))
                                                        Surface(
                                                            shape = CircleShape,
                                                            color = Color(0xFF10B981),
                                                            modifier = Modifier.size(6.dp)
                                                        ) {}
                                                    }
                                                }
                                            }

                                            // Render Multi-Media Attachments
                                            val mediaItems = msg.allMediaItems
                                            if (mediaItems.isNotEmpty()) {
                                                if (mediaItems.size == 1) {
                                                    val (url, type) = mediaItems[0]
                                                    ChatMediaBubble(
                                                        mediaUrl = url,
                                                        mediaType = type,
                                                        isMe = isMe,
                                                        onClick = { fullScreenMediaUrl = url to type }
                                                    )
                                                } else {
                                                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                                        Text(
                                                            text = "📎 ${mediaItems.size} Media Attachments",
                                                            style = MaterialTheme.typography.labelSmall,
                                                            fontWeight = FontWeight.Bold,
                                                            color = if (isMe) Color.White.copy(alpha = 0.9f) else Color(0xFF2563EB)
                                                        )

                                                        Row(
                                                            modifier = Modifier
                                                                .fillMaxWidth()
                                                                .horizontalScroll(rememberScrollState()),
                                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                                        ) {
                                                            mediaItems.forEach { (url, type) ->
                                                                Box(modifier = Modifier.width(220.dp)) {
                                                                    ChatMediaBubble(
                                                                        mediaUrl = url,
                                                                        mediaType = type,
                                                                        isMe = isMe,
                                                                        onClick = { fullScreenMediaUrl = url to type }
                                                                    )
                                                                }
                                                            }
                                                        }
                                                    }
                                                }
                                            }

                                            // Text & Timestamp / Ticks in natural inline flow
                                            if (msg.messageText.isNotBlank()) {
                                                if (mediaItems.isNotEmpty()) {
                                                    Spacer(modifier = Modifier.height(4.dp))
                                                }
                                                Row(
                                                    verticalAlignment = Alignment.Bottom,
                                                    horizontalArrangement = Arrangement.SpaceBetween,
                                                    modifier = Modifier.wrapContentWidth()
                                                ) {
                                                    Text(
                                                        text = msg.messageText,
                                                        style = MaterialTheme.typography.bodyMedium,
                                                        color = if (isMe) Color.White else Color(0xFF0F172A),
                                                        fontSize = 14.5.sp,
                                                        lineHeight = 19.sp,
                                                        modifier = Modifier.weight(1f, fill = false)
                                                    )
                                                    Spacer(modifier = Modifier.width(8.dp))
                                                    Row(
                                                        verticalAlignment = Alignment.CenterVertically,
                                                        horizontalArrangement = Arrangement.spacedBy(3.dp),
                                                        modifier = Modifier.padding(bottom = 1.dp)
                                                    ) {
                                                        Text(
                                                            text = formatMessageTime(msg.timestamp),
                                                            style = MaterialTheme.typography.labelSmall,
                                                            fontSize = 10.sp,
                                                            color = if (isMe) Color.White.copy(alpha = 0.75f) else Color(0xFF64748B)
                                                        )
                                                        if (isMe) {
                                                            MessageStatusTicks(isRead = msg.isRead)
                                                        }
                                                    }
                                                }
                                            } else if (mediaItems.isNotEmpty()) {
                                                Row(
                                                    horizontalArrangement = Arrangement.End,
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .padding(top = 4.dp)
                                                ) {
                                                    Text(
                                                        text = formatMessageTime(msg.timestamp),
                                                        style = MaterialTheme.typography.labelSmall,
                                                        fontSize = 10.sp,
                                                        color = if (isMe) Color.White.copy(alpha = 0.75f) else Color(0xFF64748B)
                                                    )
                                                    if (isMe) {
                                                        Spacer(modifier = Modifier.width(3.dp))
                                                        MessageStatusTicks(isRead = msg.isRead)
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
        }
    }


@Composable
private fun QuickChip(text: String, onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(100.dp),
        color = Color(0xFFEFF6FF),
        border = BorderStroke(1.dp, Color(0xFF2563EB).copy(alpha = 0.25f))
    ) {
        Text(
            text = text,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            color = Color(0xFF1D4ED8),
            maxLines = 1,
            softWrap = false
        )
    }
}

private fun newChatMessageId(): String =
    "MSG-${Clock.System.now().toEpochMilliseconds()}-${Random.nextInt(100_000, 999_999)}"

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

@Composable
private fun ChatMediaBubble(
    mediaUrl: String,
    mediaType: String,
    isMe: Boolean,
    onClick: () -> Unit
) {
    val isPhoto = mediaType == "PHOTO" || mediaUrl.endsWith(".jpg") || mediaUrl.endsWith(".png") || mediaUrl.endsWith(".jpeg") || mediaUrl.startsWith("content://") || mediaUrl.startsWith("file://") || mediaUrl.startsWith("data:image")
    
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(16.dp),
        color = Color.Transparent,
        border = BorderStroke(1.dp, if (isMe) Color.White.copy(alpha = 0.4f) else Color(0xFFCBD5E1)),
        modifier = Modifier
            .fillMaxWidth()
            .height(200.dp)
            .clip(RoundedCornerShape(16.dp))
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            if (isPhoto) {
                // Actual Photo Image Preview
                RemoteOrLocalImage(
                    url = mediaUrl,
                    contentDescription = "Photo Attachment",
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop
                )
            } else {
                // Video Preview Container
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color(0xFF0F172A)),
                    contentAlignment = Alignment.Center
                ) {
                    Surface(
                        shape = CircleShape,
                        color = Color.White.copy(alpha = 0.25f),
                        modifier = Modifier.size(54.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Default.PlayArrow,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(32.dp)
                            )
                        }
                    }
                }
            }

            // Top Badge
            Surface(
                color = Color.Black.copy(alpha = 0.5f),
                shape = RoundedCornerShape(100.dp),
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(10.dp)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = if (isPhoto) Icons.Default.CameraAlt else Icons.Default.Videocam,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(12.dp)
                    )
                    Text(
                        text = if (isPhoto) "PHOTO" else "VIDEO",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White,
                        fontWeight = FontWeight.Black,
                        fontSize = 10.sp
                    )
                }
            }

            // Top Right Expand Icon
            Surface(
                color = Color.Black.copy(alpha = 0.5f),
                shape = CircleShape,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(10.dp)
                    .size(28.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Default.OpenInFull,
                        contentDescription = "Expand",
                        tint = Color.White,
                        modifier = Modifier.size(14.dp)
                    )
                }
            }

            // Bottom Caption Banner
            Surface(
                color = Color.Black.copy(alpha = 0.55f),
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.BottomCenter)
            ) {
                Text(
                    text = if (isPhoto) "📷 Tap to view full photo" else "▶ Tap to play video",
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                    fontSize = 11.sp,
                    textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                    modifier = Modifier.padding(vertical = 6.dp)
                )
            }
        }
    }
}

@Composable
private fun MessageStatusTicks(
    isRead: Boolean,
    modifier: Modifier = Modifier
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(2.dp),
        modifier = modifier
    ) {
        if (isRead) {
            // Double Tick for Read / Seen (Bright Cyan/Sky-Blue)
            Icon(
                imageVector = Icons.Default.DoneAll,
                contentDescription = "Read",
                modifier = Modifier.size(15.dp),
                tint = Color(0xFF38BDF8)
            )
        } else {
            // Single Tick for Delivered (Translucent White)
            Icon(
                imageVector = Icons.Default.Check,
                contentDescription = "Delivered",
                modifier = Modifier.size(14.dp),
                tint = Color.White.copy(alpha = 0.75f)
            )
        }
    }
}

@Composable
private fun AttachmentOptionCard(
    title: String,
    subtitle: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    iconBgColor: Color,
    iconTint: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(16.dp),
        color = Color(0xFFF8FAFC),
        border = BorderStroke(1.dp, Color(0xFFE2E8F0)),
        modifier = modifier
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Surface(
                shape = CircleShape,
                color = iconBgColor,
                modifier = Modifier.size(40.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = iconTint,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFF0F172A),
                    fontSize = 13.sp
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = Color(0xFF64748B),
                    fontSize = 10.5.sp
                )
            }
        }
    }
}
