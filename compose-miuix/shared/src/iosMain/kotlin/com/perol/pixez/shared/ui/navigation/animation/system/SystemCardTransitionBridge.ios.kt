package com.perol.pixez.shared.ui.navigation.animation.system

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import com.perol.pixez.shared.ui.navigation.animation.TransitionTargetKind
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

private val iosLastOpenedMethod = MutableStateFlow<SystemCardTransitionMethod?>(null)

@Composable
internal actual fun rememberSystemCardTransitionCapable(
    preference: SystemCardTransitionPreference,
): Boolean = false

@Composable
internal actual fun rememberProbedSystemCardMethod(
    preference: SystemCardTransitionPreference,
): SystemCardTransitionMethod = SystemCardTransitionMethod.NONE

internal actual fun systemCardLastOpenedMethodFlow(): StateFlow<SystemCardTransitionMethod?> =
    iosLastOpenedMethod.asStateFlow()

internal actual fun updateSystemTransitionDisplayedIllust(
    sessionToken: String?,
    displayedIllustId: Long,
    originIllustId: Long,
) = Unit

@Composable
internal actual fun rememberSystemCardAnchorModifier(
    kind: TransitionTargetKind,
    id: Long?,
    cornerRadius: Dp,
): Modifier = Modifier
