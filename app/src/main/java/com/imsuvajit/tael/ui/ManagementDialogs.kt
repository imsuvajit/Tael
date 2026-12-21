package com.imsuvajit.tael.ui

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.KeyboardArrowDown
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
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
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
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.imsuvajit.tael.BudgetProgressItem
import com.imsuvajit.tael.RecurringRuleItem
import com.imsuvajit.tael.data.CategoryEntity
import com.imsuvajit.tael.data.IconTypes
import com.imsuvajit.tael.data.RecurringFrequency
import com.imsuvajit.tael.data.TransactionTypes
import java.math.BigDecimal
import java.util.Locale
import kotlinx.coroutines.launch

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CategoryEditorDialog(
    existing: CategoryEntity?,
    initialParentId: String?,
    parentOptions: List<CategoryEntity>,
    hasSubcategories: Boolean,
    onLaunchingExternalPicker: () -> Unit = {},
    onImportCustomIcon: suspend (Uri) -> String?,
    onDismiss: () -> Unit,
    onSave: (
        existingId: String?,
        name: String,
        parentId: String?,
        iconType: String,
        iconValue: String,
        colorArgb: Long?
    ) -> Unit
) {
    val scope = rememberCoroutineScope()
    val existingKey = existing?.id
    val nameFocusRequester = remember { FocusRequester() }

    var name by rememberSaveable(existingKey, initialParentId) {
        mutableStateOf(existing?.name ?: "")
    }
    var parentId by rememberSaveable(existingKey, initialParentId) {
        mutableStateOf(existing?.parentId ?: initialParentId)
    }
    var iconType by rememberSaveable(existingKey, initialParentId) {
        mutableStateOf(existing?.iconType ?: IconTypes.EMOJI)
    }
    var iconValue by rememberSaveable(existingKey, initialParentId) {
        mutableStateOf(existing?.iconValue ?: "🍽️")
    }
    var colorArgb by rememberSaveable(existingKey, initialParentId) {
        mutableStateOf(existing?.colorArgb)
    }
    var isImportingIcon by remember { mutableStateOf(false) }

    LaunchedEffect(existingKey, initialParentId) {
        if (existing == null) {
            runCatching { nameFocusRequester.requestFocus() }
        }
    }

    val imagePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                isImportingIcon = true
                val filename = onImportCustomIcon(uri)
                isImportingIcon = false
                if (filename != null) {
                    iconType = IconTypes.CUSTOM_IMAGE
                    iconValue = filename
                }
            }
        }
    }

    val launchIconPicker = {
        onLaunchingExternalPicker()
        imagePicker.launch(
            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
        )
    }

    val previewIconValue = when (iconType) {
        ICON_TYPE_MONOGRAM -> iconValue.trim().take(3).uppercase(Locale.US).ifBlank { "?" }
        IconTypes.MATERIAL -> iconValue.ifBlank { "utensils" }
        else -> iconValue.ifBlank { "🍽️" }
    }

    val previewCategory = CategoryEntity(
        id = existing?.id ?: "preview",
        name = name.ifBlank { "Preview" },
        parentId = parentId,
        iconType = iconType,
        iconValue = previewIconValue,
        colorArgb = colorArgb
    )

    val selectableParents = parentOptions.filter { it.id != existing?.id }
    val selectedIconTint = colorArgb?.let { Color(it) } ?: MaterialTheme.colorScheme.onPrimaryContainer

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
                    .heightIn(max = 620.dp)
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    CategoryAvatar(previewCategory, size = 48.dp)
                    Text(
                        text = when {
                            existing != null -> "Edit Category"
                            parentId != null -> "Add Subcategory"
                            else -> "Add Category"
                        },
                        style = MaterialTheme.typography.titleLarge
                    )
                }

                Column(
                    modifier = Modifier
                        .weight(1f, fill = false)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    AppPillTextField(
                        value = name,
                        onValueChange = { name = it },
                        placeholder = if (parentId != null) "Subcategory Name" else "Category Name",
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                        modifier = Modifier.focusRequester(nameFocusRequester)
                    )

                    if (!hasSubcategories) {
                        Text("Parent Category", style = MaterialTheme.typography.titleSmall)
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            FilterChip(
                                selected = parentId == null,
                                onClick = { parentId = null },
                                label = { Text("Top-Level") }
                            )
                            selectableParents.forEach { parent ->
                                FilterChip(
                                    selected = parentId == parent.id,
                                    onClick = { parentId = parent.id },
                                    label = { Text(parent.name) }
                                )
                            }
                        }
                    }

                    Text("Icon Style", style = MaterialTheme.typography.titleSmall)
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        FilterChip(
                            selected = iconType == IconTypes.EMOJI,
                            onClick = {
                                val prevType = iconType
                                iconType = IconTypes.EMOJI
                                if (prevType != IconTypes.EMOJI &&
                                    (prevType == IconTypes.CUSTOM_IMAGE ||
                                        iconValue.endsWith(".webp") ||
                                        IconRegistry.isKnownVectorKey(iconValue) ||
                                        prevType == ICON_TYPE_MONOGRAM)
                                ) {
                                    iconValue = "🍽️"
                                }
                            },
                            label = { Text("Emoji") }
                        )
                        FilterChip(
                            selected = iconType == IconTypes.MATERIAL,
                            onClick = {
                                iconType = IconTypes.MATERIAL
                                if (!IconRegistry.isKnownVectorKey(iconValue)) {
                                    iconValue = "utensils"
                                }
                            },
                            label = { Text("Vector") }
                        )
                        FilterChip(
                            selected = iconType == ICON_TYPE_MONOGRAM,
                            onClick = {
                                val prevType = iconType
                                iconType = ICON_TYPE_MONOGRAM
                                if (prevType != ICON_TYPE_MONOGRAM) {
                                    val autoSeed = name.trim()
                                        .filter { it.isLetterOrDigit() }
                                        .take(3)
                                        .uppercase(Locale.US)
                                    iconValue = autoSeed.ifEmpty { "UPI" }
                                }
                            },
                            label = { Text("Text") }
                        )
                        FilterChip(
                            selected = iconType == IconTypes.CUSTOM_IMAGE,
                            onClick = launchIconPicker,
                            label = { Text(if (isImportingIcon) "Loading..." else "Gallery") }
                        )
                    }

                    when (iconType) {
                        IconTypes.EMOJI -> {
                            AppPillTextField(
                                value = iconValue,
                                onValueChange = { if (it.length <= 8) iconValue = it },
                                placeholder = "Type any Emoji"
                            )
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                IconRegistry.presetEmojis.forEach { emoji ->
                                    Surface(
                                        shape = CircleShape,
                                        color = if (iconValue == emoji) {
                                            MaterialTheme.colorScheme.primaryContainer
                                        } else {
                                            MaterialTheme.colorScheme.surfaceVariant
                                        },
                                        modifier = Modifier
                                            .size(40.dp)
                                            .clickable { iconValue = emoji }
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Text(emoji, fontSize = 20.sp)
                                        }
                                    }
                                }
                            }
                        }

                        IconTypes.MATERIAL -> {
                            Text(
                                text = "Finance & Lifestyle",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                CategoryIcons.financeIcons.forEach { (key, vector) ->
                                    val selected = iconValue == key
                                    Surface(
                                        shape = CircleShape,
                                        color = if (selected) {
                                            colorArgb?.let { Color(it).copy(alpha = 0.22f) }
                                                ?: MaterialTheme.colorScheme.primaryContainer
                                        } else {
                                            MaterialTheme.colorScheme.surfaceVariant
                                        },
                                        modifier = Modifier
                                            .size(42.dp)
                                            .clip(CircleShape)
                                            .clickable { iconValue = key }
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(
                                                imageVector = vector,
                                                contentDescription = key,
                                                tint = if (selected) selectedIconTint else MaterialTheme.colorScheme.onSurfaceVariant,
                                                modifier = Modifier.size(22.dp)
                                            )
                                        }
                                    }
                                }
                            }

                            Text(
                                text = "General",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                IconRegistry.materialIcons.forEach { (key, vector) ->
                                    val selected = iconValue == key
                                    Surface(
                                        shape = CircleShape,
                                        color = if (selected) {
                                            colorArgb?.let { Color(it).copy(alpha = 0.22f) }
                                                ?: MaterialTheme.colorScheme.primaryContainer
                                        } else {
                                            MaterialTheme.colorScheme.surfaceVariant
                                        },
                                        modifier = Modifier
                                            .size(42.dp)
                                            .clip(CircleShape)
                                            .clickable { iconValue = key }
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(
                                                imageVector = vector,
                                                contentDescription = key,
                                                tint = if (selected) selectedIconTint else MaterialTheme.colorScheme.onSurfaceVariant,
                                                modifier = Modifier.size(22.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        ICON_TYPE_MONOGRAM -> {
                            AppPillTextField(
                                value = iconValue,
                                onValueChange = { raw ->
                                    iconValue = raw.replace(" ", "").take(3).uppercase(Locale.US)
                                },
                                placeholder = "1–3 letters (e.g. UPI, SBI, OTT)",
                                keyboardOptions = KeyboardOptions(
                                    capitalization = KeyboardCapitalization.Characters,
                                    imeAction = ImeAction.Done
                                )
                            )
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                CategoryIcons.presetMonograms.forEach { badge ->
                                    val selected = iconValue.equals(badge, ignoreCase = true)
                                    Surface(
                                        shape = CircleShape,
                                        color = if (selected) {
                                            colorArgb?.let { Color(it).copy(alpha = 0.22f) }
                                                ?: MaterialTheme.colorScheme.primaryContainer
                                        } else {
                                            MaterialTheme.colorScheme.surfaceVariant
                                        },
                                        modifier = Modifier
                                            .size(42.dp)
                                            .clip(CircleShape)
                                            .clickable { iconValue = badge }
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Text(
                                                text = badge,
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.Bold,
                                                color = if (selected) selectedIconTint else MaterialTheme.colorScheme.onSurfaceVariant,
                                                maxLines = 1
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        IconTypes.CUSTOM_IMAGE -> {
                            OutlinedButton(
                                enabled = !isImportingIcon,
                                onClick = launchIconPicker
                            ) {
                                Text(if (isImportingIcon) "Importing..." else "Choose Another Image")
                            }
                        }
                    }

                    Text("Accent Color", style = MaterialTheme.typography.titleSmall)
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        IconRegistry.presetColors.forEach { colorVal ->
                            val selected = colorArgb == colorVal
                            val swatchColor = colorVal?.let { Color(it) } ?: MaterialTheme.colorScheme.primary
                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(CircleShape)
                                    .background(swatchColor)
                                    .border(
                                        BorderStroke(
                                            width = if (selected) 3.dp else 1.dp,
                                            color = if (selected) MaterialTheme.colorScheme.onSurface else Color.Transparent
                                        ),
                                        CircleShape
                                    )
                                    .clickable { colorArgb = colorVal },
                                contentAlignment = Alignment.Center
                            ) {
                                if (selected) {
                                    Icon(
                                        Icons.Rounded.Check,
                                        contentDescription = "Selected",
                                        tint = Color.White,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                HorizontalDivider()

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    TextButton(onClick = onDismiss) { Text("Cancel") }
                    Spacer(Modifier.width(8.dp))
                    Button(
                        enabled = name.isNotBlank() && !isImportingIcon,
                        onClick = {
                            val finalIconValue = when (iconType) {
                                ICON_TYPE_MONOGRAM -> iconValue.trim().take(3).uppercase(Locale.US).ifBlank {
                                    name.trim().filter { it.isLetterOrDigit() }.take(3).uppercase(Locale.US).ifBlank { "?" }
                                }
                                IconTypes.MATERIAL -> iconValue.ifBlank { "utensils" }
                                else -> iconValue.ifBlank { "🍽️" }
                            }
                            onSave(
                                existing?.id,
                                name.trim(),
                                parentId,
                                iconType,
                                finalIconValue,
                                colorArgb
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
}

@Composable
fun BudgetEditorDialog(
    existing: BudgetProgressItem?,
    categories: List<CategoryEntity>,
    currency: String,
    onDismiss: () -> Unit,
    onSave: (existingId: String?, categoryId: String?, limitMinor: Long) -> Unit,
    onDelete: ((String) -> Unit)? = null
) {
    val formKey = existing?.entity?.id ?: "new_budget"
    var isOverall by rememberSaveable(formKey) { mutableStateOf(existing?.entity?.categoryId == null) }
    var selectedCategoryId by rememberSaveable(formKey) {
        mutableStateOf(existing?.entity?.categoryId ?: categories.firstOrNull { it.parentId == null }?.id ?: "")
    }
    var limitText by rememberSaveable(formKey) {
        mutableStateOf(
            existing?.entity?.limitMinor?.let {
                BigDecimal(it).divide(BigDecimal(100)).stripTrailingZeros().toPlainString()
            } ?: ""
        )
    }
    var showCategoryPicker by rememberSaveable(formKey) { mutableStateOf(false) }

    val categoryMap = remember(categories) { categories.associateBy { it.id } }
    val pickedCategory = categoryMap[selectedCategoryId]
    val parsedLimit = evaluateAmountExpressionToMinor(limitText)
    val canSave = parsedLimit != null && (isOverall || pickedCategory != null)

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
                    Text(
                        text = if (existing == null) "Add Monthly Budget" else "Edit Monthly Budget",
                        style = MaterialTheme.typography.titleLarge
                    )
                    if (existing != null && onDelete != null) {
                        IconButton(onClick = {
                            onDelete(existing.entity.id)
                            onDismiss()
                        }) {
                            Icon(
                                Icons.Rounded.Delete,
                                contentDescription = "Delete budget",
                                tint = MaterialTheme.colorScheme.error
                            )
                        }
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = isOverall,
                        onClick = { isOverall = true },
                        label = { Text("Overall Monthly") }
                    )
                    FilterChip(
                        selected = !isOverall,
                        onClick = { isOverall = false },
                        label = { Text("Category Limit") }
                    )
                }

                if (!isOverall) {
                    Surface(
                        shape = RoundedCornerShape(22.dp),
                        color = LocalMoneyColors.current.pillContainer,
                        border = taelPillBorder(),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(22.dp))
                            .clickable { showCategoryPicker = true }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            CategoryAvatar(pickedCategory, size = 32.dp)
                            Text(
                                text = pickedCategory?.name ?: "Choose category",
                                style = MaterialTheme.typography.titleSmall,
                                modifier = Modifier.weight(1f)
                            )
                            Icon(Icons.Rounded.KeyboardArrowDown, contentDescription = null)
                        }
                    }
                }

                AppPillTextField(
                    value = limitText,
                    onValueChange = { limitText = it },
                    placeholder = "Monthly Limit ($currency)",
                    leadingIcon = {
                        Text(currency, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal)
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
                            val limit = parsedLimit ?: return@Button
                            val resolvedCategoryId = if (isOverall) null else (pickedCategory?.id ?: return@Button)
                            onSave(existing?.entity?.id, resolvedCategoryId, limit)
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
            title = "Budget Category",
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
fun RecurringRuleEditorDialog(
    existing: RecurringRuleItem?,
    categories: List<CategoryEntity>,
    currency: String,
    onDismiss: () -> Unit,
    onSave: (
        existingId: String?,
        title: String,
        amountMinor: Long,
        type: String,
        categoryId: String,
        note: String?,
        frequency: String,
        nextDueDate: Long,
        autoPost: Boolean
    ) -> Unit,
    onDelete: ((String) -> Unit)? = null
) {
    val formKey = existing?.entity?.id ?: "new_recurring"
    var title by rememberSaveable(formKey) { mutableStateOf(existing?.entity?.title ?: "") }
    var amountText by rememberSaveable(formKey) {
        mutableStateOf(
            existing?.entity?.amountMinor?.let {
                BigDecimal(it).divide(BigDecimal(100)).stripTrailingZeros().toPlainString()
            } ?: ""
        )
    }
    var txType by rememberSaveable(formKey) { mutableStateOf(existing?.entity?.type ?: TransactionTypes.EXPENSE) }
    var selectedCategoryId by rememberSaveable(formKey) {
        mutableStateOf(existing?.entity?.categoryId ?: categories.firstOrNull()?.id ?: "")
    }
    var noteText by rememberSaveable(formKey) { mutableStateOf(existing?.entity?.note ?: "") }
    var frequency by rememberSaveable(formKey) { mutableStateOf(existing?.entity?.frequency ?: RecurringFrequency.MONTHLY) }
    var nextDueDate by rememberSaveable(formKey) { mutableLongStateOf(existing?.entity?.nextDueDate ?: System.currentTimeMillis()) }
    var autoPost by rememberSaveable(formKey) { mutableStateOf(existing?.entity?.autoPost ?: false) }

    var showCategoryPicker by rememberSaveable(formKey) { mutableStateOf(false) }
    var showDatePicker by rememberSaveable(formKey) { mutableStateOf(false) }

    val categoryMap = remember(categories) { categories.associateBy { it.id } }
    val pickedCategory = categoryMap[selectedCategoryId]
    val parsedAmount = evaluateAmountExpressionToMinor(amountText)
    val canSave = title.isNotBlank() && parsedAmount != null && pickedCategory != null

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
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (existing == null) "Add Recurring Bill" else "Edit Recurring Bill",
                        style = MaterialTheme.typography.titleLarge
                    )
                    if (existing != null && onDelete != null) {
                        IconButton(onClick = {
                            onDelete(existing.entity.id)
                            onDismiss()
                        }) {
                            Icon(
                                Icons.Rounded.Delete,
                                contentDescription = "Delete rule",
                                tint = MaterialTheme.colorScheme.error
                            )
                        }
                    }
                }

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

                AppPillTextField(
                    value = title,
                    onValueChange = { title = it },
                    placeholder = "Title (e.g. Spotify, Home Loan, Internet)"
                )

                AppPillTextField(
                    value = amountText,
                    onValueChange = { amountText = it },
                    placeholder = "Amount ($currency)",
                    leadingIcon = {
                        Text(currency, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal)
                )

                Text("Frequency", style = MaterialTheme.typography.titleSmall)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(
                        RecurringFrequency.WEEKLY to "Weekly",
                        RecurringFrequency.MONTHLY to "Monthly",
                        RecurringFrequency.YEARLY to "Yearly"
                    ).forEach { (freqKey, label) ->
                        FilterChip(
                            selected = frequency == freqKey,
                            onClick = { frequency = freqKey },
                            label = { Text(label) }
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Next Due: ${formatShortDate(nextDueDate)}", style = MaterialTheme.typography.bodyLarge)
                    OutlinedButton(onClick = { showDatePicker = true }) {
                        Text("Change")
                    }
                }

                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = LocalMoneyColors.current.pillContainer,
                    border = taelPillBorder(),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(22.dp))
                        .clickable { showCategoryPicker = true }
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        CategoryAvatar(pickedCategory, size = 32.dp)
                        Text(
                            text = pickedCategory?.name ?: "Choose category",
                            style = MaterialTheme.typography.titleSmall,
                            modifier = Modifier.weight(1f)
                        )
                        Icon(Icons.Rounded.KeyboardArrowDown, contentDescription = null)
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Auto-Post When Due", style = MaterialTheme.typography.bodyLarge)
                        Text(
                            text = "Off = ask for 1-tap confirmation on Overview",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(checked = autoPost, onCheckedChange = { autoPost = it })
                }

                AppPillTextField(
                    value = noteText,
                    onValueChange = { noteText = it },
                    placeholder = "Extra note (optional)"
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
                            val resolvedCategoryId = pickedCategory?.id ?: return@Button
                            onSave(
                                existing?.entity?.id,
                                title,
                                minor,
                                txType,
                                resolvedCategoryId,
                                noteText,
                                frequency,
                                nextDueDate,
                                autoPost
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
            title = "Recurring Category",
            onDismiss = { showCategoryPicker = false },
            onSelect = { id ->
                selectedCategoryId = id
                showCategoryPicker = false
            }
        )
    }

    if (showDatePicker) {
        val datePickerState = rememberDatePickerState(
            initialSelectedDateMillis = localMillisToUtcDateMillis(nextDueDate)
        )
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    datePickerState.selectedDateMillis?.let { nextDueDate = utcDateMillisToLocalNoon(it) }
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
