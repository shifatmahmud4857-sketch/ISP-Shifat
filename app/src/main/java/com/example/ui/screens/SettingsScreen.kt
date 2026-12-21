package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Backup
import androidx.compose.material.icons.rounded.Fingerprint
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.AppLanguage
import com.example.data.AuditLogEntity
import com.example.data.BillConstants
import com.example.data.BillPrefs
import com.example.data.DateUtils
import com.example.data.ExpenseAuditLogEntity
import com.example.ui.components.TimeSelectorField
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.theme.Navy900
import com.example.ui.theme.RoyalBlue
import com.example.ui.theme.StatusOverdue
import com.example.ui.theme.StatusPaid
import com.example.ui.theme.StatusPartial

@Composable
fun SettingsScreen(
    prefs: BillPrefs,
    auditLogs: List<AuditLogEntity>,
    expenseAuditLogs: List<ExpenseAuditLogEntity>,
    biometricAvailable: Boolean,
    hasNotificationPermission: Boolean,
    onRequestNotificationPermission: () -> Unit,
    onLanguageChange: (AppLanguage) -> Unit,
    onSetPin: (String) -> Unit,
    onSetPinEnabled: (Boolean) -> Unit,
    onSetAutoLockMinutes: (Int) -> Unit,
    onSetLockOnBackground: (Boolean) -> Unit,
    onSetBiometricEnabled: (Boolean) -> Unit,
    onRemovePin: () -> Unit,
    onLockNow: () -> Unit,
    onSetRemindersEnabled: (Boolean) -> Unit,
    onSetReminderTime: (hour24: Int, minute: Int) -> Unit,
    onSaveBackup: () -> Unit,
    onShareBackup: () -> Unit,
    onRestoreBackup: () -> Unit,
    modifier: Modifier = Modifier
) {
    val s = LocalAppStrings.current
    var showPinDialog by remember { mutableStateOf(false) }
    var showCustomTimeoutDialog by remember { mutableStateOf(false) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 14.dp)
            .testTag("settings_screen"),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Language Card
        Surface(
            color = MaterialTheme.colorScheme.surface,
            shape = RoundedCornerShape(16.dp),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Rounded.Language, contentDescription = null, tint = RoyalBlue)
                    Text(s.languageSection, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                }
                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    SegmentedButton(
                        selected = prefs.language == AppLanguage.BN,
                        onClick = { onLanguageChange(AppLanguage.BN) },
                        shape = SegmentedButtonDefaults.itemShape(0, 2)
                    ) { Text("বাংলা", fontWeight = FontWeight.Bold) }
                    SegmentedButton(
                        selected = prefs.language == AppLanguage.EN,
                        onClick = { onLanguageChange(AppLanguage.EN) },
                        shape = SegmentedButtonDefaults.itemShape(1, 2)
                    ) { Text("English", fontWeight = FontWeight.Bold) }
                }
            }
        }

        // Notification & Bill Reminder System Card
        Surface(
            color = MaterialTheme.colorScheme.surface,
            shape = RoundedCornerShape(16.dp),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Rounded.NotificationsActive, contentDescription = null, tint = RoyalBlue)
                    Text(s.reminderSection, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                }

                if (!hasNotificationPermission) {
                    Surface(
                        color = StatusPartial.copy(alpha = 0.14f),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = s.reminderPermissionNeeded,
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.SemiBold,
                                color = StatusPartial
                            )
                            Button(
                                onClick = onRequestNotificationPermission,
                                colors = ButtonDefaults.buttonColors(containerColor = RoyalBlue, contentColor = Color.White),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier
                                    .height(48.dp)
                                    .testTag("grant_notification_btn")
                            ) {
                                Text(s.reminderPermissionBtn, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                } else {
                    Text(
                        text = s.reminderPermissionGranted,
                        style = MaterialTheme.typography.labelSmall,
                        color = StatusPaid,
                        fontWeight = FontWeight.SemiBold
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(s.reminderEnableSwitch, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                    Switch(
                        checked = prefs.remindersEnabled,
                        onCheckedChange = onSetRemindersEnabled,
                        modifier = Modifier.testTag("reminders_enable_switch")
                    )
                }

                TimeSelectorField(
                    label = s.reminderTimeLabel,
                    hour24 = prefs.reminderHour,
                    minute = prefs.reminderMinute,
                    onTimeSelected = onSetReminderTime
                )
            }
        }

        // App Lock & Auto Lock Card (4–6 digit PIN + 10/15/30/60/Custom + Background Lock)
        Surface(
            color = MaterialTheme.colorScheme.surface,
            shape = RoundedCornerShape(16.dp),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Rounded.Lock, contentDescription = null, tint = Navy900)
                    Text(s.pinSecuritySection, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                }
                Text(
                    text = s.pinAutoLockDesc,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                if (prefs.hasPin) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(s.enablePinSwitch, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                        Switch(
                            checked = prefs.pinEnabled,
                            onCheckedChange = onSetPinEnabled,
                            modifier = Modifier.testTag("pin_enable_switch")
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = s.lockOnBgSwitch,
                            style = MaterialTheme.typography.bodyMedium,
                            modifier = Modifier.weight(1f)
                        )
                        Switch(
                            checked = prefs.lockOnBackground,
                            onCheckedChange = onSetLockOnBackground,
                            modifier = Modifier.testTag("lock_on_bg_switch")
                        )
                    }

                    Text(
                        text = "${s.autoLockTimeoutLabel}: ${DateUtils.formatNumber(prefs.autoLockMinutes, s.language)} ${s.minutesUnit}",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        BillConstants.AUTO_LOCK_PRESET_MINUTES.forEach { mins ->
                            FilterChip(
                                selected = prefs.autoLockMinutes == mins,
                                onClick = { onSetAutoLockMinutes(mins) },
                                label = { Text("${DateUtils.formatNumber(mins, s.language)} ${s.minutesUnit}") }
                            )
                        }
                        FilterChip(
                            selected = !BillConstants.AUTO_LOCK_PRESET_MINUTES.contains(prefs.autoLockMinutes),
                            onClick = { showCustomTimeoutDialog = true },
                            label = { Text(s.customMinutesOption) }
                        )
                    }

                    // Native Fingerprint / Biometric Lock Option
                    HorizontalDivider()
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Icon(Icons.Rounded.Fingerprint, contentDescription = null, tint = RoyalBlue, modifier = Modifier.size(19.dp))
                                Text(s.fingerprintEnableSwitch, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                            }
                            if (!biometricAvailable) {
                                Text(
                                    text = s.fingerprintNotAvailable,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = StatusOverdue
                                )
                            }
                        }
                        Switch(
                            checked = prefs.biometricEnabled && biometricAvailable,
                            onCheckedChange = onSetBiometricEnabled,
                            enabled = biometricAvailable,
                            modifier = Modifier.testTag("biometric_enable_switch")
                        )
                    }

                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = { showPinDialog = true },
                            colors = ButtonDefaults.buttonColors(containerColor = RoyalBlue, contentColor = Color.White),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                        ) { Text(s.changePinBtn, fontWeight = FontWeight.Bold, maxLines = 1) }
                        OutlinedButton(
                            onClick = onLockNow,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("lock_now_btn")
                        ) {
                            Icon(Icons.Rounded.Lock, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(s.lockNowBtn, fontWeight = FontWeight.SemiBold, maxLines = 1)
                        }
                    }
                    TextButton(
                        onClick = onRemovePin,
                        colors = ButtonDefaults.textButtonColors(contentColor = StatusOverdue)
                    ) { Text(s.removePinBtn, fontWeight = FontWeight.Bold) }
                } else {
                    Button(
                        onClick = { showPinDialog = true },
                        colors = ButtonDefaults.buttonColors(containerColor = Navy900, contentColor = Color.White),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("set_pin_btn")
                    ) {
                        Icon(Icons.Rounded.Lock, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(s.setPinBtn, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        // Database Backup & Restore Card
        Surface(
            color = MaterialTheme.colorScheme.surface,
            shape = RoundedCornerShape(16.dp),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Rounded.Backup, contentDescription = null, tint = StatusPaid)
                    Text(s.backupSection, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                }
                Text(
                    text = "${s.lastBackupLabel}: ${
                        if (prefs.lastBackupMillis > 0L) DateUtils.formatTimestamp(prefs.lastBackupMillis, s.language)
                        else s.neverLabel
                    }",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = onSaveBackup,
                        colors = ButtonDefaults.buttonColors(containerColor = StatusPaid, contentColor = Color.White),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("save_backup_btn")
                    ) {
                        Icon(Icons.Rounded.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(s.saveBackupBtn, fontWeight = FontWeight.Bold, maxLines = 1)
                    }
                    OutlinedButton(
                        onClick = onShareBackup,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                    ) {
                        Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(s.shareBackupBtn, fontWeight = FontWeight.SemiBold, maxLines = 1)
                    }
                }
                OutlinedButton(
                    onClick = onRestoreBackup,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("restore_backup_btn")
                ) {
                    Icon(Icons.Rounded.Restore, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(s.restoreBackupBtn, fontWeight = FontWeight.Bold)
                }
            }
        }

        // Bill Edit & Delete Audit History Viewer
        Surface(
            color = MaterialTheme.colorScheme.surface,
            shape = RoundedCornerShape(16.dp),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Rounded.History, contentDescription = null, tint = RoyalBlue)
                        Text(s.auditHistoryTitle, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    }
                    Surface(color = RoyalBlue.copy(alpha = 0.12f), shape = RoundedCornerShape(8.dp)) {
                        Text(
                            text = DateUtils.formatNumber(auditLogs.size, s.language),
                            color = RoyalBlue,
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.sp,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                        )
                    }
                }

                if (auditLogs.isEmpty()) {
                    Text(
                        text = s.auditEmpty,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    auditLogs.take(50).forEachIndexed { idx, log ->
                        if (idx > 0) HorizontalDivider()
                        val isDelete = log.actionType == "DELETE"
                        val badgeColor = if (isDelete) StatusOverdue else StatusPartial
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp),
                            verticalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Surface(color = badgeColor.copy(alpha = 0.14f), shape = RoundedCornerShape(6.dp)) {
                                    Text(
                                        text = if (isDelete) s.auditDeleteLabel else s.auditEditLabel,
                                        color = badgeColor,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                    )
                                }
                                Text(
                                    text = DateUtils.formatTimestamp(log.changedAtMillis, s.language),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Text(
                                text = "${s.auditOldLabel}: ${log.oldCustomerId} • ${log.oldCustomerName} • ${DateUtils.formatMoney(log.oldAmountMinor, s.language, true)} • ${s.prevPaidShort}: ${if (log.oldPreviousPaymentPaid) s.yesLabel else s.noLabel}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            if (!isDelete && log.newCustomerId != null) {
                                Text(
                                    text = "${s.auditNewLabel}: ${log.newCustomerId} • ${log.newCustomerName.orEmpty()} • ${DateUtils.formatMoney(log.newAmountMinor ?: 0L, s.language, true)} • ${s.prevPaidShort}: ${if (log.newPreviousPaymentPaid == true) s.yesLabel else s.noLabel}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = StatusPaid,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }
                }
            }
        }

        // Expense Edit & Delete Audit History Viewer
        Surface(
            color = MaterialTheme.colorScheme.surface,
            shape = RoundedCornerShape(16.dp),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Rounded.History, contentDescription = null, tint = StatusOverdue)
                        Text(s.expenseAuditTitle, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    }
                    Surface(color = StatusOverdue.copy(alpha = 0.12f), shape = RoundedCornerShape(8.dp)) {
                        Text(
                            text = DateUtils.formatNumber(expenseAuditLogs.size, s.language),
                            color = StatusOverdue,
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.sp,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                        )
                    }
                }

                if (expenseAuditLogs.isEmpty()) {
                    Text(
                        text = s.auditEmpty,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    expenseAuditLogs.take(50).forEachIndexed { idx, log ->
                        if (idx > 0) HorizontalDivider()
                        val isDelete = log.actionType == "DELETE"
                        val badgeColor = if (isDelete) StatusOverdue else StatusPartial
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp),
                            verticalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Surface(color = badgeColor.copy(alpha = 0.14f), shape = RoundedCornerShape(6.dp)) {
                                    Text(
                                        text = if (isDelete) s.auditDeleteLabel else s.auditEditLabel,
                                        color = badgeColor,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                    )
                                }
                                Text(
                                    text = DateUtils.formatTimestamp(log.changedAtMillis, s.language),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Text(
                                text = "${s.auditOldLabel}: ${log.oldCategory} • ${log.oldDescription.ifBlank { "-" }} • ${DateUtils.formatMoney(log.oldAmountMinor, s.language, true)}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            if (!isDelete && log.newCategory != null) {
                                Text(
                                    text = "${s.auditNewLabel}: ${log.newCategory} • ${log.newDescription.orEmpty().ifBlank { "-" }} • ${DateUtils.formatMoney(log.newAmountMinor ?: 0L, s.language, true)}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = StatusPaid,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }
                }
            }
        }

        Spacer(Modifier.height(6.dp))
    }

    if (showPinDialog) {
        SetPinDialog(
            onDismiss = { showPinDialog = false },
            onPinConfirmed = { pin ->
                showPinDialog = false
                onSetPin(pin)
            }
        )
    }

    if (showCustomTimeoutDialog) {
        CustomTimeoutDialog(
            currentMinutes = prefs.autoLockMinutes,
            onDismiss = { showCustomTimeoutDialog = false },
            onConfirmed = { mins ->
                showCustomTimeoutDialog = false
                onSetAutoLockMinutes(mins)
            }
        )
    }
}

@Composable
private fun SetPinDialog(
    onDismiss: () -> Unit,
    onPinConfirmed: (String) -> Unit
) {
    val s = LocalAppStrings.current
    var newPin by remember { mutableStateOf("") }
    var confirmPin by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(s.setPinBtn, fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = newPin,
                    onValueChange = { if (it.length <= 6 && it.all(Char::isDigit)) { newPin = it; error = null } },
                    label = { Text(s.newPinLabel) },
                    singleLine = true,
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = confirmPin,
                    onValueChange = { if (it.length <= 6 && it.all(Char::isDigit)) { confirmPin = it; error = null } },
                    label = { Text(s.confirmPinLabel) },
                    singleLine = true,
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                    modifier = Modifier.fillMaxWidth()
                )
                if (error != null) {
                    Text(error.orEmpty(), color = StatusOverdue, style = MaterialTheme.typography.bodySmall)
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    when {
                        newPin.length !in 4..6 -> error = s.pinDigitsError
                        newPin != confirmPin -> error = s.pinMismatchError
                        else -> onPinConfirmed(newPin)
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = RoyalBlue, contentColor = Color.White)
            ) { Text(s.save, fontWeight = FontWeight.Bold) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(s.cancel) } }
    )
}

@Composable
private fun CustomTimeoutDialog(
    currentMinutes: Int,
    onDismiss: () -> Unit,
    onConfirmed: (Int) -> Unit
) {
    val s = LocalAppStrings.current
    var text by remember { mutableStateOf(currentMinutes.toString()) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(s.autoLockTimeoutLabel, fontWeight = FontWeight.Bold) },
        text = {
            OutlinedTextField(
                value = text,
                onValueChange = { if (it.all(Char::isDigit) && it.length <= 4) text = it },
                label = { Text(s.customMinutesLabel) },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                modifier = Modifier.fillMaxWidth()
            )
        },
        confirmButton = {
            Button(
                onClick = {
                    val mins = text.toIntOrNull()?.coerceIn(1, 1440) ?: 10
                    onConfirmed(mins)
                },
                colors = ButtonDefaults.buttonColors(containerColor = RoyalBlue, contentColor = Color.White)
            ) { Text(s.save, fontWeight = FontWeight.Bold) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(s.cancel) } }
    )
}
