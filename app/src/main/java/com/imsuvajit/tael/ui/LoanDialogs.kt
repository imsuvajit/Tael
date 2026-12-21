package com.imsuvajit.tael.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DateRange
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SuggestionChip
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.imsuvajit.tael.data.LoanDirection
import com.imsuvajit.tael.data.LoanItem
import com.imsuvajit.tael.data.LoanPaymentEntity
import java.math.BigDecimal
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.util.Locale

private fun formatMinorForInput(amountMinor: Long): String {
    if (amountMinor <= 0L) return ""
    return BigDecimal.valueOf(amountMinor, 2).stripTrailingZeros().toPlainString()
}

@Composable
fun LoanDetailDialog(
    item: LoanItem,
    currency: String,
    privacyMode: Boolean,
    currentDate: LocalDate = LocalDate.now(),
    onDismiss: () -> Unit,
    onEditLoan: () -> Unit,
    onDeleteLoan: () -> Unit,
    onAddRepayment: () -> Unit,
    onDeleteRepayment: (LoanPaymentEntity) -> Unit
) {
    val moneyColors = LocalMoneyColors.current
    val configuration = LocalConfiguration.current
    val zone = remember(currentDate, configuration) { ZoneId.systemDefault() }
    val isLent = item.entity.direction == LoanDirection.LENT
    val accent = if (isLent) moneyColors.income else moneyColors.expense
    val overdue = isLoanOverdue(item, currentDate, zone)
    val progress = if (item.entity.principalMinor > 0L) {
        (item.paidMinor.toFloat() / item.entity.principalMinor.toFloat()).coerceIn(0f, 1f)
    } else {
        0f
    }

    var showDeleteLoanConfirm by rememberSaveable(item.entity.id) { mutableStateOf(false) }
    var pendingDeletePaymentId by rememberSaveable(item.entity.id) { mutableStateOf<String?>(null) }
    val pendingDeletePayment = remember(pendingDeletePaymentId, item.payments) {
        pendingDeletePaymentId?.let { id -> item.payments.firstOrNull { it.id == id } }
    }

    LaunchedEffect(pendingDeletePaymentId, pendingDeletePayment) {
        if (pendingDeletePaymentId != null && pendingDeletePayment == null) {
            pendingDeletePaymentId = null
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        TaelGlassDialogSurface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            shape = MaterialTheme.shapes.extraLarge
        ) {
            Column(
                modifier = Modifier
                    .heightIn(max = 660.dp)
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = item.entity.personName,
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = if (isLent) "They owe you" else "You owe them",
                            style = MaterialTheme.typography.labelMedium,
                            color = accent
                        )
                    }
                    Row {
                        IconButton(onClick = onEditLoan) {
                            Icon(Icons.Rounded.Edit, contentDescription = "Edit loan")
                        }
                        IconButton(onClick = { showDeleteLoanConfirm = true }) {
                            Icon(
                                Icons.Rounded.Delete,
                                contentDescription = "Delete loan",
                                tint = MaterialTheme.colorScheme.error
                            )
                        }
                        IconButton(onClick = onDismiss) {
                            Icon(Icons.Rounded.Close, contentDescription = "Close")
                        }
                    }
                }

                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f, fill = false),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    item(key = "loan_detail_summary") {
                        val detailTrackColor = if (moneyColors.isLiquidGlass && moneyColors.isDarkTheme) {
                            Color.White.copy(alpha = if (moneyColors.isAmoledBlack) 0.09f else 0.12f)
                        } else {
                            MaterialTheme.colorScheme.surfaceVariant
                        }
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = accent.copy(alpha = if (moneyColors.isLiquidGlass) 0.12f else 0.10f),
                            border = if (moneyColors.isLiquidGlass) BorderStroke(1.dp, accent.copy(alpha = 0.30f)) else null,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    verticalAlignment = Alignment.Bottom
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = if (item.isSettled) "Status" else "Remaining",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        Text(
                                            text = if (item.isSettled) "Settled" else formatDisplayMoney(item.remainingMinor, currency, privacyMode),
                                            style = MaterialTheme.typography.headlineSmall.copy(fontFeatureSettings = "tnum"),
                                            fontWeight = FontWeight.Bold,
                                            color = accent,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    Column(horizontalAlignment = Alignment.End) {
                                        Text(
                                            text = "Original: ${formatDisplayMoney(item.entity.principalMinor, currency, privacyMode)}",
                                            style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"),
                                            maxLines = 1,
                                            softWrap = false
                                        )
                                        Text(
                                            text = "Repaid: ${formatDisplayMoney(item.paidMinor, currency, privacyMode)}",
                                            style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"),
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            softWrap = false
                                        )
                                    }
                                }

                                LinearProgressIndicator(
                                    progress = { progress },
                                    color = accent,
                                    trackColor = detailTrackColor,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(7.dp)
                                        .clip(RoundedCornerShape(4.dp))
                                )

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text(
                                        text = "Date: ${formatShortDate(item.entity.timestamp)}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.weight(1f),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    item.entity.dueDate?.let { due ->
                                        Text(
                                            text = buildString {
                                                append("Due: ${formatShortDate(due)}")
                                                if (overdue) append(" (Overdue)")
                                            },
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (overdue) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            softWrap = false
                                        )
                                    }
                                }

                                if (!item.entity.note.isNullOrBlank()) {
                                    Text(
                                        text = item.entity.note,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }
                        }
                    }

                    if (!item.isSettled) {
                        item(key = "loan_detail_repay_btn") {
                            Button(
                                onClick = onAddRepayment,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Record Repayment")
                            }
                        }
                    }

                    item(key = "loan_detail_history_header") {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            HorizontalDivider()
                            Text(
                                text = "Repayment History (${item.payments.size})",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }

                    if (item.payments.isEmpty()) {
                        item(key = "loan_detail_empty_history") {
                            Text(
                                text = "No repayments recorded yet.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(vertical = 8.dp)
                            )
                        }
                    } else {
                        items(item.payments, key = { it.id }) { payment ->
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = if (moneyColors.isLiquidGlass) moneyColors.pillContainer else moneyColors.pillContainer.copy(alpha = 0.65f),
                                border = taelPillBorder(),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 12.dp, vertical = 10.dp),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = formatDisplayMoney(payment.amountMinor, currency, privacyMode),
                                            style = MaterialTheme.typography.titleSmall.copy(fontFeatureSettings = "tnum"),
                                            fontWeight = FontWeight.SemiBold,
                                            color = accent,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = formatShortDate(payment.timestamp),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        if (!payment.note.isNullOrBlank()) {
                                            Text(
                                                text = payment.note,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                maxLines = 2,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                    IconButton(
                                        onClick = { pendingDeletePaymentId = payment.id },
                                        modifier = Modifier.size(34.dp)
                                    ) {
                                        Icon(
                                            Icons.Rounded.Delete,
                                            contentDescription = "Delete repayment",
                                            tint = MaterialTheme.colorScheme.error,
                                            modifier = Modifier.size(18.dp)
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

    if (showDeleteLoanConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteLoanConfirm = false },
            title = { Text("Delete Loan?") },
            text = { Text("This will delete this loan with ${item.entity.personName} and all of its repayment entries.") },
            confirmButton = {
                TextButton(onClick = {
                    showDeleteLoanConfirm = false
                    onDeleteLoan()
                }) {
                    Text("Delete", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteLoanConfirm = false }) { Text("Cancel") }
            }
        )
    }

    pendingDeletePayment?.let { payment ->
        AlertDialog(
            onDismissRequest = { pendingDeletePaymentId = null },
            title = { Text("Remove Repayment?") },
            text = {
                Text("Remove the repayment of ${formatDisplayMoney(payment.amountMinor, currency, privacyMode)} on ${formatShortDate(payment.timestamp)}?")
            },
            confirmButton = {
                TextButton(onClick = {
                    val target = payment
                    pendingDeletePaymentId = null
                    onDeleteRepayment(target)
                }) {
                    Text("Remove", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingDeletePaymentId = null }) { Text("Cancel") }
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun LoanEditorDialog(
    existing: LoanItem?,
    existingPeople: List<String>,
    currency: String,
    onDismiss: () -> Unit,
    onSave: (
        existingId: String?,
        personName: String,
        direction: String,
        principalMinor: Long,
        timestamp: Long,
        dueDate: Long?,
        note: String?
    ) -> Unit
) {
    val configuration = LocalConfiguration.current
    val locale = remember(configuration) { Locale.getDefault() }
    val zone = remember(configuration) { ZoneId.systemDefault() }

    val formKey = existing?.entity?.id ?: "new_loan"
    var direction by rememberSaveable(formKey) { mutableStateOf(existing?.entity?.direction ?: LoanDirection.LENT) }
    var personName by rememberSaveable(formKey) { mutableStateOf(existing?.entity?.personName ?: "") }
    var amountText by rememberSaveable(formKey) {
        mutableStateOf(
            existing?.entity?.principalMinor?.let { formatMinorForInput(it) } ?: ""
        )
    }
    var timestamp by rememberSaveable(formKey) { mutableLongStateOf(existing?.entity?.timestamp ?: System.currentTimeMillis()) }
    var dueDate by rememberSaveable(formKey) { mutableStateOf(existing?.entity?.dueDate) }
    var noteText by rememberSaveable(formKey) { mutableStateOf(existing?.entity?.note ?: "") }

    var showLoanDatePicker by rememberSaveable(formKey) { mutableStateOf(false) }
    var showDueDatePicker by rememberSaveable(formKey) { mutableStateOf(false) }

    val parsedAmount = evaluateAmountExpressionToMinor(amountText)
    val canSave = personName.isNotBlank() && parsedAmount != null && parsedAmount > 0L
    val willAutoSettle = existing != null && existing.paidMinor > 0L && parsedAmount != null && parsedAmount <= existing.paidMinor
    val currentDueDate = dueDate
    val dueBeforeLoanDate = remember(timestamp, currentDueDate, zone) {
        currentDueDate != null &&
            Instant.ofEpochMilli(currentDueDate).atZone(zone).toLocalDate()
                .isBefore(Instant.ofEpochMilli(timestamp).atZone(zone).toLocalDate())
    }

    val suggestedPeople = remember(personName, existingPeople, locale) {
        val q = personName.trim()
        existingPeople
            .distinctBy { it.lowercase(locale) }
            .filter { name ->
                !name.equals(q, ignoreCase = true) && (q.isEmpty() || name.contains(q, ignoreCase = true))
            }
            .take(5)
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        TaelGlassDialogSurface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            shape = MaterialTheme.shapes.extraLarge
        ) {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = if (existing == null) "Add Loan / Debt" else "Edit Loan / Debt",
                    style = MaterialTheme.typography.titleLarge
                )

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    FilterChip(
                        selected = direction == LoanDirection.LENT,
                        onClick = { direction = LoanDirection.LENT },
                        label = { Text("I Lent (They owe me)") }
                    )
                    FilterChip(
                        selected = direction == LoanDirection.BORROWED,
                        onClick = { direction = LoanDirection.BORROWED },
                        label = { Text("I Borrowed (I owe them)") }
                    )
                }

                AppPillTextField(
                    value = personName,
                    onValueChange = { personName = it },
                    placeholder = "Person name (e.g. Rahul)",
                    leadingIcon = {
                        Icon(
                            Icons.Rounded.Person,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp)
                        )
                    },
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words)
                )

                if (suggestedPeople.isNotEmpty()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        suggestedPeople.forEach { name ->
                            SuggestionChip(
                                onClick = { personName = name },
                                label = { Text(name) }
                            )
                        }
                    }
                }

                AppPillTextField(
                    value = amountText,
                    onValueChange = { amountText = it },
                    placeholder = "Amount ($currency)",
                    leadingIcon = {
                        Text(currency, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal)
                )

                if (willAutoSettle) {
                    Text(
                        text = "Amount is covered by existing repayments — this loan will be marked settled.",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            Icons.Rounded.DateRange,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = "Date: ${formatShortDate(timestamp)}",
                            style = MaterialTheme.typography.bodyMedium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    OutlinedButton(onClick = { showLoanDatePicker = true }) {
                        Text("Change")
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = currentDueDate?.let { "Due: ${formatShortDate(it)}" } ?: "Due Date: Optional",
                        style = MaterialTheme.typography.bodyMedium,
                        color = if (currentDueDate != null) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        if (currentDueDate != null) {
                            TextButton(onClick = { dueDate = null }) { Text("Clear") }
                        }
                        OutlinedButton(onClick = { showDueDatePicker = true }) {
                            Text(if (currentDueDate == null) "Set" else "Change")
                        }
                    }
                }

                if (dueBeforeLoanDate) {
                    Text(
                        text = "Due date is earlier than the loan date.",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }

                AppPillTextField(
                    value = noteText,
                    onValueChange = { noteText = it },
                    placeholder = "Note (optional)",
                    singleLine = false,
                    maxLines = 3
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    TextButton(onClick = onDismiss) { Text("Cancel") }
                    Spacer(Modifier.width(8.dp))
                    Button(
                        enabled = canSave,
                        onClick = {
                            val minor = parsedAmount ?: return@Button
                            onSave(
                                existing?.entity?.id,
                                personName.trim(),
                                direction,
                                minor,
                                timestamp,
                                dueDate,
                                noteText.trim().takeIf { it.isNotEmpty() }
                            )
                            onDismiss()
                        }
                    ) {
                        Text("Save")
                    }
                }
            }
        }
    }

    if (showLoanDatePicker) {
        val datePickerState = rememberDatePickerState(
            initialSelectedDateMillis = localMillisToUtcDateMillis(timestamp)
        )
        DatePickerDialog(
            onDismissRequest = { showLoanDatePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    datePickerState.selectedDateMillis?.let { timestamp = utcDateMillisToLocalNoon(it) }
                    showLoanDatePicker = false
                }) { Text("OK") }
            },
            dismissButton = {
                TextButton(onClick = { showLoanDatePicker = false }) { Text("Cancel") }
            }
        ) {
            DatePicker(state = datePickerState)
        }
    }

    if (showDueDatePicker) {
        val datePickerState = rememberDatePickerState(
            initialSelectedDateMillis = localMillisToUtcDateMillis(currentDueDate ?: System.currentTimeMillis())
        )
        DatePickerDialog(
            onDismissRequest = { showDueDatePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    datePickerState.selectedDateMillis?.let { dueDate = utcDateMillisToLocalNoon(it) }
                    showDueDatePicker = false
                }) { Text("OK") }
            },
            dismissButton = {
                TextButton(onClick = { showDueDatePicker = false }) { Text("Cancel") }
            }
        ) {
            DatePicker(state = datePickerState)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LoanRepaymentDialog(
    loan: LoanItem,
    currency: String,
    privacyMode: Boolean = false,
    onDismiss: () -> Unit,
    onSave: (loanId: String, amountMinor: Long, timestamp: Long, note: String?) -> Unit
) {
    val defaultAmount = remember(loan.remainingMinor) {
        formatMinorForInput(loan.remainingMinor)
    }
    val formKey = loan.entity.id
    var amountText by rememberSaveable(formKey) {
        mutableStateOf(if (privacyMode) "" else defaultAmount)
    }
    var timestamp by rememberSaveable(formKey) { mutableLongStateOf(System.currentTimeMillis()) }
    var noteText by rememberSaveable(formKey) { mutableStateOf("") }
    var showDatePicker by rememberSaveable(formKey) { mutableStateOf(false) }

    val parsedAmount = evaluateAmountExpressionToMinor(amountText)
    val canSave = parsedAmount != null && parsedAmount > 0L
    val exceedsRemaining = parsedAmount != null && loan.remainingMinor > 0L && parsedAmount > loan.remainingMinor

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        TaelGlassDialogSurface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            shape = MaterialTheme.shapes.extraLarge
        ) {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = "Record Repayment",
                        style = MaterialTheme.typography.titleLarge
                    )
                    Text(
                        text = "${loan.entity.personName} • Remaining: ${formatDisplayMoney(loan.remainingMinor, currency, privacyMode)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                if (loan.isSettled) {
                    Text(
                        text = "This loan is already settled.",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                }

                AppPillTextField(
                    value = amountText,
                    onValueChange = { amountText = it },
                    placeholder = "Repayment amount ($currency)",
                    leadingIcon = {
                        Text(currency, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal)
                )

                if (loan.remainingMinor > 0L && amountText != defaultAmount) {
                    SuggestionChip(
                        onClick = { amountText = defaultAmount },
                        label = {
                            Text(
                                text = "Fill full remaining (${formatDisplayMoney(loan.remainingMinor, currency, privacyMode)})",
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    )
                }

                if (exceedsRemaining) {
                    Text(
                        text = "Amount exceeds remaining balance — this loan will be marked settled.",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            Icons.Rounded.DateRange,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = "Date: ${formatShortDate(timestamp)}",
                            style = MaterialTheme.typography.bodyMedium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    OutlinedButton(onClick = { showDatePicker = true }) {
                        Text("Change")
                    }
                }

                AppPillTextField(
                    value = noteText,
                    onValueChange = { noteText = it },
                    placeholder = "Note (e.g. UPI, Cash, Part 1 — optional)",
                    singleLine = false,
                    maxLines = 2
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    TextButton(onClick = onDismiss) { Text("Cancel") }
                    Spacer(Modifier.width(8.dp))
                    Button(
                        enabled = canSave,
                        onClick = {
                            val minor = parsedAmount ?: return@Button
                            onSave(
                                loan.entity.id,
                                minor,
                                timestamp,
                                noteText.trim().takeIf { it.isNotEmpty() }
                            )
                            onDismiss()
                        }
                    ) {
                        Text("Save Repayment")
                    }
                }
            }
        }
    }

    if (showDatePicker) {
        val datePickerState = rememberDatePickerState(
            initialSelectedDateMillis = localMillisToUtcDateMillis(timestamp)
        )
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    datePickerState.selectedDateMillis?.let { timestamp = utcDateMillisToLocalNoon(it) }
                    showDatePicker = false
                }) { Text("OK") }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) { Text("Cancel") }
            }
        ) {
            DatePicker(state = datePickerState)
        }
    }
}
