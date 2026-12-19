package com.imsuvajit.tael.ui

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.text.format.DateFormat
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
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
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.AccountBox
import androidx.compose.material.icons.rounded.AccountCircle
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DateRange
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Email
import androidx.compose.material.icons.rounded.Face
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Phone
import androidx.compose.material.icons.rounded.Place
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Send
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.ShoppingCart
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.ThumbUp
import androidx.compose.material3.AlertDialog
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
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SuggestionChip
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimeInput
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberDateRangePickerState
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.imsuvajit.tael.BudgetProgressItem
import com.imsuvajit.tael.FrequentNoteSuggestion
import com.imsuvajit.tael.RecurringRuleItem
import com.imsuvajit.tael.TransactionFormConfig
import com.imsuvajit.tael.TransactionFormField
import com.imsuvajit.tael.TransactionItem
import com.imsuvajit.tael.data.CategoryEntity
import com.imsuvajit.tael.data.IconTypes
import com.imsuvajit.tael.data.RecurringFrequency
import com.imsuvajit.tael.data.TagEntity
import com.imsuvajit.tael.data.TransactionTypes
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.math.BigDecimal
import java.math.MathContext
import java.math.RoundingMode
import java.time.Instant
import java.time.Month
import java.time.ZoneId
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.util.Locale

enum class HistoryDateMode { ALL, DAY, MONTH, YEAR, CUSTOM }

private val SHORT_DATE_FMT: DateTimeFormatter = DateTimeFormatter.ofPattern("dd MMM yyyy", Locale.getDefault())
private val COMPACT_DATE_FMT: DateTimeFormatter = DateTimeFormatter.ofPattern("dd MMM", Locale.getDefault())
private val TIME_12H_FMT: DateTimeFormatter = DateTimeFormatter.ofPattern("h:mm a", Locale.getDefault())
private val TIME_24H_FMT: DateTimeFormatter = DateTimeFormatter.ofPattern("HH:mm", Locale.getDefault())

private val StringListSaver = Saver<List<String>, ArrayList<String>>(
    save = { ArrayList(it) },
    restore = { it.toList() }
)

private val StringSetSaver = Saver<Set<String>, ArrayList<String>>(
    save = { ArrayList(it) },
    restore = { it.toSet() }
)

private fun safeMediaFile(baseDir: File, filename: String): File? {
    if (filename.isBlank() || filename.contains('/') || filename.contains('\\') || filename.contains("..")) {
        return null
    }
    val parentCanonical = runCatching { baseDir.canonicalPath }.getOrNull() ?: return null
    val candidate = File(baseDir, filename)
    val candidateCanonical = runCatching { candidate.canonicalPath }.getOrNull() ?: return null
    return if (candidateCanonical.startsWith(parentCanonical + File.separator)) candidate else null
}

@Immutable
data class CurrencyOption(
    val code: String,
    val symbol: String,
    val name: String
)

