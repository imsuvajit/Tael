package com.imsuvajit.tael.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.imsuvajit.tael.BudgetProgressItem
import com.imsuvajit.tael.MoneyUiState
import com.imsuvajit.tael.RecurringRuleItem
import com.imsuvajit.tael.TransactionItem
import com.imsuvajit.tael.data.TransactionTypes
import java.time.Instant
import java.time.YearMonth
import java.time.ZoneId
import kotlin.math.roundToInt

@Composable
fun OverviewTab(
    state: MoneyUiState,
    is24Hour: Boolean,
    resumeSignal: Int,
    modifier: Modifier = Modifier,
    onTransactionClick: (TransactionItem) -> Unit,
    onSeeAllTransactions: () -> Unit,
    onViewReceipt: (String) -> Unit,
    onAddBudget: () -> Unit,
    onEditBudget: (BudgetProgressItem) -> Unit,
    onLogRecurring: (String) -> Unit,
    onSkipRecurring: (String) -> Unit,
    onEditRecurring: (RecurringRuleItem) -> Unit,
    onOpenLoans: () -> Unit,
    onAddLoan: () -> Unit
) {
    val moneyColors = LocalMoneyColors.current
    var thisMonthOnly by rememberSaveable { mutableStateOf(true) }
    val currentMonth = remember(state.currentDate) { YearMonth.from(state.currentDate) }
    val zone = remember(resumeSignal) { ZoneId.systemDefault() }

    val scopedTx = remember(state.transactions, thisMonthOnly, currentMonth, zone) {
        if (!thisMonthOnly) {
            state.transactions
        } else {
            state.transactions.filter {
                val ym = YearMonth.from(Instant.ofEpochMilli(it.entity.timestamp).atZone(zone))
                ym == currentMonth
            }
        }
    }

    val totalIncome = remember(scopedTx) {
        scopedTx.filter { it.entity.type == TransactionTypes.INCOME }.sumOf { it.entity.amountMinor }
    }
    val totalExpense = remember(scopedTx) {
        scopedTx.filter { it.entity.type == TransactionTypes.EXPENSE }.sumOf { it.entity.amountMinor }
    }
    val netBalance = totalIncome - totalExpense
    val dueBills = remember(state.recurringRules) { state.recurringRules.filter { it.isDueNow } }
    val recentTx = remember(scopedTx) { scopedTx.take(12) }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 6.dp, bottom = 16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = thisMonthOnly,
                    onClick = { thisMonthOnly = true },
                    label = { Text("This Month") }
                )
                FilterChip(
                    selected = !thisMonthOnly,
                    onClick = { thisMonthOnly = false },
                    label = { Text("All Time") }
                )
            }
        }

        item {
            val heroShape = RoundedCornerShape(24.dp)
            val heroBrush = if (moneyColors.isLiquidGlass) {
                Brush.linearGradient(
                    listOf(
                        moneyColors.heroStart.copy(alpha = if (moneyColors.isAmoledBlack) 0.78f else 0.86f),
                        moneyColors.heroEnd.copy(alpha = if (moneyColors.isAmoledBlack) 0.72f else 0.82f)
                    )
                )
            } else {
                Brush.linearGradient(listOf(moneyColors.heroStart, moneyColors.heroEnd))
            }
            val heroSheen = moneyColors.glassSheen
            val heroRim = if (moneyColors.isLiquidGlass) liquidGlassBorderBrush() else null
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(heroShape)
                    .background(heroBrush)
                    .then(
                        if (heroRim != null) {
                            Modifier
                                .drawBehind {
                                    drawRect(
                                        brush = Brush.verticalGradient(
                                            colors = listOf(heroSheen, Color.Transparent),
                                            startY = 0f,
                                            endY = size.height * 0.42f
                                        )
                                    )
                                }
                                .border(BorderStroke(1.25.dp, heroRim), heroShape)
                        } else {
                            Modifier
                        }
                    )
                    .padding(20.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    Text(
                        text = if (thisMonthOnly) "Monthly Net Balance" else "All-Time Net Balance",
                        style = MaterialTheme.typography.labelLarge,
                        color = moneyColors.heroOnContent.copy(alpha = 0.82f)
                    )
                    Text(
                        text = formatDisplayMoney(netBalance, state.currencySymbol, state.privacyMode),
                        style = MaterialTheme.typography.headlineLarge.copy(fontFeatureSettings = "tnum"),
                        fontWeight = FontWeight.Bold,
                        color = moneyColors.heroOnContent
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column {
                            Text(
                                "Income",
                                style = MaterialTheme.typography.labelMedium,
                                color = moneyColors.heroOnContent.copy(alpha = 0.78f)
                            )
                            Text(
                                formatDisplayMoney(totalIncome, state.currencySymbol, state.privacyMode, showPlus = true),
                                style = MaterialTheme.typography.titleMedium.copy(fontFeatureSettings = "tnum"),
                                fontWeight = FontWeight.SemiBold,
                                color = moneyColors.heroOnContent
                            )
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text(
                                "Expenses",
                                style = MaterialTheme.typography.labelMedium,
                                color = moneyColors.heroOnContent.copy(alpha = 0.78f)
                            )
                            Text(
                                when {
                                    state.privacyMode -> "${state.currencySymbol}••••"
                                    totalExpense == 0L -> formatMoney(0L, state.currencySymbol)
                                    else -> "-${formatMoney(totalExpense, state.currencySymbol)}"
                                },
                                style = MaterialTheme.typography.titleMedium.copy(fontFeatureSettings = "tnum"),
                                fontWeight = FontWeight.SemiBold,
                                color = moneyColors.heroOnContent
                            )
                        }
                    }
                }
            }
        }

        if (dueBills.isNotEmpty()) {
            item {
                TaelSurfaceCard(
                    modifier = Modifier.fillMaxWidth(),
                    border = BorderStroke(
                        width = if (moneyColors.isLiquidGlass) 1.25.dp else 1.dp,
                        color = moneyColors.warning.copy(alpha = if (moneyColors.isLiquidGlass) 0.65f else 0.45f)
                    )
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = "Due Recurring Bills (${dueBills.size})",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = moneyColors.warning
                        )
                        dueBills.forEachIndexed { idx, rule ->
                            if (idx > 0) HorizontalDivider()
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onEditRecurring(rule) },
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                CategoryAvatar(rule.category, size = 34.dp)
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = rule.entity.title,
                                        style = MaterialTheme.typography.titleSmall,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "${formatDisplayMoney(rule.entity.amountMinor, state.currencySymbol, state.privacyMode)} • Due ${formatShortDate(rule.entity.nextDueDate)}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                TextButton(onClick = { onSkipRecurring(rule.entity.id) }) {
                                    Text("Skip")
                                }
                                FilledTonalButton(onClick = { onLogRecurring(rule.entity.id) }) {
                                    Text("Log")
                                }
                            }
                        }
                    }
                }
            }
        }

        item {
            LoansOverviewCard(
                loans = state.loans,
                currency = state.currencySymbol,
                privacyMode = state.privacyMode,
                onOpenLoans = onOpenLoans,
                onAddLoan = onAddLoan
            )
        }

        if (state.budgets.isNotEmpty()) {
            item {
                TaelSurfaceCard(
                    modifier = Modifier.fillMaxWidth(),
                    border = if (moneyColors.isLiquidGlass) null else BorderStroke(1.dp, moneyColors.cardBorder)
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Monthly Budgets", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                            TextButton(onClick = onAddBudget) { Text("+ Add") }
                        }
                        state.budgets.forEach { budget ->
                            val ratio = if (budget.entity.limitMinor > 0L) {
                                budget.spentMinor.toFloat() / budget.entity.limitMinor.toFloat()
                            } else 0f
                            val pct = (ratio * 100f).roundToInt()
                            val barColor = when {
                                ratio >= 1f -> moneyColors.expense
                                ratio >= 0.8f -> moneyColors.warning
                                else -> moneyColors.income
                            }
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onEditBudget(budget) },
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = budget.category?.name ?: "Overall Monthly",
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.Medium
                                    )
                                    Text(
                                        text = "${formatDisplayMoney(budget.spentMinor, state.currencySymbol, state.privacyMode)} / ${formatDisplayMoney(budget.entity.limitMinor, state.currencySymbol, state.privacyMode)} ($pct%)",
                                        style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
                                        color = if (ratio >= 1f) moneyColors.expense else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                LinearProgressIndicator(
                                    progress = { ratio.coerceIn(0f, 1f) },
                                    color = barColor,
                                    trackColor = MaterialTheme.colorScheme.surfaceVariant,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(7.dp)
                                        .clip(RoundedCornerShape(4.dp))
                                )
                            }
                        }
                    }
                }
            }
        }

        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Recent Transactions",
                    style = MaterialTheme.typography.titleMedium
                )
                if (scopedTx.size > 12) {
                    TextButton(onClick = onSeeAllTransactions) {
                        Text("See all")
                    }
                }
            }
        }

        if (scopedTx.isEmpty()) {
            item {
                TaelSurfaceCard(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = "No transactions yet. Tap + to log your first income or expense.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(20.dp)
                    )
                }
            }
        } else {
            items(recentTx, key = { it.entity.id }) { item ->
                TransactionRowCard(
                    item = item,
                    currency = state.currencySymbol,
                    privacyMode = state.privacyMode,
                    showDate = true,
                    is24Hour = is24Hour,
                    onClick = { onTransactionClick(item) },
                    onViewReceipt = onViewReceipt
                )
            }
        }
        item { Spacer(Modifier.height(72.dp)) }
    }
}
