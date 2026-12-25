package com.perol.pixez.shared.ui.skin

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import com.itos.coui.backdrop.rememberCouiBackdrop
import com.itos.coui.menu.ProvideCouiMenuBackdrop
import com.itos.coui.theme.CouiColorScheme
import com.itos.coui.theme.CouiTheme as CouiKitTheme
import com.itos.coui.theme.CouiTypography
import com.perol.pixez.shared.ui.coui.component.shouldCreateCouiFloatingBackdrop
import com.perol.pixez.shared.ui.coui.core.CouiPageBackdropHolder
import com.perol.pixez.shared.ui.coui.core.LocalCouiFloatingBackdrop
import com.perol.pixez.shared.ui.coui.core.LocalCouiPageBackdropHolder
import top.yukonga.miuix.kmp.theme.Colors
import top.yukonga.miuix.kmp.theme.MiuixTheme

actual val isCouiSkinSupported: Boolean = true

@Composable
actual fun CouiSkinHost(
    enabled: Boolean,
    dark: Boolean,
    isAmoled: Boolean,
    useDynamicColor: Boolean,
    seedColor: Int,
    useFloatingBottomBar: Boolean,
    content: @Composable () -> Unit,
) {
    if (!enabled) {
        content()
        return
    }
    val colors = MiuixTheme.colorScheme
    val textStyles = MiuixTheme.textStyles
    val colorScheme = remember(colors, dark, isAmoled, useDynamicColor, seedColor) {
        couiColorSchemeOf(
            colors = colors,
            isDark = dark,
            isAmoled = isAmoled,
            useDynamicColor = useDynamicColor,
            seedColor = seedColor,
        )
    }
    val typography = remember(textStyles) {
        CouiTypography(
            body = textStyles.body1,
            label = textStyles.footnote1,
            menuItem = textStyles.body2,
            chipLabelFontFamily = textStyles.body2.fontFamily,
            dialogTitleFontFamily = textStyles.title4.fontFamily,
            dialogMessageFontFamily = textStyles.body2.fontFamily,
            dialogButtonFontFamily = textStyles.body1.fontFamily,
            dialogInputFontFamily = textStyles.body1.fontFamily,
            dialogCounterFontFamily = textStyles.footnote1.fontFamily,
        )
    }
    val floatingBackdrop = if (shouldCreateCouiFloatingBackdrop(useFloatingBottomBar)) {
        rememberCouiBackdrop(diagnosticName = "coui-floating-bar")
    } else {
        null
    }
    val pageBackdropHolder = remember { CouiPageBackdropHolder() }
    val materialTint = if (useDynamicColor && !(dark && isAmoled)) colorScheme.surface else Color.Transparent
    CouiKitTheme(
        darkTheme = dark,
        colorScheme = colorScheme,
        typography = typography,
        materialTint = materialTint,
        content = {
            ProvideCouiMenuBackdrop(isolateContent = false) { windowSource ->
                Box(modifier = Modifier.fillMaxSize().then(windowSource)) {
                    CompositionLocalProvider(
                        LocalSkinPages provides CouiSkinPages,
                        LocalCouiFloatingBackdrop provides floatingBackdrop,
                        LocalCouiPageBackdropHolder provides pageBackdropHolder,
                        content = content,
                    )
                }
            }
        },
    )
}

@Composable
actual fun rememberCardExpandCollapsedCardColor(uiSkin: UiSkin): Color =
    if (uiSkin == UiSkin.COLOROS) {
        CouiKitTheme.colorScheme.card
    } else {
        MiuixTheme.colorScheme.surfaceContainer
    }

internal fun couiColorSchemeOf(
    colors: Colors,
    isDark: Boolean,
    isAmoled: Boolean = false,
    useDynamicColor: Boolean = true,
    seedColor: Int = 0xFF0096FA.toInt(),
): CouiColorScheme {
    val seed = if (useDynamicColor) null else Color(seedColor)
    val accentColor = seed ?: colors.primary
    val onAccentColor = seed?.let {
        if (it.luminance() > 0.5f) Color.Black else Color.White
    } ?: colors.onPrimary
    val accentOnSurfaceColor = seed?.let {
        if (isDark) lerp(it, Color.White, 0.25f) else it
    } ?: if (isDark) colors.onPrimaryVariant else colors.primary
    val amoledPureBlack = isDark && isAmoled && !useDynamicColor
    val backgroundColor = if (amoledPureBlack) Color.Black else colors.surface
    val cardColor = if (amoledPureBlack) Color(0xFF141414) else colors.surfaceContainer
    val menuSurfaceColor = if (amoledPureBlack) Color(0xFF1C1C1E) else colors.surfaceContainer
    val containerColor = when {
        amoledPureBlack -> Color(0xFF1F1F1F)
        isDark -> colors.surfaceContainerHighest
        else -> lerp(colors.surface, colors.surfaceContainerHigh, 0.55f)
    }
    return CouiColorScheme(
        accent = accentColor,
        onAccent = onAccentColor,
        surface = backgroundColor,
        container = containerColor,
        onSurface = colors.onSurface,
        onSurfaceVariant = colors.onSurfaceVariantSummary,
        outlineVariant = if (isDark) colors.dividerLine else colors.dividerLine.copy(alpha = 0.7f),
        accentOnSurface = accentOnSurfaceColor,
        menuSurface = menuSurfaceColor,
        checkboxAccent = accentColor,
        menuCheckboxAccent = accentOnSurfaceColor,
        background = backgroundColor,
        card = cardColor,
        controlAccentOverride = resolveCouiControlAccent(accentColor),
    )
}

private const val COUI_CONTROL_ACCENT_MAX_LUMINANCE = 0.36f
private const val COUI_CONTROL_ACCENT_TARGET_LUMINANCE = 0.28f

internal fun resolveCouiControlAccent(accent: Color): Color {
    if (accent.luminance() <= COUI_CONTROL_ACCENT_MAX_LUMINANCE) return Color.Unspecified
    var low = 0f
    var high = 1f
    repeat(8) {
        val mid = (low + high) * 0.5f
        if (lerp(accent, Color.Black, mid).luminance() > COUI_CONTROL_ACCENT_TARGET_LUMINANCE) {
            low = mid
        } else {
            high = mid
        }
    }
    return lerp(accent, Color.Black, high)
}