object CurrencyRegistry {
    val all: List<CurrencyOption> = listOf(
        CurrencyOption("INR", "₹", "Indian Rupee"),
        CurrencyOption("USD", "$", "US Dollar"),
        CurrencyOption("EUR", "€", "Euro"),
        CurrencyOption("GBP", "£", "British Pound"),
        CurrencyOption("JPY", "¥", "Japanese Yen"),
        CurrencyOption("AUD", "A$", "Australian Dollar"),
        CurrencyOption("CAD", "C$", "Canadian Dollar"),
        CurrencyOption("CHF", "CHF", "Swiss Franc"),
        CurrencyOption("CNY", "¥", "Chinese Yuan"),
        CurrencyOption("SGD", "S$", "Singapore Dollar"),
        CurrencyOption("AED", "AED", "UAE Dirham"),
        CurrencyOption("SAR", "SAR", "Saudi Riyal"),
        CurrencyOption("BDT", "৳", "Bangladeshi Taka"),
        CurrencyOption("NPR", "Rs", "Nepalese Rupee"),
        CurrencyOption("PKR", "Rs", "Pakistani Rupee"),
        CurrencyOption("LKR", "Rs", "Sri Lankan Rupee"),
        CurrencyOption("THB", "฿", "Thai Baht"),
        CurrencyOption("MYR", "RM", "Malaysian Ringgit"),
        CurrencyOption("IDR", "Rp", "Indonesian Rupiah"),
        CurrencyOption("KRW", "₩", "South Korean Won"),
        CurrencyOption("PHP", "₱", "Philippine Peso"),
        CurrencyOption("VND", "₫", "Vietnamese Dong"),
        CurrencyOption("HKD", "HK$", "Hong Kong Dollar"),
        CurrencyOption("TWD", "NT$", "New Taiwan Dollar"),
        CurrencyOption("NZD", "NZ$", "New Zealand Dollar"),
        CurrencyOption("BRL", "R$", "Brazilian Real"),
        CurrencyOption("MXN", "MX$", "Mexican Peso"),
        CurrencyOption("ZAR", "R", "South African Rand"),
        CurrencyOption("TRY", "₺", "Turkish Lira"),
        CurrencyOption("PLN", "zł", "Polish Zloty"),
        CurrencyOption("SEK", "kr", "Swedish Krona"),
        CurrencyOption("NOK", "kr", "Norwegian Krone"),
        CurrencyOption("DKK", "kr", "Danish Krone"),
        CurrencyOption("CZK", "Kč", "Czech Koruna"),
        CurrencyOption("HUF", "Ft", "Hungarian Forint"),
        CurrencyOption("RUB", "₽", "Russian Ruble"),
        CurrencyOption("NGN", "₦", "Nigerian Naira"),
        CurrencyOption("EGP", "E£", "Egyptian Pound"),
        CurrencyOption("KWD", "KD", "Kuwaiti Dinar"),
        CurrencyOption("QAR", "QR", "Qatari Riyal"),
        CurrencyOption("OMR", "OMR", "Omani Rial"),
        CurrencyOption("BHD", "BD", "Bahraini Dinar"),
        CurrencyOption("ILS", "₪", "Israeli Shekel")
    )

    fun displayTitle(symbol: String, code: String): String {
        val byCode = all.firstOrNull { it.code.equals(code, ignoreCase = true) }
        if (byCode != null) return "${byCode.code} — ${byCode.name}"
        val bySymbol = all.firstOrNull { it.symbol == symbol }
        if (bySymbol != null && code != "CUSTOM") return "${bySymbol.code} — ${bySymbol.name}"
        return "Custom ($symbol)"
    }
}

object IconRegistry {
    val materialIcons: List<Pair<String, ImageVector>> = listOf(
        "shopping_cart" to Icons.Rounded.ShoppingCart,
        "home" to Icons.Rounded.Home,
        "favorite" to Icons.Rounded.Favorite,
        "star" to Icons.Rounded.Star,
        "build" to Icons.Rounded.Build,
        "place" to Icons.Rounded.Place,
        "location" to Icons.Rounded.LocationOn,
        "phone" to Icons.Rounded.Phone,
        "call" to Icons.Rounded.Call,
        "person" to Icons.Rounded.Person,
        "face" to Icons.Rounded.Face,
        "lock" to Icons.Rounded.Lock,
        "play" to Icons.Rounded.PlayArrow,
        "thumb_up" to Icons.Rounded.ThumbUp,
        "date" to Icons.Rounded.DateRange,
        "settings" to Icons.Rounded.Settings,
        "account_circle" to Icons.Rounded.AccountCircle,
        "account_box" to Icons.Rounded.AccountBox,
        "email" to Icons.Rounded.Email,
        "notifications" to Icons.Rounded.Notifications,
        "send" to Icons.Rounded.Send,
        "share" to Icons.Rounded.Share,
        "refresh" to Icons.Rounded.Refresh,
        "info" to Icons.Rounded.Info
    )

