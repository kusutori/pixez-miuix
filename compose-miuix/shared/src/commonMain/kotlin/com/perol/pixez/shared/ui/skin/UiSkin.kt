package com.perol.pixez.shared.ui.skin

import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.graphics.Color

/**
 * 界面皮肤：同一套业务逻辑下的两套系统视觉。
 *
 * - [HYPEROS]：MIUIX 原生组件（默认，Android/iOS 通用）。
 * - [COLOROS]：COUI 原语（仅 Android 皮肤切换）。
 */
enum class UiSkin(val storageIndex: Int) {
    HYPEROS(0),
    COLOROS(1),
    ;

    val coverParallax: Boolean get() = this == HYPEROS

    companion object {
        fun fromIndex(index: Int): UiSkin = entries.firstOrNull { it.storageIndex == index } ?: HYPEROS
    }
}

/** 当前生效皮肤，由根组合在 [com.perol.pixez.shared.ui.navigation.RootContent] 下发。 */
val LocalUiSkin = compositionLocalOf { UiSkin.HYPEROS }

/** 当前平台是否支持 COUI 皮肤（Android 为 true，iOS 为 false）。 */
expect val isCouiSkinSupported: Boolean

/**
 * COUI 皮肤宿主：Android 开启时桥接 COUI 主题与页面实现；iOS 直接透传。
 */
@Composable
expect fun CouiSkinHost(
    enabled: Boolean,
    dark: Boolean,
    isAmoled: Boolean = false,
    useDynamicColor: Boolean = true,
    seedColor: Int = 0xFF0096FA.toInt(),
    useFloatingBottomBar: Boolean = true,
    content: @Composable () -> Unit,
)

/**
 * 卡片展开转场收缩落点的卡片底色。
 */
@Composable
expect fun rememberCardExpandCollapsedCardColor(uiSkin: UiSkin): Color
