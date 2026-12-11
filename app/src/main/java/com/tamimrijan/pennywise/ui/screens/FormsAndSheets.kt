package com.tamimrijan.pennywise.ui.screens

import android.Manifest
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CalendarToday
import androidx.compose.material.icons.rounded.Contacts
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SelectableDates
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.tamimrijan.pennywise.data.ContactsHelper
import com.tamimrijan.pennywise.data.DeviceContact
import kotlinx.coroutines.launch
import com.tamimrijan.pennywise.domain.Budget
import com.tamimrijan.pennywise.domain.CustomPaymentMethod
import com.tamimrijan.pennywise.domain.DebtComputedState
import com.tamimrijan.pennywise.domain.DebtDirection
import com.tamimrijan.pennywise.domain.DebtRecord
import com.tamimrijan.pennywise.domain.DebtRepayment
import com.tamimrijan.pennywise.domain.ExpenseCategory
import com.tamimrijan.pennywise.domain.IncomeCategory
import com.tamimrijan.pennywise.domain.MoneyFormat
import com.tamimrijan.pennywise.domain.PaymentMethod
import com.tamimrijan.pennywise.domain.PaymentMethodRegistry
import com.tamimrijan.pennywise.domain.Person
import com.tamimrijan.pennywise.domain.RecurringFrequency
import com.tamimrijan.pennywise.domain.RecurringRule
import com.tamimrijan.pennywise.domain.Settings
import com.tamimrijan.pennywise.domain.Transaction
import com.tamimrijan.pennywise.domain.TransactionType
import com.tamimrijan.pennywise.ui.components.PennywiseIcons
import com.tamimrijan.pennywise.ui.components.PillTabs
import com.tamimrijan.pennywise.ui.components.rememberAnimationsEnabled
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId

