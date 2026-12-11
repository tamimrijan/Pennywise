package com.tamimrijan.pennywise.ui.screens

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.Settings as AndroidSettings
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Backup
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.DeleteForever
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Fingerprint
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Pin
import androidx.compose.material.icons.rounded.PhotoCamera
import androidx.compose.material.icons.rounded.PrivacyTip
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.tamimrijan.pennywise.BuildConfig
import com.tamimrijan.pennywise.domain.CustomPaymentMethod
import com.tamimrijan.pennywise.domain.PaymentMethod
import com.tamimrijan.pennywise.domain.SecurityConfig
import com.tamimrijan.pennywise.domain.Settings
import com.tamimrijan.pennywise.domain.ThemeMode
import com.tamimrijan.pennywise.ui.components.FloatingNavSpace
import com.tamimrijan.pennywise.ui.components.IconShape
import com.tamimrijan.pennywise.ui.components.ListRow
import com.tamimrijan.pennywise.ui.components.NoticeCard
import com.tamimrijan.pennywise.ui.components.PageTitle
import com.tamimrijan.pennywise.ui.components.PennywiseLogo
import com.tamimrijan.pennywise.ui.components.Pill
import com.tamimrijan.pennywise.ui.components.PillTabs
import com.tamimrijan.pennywise.ui.components.ScreenPadding
import com.tamimrijan.pennywise.ui.components.SectionLabel
import com.tamimrijan.pennywise.ui.components.SegmentedGroup
import com.tamimrijan.pennywise.ui.theme.LocalStatusColors

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(
    settings: Settings,
    customPaymentMethods: List<CustomPaymentMethod>,
    hasNotificationPermission: Boolean,
    initialTab: Int = 0,
    securityConfig: SecurityConfig = SecurityConfig(),
    biometricAvailable: Boolean = false,
    onUpdateSettings: ((Settings) -> Settings) -> Unit,
    onAddCustomPaymentMethod: (String) -> Unit,
    onDeleteCustomPaymentMethod: (Long) -> Unit,
    onRequestNotificationPermission: () -> Unit,
    onSendTestNotification: () -> Unit,
    onExportBackup: () -> Unit,
    onImportBackup: () -> Unit,
    onClearAllData: () -> Unit,
    onToggleBiometric: (Boolean) -> Unit = {},
    onChangeAppPin: () -> Unit = {},
    onUpdateLockTimeout: (Int) -> Unit = {},
    onLockNow: () -> Unit = {},
    onNotifyMessage: (String) -> Unit = {}
) {
    var tab by remember(initialTab) { mutableIntStateOf(initialTab) } // 0=General, 1=Reminders, 2=Backup, 3=About
    var confirmClear by remember { mutableStateOf(false) }
    var showMitDialog by remember { mutableStateOf(false) }
    var showPrivacyDialog by remember { mutableStateOf(false) }
    var newMethodName by remember { mutableStateOf("") }
    val status = LocalStatusColors.current
    val context = LocalContext.current

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding(),
        contentPadding = PaddingValues(
            start = ScreenPadding,
            end = ScreenPadding,
            top = 8.dp,
            bottom = FloatingNavSpace
        )
    ) {
        item {
            PageTitle(title = "Settings")
            PillTabs(
                tabs = listOf("General", "Alerts", "Backup", "About"),
                selectedIndex = tab,
                onSelect = { tab = it }
            )
            Spacer(Modifier.height(16.dp))
        }

        when (tab) {
            0 -> {
                item {
                    SectionLabel("Security")
                    SegmentedGroup {
                        ListRow(
                            title = "Fingerprint unlock",
                            subtitle = if (biometricAvailable) {
                                "Disabling fingerprint still keeps your 4-digit App PIN active"
                            } else {
                                "No fingerprint enrolled on this device"
                            },
                            index = 0,
                            count = 3,
                            leading = {
                                Icon(
                                    Icons.Rounded.Fingerprint,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            },
                            trailing = {
                                Switch(
                                    checked = securityConfig.biometricEnabled && biometricAvailable,
                                    enabled = biometricAvailable,
                                    onCheckedChange = { checked -> onToggleBiometric(checked) }
                                )
                            }
                        )
                        ListRow(
                            title = "Change App PIN",
                            subtitle = "Update your 4-digit Pennywise PIN",
                            index = 1,
                            count = 3,
                            leading = {
                                Icon(
                                    Icons.Rounded.Pin,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            },
                            onClick = onChangeAppPin
                        )
                        ListRow(
                            title = "Lock Pennywise now",
                            subtitle = "Immediately require fingerprint or PIN",
                            index = 2,
                            count = 3,
                            leading = {
                                Icon(
                                    Icons.Rounded.Lock,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            },
                            onClick = onLockNow
                        )
                    }
                    Spacer(Modifier.height(8.dp))
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = MaterialTheme.shapes.large,
                        color = MaterialTheme.colorScheme.surfaceContainer
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = "Auto-lock in background",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                listOf(
                                    0 to "Immediate",
                                    30 to "30 sec",
                                    60 to "1 min",
                                    300 to "5 min"
                                ).forEach { (sec, label) ->
                                    FilterChip(
                                        selected = securityConfig.lockTimeoutSeconds == sec,
                                        onClick = { onUpdateLockTimeout(sec) },
                                        label = { Text(label) }
                                    )
                                }
                            }
                        }
                    }

                    SectionLabel("Currency")
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = MaterialTheme.shapes.large,
                        color = MaterialTheme.colorScheme.surfaceContainer
                    ) {
                        FlowRow(
                            modifier = Modifier.padding(16.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            listOf("৳" to "BDT (৳)", "$" to "USD ($)", "€" to "EUR (€)", "£" to "GBP (£)", "₹" to "INR (₹)").forEach { (sym, label) ->
                                FilterChip(
                                    selected = settings.currencySymbol == sym,
                                    onClick = { onUpdateSettings { it.copy(currencySymbol = sym) } },
                                    label = { Text(label) }
                                )
                            }
                        }
                    }

                    SectionLabel("Appearance")
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = MaterialTheme.shapes.large,
                        color = MaterialTheme.colorScheme.surfaceContainer
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Text(
                                text = "Theme",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            PillTabs(
                                tabs = ThemeMode.entries.map { it.label },
                                selectedIndex = ThemeMode.entries.indexOf(settings.themeMode).coerceAtLeast(0),
                                onSelect = { idx ->
                                    onUpdateSettings { it.copy(themeMode = ThemeMode.entries[idx]) }
                                }
                            )
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    SegmentedGroup {
                        ListRow(
                            title = "Dynamic color",
                            subtitle = "Match wallpaper palette on Android 12+",
                            index = 0,
                            count = 1,
                            trailing = {
                                Switch(
                                    checked = settings.dynamicColor,
                                    onCheckedChange = { checked ->
                                        onUpdateSettings { it.copy(dynamicColor = checked) }
                                    }
                                )
                            }
                        )
                    }

                    SectionLabel("Default payment method")
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = MaterialTheme.shapes.large,
                        color = MaterialTheme.colorScheme.surfaceContainer
                    ) {
                        FlowRow(
                            modifier = Modifier.padding(16.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            PaymentMethod.entries.forEach { pm ->
                                FilterChip(
                                    selected = settings.defaultPaymentMethod == pm,
                                    onClick = { onUpdateSettings { it.copy(defaultPaymentMethod = pm) } },
                                    label = { Text(pm.label) }
                                )
                            }
                        }
                    }

                    SectionLabel("Custom payment methods")
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = MaterialTheme.shapes.large,
                        color = MaterialTheme.colorScheme.surfaceContainer
                    ) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                OutlinedTextField(
                                    value = newMethodName,
                                    onValueChange = { newMethodName = it },
                                    label = { Text("Add method") },
                                    placeholder = { Text("e.g. Upay, DBBL Savings") },
                                    singleLine = true,
                                    modifier = Modifier.weight(1f),
                                    shape = MaterialTheme.shapes.medium
                                )
                                Button(
                                    onClick = {
                                        if (newMethodName.isNotBlank()) {
                                            onAddCustomPaymentMethod(newMethodName.trim())
                                            newMethodName = ""
                                        }
                                    },
                                    shapes = ButtonDefaults.shapes()
                                ) {
                                    Text("Add")
                                }
                            }
                            if (customPaymentMethods.isNotEmpty()) {
                                customPaymentMethods.forEach { cm ->
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = cm.name,
                                            style = MaterialTheme.typography.bodyLarge,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            modifier = Modifier.weight(1f)
                                        )
                                        IconButton(onClick = { onDeleteCustomPaymentMethod(cm.id) }) {
                                            Icon(
                                                Icons.Rounded.DeleteOutline,
                                                contentDescription = "Remove ${cm.name}",
                                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            1 -> {
                item {
                    if (!hasNotificationPermission) {
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = MaterialTheme.shapes.large,
                            color = status.warningContainer
                        ) {
                            Column(
                                modifier = Modifier.padding(18.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        Icons.Rounded.NotificationsActive,
                                        contentDescription = null,
                                        tint = status.onWarningContainer,
                                        modifier = Modifier.size(22.dp)
                                    )
                                    Spacer(Modifier.width(10.dp))
                                    Text(
                                        text = "Notifications are off",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = status.onWarningContainer
                                    )
                                }
                                Text(
                                    text = "Enable notifications so Pennywise can alert you before repayment deadlines, recurring bills, and monthly budget limits.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = status.onWarningContainer.copy(alpha = 0.9f)
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Button(
                                        onClick = onRequestNotificationPermission,
                                        shapes = ButtonDefaults.shapes()
                                    ) {
                                        Text("Allow")
                                    }
                                    OutlinedButton(
                                        onClick = { openAppNotificationSettings(context, onNotifyMessage) },
                                        shapes = ButtonDefaults.shapes()
                                    ) {
                                        Text("App Settings")
                                    }
                                }
                            }
                        }
                        Spacer(Modifier.height(14.dp))
                    }

                    SegmentedGroup {
                        ListRow(
                            title = "Repayment reminders",
                            subtitle = "Daily check for upcoming lending & borrowing deadlines",
                            index = 0,
                            count = 4,
                            trailing = {
                                Switch(
                                    checked = settings.remindersEnabled,
                                    onCheckedChange = { enabled ->
                                        onUpdateSettings { it.copy(remindersEnabled = enabled) }
                                    }
                                )
                            }
                        )
                        ListRow(
                            title = "Overdue notifications",
                            subtitle = "Alert when a due date passes with an unpaid balance",
                            index = 1,
                            count = 4,
                            trailing = {
                                Switch(
                                    checked = settings.overdueRemindersEnabled,
                                    onCheckedChange = { enabled ->
                                        onUpdateSettings { it.copy(overdueRemindersEnabled = enabled) }
                                    }
                                )
                            }
                        )
                        ListRow(
                            title = "Budget limit alerts",
                            subtitle = "Notify when monthly spending hits 80% or exceeds a budget",
                            index = 2,
                            count = 4,
                            trailing = {
                                Switch(
                                    checked = settings.budgetAlertsEnabled,
                                    onCheckedChange = { enabled ->
                                        onUpdateSettings { it.copy(budgetAlertsEnabled = enabled) }
                                    }
                                )
                            }
                        )
                        ListRow(
                            title = "Recurring transaction alerts",
                            subtitle = "Remind before scheduled bills, rent, and salary dates",
                            index = 3,
                            count = 4,
                            trailing = {
                                Switch(
                                    checked = settings.recurringRemindersEnabled,
                                    onCheckedChange = { enabled ->
                                        onUpdateSettings { it.copy(recurringRemindersEnabled = enabled) }
                                    }
                                )
                            }
                        )
                    }

                    SectionLabel("Default reminder schedule")
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = MaterialTheme.shapes.large,
                        color = MaterialTheme.colorScheme.surfaceContainer
                    ) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text(
                                text = "Choose how many days before a repayment deadline to notify you by default.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                listOf(1, 3, 5, 7, 14).forEach { days ->
                                    val active = days in settings.defaultReminderDays
                                    FilterChip(
                                        selected = active,
                                        onClick = {
                                            onUpdateSettings { s ->
                                                val next = if (active) s.defaultReminderDays - days else s.defaultReminderDays + days
                                                s.copy(defaultReminderDays = next.ifEmpty { listOf(1) })
                                            }
                                        },
                                        label = { Text("$days day${if (days == 1) "" else "s"} before") }
                                    )
                                }
                            }
                        }
                    }

                    SectionLabel("Reminder time")
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = MaterialTheme.shapes.large,
                        color = MaterialTheme.colorScheme.surfaceContainer
                    ) {
                        FlowRow(
                            modifier = Modifier.padding(16.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            listOf(8 to "8:00 AM", 9 to "9:00 AM", 12 to "12:00 PM", 18 to "6:00 PM", 20 to "8:00 PM").forEach { (hr, label) ->
                                FilterChip(
                                    selected = settings.reminderHour == hr,
                                    onClick = { onUpdateSettings { it.copy(reminderHour = hr, reminderMinute = 0) } },
                                    label = { Text(label) }
                                )
                            }
                        }
                    }

                    Spacer(Modifier.height(16.dp))
                    FilledTonalButton(
                        onClick = onSendTestNotification,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp),
                        shapes = ButtonDefaults.shapes()
                    ) {
                        Icon(Icons.Rounded.NotificationsActive, contentDescription = null, modifier = Modifier.size(20.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Send test reminder")
                    }
                }
            }

            2 -> {
                item {
                    SectionLabel("Offline backup & restore")
                    SegmentedGroup {
                        ListRow(
                            title = "Export JSON backup",
                            subtitle = "Save all transactions, lending records, budgets & settings to a local file",
                            index = 0,
                            count = 2,
                            leading = {
                                IconShape(
                                    polygon = MaterialShapes.Cookie6Sided,
                                    containerColor = MaterialTheme.colorScheme.primaryContainer
                                ) {
                                    Icon(Icons.Rounded.Backup, contentDescription = null, tint = MaterialTheme.colorScheme.onPrimaryContainer)
                                }
                            },
                            onClick = onExportBackup
                        )
                        ListRow(
                            title = "Restore from backup",
                            subtitle = "Replace local data with a previously exported Pennywise JSON file",
                            index = 1,
                            count = 2,
                            leading = {
                                IconShape(
                                    polygon = MaterialShapes.Cookie6Sided,
                                    containerColor = MaterialTheme.colorScheme.secondaryContainer
                                ) {
                                    Icon(Icons.Rounded.Restore, contentDescription = null, tint = MaterialTheme.colorScheme.onSecondaryContainer)
                                }
                            },
                            onClick = onImportBackup
                        )
                    }

                    SectionLabel("Danger zone")
                    SegmentedGroup {
                        ListRow(
                            title = "Reset all data",
                            subtitle = "Permanently delete all local records on this device",
                            index = 0,
                            count = 1,
                            leading = {
                                IconShape(
                                    polygon = MaterialShapes.Circle,
                                    containerColor = status.negativeContainer
                                ) {
                                    Icon(Icons.Rounded.DeleteForever, contentDescription = null, tint = status.onNegativeContainer)
                                }
                            },
                            onClick = { confirmClear = true }
                        )
                    }
                }
            }

            3 -> {
                // Fully working About Tab with real links & offline dialogs
                item {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 14.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        PennywiseLogo(size = 86.dp, interactive = true)
                        Spacer(Modifier.height(14.dp))
                        Text(
                            text = "Pennywise",
                            style = MaterialTheme.typography.headlineMedium,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = "Version ${BuildConfig.VERSION_NAME}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    SectionLabel("Developer")
                    SegmentedGroup {
                        ListRow(
                            title = "Tamim Ahmed Rijan",
                            subtitle = "Creator & Android developer",
                            index = 0,
                            count = 3,
                            leading = {
                                IconShape(
                                    polygon = MaterialShapes.Cookie9Sided,
                                    containerColor = MaterialTheme.colorScheme.primaryContainer
                                ) {
                                    Text(
                                        text = "TR",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer
                                    )
                                }
                            }
                        )
                        ListRow(
                            title = "GitHub",
                            subtitle = "github.com/tamimrijan",
                            index = 1,
                            count = 3,
                            leading = {
                                IconShape(
                                    polygon = MaterialShapes.Cookie6Sided,
                                    containerColor = MaterialTheme.colorScheme.secondaryContainer
                                ) {
                                    Icon(
                                        Icons.Rounded.Code,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onSecondaryContainer,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            },
                            trailing = {
                                Icon(
                                    Icons.AutoMirrored.Rounded.OpenInNew,
                                    contentDescription = "Open GitHub",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(18.dp)
                                )
                            },
                            onClick = { openExternalUrl(context, "https://github.com/tamimrijan", onNotifyMessage) }
                        )
                        ListRow(
                            title = "Instagram",
                            subtitle = "@tamim_ahmed_rijan",
                            index = 2,
                            count = 3,
                            leading = {
                                IconShape(
                                    polygon = MaterialShapes.Sunny,
                                    containerColor = MaterialTheme.colorScheme.tertiaryContainer
                                ) {
                                    Icon(
                                        Icons.Rounded.PhotoCamera,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onTertiaryContainer,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            },
                            trailing = {
                                Icon(
                                    Icons.AutoMirrored.Rounded.OpenInNew,
                                    contentDescription = "Open Instagram",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(18.dp)
                                )
                            },
                            onClick = { openExternalUrl(context, "https://instagram.com/tamim_ahmed_rijan", onNotifyMessage) }
                        )
                    }

                    SectionLabel("Acknowledgements")
                    SegmentedGroup {
                        ListRow(
                            title = "Jetpack Compose & Material 3 Expressive",
                            subtitle = "UI toolkit & spring motion physics",
                            index = 0,
                            count = 2,
                            trailing = {
                                Pill(
                                    text = "Apache 2.0",
                                    containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                                    contentColor = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            },
                            onClick = { openExternalUrl(context, "https://developer.android.com/jetpack/compose", onNotifyMessage) }
                        )
                        ListRow(
                            title = "Kotlin Coroutines & AndroidX",
                            subtitle = "Structured concurrency & lifecycle",
                            index = 1,
                            count = 2,
                            trailing = {
                                Pill(
                                    text = "Apache 2.0",
                                    containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                                    contentColor = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            },
                            onClick = { openExternalUrl(context, "https://kotlinlang.org", onNotifyMessage) }
                        )
                    }

                    SectionLabel("Legal & privacy")
                    SegmentedGroup {
                        ListRow(
                            title = "MIT License",
                            subtitle = "Tap to read full license terms",
                            index = 0,
                            count = 2,
                            leading = {
                                IconShape(
                                    polygon = MaterialShapes.Circle,
                                    containerColor = MaterialTheme.colorScheme.surfaceContainerHigh
                                ) {
                                    Icon(
                                        Icons.Rounded.Description,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            },
                            onClick = { showMitDialog = true }
                        )
                        ListRow(
                            title = "Privacy Policy",
                            subtitle = "Zero internet permission • Tap to read details",
                            index = 1,
                            count = 2,
                            leading = {
                                IconShape(
                                    polygon = MaterialShapes.Circle,
                                    containerColor = MaterialTheme.colorScheme.primaryContainer
                                ) {
                                    Icon(
                                        Icons.Rounded.PrivacyTip,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            },
                            onClick = { showPrivacyDialog = true }
                        )
                    }

                    Spacer(Modifier.height(22.dp))
                    Text(
                        text = "© 2026 Tamim Ahmed Rijan",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }
    }

    if (confirmClear) {
        AlertDialog(
            onDismissRequest = { confirmClear = false },
            title = { Text("Reset all local data?") },
            text = { Text("This deletes every transaction, lending record, repayment, recurring rule, and budget on this device. Export a backup first if you want to keep a copy.") },
            confirmButton = {
                Button(
                    onClick = {
                        confirmClear = false
                        onClearAllData()
                    },
                    shapes = ButtonDefaults.shapes()
                ) {
                    Text("Reset")
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmClear = false }) {
                    Text("Cancel")
                }
            }
        )
    }

    if (showMitDialog) {
        AlertDialog(
            onDismissRequest = { showMitDialog = false },
            title = { Text("MIT License") },
            text = {
                Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                    Text(
                        text = """
Copyright (c) 2026 Tamim Ahmed Rijan

Permission is hereby granted, free of charge, to any person obtaining a copy of this software and associated documentation files (the "Software"), to deal in the Software without restriction, including without limitation the rights to use, copy, modify, merge, publish, distribute, sublicense, and/or sell copies of the Software, and to permit persons to whom the Software is furnished to do so, subject to the following conditions:

The above copyright notice and this permission notice shall be included in all copies or substantial portions of the Software.

THE SOFTWARE IS PROVIDED "AS IS", WITHOUT WARRANTY OF ANY KIND, EXPRESS OR IMPLIED, INCLUDING BUT NOT LIMITED TO THE WARRANTIES OF MERCHANTABILITY, FITNESS FOR A PARTICULAR PURPOSE AND NONINFRINGEMENT.
                        """.trimIndent(),
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = { showMitDialog = false }) {
                    Text("Close")
                }
            }
        )
    }

    if (showPrivacyDialog) {
        AlertDialog(
            onDismissRequest = { showPrivacyDialog = false },
            title = { Text("Privacy Policy") },
            text = {
                Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                    Text(
                        text = """
Pennywise is designed to work 100% offline.

• No internet permission: android.permission.INTERNET is not requested. Pennywise cannot transmit your data anywhere.
• Local storage only: All expenses, income, budgets, lending records, and settings stay in your device's private SQLite database.
• Auto Backup disabled: Financial records are never silently uploaded to cloud backup services.
• User-controlled backups: Exported JSON files are only written to locations you choose.
• Notifications (optional): Used strictly for local repayment reminders, recurring bills, and monthly budget limit alerts.
                        """.trimIndent(),
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = { showPrivacyDialog = false }) {
                    Text("Close")
                }
            }
        )
    }
}

private fun openExternalUrl(context: Context, url: String, onNotify: (String) -> Unit) {
    try {
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
    } catch (_: ActivityNotFoundException) {
        onNotify("No browser app found to open $url")
    }
}

private fun openAppNotificationSettings(context: Context, onNotify: (String) -> Unit) {
    try {
        val intent = Intent(AndroidSettings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
            data = Uri.fromParts("package", context.packageName, null)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
    } catch (_: ActivityNotFoundException) {
        onNotify("Could not open Android App Settings")
    }
}
