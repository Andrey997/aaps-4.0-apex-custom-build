package app.aaps.ui.compose.skin.large

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density

/**
 * The colours of the large skin. They are its own, not the theme's: plain red, yellow and green for the
 * BG zones, calm cards and a colour per kind of value. There is a dark set and a light one; the app's
 * dark mode picks between them.
 */
@Immutable
internal data class LargeSkinPalette(
    val background: Color,
    val card: Color,
    val tile: Color,
    val tileBorder: Color,
    val field: Color,
    val navigation: Color,
    val divider: Color,
    val text: Color,
    val textSecondary: Color,
    val textMuted: Color,
    val low: Color,
    val inRange: Color,
    val high: Color,
    /** Yellow text must be darker on a light card to be read. */
    val highText: Color,
    val iobLabel: Color,
    val basalLabel: Color,
    val notificationButton: Color,
    val notificationText: Color,
    val insulin: Color,
    /** The bolus triangle on the graph, a stronger blue than the dose text over it. */
    val insulinStrong: Color,
    /** The carbs triangle on the graph. */
    val carbsStrong: Color,
    /** The insulin activity and the BGI lines on the graphs below the BG graph. */
    val activity: Color,
    val bgi: Color,
    val accent: Color,
    val onAccent: Color
)

private val DarkPalette = LargeSkinPalette(
    // The colours of the Apex driver screen: an almost black ground, dark blue-grey cards, one turquoise accent
    background = Color(0xFF090D0E),
    card = Color(0xFF132026),
    tile = Color(0xFF0D1518),
    tileBorder = Color(0xFF294046),
    field = Color(0xFF1A2B32),
    navigation = Color(0xFF0D1518),
    divider = Color(0xFF203238),
    text = Color(0xFFF7F8F3),
    textSecondary = Color(0xFFA4A8A7),
    textMuted = Color(0xFF7E8481),
    low = Color(0xFFEF6060),
    inRange = Color(0xFF5CD68A),
    high = Color(0xFFE3D45A),
    highText = Color(0xFFE3D45A),
    iobLabel = Color(0xFF75E9FF),
    basalLabel = Color(0xFF75E9FF),
    notificationButton = Color(0xFF3A1F1F),
    notificationText = Color(0xFFFCA5A5),
    insulin = Color(0xFF90CAF9),
    insulinStrong = Color(0xFF64B5F6),
    carbsStrong = Color(0xFFFFB74D),
    activity = Color(0xFFF48FB1),
    bgi = Color(0xFFB39DDB),
    accent = Color(0xFF75E9FF),
    onAccent = Color(0xFF090D0E)
)

private val LightPalette = LargeSkinPalette(
    background = Color(0xFFF2F5F8),
    card = Color(0xFFFFFFFF),
    tile = Color(0xFFF2F5F8),
    tileBorder = Color(0xFFD5DDE6),
    field = Color(0xFFE6ECF2),
    navigation = Color(0xFFFFFFFF),
    divider = Color(0xFFDDE3EA),
    text = Color(0xFF0F172A),
    textSecondary = Color(0xFF334155),
    textMuted = Color(0xFF64748B),
    low = Color(0xFFDC2626),
    inRange = Color(0xFF16A34A),
    high = Color(0xFFEAB308),
    highText = Color(0xFFA16207),
    iobLabel = Color(0xFF0369A1),
    basalLabel = Color(0xFF0E7490),
    notificationButton = Color(0xFFFEE2E2),
    notificationText = Color(0xFFB91C1C),
    insulin = Color(0xFF2563EB),
    insulinStrong = Color(0xFF2563EB),
    carbsStrong = Color(0xFFF59E0B),
    activity = Color(0xFFDB2777),
    bgi = Color(0xFF7C3AED),
    accent = Color(0xFF2563EB),
    onAccent = Color(0xFFFFFFFF)
)

internal val LocalLargeSkinPalette = staticCompositionLocalOf { DarkPalette }

/**
 * Gives the large skin its colours, and gives the app's own blocks inside it (search bar, chips, status
 * card, graphs, tabs) the same background, cards and text colours, so they do not stand out.
 */
@Composable
internal fun LargeSkinTheme(content: @Composable () -> Unit) {
    val scheme = MaterialTheme.colorScheme
    val palette = if (scheme.background.luminance() < 0.5f) DarkPalette else LightPalette
    val skinScheme = scheme.copy(
        background = palette.background,
        surface = palette.background,
        surfaceVariant = palette.field,
        surfaceContainerLowest = palette.background,
        surfaceContainerLow = palette.card,
        surfaceContainer = palette.card,
        surfaceContainerHigh = palette.field,
        surfaceContainerHighest = palette.field,
        // Buttons and chosen chips in the skin's accent, not in the theme's purple
        primary = palette.accent,
        onPrimary = palette.onAccent,
        secondaryContainer = palette.tileBorder,
        onSecondaryContainer = palette.text,
        onBackground = palette.text,
        onSurface = palette.text,
        onSurfaceVariant = palette.textMuted,
        outlineVariant = palette.divider
    )
    // The sizes are the ones of the design, chosen for one screen without scrolling. The system font
    // scale on top of them pushed the graph off the screen and broke the button labels in two lines.
    val density = LocalDensity.current
    CompositionLocalProvider(
        LocalLargeSkinPalette provides palette,
        LocalDensity provides Density(density.density, fontScale = density.fontScale.coerceAtMost(MAX_FONT_SCALE))
    ) {
        MaterialTheme(colorScheme = skinScheme, typography = MaterialTheme.typography, shapes = MaterialTheme.shapes, content = content)
    }
}

private const val MAX_FONT_SCALE = 1f
