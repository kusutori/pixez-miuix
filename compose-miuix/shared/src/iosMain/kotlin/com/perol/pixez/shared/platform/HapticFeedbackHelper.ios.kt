package com.perol.pixez.shared.platform

import platform.UIKit.UIImpactFeedbackGenerator
import platform.UIKit.UIImpactFeedbackStyle
import platform.UIKit.UINotificationFeedbackGenerator
import platform.UIKit.UINotificationFeedbackType
import platform.UIKit.UISelectionFeedbackGenerator
import platform.darwin.dispatch_async
import platform.darwin.dispatch_get_main_queue

actual fun performHapticFeedback(type: HapticType) {
    dispatch_async(dispatch_get_main_queue()) {
        when (type) {
            HapticType.Confirm -> {
                UINotificationFeedbackGenerator().notificationOccurred(
                    UINotificationFeedbackType.UINotificationFeedbackTypeSuccess,
                )
            }
            HapticType.Reject -> {
                UINotificationFeedbackGenerator().notificationOccurred(
                    UINotificationFeedbackType.UINotificationFeedbackTypeError,
                )
            }
            HapticType.GestureStart -> {
                UIImpactFeedbackGenerator(UIImpactFeedbackStyle.UIImpactFeedbackStyleLight).impactOccurred()
            }
            HapticType.GestureEnd -> {
                UIImpactFeedbackGenerator(UIImpactFeedbackStyle.UIImpactFeedbackStyleMedium).impactOccurred()
            }
            HapticType.Tick -> {
                UISelectionFeedbackGenerator().selectionChanged()
            }
        }
    }
}