@Composable
fun TransactionEditorSheet(
    initialType: TransactionType,
    editing: Transaction?,
    settings: Settings,
    customPaymentMethods: List<CustomPaymentMethod> = emptyList(),
    initialEpochDay: Long? = null,
    onAddCustomPaymentMethod: ((String) -> Unit)? = null,
    onDismiss: () -> Unit,
    onSave: (Transaction) -> Unit,
    onDelete: ((Long) -> Unit)? = null
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var type by remember { mutableStateOf(editing?.type ?: initialType) }
    var amountText by remember {
        mutableStateOf(editing?.let { formatEditableAmount(it.amountMinor) } ?: "")
    }
    var categoryKey by remember {
        mutableStateOf(
            editing?.categoryKey ?: if (type == TransactionType.EXPENSE) {
                settings.lastExpenseCategoryKey
            } else {
                settings.lastIncomeCategoryKey
            }
        )
    }
    var methodKey by remember {
        mutableStateOf(editing?.paymentMethodKey ?: settings.lastPaymentMethodKey.ifBlank { settings.defaultPaymentMethod.key })
    }
    var showAddCustomMethod by remember { mutableStateOf(false) }
    var newCustomMethodName by remember { mutableStateOf("") }
    var dateEpochDay by remember {
        mutableLongStateOf(
            editing?.let { MoneyFormat.toLocalDate(it.timestampMillis).toEpochDay() }
                ?: initialEpochDay
                ?: LocalDate.now().toEpochDay()
        )
    }
    val initialTime = remember(editing) {
        if (editing != null) {
            Instant.ofEpochMilli(editing.timestampMillis).atZone(ZoneId.systemDefault()).toLocalTime()
        } else {
            LocalTime.now()
        }
    }
    var timeHour by remember { mutableIntStateOf(initialTime.hour) }
    var timeMinute by remember { mutableIntStateOf(initialTime.minute) }
    var description by remember { mutableStateOf(editing?.description ?: "") }
    var showDetails by remember { mutableStateOf(editing != null || initialEpochDay != null) }
    var errorText by remember { mutableStateOf<String?>(null) }

    val allMethods = remember(customPaymentMethods) {
        PaymentMethodRegistry.allOptions(customPaymentMethods)
    }

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .navigationBarsPadding()
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            SheetHeader(
                title = if (editing != null) "Edit ${type.label.lowercase()}" else "Add ${type.label.lowercase()}",
                onDelete = if (editing != null && onDelete != null) {
                    {
                        onDelete(editing.id)
                        onDismiss()
                    }
                } else null
            )

            PillTabs(
                tabs = listOf("Expense", "Income"),
                selectedIndex = if (type == TransactionType.EXPENSE) 0 else 1,
                onSelect = { idx ->
                    val nextType = if (idx == 0) TransactionType.EXPENSE else TransactionType.INCOME
                    if (nextType != type) {
                        type = nextType
                        categoryKey = if (nextType == TransactionType.EXPENSE) {
                            ExpenseCategory.FOOD.key
                        } else {
                            IncomeCategory.SALARY.key
                        }
                    }
                }
            )

            AmountInputCard(
                currencySymbol = settings.currencySymbol,
                value = amountText,
                onValueChange = {
                    amountText = it
                    errorText = null
                },
                errorText = errorText
            )

            // Quick 1-tap presets for daily expenses (single clean scrollable row)
            if (type == TransactionType.EXPENSE && editing == null) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf(
                        "Breakfast" to ExpenseCategory.FOOD.key,
                        "Lunch" to ExpenseCategory.FOOD.key,
                        "Dinner" to ExpenseCategory.FOOD.key,
                        "Tea" to ExpenseCategory.FOOD.key,
                        "Snacks" to ExpenseCategory.FOOD.key,
                        "Transport" to ExpenseCategory.TRANSPORTATION.key,
                        "Shopping" to ExpenseCategory.SHOPPING.key,
                        "Mobile Recharge" to ExpenseCategory.MOBILE_RECHARGE.key,
                        "Internet Bill" to ExpenseCategory.MOBILE_RECHARGE.key
                    ).forEach { (presetLabel, presetCat) ->
                        TonalSelectPill(
                            label = presetLabel,
                            selected = description == presetLabel,
                            onClick = {
                                description = presetLabel
                                categoryKey = presetCat
                            }
                        )
                    }
                }
            }

            FormLabel("Category")
            CategoryTileRow(
                type = type,
                selectedKey = categoryKey,
                onSelect = { categoryKey = it }
            )

            FormLabel("Payment method")
            PaymentMethodPillRow(
                methods = allMethods,
                selectedKey = methodKey,
                onSelect = { methodKey = it },
                showAddButton = onAddCustomPaymentMethod != null,
                onAddClick = { showAddCustomMethod = !showAddCustomMethod }
            )

            AnimatedVisibility(visible = showAddCustomMethod && onAddCustomPaymentMethod != null) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = newCustomMethodName,
                        onValueChange = { newCustomMethodName = it },
                        placeholder = { Text("Upay, DBBL Savings...") },
                        singleLine = true,
                        modifier = Modifier.weight(1f),
                        shape = MaterialTheme.shapes.medium
                    )
                    Button(
                        onClick = {
                            val clean = newCustomMethodName.trim()
                            if (clean.isNotEmpty()) {
                                onAddCustomPaymentMethod?.invoke(clean)
                                methodKey = "CUSTOM:$clean"
                                newCustomMethodName = ""
                                showAddCustomMethod = false
                            }
                        },
                        shapes = ButtonDefaults.shapes()
                    ) { Text("Add") }
                }
            }

            // Collapsible Date, Time & Note so quick expense entry takes seconds
            val detailsChevron by animateFloatAsState(
                targetValue = if (showDetails) 180f else 0f,
                animationSpec = MaterialTheme.motionScheme.fastSpatialSpec(),
                label = "txDetailsChevron"
            )
            val todayDay = LocalDate.now().toEpochDay()
            val summaryText = buildString {
                append(MoneyFormat.formatRelativeDayHeader(dateEpochDay, todayDay))
                append(", ")
                append(
                    MoneyFormat.formatTimestampTime(
                        MoneyFormat.toEpochMillis(LocalDate.now(), timeHour.coerceIn(0, 23), timeMinute.coerceIn(0, 59))
                    )
                )
                if (description.isNotBlank()) {
                    append(" • ")
                    append(description)
                }
            }
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = MaterialTheme.shapes.medium,
                color = MaterialTheme.colorScheme.surfaceContainer,
                onClick = { showDetails = !showDetails }
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 13.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        Icons.Rounded.CalendarToday,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(10.dp))
                    Text(
                        text = summaryText,
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Icon(
                        Icons.Rounded.ExpandMore,
                        contentDescription = "Details",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.rotate(detailsChevron)
                    )
                }
            }

            AnimatedVisibility(visible = showDetails) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    CompactDateTimeSelector(
                        dateEpochDay = dateEpochDay,
                        onDateChange = { dateEpochDay = it },
                        hour = timeHour,
                        minute = timeMinute,
                        onTimeChange = { h, m ->
                            timeHour = h
                            timeMinute = m
                        }
                    )

                    OutlinedTextField(
                        value = description,
                        onValueChange = { description = it },
                        placeholder = { Text("Add note") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                        shape = MaterialTheme.shapes.medium
                    )
                }
            }

            Button(
                onClick = {
                    val minor = MoneyFormat.parseToMinor(amountText)
                    if (minor == null || minor <= 0L) {
                        errorText = "Enter an amount"
                        return@Button
                    }
                    val ts = MoneyFormat.toEpochMillis(
                        date = LocalDate.ofEpochDay(dateEpochDay),
                        hour = timeHour,
                        minute = timeMinute
                    )
                    onSave(
                        Transaction(
                            id = editing?.id ?: 0L,
                            type = type,
                            amountMinor = minor,
                            categoryKey = categoryKey,
                            paymentMethod = PaymentMethod.fromKey(methodKey),
                            timestampMillis = ts,
                            description = description.trim(),
                            recurringRuleId = editing?.recurringRuleId,
                            paymentMethodKey = methodKey
                        )
                    )
                    onDismiss()
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp),
                shapes = ButtonDefaults.shapes()
            ) {
                Text("Save", style = MaterialTheme.typography.titleSmall)
            }
        }
    }
}

