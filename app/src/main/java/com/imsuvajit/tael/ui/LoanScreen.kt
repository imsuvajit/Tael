package com.imsuvajit.tael.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.imsuvajit.tael.data.LoanDirection
import com.imsuvajit.tael.data.LoanItem
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.util.Locale

private enum class LoanStatusFilter(val label: String) {
    ACTIVE("Active"),
    SETTLED("Settled"),
    ALL("All")
}

private enum class LoanDirectionFilter(val label: String) {
    ALL("All"),
    LENT("Lent"),
    BORROWED("Borrowed")
}

internal fun isLoanOverdue(item: LoanItem, today: LocalDate, zone: ZoneId): Boolean {
    if (item.isSettled) return false
    val due = item.entity.dueDate ?: return false
    val dueLocalDate = Instant.ofEpochMilli(due).atZone(zone).toLocalDate()
    return dueLocalDate.isBefore(today)
}

@Composable
fun LoansOverviewCard(
    loans: List<LoanItem>,
    currency: String,
    privacyMode: Boolean,
    onOpenLoans: () -> Unit,
    onAddLoan: () -> Unit,
    modifier: Modifier = Modifier
) {
    val moneyColors = LocalMoneyColors.current
    val activeLoans = remember(loans) { loans.filter { !it.isSettled } }
    val owedToYou = remember(activeLoans) {
        activeLoans.filter { it.entity.direction == LoanDirection.LENT }.sumOf { it.remainingMinor }
    }
    val youOwe = remember(activeLoans) {
        activeLoans.filter { it.entity.direction == LoanDirection.BORROWED }.sumOf { it.remainingMinor }
    }

    TaelSurfaceCard(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .clickable(onClick = onOpenLoans),
        shape = RoundedCornerShape(20.dp),
        border = if (moneyColors.isLiquidGlass) null else BorderStroke(1.dp, moneyColors.cardBorder)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "Loans & Debts",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    if (activeLoans.isNotEmpty()) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.secondaryContainer
                        ) {
                            Text(
                                text = "${activeLoans.size} active",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                                maxLines = 1,
                                softWrap = false,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                            )
                        }
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    TextButton(
                        onClick = onAddLoan,
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Add")
                    }
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                        contentDescription = "View all loans",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            if (loans.isEmpty()) {
                Text(
                    text = "Track money lent or borrowed and partial repayments separately from your budgets.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = moneyColors.income.copy(alpha = if (moneyColors.isLiquidGlass) 0.12f else 0.10f),
                        border = if (moneyColors.isLiquidGlass) BorderStroke(1.dp, moneyColors.income.copy(alpha = 0.28f)) else null,
                        modifier = Modifier.weight(1f)
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Text(
                                text = "Owed to You",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = formatDisplayMoney(owedToYou, currency, privacyMode),
                                style = MaterialTheme.typography.titleSmall.copy(fontFeatureSettings = "tnum"),
                                fontWeight = FontWeight.Bold,
                                color = moneyColors.income,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = moneyColors.expense.copy(alpha = if (moneyColors.isLiquidGlass) 0.12f else 0.10f),
                        border = if (moneyColors.isLiquidGlass) BorderStroke(1.dp, moneyColors.expense.copy(alpha = 0.28f)) else null,
                        modifier = Modifier.weight(1f)
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Text(
                                text = "You Owe",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = formatDisplayMoney(youOwe, currency, privacyMode),
                                style = MaterialTheme.typography.titleSmall.copy(fontFeatureSettings = "tnum"),
                                fontWeight = FontWeight.Bold,
                                color = moneyColors.expense,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun LoansListDialog(
    loans: List<LoanItem>,
    currency: String,
    privacyMode: Boolean,
    currentDate: LocalDate = LocalDate.now(),
    onDismiss: () -> Unit,
    onAddLoan: () -> Unit,
    onSelectLoan: (LoanItem) -> Unit,
    onQuickRepay: (LoanItem) -> Unit
) {
    val moneyColors = LocalMoneyColors.current
    val configuration = LocalConfiguration.current
    val zone = remember(currentDate, configuration) { ZoneId.systemDefault() }
    val locale = remember(configuration) { Locale.getDefault() }

    var statusFilter by rememberSaveable { mutableStateOf(LoanStatusFilter.ACTIVE) }
    var directionFilter by rememberSaveable { mutableStateOf(LoanDirectionFilter.ALL) }
    var searchQuery by rememberSaveable { mutableStateOf("") }

    val activeLoans = remember(loans) { loans.filter { !it.isSettled } }
    val owedToYou = remember(activeLoans) {
        activeLoans.filter { it.entity.direction == LoanDirection.LENT }.sumOf { it.remainingMinor }
    }
    val youOwe = remember(activeLoans) {
        activeLoans.filter { it.entity.direction == LoanDirection.BORROWED }.sumOf { it.remainingMinor }
    }

    val filteredLoans = remember(loans, statusFilter, directionFilter, searchQuery, locale) {
        val q = searchQuery.trim().lowercase(locale)
        loans.filter { item ->
            val matchesStatus = when (statusFilter) {
                LoanStatusFilter.ACTIVE -> !item.isSettled
                LoanStatusFilter.SETTLED -> item.isSettled
                LoanStatusFilter.ALL -> true
            }
            val matchesDirection = when (directionFilter) {
                LoanDirectionFilter.ALL -> true
                LoanDirectionFilter.LENT -> item.entity.direction == LoanDirection.LENT
                LoanDirectionFilter.BORROWED -> item.entity.direction == LoanDirection.BORROWED
            }
            val matchesSearch = q.isEmpty() ||
                item.entity.personName.lowercase(locale).contains(q) ||
                item.entity.note.orEmpty().lowercase(locale).contains(q)
            matchesStatus && matchesDirection && matchesSearch
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        TaelGlassDialogSurface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            shape = MaterialTheme.shapes.extraLarge
        ) {
            Column(
                modifier = Modifier
                    .heightIn(max = 680.dp)
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Loans & Debts",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        FilledTonalButton(
                            onClick = onAddLoan,
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("New")
                        }
                        IconButton(onClick = onDismiss) {
                            Icon(Icons.Rounded.Close, contentDescription = "Close")
                        }
                    }
                }

                if (loans.size > 4 || searchQuery.isNotEmpty()) {
                    AppPillTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        placeholder = "Search person or note...",
                        trailingIcon = {
                            if (searchQuery.isNotEmpty()) {
                                IconButton(
                                    onClick = { searchQuery = "" },
                                    modifier = Modifier.size(30.dp)
                                ) {
                                    Icon(Icons.Rounded.Close, contentDescription = "Clear", modifier = Modifier.size(18.dp))
                                }
                            } else {
                                Icon(
                                    Icons.Rounded.Search,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(end = 6.dp).size(20.dp)
                                )
                            }
                        }
                    )
                }

                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f, fill = false),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    item(key = "loans_summary") {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = moneyColors.income.copy(alpha = if (moneyColors.isLiquidGlass) 0.12f else 0.10f),
                                border = if (moneyColors.isLiquidGlass) BorderStroke(1.dp, moneyColors.income.copy(alpha = 0.28f)) else null,
                                modifier = Modifier.weight(1f)
                            ) {
                                Column(modifier = Modifier.padding(12.dp)) {
                                    Text(
                                        text = "Owed to You",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = formatDisplayMoney(owedToYou, currency, privacyMode),
                                        style = MaterialTheme.typography.titleMedium.copy(fontFeatureSettings = "tnum"),
                                        fontWeight = FontWeight.Bold,
                                        color = moneyColors.income,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = moneyColors.expense.copy(alpha = if (moneyColors.isLiquidGlass) 0.12f else 0.10f),
                                border = if (moneyColors.isLiquidGlass) BorderStroke(1.dp, moneyColors.expense.copy(alpha = 0.28f)) else null,
                                modifier = Modifier.weight(1f)
                            ) {
                                Column(modifier = Modifier.padding(12.dp)) {
                                    Text(
                                        text = "You Owe",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = formatDisplayMoney(youOwe, currency, privacyMode),
                                        style = MaterialTheme.typography.titleMedium.copy(fontFeatureSettings = "tnum"),
                                        fontWeight = FontWeight.Bold,
                                        color = moneyColors.expense,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }

                    item(key = "loans_filters") {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                LoanStatusFilter.entries.forEach { filter ->
                                    FilterChip(
                                        selected = statusFilter == filter,
                                        onClick = { statusFilter = filter },
                                        label = { Text(filter.label) }
                                    )
                                }
                            }

                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                LoanDirectionFilter.entries.forEach { filter ->
                                    FilterChip(
                                        selected = directionFilter == filter,
                                        onClick = { directionFilter = filter },
                                        label = { Text(filter.label) }
                                    )
                                }
                            }
                        }
                    }

                    if (filteredLoans.isEmpty()) {
                        item(key = "loans_empty") {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 24.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = when {
                                        loans.isEmpty() -> "No loans recorded yet. Tap New to add one."
                                        statusFilter == LoanStatusFilter.ACTIVE -> "No active loans matching this filter."
                                        else -> "No matching loans found."
                                    },
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    } else {
                        items(filteredLoans, key = { it.entity.id }) { item ->
                            LoanRowCard(
                                item = item,
                                currency = currency,
                                privacyMode = privacyMode,
                                currentDate = currentDate,
                                zone = zone,
                                locale = locale,
                                onClick = { onSelectLoan(item) },
                                onQuickRepay = { onQuickRepay(item) }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun LoanRowCard(
    item: LoanItem,
    currency: String,
    privacyMode: Boolean,
    currentDate: LocalDate,
    zone: ZoneId,
    locale: Locale,
    onClick: () -> Unit,
    onQuickRepay: () -> Unit
) {
    val moneyColors = LocalMoneyColors.current
    val isLent = item.entity.direction == LoanDirection.LENT
    val accent = if (isLent) moneyColors.income else moneyColors.expense
    val overdue = isLoanOverdue(item, currentDate, zone)
    val progress = if (item.entity.principalMinor > 0L) {
        (item.paidMinor.toFloat() / item.entity.principalMinor.toFloat()).coerceIn(0f, 1f)
    } else {
        0f
    }

    val progressTrackColor = if (moneyColors.isLiquidGlass && moneyColors.isDarkTheme) {
        Color.White.copy(alpha = if (moneyColors.isAmoledBlack) 0.09f else 0.12f)
    } else {
        MaterialTheme.colorScheme.surfaceVariant
    }

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = if (moneyColors.isLiquidGlass) moneyColors.pillContainer else moneyColors.pillContainer.copy(alpha = 0.7f),
        border = if (moneyColors.isLiquidGlass) taelPillBorder() else BorderStroke(1.dp, moneyColors.cardBorder),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(accent.copy(alpha = 0.16f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = item.entity.personName.trim().take(1).uppercase(locale).ifEmpty { "?" },
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = accent
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = item.entity.personName,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f, fill = false)
                            )
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = accent.copy(alpha = 0.14f)
                            ) {
                                Text(
                                    text = if (isLent) "Lent" else "Borrowed",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = accent,
                                    maxLines = 1,
                                    softWrap = false,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                        }
                        Text(
                            text = buildString {
                                append(formatShortDate(item.entity.timestamp))
                                item.entity.dueDate?.let { due ->
                                    append(" • Due ${formatShortDate(due)}")
                                    if (overdue) append(" (Overdue)")
                                }
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = if (overdue) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Column(horizontalAlignment = Alignment.End) {
                    if (item.isSettled) {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = MaterialTheme.colorScheme.secondaryContainer
                        ) {
                            Text(
                                text = "Settled",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                                maxLines = 1,
                                softWrap = false,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                    } else {
                        Text(
                            text = formatDisplayMoney(item.remainingMinor, currency, privacyMode),
                            style = MaterialTheme.typography.titleSmall.copy(fontFeatureSettings = "tnum"),
                            fontWeight = FontWeight.Bold,
                            color = accent,
                            maxLines = 1,
                            softWrap = false
                        )
                        Text(
                            text = "left",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            LinearProgressIndicator(
                progress = { progress },
                color = accent,
                trackColor = progressTrackColor,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(RoundedCornerShape(3.dp))
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                val paidStr = formatDisplayMoney(item.paidMinor, currency, privacyMode)
                val totalStr = formatDisplayMoney(item.entity.principalMinor, currency, privacyMode)
                Text(
                    text = "Repaid $paidStr of $totalStr",
                    style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                if (!item.isSettled) {
                    FilledTonalButton(
                        onClick = onQuickRepay,
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                        modifier = Modifier.heightIn(min = 32.dp)
                    ) {
                        Text("Repay", style = MaterialTheme.typography.labelMedium)
                    }
                }
            }
        }
    }
}