    val presetEmojis: List<String> = listOf(
        "🍽️", "🍔", "🍕", "🍜", "☕", "🍺", "🛒", "🍎",
        "🚗", "🏍️", "⛽", "🚌", "🚕", "✈️", "🚆", "🅿️",
        "🏠", "⚡", "💧", "📶", "📱", "💻", "📺", "🛋️",
        "🛍️", "👕", "👟", "💄", "🎁", "💈", "💍", "🕶️",
        "💰", "💵", "💳", "🏦", "💼", "📈", "🧾", "🪙",
        "🎬", "🎮", "🎵", "📚", "🎓", "🏋️", "⚽", "🏕️",
        "💊", "🏥", "🩺", "🦷", "🐾", "🪴", "🔧", "🧹",
        "👶", "❤️", "⭐", "✨", "🔥", "🎯", "📁", "🏷️"
    )

    val presetColors: List<Long?> = listOf(
        null,
        0xFFE65100,
        0xFF1565C0,
        0xFF2E7D32,
        0xFF6A1B9A,
        0xFFC2185B,
        0xFF00838F,
        0xFFC62828,
        0xFF455A64
    )

    fun isKnownVectorKey(key: String): Boolean =
        CategoryIcons.find(key) != null || materialIcons.any { it.first == key }

    fun vectorFor(key: String): ImageVector =
        CategoryIcons.find(key)
            ?: materialIcons.firstOrNull { it.first == key }?.second
            ?: Icons.Rounded.Star
}

@Composable
fun FilterFunnelIcon(
    tint: Color,
    modifier: Modifier = Modifier.size(22.dp)
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val path = Path().apply {
            moveTo(w * 0.14f, h * 0.18f)
            lineTo(w * 0.86f, h * 0.18f)
            lineTo(w * 0.58f, h * 0.52f)
            lineTo(w * 0.58f, h * 0.84f)
            lineTo(w * 0.42f, h * 0.76f)
            lineTo(w * 0.42f, h * 0.52f)
            close()
        }
        drawPath(
            path = path,
            color = tint,
            style = Stroke(
                width = 2.dp.toPx(),
                cap = StrokeCap.Round,
                join = StrokeJoin.Round
            )
        )
    }
}

@Composable
fun CategoryGridIcon(
    tint: Color,
    modifier: Modifier = Modifier.size(18.dp)
) {
    Canvas(modifier = modifier) {
        val gap = size.width * 0.14f
        val cell = (size.width - gap) / 2f
        val strokeWidth = 1.6.dp.toPx()
        val inset = strokeWidth / 2f
        val drawCell = (cell - strokeWidth).coerceAtLeast(1f)
        val radius = CornerRadius(cell * 0.28f, cell * 0.28f)
        val stroke = Stroke(width = strokeWidth)
        listOf(
            Offset(inset, inset),
            Offset(cell + gap + inset, inset),
            Offset(inset, cell + gap + inset),
            Offset(cell + gap + inset, cell + gap + inset)
        ).forEach { topLeft ->
            drawRoundRect(
                color = tint,
                topLeft = topLeft,
                size = Size(drawCell, drawCell),
                cornerRadius = radius,
                style = stroke
            )
        }
    }
}

