package com.imsuvajit.tael.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DateRange
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Button
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DateRangePicker
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimeInput
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberDateRangePickerState
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.imsuvajit.tael.data.CategoryEntity
import com.imsuvajit.tael.data.TagEntity
import com.imsuvajit.tael.data.TransactionTypes
import java.time.Month
import java.time.format.TextStyle
import java.util.Locale

private val StringSetSaver = Saver<Set<String>, ArrayList<String>>(
    save = { ArrayList(it) },
    restore = { it.toSet() }
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TransactionTimePickerDialog(
    initialHour: Int,
    initialMinute: Int,
    is24Hour: Boolean,
    onDismiss: () -> Unit,
    onConfirm: (hour: Int, minute: Int) -> Unit
) {
    val timeState = rememberTimePickerState(
        initialHour = initialHour,
        initialMinute = initialMinute,
        is24Hour = is24Hour
    )
    var useKeyboardInput by rememberSaveable { mutableStateOf(false) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        TaelGlassDialogSurface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp),
            shape = MaterialTheme.shapes.extraLarge
        ) {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Select Time", style = MaterialTheme.typography.titleLarge)
                    TextButton(onClick = { useKeyboardInput = !useKeyboardInput }) {
                        Text(if (useKeyboardInput) "Clock Dial" else "Type Time")
                    }
                }

                if (useKeyboardInput) {
                    TimeInput(state = timeState)
                } else {
                    TimePicker(state = timeState)
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    TextButton(onClick = onDismiss) { Text("Cancel") }
                    Spacer(Modifier.width(8.dp))
                    Button(onClick = { onConfirm(timeState.hour, timeState.minute) }) {
                        Text("OK")
                    }
                }
            }
        }
    }
}

