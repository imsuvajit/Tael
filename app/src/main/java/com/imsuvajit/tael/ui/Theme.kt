package com.imsuvajit.tael.ui

import android.app.Activity
import android.app.ActivityManager
import android.content.Context
import android.content.ContextWrapper
import android.os.Build
import android.util.LruCache
import android.view.WindowManager
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Card
import androidx.compose.material3.CardColors
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.DialogWindowProvider
import androidx.core.view.WindowCompat
import java.util.Locale

enum class AppThemePreset(val label: String, val previewColor: Color) {
    EMERALD("Emerald", Color(0xFF10B981)),
    OCEAN("Ocean", Color(0xFF0EA5E9)),
    INDIGO("Indigo", Color(0xFF6366F1)),
    AMBER("Amber", Color(0xFFF59E0B)),
    MONOCHROME("Mono", Color(0xFF94A3B8)),
    DYNAMIC("Dynamic", Color(0xFFEC4899))
}

enum class AppDarkMode(val label: String) {
    SYSTEM("System"),
    DARK("Dark"),
    LIGHT("Light")
}

@Immutable
data class ThemeSettings(
    val preset: AppThemePreset = AppThemePreset.EMERALD,
    val darkMode: AppDarkMode = AppDarkMode.SYSTEM,
    val amoledBlack: Boolean = false,
    val liquidGlass: Boolean = false
)

@Immutable
data class MoneySemanticColors(
    val income: Color,
    val expense: Color,
    val warning: Color,
    val pillContainer: Color,
    val pillBorder: Color,
    val cardBorder: Color,
    val heroStart: Color,
    val heroEnd: Color,
    val heroOnContent: Color,
    val isLiquidGlass: Boolean = false,
    val isDarkTheme: Boolean = true,
    val isAmoledBlack: Boolean = false,
    val supportsGlassBlur: Boolean = false,
    val glassSurface: Color = Color(0x701E2634),
    val glassSurfaceElevated: Color = Color(0x9E1E2634),
    val glassDialogSurface: Color = Color(0xBA141822),
    val glassHighlight: Color = Color(0x8AFFFFFF),
    val glassBorder: Color = Color(0x26FFFFFF),
    val glassSheen: Color = Color(0x2EFFFFFF),
    val glassOrbPrimary: Color = Color(0x7010B981),
    val glassOrbSecondary: Color = Color(0x5938BDF8),
    val glassOrbTertiary: Color = Color(0x455EEAD4)
)

val LocalMoneyColors = staticCompositionLocalOf {
    MoneySemanticColors(
        income = Color(0xFF10B981),
        expense = Color(0xFFF87171),
        warning = Color(0xFFF59E0B),
        pillContainer = Color(0xFF232833),
        pillBorder = Color(0xFF353D4D),
        cardBorder = Color(0xFF262C38),
        heroStart = Color(0xFF0F766E),
        heroEnd = Color(0xFF064E3B),
        heroOnContent = Color.White
    )
}

object BitmapMemoryCache {
    private val cache = object : LruCache<String, ImageBitmap>(4 * 1024) {
        override fun sizeOf(key: String, value: ImageBitmap): Int {
            val kb = (value.width.toLong() * value.height.toLong() * 4L) / 1024L
            return kb.coerceIn(1L, Int.MAX_VALUE.toLong()).toInt()
        }
    }

    fun get(key: String): ImageBitmap? = cache.get(key)

    fun put(key: String, bitmap: ImageBitmap) {
        cache.put(key, bitmap)
    }

    fun clear() {
        cache.evictAll()
    }
}

private fun Context.findActivity(): Activity? {
    var current: Context? = this
    while (current is ContextWrapper) {
        if (current is Activity) return current
        current = current.baseContext
    }
    return null
}

private fun formatIndianInteger(value: Long): String {
    val digits = value.toString()
    if (digits.length <= 3) return digits
    val last3 = digits.substring(digits.length - 3)
    val prefix = digits.substring(0, digits.length - 3)
    val sb = StringBuilder(digits.length + prefix.length / 2 + 1)
    val firstChunkLen = prefix.length % 2
    var idx = 0
    if (firstChunkLen > 0) {
        sb.append(prefix, 0, firstChunkLen)
        idx = firstChunkLen
    }
    while (idx < prefix.length) {
        if (sb.isNotEmpty()) sb.append(',')
        sb.append(prefix, idx, idx + 2)
        idx += 2
    }
    sb.append(',').append(last3)
    return sb.toString()
}

fun formatMoney(amountMinor: Long, currency: String): String {
    val negative = amountMinor < 0L
    val absValue = if (amountMinor == Long.MIN_VALUE) Long.MAX_VALUE else kotlin.math.abs(amountMinor)
    val major = absValue / 100L
    val minor = absValue % 100L
    val majorFormatted = if (currency == "₹") {
        formatIndianInteger(major)
    } else {
        String.format(Locale.US, "%,d", major)
    }
    val prefix = if (negative) "-$currency" else currency
    return "$prefix$majorFormatted.${String.format(Locale.US, "%02d", minor)}"
}

fun formatDisplayMoney(
    amountMinor: Long,
    currency: String,
    privacyMode: Boolean,
    showPlus: Boolean = false
): String {
    if (privacyMode) return "${currency}••••"
    val formatted = formatMoney(amountMinor, currency)
    return if (showPlus && amountMinor > 0L) "+$formatted" else formatted
}