@Composable
fun ClockIcon(
    tint: Color,
    modifier: Modifier = Modifier.size(18.dp)
) {
    Canvas(modifier = modifier) {
        val stroke = Stroke(width = 1.8.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
        val radius = size.minDimension * 0.42f
        val center = Offset(size.width / 2f, size.height / 2f)
        drawCircle(color = tint, radius = radius, center = center, style = stroke)
        drawLine(
            color = tint,
            start = center,
            end = Offset(center.x, center.y - radius * 0.52f),
            strokeWidth = 1.8.dp.toPx(),
            cap = StrokeCap.Round
        )
        drawLine(
            color = tint,
            start = center,
            end = Offset(center.x + radius * 0.42f, center.y + radius * 0.12f),
            strokeWidth = 1.8.dp.toPx(),
            cap = StrokeCap.Round
        )
    }
}

@Composable
fun PrivacyEyeIcon(
    hidden: Boolean,
    tint: Color,
    modifier: Modifier = Modifier.size(22.dp)
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val stroke = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
        val eyePath = Path().apply {
            moveTo(w * 0.1f, h * 0.5f)
            quadraticTo(w * 0.5f, h * 0.14f, w * 0.9f, h * 0.5f)
            quadraticTo(w * 0.5f, h * 0.86f, w * 0.1f, h * 0.5f)
        }
        drawPath(eyePath, color = tint, style = stroke)
        drawCircle(
            color = tint,
            radius = w * 0.12f,
            center = Offset(w * 0.5f, h * 0.5f),
            style = stroke
        )
        if (hidden) {
            drawLine(
                color = tint,
                start = Offset(w * 0.18f, h * 0.82f),
                end = Offset(w * 0.82f, h * 0.18f),
                strokeWidth = 2.2.dp.toPx(),
                cap = StrokeCap.Round
            )
        }
    }
}

fun hasMathOperator(input: String): Boolean {
    val trimmed = input.trim()
    if (trimmed.isEmpty()) return false
    return trimmed.drop(1).any { it in charArrayOf('+', '-', '−', '*', '×', '/', '÷') }
}

fun evaluateAmountExpressionToMinor(input: String): Long? {
    val normalized = input
        .replace(",", "")
        .replace(" ", "")
        .replace("−", "-")
        .replace("×", "*")
        .replace("÷", "/")
        .trim()
    if (normalized.isEmpty() || normalized.length > 64) return null

    return runCatching {
        val values = mutableListOf<BigDecimal>()
        val ops = mutableListOf<Char>()
        var i = 0

        while (i < normalized.length) {
            var sign = BigDecimal.ONE
            if (values.size == ops.size && (normalized[i] == '+' || normalized[i] == '-')) {
                if (normalized[i] == '-') sign = BigDecimal.ONE.negate()
                i++
            }
            val start = i
            var dotCount = 0
            while (i < normalized.length && (normalized[i].isDigit() || normalized[i] == '.')) {
                if (normalized[i] == '.') dotCount++
                if (dotCount > 1) return@runCatching null
                i++
            }
            if (start == i) return@runCatching null
            val numStr = normalized.substring(start, i)
            if (numStr == ".") return@runCatching null
            values.add(BigDecimal(numStr).multiply(sign))

            if (i < normalized.length) {
                val op = normalized[i]
                if (op != '+' && op != '-' && op != '*' && op != '/') return@runCatching null
                ops.add(op)
                i++
            }
        }

        if (values.isEmpty() || values.size != ops.size + 1) return@runCatching null

        val addValues = mutableListOf(values[0])
        val addOps = mutableListOf<Char>()
        for (idx in ops.indices) {
            val op = ops[idx]
            val rhs = values[idx + 1]
            when (op) {
                '*' -> addValues[addValues.lastIndex] = addValues.last().multiply(rhs, MathContext.DECIMAL64)
                '/' -> {
                    if (rhs.compareTo(BigDecimal.ZERO) == 0) return@runCatching null
                    addValues[addValues.lastIndex] = addValues.last().divide(rhs, 6, RoundingMode.HALF_UP)
                }
                '+', '-' -> {
                    addOps.add(op)
                    addValues.add(rhs)
                }
            }
        }

        var result = addValues[0]
        for (idx in addOps.indices) {
            result = if (addOps[idx] == '+') result.add(addValues[idx + 1]) else result.subtract(addValues[idx + 1])
        }

        if (result <= BigDecimal.ZERO) return@runCatching null
        val minorBd = result.multiply(BigDecimal(100)).setScale(0, RoundingMode.HALF_UP)
        if (minorBd <= BigDecimal.ZERO || minorBd > BigDecimal(999_999_999_999L)) return@runCatching null
        minorBd.toLong()
    }.getOrNull()
}

