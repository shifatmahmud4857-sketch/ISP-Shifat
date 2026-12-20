package com.example.ui.screens

import android.Manifest
import android.net.Uri
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Backup
import androidx.compose.material.icons.rounded.Business
import androidx.compose.material.icons.rounded.CloudSync
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material.icons.rounded.Router
import androidx.compose.material.icons.rounded.SaveAlt
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.example.data.AppLanguage
import com.example.data.AppSettings
import com.example.data.DateUtils
import com.example.data.ReportExporter
import com.example.data.SecurityUtils
import com.example.ui.components.ConfirmActionDialog
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.theme.RoyalBlue
import com.example.ui.theme.StatusOverdue
import com.example.ui.theme.StatusPaid
import java.io.File

@Composable
fun SettingsScreen(
    settings: AppSettings,
    onLanguageChange: (AppLanguage) -> Unit,
    onDarkThemeChange: (Boolean) -> Unit,
    onSaveBusinessProfile: (String, String, String) -> Unit,
    onSaveBillingDefaults: (Int, Int, Boolean) -> Unit,
    onSendAlertsNow: () -> Unit,
    onSetPassword: (String) -> Unit,
    onToggleLock: (Boolean) -> Unit,
    onRemovePassword: () -> Unit,
    onLockNow: () -> Unit,
    onAutoBackupToggle: (Boolean) -> Unit,
    onBackupLocal: () -> Unit,
    onExportBackupUri: (Uri) -> Unit,
    onShareBackup: ((File) -> Unit) -> Unit,
    onRestoreAutoBackup: () -> Unit,
    onRestoreUri: (Uri) -> Unit,
    onSaveMikrotik: (String, String, String, String) -> Unit,
    modifier: Modifier = Modifier
) {
    val s = LocalAppStrings.current
    val context = LocalContext.current

    var businessName by remember(settings.businessName) { mutableStateOf(settings.businessName) }
    var businessPhone by remember(settings.businessPhone) { mutableStateOf(settings.businessPhone) }
    var businessAddress by remember(settings.businessAddress) { mutableStateOf(settings.businessAddress) }

    var dueDayText by remember(settings.defaultDueDay) { mutableStateOf(settings.defaultDueDay.toString()) }
    var graceDaysText by remember(settings.defaultGraceDays) { mutableStateOf(settings.defaultGraceDays.toString()) }
    var remindersEnabled by remember(settings.remindersEnabled) { mutableStateOf(settings.remindersEnabled) }

    var mtHost by remember(settings.mikrotikHost) { mutableStateOf(settings.mikrotikHost) }
    var mtPort by remember(settings.mikrotikPort) { mutableStateOf(settings.mikrotikPort) }
    var mtUser by remember(settings.mikrotikUser) { mutableStateOf(settings.mikrotikUser) }
    var mtProfile by remember(settings.mikrotikProfileDisabled) { mutableStateOf(settings.mikrotikProfileDisabled) }

    var showPasswordDialog by remember { mutableStateOf(false) }
    var showRemovePasswordDialog by remember { mutableStateOf(false) }
    var showRestoreLocalConfirm by remember { mutableStateOf(false) }
    var pendingRestoreUri by remember { mutableStateOf<Uri?>(null) }

    val notifPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { _ ->
        onSendAlertsNow()
    }

    val saveBackupLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) onExportBackupUri(uri)
    }

    val openBackupLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) pendingRestoreUri = uri
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Text(
                text = s.settingsTitle,
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold
            )
        }

        // Language & Theme
        item {
            SettingsCard(title = s.languageSection, icon = Icons.Rounded.Language) {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    FilterChip(
                        selected = settings.language == AppLanguage.BN,
                        onClick = { onLanguageChange(AppLanguage.BN) },
                        label = { Text("বাংলা (Bangla)") },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = RoyalBlue,
                            selectedLabelColor = Color.White
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("lang_chip_bn")
                    )
                    FilterChip(
                        selected = settings.language == AppLanguage.EN,
                        onClick = { onLanguageChange(AppLanguage.EN) },
                        label = { Text("English") },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = RoyalBlue,
                            selectedLabelColor = Color.White
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("lang_chip_en")
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Rounded.DarkMode, contentDescription = null, modifier = Modifier.size(18.dp))
                        Text(s.darkMode, style = MaterialTheme.typography.bodyMedium)
                    }
                    Switch(
                        checked = settings.darkTheme,
                        onCheckedChange = onDarkThemeChange,
                        modifier = Modifier.testTag("settings_dark_theme_switch")
                    )
                }
            }
        }

        // Admin Security
        item {
            SettingsCard(title = s.securitySection, icon = Icons.Rounded.Security) {
                if (settings.hasAdminPassword) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(s.enableAppLock, style = MaterialTheme.typography.bodyMedium)
                        Switch(checked = settings.adminLockEnabled, onCheckedChange = onToggleLock)
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = { showPasswordDialog = true },
                            colors = ButtonDefaults.buttonColors(containerColor = RoyalBlue, contentColor = Color.White),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(s.changePassword, maxLines = 1, style = MaterialTheme.typography.labelMedium)
                        }
                        OutlinedButton(
                            onClick = onLockNow,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Rounded.Lock, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(s.lockAppNow, maxLines = 1, style = MaterialTheme.typography.labelMedium)
                        }
                    }
                    TextButton(onClick = { showRemovePasswordDialog = true }) {
                        Text(s.removePassword, color = StatusOverdue)
                    }
                } else {
                    Button(
                        onClick = { showPasswordDialog = true },
                        colors = ButtonDefaults.buttonColors(containerColor = RoyalBlue, contentColor = Color.White),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("settings_set_password_btn")
                    ) {
                        Icon(Icons.Rounded.Lock, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(s.setPassword, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        // Data Backup & Restore
        item {
            SettingsCard(title = s.backupSection, icon = Icons.Rounded.Backup) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(s.autoBackup, style = MaterialTheme.typography.bodyMedium)
                    Switch(checked = settings.autoBackupEnabled, onCheckedChange = onAutoBackupToggle)
                }
                Text(
                    text = "${s.lastBackup}: " + if (settings.lastBackupMillis > 0L) {
                        DateUtils.formatTimestamp(settings.lastBackupMillis, s.language)
                    } else s.neverBackedUp,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = onBackupLocal,
                        colors = ButtonDefaults.buttonColors(containerColor = StatusPaid, contentColor = Color.White),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("backup_local_btn")
                    ) {
                        Icon(Icons.Rounded.Backup, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(s.backupNowLocal, style = MaterialTheme.typography.labelSmall, maxLines = 1)
                    }
                    OutlinedButton(
                        onClick = { saveBackupLauncher.launch("isp_backup_${DateUtils.formatDateIso(DateUtils.todayEpochDay())}.json") },
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Rounded.SaveAlt, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(s.exportBackupFile, style = MaterialTheme.typography.labelSmall, maxLines = 1)
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = {
                            onShareBackup { file ->
                                ReportExporter.shareFile(context, file, "application/json", s.shareBackupFile)
                            }
                        },
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(s.shareBackupFile, style = MaterialTheme.typography.labelSmall, maxLines = 1)
                    }
                    OutlinedButton(
                        onClick = { showRestoreLocalConfirm = true },
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Rounded.Restore, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(s.restoreAutoBackup, style = MaterialTheme.typography.labelSmall, maxLines = 1)
                    }
                }
                OutlinedButton(
                    onClick = { openBackupLauncher.launch(arrayOf("application/json", "*/*")) },
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Rounded.Restore, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(s.restoreFromFile, style = MaterialTheme.typography.labelMedium)
                }
            }
        }

        // Auto-Closing & Reminders
        item {
            SettingsCard(title = s.autoClosingSection, icon = Icons.Rounded.NotificationsActive) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = dueDayText,
                        onValueChange = { dueDayText = it.filter(Char::isDigit).take(2) },
                        label = { Text(s.defaultDueDay) },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = graceDaysText,
                        onValueChange = { graceDaysText = it.filter(Char::isDigit).take(2) },
                        label = { Text(s.defaultGraceDays) },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(s.reminderNotifs, style = MaterialTheme.typography.bodyMedium)
                    Switch(checked = remindersEnabled, onCheckedChange = { remindersEnabled = it })
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = {
                            onSaveBillingDefaults(
                                dueDayText.toIntOrNull()?.coerceIn(1, 28) ?: 10,
                                graceDaysText.toIntOrNull()?.coerceIn(0, 15) ?: 3,
                                remindersEnabled
                            )
                        },
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.weight(1f)
                    ) { Text(s.save) }
                    OutlinedButton(
                        onClick = {
                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                            } else {
                                onSendAlertsNow()
                            }
                        },
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.weight(1.2f)
                    ) {
                        Text(s.testNotification, style = MaterialTheme.typography.labelSmall, maxLines = 1)
                    }
                }
            }
        }

        // ISP Business Profile
        item {
            SettingsCard(title = s.businessProfileSection, icon = Icons.Rounded.Business) {
                OutlinedTextField(
                    value = businessName,
                    onValueChange = { businessName = it },
                    label = { Text(s.businessName) },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = businessPhone,
                    onValueChange = { businessPhone = it },
                    label = { Text(s.businessPhone) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = businessAddress,
                    onValueChange = { businessAddress = it },
                    label = { Text(s.businessAddress) },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                Button(
                    onClick = { onSaveBusinessProfile(businessName, businessPhone, businessAddress) },
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) { Text(s.save) }
            }
        }

        // MikroTik Router API Config (Future Direct Router Integration)
        item {
            SettingsCard(title = s.mikrotikSection, icon = Icons.Rounded.Router) {
                Text(
                    text = s.mikrotikDesc,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = mtHost,
                        onValueChange = { mtHost = it },
                        label = { Text(s.mikrotikHost) },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1.7f)
                    )
                    OutlinedTextField(
                        value = mtPort,
                        onValueChange = { mtPort = it.filter(Char::isDigit).take(5) },
                        label = { Text(s.mikrotikPort) },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = mtUser,
                        onValueChange = { mtUser = it },
                        label = { Text(s.mikrotikUser) },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = mtProfile,
                        onValueChange = { mtProfile = it },
                        label = { Text(s.mikrotikDisabledProfile) },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f)
                    )
                }
                Button(
                    onClick = { onSaveMikrotik(mtHost, mtPort, mtUser, mtProfile) },
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) { Text(s.saveConfig) }
            }
        }

        // Cloud Database Readiness Info Card
        item {
            SettingsCard(title = s.cloudSyncTitle, icon = Icons.Rounded.CloudSync) {
                Text(
                    text = s.cloudSyncDesc,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }

    if (showPasswordDialog) {
        PasswordChangeDialog(
            hasExisting = settings.hasAdminPassword,
            salt = settings.adminPasswordSalt,
            hash = settings.adminPasswordHash,
            onDismiss = { showPasswordDialog = false },
            onSave = { newPwd ->
                onSetPassword(newPwd)
                showPasswordDialog = false
            }
        )
    }

    if (showRemovePasswordDialog) {
        ConfirmActionDialog(
            title = s.removePassword,
            message = s.securitySection,
            confirmLabel = s.removePassword,
            isDestructive = true,
            onConfirm = {
                onRemovePassword()
                showRemovePasswordDialog = false
            },
            onDismiss = { showRemovePasswordDialog = false }
        )
    }

    if (showRestoreLocalConfirm) {
        ConfirmActionDialog(
            title = s.restoreConfirmTitle,
            message = s.restoreConfirmMsg,
            confirmLabel = s.confirm,
            isDestructive = true,
            onConfirm = {
                showRestoreLocalConfirm = false
                onRestoreAutoBackup()
            },
            onDismiss = { showRestoreLocalConfirm = false }
        )
    }

    pendingRestoreUri?.let { uri ->
        ConfirmActionDialog(
            title = s.restoreConfirmTitle,
            message = s.restoreConfirmMsg,
            confirmLabel = s.confirm,
            isDestructive = true,
            onConfirm = {
                onRestoreUri(uri)
                pendingRestoreUri = null
            },
            onDismiss = { pendingRestoreUri = null }
        )
    }
}

@Composable
private fun SettingsCard(
    title: String,
    icon: ImageVector,
    content: @Composable () -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = RoyalBlue,
                    modifier = Modifier.size(20.dp)
                )
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
            }
            content()
        }
    }
}