@Composable
fun TaelTheme(
    settings: ThemeSettings,
    content: @Composable () -> Unit
) {
    val systemDark = isSystemInDarkTheme()
    val useDark = when (settings.darkMode) {
        AppDarkMode.SYSTEM -> systemDark
        AppDarkMode.DARK -> true
        AppDarkMode.LIGHT -> false
    }
    val isAmoled = useDark && settings.amoledBlack
    val isGlass = settings.liquidGlass
    val context = LocalContext.current
    val view = LocalView.current

    val isLowRamDevice = remember(context) {
        val am = context.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
        am?.isLowRamDevice == true
    }
    val supportsGlassBlur = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && !isLowRamDevice

    if (!view.isInEditMode) {
        SideEffect {
            val window = context.findActivity()?.window ?: return@SideEffect
            val controller = WindowCompat.getInsetsController(window, view)
            controller.isAppearanceLightStatusBars = !useDark
            controller.isAppearanceLightNavigationBars = !useDark
        }
    }

    val baseScheme = when {
        settings.preset == AppThemePreset.DYNAMIC && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            if (useDark) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }
        useDark -> buildDarkPresetScheme(settings.preset)
        else -> buildLightPresetScheme(settings.preset)
    }

    val amoledAdjustedScheme = if (isAmoled) {
        baseScheme.copy(
            background = Color(0xFF000000),
            surface = Color(0xFF000000),
            surfaceContainerLowest = Color(0xFF000000),
            surfaceContainerLow = Color(0xFF0B0D11),
            surfaceContainer = Color(0xFF12151B),
            surfaceContainerHigh = Color(0xFF1A1E26),
            surfaceContainerHighest = Color(0xFF232833),
            surfaceVariant = Color(0xFF1A1E26)
        )
    } else {
        baseScheme
    }

    // Vivid, iOS-inspired Liquid Glass calibration:
    // - Light: bright milky translucent glass over soft luminous aurora
    // - Dark: smoked translucent glass with bright specular catch-lights
    // - Pure Black AMOLED Obsidian Glass: 100% #000000 OLED backdrop with neutral smoked glass
    //   cards, internal top-edge sheen, micro-refraction inside cards, and crisp specular rims
    val glassSurface = when {
        !useDark -> Color.White.copy(alpha = 0.50f)
        isAmoled -> Color.White.copy(alpha = 0.06f)
        else -> amoledAdjustedScheme.surfaceContainerHighest.copy(alpha = 0.44f)
    }
    val glassSurfaceElevated = when {
        !useDark -> Color.White.copy(alpha = 0.68f)
        isAmoled -> Color(0xFF070709).copy(alpha = 0.90f)
        else -> amoledAdjustedScheme.surfaceContainerHigh.copy(alpha = 0.62f)
    }
    val glassDialogSurface = when {
        !useDark -> Color.White.copy(alpha = 0.85f)
        isAmoled -> Color(0xFF0A0A0D).copy(alpha = 0.84f)
        else -> amoledAdjustedScheme.surfaceContainerHigh.copy(alpha = 0.80f)
    }
    val glassHighlight = when {
        !useDark -> Color.White.copy(alpha = 0.98f)
        isAmoled -> Color.White.copy(alpha = 0.50f)
        else -> Color.White.copy(alpha = 0.54f)
    }
    val glassBorder = when {
        !useDark -> Color(0xFF64748B).copy(alpha = 0.24f)
        isAmoled -> Color.White.copy(alpha = 0.11f)
        else -> Color.White.copy(alpha = 0.15f)
    }
    val glassSheen = when {
        !useDark -> Color.White.copy(alpha = 0.54f)
        isAmoled -> Color.White.copy(alpha = 0.12f)
        else -> Color.White.copy(alpha = 0.18f)
    }

    val (orb1Base, orb2Base, orb3Base) = when (settings.preset) {
        AppThemePreset.EMERALD -> Triple(Color(0xFF10B981), Color(0xFF0EA5E9), Color(0xFF2DD4BF))
        AppThemePreset.OCEAN -> Triple(Color(0xFF0EA5E9), Color(0xFF6366F1), Color(0xFF38BDF8))
        AppThemePreset.INDIGO -> Triple(Color(0xFF6366F1), Color(0xFFA855F7), Color(0xFF38BDF8))
        AppThemePreset.AMBER -> Triple(Color(0xFFF59E0B), Color(0xFFFB7185), Color(0xFFFB923C))
        AppThemePreset.MONOCHROME -> Triple(Color(0xFF64748B), Color(0xFF94A3B8), Color(0xFF475569))
        AppThemePreset.DYNAMIC -> Triple(
            amoledAdjustedScheme.primary,
            amoledAdjustedScheme.tertiary,
            amoledAdjustedScheme.secondary
        )
    }

    val (orbAlpha1, orbAlpha2, orbAlpha3) = when {
        !useDark -> Triple(0.38f, 0.30f, 0.24f)
        isAmoled -> Triple(0.34f, 0.25f, 0.20f) // Obsidian Glass: keeps true #000000 OLED base with glowing refraction pools
        else -> Triple(0.46f, 0.36f, 0.28f)
    }

    // Standard Material 3 Cards use surfaceContainerHighest, ModalBottomSheets use surfaceContainerLow,
    // and AlertDialogs use surfaceContainerHigh. Mapping these tokens lets every Material 3 container
    // inherit frosted translucency automatically while keeping text crisp.
    val colorScheme = if (isGlass) {
        amoledAdjustedScheme.copy(
            surfaceContainerHighest = glassSurface,
            surfaceContainerLow = glassSurfaceElevated,
            surfaceContainer = glassSurfaceElevated,
            surfaceContainerHigh = glassDialogSurface
        )
    } else {
        amoledAdjustedScheme
    }

    val (heroStart, heroEnd, heroOnContent) = when (settings.preset) {
        AppThemePreset.EMERALD -> Triple(Color(0xFF0D9488), Color(0xFF065F46), Color.White)
        AppThemePreset.OCEAN -> Triple(Color(0xFF0284C7), Color(0xFF1E3A8A), Color.White)
        AppThemePreset.INDIGO -> Triple(Color(0xFF6366F1), Color(0xFF3730A3), Color.White)
        AppThemePreset.AMBER -> Triple(Color(0xFFD97706), Color(0xFF92400E), Color.White)
        AppThemePreset.MONOCHROME -> {
            if (useDark) Triple(Color(0xFF334155), Color(0xFF0F172A), Color.White)
            else Triple(Color(0xFF334155), Color(0xFF1E293B), Color.White)
        }
        AppThemePreset.DYNAMIC -> Triple(
            colorScheme.primaryContainer,
            colorScheme.secondaryContainer,
            colorScheme.onPrimaryContainer
        )
    }

    val semanticColors = MoneySemanticColors(
        income = if (useDark) Color(0xFF34D399) else Color(0xFF059669),
        expense = if (useDark) Color(0xFFF87171) else Color(0xFFDC2626),
        warning = if (useDark) Color(0xFFFBBF24) else Color(0xFFD97706),
        pillContainer = when {
            isGlass && !useDark -> Color.White.copy(alpha = 0.54f)
            isGlass && isAmoled -> Color.White.copy(alpha = 0.07f)
            isGlass -> Color.White.copy(alpha = 0.13f)
            useDark && isAmoled -> Color(0xFF1D222B)
            useDark -> Color(0xFF262D3A)
            else -> Color(0xFFE9EEF5)
        },
        pillBorder = when {
            isGlass && !useDark -> Color.White.copy(alpha = 0.92f)
            isGlass && isAmoled -> Color.White.copy(alpha = 0.24f)
            isGlass -> Color.White.copy(alpha = 0.34f)
            useDark -> Color(0xFF3B4456)
            else -> Color(0xFFCBD5E1)
        },
        cardBorder = when {
            isGlass && useDark -> glassHighlight.copy(alpha = 0.36f)
            isGlass -> glassHighlight
            useDark -> Color(0xFF232A36)
            else -> Color(0xFFE2E8F0)
        },
        heroStart = heroStart,
        heroEnd = heroEnd,
        heroOnContent = heroOnContent,
        isLiquidGlass = isGlass,
        isDarkTheme = useDark,
        isAmoledBlack = isAmoled,
        supportsGlassBlur = supportsGlassBlur,
        glassSurface = glassSurface,
        glassSurfaceElevated = glassSurfaceElevated,
        glassDialogSurface = glassDialogSurface,
        glassHighlight = glassHighlight,
        glassBorder = glassBorder,
        glassSheen = glassSheen,
        glassOrbPrimary = orb1Base.copy(alpha = orbAlpha1),
        glassOrbSecondary = orb2Base.copy(alpha = orbAlpha2),
        glassOrbTertiary = orb3Base.copy(alpha = orbAlpha3)
    )

    CompositionLocalProvider(LocalMoneyColors provides semanticColors) {
        MaterialTheme(colorScheme = colorScheme, content = content)
    }
}