@Composable
fun DebtEditorSheet(
    initialDirection: DebtDirection,
    people: List<Person>,
    preselectedPersonId: Long?,
    editing: DebtRecord? = null,
    settings: Settings,
    onDismiss: () -> Unit,
    onSave: (Long?, String, String, DebtRecord) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var direction by remember { mutableStateOf(editing?.direction ?: initialDirection) }
    var selectedPersonId by remember { mutableStateOf(editing?.personId ?: preselectedPersonId) }
    var newPersonName by remember { mutableStateOf("") }
    var newPersonPhone by remember { mutableStateOf("") }
    var amountText by remember { mutableStateOf(editing?.let { formatEditableAmount(it.principalMinor) } ?: "") }
    var methodKey by remember { mutableStateOf(editing?.paymentMethodKey ?: settings.defaultPaymentMethod.key) }
    var dateEpochDay by remember { mutableLongStateOf(editing?.dateEpochDay ?: LocalDate.now().toEpochDay()) }
    var hasDueDate by remember { mutableStateOf(if (editing != null) editing.dueDateEpochDay != null else true) }
    var dueDateEpochDay by remember {
        mutableLongStateOf(editing?.dueDateEpochDay ?: LocalDate.now().plusDays(14).toEpochDay())
    }
    var reminderDays by remember {
        mutableStateOf((editing?.reminderDaysBefore ?: settings.defaultReminderDays).toSet())
    }
    var customDayText by remember { mutableStateOf("") }
    var notes by remember { mutableStateOf(editing?.notes ?: "") }
    var showMoreOptions by remember { mutableStateOf(editing != null) }
    var errorText by remember { mutableStateOf<String?>(null) }

    val builtInMethods = remember { PaymentMethod.entries.map { it.key to it.label } }

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .navigationBarsPadding()
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            SheetHeader(
                title = when {
                    editing != null -> "Edit ${direction.label.lowercase()} record"
                    direction == DebtDirection.LENT -> "Lend money"
                    else -> "Borrow money"
                }
            )

            PillTabs(
                tabs = listOf("I Lent", "I Borrowed"),
                selectedIndex = if (direction == DebtDirection.LENT) 0 else 1,
                onSelect = { idx ->
                    direction = if (idx == 0) DebtDirection.LENT else DebtDirection.BORROWED
                }
            )

            AmountInputCard(
                currencySymbol = settings.currencySymbol,
                value = amountText,
                onValueChange = {
                    amountText = it
                    errorText = null
                },
                errorText = errorText
            )

            FormLabel("Person")
            if (people.isNotEmpty()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (editing == null) {
                        TonalSelectPill(
                            label = "+ New",
                            selected = selectedPersonId == null,
                            onClick = { selectedPersonId = null }
                        )
                    }
                    people.forEach { p ->
                        TonalSelectPill(
                            label = p.name,
                            selected = selectedPersonId == p.id,
                            onClick = { selectedPersonId = p.id }
                        )
                    }
                }
            }

            if (selectedPersonId == null) {
                val context = LocalContext.current
                val scope = rememberCoroutineScope()
                var hasContactsPerm by remember {
                    mutableStateOf(ContactsHelper.hasReadContactsPermission(context))
                }
                var pendingLaunchPicker by remember { mutableStateOf(false) }
                var showContactRationale by remember { mutableStateOf(false) }
                var suggestions by remember { mutableStateOf<List<DeviceContact>>(emptyList()) }
                var suppressSuggestions by remember { mutableStateOf(false) }

                val pickContactLauncher = rememberLauncherForActivityResult(
                    ActivityResultContracts.PickContact()
                ) { uri ->
                    if (uri != null) {
                        scope.launch {
                            val picked = ContactsHelper.resolvePickedContact(context, uri)
                            if (picked != null) {
                                suppressSuggestions = true
                                newPersonName = picked.name
                                if (picked.phone.isNotBlank()) newPersonPhone = picked.phone
                                suggestions = emptyList()
                            }
                        }
                    }
                }

                val contactsPermLauncher = rememberLauncherForActivityResult(
                    ActivityResultContracts.RequestPermission()
                ) { granted ->
                    hasContactsPerm = granted || ContactsHelper.hasReadContactsPermission(context)
                    showContactRationale = false
                    if (hasContactsPerm && pendingLaunchPicker) {
                        pendingLaunchPicker = false
                        pickContactLauncher.launch(null)
                    } else {
                        pendingLaunchPicker = false
                    }
                }

                LaunchedEffect(newPersonName, hasContactsPerm, suppressSuggestions) {
                    if (suppressSuggestions) {
                        suggestions = emptyList()
                    } else if (hasContactsPerm && newPersonName.trim().isNotEmpty()) {
                        suggestions = ContactsHelper.searchContacts(context, newPersonName)
                    } else {
                        suggestions = emptyList()
                    }
                }

                OutlinedTextField(
                    value = newPersonName,
                    onValueChange = {
                        suppressSuggestions = false
                        newPersonName = it
                        errorText = null
                    },
                    placeholder = { Text("Name") },
                    singleLine = true,
                    trailingIcon = {
                        IconButton(
                            onClick = {
                                if (hasContactsPerm) {
                                    pickContactLauncher.launch(null)
                                } else {
                                    pendingLaunchPicker = true
                                    showContactRationale = true
                                }
                            }
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Contacts,
                                contentDescription = "Pick from contacts",
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                    },
                    modifier = Modifier.fillMaxWidth(),
                    shape = MaterialTheme.shapes.medium
                )

                // On-device contact suggestions dropdown
                AnimatedVisibility(visible = suggestions.isNotEmpty()) {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = MaterialTheme.shapes.medium,
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        tonalElevation = 3.dp
                    ) {
                        Column {
                            suggestions.forEachIndexed { idx, contact ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable {
                                            suppressSuggestions = true
                                            newPersonName = contact.name
                                            if (contact.phone.isNotBlank()) {
                                                newPersonPhone = contact.phone
                                            }
                                            suggestions = emptyList()
                                        }
                                        .padding(horizontal = 14.dp, vertical = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        Icons.Rounded.Person,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(Modifier.width(10.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = contact.name,
                                            style = MaterialTheme.typography.titleSmall,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        if (contact.phone.isNotBlank()) {
                                            Text(
                                                text = contact.phone,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                maxLines = 1
                                            )
                                        }
                                    }
                                }
                                if (idx < suggestions.lastIndex) {
                                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f))
                                }
                            }
                        }
                    }
                }

                // Inline permission explanation when user activates contacts
                AnimatedVisibility(visible = showContactRationale && !hasContactsPerm) {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = MaterialTheme.shapes.medium,
                        color = MaterialTheme.colorScheme.secondaryContainer
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Contacts stay on your phone to autofill name & number.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                                modifier = Modifier.weight(1f)
                            )
                            Spacer(Modifier.width(8.dp))
                            TextButton(
                                onClick = {
                                    contactsPermLauncher.launch(Manifest.permission.READ_CONTACTS)
                                }
                            ) {
                                Text("Allow")
                            }
                        }
                    }
                }
            }

            FormLabel("Payment method")
            PaymentMethodPillRow(
                methods = builtInMethods,
                selectedKey = methodKey,
                onSelect = { methodKey = it }
            )

            // Primary Lending / Borrowing Date with native Material 3 DatePicker
            FormLabel(if (direction == DebtDirection.LENT) "Lending date" else "Borrowing date")
            CompactDateAdjustRow(
                label = MoneyFormat.formatDate(dateEpochDay),
                epochDay = dateEpochDay,
                pickerTitle = if (direction == DebtDirection.LENT) "Select lending date" else "Select borrowing date",
                onChange = { nextDate ->
                    dateEpochDay = nextDate
                    if (hasDueDate && dueDateEpochDay < nextDate) {
                        dueDateEpochDay = nextDate
                    }
                }
            )

            // Primary Expected Repayment Date with native Material 3 DatePicker + optional shortcuts
            FormLabel("Expected repayment date")
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                TonalSelectPill(
                    label = "+7 days",
                    selected = hasDueDate && dueDateEpochDay == dateEpochDay + 7,
                    onClick = { hasDueDate = true; dueDateEpochDay = dateEpochDay + 7 }
                )
                TonalSelectPill(
                    label = "+14 days",
                    selected = hasDueDate && dueDateEpochDay == dateEpochDay + 14,
                    onClick = { hasDueDate = true; dueDateEpochDay = dateEpochDay + 14 }
                )
                TonalSelectPill(
                    label = "+30 days",
                    selected = hasDueDate && dueDateEpochDay == dateEpochDay + 30,
                    onClick = { hasDueDate = true; dueDateEpochDay = dateEpochDay + 30 }
                )
                TonalSelectPill(
                    label = "No date",
                    selected = !hasDueDate,
                    onClick = { hasDueDate = false }
                )
            }
            if (hasDueDate) {
                CompactDateAdjustRow(
                    label = MoneyFormat.formatDate(dueDateEpochDay),
                    epochDay = dueDateEpochDay,
                    minEpochDay = dateEpochDay,
                    pickerTitle = "Select repayment date",
                    onChange = { nextDue ->
                        dueDateEpochDay = maxOf(nextDue, dateEpochDay)
                    }
                )
            }

            // Expandable optional details so primary form stays clean
            val chevronAngle by animateFloatAsState(
                targetValue = if (showMoreOptions) 180f else 0f,
                animationSpec = MaterialTheme.motionScheme.fastSpatialSpec(),
                label = "moreOptionsChevron"
            )
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = MaterialTheme.shapes.medium,
                color = MaterialTheme.colorScheme.surfaceContainer,
                onClick = { showMoreOptions = !showMoreOptions }
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "More options",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.weight(1f)
                    )
                    Text(
                        text = "Phone, reminders, note",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.width(6.dp))
                    Icon(
                        imageVector = Icons.Rounded.ExpandMore,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.rotate(chevronAngle)
                    )
                }
            }

            AnimatedVisibility(visible = showMoreOptions) {
                Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    if (selectedPersonId == null) {
                        OutlinedTextField(
                            value = newPersonPhone,
                            onValueChange = { newPersonPhone = it },
                            placeholder = { Text("Phone number") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                            shape = MaterialTheme.shapes.medium
                        )
                    }

                    if (hasDueDate) {
                        FormLabel("Remind before due date")
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            listOf(1, 3, 7).forEach { d ->
                                val active = d in reminderDays
                                TonalSelectPill(
                                    label = "${d}d before",
                                    selected = active,
                                    onClick = {
                                        reminderDays = if (active) reminderDays - d else reminderDays + d
                                    }
                                )
                            }
                        }
                        OutlinedTextField(
                            value = customDayText,
                            onValueChange = { customDayText = it.filter(Char::isDigit).take(2) },
                            placeholder = { Text("Custom days before (e.g. 5)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                            shape = MaterialTheme.shapes.medium
                        )
                    }

                    OutlinedTextField(
                        value = notes,
                        onValueChange = { notes = it },
                        placeholder = { Text("Note") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                        shape = MaterialTheme.shapes.medium
                    )
                }
            }

            Button(
                onClick = {
                    if (selectedPersonId == null && newPersonName.isBlank()) {
                        errorText = "Enter a name"
                        return@Button
                    }
                    val minor = MoneyFormat.parseToMinor(amountText)
                    if (minor == null || minor <= 0L) {
                        errorText = "Enter an amount"
                        return@Button
                    }
                    if (hasDueDate && dueDateEpochDay < dateEpochDay) {
                        errorText = "Repayment date cannot be earlier than transaction date"
                        return@Button
                    }
                    val customDay = customDayText.toIntOrNull()?.takeIf { it > 0 }
                    val finalDays = (reminderDays + listOfNotNull(customDay)).sortedDescending()
                    onSave(
                        selectedPersonId,
                        newPersonName.trim(),
                        newPersonPhone.trim(),
                        DebtRecord(
                            id = editing?.id ?: 0L,
                            personId = selectedPersonId ?: 0L,
                            direction = direction,
                            principalMinor = minor,
                            paymentMethod = PaymentMethod.fromKey(methodKey),
                            dateEpochDay = dateEpochDay,
                            dueDateEpochDay = if (hasDueDate) dueDateEpochDay else null,
                            reminderDaysBefore = finalDays,
                            notes = notes.trim(),
                            createdAtMillis = editing?.createdAtMillis ?: System.currentTimeMillis(),
                            paymentMethodKey = methodKey
                        )
                    )
                    onDismiss()
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp),
                shapes = ButtonDefaults.shapes()
            ) {
                Text("Save", style = MaterialTheme.typography.titleSmall)
            }
        }
    }
}