fun formatShortDate(timestamp: Long): String {
    return Instant.ofEpochMilli(timestamp).atZone(ZoneId.systemDefault()).format(SHORT_DATE_FMT)
}

fun formatShortTime(timestamp: Long, is24Hour: Boolean): String {
    val fmt = if (is24Hour) TIME_24H_FMT else TIME_12H_FMT
    return Instant.ofEpochMilli(timestamp).atZone(ZoneId.systemDefault()).format(fmt)
}

fun formatCompactDate(utcMillis: Long): String {
    return Instant.ofEpochMilli(utcMillis).atZone(ZoneOffset.UTC).format(COMPACT_DATE_FMT)
}

fun formatUtcFullDate(utcMillis: Long): String {
    return Instant.ofEpochMilli(utcMillis).atZone(ZoneOffset.UTC).format(SHORT_DATE_FMT)
}

fun localMillisToUtcDateMillis(localMillis: Long): Long {
    val localDate = Instant.ofEpochMilli(localMillis).atZone(ZoneId.systemDefault()).toLocalDate()
    return localDate.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()
}

fun utcDateMillisToLocalRange(startUtcMillis: Long, endUtcMillis: Long): Pair<Long, Long> {
    val zone = ZoneId.systemDefault()
    val startDate = Instant.ofEpochMilli(startUtcMillis).atZone(ZoneOffset.UTC).toLocalDate()
    val endDate = Instant.ofEpochMilli(endUtcMillis).atZone(ZoneOffset.UTC).toLocalDate()
    val startLocal = startDate.atStartOfDay(zone).toInstant().toEpochMilli()
    val endLocal = endDate.plusDays(1).atStartOfDay(zone).toInstant().toEpochMilli() - 1L
    return startLocal to endLocal
}

fun utcDateMillisToLocalNoon(utcMillis: Long): Long {
    val zone = ZoneId.systemDefault()
    val date = Instant.ofEpochMilli(utcMillis).atZone(ZoneOffset.UTC).toLocalDate()
    return date.atTime(12, 0).atZone(zone).toInstant().toEpochMilli()
}

fun replaceDatePreservingTime(currentLocalMillis: Long, newUtcDateMillis: Long): Long {
    val zone = ZoneId.systemDefault()
    val existingTime = Instant.ofEpochMilli(currentLocalMillis).atZone(zone).toLocalTime()
    val pickedDate = Instant.ofEpochMilli(newUtcDateMillis).atZone(ZoneOffset.UTC).toLocalDate()
    return pickedDate.atTime(existingTime).atZone(zone).toInstant().toEpochMilli()
}

fun replaceTimePreservingDate(currentLocalMillis: Long, hour: Int, minute: Int): Long {
    val zone = ZoneId.systemDefault()
    val existingDate = Instant.ofEpochMilli(currentLocalMillis).atZone(zone).toLocalDate()
    return existingDate.atTime(hour.coerceIn(0, 23), minute.coerceIn(0, 59))
        .atZone(zone)
        .toInstant()
        .toEpochMilli()
}

