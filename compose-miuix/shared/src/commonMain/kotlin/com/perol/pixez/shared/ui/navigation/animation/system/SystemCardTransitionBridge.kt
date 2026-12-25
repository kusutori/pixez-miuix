package com.perol.pixez.shared.ui.navigation.animation.system

import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import com.perol.pixez.shared.ui.navigation.animation.TransitionTargetKind
import kotlinx.coroutines.flow.StateFlow

/** 当前宿主是否具备系统级原生窗口卡片转场能力（未开启/分屏/不支持设备或非 Android 为 false）。 */
internal val LocalSystemCardTransitionCapable = compositionLocalOf { false }

/** 当前页面背景色（用于给圆角卡片透明边缘垫底，防止系统放大位图时边缘变黑）。 */
internal val LocalSystemCardBackgroundColor = compositionLocalOf { Color.Black }

/** 独立详情窗口持有的系统转场会话 token；主窗口内嵌详情时为 null。 */
internal val LocalSystemTransitionSessionToken = compositionLocalOf<String?> { null }

@Composable
internal expect fun rememberSystemCardTransitionCapable(
    preference: SystemCardTransitionPreference,
): Boolean

@Composable
internal expect fun rememberProbedSystemCardMethod(
    preference: SystemCardTransitionPreference,
): SystemCardTransitionMethod

internal expect fun systemCardLastOpenedMethodFlow(): StateFlow<SystemCardTransitionMethod?>

internal expect fun updateSystemTransitionDisplayedIllust(
    sessionToken: String?,
    displayedIllustId: Long,
    originIllustId: Long,
)

@Composable
internal expect fun rememberSystemCardAnchorModifier(
    kind: TransitionTargetKind,
    id: Long?,
    cornerRadius: Dp,
): Modifier