@Composable
fun RepaymentSheet(
    debt: DebtComputedState,
    settings: Settings,
    onDismiss: () -> Unit,
    onSave: (DebtRepayment) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var amountText by remember { mutableStateOf(formatEditableAmount(debt.remainingMinor)) }
    var methodKey by remember { mutableStateOf(debt.record.paymentMethodKey) }
    var dateEpochDay by remember { mutableLongStateOf(LocalDate.now().toEpochDay()) }
    var note by remember { mutableStateOf("") }
    var errorText by remember { mutableStateOf<String?>(null) }
    val builtInMethods = remember { PaymentMethod.entries.map { it.key to it.label } }

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .navigationBarsPadding()
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            SheetHeader(title = "Record repayment")
            Text(
                text = "${debt.personName} • Remaining ${MoneyFormat.format(debt.remainingMinor, settings.currencySymbol)}",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            AmountInputCard(
                currencySymbol = settings.currencySymbol,
                value = amountText,
                onValueChange = { amountText = it; errorText = null },
                errorText = errorText
            )

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                TonalSelectPill(
                    label = "Full",
                    selected = amountText == formatEditableAmount(debt.remainingMinor),
                    onClick = { amountText = formatEditableAmount(debt.remainingMinor) }
                )
                if (debt.remainingMinor >= 200L) {
                    val half = debt.remainingMinor / 2L
                    TonalSelectPill(
                        label = "Half (${MoneyFormat.format(half, settings.currencySymbol)})",
                        selected = amountText == formatEditableAmount(half),
                        onClick = { amountText = formatEditableAmount(half) }
                    )
                }
            }

            FormLabel("Payment method")
            PaymentMethodPillRow(
                methods = builtInMethods,
                selectedKey = methodKey,
                onSelect = { methodKey = it }
            )

            CompactDateAdjustRow(
                label = "Date: ${MoneyFormat.formatDate(dateEpochDay)}",
                epochDay = dateEpochDay,
                onChange = { dateEpochDay = it }
            )

            OutlinedTextField(
                value = note,
                onValueChange = { note = it },
                placeholder = { Text("Add note") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
                shape = MaterialTheme.shapes.medium
            )

            Button(
                onClick = {
                    val minor = MoneyFormat.parseToMinor(amountText)
                    if (minor == null || minor <= 0L) {
                        errorText = "Enter an amount"
                        return@Button
                    }
                    onSave(
                        DebtRepayment(
                            debtId = debt.record.id,
                            amountMinor = minor,
                            paymentMethod = PaymentMethod.fromKey(methodKey),
                            dateEpochDay = dateEpochDay,
                            note = note.trim(),
                            paymentMethodKey = methodKey
                        )
                    )
                    onDismiss()
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp),
                shapes = ButtonDefaults.shapes()
            ) {
                Text("Save repayment", style = MaterialTheme.typography.titleSmall)
            }
        }
    }
}