@Composable
fun CategoryAvatar(
    category: CategoryEntity?,
    size: Dp = 42.dp
) {
    val context = LocalContext.current
    val bgColor = category?.colorArgb?.let { Color(it).copy(alpha = 0.18f) }
        ?: MaterialTheme.colorScheme.secondaryContainer
    val fgColor = category?.colorArgb?.let { Color(it) }
        ?: MaterialTheme.colorScheme.onSecondaryContainer

    Box(
        modifier = Modifier
            .size(size)
            .clip(CircleShape)
            .background(bgColor),
        contentAlignment = Alignment.Center
    ) {
        when (category?.iconType) {
            IconTypes.CUSTOM_IMAGE -> {
                val cacheKey = "icon:${category.iconValue}"
                val bitmap by produceState<ImageBitmap?>(
                    initialValue = BitmapMemoryCache.get(cacheKey),
                    key1 = category.iconValue
                ) {
                    val cached = BitmapMemoryCache.get(cacheKey)
                    if (cached != null) {
                        value = cached
                        return@produceState
                    }
                    value = null
                    value = withContext(Dispatchers.IO) {
                        val file = safeMediaFile(File(context.filesDir, "icons"), category.iconValue)
                        if (file != null && file.exists()) {
                            BitmapFactory.decodeFile(file.absolutePath)?.asImageBitmap()?.also {
                                BitmapMemoryCache.put(cacheKey, it)
                            }
                        } else null
                    }
                }
                if (bitmap != null) {
                    Image(
                        bitmap = bitmap!!,
                        contentDescription = category.name,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize().clip(CircleShape)
                    )
                } else {
                    Text("🖼️", fontSize = (size.value * 0.45f).sp)
                }
            }

            IconTypes.MATERIAL -> {
                Icon(
                    imageVector = IconRegistry.vectorFor(category.iconValue),
                    contentDescription = category.name,
                    tint = fgColor,
                    modifier = Modifier.size(size * 0.56f)
                )
            }

            ICON_TYPE_MONOGRAM -> {
                val label = category.iconValue.trim().take(3).uppercase(Locale.US).ifEmpty { "?" }
                val scale = when (label.length) {
                    1 -> 0.46f
                    2 -> 0.36f
                    else -> 0.28f
                }
                Text(
                    text = label,
                    color = fgColor,
                    fontWeight = FontWeight.Bold,
                    fontSize = (size.value * scale).sp,
                    maxLines = 1,
                    softWrap = false
                )
            }

            else -> {
                Text(
                    text = category?.iconValue ?: "?",
                    fontSize = (size.value * 0.48f).sp
                )
            }
        }
    }
}

