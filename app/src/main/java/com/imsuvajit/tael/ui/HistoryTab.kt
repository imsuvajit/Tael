package com.imsuvajit.tael.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.InputChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.imsuvajit.tael.MoneyUiState
import com.imsuvajit.tael.TransactionItem
import com.imsuvajit.tael.data.TransactionTypes
import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.time.temporal.ChronoUnit
import java.util.Locale

private fun dayHeaderFormatter(locale: Locale): DateTimeFormatter =
    DateTimeFormatter.ofPattern("EEEE, d MMMM yyyy", locale)


private val StringSetSaver: Saver<Set<String>, Any> = listSaver(
    save = { it.toList() },
    restore = { it.toSet() }
)

@Immutable
private data class DayGroup(
    val date: LocalDate,
    val headerText: String,
    val dayNetMinor: Long,
    val items: List<TransactionItem>
)

private fun formatPillMoney(
    amountMinor: Long,
    currency: String,
    privacyMode: Boolean
): String {
    if (privacyMode) return "${currency}••••"
    val full = formatMoney(amountMinor, currency)
    return if (amountMinor % 100L == 0L && full.endsWith(".00")) {
        full.dropLast(3)
    } else {
        full
    }
}

@Composable
private fun SummaryTriangle(
    pointingUp: Boolean,
    color: Color
) {
    Canvas(modifier = Modifier.size(width = 9.dp, height = 6.dp)) {
        val path = Path().apply {
            if (pointingUp) {
                moveTo(size.width / 2f, 0f)
                lineTo(size.width, size.height)
                lineTo(0f, size.height)
            } else {
                moveTo(0f, 0f)
                lineTo(size.width, 0f)
                lineTo(size.width / 2f, size.height)
            }
            close()
        }
        drawPath(path = path, color = color)
    }
}

@Composable
private fun HistoryMonthTabItem(
    label: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 3.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
            color = if (selected) MaterialTheme.colorScheme.onSurface
            else MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            softWrap = false
        )
        Spacer(Modifier.height(3.dp))
        Box(
            modifier = Modifier
                .width(if (selected) 28.dp else 0.dp)
                .height(3.dp)
                .clip(RoundedCornerShape(2.dp))
                .background(if (selected) MaterialTheme.colorScheme.primary else Color.Transparent)
        )
    }
}

