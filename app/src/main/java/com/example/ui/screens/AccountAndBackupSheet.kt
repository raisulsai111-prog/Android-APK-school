package com.example.ui.screens

import android.Manifest
import android.content.Intent
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Backup
import androidx.compose.material.icons.filled.BrightnessAuto
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CloudSync
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.NotificationsOff
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.Security
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.AccessState
import com.example.data.model.Area
import com.example.data.model.AuthorizedUser
import com.example.data.model.Student
import com.example.data.model.UiState
import com.example.data.model.UserRole
import com.example.ui.theme.ConfirmedBg
import com.example.ui.theme.ConfirmedBgDark
import com.example.ui.theme.ConfirmedText
import com.example.ui.theme.ConfirmedTextDark
import com.example.ui.theme.GoldContainer
import com.example.ui.theme.LocalSchoolDarkTheme
import com.example.ui.theme.NavyPrimary
import com.example.ui.theme.NavyTertiary
import com.example.ui.theme.OnGoldContainer
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.util.AdmissionNotificationHelper
import com.example.util.AppThemeMode
import com.example.util.BackupManager
import com.example.util.BackupPayload
import com.example.util.BengaliFormatters
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AccountAndBackupSheet(
    accessInfo: AccessState.Authorized,
    authorizedUsersState: UiState<List<AuthorizedUser>>,
    areas: List<Area>,
    students: List<Student>,
    isSubmitting: Boolean,
    themeMode: AppThemeMode,
    onThemeModeChange: (AppThemeMode) -> Unit,
    notificationsEnabled: Boolean,
    onNotificationsEnabledChange: (Boolean) -> Unit,
    onAddAuthorizedUser: (
        email: String,
        name: String,
        onSuccess: (String) -> Unit,
        onFailure: (String) -> Unit
    ) -> Unit,
    onRemoveAuthorizedUser: (
        emailKey: String,
        emailFallback: String,
        onSuccess: (String) -> Unit,
        onFailure: (String) -> Unit
    ) -> Unit,
    onRestoreBackup: (BackupPayload) -> Unit,
    onNotifyMessage: (String) -> Unit,
    onLogout: () -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val lifecycleOwner = LocalLifecycleOwner.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val isDark = LocalSchoolDarkTheme.current
    val primaryBtnBg = if (isDark) NavyTertiary else NavyPrimary

    var newUserEmail by remember { mutableStateOf("") }
    var newUserName by remember { mutableStateOf("") }
    var pendingDeleteKey by remember { mutableStateOf<String?>(null) }
    var sheetFeedback by remember { mutableStateOf<Pair<Boolean, String>?>(null) }
    var pendingTestAfterGrant by remember { mutableStateOf(false) }
    var notificationsAllowed by remember {
        mutableStateOf(AdmissionNotificationHelper.areNotificationsAllowed(context))
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                notificationsAllowed = AdmissionNotificationHelper.areNotificationsAllowed(context)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        notificationsAllowed = AdmissionNotificationHelper.areNotificationsAllowed(context)
        if (granted && notificationsAllowed) {
            onNotificationsEnabledChange(true)
            if (pendingTestAfterGrant) {
                pendingTestAfterGrant = false
                AdmissionNotificationHelper.showTestNotification(context)
                sheetFeedback = true to "টেস্ট নোটিফিকেশন পাঠানো হয়েছে — উপরের স্ট্যাটাস বারে দেখুন।"
            } else {
                sheetFeedback = true to "ভর্তি নোটিফিকেশন চালু হয়েছে।"
            }
        } else {
            pendingTestAfterGrant = false
            sheetFeedback = false to "নোটিফিকেশন পেতে ফোনের সেটিংস থেকে অনুমতি দিন।"
        }
    }

    val exportBackupLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val res = BackupManager.writeBackupToUri(context, uri, areas, students)
                res.fold(
                    onSuccess = {
                        val msg = "সম্পূর্ণ ব্যাকআপ ফাইল সফলভাবে সংরক্ষিত হয়েছে।"
                        sheetFeedback = true to msg
                        onNotifyMessage(msg)
                    },
                    onFailure = {
                        val msg = "ব্যাকআপ সংরক্ষণ করা যায়নি।"
                        sheetFeedback = false to msg
                        onNotifyMessage(msg)
                    }
                )
            }
        }
    }

    val restoreBackupLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val res = BackupManager.readBackupFromUri(context, uri)
                res.fold(
                    onSuccess = { payload ->
                        onRestoreBackup(payload)
                        sheetFeedback = true to "ব্যাকআপ পুনরুদ্ধার প্রক্রিয়া শুরু হয়েছে।"
                    },
                    onFailure = { error ->
                        val msg = error.message ?: "ব্যাকআপ ফাইল পড়া যায়নি।"
                        sheetFeedback = false to msg
                        onNotifyMessage(msg)
                    }
                )
            }
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Text(
                text = stringResource(id = R.string.account_panel_title),
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface
            )

            // Signed-in profile card
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = CircleShape,
                        color = NavyPrimary,
                        modifier = Modifier.size(48.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Filled.AdminPanelSettings,
                                contentDescription = null,
                                tint = Color.White
                            )
                        }
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = accessInfo.displayName.ifBlank { "অনুমোদিত ব্যবহারকারী" },
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = accessInfo.email,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = if (accessInfo.role == UserRole.CHIEF_ADMIN) GoldContainer else MaterialTheme.colorScheme.primaryContainer
                        ) {
                            Text(
                                text = accessInfo.role.labelBn,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = if (accessInfo.role == UserRole.CHIEF_ADMIN) OnGoldContainer else MaterialTheme.colorScheme.primary,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp)
                            )
                        }
                    }
                }
            }

            // Theme Selection Card (Light / Dark / System)
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Filled.Palette,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = stringResource(id = R.string.theme_section_title),
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(MaterialTheme.colorScheme.surfaceVariant)
                            .padding(4.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        AppThemeMode.entries.forEach { mode ->
                            val selected = themeMode == mode
                            val icon = when (mode) {
                                AppThemeMode.SYSTEM -> Icons.Filled.BrightnessAuto
                                AppThemeMode.LIGHT -> Icons.Filled.LightMode
                                AppThemeMode.DARK -> Icons.Filled.DarkMode
                            }
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = if (selected) primaryBtnBg else Color.Transparent,
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable { onThemeModeChange(mode) }
                                    .testTag("sheet_theme_option_${mode.storageKey.lowercase()}")
                            ) {
                                Column(
                                    modifier = Modifier.padding(vertical = 10.dp, horizontal = 6.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(
                                        imageVector = icon,
                                        contentDescription = mode.labelBn,
                                        tint = if (selected) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Text(
                                        text = mode.labelBn,
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                        color = if (selected) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Notification Settings Card
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                imageVector = if (notificationsEnabled && notificationsAllowed) {
                                    Icons.Filled.NotificationsActive
                                } else {
                                    Icons.Filled.NotificationsOff
                                },
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Column {
                                Text(
                                    text = stringResource(id = R.string.notification_section_title),
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = when {
                                        !notificationsEnabled -> "বন্ধ আছে"
                                        !notificationsAllowed -> "নোটিফিকেশন অনুমতি প্রয়োজন"
                                        else -> "সক্রিয় • নতুন ভর্তি হলেই নোটিফিকেশন আসবে"
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (notificationsEnabled && !notificationsAllowed) {
                                        MaterialTheme.colorScheme.error
                                    } else {
                                        MaterialTheme.colorScheme.onSurfaceVariant
                                    }
                                )
                            }
                        }

                        Switch(
                            checked = notificationsEnabled,
                            onCheckedChange = { checked ->
                                onNotificationsEnabledChange(checked)
                                if (checked && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                                    !AdmissionNotificationHelper.hasPostNotificationsPermission(context)
                                ) {
                                    notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                } else if (checked) {
                                    notificationsAllowed = AdmissionNotificationHelper.areNotificationsAllowed(context)
                                    sheetFeedback = true to "ভর্তি নোটিফিকেশন চালু আছে।"
                                } else {
                                    sheetFeedback = true to "ভর্তি নোটিফিকেশন বন্ধ করা হয়েছে।"
                                }
                            },
                            modifier = Modifier.testTag("notification_enable_switch")
                        )
                    }

                    Text(
                        text = "আপনি বা অন্য কোনো ব্যবহারকারী নতুন শিক্ষার্থী ভর্তি করালেই শিক্ষার্থীর নাম ও শ্রেণিসহ তাৎক্ষণিক নোটিফিকেশন পাবেন (অ্যাপ মিনিমাইজ থাকলে সাথে সাথে এবং বন্ধ থাকলে ব্যাকগ্রাউন্ড সিঙ্কে)।",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    if (notificationsEnabled && !notificationsAllowed) {
                        Button(
                            onClick = {
                                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                                    !AdmissionNotificationHelper.hasPostNotificationsPermission(context)
                                ) {
                                    notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                } else {
                                    val settingsIntent = Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).apply {
                                        putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
                                    }
                                    context.startActivity(settingsIntent)
                                }
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(46.dp)
                                .testTag("grant_notification_permission_button"),
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = primaryBtnBg,
                                contentColor = Color.White
                            )
                        ) {
                            Icon(Icons.Filled.NotificationsActive, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(stringResource(id = R.string.notification_grant_permission))
                        }
                    }

                    OutlinedButton(
                        onClick = {
                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                                !AdmissionNotificationHelper.hasPostNotificationsPermission(context)
                            ) {
                                pendingTestAfterGrant = true
                                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                            } else if (!AdmissionNotificationHelper.areNotificationsAllowed(context)) {
                                val settingsIntent = Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).apply {
                                    putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
                                }
                                context.startActivity(settingsIntent)
                            } else {
                                val sent = AdmissionNotificationHelper.showTestNotification(context)
                                sheetFeedback = if (sent) {
                                    true to "টেস্ট নোটিফিকেশন পাঠানো হয়েছে — স্ট্যাটাস বারে দেখুন।"
                                } else {
                                    false to "নোটিফিকেশন পাঠানো যায়নি — অনুগ্রহ করে অনুমতি পরীক্ষা করুন।"
                                }
                            }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(46.dp)
                            .testTag("test_notification_button"),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(Icons.Filled.NotificationsActive, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(stringResource(id = R.string.notification_test_button))
                    }
                }
            }

            // Inline visible feedback banner inside the sheet
            AnimatedVisibility(visible = sheetFeedback != null) {
                val feedback = sheetFeedback
                if (feedback != null) {
                    val (isSuccess, msg) = feedback
                    val bgColor = if (isSuccess) {
                        if (isDark) ConfirmedBgDark else ConfirmedBg
                    } else {
                        MaterialTheme.colorScheme.errorContainer
                    }
                    val fgColor = if (isSuccess) {
                        if (isDark) ConfirmedTextDark else ConfirmedText
                    } else {
                        MaterialTheme.colorScheme.onErrorContainer
                    }
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = bgColor,
                        border = BorderStroke(1.dp, fgColor.copy(alpha = 0.35f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = if (isSuccess) Icons.Filled.CheckCircle else Icons.Filled.ErrorOutline,
                                contentDescription = null,
                                tint = fgColor,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = msg,
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.Medium,
                                color = fgColor
                            )
                        }
                    }
                }
            }

            // Chief Admin: Authorized Users Management
            if (accessInfo.role == UserRole.CHIEF_ADMIN) {
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Filled.Security,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = stringResource(id = R.string.authorized_users_title),
                                    style = MaterialTheme.typography.titleMedium
                                )
                            }
                            if (isSubmitting) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(18.dp),
                                    strokeWidth = 2.dp
                                )
                            }
                        }

                        OutlinedTextField(
                            value = newUserEmail,
                            onValueChange = { newUserEmail = it },
                            label = { Text(stringResource(id = R.string.add_authorized_email_hint)) },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("admin_add_email_input")
                        )

                        OutlinedTextField(
                            value = newUserName,
                            onValueChange = { newUserName = it },
                            label = { Text(stringResource(id = R.string.add_authorized_name_hint)) },
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("admin_add_name_input")
                        )

                        Button(
                            onClick = {
                                sheetFeedback = null
                                onAddAuthorizedUser(
                                    newUserEmail,
                                    newUserName,
                                    { msg ->
                                        newUserEmail = ""
                                        newUserName = ""
                                        sheetFeedback = true to msg
                                    },
                                    { msg ->
                                        sheetFeedback = false to msg
                                    }
                                )
                            },
                            enabled = newUserEmail.isNotBlank() && !isSubmitting,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("admin_add_user_button"),
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = primaryBtnBg,
                                contentColor = Color.White
                            )
                        ) {
                            Icon(Icons.Filled.PersonAdd, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(stringResource(id = R.string.add_user_button))
                        }

                        HorizontalDivider()

                        when (authorizedUsersState) {
                            is UiState.Loading -> Text(
                                text = "অনুমোদিত তালিকা লোড হচ্ছে…",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            is UiState.Error -> Text(
                                text = authorizedUsersState.message,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.error
                            )
                            is UiState.Success -> {
                                authorizedUsersState.data.forEach { authUser ->
                                    val rowKey = authUser.emailKey.ifBlank { authUser.email }
                                    val isCurrentAdminEmail = authUser.email.equals(accessInfo.email, ignoreCase = true) ||
                                        rowKey.equals(accessInfo.email, ignoreCase = true)
                                    val canDelete = authUser.resolvedRole() != UserRole.CHIEF_ADMIN && !isCurrentAdminEmail
                                    val isConfirmingDelete = pendingDeleteKey == rowKey

                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(
                                                if (isConfirmingDelete) {
                                                    MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.4f)
                                                } else {
                                                    Color.Transparent
                                                }
                                            )
                                            .padding(horizontal = 6.dp, vertical = 6.dp),
                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = authUser.displayName.ifBlank { authUser.email },
                                                    style = MaterialTheme.typography.bodyMedium,
                                                    fontWeight = FontWeight.Medium
                                                )
                                                if (authUser.displayName.isNotBlank()) {
                                                    Text(
                                                        text = authUser.email,
                                                        style = MaterialTheme.typography.bodySmall,
                                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                                    )
                                                }
                                                Text(
                                                    text = authUser.resolvedRole().labelBn,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.primary
                                                )
                                            }
                                            if (canDelete) {
                                                IconButton(
                                                    onClick = {
                                                        sheetFeedback = null
                                                        pendingDeleteKey = if (isConfirmingDelete) null else rowKey
                                                    },
                                                    enabled = !isSubmitting,
                                                    modifier = Modifier
                                                        .size(48.dp)
                                                        .testTag("delete_authorized_user_${rowKey}")
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Filled.Delete,
                                                        contentDescription = "অনুমোদন বাতিল",
                                                        tint = MaterialTheme.colorScheme.error
                                                    )
                                                }
                                            }
                                        }

                                        // Inline confirmation right inside the BottomSheet (avoids Dialog-over-Sheet tap/focus issues)
                                        AnimatedVisibility(visible = isConfirmingDelete) {
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(top = 2.dp),
                                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Text(
                                                    text = "অনুমোদন বাতিল করবেন?",
                                                    style = MaterialTheme.typography.labelMedium,
                                                    color = MaterialTheme.colorScheme.error,
                                                    fontWeight = FontWeight.SemiBold,
                                                    modifier = Modifier.weight(1f)
                                                )
                                                OutlinedButton(
                                                    onClick = { pendingDeleteKey = null },
                                                    enabled = !isSubmitting,
                                                    shape = RoundedCornerShape(10.dp),
                                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                                    modifier = Modifier.height(38.dp)
                                                ) {
                                                    Text("থাক", style = MaterialTheme.typography.labelMedium)
                                                }
                                                Button(
                                                    onClick = {
                                                        pendingDeleteKey = null
                                                        sheetFeedback = null
                                                        onRemoveAuthorizedUser(
                                                            rowKey,
                                                            authUser.email,
                                                            { msg -> sheetFeedback = true to msg },
                                                            { msg -> sheetFeedback = false to msg }
                                                        )
                                                    },
                                                    enabled = !isSubmitting,
                                                    colors = ButtonDefaults.buttonColors(
                                                        containerColor = MaterialTheme.colorScheme.error,
                                                        contentColor = Color.White
                                                    ),
                                                    shape = RoundedCornerShape(10.dp),
                                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                                    modifier = Modifier
                                                        .height(38.dp)
                                                        .testTag("confirm_delete_authorized_user_${rowKey}")
                                                ) {
                                                    Text("হ্যাঁ, মুছুন", style = MaterialTheme.typography.labelMedium)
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

            // Backup & Restore Section
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Filled.Backup,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = stringResource(id = R.string.backup_section_title),
                            style = MaterialTheme.typography.titleMedium
                        )
                    }

                    Text(
                        text = "বর্তমানে ${BengaliFormatters.toBengaliDigits(students.size)} জন শিক্ষার্থী ও ${BengaliFormatters.toBengaliDigits(areas.size)}টি এলাকার তথ্য ক্লাউডে সুরক্ষিত আছে। প্রয়োজনে ফাইল আকারে ব্যাকআপ সংরক্ষণ বা পুনরুদ্ধার করতে পারবেন।",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    Button(
                        onClick = {
                            exportBackupLauncher.launch(BackupManager.suggestedBackupFileName())
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("export_backup_button"),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = primaryBtnBg,
                            contentColor = Color.White
                        )
                    ) {
                        Icon(Icons.Filled.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(stringResource(id = R.string.export_backup))
                    }

                    OutlinedButton(
                        onClick = {
                            restoreBackupLauncher.launch(arrayOf("application/json", "*/*"))
                        },
                        enabled = !isSubmitting,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("restore_backup_button"),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(Icons.Filled.Restore, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(stringResource(id = R.string.restore_backup))
                    }
                }
            }

            // Cloud & Security Info Card
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Filled.CloudSync,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = stringResource(id = R.string.setup_guide_title),
                            style = MaterialTheme.typography.titleSmall
                        )
                    }
                    Text(
                        text = "• সব শিক্ষার্থীর ও এলাকার তথ্য রিয়েল-টাইমে ক্লাউডে সিঙ্ক হয়, তাই এক ফোনে তথ্য যোগ করলে অনুমোদিত অন্য ফোনেও তাৎক্ষণিক দেখা যায়।\n• ইন্টারনেট না থাকলে অফলাইন ক্যাশে তথ্য সংরক্ষিত থাকে এবং সংযোগ ফিরলে স্বয়ংক্রিয়ভাবে সিঙ্ক হয়।\n• কেবল প্রধান প্রশাসক কর্তৃক অনুমোদিত গুগল অ্যাকাউন্টই ডেটা দেখতে ও পরিবর্তন করতে পারে।",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // Logout Button
            OutlinedButton(
                onClick = onLogout,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("logout_button"),
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.outlinedButtonColors(
                    contentColor = MaterialTheme.colorScheme.error
                ),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.6f))
            ) {
                Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = stringResource(id = R.string.logout),
                    style = MaterialTheme.typography.labelLarge
                )
            }

            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}
