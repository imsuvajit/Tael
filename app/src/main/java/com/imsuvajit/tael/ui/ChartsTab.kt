package com.imsuvajit.tael.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.imsuvajit.tael.MoneyUiState
import com.imsuvajit.tael.TransactionItem
import com.imsuvajit.tael.data.CategoryEntity
import com.imsuvajit.tael.data.TransactionTypes
import java.time.Instant
import java.time.YearMonth
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

private enum class ChartRange(val label: String) {
    THIS_MONTH("This Month"),
    THREE_MONTHS("3M"),
    SIX_MONTHS("6M"),
    ONE_YEAR("1Y"),
    ALL_TIME("All")
}

@Immutable
private data class TimeBucket(
    val label: String,
    val detailLabel: String,
    val incomeMinor: Long,
    val expenseMinor: Long
)

@Immutable
private data class SubcategorySlice(
    val category: CategoryEntity?,
    val name: String,
    val amountMinor: Long
)

@Immutable
private data class CategorySlice(
    val id: String,
    val category: CategoryEntity?,
    val name: String,
    val amountMinor: Long,
    val color: Color,
    val subcategories: List<SubcategorySlice>
)

@Immutable
private data class TagSummary(
    val id: String,
    val name: String,
    val amountMinor: Long,
    val count: Int
)

private fun monthShortFormatter(locale: Locale): DateTimeFormatter =
    DateTimeFormatter.ofPattern("MMM", locale)

private fun monthShortYearFormatter(locale: Locale): DateTimeFormatter =
    DateTimeFormatter.ofPattern("MMM yy", locale)

private fun monthFullFormatter(locale: Locale): DateTimeFormatter =
    DateTimeFormatter.ofPattern("MMM yyyy", locale)

private val FallbackChartPalette = listOf(
    Color(0xFF38BDF8),
    Color(0xFFFB923C),
    Color(0xFF34D399),
    Color(0xFFA78BFA),
    Color(0xFFF472B6),
    Color(0xFF2DD4BF),
    Color(0xFFFBBF24),
    Color(0xFF94A3B8)
)

