package com.imsuvajit.tael.ui

import android.net.Uri
import android.text.format.DateFormat
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DateRange
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.imsuvajit.tael.FrequentNoteSuggestion
import com.imsuvajit.tael.TransactionFormConfig
import com.imsuvajit.tael.TransactionFormField
import com.imsuvajit.tael.TransactionItem
import com.imsuvajit.tael.data.CategoryEntity
import com.imsuvajit.tael.data.TagEntity
import com.imsuvajit.tael.data.TransactionTypes
import java.math.BigDecimal
import java.time.Instant
import java.time.ZoneId
import kotlinx.coroutines.launch

private val StringListSaver = Saver<List<String>, ArrayList<String>>(
    save = { ArrayList(it) },
    restore = { it.toList() }
)

private val StringSetSaver = Saver<Set<String>, ArrayList<String>>(
    save = { ArrayList(it) },
    restore = { it.toSet() }
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TransactionDetailsDialog(
    item: TransactionItem,
    currency: String,
    privacyMode: Boolean,
    is24Hour: Boolean,
    onDismiss: () -> Unit,
    onEdit: () -> Unit,
    onDuplicate: () -> Unit,
    onDelete: () -> Unit,
    onViewReceipt: (String) -> Unit
) {
    val moneyColors = LocalMoneyColors.current
    var showDeleteConfirm by rememberSaveable(item.entity.id) { mutableStateOf(false) }

    val isIncome = item.entity.type == TransactionTypes.INCOME
    val accentColor = if (isIncome) moneyColors.income else moneyColors.expense
    val categoryTitle = when {
        item.parentCategory != null && item.category != null ->
            "${item.parentCategory.name} • ${item.category.name}"
        item.category != null -> item.category.name
        else -> "Uncategorized"
    }
    val amountStr = when {
        privacyMode -> "${currency}••••"
        item.entity.amountMinor == 0L -> formatMoney(0L, currency)
        else -> (if (isIncome) "+" else "-") + formatMoney(item.entity.amountMinor, currency)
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
                    .heightIn(max = 640.dp)
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Transaction Details",
                        style = MaterialTheme.typography.titleLarge
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        TextButton(onClick = onDuplicate) {
                            Text("Duplicate")
                        }
                        IconButton(onClick = { showDeleteConfirm = true }) {
                            Icon(
                                Icons.Rounded.Delete,
                                contentDescription = "Delete transaction",
                                tint = MaterialTheme.colorScheme.error
                            )
                        }
                    }
                }

                Column(
                    modifier = Modifier
                        .weight(1f, fill = false)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = moneyColors.pillContainer.copy(alpha = 0.7f),
                        border = taelCardBorder() ?: BorderStroke(1.dp, moneyColors.cardBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = accentColor.copy(alpha = 0.16f)
                            ) {
                                Text(
                                    text = if (isIncome) "Income" else "Expense",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = accentColor,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                            Text(
                                text = amountStr,
                                style = MaterialTheme.typography.headlineMedium.copy(fontFeatureSettings = "tnum"),
                                fontWeight = FontWeight.Bold,
                                color = accentColor
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        CategoryAvatar(item.category, size = 44.dp)
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Text(
                                text = categoryTitle,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = "${formatShortDate(item.entity.timestamp)} • ${formatShortTime(item.entity.timestamp, is24Hour)}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    if (!item.entity.note.isNullOrBlank()) {
                        HorizontalDivider()
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                text = "Note",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = item.entity.note,
                                style = MaterialTheme.typography.bodyLarge
                            )
                        }
                    }

                    if (item.tags.isNotEmpty()) {
                        HorizontalDivider()
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                text = "Tags",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                item.tags.forEach { tag ->
                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = moneyColors.pillContainer,
                                        border = taelPillBorder()
                                    ) {
                                        Text(
                                            text = "#${tag.name}",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }

                    if (!item.entity.receiptFilename.isNullOrBlank()) {
                        HorizontalDivider()
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                text = "Transaction Screenshot",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            ReceiptThumbnailPreview(
                                filename = item.entity.receiptFilename,
                                onClick = { onViewReceipt(item.entity.receiptFilename) }
                            )
                        }
                    }
                }

                HorizontalDivider()

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextButton(onClick = onDismiss) { Text("Close") }
                    Spacer(Modifier.width(8.dp))
                    Button(onClick = onEdit) {
                        Icon(
                            Icons.Rounded.Edit,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text("Edit")
                    }
                }
            }
        }
    }

    if (showDeleteConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            title = { Text("Delete Transaction?") },
            text = { Text("This will remove this entry from your ledger and sync the deletion across devices.") },
            confirmButton = {
                TextButton(onClick = {
                    showDeleteConfirm = false
                    onDelete()
                }) {
                    Text("Delete", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = false }) { Text("Cancel") }
            }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun BulkEditTransactionsDialog(
    selectedCount: Int,
    categories: List<CategoryEntity>,
    tags: List<TagEntity>,
    onDismiss: () -> Unit,
    onApply: (
        newType: String?,
        newCategoryId: String?,
        addTagIds: Set<String>,
        removeTagIds: Set<String>
    ) -> Unit
) {
    val moneyColors = LocalMoneyColors.current
    var selectedType by rememberSaveable { mutableStateOf<String?>(null) }
    var selectedCategoryId by rememberSaveable { mutableStateOf<String?>(null) }
    var addTagIds by rememberSaveable(stateSaver = StringSetSaver) { mutableStateOf(emptySet()) }
    var removeTagIds by rememberSaveable(stateSaver = StringSetSaver) { mutableStateOf(emptySet()) }
    var showCategoryPicker by rememberSaveable { mutableStateOf(false) }

    val categoryMap = remember(categories) { categories.associateBy { it.id } }
    val pickedCategory = selectedCategoryId?.let { categoryMap[it] }
    val pickedParent = pickedCategory?.parentId?.let { categoryMap[it] }
    val pickedLabel = when {
        pickedParent != null && pickedCategory != null -> "${pickedParent.name} • ${pickedCategory.name}"
        pickedCategory != null -> pickedCategory.name
        else -> "Keep existing categories"
    }

    val effectiveCategoryId = pickedCategory?.id
    val hasAnyChange = selectedType != null ||
        effectiveCategoryId != null ||
        addTagIds.isNotEmpty() ||
        removeTagIds.isNotEmpty()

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
                Text("Edit $selectedCount Transactions", style = MaterialTheme.typography.titleLarge)
                Text(
                    text = "Only the fields you change will be updated across the selected entries.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Text("Transaction Type", style = MaterialTheme.typography.titleSmall)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = selectedType == null,
                        onClick = { selectedType = null },
                        label = { Text("Unchanged") }
                    )
                    FilterChip(
                        selected = selectedType == TransactionTypes.EXPENSE,
                        onClick = { selectedType = TransactionTypes.EXPENSE },
                        label = { Text("Expense") }
                    )
                    FilterChip(
                        selected = selectedType == TransactionTypes.INCOME,
                        onClick = { selectedType = TransactionTypes.INCOME },
                        label = { Text("Income") }
                    )
                }

                Text("Category", style = MaterialTheme.typography.titleSmall)
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = moneyColors.pillContainer,
                    border = taelPillBorder(),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(22.dp))
                        .clickable { showCategoryPicker = true }
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        if (pickedCategory != null) {
                            CategoryAvatar(pickedCategory, size = 30.dp)
                        }
                        Text(
                            text = pickedLabel,
                            style = MaterialTheme.typography.titleSmall,
                            color = if (pickedCategory != null) MaterialTheme.colorScheme.onSurface
                            else MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        if (pickedCategory != null) {
                            IconButton(
                                onClick = { selectedCategoryId = null },
                                modifier = Modifier.size(28.dp)
                            ) {
                                Icon(Icons.Rounded.Close, contentDescription = "Clear category", modifier = Modifier.size(18.dp))
                            }
                        } else {
                            Icon(Icons.Rounded.KeyboardArrowDown, contentDescription = null)
                        }
                    }
                }

                if (tags.isNotEmpty()) {
                    HorizontalDivider()
                    Text("Add Tags", style = MaterialTheme.typography.titleSmall)
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        tags.forEach { tag ->
                            val active = tag.id in addTagIds
                            FilterChip(
                                selected = active,
                                onClick = {
                                    if (active) {
                                        addTagIds = addTagIds - tag.id
                                    } else {
                                        addTagIds = addTagIds + tag.id
                                        removeTagIds = removeTagIds - tag.id
                                    }
                                },
                                label = { Text("+#${tag.name}") }
                            )
                        }
                    }

                    Text("Remove Tags", style = MaterialTheme.typography.titleSmall)
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        tags.forEach { tag ->
                            val active = tag.id in removeTagIds
                            FilterChip(
                                selected = active,
                                onClick = {
                                    if (active) {
                                        removeTagIds = removeTagIds - tag.id
                                    } else {
                                        removeTagIds = removeTagIds + tag.id
                                        addTagIds = addTagIds - tag.id
                                    }
                                },
                                label = { Text("-#${tag.name}") }
                            )
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    TextButton(onClick = onDismiss) { Text("Cancel") }
                    Spacer(Modifier.width(8.dp))
                    Button(
                        enabled = hasAnyChange,
                        onClick = {
                            onApply(selectedType, effectiveCategoryId, addTagIds, removeTagIds)
                            onDismiss()
                        }
                    ) {
                        Text("Apply")
                    }
                }
            }
        }
    }

    if (showCategoryPicker) {
        CategoryPickerDialog(
            categories = categories,
            selectedCategoryId = selectedCategoryId ?: "",
            title = "Set Category for $selectedCount Items",
            onDismiss = { showCategoryPicker = false },
            onSelect = { id ->
                selectedCategoryId = id
                showCategoryPicker = false
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TransactionEditorDialog(
    existing: TransactionItem?,
    initialType: String = TransactionTypes.EXPENSE,
    startAsDuplicate: Boolean = false,
    categories: List<CategoryEntity>,
    recentCategoryIds: List<String>,
    frequentCategoryIds: List<String> = emptyList(),
    frequentNotes: List<FrequentNoteSuggestion> = emptyList(),
    frequentTagIds: List<String> = emptyList(),
    formConfig: TransactionFormConfig = TransactionFormConfig(),
    tags: List<TagEntity>,
    currency: String,
    onDismiss: () -> Unit,
    onLaunchingExternalPicker: () -> Unit = {},
    onCreateTag: (String, (String) -> Unit) -> Unit,
    onImportReceipt: suspend (Uri) -> String?,
    onDiscardTempReceipt: (String) -> Unit,
    onPreviewReceipt: (String) -> Unit,
    onSave: (
        existingId: String?,
        amountMinor: Long,
        type: String,
        categoryId: String,
        note: String?,
        timestamp: Long,
        tagIds: List<String>,
        receiptFilename: String?
    ) -> Unit,
    onDelete: ((String) -> Unit)? = null
) {
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    val is24Hour = remember(context) { DateFormat.is24HourFormat(context) }
    val moneyColors = LocalMoneyColors.current
    val amountFocusRequester = remember { FocusRequester() }
    val noteFocusRequester = remember { FocusRequester() }
    val existingKey = existing?.entity?.id
    val mathOperators = remember { setOf('+', '-', '−', '*', '×', '/', '÷') }

    var editingId by rememberSaveable(existingKey, initialType, startAsDuplicate) {
        mutableStateOf(if (startAsDuplicate) null else existing?.entity?.id)
    }
    var isDuplicatedDraft by rememberSaveable(existingKey, initialType, startAsDuplicate) {
        mutableStateOf(startAsDuplicate && existing != null)
    }

    var txType by rememberSaveable(existingKey, initialType, startAsDuplicate) {
        mutableStateOf(existing?.entity?.type ?: initialType)
    }
    var amountField by rememberSaveable(existingKey, initialType, startAsDuplicate, stateSaver = TextFieldValue.Saver) {
        val initial = existing?.entity?.amountMinor?.let {
            BigDecimal(it).divide(BigDecimal(100)).stripTrailingZeros().toPlainString()
        } ?: ""
        mutableStateOf(TextFieldValue(initial, TextRange(initial.length)))
    }
    var selectedCategoryId by rememberSaveable(existingKey, initialType, startAsDuplicate) {
        mutableStateOf(existing?.entity?.categoryId ?: "")
    }
    var noteText by rememberSaveable(existingKey, initialType, startAsDuplicate) {
        mutableStateOf(existing?.entity?.note ?: "")
    }
    var timestamp by rememberSaveable(existingKey, initialType, startAsDuplicate) {
        mutableLongStateOf(
            if (startAsDuplicate) System.currentTimeMillis()
            else (existing?.entity?.timestamp ?: System.currentTimeMillis())
        )
    }
    var selectedTagIds by rememberSaveable(existingKey, initialType, startAsDuplicate, stateSaver = StringSetSaver) {
        mutableStateOf(existing?.tags?.map { it.id }?.toSet() ?: emptySet())
    }
    var receiptFilename by rememberSaveable(existingKey, initialType, startAsDuplicate) {
        mutableStateOf(if (startAsDuplicate) null else existing?.entity?.receiptFilename)
    }
    var tempImportedFiles by rememberSaveable(existingKey, initialType, startAsDuplicate, stateSaver = StringListSaver) {
        mutableStateOf(emptyList())
    }
    var showHiddenFields by rememberSaveable(existingKey, initialType, startAsDuplicate) { mutableStateOf(false) }
    var isImportingReceipt by remember { mutableStateOf(false) }

    var showDatePicker by rememberSaveable(existingKey, initialType, startAsDuplicate) { mutableStateOf(false) }
    var showTimePicker by rememberSaveable(existingKey, initialType, startAsDuplicate) { mutableStateOf(false) }
    var showCategoryPicker by rememberSaveable(existingKey, initialType, startAsDuplicate) { mutableStateOf(false) }
    var showTagPicker by rememberSaveable(existingKey, initialType, startAsDuplicate) { mutableStateOf(false) }
    var showDeleteConfirm by rememberSaveable(existingKey, initialType, startAsDuplicate) { mutableStateOf(false) }

    LaunchedEffect(existingKey, initialType, startAsDuplicate) {
        if (existing == null) {
            runCatching { amountFocusRequester.requestFocus() }
        }
    }

    val hasExistingNote = !existing?.entity?.note.isNullOrBlank() || noteText.isNotBlank()
    val hasExistingCategory = !existing?.entity?.categoryId.isNullOrBlank() || selectedCategoryId.isNotBlank()
    val hasExistingReceipt = (!isDuplicatedDraft && !existing?.entity?.receiptFilename.isNullOrBlank()) || receiptFilename != null
    val hasExistingTags = existing?.tags?.isNotEmpty() == true || selectedTagIds.isNotEmpty()

    fun isFieldShown(field: TransactionFormField): Boolean {
        if (field.isRequired || showHiddenFields || formConfig.isVisible(field)) return true
        return when (field) {
            TransactionFormField.NOTE -> hasExistingNote
            TransactionFormField.CATEGORY -> hasExistingCategory
            TransactionFormField.SCREENSHOT -> hasExistingReceipt
            TransactionFormField.TAGS -> hasExistingTags
            TransactionFormField.DATE_TIME -> false
            else -> false
        }
    }

    val isNoteVisible = isFieldShown(TransactionFormField.NOTE)
    val inlineScreenshotInDateRow = isFieldShown(TransactionFormField.DATE_TIME) &&
        isFieldShown(TransactionFormField.SCREENSHOT) &&
        receiptFilename == null
    val hiddenFieldCount = formConfig.order.count { !isFieldShown(it) }

    val noteSuggestions = remember(noteText, frequentNotes) {
        val q = noteText.trim()
        if (q.length < 2 || frequentNotes.isEmpty()) {
            emptyList()
        } else {
            frequentNotes
                .asSequence()
                .filter { it.text.contains(q, ignoreCase = true) && !it.text.equals(q, ignoreCase = true) }
                .sortedWith(
                    compareByDescending<FrequentNoteSuggestion> { it.text.startsWith(q, ignoreCase = true) }
                        .thenByDescending { it.count }
                )
                .take(4)
                .toList()
        }
    }

    val categoryMap = remember(categories) { categories.associateBy { it.id } }
    val selectedCategory = categoryMap[selectedCategoryId]
    val selectedParent = selectedCategory?.parentId?.let { categoryMap[it] }
    val selectedLabel = when {
        selectedParent != null && selectedCategory != null -> "${selectedParent.name} • ${selectedCategory.name}"
        selectedCategory != null -> selectedCategory.name
        else -> "Category (optional)"
    }

    val selectedTagEntities = remember(tags, selectedTagIds) {
        tags.filter { it.id in selectedTagIds }
    }
    val selectedTagsLabel = remember(selectedTagEntities) {
        when {
            selectedTagEntities.isEmpty() -> "Add tags (optional)"
            selectedTagEntities.size <= 2 -> selectedTagEntities.joinToString(", ") { it.name }
            else -> "${selectedTagEntities.take(2).joinToString(", ") { it.name }} +${selectedTagEntities.size - 2}"
        }
    }

    val receiptPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                isImportingReceipt = true
                val imported = onImportReceipt(uri)
                isImportingReceipt = false
                if (imported != null) {
                    receiptFilename = imported
                    tempImportedFiles = tempImportedFiles + imported
                }
            }
        }
    }

    val launchReceiptPicker = {
        onLaunchingExternalPicker()
        receiptPicker.launch(
            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
        )
    }

    val handleDismiss = {
        tempImportedFiles.forEach { onDiscardTempReceipt(it) }
        onDismiss()
    }

    val parsedAmount = evaluateAmountExpressionToMinor(amountField.text)
    val isMathExpr = hasMathOperator(amountField.text)
    val canSave = parsedAmount != null && !isImportingReceipt

    Dialog(
        onDismissRequest = handleDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        TaelGlassDialogSurface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            shape = MaterialTheme.shapes.extraLarge
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp, vertical = 16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = when {
                            isDuplicatedDraft -> "Duplicate Transaction"
                            editingId == null -> "New Transaction"
                            else -> "Edit Transaction"
                        },
                        style = MaterialTheme.typography.titleLarge
                    )
                    if (editingId != null) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            TextButton(onClick = {
                                editingId = null
                                isDuplicatedDraft = true
                                timestamp = System.currentTimeMillis()
                                receiptFilename = null
                            }) {
                                Text("Duplicate")
                            }
                            if (onDelete != null) {
                                IconButton(onClick = { showDeleteConfirm = true }) {
                                    Icon(
                                        Icons.Rounded.Delete,
                                        contentDescription = "Delete transaction",
                                        tint = MaterialTheme.colorScheme.error
                                    )
                                }
                            }
                        }
                    }
                }

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f, fill = false)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (isDuplicatedDraft) {
                        Surface(
                            color = MaterialTheme.colorScheme.secondaryContainer,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "Creating a new copy dated today. Adjust any details and tap Save.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                            )
                        }
                    }

                    formConfig.order.forEach { field ->
                        if (!isFieldShown(field)) return@forEach

                        when (field) {
                            TransactionFormField.TYPE -> {
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    FilterChip(
                                        selected = txType == TransactionTypes.EXPENSE,
                                        onClick = { txType = TransactionTypes.EXPENSE },
                                        label = { Text("Expense") }
                                    )
                                    FilterChip(
                                        selected = txType == TransactionTypes.INCOME,
                                        onClick = { txType = TransactionTypes.INCOME },
                                        label = { Text("Income") }
                                    )
                                }
                            }

                            TransactionFormField.AMOUNT -> {
                                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    AppPillTextField(
                                        value = amountField,
                                        onValueChange = { amountField = it },
                                        placeholder = "Amount (e.g. 450+120)",
                                        leadingIcon = {
                                            Text(
                                                text = currency,
                                                style = MaterialTheme.typography.titleMedium,
                                                fontWeight = FontWeight.Bold,
                                                color = if (txType == TransactionTypes.INCOME) moneyColors.income else moneyColors.expense
                                            )
                                        },
                                        textStyle = MaterialTheme.typography.titleMedium.copy(
                                            fontSize = 19.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            fontFeatureSettings = "tnum"
                                        ),
                                        placeholderStyle = MaterialTheme.typography.bodyLarge,
                                        keyboardOptions = KeyboardOptions(
                                            keyboardType = KeyboardType.Decimal,
                                            imeAction = if (isNoteVisible) ImeAction.Next else ImeAction.Done
                                        ),
                                        keyboardActions = KeyboardActions(
                                            onNext = {
                                                if (isNoteVisible) {
                                                    runCatching { noteFocusRequester.requestFocus() }
                                                }
                                            }
                                        ),
                                        modifier = Modifier.focusRequester(amountFocusRequester)
                                    )

                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                            listOf("+", "-", "*", "/").forEach { op ->
                                                val symbol = when (op) {
                                                    "-" -> "−"
                                                    "*" -> "×"
                                                    "/" -> "÷"
                                                    else -> "+"
                                                }
                                                Surface(
                                                    shape = RoundedCornerShape(14.dp),
                                                    color = moneyColors.pillContainer,
                                                    border = taelPillBorder(),
                                                    modifier = Modifier
                                                        .clip(RoundedCornerShape(14.dp))
                                                        .clickable {
                                                            val text = amountField.text
                                                            val selStart = amountField.selection.min.coerceIn(0, text.length)
                                                            val selEnd = amountField.selection.max.coerceIn(0, text.length)
                                                            val before = text.substring(0, selStart)
                                                            val after = text.substring(selEnd)
                                                            if (before.isNotEmpty()) {
                                                                val lastChar = before.last()
                                                                val updatedBefore = when {
                                                                    lastChar.isDigit() -> before + op
                                                                    lastChar in mathOperators && before.length > 1 -> before.dropLast(1) + op
                                                                    else -> null
                                                                }
                                                                if (updatedBefore != null) {
                                                                    amountField = TextFieldValue(
                                                                        text = updatedBefore + after,
                                                                        selection = TextRange(updatedBefore.length)
                                                                    )
                                                                    runCatching { amountFocusRequester.requestFocus() }
                                                                }
                                                            }
                                                        }
                                                ) {
                                                    Text(
                                                        text = symbol,
                                                        style = MaterialTheme.typography.titleSmall,
                                                        fontWeight = FontWeight.Bold,
                                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                                                    )
                                                }
                                            }
                                        }

                                        if (isMathExpr) {
                                            Text(
                                                text = if (parsedAmount != null) "= ${formatMoney(parsedAmount, currency)}" else "…",
                                                style = MaterialTheme.typography.labelLarge.copy(fontFeatureSettings = "tnum"),
                                                fontWeight = FontWeight.SemiBold,
                                                color = if (parsedAmount != null) moneyColors.income else MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                }
                            }

                            TransactionFormField.NOTE -> {
                                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    AppPillTextField(
                                        value = noteText,
                                        onValueChange = { noteText = it },
                                        placeholder = "What is this for? (optional)",
                                        singleLine = false,
                                        maxLines = 3,
                                        trailingIcon = if (noteText.isNotEmpty()) {
                                            {
                                                IconButton(
                                                    onClick = { noteText = "" },
                                                    modifier = Modifier.size(30.dp)
                                                ) {
                                                    Icon(
                                                        Icons.Rounded.Close,
                                                        contentDescription = "Clear note",
                                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                                        modifier = Modifier.size(16.dp)
                                                    )
                                                }
                                            }
                                        } else null,
                                        modifier = Modifier.focusRequester(noteFocusRequester)
                                    )

                                    if (noteSuggestions.isNotEmpty()) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .horizontalScroll(rememberScrollState()),
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            noteSuggestions.forEach { suggestion ->
                                                SuggestionChip(
                                                    onClick = { noteText = suggestion.text },
                                                    label = {
                                                        Text(
                                                            text = suggestion.text,
                                                            maxLines = 1,
                                                            overflow = TextOverflow.Ellipsis
                                                        )
                                                    }
                                                )
                                            }
                                        }
                                    }
                                }
                            }

                            TransactionFormField.CATEGORY -> {
                                Surface(
                                    shape = RoundedCornerShape(22.dp),
                                    color = moneyColors.pillContainer,
                                    border = taelPillBorder(),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(22.dp))
                                        .clickable { showCategoryPicker = true }
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(
                                                horizontal = if (selectedCategory != null) 12.dp else 14.dp,
                                                vertical = if (selectedCategory != null) 9.dp else 11.dp
                                            ),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        if (selectedCategory != null) {
                                            CategoryAvatar(selectedCategory, size = 28.dp)
                                        } else {
                                            CategoryGridIcon(
                                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                        Text(
                                            text = selectedLabel,
                                            style = MaterialTheme.typography.bodyLarge,
                                            fontWeight = if (selectedCategory != null) FontWeight.Medium else FontWeight.Normal,
                                            color = if (selectedCategory != null) MaterialTheme.colorScheme.onSurface
                                            else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.78f),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f)
                                        )
                                        if (selectedCategory != null) {
                                            IconButton(
                                                onClick = { selectedCategoryId = "" },
                                                modifier = Modifier.size(26.dp)
                                            ) {
                                                Icon(
                                                    Icons.Rounded.Close,
                                                    contentDescription = "Clear category",
                                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                            }
                                        } else {
                                            Icon(
                                                Icons.Rounded.KeyboardArrowDown,
                                                contentDescription = "Pick category",
                                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                }
                            }

                            TransactionFormField.DATE_TIME -> {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Surface(
                                        shape = RoundedCornerShape(22.dp),
                                        color = moneyColors.pillContainer,
                                        border = taelPillBorder(),
                                        modifier = Modifier
                                            .weight(1.1f)
                                            .clip(RoundedCornerShape(22.dp))
                                            .clickable { showDatePicker = true }
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 11.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Icon(
                                                Icons.Rounded.DateRange,
                                                contentDescription = "Select date",
                                                tint = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.size(17.dp)
                                            )
                                            Text(
                                                text = formatShortDate(timestamp),
                                                style = MaterialTheme.typography.bodyMedium,
                                                fontWeight = FontWeight.Medium,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }

                                    Surface(
                                        shape = RoundedCornerShape(22.dp),
                                        color = moneyColors.pillContainer,
                                        border = taelPillBorder(),
                                        modifier = Modifier
                                            .weight(0.95f)
                                            .clip(RoundedCornerShape(22.dp))
                                            .clickable { showTimePicker = true }
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 11.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            ClockIcon(
                                                tint = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.size(17.dp)
                                            )
                                            Text(
                                                text = formatShortTime(timestamp, is24Hour),
                                                style = MaterialTheme.typography.bodyMedium.copy(fontFeatureSettings = "tnum"),
                                                fontWeight = FontWeight.Medium,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }

                                    if (inlineScreenshotInDateRow) {
                                        Surface(
                                            shape = RoundedCornerShape(22.dp),
                                            color = moneyColors.pillContainer,
                                            border = taelPillBorder(),
                                            modifier = Modifier
                                                .size(42.dp)
                                                .clip(RoundedCornerShape(22.dp))
                                                .clickable(enabled = !isImportingReceipt) { launchReceiptPicker() }
                                        ) {
                                            Box(contentAlignment = Alignment.Center) {
                                                Text(
                                                    text = if (isImportingReceipt) "…" else "🧾",
                                                    fontSize = 17.sp
                                                )
                                            }
                                        }
                                    }
                                }
                            }

                            TransactionFormField.SCREENSHOT -> {
                                if (receiptFilename != null) {
                                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                        ReceiptThumbnailPreview(
                                            filename = receiptFilename!!,
                                            onClick = { onPreviewReceipt(receiptFilename!!) }
                                        )
                                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            OutlinedButton(
                                                enabled = !isImportingReceipt,
                                                onClick = launchReceiptPicker
                                            ) {
                                                Text(if (isImportingReceipt) "Compressing..." else "Replace")
                                            }
                                            TextButton(
                                                enabled = !isImportingReceipt,
                                                onClick = { receiptFilename = null }
                                            ) {
                                                Text("Remove", color = MaterialTheme.colorScheme.error)
                                            }
                                        }
                                    }
                                } else if (!inlineScreenshotInDateRow) {
                                    Surface(
                                        shape = RoundedCornerShape(22.dp),
                                        color = moneyColors.pillContainer,
                                        border = taelPillBorder(),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(22.dp))
                                            .clickable(enabled = !isImportingReceipt) { launchReceiptPicker() }
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 14.dp, vertical = 11.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Text("🧾", fontSize = 16.sp)
                                            Text(
                                                text = if (isImportingReceipt) "Compressing screenshot..." else "Attach receipt (optional)",
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                }
                            }

                            TransactionFormField.TAGS -> {
                                Surface(
                                    shape = RoundedCornerShape(22.dp),
                                    color = moneyColors.pillContainer,
                                    border = taelPillBorder(),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(22.dp))
                                        .clickable { showTagPicker = true }
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 14.dp, vertical = 10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Text(
                                            text = "#",
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = if (selectedTagEntities.isNotEmpty()) MaterialTheme.colorScheme.primary
                                            else MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        Text(
                                            text = selectedTagsLabel,
                                            style = MaterialTheme.typography.bodyLarge,
                                            fontWeight = if (selectedTagEntities.isNotEmpty()) FontWeight.Medium else FontWeight.Normal,
                                            color = if (selectedTagEntities.isNotEmpty()) MaterialTheme.colorScheme.onSurface
                                            else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.78f),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f)
                                        )
                                        if (selectedTagIds.isNotEmpty()) {
                                            IconButton(
                                                onClick = { selectedTagIds = emptySet() },
                                                modifier = Modifier.size(26.dp)
                                            ) {
                                                Icon(
                                                    Icons.Rounded.Close,
                                                    contentDescription = "Clear tags",
                                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                            }
                                        } else {
                                            Icon(
                                                Icons.Rounded.KeyboardArrowDown,
                                                contentDescription = "Pick tags",
                                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    if (hiddenFieldCount > 0 || (showHiddenFields && formConfig.hidden.isNotEmpty())) {
                        TextButton(
                            onClick = { showHiddenFields = !showHiddenFields },
                            modifier = Modifier.align(Alignment.Start)
                        ) {
                            Text(
                                if (showHiddenFields) "Hide optional fields"
                                else "+ Show $hiddenFieldCount hidden field${if (hiddenFieldCount == 1) "" else "s"}"
                            )
                        }
                    }
                }

                HorizontalDivider()

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextButton(onClick = handleDismiss) { Text("Cancel") }
                    Spacer(Modifier.width(8.dp))
                    Button(
                        enabled = canSave,
                        onClick = {
                            val minor = parsedAmount ?: return@Button
                            tempImportedFiles
                                .filter { it != receiptFilename }
                                .forEach { onDiscardTempReceipt(it) }
                            onSave(
                                editingId,
                                minor,
                                txType,
                                selectedCategoryId,
                                noteText,
                                timestamp,
                                selectedTagIds.toList(),
                                receiptFilename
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

    if (showCategoryPicker) {
        CategoryPickerDialog(
            categories = categories,
            selectedCategoryId = selectedCategoryId,
            frequentCategoryIds = frequentCategoryIds,
            recentCategoryIds = recentCategoryIds,
            onDismiss = { showCategoryPicker = false },
            onSelect = { pickedId ->
                selectedCategoryId = pickedId
                showCategoryPicker = false
            }
        )
    }

    if (showTagPicker) {
        TagPickerDialog(
            tags = tags,
            selectedTagIds = selectedTagIds,
            frequentTagIds = frequentTagIds,
            onSelectedTagIdsChange = { selectedTagIds = it },
            onCreateTag = onCreateTag,
            onDismiss = { showTagPicker = false }
        )
    }

    if (showDatePicker) {
        val datePickerState = rememberDatePickerState(
            initialSelectedDateMillis = localMillisToUtcDateMillis(timestamp)
        )
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    datePickerState.selectedDateMillis?.let {
                        timestamp = replaceDatePreservingTime(timestamp, it)
                    }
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

    if (showTimePicker) {
        val zoned = remember(timestamp) {
            Instant.ofEpochMilli(timestamp).atZone(ZoneId.systemDefault())
        }
        TransactionTimePickerDialog(
            initialHour = zoned.hour,
            initialMinute = zoned.minute,
            is24Hour = is24Hour,
            onDismiss = { showTimePicker = false },
            onConfirm = { hour, minute ->
                timestamp = replaceTimePreservingDate(timestamp, hour, minute)
                showTimePicker = false
            }
        )
    }

    if (showDeleteConfirm && editingId != null && onDelete != null) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            title = { Text("Delete Transaction?") },
            text = { Text("This will remove this entry from your ledger and sync the deletion across devices.") },
            confirmButton = {
                TextButton(onClick = {
                    val idToDelete = editingId ?: return@TextButton
                    showDeleteConfirm = false
                    tempImportedFiles.forEach { onDiscardTempReceipt(it) }
                    onDelete(idToDelete)
                    onDismiss()
                }) {
                    Text("Delete", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = false }) { Text("Cancel") }
            }
        )
    }
}
