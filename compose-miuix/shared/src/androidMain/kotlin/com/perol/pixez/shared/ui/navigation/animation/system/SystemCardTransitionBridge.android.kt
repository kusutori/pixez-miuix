package com.perol.pixez.shared.ui.navigation.animation.system

import android.os.SystemClock
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.Dp
import com.perol.pixez.shared.ui.navigation.animation.SystemCardLayerCaptureGuard
import com.perol.pixez.shared.ui.navigation.animation.TransitionTarget
import com.perol.pixez.shared.ui.navigation.animation.TransitionTargetKind
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.async
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

private const val LAYER_PRESS_SETTLE_GUARD_MS = 450L

@Composable
internal actual fun rememberSystemCardTransitionCapable(
    preference: SystemCardTransitionPreference,
): Boolean {
    val hostContext = LocalContext.current
    val hostConfiguration = LocalConfiguration.current
    val hostActivity = remember(hostContext) { hostContext.findComponentActivity() }
    return remember(hostActivity, hostConfiguration, preference) {
        SystemIllustCardTransition.isDeviceSupported(hostActivity, preference)
    }
}

@Composable
internal actual fun rememberProbedSystemCardMethod(
    preference: SystemCardTransitionPreference,
): SystemCardTransitionMethod {
    val hostContext = LocalContext.current
    val hostActivity = remember(hostContext) { hostContext.findComponentActivity() }
    return remember(hostActivity, preference) {
        SystemIllustCardTransition.probeMethod(hostActivity, preference)
    }
}

internal actual fun systemCardLastOpenedMethodFlow(): StateFlow<SystemCardTransitionMethod?> =
    SystemIllustCardTransition.lastOpenedMethod

internal actual fun updateSystemTransitionDisplayedIllust(
    sessionToken: String?,
    displayedIllustId: Long,
    originIllustId: Long,
) {
    SystemIllustCardTransition.updateDisplayedIllust(
        token = sessionToken,
        displayedIllustId = displayedIllustId,
        originIllustId = originIllustId,
    )
}

@Composable
internal actual fun rememberSystemCardAnchorModifier(
    kind: TransitionTargetKind,
    id: Long?,
    cornerRadius: Dp,
): Modifier {
    val systemCapable = LocalSystemCardTransitionCapable.current &&
        id != null &&
        id > 0L
    if (!systemCapable) return Modifier

    val view = LocalView.current
    val density = LocalDensity.current
    val backgroundColorArgb = LocalSystemCardBackgroundColor.current.toArgb()
    val cornerRadiusPx = with(density) { cornerRadius.toPx() }
    val layer = rememberGraphicsLayer()
    val source = remember(kind, id, view, layer) {
        SystemIllustCardSource(
            target = TransitionTarget(kind, id),
            view = view,
            cornerRadiusPx = cornerRadiusPx,
            backgroundColorArgb = backgroundColorArgb,
            layer = layer,
        )
    }
    val captureGuard = remember(source) { SystemCardLayerCaptureGuard() }
    val captureScope = rememberCoroutineScope()
    SideEffect {
        source.cornerRadiusPx = cornerRadiusPx
        source.backgroundColorArgb = backgroundColorArgb
    }
    DisposableEffect(source) {
        SystemIllustCardAnchorRegistry.attach(source)
        onDispose {
            source.preCapturedSnapshot?.cancel()
            source.preCapturedSnapshot = null
            SystemIllustCardAnchorRegistry.detach(source)
        }
    }
    return Modifier
        .onPlaced { source.coordinates = it }
        .pointerInput(source, captureGuard) {
            var clearJob: kotlinx.coroutines.Job? = null
            awaitEachGesture {
                awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                clearJob?.cancel()
                captureGuard.onPointerDown()
                if (source.captureLayer() != null) {
                    source.preCapturedSnapshot?.cancel()
                    source.preCapturedSnapshot = captureScope.async(start = CoroutineStart.UNDISPATCHED) {
                        try {
                            source.captureLayer()?.toImageBitmap()
                        } catch (e: CancellationException) {
                            throw e
                        } catch (_: Throwable) {
                            null
                        }
                    }
                }
                SystemIllustCardAnchorRegistry.markTouched(source)
                try {
                    while (true) {
                        val event = awaitPointerEvent(PointerEventPass.Initial)
                        if (event.changes.none { it.pressed }) break
                    }
                } finally {
                    captureGuard.onPointerUpOrCancel(SystemClock.uptimeMillis())
                    val scheduledSnapshot = source.preCapturedSnapshot
                    clearJob = captureScope.launch {
                        delay(LAYER_PRESS_SETTLE_GUARD_MS)
                        if (source.preCapturedSnapshot === scheduledSnapshot) {
                            source.preCapturedSnapshot = null
                        }
                    }
                }
            }
        }
        .drawWithContent {
            if (captureGuard.shouldRecord(size, SystemClock.uptimeMillis())) {
                layer.record {
                    this@drawWithContent.drawContent()
                }
                captureGuard.markRecorded(size)
                drawLayer(layer)
            } else {
                this@drawWithContent.drawContent()
            }
        }
}