@Composable
fun CurrencyPickerDialog(
    selectedSymbol: String,
    selectedCode: String,
    onDismiss: () -> Unit,
    onSelect: (symbol: String, code: String) -> Unit
) {
    val moneyColors = LocalMoneyColors.current
    var search by rememberSaveable { mutableStateOf("") }
    var customSymbol by rememberSaveable { mutableStateOf("") }

    val filtered = remember(search) {
        val q = search.trim().lowercase(Locale.US)
        if (q.isEmpty()) {
            CurrencyRegistry.all
        } else {
            CurrencyRegistry.all.filter {
                it.code.lowercase(Locale.US).contains(q) ||
                    it.name.lowercase(Locale.US).contains(q) ||
                    it.symbol.lowercase(Locale.US).contains(q)
            }
        }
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
                    .heightIn(max = 580.dp)
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Select Currency", style = MaterialTheme.typography.titleLarge)
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Rounded.Close, contentDescription = "Close")
                    }
                }

                AppPillTextField(
                    value = search,
                    onValueChange = { search = it },
                    placeholder = "Search code, name, or symbol...",
                    trailingIcon = {
                        if (search.isNotEmpty()) {
                            IconButton(onClick = { search = "" }, modifier = Modifier.size(32.dp)) {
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

                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f, fill = false)
                        .heightIn(max = 340.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    items(filtered, key = { it.code }) { option ->
                        val isSelected = option.code.equals(selectedCode, ignoreCase = true) ||
                            (selectedCode != "CUSTOM" && option.symbol == selectedSymbol && selectedCode.isBlank())
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = if (isSelected) {
                                MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f)
                            } else {
                                moneyColors.pillContainer.copy(alpha = 0.65f)
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .clickable {
                                    onSelect(option.symbol, option.code)
                                    onDismiss()
                                }
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(36.dp)
                                        .clip(CircleShape)
                                        .background(MaterialTheme.colorScheme.surfaceVariant),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = option.symbol,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1
                                    )
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = option.code,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    Text(
                                        text = option.name,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                if (isSelected) {
                                    Icon(
                                        Icons.Rounded.Check,
                                        contentDescription = "Selected",
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                HorizontalDivider()

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    AppPillTextField(
                        value = customSymbol,
                        onValueChange = { if (it.length <= 4) customSymbol = it },
                        placeholder = "Custom symbol (e.g. Rs.)",
                        modifier = Modifier.weight(1f)
                    )
                    FilledTonalButton(
                        enabled = customSymbol.isNotBlank(),
                        onClick = {
                            onSelect(customSymbol.trim(), "CUSTOM")
                            onDismiss()
                        }
                    ) {
                        Text("Use")
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TagPickerDialog(
    tags: List<TagEntity>,
    selectedTagIds: Set<String>,
    frequentTagIds: List<String> = emptyList(),
    onSelectedTagIdsChange: (Set<String>) -> Unit,
    onCreateTag: (String, (String) -> Unit) -> Unit,
    onDismiss: () -> Unit
) {
    var search by rememberSaveable { mutableStateOf("") }
    var newTagName by rememberSaveable { mutableStateOf("") }
    val currentSelectedTagIds by rememberUpdatedState(selectedTagIds)
    val currentOnSelectedTagIdsChange by rememberUpdatedState(onSelectedTagIdsChange)

    val frequentOrder = remember(frequentTagIds) {
        frequentTagIds.withIndex().associate { it.value to it.index }
    }

    val filtered = remember(tags, search, selectedTagIds, frequentOrder) {
        val q = search.trim().lowercase(Locale.US)
        val base = if (q.isEmpty()) tags else tags.filter { it.name.lowercase(Locale.US).contains(q) }
        base.sortedWith(
            compareByDescending<TagEntity> { it.id in selectedTagIds }
                .thenBy { frequentOrder[it.id] ?: Int.MAX_VALUE }
                .thenBy { it.name.lowercase(Locale.US) }
        )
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
                    .heightIn(max = 560.dp)
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (selectedTagIds.isEmpty()) "Select Tags" else "Select Tags (${selectedTagIds.size})",
                        style = MaterialTheme.typography.titleLarge
                    )
                    if (selectedTagIds.isNotEmpty()) {
                        TextButton(onClick = { onSelectedTagIdsChange(emptySet()) }) {
                            Text("Clear")
                        }
                    } else {
                        IconButton(onClick = onDismiss) {
                            Icon(Icons.Rounded.Close, contentDescription = "Close")
                        }
                    }
                }

                if (tags.size > 6) {
                    AppPillTextField(
                        value = search,
                        onValueChange = { search = it },
                        placeholder = "Search tags...",
                        trailingIcon = {
                            if (search.isNotEmpty()) {
                                IconButton(onClick = { search = "" }, modifier = Modifier.size(32.dp)) {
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

                Column(
                    modifier = Modifier
                        .weight(1f, fill = false)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (filtered.isEmpty()) {
                        Text(
                            text = if (tags.isEmpty()) "No tags yet. Create your first tag below." else "No matching tags.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(vertical = 8.dp)
                        )
                    } else {
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            filtered.forEach { tag ->
                                val isSelected = tag.id in selectedTagIds
                                FilterChip(
                                    selected = isSelected,
                                    onClick = {
                                        onSelectedTagIdsChange(
                                            if (isSelected) selectedTagIds - tag.id else selectedTagIds + tag.id
                                        )
                                    },
                                    label = { Text("#${tag.name}") }
                                )
                            }
                        }
                    }
                }

                HorizontalDivider()

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    AppPillTextField(
                        value = newTagName,
                        onValueChange = { newTagName = it },
                        placeholder = "Create new tag...",
                        modifier = Modifier.weight(1f)
                    )
                    FilledTonalButton(
                        enabled = newTagName.isNotBlank(),
                        onClick = {
                            val nameToCreate = newTagName
                            newTagName = ""
                            onCreateTag(nameToCreate) { newId ->
                                currentOnSelectedTagIdsChange(currentSelectedTagIds + newId)
                            }
                        }
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = "Add tag")
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    Button(onClick = onDismiss) {
                        Text("Done")
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun DateFilterDialog(
    currentMode: HistoryDateMode,
    selectedDayUtc: Long?,
    selectedYear: Int,
    selectedMonth: Int,
    customStartUtc: Long?,
    customEndUtc: Long?,
    onDismiss: () -> Unit,
    onApplyAll: () -> Unit,
    onApplyDay: (Long) -> Unit,
    onApplyMonth: (year: Int, month: Int) -> Unit,
    onApplyYear: (year: Int) -> Unit,
    onApplyCustomRange: (startUtc: Long, endUtc: Long) -> Unit
) {
    var tabMode by rememberSaveable { mutableStateOf(if (currentMode == HistoryDateMode.ALL) HistoryDateMode.MONTH else currentMode) }
    var draftYear by rememberSaveable { mutableIntStateOf(selectedYear.coerceIn(1970, 2100)) }
    var draftMonth by rememberSaveable { mutableIntStateOf(selectedMonth) }
    var showDayPicker by rememberSaveable { mutableStateOf(false) }
    var showRangePicker by rememberSaveable { mutableStateOf(false) }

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
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Filter by Date", style = MaterialTheme.typography.titleLarge)
                    TextButton(onClick = {
                        onApplyAll()
                        onDismiss()
                    }) {
                        Text("All Dates")
                    }
                }

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    FilterChip(
                        selected = tabMode == HistoryDateMode.DAY,
                        onClick = { tabMode = HistoryDateMode.DAY },
                        label = { Text("Day") }
                    )
                    FilterChip(
                        selected = tabMode == HistoryDateMode.MONTH,
                        onClick = { tabMode = HistoryDateMode.MONTH },
                        label = { Text("Month") }
                    )
                    FilterChip(
                        selected = tabMode == HistoryDateMode.YEAR,
                        onClick = { tabMode = HistoryDateMode.YEAR },
                        label = { Text("Year") }
                    )
                    FilterChip(
                        selected = tabMode == HistoryDateMode.CUSTOM,
                        onClick = { tabMode = HistoryDateMode.CUSTOM },
                        label = { Text("Custom Range") }
                    )
                }

                HorizontalDivider()

                when (tabMode) {
                    HistoryDateMode.DAY -> {
                        val label = selectedDayUtc?.let { formatUtcFullDate(it) } ?: "No day selected yet"
                        Text("Selected: $label", style = MaterialTheme.typography.bodyMedium)
                        FilledTonalButton(
                            onClick = { showDayPicker = true },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Rounded.DateRange, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("Pick a Specific Day")
                        }
                    }

                    HistoryDateMode.MONTH -> {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            IconButton(
                                enabled = draftYear > 1970,
                                onClick = { draftYear = (draftYear - 1).coerceAtLeast(1970) }
                            ) {
                                Icon(Icons.AutoMirrored.Rounded.KeyboardArrowLeft, contentDescription = "Previous year")
                            }
                            Text(
                                text = draftYear.toString(),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold
                            )
                            IconButton(
                                enabled = draftYear < 2100,
                                onClick = { draftYear = (draftYear + 1).coerceAtMost(2100) }
                            ) {
                                Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = "Next year")
                            }
                        }
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            for (m in 1..12) {
                                val mName = Month.of(m).getDisplayName(TextStyle.SHORT, Locale.getDefault())
                                FilterChip(
                                    selected = draftMonth == m,
                                    onClick = { draftMonth = m },
                                    label = { Text(mName) }
                                )
                            }
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.End
                        ) {
                            TextButton(onClick = onDismiss) { Text("Cancel") }
                            Spacer(Modifier.width(8.dp))
                            Button(onClick = {
                                onApplyMonth(draftYear, draftMonth)
                                onDismiss()
                            }) {
                                Text("Apply Month")
                            }
                        }
                    }

                    HistoryDateMode.YEAR -> {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            IconButton(
                                enabled = draftYear > 1970,
                                onClick = { draftYear = (draftYear - 1).coerceAtLeast(1970) }
                            ) {
                                Icon(Icons.AutoMirrored.Rounded.KeyboardArrowLeft, contentDescription = "Previous year")
                            }
                            Text(
                                text = draftYear.toString(),
                                style = MaterialTheme.typography.headlineSmall,
                                fontWeight = FontWeight.Bold
                            )
                            IconButton(
                                enabled = draftYear < 2100,
                                onClick = { draftYear = (draftYear + 1).coerceAtMost(2100) }
                            ) {
                                Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = "Next year")
                            }
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.End
                        ) {
                            TextButton(onClick = onDismiss) { Text("Cancel") }
                            Spacer(Modifier.width(8.dp))
                            Button(onClick = {
                                onApplyYear(draftYear)
                                onDismiss()
                            }) {
                                Text("Apply Year")
                            }
                        }
                    }

                    HistoryDateMode.CUSTOM -> {
                        val rangeLabel = if (customStartUtc != null && customEndUtc != null) {
                            "${formatUtcFullDate(customStartUtc)} – ${formatUtcFullDate(customEndUtc)}"
                        } else {
                            "No range selected yet"
                        }
                        Text("Selected: $rangeLabel", style = MaterialTheme.typography.bodyMedium)
                        FilledTonalButton(
                            onClick = { showRangePicker = true },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Rounded.DateRange, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("Choose Start & End Dates")
                        }
                    }

                    HistoryDateMode.ALL -> Unit
                }

                if (tabMode == HistoryDateMode.DAY || tabMode == HistoryDateMode.CUSTOM) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End
                    ) {
                        TextButton(onClick = onDismiss) { Text("Close") }
                    }
                }
            }
        }
    }

    if (showDayPicker) {
        val pickerState = rememberDatePickerState(
            initialSelectedDateMillis = selectedDayUtc ?: localMillisToUtcDateMillis(System.currentTimeMillis())
        )
        DatePickerDialog(
            onDismissRequest = { showDayPicker = false },
            confirmButton = {
                TextButton(
                    enabled = pickerState.selectedDateMillis != null,
                    onClick = {
                        pickerState.selectedDateMillis?.let {
                            onApplyDay(it)
                            showDayPicker = false
                            onDismiss()
                        }
                    }
                ) { Text("Apply") }
            },
            dismissButton = {
                TextButton(onClick = { showDayPicker = false }) { Text("Cancel") }
            }
        ) {
            DatePicker(state = pickerState)
        }
    }

    if (showRangePicker) {
        val rangeState = rememberDateRangePickerState(
            initialSelectedStartDateMillis = customStartUtc,
            initialSelectedEndDateMillis = customEndUtc
        )
        DatePickerDialog(
            onDismissRequest = { showRangePicker = false },
            confirmButton = {
                TextButton(
                    enabled = rangeState.selectedStartDateMillis != null,
                    onClick = {
                        val start = rangeState.selectedStartDateMillis ?: return@TextButton
                        val end = rangeState.selectedEndDateMillis ?: start
                        onApplyCustomRange(start, end)
                        showRangePicker = false
                        onDismiss()
                    }
                ) { Text("Apply") }
            },
            dismissButton = {
                TextButton(onClick = { showRangePicker = false }) { Text("Cancel") }
            }
        ) {
            DateRangePicker(
                state = rangeState,
                title = {
                    Text(
                        text = "Select Date Range",
                        style = MaterialTheme.typography.titleMedium,
                        modifier = Modifier.padding(start = 24.dp, top = 16.dp)
                    )
                },
                showModeToggle = false,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 460.dp)
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun HistoryFilterSheet(
    categories: List<CategoryEntity>,
    tags: List<TagEntity>,
    typeFilter: String,
    onlyWithReceipt: Boolean,
    selectedCategoryIds: Set<String>,
    selectedTagIds: Set<String>,
    onTypeFilterChange: (String) -> Unit,
    onOnlyWithReceiptChange: (Boolean) -> Unit,
    onSelectedCategoryIdsChange: (Set<String>) -> Unit,
    onSelectedTagIdsChange: (Set<String>) -> Unit,
    onClearAll: () -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var expandedParents by rememberSaveable(stateSaver = StringSetSaver) { mutableStateOf(emptySet()) }
    val parents = remember(categories) { categories.filter { it.parentId == null } }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 580.dp)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Filters", style = MaterialTheme.typography.titleLarge)
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    TextButton(onClick = onClearAll) { Text("Reset") }
                    FilledTonalButton(onClick = onDismiss) { Text("Done") }
                }
            }

            Text("Transaction Type", style = MaterialTheme.typography.titleSmall)
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                FilterChip(
                    selected = typeFilter == "ALL",
                    onClick = { onTypeFilterChange("ALL") },
                    label = { Text("All") }
                )
                FilterChip(
                    selected = typeFilter == TransactionTypes.EXPENSE,
                    onClick = { onTypeFilterChange(TransactionTypes.EXPENSE) },
                    label = { Text("Expenses") }
                )
                FilterChip(
                    selected = typeFilter == TransactionTypes.INCOME,
                    onClick = { onTypeFilterChange(TransactionTypes.INCOME) },
                    label = { Text("Income") }
                )
                FilterChip(
                    selected = onlyWithReceipt,
                    onClick = { onOnlyWithReceiptChange(!onlyWithReceipt) },
                    label = { Text("🧾 Has Receipt") }
                )
            }

            HorizontalDivider()

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (selectedCategoryIds.isEmpty()) {
                        "Categories & Subcategories"
                    } else {
                        "Categories (${selectedCategoryIds.size} selected)"
                    },
                    style = MaterialTheme.typography.titleSmall
                )
                if (selectedCategoryIds.isNotEmpty()) {
                    TextButton(onClick = { onSelectedCategoryIdsChange(emptySet()) }) {
                        Text("Clear")
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                parents.forEach { parent ->
                    val subs = categories.filter { it.parentId == parent.id }
                    val isExpanded = expandedParents.contains(parent.id)
                    val isSelected = selectedCategoryIds.contains(parent.id)
                    val subCountSelected = subs.count { selectedCategoryIds.contains(it.id) }

                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                modifier = Modifier
                                    .weight(1f)
                                    .clickable {
                                        if (subs.isNotEmpty()) {
                                            expandedParents = if (isExpanded) expandedParents - parent.id else expandedParents + parent.id
                                        } else {
                                            onSelectedCategoryIdsChange(
                                                if (isSelected) selectedCategoryIds - parent.id else selectedCategoryIds + parent.id
                                            )
                                        }
                                    }
                                    .padding(vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                CategoryAvatar(parent, size = 30.dp)
                                Text(
                                    text = parent.name,
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.Medium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                if (subCountSelected > 0) {
                                    Text(
                                        text = "($subCountSelected)",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                FilterChip(
                                    selected = isSelected,
                                    onClick = {
                                        onSelectedCategoryIdsChange(
                                            if (isSelected) selectedCategoryIds - parent.id else selectedCategoryIds + parent.id
                                        )
                                    },
                                    label = { Text(if (subs.isEmpty()) "Select" else "All") }
                                )
                                if (subs.isNotEmpty()) {
                                    IconButton(
                                        onClick = {
                                            expandedParents = if (isExpanded) expandedParents - parent.id else expandedParents + parent.id
                                        }
                                    ) {
                                        Icon(
                                            imageVector = if (isExpanded) Icons.Rounded.KeyboardArrowUp else Icons.Rounded.KeyboardArrowDown,
                                            contentDescription = "Expand subcategories"
                                        )
                                    }
                                }
                            }
                        }

                        if (isExpanded && subs.isNotEmpty()) {
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                                modifier = Modifier.padding(start = 28.dp, bottom = 4.dp)
                            ) {
                                subs.forEach { sub ->
                                    val subSelected = selectedCategoryIds.contains(sub.id)
                                    FilterChip(
                                        selected = subSelected,
                                        onClick = {
                                            onSelectedCategoryIdsChange(
                                                if (subSelected) selectedCategoryIds - sub.id else selectedCategoryIds + sub.id
                                            )
                                        },
                                        leadingIcon = { CategoryAvatar(sub, size = 18.dp) },
                                        label = { Text(sub.name) }
                                    )
                                }
                            }
                        }
                    }
                }
            }

            if (tags.isNotEmpty()) {
                HorizontalDivider()
                Text("Tags", style = MaterialTheme.typography.titleSmall)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    tags.forEach { tag ->
                        val active = selectedTagIds.contains(tag.id)
                        FilterChip(
                            selected = active,
                            onClick = {
                                onSelectedTagIdsChange(
                                    if (active) selectedTagIds - tag.id else selectedTagIds + tag.id
                                )
                            },
                            label = { Text("#${tag.name}") }
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CategoryPickerDialog(
    categories: List<CategoryEntity>,
    selectedCategoryId: String,
    title: String = "Select Category",
    excludedIds: Set<String> = emptySet(),
    frequentCategoryIds: List<String> = emptyList(),
    recentCategoryIds: List<String> = emptyList(),
    onDismiss: () -> Unit,
    onSelect: (String) -> Unit
) {
    var search by rememberSaveable { mutableStateOf("") }
    val initialExpandedParents = remember(categories, selectedCategoryId) {
        categories.firstOrNull { it.id == selectedCategoryId }?.parentId?.let { setOf(it) } ?: emptySet()
    }
    var expandedParents by rememberSaveable(stateSaver = StringSetSaver) { mutableStateOf(initialExpandedParents) }

    val available = remember(categories, excludedIds) {
        categories.filter { it.id !in excludedIds }
    }
    val topCategoryIds = remember(frequentCategoryIds, recentCategoryIds) {
        if (frequentCategoryIds.isNotEmpty()) frequentCategoryIds else recentCategoryIds
    }
    val topCategories = remember(available, topCategoryIds) {
        if (topCategoryIds.isEmpty()) {
            emptyList()
        } else {
            val byId = available.associateBy { it.id }
            topCategoryIds.mapNotNull { byId[it] }.take(6)
        }
    }
    val parents = remember(available) { available.filter { it.parentId == null } }
    val q = search.trim().lowercase()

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
                    .heightIn(max = 580.dp)
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(title, style = MaterialTheme.typography.titleLarge)
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Rounded.Close, contentDescription = "Close")
                    }
                }

                AppPillTextField(
                    value = search,
                    onValueChange = { search = it },
                    placeholder = "Search category...",
                    trailingIcon = {
                        if (search.isNotEmpty()) {
                            IconButton(onClick = { search = "" }, modifier = Modifier.size(32.dp)) {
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

                Column(
                    modifier = Modifier
                        .weight(1f, fill = false)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (q.isEmpty() && topCategories.isNotEmpty()) {
                        Text(
                            text = "Most Used",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.padding(bottom = 4.dp)
                        ) {
                            topCategories.forEach { cat ->
                                FilterChip(
                                    selected = selectedCategoryId == cat.id,
                                    onClick = { onSelect(cat.id) },
                                    leadingIcon = { CategoryAvatar(cat, size = 18.dp) },
                                    label = { Text(cat.name) }
                                )
                            }
                        }
                    }

                    parents.forEach { parent ->
                        val allSubs = available.filter { it.parentId == parent.id }
                        val matchingSubs = if (q.isEmpty()) allSubs else allSubs.filter { it.name.lowercase().contains(q) }
                        val parentMatches = q.isEmpty() || parent.name.lowercase().contains(q)
                        if (!parentMatches && matchingSubs.isEmpty()) return@forEach

                        val isExpanded = q.isNotEmpty() || expandedParents.contains(parent.id)

                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = if (selectedCategoryId == parent.id) {
                                MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f)
                            } else {
                                LocalMoneyColors.current.pillContainer.copy(alpha = 0.65f)
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .weight(1f)
                                            .clickable {
                                                if (allSubs.isNotEmpty() && q.isEmpty()) {
                                                    expandedParents = if (expandedParents.contains(parent.id)) {
                                                        expandedParents - parent.id
                                                    } else {
                                                        expandedParents + parent.id
                                                    }
                                                } else {
                                                    onSelect(parent.id)
                                                }
                                            },
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        CategoryAvatar(parent, size = 34.dp)
                                        Column {
                                            Text(
                                                text = parent.name,
                                                style = MaterialTheme.typography.titleSmall,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            if (allSubs.isNotEmpty()) {
                                                Text(
                                                    text = "${allSubs.size} subcategories",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                        }
                                    }

                                    TextButton(onClick = { onSelect(parent.id) }) {
                                        Text(if (selectedCategoryId == parent.id) "Selected" else "Pick")
                                    }

                                    if (allSubs.isNotEmpty() && q.isEmpty()) {
                                        IconButton(
                                            onClick = {
                                                expandedParents = if (expandedParents.contains(parent.id)) {
                                                    expandedParents - parent.id
                                                } else {
                                                    expandedParents + parent.id
                                                }
                                            },
                                            modifier = Modifier.size(32.dp)
                                        ) {
                                            Icon(
                                                imageVector = if (isExpanded) Icons.Rounded.KeyboardArrowUp else Icons.Rounded.KeyboardArrowDown,
                                                contentDescription = "Expand"
                                            )
                                        }
                                    }
                                }

                                if (isExpanded && matchingSubs.isNotEmpty()) {
                                    FlowRow(
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalArrangement = Arrangement.spacedBy(6.dp),
                                        modifier = Modifier.padding(start = 8.dp)
                                    ) {
                                        matchingSubs.forEach { sub ->
                                            FilterChip(
                                                selected = selectedCategoryId == sub.id,
                                                onClick = { onSelect(sub.id) },
                                                leadingIcon = { CategoryAvatar(sub, size = 20.dp) },
                                                label = { Text(sub.name) }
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