@Composable
fun ReceiptThumbnailPreview(
    filename: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val cacheKey = "thumb:$filename"
    val bitmap by produceState<ImageBitmap?>(
        initialValue = BitmapMemoryCache.get(cacheKey),
        key1 = filename
    ) {
        val cached = BitmapMemoryCache.get(cacheKey)
        if (cached != null) {
            value = cached
            return@produceState
        }
        value = null
        value = withContext(Dispatchers.IO) {
            val file = safeMediaFile(File(context.filesDir, "receipts"), filename)
            if (file == null || !file.exists()) return@withContext null
            val opts = BitmapFactory.Options().apply {
                inSampleSize = 4
                inPreferredConfig = Bitmap.Config.RGB_565
            }
            BitmapFactory.decodeFile(file.absolutePath, opts)?.asImageBitmap()?.also {
                BitmapMemoryCache.put(cacheKey, it)
            }
        }
    }

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .height(170.dp)
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick),
        color = MaterialTheme.colorScheme.surfaceVariant,
        shape = RoundedCornerShape(16.dp)
    ) {
        Box(contentAlignment = Alignment.Center) {
            if (bitmap != null) {
                Image(
                    bitmap = bitmap!!,
                    contentDescription = "Transaction screenshot",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                Surface(
                    color = Color.Black.copy(alpha = 0.58f),
                    shape = RoundedCornerShape(20.dp),
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(10.dp)
                ) {
                    Text(
                        text = "Tap to view full screen",
                        color = Color.White,
                        style = MaterialTheme.typography.labelSmall,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                    )
                }
            } else {
                Text(
                    text = "Receipt file missing locally",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
fun ReceiptViewerDialog(
    filename: String,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val bitmap by produceState<ImageBitmap?>(initialValue = null, key1 = filename) {
        value = withContext(Dispatchers.IO) {
            val file = safeMediaFile(File(context.filesDir, "receipts"), filename)
            if (file == null || !file.exists()) return@withContext null
            val opts = BitmapFactory.Options().apply {
                inPreferredConfig = Bitmap.Config.RGB_565
            }
            BitmapFactory.decodeFile(file.absolutePath, opts)?.asImageBitmap()
        }
    }

    var scale by remember { mutableFloatStateOf(1f) }
    var offset by remember { mutableStateOf(Offset.Zero) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.95f))
        ) {
            if (bitmap != null) {
                Image(
                    bitmap = bitmap!!,
                    contentDescription = "Full screen receipt screenshot",
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .fillMaxSize()
                        .pointerInput(Unit) {
                            detectTransformGestures { _, pan, zoom, _ ->
                                val updatedScale = (scale * zoom).coerceIn(1f, 5f)
                                scale = updatedScale
                                offset = if (updatedScale > 1f) offset + pan else Offset.Zero
                            }
                        }
                        .graphicsLayer(
                            scaleX = scale,
                            scaleY = scale,
                            translationX = offset.x,
                            translationY = offset.y
                        )
                )
            } else {
                Text(
                    text = "Screenshot not available on this device yet.",
                    color = Color.White,
                    style = MaterialTheme.typography.bodyLarge,
                    modifier = Modifier.align(Alignment.Center)
                )
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.TopCenter)
                    .background(Color.Black.copy(alpha = 0.55f))
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Transaction Screenshot",
                    color = Color.White,
                    style = MaterialTheme.typography.titleMedium
                )
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (scale > 1.05f) {
                        TextButton(onClick = {
                            scale = 1f
                            offset = Offset.Zero
                        }) {
                            Text("Reset Zoom", color = Color.White)
                        }
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Rounded.Close, contentDescription = "Close", tint = Color.White)
                    }
                }
            }

            if (bitmap != null) {
                Surface(
                    color = Color.Black.copy(alpha = 0.55f),
                    shape = RoundedCornerShape(20.dp),
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(bottom = 24.dp)
                ) {
                    Text(
                        text = "Pinch to zoom • Drag to pan",
                        color = Color.White.copy(alpha = 0.85f),
                        style = MaterialTheme.typography.labelMedium,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                    )
                }
            }
        }
    }
}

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
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp),
            shape = MaterialTheme.shapes.extraLarge,
            tonalElevation = 6.dp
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
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            shape = MaterialTheme.shapes.extraLarge,
            tonalElevation = 6.dp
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
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            shape = MaterialTheme.shapes.extraLarge,
            tonalElevation = 6.dp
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
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            shape = MaterialTheme.shapes.extraLarge,
            tonalElevation = 6.dp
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
                        border = BorderStroke(1.dp, moneyColors.cardBorder),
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
                                        border = BorderStroke(1.dp, moneyColors.pillBorder)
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
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            shape = MaterialTheme.shapes.extraLarge,
            tonalElevation = 6.dp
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
                    border = BorderStroke(1.dp, moneyColors.pillBorder),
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
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            shape = MaterialTheme.shapes.extraLarge,
            tonalElevation = 6.dp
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
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            shape = MaterialTheme.shapes.extraLarge,
            tonalElevation = 6.dp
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
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            shape = MaterialTheme.shapes.extraLarge,
            tonalElevation = 6.dp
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
                                                    border = BorderStroke(1.dp, moneyColors.pillBorder),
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
                                    border = BorderStroke(1.dp, moneyColors.pillBorder),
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
                                        border = BorderStroke(1.dp, moneyColors.pillBorder),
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
                                        border = BorderStroke(1.dp, moneyColors.pillBorder),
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
                                            border = BorderStroke(1.dp, moneyColors.pillBorder),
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
                                        border = BorderStroke(1.dp, moneyColors.pillBorder),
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
                                    border = BorderStroke(1.dp, moneyColors.pillBorder),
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
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            shape = MaterialTheme.shapes.extraLarge,
            tonalElevation = 6.dp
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
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            shape = MaterialTheme.shapes.extraLarge,
            tonalElevation = 6.dp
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
                        border = BorderStroke(1.dp, LocalMoneyColors.current.pillBorder),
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
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            shape = MaterialTheme.shapes.extraLarge,
            tonalElevation = 6.dp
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
                    border = BorderStroke(1.dp, LocalMoneyColors.current.pillBorder),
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
