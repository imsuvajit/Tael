package com.imsuvajit.tael.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.imsuvajit.tael.TransactionItem
import com.imsuvajit.tael.data.TransactionTypes

@Composable
fun TransactionRowCard(
    item: TransactionItem,
    currency: String,
    privacyMode: Boolean,
    showDate: Boolean,
    is24Hour: Boolean,
    selectionMode: Boolean = false,
    isSelected: Boolean = false,
    onClick: () -> Unit,
    onLongClick: (() -> Unit)? = null,
    onViewReceipt: (String) -> Unit
) {
    val moneyColors = LocalMoneyColors.current

    val cardBorder = when {
        isSelected -> BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary)
        moneyColors.isLiquidGlass -> null
        else -> BorderStroke(1.dp, moneyColors.cardBorder)
    }
    TaelSurfaceCard(
        modifier = Modifier.fillMaxWidth(),
        border = cardBorder
    ) {
        TransactionRowContent(
            item = item,
            currency = currency,
            privacyMode = privacyMode,
            showDate = showDate,
            is24Hour = is24Hour,
            selectionMode = selectionMode,
            isSelected = isSelected,
            onClick = onClick,
            onLongClick = onLongClick,
            onViewReceipt = onViewReceipt
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun TransactionRowContent(
    item: TransactionItem,
    currency: String,
    privacyMode: Boolean,
    showDate: Boolean,
    is24Hour: Boolean,
    selectionMode: Boolean = false,
    isSelected: Boolean = false,
    onClick: () -> Unit,
    onLongClick: (() -> Unit)? = null,
    onViewReceipt: (String) -> Unit
) {
    val moneyColors = LocalMoneyColors.current
    val haptics = LocalHapticFeedback.current
    val currentOnClick by rememberUpdatedState(onClick)
    val currentOnLongClick by rememberUpdatedState(onLongClick)

    val isIncome = item.entity.type == TransactionTypes.INCOME
    val title = when {
        item.parentCategory != null && item.category != null ->
            "${item.parentCategory.name} • ${item.category.name}"
        item.category != null -> item.category.name
        else -> "Uncategorized"
    }

    val timeLabel = formatShortTime(item.entity.timestamp, is24Hour)
    val metaDateTime = if (showDate) "${formatShortDate(item.entity.timestamp)} • $timeLabel" else timeLabel

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(
                if (isSelected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f)
                else Color.Transparent
            )
            .combinedClickable(
                onClick = { currentOnClick() },
                onLongClick = if (onLongClick != null) {
                    {
                        currentOnLongClick?.let { handler ->
                            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                            handler()
                        }
                    }
                } else null
            )
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        if (selectionMode) {
            Box(
                modifier = Modifier
                    .size(22.dp)
                    .clip(CircleShape)
                    .background(
                        if (isSelected) MaterialTheme.colorScheme.primary else Color.Transparent
                    )
                    .border(
                        BorderStroke(
                            1.8.dp,
                            if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                        ),
                        CircleShape
                    ),
                contentAlignment = Alignment.Center
            ) {
                if (isSelected) {
                    Icon(
                        Icons.Rounded.Check,
                        contentDescription = "Selected",
                        tint = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier.size(14.dp)
                    )
                }
            }
        }

        CategoryAvatar(item.category, size = 40.dp)
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (!item.entity.note.isNullOrBlank()) {
                Text(
                    text = item.entity.note,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = metaDateTime,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (!item.entity.receiptFilename.isNullOrBlank()) {
                    Surface(
                        color = MaterialTheme.colorScheme.tertiaryContainer,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .clickable {
                                if (selectionMode) {
                                    currentOnClick()
                                } else {
                                    onViewReceipt(item.entity.receiptFilename)
                                }
                            }
                    ) {
                        Text(
                            text = "🧾 Receipt",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onTertiaryContainer,
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                        )
                    }
                }
            }
            if (item.tags.isNotEmpty()) {
                val maxVisibleTags = if (item.tags.size > 2 && item.tags[0].name.length > 14) 1 else 2
                val visibleTags = item.tags.take(maxVisibleTags)
                val overflowCount = item.tags.size - visibleTags.size

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 3.dp),
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    visibleTags.forEach { tag ->
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = moneyColors.pillContainer,
                            border = BorderStroke(0.75.dp, moneyColors.pillBorder),
                            modifier = Modifier.weight(
                                weight = tag.name.length.coerceIn(4, 16).toFloat(),
                                fill = false
                            )
                        ) {
                            Text(
                                text = "#${tag.name}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }
                    if (overflowCount > 0) {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = MaterialTheme.colorScheme.secondaryContainer
                        ) {
                            Text(
                                text = "+$overflowCount",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Medium,
                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                                maxLines = 1,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }
                }
            }
        }
        val amountStr = when {
            privacyMode -> "${currency}••••"
            item.entity.amountMinor == 0L -> formatMoney(0L, currency)
            else -> (if (isIncome) "+" else "-") + formatMoney(item.entity.amountMinor, currency)
        }
        Text(
            text = amountStr,
            style = MaterialTheme.typography.titleMedium.copy(fontFeatureSettings = "tnum"),
            fontWeight = FontWeight.SemiBold,
            color = if (isIncome) moneyColors.income else moneyColors.expense
        )
    }
}