@Composable
fun PersonEditorSheet(
    editing: Person?,
    onDismiss: () -> Unit,
    onSave: (Person) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var name by remember { mutableStateOf(editing?.name ?: "") }
    var phone by remember { mutableStateOf(editing?.phone ?: "") }
    var notes by remember { mutableStateOf(editing?.notes ?: "") }
    var errorText by remember { mutableStateOf<String?>(null) }

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .navigationBarsPadding()
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            SheetHeader(title = if (editing != null) "Edit contact" else "Add person")
            OutlinedTextField(
                value = name,
                onValueChange = { name = it; errorText = null },
                placeholder = { Text("Name") },
                singleLine = true,
                isError = errorText != null,
                supportingText = errorText?.let { err -> { Text(err) } },
                modifier = Modifier.fillMaxWidth(),
                shape = MaterialTheme.shapes.medium
            )
            OutlinedTextField(
                value = phone,
                onValueChange = { phone = it },
                placeholder = { Text("Phone") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
                shape = MaterialTheme.shapes.medium
            )
            OutlinedTextField(
                value = notes,
                onValueChange = { notes = it },
                placeholder = { Text("Note") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
                shape = MaterialTheme.shapes.medium
            )
            Button(
                onClick = {
                    if (name.isBlank()) {
                        errorText = "Name is required"
                        return@Button
                    }
                    onSave(
                        Person(
                            id = editing?.id ?: 0L,
                            name = name.trim(),
                            phone = phone.trim(),
                            notes = notes.trim(),
                            createdAtMillis = editing?.createdAtMillis ?: System.currentTimeMillis()
                        )
                    )
                    onDismiss()
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp),
                shapes = ButtonDefaults.shapes()
            ) {
                Text("Save", style = MaterialTheme.typography.titleSmall)
            }
        }
    }
}