@Composable
fun ChartsTab(
    state: MoneyUiState,
    modifier: Modifier = Modifier
) {
    val moneyColors = LocalMoneyColors.current
    val configuration = LocalConfiguration.current
    val locale = remember(configuration) { Locale.getDefault() }
    val zone = remember(state.currentDate, configuration) { ZoneId.systemDefault() }
    val currentMonth = remember(state.currentDate) { YearMonth.from(state.currentDate) }

    var selectedRange by rememberSaveable { mutableStateOf(ChartRange.SIX_MONTHS) }
    var breakdownType by rememberSaveable { mutableStateOf(TransactionTypes.EXPENSE) }
    var expandedCategoryId by rememberSaveable { mutableStateOf<String?>(null) }
    var selectedBucketLabel by rememberSaveable(selectedRange) { mutableStateOf<String?>(null) }

    val scopedTransactions = remember(state.transactions, selectedRange, currentMonth, zone) {
        if (selectedRange == ChartRange.ALL_TIME) {
            state.transactions
        } else {
            val cutoffMillis = when (selectedRange) {
                ChartRange.THIS_MONTH -> currentMonth.atDay(1).atStartOfDay(zone).toInstant().toEpochMilli()
                ChartRange.THREE_MONTHS -> currentMonth.minusMonths(2).atDay(1).atStartOfDay(zone).toInstant().toEpochMilli()
                ChartRange.SIX_MONTHS -> currentMonth.minusMonths(5).atDay(1).atStartOfDay(zone).toInstant().toEpochMilli()
                ChartRange.ONE_YEAR -> currentMonth.minusMonths(11).atDay(1).atStartOfDay(zone).toInstant().toEpochMilli()
                ChartRange.ALL_TIME -> Long.MIN_VALUE
            }
            val endOfCurrentMonthMillis = currentMonth
                .plusMonths(1)
                .atDay(1)
                .atStartOfDay(zone)
                .toInstant()
                .toEpochMilli() - 1L
            state.transactions.filter { it.entity.timestamp in cutoffMillis..endOfCurrentMonthMillis }
        }
    }

    val (totalIncome, totalExpense) = remember(scopedTransactions) {
        var inc = 0L
        var exp = 0L
        for (item in scopedTransactions) {
            when (item.entity.type) {
                TransactionTypes.INCOME -> inc += item.entity.amountMinor
                TransactionTypes.EXPENSE -> exp += item.entity.amountMinor
            }
        }
        inc to exp
    }
    val netBalance = totalIncome - totalExpense
    val savingsRate = if (totalIncome > 0L) {
        ((netBalance.toDouble() / totalIncome.toDouble()) * 100.0)
            .coerceIn(-999.0, 100.0)
            .roundToInt()
    } else {
        null
    }

    val timeBuckets = remember(scopedTransactions, selectedRange, currentMonth, zone, locale) {
        buildTimeBuckets(scopedTransactions, selectedRange, zone, currentMonth, locale)
    }

    val selectedBucketIndex = remember(timeBuckets, selectedBucketLabel) {
        if (timeBuckets.isEmpty()) {
            0
        } else {
            val found = selectedBucketLabel?.let { label ->
                timeBuckets.indexOfFirst { it.detailLabel == label }
            } ?: -1
            if (found >= 0) found else timeBuckets.lastIndex
        }
    }

    val breakdownTransactions = remember(scopedTransactions, breakdownType) {
        scopedTransactions.filter { it.entity.type == breakdownType }
    }
    val breakdownTotal = remember(breakdownTransactions) {
        breakdownTransactions.sumOf { it.entity.amountMinor }
    }

    val categorySlices = remember(breakdownTransactions) {
        buildCategorySlices(breakdownTransactions)
    }

    val tagSummaries = remember(breakdownTransactions) {
        buildTagSummaries(breakdownTransactions)
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 6.dp, bottom = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ChartRange.entries.forEach { range ->
                    FilterChip(
                        selected = selectedRange == range,
                        onClick = {
                            selectedRange = range
                            expandedCategoryId = null
                        },
                        label = { Text(range.label) }
                    )
                }
            }
        }

        item {
            val heroShape = RoundedCornerShape(22.dp)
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
                    .padding(18.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Net Cash Flow (${selectedRange.label})",
                                style = MaterialTheme.typography.labelLarge,
                                color = moneyColors.heroOnContent.copy(alpha = 0.8f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = formatDisplayMoney(netBalance, state.currencySymbol, state.privacyMode),
                                style = MaterialTheme.typography.headlineMedium.copy(fontFeatureSettings = "tnum"),
                                fontWeight = FontWeight.Bold,
                                color = moneyColors.heroOnContent,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        if (savingsRate != null && !state.privacyMode) {
                            Surface(
                                color = Color.White.copy(alpha = 0.18f),
                                shape = RoundedCornerShape(16.dp),
                                border = if (moneyColors.isLiquidGlass) {
                                    BorderStroke(1.dp, Color.White.copy(alpha = 0.35f))
                                } else null
                            ) {
                                Text(
                                    text = if (savingsRate >= 0) {
                                        "${savingsRate}% saved"
                                    } else {
                                        "${abs(savingsRate)}% over"
                                    },
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = moneyColors.heroOnContent,
                                    maxLines = 1,
                                    softWrap = false,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                )
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Income",
                                style = MaterialTheme.typography.labelSmall,
                                color = moneyColors.heroOnContent.copy(alpha = 0.75f)
                            )
                            Text(
                                text = formatDisplayMoney(totalIncome, state.currencySymbol, state.privacyMode, showPlus = true),
                                style = MaterialTheme.typography.titleMedium.copy(fontFeatureSettings = "tnum"),
                                fontWeight = FontWeight.SemiBold,
                                color = moneyColors.heroOnContent,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Column(
                            modifier = Modifier.weight(1f),
                            horizontalAlignment = Alignment.End
                        ) {
                            Text(
                                text = "Expenses",
                                style = MaterialTheme.typography.labelSmall,
                                color = moneyColors.heroOnContent.copy(alpha = 0.75f)
                            )
                            Text(
                                text = when {
                                    state.privacyMode -> "${state.currencySymbol}••••"
                                    totalExpense == 0L -> formatMoney(0L, state.currencySymbol)
                                    else -> "-${formatMoney(totalExpense, state.currencySymbol)}"
                                },
                                style = MaterialTheme.typography.titleMedium.copy(fontFeatureSettings = "tnum"),
                                fontWeight = FontWeight.SemiBold,
                                color = moneyColors.heroOnContent,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }

        item {
            IncomeExpenseBarChartCard(
                rangeKey = selectedRange,
                buckets = timeBuckets,
                selectedIndex = selectedBucketIndex,
                onSelectIndex = { idx ->
                    selectedBucketLabel = timeBuckets.getOrNull(idx)?.detailLabel
                },
                currency = state.currencySymbol,
                privacyMode = state.privacyMode
            )
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Breakdown", style = MaterialTheme.typography.titleMedium)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = breakdownType == TransactionTypes.EXPENSE,
                        onClick = {
                            breakdownType = TransactionTypes.EXPENSE
                            expandedCategoryId = null
                        },
                        label = { Text("Expenses") }
                    )
                    FilterChip(
                        selected = breakdownType == TransactionTypes.INCOME,
                        onClick = {
                            breakdownType = TransactionTypes.INCOME
                            expandedCategoryId = null
                        },
                        label = { Text("Income") }
                    )
                }
            }
        }

        item {
            CategoryBreakdownCard(
                slices = categorySlices,
                totalMinor = breakdownTotal,
                currency = state.currencySymbol,
                privacyMode = state.privacyMode,
                isExpense = breakdownType == TransactionTypes.EXPENSE,
                expandedCategoryId = expandedCategoryId,
                onToggleCategory = { id ->
                    expandedCategoryId = if (expandedCategoryId == id) null else id
                }
            )
        }

        item {
            TagBreakdownCard(
                tags = tagSummaries,
                totalMinor = breakdownTotal,
                currency = state.currencySymbol,
                privacyMode = state.privacyMode,
                isExpense = breakdownType == TransactionTypes.EXPENSE
            )
        }

        item { Spacer(Modifier.height(24.dp)) }
    }
}

@Composable
private fun IncomeExpenseBarChartCard(
    rangeKey: ChartRange,
    buckets: List<TimeBucket>,
    selectedIndex: Int,
    onSelectIndex: (Int) -> Unit,
    currency: String,
    privacyMode: Boolean
) {
    val moneyColors = LocalMoneyColors.current
    val incomeColor = moneyColors.income
    val expenseColor = moneyColors.expense
    val trackColor = if (moneyColors.isLiquidGlass && moneyColors.isDarkTheme) {
        Color.White.copy(alpha = if (moneyColors.isAmoledBlack) 0.08f else 0.11f)
    } else {
        MaterialTheme.colorScheme.surfaceVariant
    }
    val maxMinor = remember(buckets) {
        buckets.maxOfOrNull { max(it.incomeMinor, it.expenseMinor) }?.coerceAtLeast(1L) ?: 1L
    }
    val selectedBucket = buckets.getOrNull(selectedIndex)
    val listState = rememberLazyListState()

    LaunchedEffect(rangeKey, buckets.size) {
        if (buckets.isNotEmpty()) {
            listState.scrollToItem(selectedIndex.coerceIn(0, buckets.lastIndex))
        }
    }

    TaelSurfaceCard(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Income vs. Expense", style = MaterialTheme.typography.titleMedium)
                Row(
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    LegendDot(color = incomeColor, label = "Income")
                    LegendDot(color = expenseColor, label = "Expense")
                }
            }

            if (buckets.isEmpty() || buckets.all { it.incomeMinor == 0L && it.expenseMinor == 0L }) {
                Text(
                    text = "Log transactions in this period to see your cash flow trend.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(vertical = 12.dp)
                )
            } else {
                if (selectedBucket != null) {
                    Surface(
                        color = moneyColors.pillContainer,
                        shape = RoundedCornerShape(14.dp),
                        border = if (moneyColors.isLiquidGlass) taelPillBorder() else null,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = selectedBucket.detailLabel,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            val incText = formatDisplayMoney(selectedBucket.incomeMinor, currency, privacyMode, showPlus = true)
                            val expText = when {
                                privacyMode -> "${currency}••••"
                                selectedBucket.expenseMinor == 0L -> formatMoney(0L, currency)
                                else -> "-${formatMoney(selectedBucket.expenseMinor, currency)}"
                            }
                            Text(
                                text = "$incText  •  $expText",
                                style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.End,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }

                LazyRow(
                    state = listState,
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.Bottom
                ) {
                    itemsIndexed(
                        items = buckets,
                        key = { _, bucket -> bucket.detailLabel }
                    ) { index, bucket ->
                        val isSelected = index == selectedIndex
                        val incomeRatio = (bucket.incomeMinor.toFloat() / maxMinor.toFloat()).coerceIn(0f, 1f)
                        val expenseRatio = (bucket.expenseMinor.toFloat() / maxMinor.toFloat()).coerceIn(0f, 1f)

                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier
                                .widthIn(min = 56.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(
                                    if (isSelected) MaterialTheme.colorScheme.primary.copy(alpha = 0.16f)
                                    else Color.Transparent
                                )
                                .clickable { onSelectIndex(index) }
                                .padding(vertical = 8.dp, horizontal = 6.dp)
                        ) {
                            Canvas(
                                modifier = Modifier
                                    .width(34.dp)
                                    .height(120.dp)
                            ) {
                                val barWidth = size.width * 0.4f
                                val gap = size.width * 0.2f
                                val radius = CornerRadius(6.dp.toPx(), 6.dp.toPx())

                                drawRoundRect(
                                    color = trackColor,
                                    topLeft = Offset(0f, 0f),
                                    size = Size(barWidth, size.height),
                                    cornerRadius = radius
                                )
                                drawRoundRect(
                                    color = trackColor,
                                    topLeft = Offset(barWidth + gap, 0f),
                                    size = Size(barWidth, size.height),
                                    cornerRadius = radius
                                )

                                if (incomeRatio > 0f) {
                                    val barH = (size.height * incomeRatio).coerceAtLeast(6.dp.toPx())
                                    drawRoundRect(
                                        color = incomeColor,
                                        topLeft = Offset(0f, size.height - barH),
                                        size = Size(barWidth, barH),
                                        cornerRadius = radius
                                    )
                                }
                                if (expenseRatio > 0f) {
                                    val barH = (size.height * expenseRatio).coerceAtLeast(6.dp.toPx())
                                    drawRoundRect(
                                        color = expenseColor,
                                        topLeft = Offset(barWidth + gap, size.height - barH),
                                        size = Size(barWidth, barH),
                                        cornerRadius = radius
                                    )
                                }
                            }
                            Spacer(Modifier.height(6.dp))
                            Text(
                                text = bucket.label,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CategoryBreakdownCard(
    slices: List<CategorySlice>,
    totalMinor: Long,
    currency: String,
    privacyMode: Boolean,
    isExpense: Boolean,
    expandedCategoryId: String?,
    onToggleCategory: (String) -> Unit
) {
    val moneyColors = LocalMoneyColors.current
    val progressTrackColor = if (moneyColors.isLiquidGlass && moneyColors.isDarkTheme) {
        Color.White.copy(alpha = if (moneyColors.isAmoledBlack) 0.09f else 0.12f)
    } else {
        MaterialTheme.colorScheme.surfaceVariant
    }
    val nonZeroSlices = remember(slices) { slices.filter { it.amountMinor > 0L } }

    TaelSurfaceCard(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text(
                text = if (isExpense) "Spending by Category" else "Income by Category",
                style = MaterialTheme.typography.titleMedium
            )

            if (nonZeroSlices.isEmpty() || totalMinor <= 0L) {
                Text(
                    text = "No ${if (isExpense) "expenses" else "income"} recorded in this range.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                val totalText = formatDisplayMoney(totalMinor, currency, privacyMode)
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(190.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Canvas(modifier = Modifier.size(170.dp)) {
                        val strokeWidth = 26.dp.toPx()
                        val diameter = size.minDimension - strokeWidth
                        val topLeft = Offset(strokeWidth / 2f, strokeWidth / 2f)
                        val arcSize = Size(diameter, diameter)
                        var startAngle = -90f
                        val baseGap = if (nonZeroSlices.size > 1) 2f else 0f

                        nonZeroSlices.forEach { slice ->
                            val sweep = (slice.amountMinor.toFloat() / totalMinor.toFloat()) * 360f
                            val effectiveGap = min(baseGap, sweep * 0.4f)
                            val drawnSweep = (sweep - effectiveGap).coerceAtLeast(min(sweep, 0.8f))
                            drawArc(
                                color = slice.color,
                                startAngle = startAngle + (effectiveGap / 2f),
                                sweepAngle = drawnSweep,
                                useCenter = false,
                                topLeft = topLeft,
                                size = arcSize,
                                style = Stroke(width = strokeWidth, cap = StrokeCap.Butt)
                            )
                            startAngle += sweep
                        }
                    }

                    Column(
                        modifier = Modifier.width(108.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = if (isExpense) "Total Spent" else "Total Earned",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = totalText,
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontSize = if (totalText.length > 10) 13.sp else 16.sp,
                                fontFeatureSettings = "tnum"
                            ),
                            fontWeight = FontWeight.Bold,
                            textAlign = TextAlign.Center,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    slices.forEachIndexed { idx, slice ->
                        if (idx > 0) HorizontalDivider()
                        val pct = if (totalMinor > 0L) {
                            ((slice.amountMinor.toDouble() / totalMinor.toDouble()) * 100.0).roundToInt()
                        } else {
                            0
                        }
                        val isExpanded = expandedCategoryId == slice.id
                        val hasSubs = slice.subcategories.size > 1 ||
                            (slice.subcategories.size == 1 && slice.subcategories.first().category?.id != slice.category?.id)

                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable(enabled = hasSubs) { onToggleCategory(slice.id) }
                                .padding(vertical = 2.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(10.dp)
                                        .clip(CircleShape)
                                        .background(slice.color)
                                )
                                CategoryAvatar(slice.category, size = 32.dp)
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = slice.name,
                                        style = MaterialTheme.typography.titleSmall,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    if (hasSubs) {
                                        val subCountLabel = if (slice.subcategories.size == 1) {
                                            "1 subcategory"
                                        } else {
                                            "${slice.subcategories.size} subcategories"
                                        }
                                        Text(
                                            text = if (isExpanded) "Hide subcategories" else "$subCountLabel • tap to expand",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                                Column(horizontalAlignment = Alignment.End) {
                                    Text(
                                        text = formatDisplayMoney(slice.amountMinor, currency, privacyMode),
                                        style = MaterialTheme.typography.titleSmall.copy(fontFeatureSettings = "tnum"),
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    Text(
                                        text = "$pct%",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }

                            LinearProgressIndicator(
                                progress = { (slice.amountMinor.toFloat() / totalMinor.toFloat()).coerceIn(0f, 1f) },
                                color = slice.color,
                                trackColor = progressTrackColor,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(6.dp)
                                    .clip(RoundedCornerShape(3.dp))
                            )

                            if (isExpanded && hasSubs) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(start = 24.dp, top = 4.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    slice.subcategories.forEach { sub ->
                                        val subPct = if (slice.amountMinor > 0L) {
                                            ((sub.amountMinor.toDouble() / slice.amountMinor.toDouble()) * 100.0).roundToInt()
                                        } else {
                                            0
                                        }
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            CategoryAvatar(sub.category, size = 24.dp)
                                            Text(
                                                text = sub.name,
                                                style = MaterialTheme.typography.bodySmall,
                                                modifier = Modifier.weight(1f),
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                text = "${formatDisplayMoney(sub.amountMinor, currency, privacyMode)} ($subPct%)",
                                                style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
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
    }
}

@Composable
private fun TagBreakdownCard(
    tags: List<TagSummary>,
    totalMinor: Long,
    currency: String,
    privacyMode: Boolean,
    isExpense: Boolean
) {
    val moneyColors = LocalMoneyColors.current
    val progressTrackColor = if (moneyColors.isLiquidGlass && moneyColors.isDarkTheme) {
        Color.White.copy(alpha = if (moneyColors.isAmoledBlack) 0.09f else 0.12f)
    } else {
        MaterialTheme.colorScheme.surfaceVariant
    }
    TaelSurfaceCard(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = if (isExpense) "Top Expense Tags" else "Top Income Tags",
                style = MaterialTheme.typography.titleMedium
            )

            if (tags.isEmpty()) {
                Text(
                    text = "Add tags to transactions to compare spending across payment methods or projects.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                val maxTagMinor = tags.maxOf { it.amountMinor }.coerceAtLeast(1L)
                tags.take(8).forEach { tag ->
                    val shareOfTotal = if (totalMinor > 0L) {
                        ((tag.amountMinor.toDouble() / totalMinor.toDouble()) * 100.0).roundToInt()
                    } else 0
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "#${tag.name} (${tag.count})",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Medium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            Text(
                                text = "${formatDisplayMoney(tag.amountMinor, currency, privacyMode)} • $shareOfTotal%",
                                style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                        LinearProgressIndicator(
                            progress = { (tag.amountMinor.toFloat() / maxTagMinor.toFloat()).coerceIn(0f, 1f) },
                            color = MaterialTheme.colorScheme.primary,
                            trackColor = progressTrackColor,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.dp)
                                .clip(RoundedCornerShape(3.dp))
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun LegendDot(color: Color, label: String) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Box(
            modifier = Modifier
                .size(8.dp)
                .clip(CircleShape)
                .background(color)
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

private fun buildTimeBuckets(
    transactions: List<TransactionItem>,
    range: ChartRange,
    zone: ZoneId,
    currentMonth: YearMonth,
    locale: Locale
): List<TimeBucket> {
    val shortFmt = monthShortFormatter(locale)
    val shortYearFmt = monthShortYearFormatter(locale)
    val fullFmt = monthFullFormatter(locale)

    if (range == ChartRange.THIS_MONTH) {
        val monthLabel = currentMonth.format(shortFmt)
        val weekIncome = LongArray(4)
        val weekExpense = LongArray(4)
        for (item in transactions) {
            val day = Instant.ofEpochMilli(item.entity.timestamp).atZone(zone).dayOfMonth
            val idx = ((day - 1) / 7).coerceIn(0, 3)
            when (item.entity.type) {
                TransactionTypes.INCOME -> weekIncome[idx] += item.entity.amountMinor
                TransactionTypes.EXPENSE -> weekExpense[idx] += item.entity.amountMinor
            }
        }
        val monthLen = currentMonth.lengthOfMonth()
        val ranges = listOf(
            1..7 to "W1",
            8..14 to "W2",
            15..21 to "W3",
            22..31 to "W4"
        )
        return ranges.mapIndexed { idx, (days, label) ->
            TimeBucket(
                label = label,
                detailLabel = "$monthLabel ${days.first}–${days.last.coerceAtMost(monthLen)}",
                incomeMinor = weekIncome[idx],
                expenseMinor = weekExpense[idx]
            )
        }
    }

    val totalsByMonth = HashMap<YearMonth, LongArray>()
    for (item in transactions) {
        val ym = YearMonth.from(Instant.ofEpochMilli(item.entity.timestamp).atZone(zone))
        val pair = totalsByMonth.getOrPut(ym) { LongArray(2) }
        when (item.entity.type) {
            TransactionTypes.INCOME -> pair[0] += item.entity.amountMinor
            TransactionTypes.EXPENSE -> pair[1] += item.entity.amountMinor
        }
    }

    val months: List<YearMonth> = when (range) {
        ChartRange.THREE_MONTHS -> (2 downTo 0).map { currentMonth.minusMonths(it.toLong()) }
        ChartRange.SIX_MONTHS -> (5 downTo 0).map { currentMonth.minusMonths(it.toLong()) }
        ChartRange.ONE_YEAR -> (11 downTo 0).map { currentMonth.minusMonths(it.toLong()) }
        ChartRange.ALL_TIME -> {
            val existing = totalsByMonth.keys.sorted()
            if (existing.isEmpty()) listOf(currentMonth) else existing
        }
        ChartRange.THIS_MONTH -> listOf(currentMonth)
    }

    val spansMultipleYears = months.size > 1 && months.first().year != months.last().year
    val labelFormatter = if (range == ChartRange.ALL_TIME && spansMultipleYears) {
        shortYearFmt
    } else {
        shortFmt
    }

    return months.map { ym ->
        val pair = totalsByMonth[ym]
        TimeBucket(
            label = ym.format(labelFormatter),
            detailLabel = ym.format(fullFmt),
            incomeMinor = pair?.get(0) ?: 0L,
            expenseMinor = pair?.get(1) ?: 0L
        )
    }
}

private fun buildCategorySlices(transactions: List<TransactionItem>): List<CategorySlice> {
    if (transactions.isEmpty()) return emptyList()
    val groupedByTop = transactions.groupBy { item ->
        item.parentCategory?.id ?: item.category?.id ?: "uncategorized"
    }

    val ranked = groupedByTop.entries
        .map { (topId, items) ->
            val topCat = items.firstNotNullOfOrNull { it.parentCategory }
                ?: items.firstNotNullOfOrNull { it.category }
            val total = items.sumOf { it.entity.amountMinor }
            Triple(topId, topCat, items to total)
        }
        .sortedWith(
            compareByDescending<Triple<String, CategoryEntity?, Pair<List<TransactionItem>, Long>>> { it.third.second }
                .thenBy { it.second?.name ?: "Uncategorized" }
        )

    return ranked.mapIndexed { idx, (topId, topCat, itemsAndTotal) ->
        val (items, total) = itemsAndTotal
        val color = topCat?.colorArgb?.let { Color(it) }
            ?: FallbackChartPalette[idx % FallbackChartPalette.size]

        val subGroups = items.groupBy { it.category?.id ?: "direct" }
        val hasMultipleSubs = subGroups.size > 1
        val subs = subGroups.values
            .map { subItems ->
                val subCat = subItems.firstOrNull()?.category
                val subName = when {
                    subCat == null -> "Direct"
                    hasMultipleSubs && subCat.id == topCat?.id -> "${subCat.name} (Direct)"
                    else -> subCat.name
                }
                SubcategorySlice(
                    category = subCat,
                    name = subName,
                    amountMinor = subItems.sumOf { it.entity.amountMinor }
                )
            }
            .sortedByDescending { it.amountMinor }

        CategorySlice(
            id = topId,
            category = topCat,
            name = topCat?.name ?: "Uncategorized",
            amountMinor = total,
            color = color,
            subcategories = subs
        )
    }
}

private fun buildTagSummaries(transactions: List<TransactionItem>): List<TagSummary> {
    val map = mutableMapOf<String, Triple<String, Long, Int>>()
    transactions.forEach { item ->
        item.tags.forEach { tag ->
            val prev = map[tag.id]
            if (prev == null) {
                map[tag.id] = Triple(tag.name, item.entity.amountMinor, 1)
            } else {
                map[tag.id] = Triple(prev.first, prev.second + item.entity.amountMinor, prev.third + 1)
            }
        }
    }
    return map.entries
        .map { (id, triple) -> TagSummary(id, triple.first, triple.second, triple.third) }
        .sortedByDescending { it.amountMinor }
}