/**
 * Ambient aurora backdrop that sits behind the app shell when Liquid Glass is enabled.
 * Zero extra drawing cost when Liquid Glass is off; automatically skips GPU blur on
 * Android 8–11 and low-RAM devices while keeping smooth radial-gradient depth.
 */
@Composable
fun LiquidGlassBackdrop(
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    val moneyColors = LocalMoneyColors.current
    val baseBg = MaterialTheme.colorScheme.background

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(baseBg)
    ) {
        if (moneyColors.isLiquidGlass && !moneyColors.isAmoledBlack) {
            val orbModifier = if (moneyColors.supportsGlassBlur) {
                Modifier
                    .fillMaxSize()
                    .blur(24.dp)
            } else {
                Modifier.fillMaxSize()
            }

            Canvas(modifier = orbModifier) {
                val w = size.width
                val h = size.height
                val minDim = minOf(w, h)

                // Top-left primary aurora orb
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(moneyColors.glassOrbPrimary, Color.Transparent),
                        center = Offset(w * 0.16f, h * 0.12f),
                        radius = minDim * 0.92f
                    ),
                    radius = minDim * 0.92f,
                    center = Offset(w * 0.16f, h * 0.12f)
                )

                // Mid-right secondary aurora orb
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(moneyColors.glassOrbSecondary, Color.Transparent),
                        center = Offset(w * 0.88f, h * 0.44f),
                        radius = minDim * 0.86f
                    ),
                    radius = minDim * 0.86f,
                    center = Offset(w * 0.88f, h * 0.44f)
                )

                // Bottom-left tertiary aurora orb (shines behind bottom navigation bar)
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(moneyColors.glassOrbTertiary, Color.Transparent),
                        center = Offset(w * 0.24f, h * 0.88f),
                        radius = minDim * 0.84f
                    ),
                    radius = minDim * 0.84f,
                    center = Offset(w * 0.24f, h * 0.88f)
                )
            }
        }

        content()
    }
}

/**
 * Diagonal iOS-style specular rim brush: bright top-left highlight tapering to a subtle
 * chromatic glass tint and a soft bottom-right refraction bounce.
 */
@Composable
fun liquidGlassBorderBrush(): Brush {
    val moneyColors = LocalMoneyColors.current
    val chromaticTint = moneyColors.glassOrbPrimary.copy(
        alpha = if (moneyColors.isDarkTheme) 0.26f else 0.18f
    )
    return Brush.linearGradient(
        colors = listOf(
            moneyColors.glassHighlight,
            moneyColors.glassBorder,
            chromaticTint,
            moneyColors.glassHighlight.copy(alpha = moneyColors.glassHighlight.alpha * 0.62f)
        )
    )
}

