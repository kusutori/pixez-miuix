package com.perol.pixez.shared.ui.skin

import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import top.yukonga.miuix.kmp.theme.MiuixTheme

actual val isCouiSkinSupported: Boolean = false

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
    content()
}

@Composable
actual fun rememberCardExpandCollapsedCardColor(uiSkin: UiSkin): Color =
    MiuixTheme.colorScheme.surfaceContainer
