package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Badge
import androidx.compose.material.icons.filled.ChatBubbleOutline
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.data.ADMIN_EMAIL
import com.example.data.ChatMessage
import com.example.data.MessageModes
import com.example.data.UserProfile
import com.example.ui.components.CosmicGlassCard
import com.example.ui.components.formatTimestamp
import com.example.ui.theme.CosmicCyan
import com.example.ui.theme.CosmicError
import com.example.ui.theme.NebulaViolet
import com.example.ui.theme.SpaceGlassBorder
import com.example.ui.theme.SpaceSurface
import com.example.ui.theme.SpaceVoid
import com.example.ui.theme.StarMist
import com.example.ui.theme.StarMuted
import com.example.ui.theme.StarWhite
import com.example.ui.theme.StarlightGold

@Composable
fun AdminPanelScreen(
    usersState: AdminUsersState,
    inspectedMessages: List<ChatMessage>,
    inspectedLoading: Boolean,
    onInspectUser: (UserProfile) -> Unit,
    onClearInspection: () -> Unit,
    onDeleteMessage: (userId: String, messageId: String) -> Unit,
    onDeleteUser: (userId: String) -> Unit,
    modifier: Modifier = Modifier
) {
    var selectedUser by remember { mutableStateOf<UserProfile?>(null) }
    var userToDelete by remember { mutableStateOf<UserProfile?>(null) }
    var searchQuery by remember { mutableStateOf("") }

    if (selectedUser != null) {
        val currentTarget = selectedUser!!
        BackHandler {
            selectedUser = null
            onClearInspection()
        }
        AdminUserDetailView(
            user = currentTarget,
            messages = inspectedMessages,
            isLoading = inspectedLoading,
            onBack = {
                selectedUser = null
                onClearInspection()
            },
            onDeleteMessage = { msgId -> onDeleteMessage(currentTarget.userId, msgId) },
            onRequestDeleteUser = { userToDelete = currentTarget },
            modifier = modifier
        )
    } else {
        Column(
            modifier = modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp, vertical = 10.dp)
        ) {
            CosmicGlassCard(
                modifier = Modifier.fillMaxWidth(),
                borderColor = StarlightGold.copy(alpha = 0.45f)
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        Icons.Default.AdminPanelSettings,
                        contentDescription = null,
                        tint = StarlightGold,
                        modifier = Modifier.size(30.dp)
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Text(
                            text = "پنل مدیریت اختصاصی Arsham AI",
                            style = MaterialTheme.typography.titleMedium,
                            color = StarlightGold
                        )
                        Text(
                            text = "مدیر تأییدشده: $ADMIN_EMAIL",
                            style = MaterialTheme.typography.labelSmall,
                            color = StarMist
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            when (usersState) {
                is AdminUsersState.Loading -> {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(color = CosmicCyan)
                    }
                }
                is AdminUsersState.Error -> {
                    CosmicGlassCard(
                        backgroundColor = CosmicError.copy(alpha = 0.14f),
                        borderColor = CosmicError.copy(alpha = 0.5f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = usersState.message,
                            color = CosmicError,
                            modifier = Modifier.padding(16.dp)
                        )
                    }
                }
                is AdminUsersState.Success -> {
                    val allUsers = usersState.users
                    val totalMsgs = allUsers.sumOf { it.totalMessages }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        StatTile(
                            title = "کاربران ثبت‌شده",
                            value = allUsers.size.toString(),
                            icon = Icons.Default.Group,
                            tint = CosmicCyan,
                            modifier = Modifier.weight(1f)
                        )
                        StatTile(
                            title = "مجموع پیام‌ها",
                            value = totalMsgs.toString(),
                            icon = Icons.Default.ChatBubbleOutline,
                            tint = NebulaViolet,
                            modifier = Modifier.weight(1f)
                        )
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        placeholder = { Text("جستجو بر اساس نام، کد ملی، شماره یا ایمیل...", color = StarMuted) },
                        leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, tint = CosmicCyan) },
                        singleLine = true,
                        shape = RoundedCornerShape(16.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = CosmicCyan,
                            unfocusedBorderColor = SpaceGlassBorder,
                            focusedTextColor = StarWhite,
                            unfocusedTextColor = StarWhite,
                            focusedContainerColor = SpaceSurface.copy(alpha = 0.55f),
                            unfocusedContainerColor = SpaceSurface.copy(alpha = 0.35f)
                        ),
                        modifier = Modifier.fillMaxWidth().testTag("admin_search_input")
                    )

                    Spacer(modifier = Modifier.height(10.dp))

                    val filtered = remember(allUsers, searchQuery) {
                        val q = searchQuery.trim().lowercase()
                        if (q.isEmpty()) allUsers
                        else allUsers.filter { u ->
                            u.firstName.lowercase().contains(q) ||
                                u.lastName.lowercase().contains(q) ||
                                u.nationalId.contains(q) ||
                                u.phoneNumber.contains(q) ||
                                u.email.lowercase().contains(q)
                        }
                    }

                    if (filtered.isEmpty()) {
                        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            Text(
                                text = if (allUsers.isEmpty()) "هنوز کاربری ثبت‌نام نکرده است." else "نتیجه‌ای یافت نشد.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = StarMist,
                                textAlign = TextAlign.Center
                            )
                        }
                    } else {
                        LazyColumn(
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                            contentPadding = PaddingValues(bottom = 20.dp)
                        ) {
                            items(filtered, key = { it.userId.ifEmpty { it.id } }) { user ->
                                UserSummaryCard(
                                    user = user,
                                    onClick = {
                                        selectedUser = user
                                        onInspectUser(user)
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (userToDelete != null) {
        val target = userToDelete!!
        AlertDialog(
            onDismissRequest = { userToDelete = null },
            containerColor = SpaceSurface,
            title = { Text("حذف پروفایل کاربر", color = StarWhite) },
            text = {
                Text(
                    "آیا از حذف پروفایل «${target.firstName} ${target.lastName}» مطمئن هستید؟",
                    color = StarMist
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onDeleteUser(target.userId)
                        userToDelete = null
                        selectedUser = null
                        onClearInspection()
                    }
                ) {
                    Text("حذف", color = CosmicError)
                }
            },
            dismissButton = {
                TextButton(onClick = { userToDelete = null }) {
                    Text("انصراف", color = StarMist)
                }
            }
        )
    }
}

@Composable
private fun StatTile(
    title: String,
    value: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    tint: androidx.compose.ui.graphics.Color,
    modifier: Modifier = Modifier
) {
    CosmicGlassCard(modifier = modifier) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(26.dp))
            Spacer(modifier = Modifier.width(10.dp))
            Column {
                Text(value, style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold), color = StarWhite)
                Text(title, style = MaterialTheme.typography.labelSmall, color = StarMist)
            }
        }
    }
}