@Composable
fun taelPillBorder(): BorderStroke {
    val moneyColors = LocalMoneyColors.current
    return if (moneyColors.isLiquidGlass) {
        BorderStroke(1.dp, liquidGlassBorderBrush())
    } else {
        BorderStroke(1.dp, moneyColors.pillBorder)
    }
}

/**
 * Applies frosted Liquid Glass fill, subtle top-edge sheen, and diagonal specular rim when
 * Liquid Glass is enabled. Falls back cleanly to a standard surface container when off.
 */
@Composable
fun Modifier.liquidGlassSurface(
    shape: Shape = RoundedCornerShape(22.dp),
    elevated: Boolean = false,
    borderWidth: Dp = 1.25.dp
): Modifier {
    val moneyColors = LocalMoneyColors.current
    if (!moneyColors.isLiquidGlass) {
        val fallbackBg = if (elevated) {
            MaterialTheme.colorScheme.surfaceContainer
        } else {
            MaterialTheme.colorScheme.surfaceContainerHighest
        }
        return this
            .clip(shape)
            .background(fallbackBg)
            .border(BorderStroke(1.dp, moneyColors.cardBorder), shape)
    }

    val fillColor = if (elevated) moneyColors.glassSurfaceElevated else moneyColors.glassSurface
    val sheenColor = moneyColors.glassSheen
    val borderBrush = liquidGlassBorderBrush()

    return this
        .clip(shape)
        .background(fillColor)
        .drawBehind {
            drawRect(
                brush = Brush.verticalGradient(
                    colors = listOf(sheenColor, Color.Transparent),
                    startY = 0f,
                    endY = size.height * 0.42f
                )
            )
        }
        .border(BorderStroke(borderWidth, borderBrush), shape)
}

@Composable
fun taelCardColors(elevated: Boolean = false): CardColors {
    val moneyColors = LocalMoneyColors.current
    return if (moneyColors.isLiquidGlass) {
        CardDefaults.cardColors(
            containerColor = if (elevated) moneyColors.glassSurfaceElevated else moneyColors.glassSurface
        )
    } else {
        CardDefaults.cardColors()
    }
}

@Composable
fun taelCardBorder(): BorderStroke? {
    val moneyColors = LocalMoneyColors.current
    return if (moneyColors.isLiquidGlass) {
        BorderStroke(1.25.dp, liquidGlassBorderBrush())
    } else {
        null
    }
}

@Composable
fun TaelSurfaceCard(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(20.dp),
    elevated: Boolean = false,
    border: BorderStroke? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val moneyColors = LocalMoneyColors.current
    if (!moneyColors.isLiquidGlass) {
        Card(
            modifier = modifier,
            shape = shape,
            colors = CardDefaults.cardColors(),
            border = border,
            content = content
        )
        return
    }

    val fillColor = if (elevated) moneyColors.glassSurfaceElevated else moneyColors.glassSurface
    val sheenColor = moneyColors.glassSheen
    val orbPrimary = moneyColors.glassOrbPrimary
    val cornerGlowFactor = if (moneyColors.isAmoledBlack) 0.22f else 0.28f

    Card(
        modifier = modifier
            .clip(shape)
            .drawBehind {
                drawRect(color = fillColor)
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(orbPrimary.copy(alpha = orbPrimary.alpha * cornerGlowFactor), Color.Transparent),
                        center = Offset(size.width * 0.10f, 0f),
                        radius = size.maxDimension * 0.65f
                    ),
                    radius = size.maxDimension * 0.65f,
                    center = Offset(size.width * 0.10f, 0f)
                )
                drawRect(
                    brush = Brush.verticalGradient(
                        colors = listOf(sheenColor, Color.Transparent),
                        startY = 0f,
                        endY = size.height * 0.40f
                    )
                )
            },
        shape = shape,
        colors = CardDefaults.cardColors(
            containerColor = Color.Transparent,
            contentColor = MaterialTheme.colorScheme.onSurface
        ),
        border = border ?: BorderStroke(1.25.dp, liquidGlassBorderBrush()),
        content = content
    )
}

/**
 * Dialog surface container that upgrades automatically to frosted iOS Liquid Glass when enabled:
 * - Android 12+ (non-low-RAM): enables native real-time window backdrop blur behind the dialog.
 * - All Android versions: renders a translucent glass body with subtle internal preset refraction,
 *   curved top-edge specular sheen, and a crisp 1.25.dp diagonal specular rim.
 * - Liquid Glass off: renders standard Material 3 elevated Surface unchanged.
 */
