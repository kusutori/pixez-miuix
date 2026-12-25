package com.perol.pixez.shared.ui.navigation.animation

import androidx.compose.ui.Modifier

internal actual fun defaultNavigationBlurSdkInt(): Int = 0

internal actual fun Modifier.navigationDepthBlur(
    frameProvider: () -> NavigationBlurBlendFrame,
): Modifier = this
