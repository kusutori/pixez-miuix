package com.perol.pixez.shared.ui.effect

import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor

actual class RuntimeShaderCompat actual constructor(sksl: String) {
    actual fun setFloatUniform(name: String, value: Float) = Unit

    actual fun setFloatUniform(name: String, values: FloatArray) = Unit

    actual val brush: Brush = SolidColor(Color.Transparent)
}