@Composable
fun RecurringRuleSheet(
    editing: RecurringRule?,
    settings: Settings,
    customPaymentMethods: List<CustomPaymentMethod> = emptyList(),
    onDismiss: () -> Unit,
    onSave: (RecurringRule) -> Unit,
    onDelete: ((Long) -> Unit)? = null
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var title by remember { mutableStateOf(editing?.title ?: "") }
    var type by remember { mutableStateOf(editing?.type ?: TransactionType.EXPENSE) }
    var amountText by remember { mutableStateOf(editing?.let { formatEditableAmount(it.amountMinor) } ?: "") }
    var categoryKey by remember { mutableStateOf(editing?.categoryKey ?: ExpenseCategory.BILLS.key) }
    var methodKey by remember { mutableStateOf(editing?.paymentMethodKey ?: settings.defaultPaymentMethod.key) }
    var frequency by remember { mutableStateOf(editing?.frequency ?: RecurringFrequency.MONTHLY) }
    var customIntervalText by remember { mutableStateOf((editing?.customIntervalDays ?: 14).toString()) }
    var nextDue by remember { mutableLongStateOf(editing?.nextDueEpochDay ?: LocalDate.now().plusDays(1).toEpochDay()) }
    var reminderDays by remember { mutableIntStateOf(editing?.reminderDaysBefore ?: 1) }
    var autoRecord by remember { mutableStateOf(editing?.autoRecord ?: true) }
    var notes by remember { mutableStateOf(editing?.notes ?: "") }
    var active by remember { mutableStateOf(editing?.active ?: true) }
    var errorText by remember { mutableStateOf<String?>(null) }
    val allMethods = remember(customPaymentMethods) { PaymentMethodRegistry.allOptions(customPaymentMethods) }

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .navigationBarsPadding()
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            SheetHeader(
                title = if (editing != null) "Edit recurring" else "Add recurring",
                onDelete = if (editing != null && onDelete != null) {
                    { onDelete(editing.id); onDismiss() }
                } else null
            )

            PillTabs(
                tabs = listOf("Expense", "Income"),
                selectedIndex = if (type == TransactionType.EXPENSE) 0 else 1,
                onSelect = { idx ->
                    val next = if (idx == 0) TransactionType.EXPENSE else TransactionType.INCOME
                    if (next != type) {
                        type = next
                        categoryKey = if (next == TransactionType.EXPENSE) ExpenseCategory.BILLS.key else IncomeCategory.SALARY.key
                    }
                }
            )

            AmountInputCard(
                currencySymbol = settings.currencySymbol,
                value = amountText,
                onValueChange = { amountText = it; errorText = null },
                errorText = errorText
            )

            OutlinedTextField(
                value = title,
                onValueChange = { title = it; errorText = null },
                placeholder = { Text("Rent, Salary, Wi-Fi bill") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
                shape = MaterialTheme.shapes.medium
            )

            FormLabel("Frequency")
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                RecurringFrequency.entries.forEach { freq ->
                    TonalSelectPill(label = freq.label, selected = frequency == freq, onClick = { frequency = freq })
                }
            }

            if (frequency == RecurringFrequency.CUSTOM) {
                OutlinedTextField(
                    value = customIntervalText,
                    onValueChange = { raw -> customIntervalText = raw.filter { it.isDigit() }.take(3) },
                    label = { Text("Repeat every (days)") },
                    placeholder = { Text("e.g. 14") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth(),
                    shape = MaterialTheme.shapes.medium
                )
            }

            FormLabel("Category")
            CategoryTileRow(type = type, selectedKey = categoryKey, onSelect = { categoryKey = it })

            FormLabel("Payment method")
            PaymentMethodPillRow(methods = allMethods, selectedKey = methodKey, onSelect = { methodKey = it })

            CompactDateAdjustRow(
                label = "Next due: ${MoneyFormat.formatDate(nextDue)}",
                epochDay = nextDue,
                onChange = { nextDue = it }
            )

            FormLabel("Alert")
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf(0 to "Same day", 1 to "1d before", 3 to "3d before", 7 to "7d before").forEach { (d, lbl) ->
                    TonalSelectPill(label = lbl, selected = reminderDays == d, onClick = { reminderDays = d })
                }
            }

            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Auto-record when due", style = MaterialTheme.typography.titleSmall)
                    Text(
                        text = if (autoRecord) {
                            "Automatically adds to Ledger on the due date"
                        } else {
                            "Notifies you and waits for confirmation first"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Switch(checked = autoRecord, onCheckedChange = { autoRecord = it })
            }

            OutlinedTextField(
                value = notes,
                onValueChange = { notes = it },
                placeholder = { Text("Optional note") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
                shape = MaterialTheme.shapes.medium
            )

            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text("Active", style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
                Switch(checked = active, onCheckedChange = { active = it })
            }

            Button(
                onClick = {
                    if (title.isBlank()) {
                        errorText = "Enter a title"
                        return@Button
                    }
                    val minor = MoneyFormat.parseToMinor(amountText)
                    if (minor == null || minor <= 0L) {
                        errorText = "Enter an amount"
                        return@Button
                    }
                    val customDays = if (frequency == RecurringFrequency.CUSTOM) {
                        val parsed = customIntervalText.toIntOrNull()
                        if (parsed == null || parsed < 1) {
                            errorText = "Enter custom repeat days (1 or more)"
                            return@Button
                        }
                        parsed
                    } else {
                        14
                    }
                    onSave(
                        RecurringRule(
                            id = editing?.id ?: 0L,
                            title = title.trim(),
                            type = type,
                            amountMinor = minor,
                            categoryKey = categoryKey,
                            paymentMethod = PaymentMethod.fromKey(methodKey),
                            frequency = frequency,
                            nextDueEpochDay = nextDue,
                            active = active,
                            notes = notes.trim(),
                            reminderDaysBefore = reminderDays,
                            paymentMethodKey = methodKey,
                            customIntervalDays = customDays,
                            autoRecord = autoRecord
                        )
                    )
                    onDismiss()
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp),
                shapes = ButtonDefaults.shapes()
            ) {
                Text("Save", style = MaterialTheme.typography.titleSmall)
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun BudgetEditorSheet(
    editing: Budget?,
    settings: Settings,
    onDismiss: () -> Unit,
    onSave: (String?, Long) -> Unit,
    onDelete: ((Long) -> Unit)? = null
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var categoryKey by remember { mutableStateOf(editing?.categoryKey) }
    var amountText by remember { mutableStateOf(editing?.let { formatEditableAmount(it.limitMinor) } ?: "") }
    var errorText by remember { mutableStateOf<String?>(null) }

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .navigationBarsPadding()
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            SheetHeader(
                title = if (editing != null) "Edit budget" else "Set budget",
                onDelete = if (editing != null && onDelete != null) {
                    { onDelete(editing.id); onDismiss() }
                } else null
            )

            AmountInputCard(
                currencySymbol = settings.currencySymbol,
                value = amountText,
                onValueChange = { amountText = it; errorText = null },
                errorText = errorText
            )

            FormLabel("Scope")
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                TonalSelectPill(
                    label = "Overall monthly",
                    selected = categoryKey == null,
                    onClick = { categoryKey = null }
                )
                ExpenseCategory.entries.forEach { cat ->
                    TonalSelectPill(
                        label = cat.label,
                        selected = categoryKey == cat.key,
                        onClick = { categoryKey = cat.key }
                    )
                }
            }

            Button(
                onClick = {
                    val minor = MoneyFormat.parseToMinor(amountText)
                    if (minor == null || minor <= 0L) {
                        errorText = "Enter a monthly limit"
                        return@Button
                    }
                    onSave(categoryKey, minor)
                    onDismiss()
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp),
                shapes = ButtonDefaults.shapes()
            ) {
                Text("Save", style = MaterialTheme.typography.titleSmall)
            }
        }
    }
}

@Composable
private fun SheetHeader(
    title: String,
    onDelete: (() -> Unit)? = null
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.headlineSmall,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.weight(1f)
        )
        if (onDelete != null) {
            IconButton(onClick = onDelete) {
                Icon(
                    imageVector = Icons.Rounded.DeleteOutline,
                    contentDescription = "Delete",
                    tint = MaterialTheme.colorScheme.error
                )
            }
        }
    }
}