@Composable
private fun HistorySummaryPill(
    expenseMinor: Long,
    incomeMinor: Long,
    txCount: Int,
    currency: String,
    privacyMode: Boolean
) {
    val moneyColors = LocalMoneyColors.current
    val netMinor = incomeMinor - expenseMinor
    val expText = formatPillMoney(expenseMinor, currency, privacyMode)
    val incText = formatPillMoney(incomeMinor, currency, privacyMode)
    val netText = "= ${formatPillMoney(netMinor, currency, privacyMode)}"

    Surface(
        modifier = if (moneyColors.isLiquidGlass) {
            Modifier
                .fillMaxWidth()
                .liquidGlassSurface(shape = RoundedCornerShape(18.dp), borderWidth = 1.25.dp)
        } else {
            Modifier.fillMaxWidth()
        },
        shape = RoundedCornerShape(18.dp),
        color = if (moneyColors.isLiquidGlass) Color.Transparent else moneyColors.pillContainer,
        contentColor = MaterialTheme.colorScheme.onSurface,
        border = if (moneyColors.isLiquidGlass) null else BorderStroke(1.dp, moneyColors.cardBorder)
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp)
        ) {
            val fontScale = LocalDensity.current.fontScale.coerceAtLeast(1f)
            val availableDp = maxWidth.value
            val totalChars = expText.length + incText.length + netText.length
            val fitsRegularSingleRow = (totalChars * 8.2f * fontScale + 46f) <= availableDp
            val fitsCompactSingleRow = (totalChars * 7.2f * fontScale + 42f) <= availableDp

            if (fitsRegularSingleRow || fitsCompactSingleRow) {
                val fontSize = if (fitsRegularSingleRow) 14.sp else 12.5.sp
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        SummaryTriangle(pointingUp = false, color = moneyColors.expense)
                        Text(
                            text = expText,
                            style = MaterialTheme.typography.labelLarge.copy(
                                fontSize = fontSize,
                                fontFeatureSettings = "tnum"
                            ),
                            fontWeight = FontWeight.Medium,
                            color = moneyColors.expense,
                            maxLines = 1,
                            softWrap = false
                        )
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        SummaryTriangle(pointingUp = true, color = moneyColors.income)
                        Text(
                            text = incText,
                            style = MaterialTheme.typography.labelLarge.copy(
                                fontSize = fontSize,
                                fontFeatureSettings = "tnum"
                            ),
                            fontWeight = FontWeight.Medium,
                            color = moneyColors.income,
                            maxLines = 1,
                            softWrap = false
                        )
                    }

                    Text(
                        text = netText,
                        style = MaterialTheme.typography.labelLarge.copy(
                            fontSize = fontSize,
                            fontFeatureSettings = "tnum"
                        ),
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        softWrap = false
                    )
                }
            } else {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                            modifier = Modifier.weight(1f, fill = false)
                        ) {
                            SummaryTriangle(pointingUp = false, color = moneyColors.expense)
                            Text(
                                text = expText,
                                style = MaterialTheme.typography.labelLarge.copy(fontFeatureSettings = "tnum"),
                                fontWeight = FontWeight.Medium,
                                color = moneyColors.expense,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Spacer(Modifier.width(12.dp))
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                            modifier = Modifier.weight(1f, fill = false)
                        ) {
                            SummaryTriangle(pointingUp = true, color = moneyColors.income)
                            Text(
                                text = incText,
                                style = MaterialTheme.typography.labelLarge.copy(fontFeatureSettings = "tnum"),
                                fontWeight = FontWeight.Medium,
                                color = moneyColors.income,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    HorizontalDivider(
                        thickness = 0.5.dp,
                        color = moneyColors.cardBorder.copy(alpha = 0.8f)
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "$txCount transaction${if (txCount == 1) "" else "s"}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = netText,
                            style = MaterialTheme.typography.labelLarge.copy(fontFeatureSettings = "tnum"),
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun HistoryTab(
    state: MoneyUiState,
    is24Hour: Boolean,
    resumeSignal: Int,
    searchExpanded: Boolean,
    onSearchExpandedChange: (Boolean) -> Unit,
    showDateDialog: Boolean,
    onShowDateDialogChange: (Boolean) -> Unit,
    showFilterSheet: Boolean,
    onShowFilterSheetChange: (Boolean) -> Unit,
    selectionMode: Boolean,
    onSelectionModeChange: (Boolean) -> Unit,
    onHeaderMetricsChange: (count: Int, activeFilters: Int, isSpecialDate: Boolean, hasQuery: Boolean) -> Unit,
    modifier: Modifier = Modifier,
    onTransactionClick: (TransactionItem) -> Unit,
    onEditTransaction: (TransactionItem) -> Unit,
    onViewReceipt: (String) -> Unit,
    onDeleteTransactions: (Set<String>) -> Unit,
    onBulkEditTransactions: (Set<String>, String?, String?, Set<String>, Set<String>) -> Unit
) {
    val moneyColors = LocalMoneyColors.current
    val zone = remember(resumeSignal) { ZoneId.systemDefault() }
    val locale = remember(resumeSignal) { Locale.getDefault() }
    val dayHeaderFmt = remember(locale) { dayHeaderFormatter(locale) }
    val currentYm = remember(state.currentDate) { YearMonth.from(state.currentDate) }

    var searchQuery by rememberSaveable { mutableStateOf("") }
    var dateMode by rememberSaveable { mutableStateOf(HistoryDateMode.MONTH) }
    var selectedDayUtc by rememberSaveable { mutableStateOf<Long?>(null) }
    var selectedYear by rememberSaveable { mutableIntStateOf(state.currentDate.year) }
    var selectedMonth by rememberSaveable { mutableIntStateOf(state.currentDate.monthValue) }
    var customStartUtc by rememberSaveable { mutableStateOf<Long?>(null) }
    var customEndUtc by rememberSaveable { mutableStateOf<Long?>(null) }

    var typeFilter by rememberSaveable { mutableStateOf("ALL") }
    var onlyWithReceipt by rememberSaveable { mutableStateOf(false) }
    var selectedCategoryIds by rememberSaveable(stateSaver = StringSetSaver) {
        mutableStateOf(emptySet())
    }
    var selectedTagIds by rememberSaveable(stateSaver = StringSetSaver) {
        mutableStateOf(emptySet())
    }

    var selectedTxIds by rememberSaveable(stateSaver = StringSetSaver) {
        mutableStateOf(emptySet())
    }
    var showBulkEditDialog by rememberSaveable { mutableStateOf(false) }
    var showBulkDeleteConfirm by rememberSaveable { mutableStateOf(false) }

    var visibleLimit by rememberSaveable { mutableIntStateOf(60) }
    val searchFocusRequester = remember { FocusRequester() }

    val availableMonths = remember(state.transactions, currentYm, selectedYear, selectedMonth, dateMode, zone) {
        val txMonths = state.transactions.mapTo(HashSet()) {
            YearMonth.from(Instant.ofEpochMilli(it.entity.timestamp).atZone(zone))
        }
        val selectedYm = if (dateMode == HistoryDateMode.MONTH) YearMonth.of(selectedYear, selectedMonth) else currentYm
        val minYm = listOfNotNull(txMonths.minOrNull(), currentYm.minusMonths(5), selectedYm).min()
        val maxYm = listOfNotNull(txMonths.maxOrNull(), currentYm, selectedYm).max()
        val span = ChronoUnit.MONTHS.between(minYm, maxYm)
        if (span in 0..240) {
            buildList(span.toInt() + 1) {
                var cursor = minYm
                while (!cursor.isAfter(maxYm)) {
                    add(cursor)
                    cursor = cursor.plusMonths(1)
                }
            }
        } else {
            (txMonths + currentYm + selectedYm).sorted()
        }
    }

    val monthRowState = rememberLazyListState()
    var hasScrolledMonthStrip by remember { mutableStateOf(false) }
    val selectedMonthIndex = remember(availableMonths, dateMode, selectedYear, selectedMonth) {
        if (dateMode == HistoryDateMode.MONTH) {
            availableMonths.indexOf(YearMonth.of(selectedYear, selectedMonth))
        } else {
            -1
        }
    }

    LaunchedEffect(selectedMonthIndex, availableMonths.size) {
        if (selectedMonthIndex >= 0) {
            val target = (selectedMonthIndex - 1).coerceAtLeast(0)
            if (!hasScrolledMonthStrip) {
                monthRowState.scrollToItem(target)
                hasScrolledMonthStrip = true
            } else {
                monthRowState.animateScrollToItem(target)
            }
        }
    }

    BackHandler(enabled = selectionMode) {
        onSelectionModeChange(false)
        selectedTxIds = emptySet()
        showBulkEditDialog = false
        showBulkDeleteConfirm = false
    }

    BackHandler(enabled = searchExpanded && !selectionMode) {
        onSearchExpandedChange(false)
    }

    LaunchedEffect(state.categories) {
        if (selectedCategoryIds.isNotEmpty()) {
            val activeIds = state.categories.mapTo(HashSet()) { it.id }
            val pruned = selectedCategoryIds.filterTo(HashSet()) { it in activeIds }
            if (pruned.size != selectedCategoryIds.size) {
                selectedCategoryIds = pruned
            }
        }
    }

    LaunchedEffect(state.tags) {
        if (selectedTagIds.isNotEmpty()) {
            val activeIds = state.tags.mapTo(HashSet()) { it.id }
            val pruned = selectedTagIds.filterTo(HashSet()) { it in activeIds }
            if (pruned.size != selectedTagIds.size) {
                selectedTagIds = pruned
            }
        }
    }

    val activeFilterCount = (if (typeFilter != "ALL") 1 else 0) +
        (if (onlyWithReceipt) 1 else 0) +
        selectedCategoryIds.size +
        selectedTagIds.size

    val isSpecialDateFilter = dateMode == HistoryDateMode.DAY ||
        dateMode == HistoryDateMode.YEAR ||
        dateMode == HistoryDateMode.CUSTOM

    val dateChipLabel = when (dateMode) {
        HistoryDateMode.ALL, HistoryDateMode.MONTH -> null
        HistoryDateMode.DAY -> selectedDayUtc?.let { formatUtcFullDate(it) }
        HistoryDateMode.YEAR -> selectedYear.toString()
        HistoryDateMode.CUSTOM -> {
            val startUtc = customStartUtc
            val endUtc = customEndUtc
            if (startUtc != null && endUtc != null) {
                "${formatCompactDate(startUtc)} – ${formatCompactDate(endUtc)}"
            } else null
        }
    }

    val hasAnyFilter = searchQuery.isNotBlank() || isSpecialDateFilter || activeFilterCount > 0
    val hasVisibleFilterChips = (searchQuery.isNotBlank() && !searchExpanded) ||
        dateChipLabel != null ||
        activeFilterCount > 0

    val filtered = remember(
        state.transactions,
        searchQuery,
        dateMode,
        selectedDayUtc,
        selectedYear,
        selectedMonth,
        customStartUtc,
        customEndUtc,
        typeFilter,
        onlyWithReceipt,
        selectedCategoryIds,
        selectedTagIds,
        zone
    ) {
        val q = searchQuery.trim().lowercase()
        val startUtc = customStartUtc
        val endUtc = customEndUtc
        val customRange = if (dateMode == HistoryDateMode.CUSTOM && startUtc != null && endUtc != null) {
            utcDateMillisToLocalRange(minOf(startUtc, endUtc), maxOf(startUtc, endUtc))
        } else null
        val targetDay = selectedDayUtc?.let { Instant.ofEpochMilli(it).atZone(ZoneOffset.UTC).toLocalDate() }

        state.transactions.filter { item ->
            val matchesType = typeFilter == "ALL" || item.entity.type == typeFilter
            val matchesReceipt = !onlyWithReceipt || !item.entity.receiptFilename.isNullOrBlank()
            val matchesCategory = selectedCategoryIds.isEmpty() ||
                (item.category?.id in selectedCategoryIds) ||
                (item.parentCategory?.id in selectedCategoryIds)
            val matchesTags = selectedTagIds.isEmpty() ||
                selectedTagIds.all { reqId -> item.tags.any { it.id == reqId } }

            val itemDate = Instant.ofEpochMilli(item.entity.timestamp).atZone(zone).toLocalDate()
            val matchesDate = when (dateMode) {
                HistoryDateMode.ALL -> true
                HistoryDateMode.DAY -> targetDay == null || itemDate == targetDay
                HistoryDateMode.MONTH -> itemDate.year == selectedYear && itemDate.monthValue == selectedMonth
                HistoryDateMode.YEAR -> itemDate.year == selectedYear
                HistoryDateMode.CUSTOM -> customRange == null || item.entity.timestamp in customRange.first..customRange.second
            }

            val matchesQuery = q.isEmpty() ||
                (item.entity.note?.lowercase()?.contains(q) == true) ||
                (item.category?.name?.lowercase()?.contains(q) == true) ||
                (item.parentCategory?.name?.lowercase()?.contains(q) == true) ||
                item.tags.any { it.name.lowercase().contains(q) }

            matchesType && matchesReceipt && matchesCategory && matchesTags && matchesDate && matchesQuery
        }
    }

    LaunchedEffect(filtered.size, activeFilterCount, isSpecialDateFilter, searchQuery) {
        onHeaderMetricsChange(
            filtered.size,
            activeFilterCount,
            isSpecialDateFilter,
            searchQuery.isNotBlank()
        )
    }

    LaunchedEffect(filtered, selectionMode, selectedTxIds) {
        if (!selectionMode) {
            if (selectedTxIds.isNotEmpty()) selectedTxIds = emptySet()
            showBulkEditDialog = false
            showBulkDeleteConfirm = false
            return@LaunchedEffect
        }
        var currentSelected = selectedTxIds
        if (currentSelected.isNotEmpty()) {
            val filteredIds = filtered.mapTo(HashSet()) { it.entity.id }
            val pruned = currentSelected.filterTo(HashSet()) { it in filteredIds }
            if (pruned.size != currentSelected.size) {
                currentSelected = pruned
                selectedTxIds = pruned
            }
        }
        if (currentSelected.isEmpty()) {
            showBulkEditDialog = false
            showBulkDeleteConfirm = false
        }
        if (filtered.isEmpty()) {
            onSelectionModeChange(false)
            selectedTxIds = emptySet()
            showBulkEditDialog = false
            showBulkDeleteConfirm = false
        }
    }

    LaunchedEffect(
        searchQuery,
        dateMode,
        selectedDayUtc,
        selectedYear,
        selectedMonth,
        customStartUtc,
        customEndUtc,
        typeFilter,
        onlyWithReceipt,
        selectedCategoryIds,
        selectedTagIds
    ) {
        visibleLimit = 60
    }

    val visibleSlice = remember(filtered, visibleLimit, zone) {
        if (filtered.size <= visibleLimit) {
            filtered
        } else {
            val boundaryDate = Instant.ofEpochMilli(filtered[visibleLimit - 1].entity.timestamp)
                .atZone(zone)
                .toLocalDate()
            var endIdx = visibleLimit
            while (endIdx < filtered.size &&
                Instant.ofEpochMilli(filtered[endIdx].entity.timestamp).atZone(zone).toLocalDate() == boundaryDate
            ) {
                endIdx++
            }
            filtered.take(endIdx)
        }
    }
    val remainingCount = (filtered.size - visibleSlice.size).coerceAtLeast(0)

    val dayGroups = remember(visibleSlice, zone, dayHeaderFmt) {
        visibleSlice
            .groupBy { item ->
                Instant.ofEpochMilli(item.entity.timestamp).atZone(zone).toLocalDate()
            }
            .map { (date, dayItems) ->
                val dayNet = dayItems.sumOf {
                    if (it.entity.type == TransactionTypes.INCOME) it.entity.amountMinor else -it.entity.amountMinor
                }
                DayGroup(
                    date = date,
                    headerText = date.format(dayHeaderFmt),
                    dayNetMinor = dayNet,
                    items = dayItems
                )
            }
    }

    val filteredIncome = remember(filtered) {
        filtered.filter { it.entity.type == TransactionTypes.INCOME }.sumOf { it.entity.amountMinor }
    }
    val filteredExpense = remember(filtered) {
        filtered.filter { it.entity.type == TransactionTypes.EXPENSE }.sumOf { it.entity.amountMinor }
    }

    val selectedNetMinor = remember(filtered, selectedTxIds) {
        if (selectedTxIds.isEmpty()) 0L
        else filtered
            .asSequence()
            .filter { it.entity.id in selectedTxIds }
            .sumOf { if (it.entity.type == TransactionTypes.INCOME) it.entity.amountMinor else -it.entity.amountMinor }
    }

    Column(modifier = modifier.fillMaxSize()) {
        AnimatedVisibility(
            visible = searchExpanded,
            enter = expandVertically() + fadeIn(),
            exit = shrinkVertically() + fadeOut()
        ) {
            LaunchedEffect(Unit) {
                runCatching { searchFocusRequester.requestFocus() }
            }
            AppPillTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = "Search notes, categories, tags...",
                trailingIcon = {
                    IconButton(
                        onClick = {
                            if (searchQuery.isNotEmpty()) {
                                searchQuery = ""
                            } else {
                                onSearchExpandedChange(false)
                            }
                        },
                        modifier = Modifier.size(32.dp)
                    ) {
                        Icon(
                            Icons.Rounded.Close,
                            contentDescription = if (searchQuery.isNotEmpty()) "Clear search" else "Close search",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 16.dp, end = 16.dp, top = 2.dp, bottom = 6.dp)
                    .focusRequester(searchFocusRequester)
            )
        }

        LazyColumn(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 2.dp, bottom = 10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
        item(key = "month_strip") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                HistoryMonthTabItem(
                    label = "All",
                    selected = dateMode == HistoryDateMode.ALL,
                    onClick = { dateMode = HistoryDateMode.ALL }
                )
                Box(
                    modifier = Modifier
                        .padding(horizontal = 4.dp)
                        .width(1.dp)
                        .height(18.dp)
                        .background(moneyColors.cardBorder)
                )
                LazyRow(
                    state = monthRowState,
                    modifier = Modifier.weight(1f),
                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    items(availableMonths, key = { "${it.year}-${it.monthValue}" }) { ym ->
                        val isSelected = dateMode == HistoryDateMode.MONTH &&
                            selectedYear == ym.year &&
                            selectedMonth == ym.monthValue
                        val monthLabel = if (ym.year == state.currentDate.year) {
                            ym.month.getDisplayName(TextStyle.FULL, locale)
                        } else {
                            val shortMonth = ym.month.getDisplayName(TextStyle.SHORT, locale)
                            val shortYear = (ym.year % 100).toString().padStart(2, '0')
                            "$shortMonth '$shortYear"
                        }
                        HistoryMonthTabItem(
                            label = monthLabel,
                            selected = isSelected,
                            onClick = {
                                selectedYear = ym.year
                                selectedMonth = ym.monthValue
                                dateMode = HistoryDateMode.MONTH
                            }
                        )
                    }
                }
            }
        }

        if (hasVisibleFilterChips) {
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (searchQuery.isNotBlank() && !searchExpanded) {
                        InputChip(
                            selected = true,
                            onClick = { searchQuery = "" },
                            label = { Text("“${searchQuery.trim()}”") },
                            trailingIcon = { Icon(Icons.Rounded.Close, contentDescription = "Clear search", modifier = Modifier.size(16.dp)) }
                        )
                    }
                    if (dateChipLabel != null) {
                        InputChip(
                            selected = true,
                            onClick = { dateMode = HistoryDateMode.ALL },
                            label = { Text(dateChipLabel) },
                            trailingIcon = { Icon(Icons.Rounded.Close, contentDescription = "Clear date", modifier = Modifier.size(16.dp)) }
                        )
                    }
                    if (typeFilter != "ALL") {
                        InputChip(
                            selected = true,
                            onClick = { typeFilter = "ALL" },
                            label = { Text(if (typeFilter == TransactionTypes.EXPENSE) "Expenses" else "Income") },
                            trailingIcon = { Icon(Icons.Rounded.Close, contentDescription = "Clear type", modifier = Modifier.size(16.dp)) }
                        )
                    }
                    if (onlyWithReceipt) {
                        InputChip(
                            selected = true,
                            onClick = { onlyWithReceipt = false },
                            label = { Text("🧾 Has Receipt") },
                            trailingIcon = { Icon(Icons.Rounded.Close, contentDescription = "Clear receipt", modifier = Modifier.size(16.dp)) }
                        )
                    }
                    if (selectedCategoryIds.isNotEmpty()) {
                        InputChip(
                            selected = true,
                            onClick = { selectedCategoryIds = emptySet() },
                            label = { Text("${selectedCategoryIds.size} Categories") },
                            trailingIcon = { Icon(Icons.Rounded.Close, contentDescription = "Clear categories", modifier = Modifier.size(16.dp)) }
                        )
                    }
                    if (selectedTagIds.isNotEmpty()) {
                        InputChip(
                            selected = true,
                            onClick = { selectedTagIds = emptySet() },
                            label = { Text("${selectedTagIds.size} Tags") },
                            trailingIcon = { Icon(Icons.Rounded.Close, contentDescription = "Clear tags", modifier = Modifier.size(16.dp)) }
                        )
                    }
                    TextButton(onClick = {
                        searchQuery = ""
                        if (isSpecialDateFilter) {
                            dateMode = HistoryDateMode.ALL
                        }
                        typeFilter = "ALL"
                        onlyWithReceipt = false
                        selectedCategoryIds = emptySet()
                        selectedTagIds = emptySet()
                    }) {
                        Text("Reset All")
                    }
                }
            }
        }

        if (selectionMode) {
            item(key = "selection_bar") {
                val allSelected = filtered.isNotEmpty() && selectedTxIds.size == filtered.size
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
                    ),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f))
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                IconButton(
                                    onClick = {
                                        onSelectionModeChange(false)
                                        selectedTxIds = emptySet()
                                    },
                                    modifier = Modifier.size(32.dp)
                                ) {
                                    Icon(Icons.Rounded.Close, contentDescription = "Exit selection")
                                }
                                Column {
                                    Text(
                                        text = "${selectedTxIds.size} of ${filtered.size} selected",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    if (selectedTxIds.isNotEmpty()) {
                                        Text(
                                            text = "Net: ${formatDisplayMoney(selectedNetMinor, state.currencySymbol, state.privacyMode, showPlus = true)}",
                                            style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }

                            TextButton(
                                onClick = {
                                    selectedTxIds = if (allSelected) {
                                        emptySet()
                                    } else {
                                        filtered.mapTo(HashSet()) { it.entity.id }
                                    }
                                }
                            ) {
                                Text(if (allSelected) "Deselect All" else "Select All")
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            FilledTonalButton(
                                enabled = selectedTxIds.isNotEmpty(),
                                onClick = {
                                    if (selectedTxIds.size == 1) {
                                        val singleId = selectedTxIds.first()
                                        val target = filtered.firstOrNull { it.entity.id == singleId }
                                        onSelectionModeChange(false)
                                        selectedTxIds = emptySet()
                                        if (target != null) {
                                            onEditTransaction(target)
                                        }
                                    } else {
                                        showBulkEditDialog = true
                                    }
                                },
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Rounded.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(if (selectedTxIds.size == 1) "Edit" else "Bulk Edit")
                            }

                            OutlinedButton(
                                enabled = selectedTxIds.isNotEmpty(),
                                onClick = { showBulkDeleteConfirm = true },
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.6f)),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(
                                    Icons.Rounded.Delete,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.error,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(Modifier.width(6.dp))
                                Text("Delete", color = MaterialTheme.colorScheme.error)
                            }
                        }
                    }
                }
            }
        } else {
            item(key = "history_summary") {
                HistorySummaryPill(
                    expenseMinor = filteredExpense,
                    incomeMinor = filteredIncome,
                    txCount = filtered.size,
                    currency = state.currencySymbol,
                    privacyMode = state.privacyMode
                )
            }
        }

        if (filtered.isEmpty()) {
            item {
                TaelSurfaceCard(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = if (dateMode == HistoryDateMode.MONTH && !hasAnyFilter) {
                            "No transactions in ${YearMonth.of(selectedYear, selectedMonth).month.getDisplayName(TextStyle.FULL, locale)} $selectedYear."
                        } else {
                            "No matching transactions found."
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(20.dp)
                    )
                }
            }
        } else {
            dayGroups.forEachIndexed { groupIdx, group ->
                item(key = "day_group_${group.date}") {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = if (groupIdx == 0) 4.dp else 8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 2.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = group.headerText,
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = formatDisplayMoney(group.dayNetMinor, state.currencySymbol, state.privacyMode, showPlus = true),
                                style = MaterialTheme.typography.labelLarge.copy(fontFeatureSettings = "tnum"),
                                fontWeight = FontWeight.SemiBold,
                                color = if (group.dayNetMinor >= 0) moneyColors.income else moneyColors.expense
                            )
                        }

                        TaelSurfaceCard(
                            modifier = Modifier.fillMaxWidth(),
                            border = if (moneyColors.isLiquidGlass) null else BorderStroke(1.dp, moneyColors.cardBorder)
                        ) {
                            Column(modifier = Modifier.fillMaxWidth()) {
                                group.items.forEachIndexed { idx, item ->
                                    key(item.entity.id) {
                                        if (idx > 0) {
                                            HorizontalDivider(
                                                modifier = Modifier.padding(
                                                    start = if (selectionMode) 94.dp else 62.dp,
                                                    end = 12.dp
                                                ),
                                                thickness = 0.75.dp,
                                                color = moneyColors.cardBorder.copy(alpha = 0.85f)
                                            )
                                        }
                                        val isSelected = item.entity.id in selectedTxIds
                                        TransactionRowContent(
                                            item = item,
                                            currency = state.currencySymbol,
                                            privacyMode = state.privacyMode,
                                            showDate = false,
                                            is24Hour = is24Hour,
                                            selectionMode = selectionMode,
                                            isSelected = isSelected,
                                            onClick = {
                                                if (selectionMode) {
                                                    selectedTxIds = if (isSelected) selectedTxIds - item.entity.id else selectedTxIds + item.entity.id
                                                } else {
                                                    onTransactionClick(item)
                                                }
                                            },
                                            onLongClick = {
                                                if (!selectionMode) {
                                                    onSelectionModeChange(true)
                                                    selectedTxIds = setOf(item.entity.id)
                                                } else {
                                                    selectedTxIds = if (isSelected) selectedTxIds - item.entity.id else selectedTxIds + item.entity.id
                                                }
                                            },
                                            onViewReceipt = onViewReceipt
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            if (remainingCount > 0) {
                item(key = "load_more") {
                    OutlinedButton(
                        onClick = { visibleLimit += 60 },
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 4.dp)
                    ) {
                        Text("Load more ($remainingCount remaining)")
                    }
                }
            }
        }
        item { Spacer(Modifier.height(72.dp)) }
        }
    }

    if (showBulkEditDialog && selectedTxIds.isNotEmpty()) {
        BulkEditTransactionsDialog(
            selectedCount = selectedTxIds.size,
            categories = state.categories,
            tags = state.tags,
            onDismiss = { showBulkEditDialog = false },
            onApply = { newType, newCategoryId, addTagIds, removeTagIds ->
                val targetIds = selectedTxIds
                showBulkEditDialog = false
                onSelectionModeChange(false)
                selectedTxIds = emptySet()
                onBulkEditTransactions(targetIds, newType, newCategoryId, addTagIds, removeTagIds)
            }
        )
    }

    if (showBulkDeleteConfirm && selectedTxIds.isNotEmpty()) {
        val count = selectedTxIds.size
        AlertDialog(
            onDismissRequest = { showBulkDeleteConfirm = false },
            title = { Text("Delete $count Transaction${if (count == 1) "" else "s"}?") },
            text = {
                Text("This will remove the selected $count entr${if (count == 1) "y" else "ies"} from your ledger and sync the deletion across devices.")
            },
            confirmButton = {
                TextButton(onClick = {
                    val targetIds = selectedTxIds
                    showBulkDeleteConfirm = false
                    onSelectionModeChange(false)
                    selectedTxIds = emptySet()
                    onDeleteTransactions(targetIds)
                }) {
                    Text("Delete", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { showBulkDeleteConfirm = false }) { Text("Cancel") }
            }
        )
    }

    if (showDateDialog) {
        DateFilterDialog(
            currentMode = dateMode,
            selectedDayUtc = selectedDayUtc,
            selectedYear = selectedYear,
            selectedMonth = selectedMonth,
            customStartUtc = customStartUtc,
            customEndUtc = customEndUtc,
            onDismiss = { onShowDateDialogChange(false) },
            onApplyAll = { dateMode = HistoryDateMode.ALL },
            onApplyDay = { utc ->
                selectedDayUtc = utc
                dateMode = HistoryDateMode.DAY
            },
            onApplyMonth = { y, m ->
                selectedYear = y
                selectedMonth = m
                dateMode = HistoryDateMode.MONTH
            },
            onApplyYear = { y ->
                selectedYear = y
                dateMode = HistoryDateMode.YEAR
            },
            onApplyCustomRange = { s, e ->
                customStartUtc = s
                customEndUtc = e
                dateMode = HistoryDateMode.CUSTOM
            }
        )
    }

    if (showFilterSheet) {
        HistoryFilterSheet(
            categories = state.categories,
            tags = state.tags,
            typeFilter = typeFilter,
            onlyWithReceipt = onlyWithReceipt,
            selectedCategoryIds = selectedCategoryIds,
            selectedTagIds = selectedTagIds,
            onTypeFilterChange = { typeFilter = it },
            onOnlyWithReceiptChange = { onlyWithReceipt = it },
            onSelectedCategoryIdsChange = { selectedCategoryIds = it },
            onSelectedTagIdsChange = { selectedTagIds = it },
            onClearAll = {
                typeFilter = "ALL"
                onlyWithReceipt = false
                selectedCategoryIds = emptySet()
                selectedTagIds = emptySet()
            },
            onDismiss = { onShowFilterSheetChange(false) }
        )
    }
}
