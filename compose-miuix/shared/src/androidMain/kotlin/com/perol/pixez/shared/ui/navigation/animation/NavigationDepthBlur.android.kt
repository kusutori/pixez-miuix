package com.perol.pixez.shared.ui.navigation.animation

import android.graphics.RenderEffect as AndroidRenderEffect
import android.graphics.Shader
import android.os.Build
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RenderEffect
import androidx.compose.ui.graphics.asComposeRenderEffect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import kotlin.math.abs

internal actual fun defaultNavigationBlurSdkInt(): Int = Build.VERSION.SDK_INT

private class BlurRenderEffectCache {
    private var lastRadiusPx = -1f
    private var cached: RenderEffect? = null

    fun resolve(radiusPx: Float): RenderEffect? {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S || radiusPx <= 0.5f) {
            lastRadiusPx = -1f
            cached = null
            return null
        }
        if (abs(radiusPx - lastRadiusPx) >= 0.5f || cached == null) {
            lastRadiusPx = radiusPx
            cached = AndroidRenderEffect
                .createBlurEffect(radiusPx, radiusPx, Shader.TileMode.CLAMP)
                .asComposeRenderEffect()
        }
        return cached
    }
}

internal actual fun Modifier.navigationDepthBlur(
    frameProvider: () -> NavigationBlurBlendFrame,
): Modifier {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return this
    return drawWithCache {
        val source = obtainGraphicsLayer()
        val blurred = obtainGraphicsLayer()
        val effects = BlurRenderEffectCache()
        var effectRecorded = false
        onDrawWithContent {
            val frame = frameProvider()
            if (frame.alpha <= 0.001f || frame.radiusPx <= 0.5f) {
                if (effectRecorded) {
                    blurred.renderEffect = null
                    effectRecorded = false
                }
                drawContent()
            } else {
                source.record { this@onDrawWithContent.drawContent() }
                if (!effectRecorded) {
                    blurred.record { drawLayer(source) }
                    effectRecorded = true
                }
                blurred.renderEffect = effects.resolve(frame.radiusPx)
                blurred.alpha = frame.alpha
                if (frame.alpha < 0.999f) {
                    drawLayer(source)
                }
                drawLayer(blurred)
                if (frame.separationTintAlpha > 0.001f) {
                    val tintColor = if (frame.isLightBackground) Color.White else Color.Black
                    drawRect(tintColor.copy(alpha = frame.separationTintAlpha))
                }
            }
        }
    }.graphicsLayer()
}