@Composable
private fun FormLabel(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelLarge,
        color = MaterialTheme.colorScheme.onSurfaceVariant
    )
}

@Composable
private fun AmountInputCard(
    currencySymbol: String,
    value: String,
    onValueChange: (String) -> Unit,
    errorText: String?
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainerHigh
    ) {
        Column(modifier = Modifier.padding(horizontal = 20.dp, vertical = 18.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = currencySymbol,
                    style = MaterialTheme.typography.displaySmall,
                    color = MaterialTheme.colorScheme.primary
                )
                Spacer(Modifier.width(10.dp))
                Box(modifier = Modifier.weight(1f)) {
                    if (value.isEmpty()) {
                        Text(
                            text = "0",
                            style = MaterialTheme.typography.displayMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f)
                        )
                    }
                    BasicTextField(
                        value = value,
                        onValueChange = { next ->
                            if (next.length <= 12 && next.all { it.isDigit() || it == '.' || it == ',' }) {
                                onValueChange(next)
                            }
                        },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        textStyle = MaterialTheme.typography.displayMedium.copy(
                            color = MaterialTheme.colorScheme.onSurface
                        ),
                        cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
            if (errorText != null) {
                Spacer(Modifier.height(6.dp))
                Text(
                    text = errorText,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error
                )
            }
        }
    }
}