@Composable
fun TaelGlassDialogSurface(
    modifier: Modifier = Modifier,
    shape: Shape = MaterialTheme.shapes.extraLarge,
    content: @Composable () -> Unit
) {
    val moneyColors = LocalMoneyColors.current
    val view = LocalView.current

    if (!view.isInEditMode) {
        SideEffect {
            val dialogWindow = (view.parent as? DialogWindowProvider)?.window
            if (dialogWindow != null) {
                runCatching {
                    if (moneyColors.isLiquidGlass) {
                        dialogWindow.setDimAmount(if (moneyColors.isDarkTheme) 0.38f else 0.24f)
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && moneyColors.supportsGlassBlur) {
                            @Suppress("DEPRECATION")
                            dialogWindow.addFlags(WindowManager.LayoutParams.FLAG_BLUR_BEHIND)
                            val lp = dialogWindow.attributes
                            if (lp.blurBehindRadius != 64) {
                                lp.blurBehindRadius = 64
                                dialogWindow.attributes = lp
                            }
                        }
                    } else {
                        dialogWindow.setDimAmount(0.6f)
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                            @Suppress("DEPRECATION")
                            dialogWindow.clearFlags(WindowManager.LayoutParams.FLAG_BLUR_BEHIND)
                            val lp = dialogWindow.attributes
                            if (lp.blurBehindRadius != 0) {
                                lp.blurBehindRadius = 0
                                dialogWindow.attributes = lp
                            }
                        }
                    }
                }
            }
        }
    }

    if (!moneyColors.isLiquidGlass) {
        Surface(
            modifier = modifier,
            shape = shape,
            tonalElevation = 6.dp,
            content = content
        )
        return
    }

    val dialogFill = moneyColors.glassDialogSurface
    val frostVeil = Color.White.copy(
        alpha = when {
            !moneyColors.isDarkTheme -> 0.14f
            moneyColors.isAmoledBlack -> 0.02f
            else -> 0.06f
        }
    )
    val sheenMultiplier = if (moneyColors.isAmoledBlack) 0.85f else 1.15f
    val sheenColor = moneyColors.glassSheen.copy(
        alpha = (moneyColors.glassSheen.alpha * sheenMultiplier).coerceAtMost(0.95f)
    )
    val orbPrimary = moneyColors.glassOrbPrimary
    val orbSecondary = moneyColors.glassOrbSecondary
    val primaryOrbScale = if (moneyColors.isAmoledBlack) 0.24f else 0.56f
    val secondaryOrbScale = if (moneyColors.isAmoledBlack) 0.18f else 0.44f
    val borderBrush = liquidGlassBorderBrush()

    Surface(
        modifier = modifier
            .clip(shape)
            .drawBehind {
                drawRect(color = dialogFill)
                drawRect(color = frostVeil)
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(orbPrimary.copy(alpha = orbPrimary.alpha * primaryOrbScale), Color.Transparent),
                        center = Offset(size.width * 0.12f, size.height * 0.08f),
                        radius = size.maxDimension * 0.72f
                    ),
                    radius = size.maxDimension * 0.72f,
                    center = Offset(size.width * 0.12f, size.height * 0.08f)
                )
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(orbSecondary.copy(alpha = orbSecondary.alpha * secondaryOrbScale), Color.Transparent),
                        center = Offset(size.width * 0.90f, size.height * 0.92f),
                        radius = size.maxDimension * 0.64f
                    ),
                    radius = size.maxDimension * 0.64f,
                    center = Offset(size.width * 0.90f, size.height * 0.92f)
                )
                drawRect(
                    brush = Brush.verticalGradient(
                        colors = listOf(sheenColor, Color.Transparent),
                        startY = 0f,
                        endY = size.height * 0.42f
                    )
                )
            },
        shape = shape,
        color = Color.Transparent,
        contentColor = MaterialTheme.colorScheme.onSurface,
        tonalElevation = 0.dp,
        shadowElevation = 0.dp,
        border = BorderStroke(1.25.dp, borderBrush),
        content = content
    )
}

