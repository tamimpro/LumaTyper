package com.example.ui.theme

import androidx.annotation.DrawableRes
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import com.example.R
import com.example.core.model.KeyboardSettings
import com.example.core.model.KeyboardThemeType

data class KeyboardThemePalette(
    val type: KeyboardThemeType,
    val backgroundGradient: Brush,
    @DrawableRes val backgroundDrawableRes: Int? = null,
    val customBackgroundUri: String? = null,
    val backdropScrim: Color,
    val toolbarSurface: Color,
    val keySurface: Color,
    val keyPressedSurface: Color,
    val specialKeySurface: Color,
    val actionKeySurface: Color,
    val actionKeyContent: Color,
    val keyText: Color,
    val keySubText: Color,
    val keyBorder: Color,
    val keyHighlight: Color,
    val accent: Color,
    val accentSoft: Color,
    val chipSurface: Color,
    val chipText: Color,
    val isDark: Boolean
)

object KeyboardThemeManager {

    fun resolve(settings: KeyboardSettings): KeyboardThemePalette {
        return when (settings.themeType) {
            KeyboardThemeType.CLASSIC_ART -> KeyboardThemePalette(
                type = KeyboardThemeType.CLASSIC_ART,
                backgroundGradient = Brush.verticalGradient(
                    listOf(Color(0xFF202B3A), Color(0xFF1A222E))
                ),
                backgroundDrawableRes = R.drawable.img_classic_art_bg_1796925654758,
                backdropScrim = Color(0x99161E2A),
                toolbarSurface = Color(0xCC1B2432),
                keySurface = Color(0xD9F6EFE2),
                keyPressedSurface = Color(0xFFEADBC0),
                specialKeySurface = Color(0xCC29374B),
                actionKeySurface = Color(0xFFD4A73B),
                actionKeyContent = Color(0xFF1A1407),
                keyText = Color(0xFF1D232E),
                keySubText = Color(0xFF635B4C),
                keyBorder = Color(0x44FFFFFF),
                keyHighlight = Color(0x66FFFDF7),
                accent = Color(0xFFE5BE5E),
                accentSoft = Color(0x33E5BE5E),
                chipSurface = Color(0xCC243143),
                chipText = Color(0xFFF6EFE2),
                isDark = true
            )

            KeyboardThemeType.MIDNIGHT -> KeyboardThemePalette(
                type = KeyboardThemeType.MIDNIGHT,
                backgroundGradient = Brush.verticalGradient(
                    listOf(Color(0xFF0C121C), Color(0xFF152033), Color(0xFF0E1522))
                ),
                backdropScrim = Color(0x33000000),
                toolbarSurface = Color(0xFF111A29),
                keySurface = Color(0xFF212E42),
                keyPressedSurface = Color(0xFF314461),
                specialKeySurface = Color(0xFF182233),
                actionKeySurface = Color(0xFFDFB553),
                actionKeyContent = Color(0xFF171206),
                keyText = Color(0xFFF3EFE6),
                keySubText = Color(0xFF9AA8BC),
                keyBorder = Color(0x337D97BC),
                keyHighlight = Color(0x26FFFFFF),
                accent = Color(0xFFDFB553),
                accentSoft = Color(0x29DFB553),
                chipSurface = Color(0xFF1C2739),
                chipText = Color(0xFFF0EAE0),
                isDark = true
            )

            KeyboardThemeType.PARCHMENT -> KeyboardThemePalette(
                type = KeyboardThemeType.PARCHMENT,
                backgroundGradient = Brush.verticalGradient(
                    listOf(Color(0xFFF3EBD8), Color(0xFFE8DCC2))
                ),
                backgroundDrawableRes = R.drawable.img_parchment_bg_1796925659392,
                backdropScrim = Color(0x55F3EBD8),
                toolbarSurface = Color(0xDDECE1CA),
                keySurface = Color(0xE8FCF8EE),
                keyPressedSurface = Color(0xFFE9DBC0),
                specialKeySurface = Color(0xD9DED0B6),
                actionKeySurface = Color(0xFF8C3D2E),
                actionKeyContent = Color(0xFFFFF8F0),
                keyText = Color(0xFF2B2118),
                keySubText = Color(0xFF73624E),
                keyBorder = Color(0x55A7916E),
                keyHighlight = Color(0xAAFFFFFF),
                accent = Color(0xFF8C3D2E),
                accentSoft = Color(0x228C3D2E),
                chipSurface = Color(0xE6F7F0E0),
                chipText = Color(0xFF2B2118),
                isDark = false
            )

            KeyboardThemeType.MINIMAL -> KeyboardThemePalette(
                type = KeyboardThemeType.MINIMAL,
                backgroundGradient = Brush.verticalGradient(
                    listOf(Color(0xFFF1F2F4), Color(0xFFE9ECEF))
                ),
                backdropScrim = Color.Transparent,
                toolbarSurface = Color(0xFFF6F7F9),
                keySurface = Color(0xFFFFFFFF),
                keyPressedSurface = Color(0xFFE2E7EE),
                specialKeySurface = Color(0xFFDDE2E8),
                actionKeySurface = Color(0xFF1F354D),
                actionKeyContent = Color(0xFFFFFFFF),
                keyText = Color(0xFF181C23),
                keySubText = Color(0xFF667080),
                keyBorder = Color(0x26000000),
                keyHighlight = Color(0xCCFFFFFF),
                accent = Color(0xFF1F354D),
                accentSoft = Color(0x1F1F354D),
                chipSurface = Color(0xFFFFFFFF),
                chipText = Color(0xFF181C23),
                isDark = false
            )

            KeyboardThemeType.CUSTOM -> {
                val bg = Color(settings.customBgColor)
                val key = Color(settings.customKeyColor)
                val accent = Color(settings.customAccentColor)
                val text = Color(settings.customTextColor)
                val isDark = luminance(bg) < 0.45f
                val specialKey = if (isDark) {
                    key.copy(alpha = 0.78f)
                } else {
                    Color(
                        red = (key.red * 0.88f).coerceIn(0f, 1f),
                        green = (key.green * 0.88f).coerceIn(0f, 1f),
                        blue = (key.blue * 0.88f).coerceIn(0f, 1f),
                        alpha = 0.92f
                    )
                }
                val actionText = if (luminance(accent) > 0.55f) Color(0xFF161616) else Color(0xFFFFFFFF)
                KeyboardThemePalette(
                    type = KeyboardThemeType.CUSTOM,
                    backgroundGradient = Brush.verticalGradient(listOf(bg, bg.copy(alpha = 0.94f))),
                    customBackgroundUri = settings.customBackgroundUri,
                    backdropScrim = bg.copy(alpha = settings.customOverlayOpacity.coerceIn(0.15f, 0.85f)),
                    toolbarSurface = bg.copy(alpha = 0.90f),
                    keySurface = key.copy(alpha = 0.90f),
                    keyPressedSurface = accent.copy(alpha = 0.45f),
                    specialKeySurface = specialKey,
                    actionKeySurface = accent,
                    actionKeyContent = actionText,
                    keyText = text,
                    keySubText = text.copy(alpha = 0.65f),
                    keyBorder = text.copy(alpha = 0.16f),
                    keyHighlight = Color.White.copy(alpha = if (isDark) 0.14f else 0.55f),
                    accent = accent,
                    accentSoft = accent.copy(alpha = 0.22f),
                    chipSurface = key.copy(alpha = 0.85f),
                    chipText = text,
                    isDark = isDark
                )
            }
        }
    }

    private fun luminance(color: Color): Float =
        0.299f * color.red + 0.587f * color.green + 0.114f * color.blue
}