@Composable
private fun UserSummaryCard(
    user: UserProfile,
    onClick: () -> Unit
) {
    CosmicGlassCard(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .testTag("admin_user_card_${user.userId}")
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "${user.firstName} ${user.lastName}",
                    style = MaterialTheme.typography.titleMedium,
                    color = StarWhite
                )
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = CosmicCyan.copy(alpha = 0.16f),
                    border = BorderStroke(1.dp, CosmicCyan.copy(alpha = 0.4f))
                ) {
                    Text(
                        text = "${user.totalMessages} پیام",
                        style = MaterialTheme.typography.labelSmall,
                        color = CosmicCyan,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }
            Spacer(modifier = Modifier.height(8.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.Badge, contentDescription = null, tint = StarlightGold, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("کد ملی: ${user.nationalId}", style = MaterialTheme.typography.bodySmall, color = StarMist)
            }
            Spacer(modifier = Modifier.height(4.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.Phone, contentDescription = null, tint = NebulaViolet, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("تلفن: ${user.phoneNumber}", style = MaterialTheme.typography.bodySmall, color = StarMist)
            }
            Spacer(modifier = Modifier.height(4.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.Email, contentDescription = null, tint = CosmicCyan, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text(user.email, style = MaterialTheme.typography.bodySmall, color = StarMuted)
            }
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "ثبت‌نام: ${formatTimestamp(user.createdAt)} • برای مشاهده چت‌ها ضربه بزنید",
                style = MaterialTheme.typography.labelSmall,
                color = StarlightGold.copy(alpha = 0.85f)
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AdminUserDetailView(
    user: UserProfile,
    messages: List<ChatMessage>,
    isLoading: Boolean,
    onBack: () -> Unit,
    onDeleteMessage: (String) -> Unit,
    onRequestDeleteUser: () -> Unit,
    modifier: Modifier = Modifier
) {
    var modeFilter by remember { mutableStateOf<String?>(null) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp, vertical = 8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack, modifier = Modifier.testTag("admin_detail_back")) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "بازگشت", tint = StarWhite)
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "${user.firstName} ${user.lastName}",
                    style = MaterialTheme.typography.titleMedium,
                    color = StarWhite
                )
                Text(
                    text = "کد ملی: ${user.nationalId} • ${user.phoneNumber}",
                    style = MaterialTheme.typography.labelSmall,
                    color = CosmicCyan
                )
            }
            IconButton(onClick = onRequestDeleteUser, modifier = Modifier.testTag("admin_delete_user")) {
                Icon(Icons.Default.Delete, contentDescription = "حذف کاربر", tint = CosmicError)
            }
        }

        Spacer(modifier = Modifier.height(6.dp))
        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            val filters = listOf(
                null to "همه",
                MessageModes.CHAT to "چت",
                MessageModes.IMAGE to "تصویر",
                MessageModes.VIDEO_SCRIPT to "ویدیو",
                MessageModes.MUSIC_LYRICS to "آهنگ"
            )
            filters.forEach { (key, label) ->
                FilterChip(
                    selected = modeFilter == key,
                    onClick = { modeFilter = key },
                    label = { Text(label) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = CosmicCyan.copy(alpha = 0.22f),
                        selectedLabelColor = CosmicCyan,
                        labelColor = StarMist
                    )
                )
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        val filtered = remember(messages, modeFilter) {
            if (modeFilter == null) messages else messages.filter { it.mode == modeFilter }
        }

        when {
            isLoading -> {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = CosmicCyan)
                }
            }
            filtered.isEmpty() -> {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text("پیامی در این دسته‌بندی ثبت نشده است.", color = StarMist)
                }
            }
            else -> {
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    contentPadding = PaddingValues(bottom = 24.dp)
                ) {
                    items(filtered, key = { it.id.ifEmpty { "${it.createdAt}_${it.content.hashCode()}" } }) { msg ->
                        val isUserMsg = msg.role == "user"
                        CosmicGlassCard(
                            modifier = Modifier.fillMaxWidth(),
                            backgroundColor = if (isUserMsg) CosmicCyan.copy(alpha = 0.12f) else SpaceSurface.copy(alpha = 0.85f),
                            borderColor = if (isUserMsg) CosmicCyan.copy(alpha = 0.35f) else SpaceGlassBorder
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "${if (isUserMsg) "کاربر" else "Arsham AI"} • ${MessageModes.persianLabel(msg.mode)}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (isUserMsg) CosmicCyan else NebulaViolet
                                    )
                                    IconButton(onClick = { onDeleteMessage(msg.id) }) {
                                        Icon(
                                            Icons.Default.Delete,
                                            contentDescription = "حذف پیام",
                                            tint = StarMuted,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                                Text(
                                    text = msg.content,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = StarWhite
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = buildString {
                                        append(formatTimestamp(msg.createdAt))
                                        if (msg.meta.isNotBlank()) {
                                            append(" • ")
                                            append(msg.meta)
                                        }
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = StarMuted
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