private fun buildDarkPresetScheme(preset: AppThemePreset) = when (preset) {
    AppThemePreset.EMERALD -> darkColorScheme(
        primary = Color(0xFF34D399),
        onPrimary = Color(0xFF022C22),
        primaryContainer = Color(0xFF0F3D34),
        onPrimaryContainer = Color(0xFFA7F3D0),
        secondary = Color(0xFF5EEAD4),
        onSecondary = Color(0xFF042F2E),
        secondaryContainer = Color(0xFF1D2832),
        onSecondaryContainer = Color(0xFFD9F9F4),
        tertiary = Color(0xFF38BDF8),
        onTertiary = Color(0xFF082F49),
        tertiaryContainer = Color(0xFF16324A),
        onTertiaryContainer = Color(0xFFBAE6FD),
        background = Color(0xFF0D1117),
        onBackground = Color(0xFFF1F5F9),
        surface = Color(0xFF0D1117),
        onSurface = Color(0xFFF1F5F9),
        surfaceVariant = Color(0xFF1B222E),
        onSurfaceVariant = Color(0xFF94A3B8),
        surfaceContainerLowest = Color(0xFF090C10),
        surfaceContainerLow = Color(0xFF131922),
        surfaceContainer = Color(0xFF171E29),
        surfaceContainerHigh = Color(0xFF1E2634),
        surfaceContainerHighest = Color(0xFF273142),
        outline = Color(0xFF364152),
        error = Color(0xFFF87171)
    )

    AppThemePreset.OCEAN -> darkColorScheme(
        primary = Color(0xFF38BDF8),
        onPrimary = Color(0xFF082F49),
        primaryContainer = Color(0xFF0F3554),
        onPrimaryContainer = Color(0xFFBAE6FD),
        secondary = Color(0xFF60A5FA),
        onSecondary = Color(0xFF0F172A),
        secondaryContainer = Color(0xFF1C293B),
        onSecondaryContainer = Color(0xFFDBEAFE),
        tertiary = Color(0xFF34D399),
        onTertiary = Color(0xFF022C22),
        tertiaryContainer = Color(0xFF113933),
        onTertiaryContainer = Color(0xFFA7F3D0),
        background = Color(0xFF0B111C),
        onBackground = Color(0xFFF1F5F9),
        surface = Color(0xFF0B111C),
        onSurface = Color(0xFFF1F5F9),
        surfaceVariant = Color(0xFF192233),
        onSurfaceVariant = Color(0xFF94A3B8),
        surfaceContainerLowest = Color(0xFF070B12),
        surfaceContainerLow = Color(0xFF111927),
        surfaceContainer = Color(0xFF162030),
        surfaceContainerHigh = Color(0xFF1D293D),
        surfaceContainerHighest = Color(0xFF26354D),
        outline = Color(0xFF334155),
        error = Color(0xFFF87171)
    )

    AppThemePreset.INDIGO -> darkColorScheme(
        primary = Color(0xFF818CF8),
        onPrimary = Color(0xFF1E1B4B),
        primaryContainer = Color(0xFF28265C),
        onPrimaryContainer = Color(0xFFE0E7FF),
        secondary = Color(0xFFA78BFA),
        onSecondary = Color(0xFF2E1065),
        secondaryContainer = Color(0xFF24233D),
        onSecondaryContainer = Color(0xFFEDE9FE),
        tertiary = Color(0xFF34D399),
        onTertiary = Color(0xFF022C22),
        tertiaryContainer = Color(0xFF143832),
        onTertiaryContainer = Color(0xFFA7F3D0),
        background = Color(0xFF0E0E18),
        onBackground = Color(0xFFF3F4F6),
        surface = Color(0xFF0E0E18),
        onSurface = Color(0xFFF3F4F6),
        surfaceVariant = Color(0xFF1D1D2E),
        onSurfaceVariant = Color(0xFFA1A1AA),
        surfaceContainerLowest = Color(0xFF090910),
        surfaceContainerLow = Color(0xFF151524),
        surfaceContainer = Color(0xFF1A1A2C),
        surfaceContainerHigh = Color(0xFF222238),
        surfaceContainerHighest = Color(0xFF2C2C46),
        outline = Color(0xFF3F3F5C),
        error = Color(0xFFF87171)
    )

    AppThemePreset.AMBER -> darkColorScheme(
        primary = Color(0xFFFBBF24),
        onPrimary = Color(0xFF451A03),
        primaryContainer = Color(0xFF4A2E0B),
        onPrimaryContainer = Color(0xFFFEF3C7),
        secondary = Color(0xFFFB923C),
        onSecondary = Color(0xFF431407),
        secondaryContainer = Color(0xFF2E241C),
        onSecondaryContainer = Color(0xFFFFEDD5),
        tertiary = Color(0xFF34D399),
        onTertiary = Color(0xFF022C22),
        tertiaryContainer = Color(0xFF16382E),
        onTertiaryContainer = Color(0xFFA7F3D0),
        background = Color(0xFF12100E),
        onBackground = Color(0xFFFAF6F0),
        surface = Color(0xFF12100E),
        onSurface = Color(0xFFFAF6F0),
        surfaceVariant = Color(0xFF24201B),
        onSurfaceVariant = Color(0xFFB5AA9E),
        surfaceContainerLowest = Color(0xFF0B0A08),
        surfaceContainerLow = Color(0xFF1A1714),
        surfaceContainer = Color(0xFF201C18),
        surfaceContainerHigh = Color(0xFF29241F),
        surfaceContainerHighest = Color(0xFF332D27),
        outline = Color(0xFF4A4138),
        error = Color(0xFFF87171)
    )

    AppThemePreset.MONOCHROME, AppThemePreset.DYNAMIC -> darkColorScheme(
        primary = Color(0xFFE2E8F0),
        onPrimary = Color(0xFF0F172A),
        primaryContainer = Color(0xFF293240),
        onPrimaryContainer = Color(0xFFF8FAFC),
        secondary = Color(0xFF94A3B8),
        onSecondary = Color(0xFF0F172A),
        secondaryContainer = Color(0xFF202630),
        onSecondaryContainer = Color(0xFFE2E8F0),
        tertiary = Color(0xFF34D399),
        onTertiary = Color(0xFF022C22),
        tertiaryContainer = Color(0xFF17352D),
        onTertiaryContainer = Color(0xFFA7F3D0),
        background = Color(0xFF0E1014),
        onBackground = Color(0xFFF8FAFC),
        surface = Color(0xFF0E1014),
        onSurface = Color(0xFFF8FAFC),
        surfaceVariant = Color(0xFF1C2027),
        onSurfaceVariant = Color(0xFF94A3B8),
        surfaceContainerLowest = Color(0xFF090A0D),
        surfaceContainerLow = Color(0xFF14171D),
        surfaceContainer = Color(0xFF191D24),
        surfaceContainerHigh = Color(0xFF21262F),
        surfaceContainerHighest = Color(0xFF2A303B),
        outline = Color(0xFF3B4352),
        error = Color(0xFFF87171)
    )
}