@Composable
private fun PasswordChangeDialog(
    hasExisting: Boolean,
    salt: String,
    hash: String,
    onDismiss: () -> Unit,
    onSave: (String) -> Unit
) {
    val s = LocalAppStrings.current
    var currentPwd by remember { mutableStateOf("") }
    var newPwd by remember { mutableStateOf("") }
    var confirmPwd by remember { mutableStateOf("") }
    var errorText by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (hasExisting) s.changePassword else s.setPassword, fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                if (hasExisting) {
                    OutlinedTextField(
                        value = currentPwd,
                        onValueChange = {
                            currentPwd = it
                            errorText = null
                        },
                        label = { Text(s.currentPassword) },
                        singleLine = true,
                        visualTransformation = PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                OutlinedTextField(
                    value = newPwd,
                    onValueChange = {
                        newPwd = it
                        errorText = null
                    },
                    label = { Text(s.newPassword) },
                    singleLine = true,
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = confirmPwd,
                    onValueChange = {
                        confirmPwd = it
                        errorText = null
                    },
                    label = { Text(s.confirmPassword) },
                    singleLine = true,
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                    isError = errorText != null,
                    supportingText = errorText?.let { m -> { Text(m) } },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    when {
                        hasExisting && !SecurityUtils.verifyPassword(currentPwd, salt, hash) -> errorText = s.wrongPassword
                        newPwd.length < 4 -> errorText = s.passwordTooShort
                        newPwd != confirmPwd -> errorText = s.passwordMismatch
                        else -> onSave(newPwd)
                    }
                }
            ) { Text(s.save) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(s.cancel) }
        }
    )
}
