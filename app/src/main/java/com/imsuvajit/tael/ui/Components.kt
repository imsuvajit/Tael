package com.imsuvajit.tael.ui

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBox
import androidx.compose.material.icons.rounded.AccountCircle
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DateRange
import androidx.compose.material.icons.rounded.Email
import androidx.compose.material.icons.rounded.Face
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Phone
import androidx.compose.material.icons.rounded.Place
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Send
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.ShoppingCart
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.ThumbUp
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.imsuvajit.tael.data.CategoryEntity
import com.imsuvajit.tael.data.IconTypes
import java.io.File
import java.math.BigDecimal
import java.math.MathContext
import java.math.RoundingMode
import java.time.Instant
import java.time.ZoneId
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

enum class HistoryDateMode { ALL, DAY, MONTH, YEAR, CUSTOM }

private val SHORT_DATE_FMT: DateTimeFormatter = DateTimeFormatter.ofPattern("dd MMM yyyy", Locale.getDefault())
private val COMPACT_DATE_FMT: DateTimeFormatter = DateTimeFormatter.ofPattern("dd MMM", Locale.getDefault())
private val TIME_12H_FMT: DateTimeFormatter = DateTimeFormatter.ofPattern("h:mm a", Locale.getDefault())
private val TIME_24H_FMT: DateTimeFormatter = DateTimeFormatter.ofPattern("HH:mm", Locale.getDefault())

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