private fun buildLightPresetScheme(preset: AppThemePreset) = when (preset) {
    AppThemePreset.EMERALD -> lightColorScheme(
        primary = Color(0xFF059669),
        onPrimary = Color.White,
        primaryContainer = Color(0xFFD1FAE5),
        onPrimaryContainer = Color(0xFF064E3B),
        secondary = Color(0xFF0D9488),
        onSecondary = Color.White,
        secondaryContainer = Color(0xFFE2F3EE),
        onSecondaryContainer = Color(0xFF134E4A),
        tertiary = Color(0xFF0284C7),
        onTertiary = Color.White,
        tertiaryContainer = Color(0xFFE0F2FE),
        onTertiaryContainer = Color(0xFF0C4A6E),
        background = Color(0xFFF6F8FA),
        onBackground = Color(0xFF0F172A),
        surface = Color(0xFFF6F8FA),
        onSurface = Color(0xFF0F172A),
        surfaceVariant = Color(0xFFE8EEF3),
        onSurfaceVariant = Color(0xFF475569),
        surfaceContainerLowest = Color.White,
        surfaceContainerLow = Color(0xFFFFFFFF),
        surfaceContainer = Color(0xFFFFFFFF),
        surfaceContainerHigh = Color(0xFFF1F5F9),
        surfaceContainerHighest = Color(0xFFE2E8F0),
        error = Color(0xFFDC2626)
    )

    AppThemePreset.OCEAN -> lightColorScheme(
        primary = Color(0xFF0284C7),
        onPrimary = Color.White,
        primaryContainer = Color(0xFFE0F2FE),
        onPrimaryContainer = Color(0xFF0C4A6E),
        secondary = Color(0xFF2563EB),
        onSecondary = Color.White,
        secondaryContainer = Color(0xFFDBEAFE),
        onSecondaryContainer = Color(0xFF1E3A8A),
        tertiary = Color(0xFF059669),
        onTertiary = Color.White,
        tertiaryContainer = Color(0xFFD1FAE5),
        onTertiaryContainer = Color(0xFF064E3B),
        background = Color(0xFFF5F8FC),
        onBackground = Color(0xFF0F172A),
        surface = Color(0xFFF5F8FC),
        onSurface = Color(0xFF0F172A),
        surfaceVariant = Color(0xFFE6EEF7),
        onSurfaceVariant = Color(0xFF475569),
        surfaceContainerLowest = Color.White,
        surfaceContainerLow = Color.White,
        surfaceContainer = Color.White,
        surfaceContainerHigh = Color(0xFFF0F5FB),
        surfaceContainerHighest = Color(0xFFE1EAF5),
        error = Color(0xFFDC2626)
    )

    AppThemePreset.INDIGO -> lightColorScheme(
        primary = Color(0xFF4F46E5),
        onPrimary = Color.White,
        primaryContainer = Color(0xFFE0E7FF),
        onPrimaryContainer = Color(0xFF312E81),
        secondary = Color(0xFF7C3AED),
        onSecondary = Color.White,
        secondaryContainer = Color(0xFFEDE9FE),
        onSecondaryContainer = Color(0xFF4C1D95),
        tertiary = Color(0xFF059669),
        onTertiary = Color.White,
        tertiaryContainer = Color(0xFFD1FAE5),
        onTertiaryContainer = Color(0xFF064E3B),
        background = Color(0xFFF7F7FC),
        onBackground = Color(0xFF111827),
        surface = Color(0xFFF7F7FC),
        onSurface = Color(0xFF111827),
        surfaceVariant = Color(0xFFEAEAF5),
        onSurfaceVariant = Color(0xFF4B5563),
        surfaceContainerLowest = Color.White,
        surfaceContainerLow = Color.White,
        surfaceContainer = Color.White,
        surfaceContainerHigh = Color(0xFFF1F1F9),
        surfaceContainerHighest = Color(0xFFE4E4F2),
        error = Color(0xFFDC2626)
    )

    AppThemePreset.AMBER -> lightColorScheme(
        primary = Color(0xFFD97706),
        onPrimary = Color.White,
        primaryContainer = Color(0xFFFEF3C7),
        onPrimaryContainer = Color(0xFF78350F),
        secondary = Color(0xFFEA580C),
        onSecondary = Color.White,
        secondaryContainer = Color(0xFFFFEDD5),
        onSecondaryContainer = Color(0xFF7C2D12),
        tertiary = Color(0xFF059669),
        onTertiary = Color.White,
        tertiaryContainer = Color(0xFFD1FAE5),
        onTertiaryContainer = Color(0xFF064E3B),
        background = Color(0xFFFAF8F5),
        onBackground = Color(0xFF1C1917),
        surface = Color(0xFFFAF8F5),
        onSurface = Color(0xFF1C1917),
        surfaceVariant = Color(0xFFF1ECE4),
        onSurfaceVariant = Color(0xFF57534E),
        surfaceContainerLowest = Color.White,
        surfaceContainerLow = Color.White,
        surfaceContainer = Color.White,
        surfaceContainerHigh = Color(0xFFF5F1EB),
        surfaceContainerHighest = Color(0xFFEAE3D9),
        error = Color(0xFFDC2626)
    )

    AppThemePreset.MONOCHROME, AppThemePreset.DYNAMIC -> lightColorScheme(
        primary = Color(0xFF1E293B),
        onPrimary = Color.White,
        primaryContainer = Color(0xFFE2E8F0),
        onPrimaryContainer = Color(0xFF0F172A),
        secondary = Color(0xFF475569),
        onSecondary = Color.White,
        secondaryContainer = Color(0xFFE8EDF3),
        onSecondaryContainer = Color(0xFF1E293B),
        tertiary = Color(0xFF059669),
        onTertiary = Color.White,
        tertiaryContainer = Color(0xFFD1FAE5),
        onTertiaryContainer = Color(0xFF064E3B),
        background = Color(0xFFF6F7F9),
        onBackground = Color(0xFF0F172A),
        surface = Color(0xFFF6F7F9),
        onSurface = Color(0xFF0F172A),
        surfaceVariant = Color(0xFFE7EBF0),
        onSurfaceVariant = Color(0xFF475569),
        surfaceContainerLowest = Color.White,
        surfaceContainerLow = Color.White,
        surfaceContainer = Color.White,
        surfaceContainerHigh = Color(0xFFF0F2F5),
        surfaceContainerHighest = Color(0xFFE2E6EC),
        error = Color(0xFFDC2626)
    )
}