@Composable
private fun TonalSelectPill(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    icon: ImageVector? = null
) {
    val animationsEnabled = rememberAnimationsEnabled()
    val scale by animateFloatAsState(
        targetValue = if (selected && animationsEnabled) 1.03f else 1f,
        animationSpec = MaterialTheme.motionScheme.fastSpatialSpec(),
        label = "pillScale"
    )
    val bg by animateColorAsState(
        targetValue = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainer,
        animationSpec = MaterialTheme.motionScheme.fastEffectsSpec(),
        label = "pillBg"
    )
    val fg by animateColorAsState(
        targetValue = if (selected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant,
        animationSpec = MaterialTheme.motionScheme.fastEffectsSpec(),
        label = "pillFg"
    )

    Surface(
        modifier = Modifier.scale(scale),
        shape = CircleShape,
        color = bg,
        onClick = onClick
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = fg,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(Modifier.width(6.dp))
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = fg,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun CategoryTileRow(
    type: TransactionType,
    selectedKey: String,
    onSelect: (String) -> Unit
) {
    val items = remember(type) {
        if (type == TransactionType.EXPENSE) {
            ExpenseCategory.entries.map { it.key to it.label }
        } else {
            IncomeCategory.entries.map { it.key to it.label }
        }
    }
    val animationsEnabled = rememberAnimationsEnabled()

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        items.forEach { (key, label) ->
            val selected = key == selectedKey
            val bg by animateColorAsState(
                targetValue = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainer,
                animationSpec = MaterialTheme.motionScheme.fastEffectsSpec(),
                label = "catTileBg"
            )
            val fg by animateColorAsState(
                targetValue = if (selected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant,
                animationSpec = MaterialTheme.motionScheme.fastEffectsSpec(),
                label = "catTileFg"
            )
            val iconScale by animateFloatAsState(
                targetValue = if (selected && animationsEnabled) 1.12f else 1f,
                animationSpec = MaterialTheme.motionScheme.fastSpatialSpec(),
                label = "catIconScale"
            )

            Surface(
                shape = RoundedCornerShape(20.dp),
                color = bg,
                onClick = { onSelect(key) },
                modifier = Modifier.widthIn(min = 82.dp)
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Icon(
                        imageVector = PennywiseIcons.categoryIcon(type, key),
                        contentDescription = label,
                        tint = fg,
                        modifier = Modifier
                            .size(22.dp)
                            .scale(iconScale)
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelMedium,
                        color = fg,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
private fun PaymentMethodPillRow(
    methods: List<Pair<String, String>>,
    selectedKey: String,
    onSelect: (String) -> Unit,
    showAddButton: Boolean = false,
    onAddClick: (() -> Unit)? = null
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        methods.forEach { (key, label) ->
            TonalSelectPill(
                label = label,
                selected = selectedKey == key,
                icon = PennywiseIcons.paymentMethodIcon(PaymentMethod.findBuiltIn(key)),
                onClick = { onSelect(key) }
            )
        }
        if (showAddButton && onAddClick != null) {
            TonalSelectPill(
                label = "New",
                selected = false,
                icon = Icons.Rounded.Add,
                onClick = onAddClick
            )
        }
    }
}

@Composable
private fun CompactDateTimeSelector(
    dateEpochDay: Long,
    onDateChange: (Long) -> Unit,
    hour: Int,
    minute: Int,
    onTimeChange: (Int, Int) -> Unit
) {
    var showDatePicker by remember { mutableStateOf(false) }
    var expandTime by remember { mutableStateOf(false) }
    val today = LocalDate.now().toEpochDay()
    val dateLabel = MoneyFormat.formatRelativeDayHeader(dateEpochDay, today)
    val timeLabel = MoneyFormat.formatTimestampTime(
        MoneyFormat.toEpochMillis(LocalDate.now(), hour.coerceIn(0, 23), minute.coerceIn(0, 59))
    )

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Surface(
                modifier = Modifier.weight(1f),
                shape = MaterialTheme.shapes.medium,
                color = MaterialTheme.colorScheme.surfaceContainer,
                onClick = { showDatePicker = true }
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 13.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        Icons.Rounded.CalendarToday,
                        contentDescription = "Select date",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = dateLabel,
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            Surface(
                modifier = Modifier.weight(1f),
                shape = MaterialTheme.shapes.medium,
                color = if (expandTime) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainer,
                onClick = { expandTime = !expandTime }
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 13.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        Icons.Rounded.Schedule,
                        contentDescription = "Select time",
                        tint = if (expandTime) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = timeLabel,
                        style = MaterialTheme.typography.titleSmall,
                        color = if (expandTime) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface,
                        maxLines = 1
                    )
                }
            }
        }

        AnimatedVisibility(visible = expandTime) {
            val current = LocalTime.of(hour.coerceIn(0, 23), minute.coerceIn(0, 59))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                TonalSelectPill("Now", false, {
                    val now = LocalTime.now()
                    onTimeChange(now.hour, now.minute)
                })
                TonalSelectPill("8:30 AM", hour == 8 && minute == 30, { onTimeChange(8, 30) })
                TonalSelectPill("1:30 PM", hour == 13 && minute == 30, { onTimeChange(13, 30) })
                TonalSelectPill("8:00 PM", hour == 20 && minute == 0, { onTimeChange(20, 0) })
                TonalSelectPill("-30m", false, {
                    val p = current.minusMinutes(30)
                    onTimeChange(p.hour, p.minute)
                })
                TonalSelectPill("+30m", false, {
                    val n = current.plusMinutes(30)
                    onTimeChange(n.hour, n.minute)
                })
            }
        }
    }

    if (showDatePicker) {
        PennywiseDatePickerDialog(
            initialEpochDay = dateEpochDay,
            title = "Select date",
            onDismiss = { showDatePicker = false },
            onConfirm = { picked ->
                onDateChange(picked)
                showDatePicker = false
            }
        )
    }
}

@Composable
private fun CompactDateAdjustRow(
    label: String,
    epochDay: Long,
    minEpochDay: Long? = null,
    pickerTitle: String = "Select date",
    onChange: (Long) -> Unit
) {
    var showDatePicker by remember { mutableStateOf(false) }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceContainer,
        onClick = { showDatePicker = true }
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                Icons.Rounded.CalendarToday,
                contentDescription = pickerTitle,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(19.dp)
            )
            Spacer(Modifier.width(10.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.weight(1f)
            )
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                val canStepBack = minEpochDay == null || (epochDay - 1) >= minEpochDay
                Box(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(
                            if (canStepBack) MaterialTheme.colorScheme.surfaceContainerHigh
                            else MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.4f)
                        )
                        .clickable(enabled = canStepBack) { onChange(epochDay - 1) }
                        .padding(horizontal = 12.dp, vertical = 6.dp)
                ) {
                    Text(
                        "-1d",
                        style = MaterialTheme.typography.labelMedium,
                        color = if (canStepBack) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f)
                    )
                }
                Box(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                        .clickable { onChange(epochDay + 1) }
                        .padding(horizontal = 12.dp, vertical = 6.dp)
                ) {
                    Text("+1d", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurface)
                }
            }
        }
    }

    if (showDatePicker) {
        PennywiseDatePickerDialog(
            initialEpochDay = epochDay,
            minEpochDay = minEpochDay,
            title = pickerTitle,
            onDismiss = { showDatePicker = false },
            onConfirm = { picked ->
                onChange(picked)
                showDatePicker = false
            }
        )
    }
}

@Composable
fun PennywiseDatePickerDialog(
    initialEpochDay: Long,
    minEpochDay: Long? = null,
    title: String = "Select date",
    onDismiss: () -> Unit,
    onConfirm: (Long) -> Unit
) {
    val initialUtcMillis = remember(initialEpochDay) {
        MoneyFormat.epochDayToUtcPickerMillis(initialEpochDay)
    }
    val minUtcMillis = remember(minEpochDay) {
        minEpochDay?.let(MoneyFormat::epochDayToUtcPickerMillis)
    }
    val pickerState = rememberDatePickerState(
        initialSelectedDateMillis = initialUtcMillis,
        selectableDates = object : SelectableDates {
            override fun isSelectableDate(utcTimeMillis: Long): Boolean {
                return minUtcMillis == null || utcTimeMillis >= minUtcMillis
            }
        }
    )

    DatePickerDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            TextButton(
                onClick = {
                    val pickedMillis = pickerState.selectedDateMillis ?: initialUtcMillis
                    onConfirm(MoneyFormat.utcPickerMillisToEpochDay(pickedMillis))
                }
            ) {
                Text("Confirm")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        },
        shape = MaterialTheme.shapes.extraLarge
    ) {
        DatePicker(
            state = pickerState,
            title = {
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(start = 24.dp, top = 16.dp, end = 12.dp)
                )
            },
            showModeToggle = true
        )
    }
}

private fun formatEditableAmount(minor: Long): String {
    val whole = minor / 100L
    val frac = minor % 100L
    return if (frac == 0L) whole.toString() else "$whole.${frac.toString().padStart(2, '0')}"
}
