package com.perol.pixez.shared.ui.navigation.animation

import androidx.compose.ui.Modifier
import kotlin.math.roundToInt

private const val NAV_BLUR_MAX_RADIUS_PX_DARK = 28f
private const val NAV_BLUR_MAX_RADIUS_PX_LIGHT = 22f
private const val NAV_BLUR_QUANTUM_PX = 4f
private const val NAV_BLUR_LIGHT_SEPARATION_TINT_ALPHA = 0.05f
private const val ANDROID_S_API_LEVEL = 31

/** 导航底层景深模糊单帧状态（固定半径 + 线性权重，避免每帧重建模糊管线）。 */
internal data class NavigationBlurBlendFrame(
    val radiusPx: Float,
    val alpha: Float,
    val separationTintAlpha: Float = 0f,
    val isLightBackground: Boolean = false,
) {
    companion object {
        val None = NavigationBlurBlendFrame(radiusPx = 0f, alpha = 0f)
    }
}

internal expect fun defaultNavigationBlurSdkInt(): Int

/** 按主题明暗返回转场最大景深模糊半径（像素）。 */
internal fun resolveNavigationBlurMaxRadiusPx(isLightBackground: Boolean): Float =
    if (isLightBackground) NAV_BLUR_MAX_RADIUS_PX_LIGHT else NAV_BLUR_MAX_RADIUS_PX_DARK

/**
 * 将覆盖/返回进度映射为景深模糊参数：
 * 半径按主题固定并对齐 4px 步长，仅渐变混合权重 [alpha]，避免手势期间重建 RenderEffect。
 */
internal fun resolveNavigationBlurBlendFrame(
    progress: Float,
    isLightBackground: Boolean = false,
    enabled: Boolean = true,
    sdkInt: Int = defaultNavigationBlurSdkInt(),
): NavigationBlurBlendFrame {
    val clamped = progress.coerceIn(0f, 1f)
    val active = enabled && sdkInt >= ANDROID_S_API_LEVEL && clamped > 0.001f
    if (!active) return NavigationBlurBlendFrame.None
    val maxRadius = resolveNavigationBlurMaxRadiusPx(isLightBackground)
    val quantizedRadius = ((maxRadius / NAV_BLUR_QUANTUM_PX).roundToInt() * NAV_BLUR_QUANTUM_PX)
        .coerceAtLeast(NAV_BLUR_QUANTUM_PX)
    val separationTint = if (isLightBackground) {
        NAV_BLUR_LIGHT_SEPARATION_TINT_ALPHA * clamped
    } else {
        0f
    }
    return NavigationBlurBlendFrame(
        radiusPx = quantizedRadius,
        alpha = clamped,
        separationTintAlpha = separationTint,
        isLightBackground = isLightBackground,
    )
}

/** 为被覆盖的底层页面叠加轻量实时景深模糊与亮色分离底色。 */
internal expect fun Modifier.navigationDepthBlur(
    frameProvider: () -> NavigationBlurBlendFrame,
): Modifier