@Composable
fun AppPillTextField(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    modifier: Modifier = Modifier,
    leadingIcon: (@Composable () -> Unit)? = null,
    trailingIcon: (@Composable () -> Unit)? = null,
    singleLine: Boolean = true,
    maxLines: Int = if (singleLine) 1 else 4,
    textStyle: TextStyle = MaterialTheme.typography.bodyLarge,
    placeholderStyle: TextStyle = MaterialTheme.typography.bodyLarge,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    keyboardActions: KeyboardActions = KeyboardActions.Default,
    visualTransformation: VisualTransformation = VisualTransformation.None
) {
    var isFocused by remember { mutableStateOf(false) }

    BasicTextField(
        value = value,
        onValueChange = onValueChange,
        singleLine = singleLine,
        maxLines = maxLines,
        textStyle = textStyle.copy(color = MaterialTheme.colorScheme.onSurface),
        cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
        keyboardOptions = keyboardOptions,
        keyboardActions = keyboardActions,
        visualTransformation = visualTransformation,
        modifier = modifier
            .fillMaxWidth()
            .onFocusChanged { isFocused = it.isFocused },
        decorationBox = { innerTextField ->
            PillFieldContainer(
                isEmpty = value.isEmpty(),
                isFocused = isFocused,
                placeholder = placeholder,
                placeholderStyle = placeholderStyle,
                leadingIcon = leadingIcon,
                trailingIcon = trailingIcon,
                singleLine = singleLine,
                innerTextField = innerTextField
            )
        }
    )
}

@Composable
fun AppPillTextField(
    value: TextFieldValue,
    onValueChange: (TextFieldValue) -> Unit,
    placeholder: String,
    modifier: Modifier = Modifier,
    leadingIcon: (@Composable () -> Unit)? = null,
    trailingIcon: (@Composable () -> Unit)? = null,
    singleLine: Boolean = true,
    maxLines: Int = if (singleLine) 1 else 4,
    textStyle: TextStyle = MaterialTheme.typography.bodyLarge,
    placeholderStyle: TextStyle = MaterialTheme.typography.bodyLarge,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    keyboardActions: KeyboardActions = KeyboardActions.Default,
    visualTransformation: VisualTransformation = VisualTransformation.None
) {
    var isFocused by remember { mutableStateOf(false) }

    BasicTextField(
        value = value,
        onValueChange = onValueChange,
        singleLine = singleLine,
        maxLines = maxLines,
        textStyle = textStyle.copy(color = MaterialTheme.colorScheme.onSurface),
        cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
        keyboardOptions = keyboardOptions,
        keyboardActions = keyboardActions,
        visualTransformation = visualTransformation,
        modifier = modifier
            .fillMaxWidth()
            .onFocusChanged { isFocused = it.isFocused },
        decorationBox = { innerTextField ->
            PillFieldContainer(
                isEmpty = value.text.isEmpty(),
                isFocused = isFocused,
                placeholder = placeholder,
                placeholderStyle = placeholderStyle,
                leadingIcon = leadingIcon,
                trailingIcon = trailingIcon,
                singleLine = singleLine,
                innerTextField = innerTextField
            )
        }
    )
}

@Composable
private fun PillFieldContainer(
    isEmpty: Boolean,
    isFocused: Boolean,
    placeholder: String,
    placeholderStyle: TextStyle,
    leadingIcon: (@Composable () -> Unit)?,
    trailingIcon: (@Composable () -> Unit)?,
    singleLine: Boolean,
    innerTextField: @Composable () -> Unit
) {
    val moneyColors = LocalMoneyColors.current
    val shape = RoundedCornerShape(if (singleLine) 26.dp else 20.dp)
    val sheenColor = moneyColors.glassSheen
    val borderStroke = when {
        isFocused -> BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary)
        moneyColors.isLiquidGlass -> BorderStroke(1.1.dp, liquidGlassBorderBrush())
        else -> BorderStroke(1.dp, moneyColors.pillBorder)
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = if (singleLine) 48.dp else 54.dp)
            .clip(shape)
            .background(moneyColors.pillContainer)
            .then(
                if (moneyColors.isLiquidGlass) {
                    Modifier.drawBehind {
                        drawRect(
                            brush = Brush.verticalGradient(
                                colors = listOf(sheenColor.copy(alpha = sheenColor.alpha * 0.65f), Color.Transparent),
                                startY = 0f,
                                endY = size.height * 0.55f
                            )
                        )
                    }
                } else {
                    Modifier
                }
            )
            .border(borderStroke, shape)
            .padding(
                start = if (leadingIcon != null) 12.dp else 16.dp,
                end = if (trailingIcon != null) 6.dp else 16.dp,
                top = if (singleLine) 4.dp else 12.dp,
                bottom = if (singleLine) 4.dp else 12.dp
            ),
        verticalAlignment = if (singleLine) Alignment.CenterVertically else Alignment.Top
    ) {
        if (leadingIcon != null) {
            Box(
                modifier = Modifier.padding(top = if (singleLine) 0.dp else 2.dp),
                contentAlignment = Alignment.Center
            ) {
                leadingIcon()
            }
            Spacer(Modifier.width(8.dp))
        }

        Box(
            modifier = Modifier
                .weight(1f)
                .padding(vertical = if (singleLine) 6.dp else 0.dp),
            contentAlignment = if (singleLine) Alignment.CenterStart else Alignment.TopStart
        ) {
            if (isEmpty) {
                Text(
                    text = placeholder,
                    style = placeholderStyle,
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.72f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            innerTextField()
        }

        if (trailingIcon != null) {
            Spacer(Modifier.width(4.dp))
            Box(contentAlignment = Alignment.Center) {
                trailingIcon()
            }
        }
    }
}
