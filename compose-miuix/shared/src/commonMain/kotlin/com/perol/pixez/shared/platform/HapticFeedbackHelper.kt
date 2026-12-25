package com.perol.pixez.shared.platform

enum class HapticType {
    Confirm,
    Reject,
    GestureStart,
    GestureEnd,
    Tick,
}

expect fun performHapticFeedback(type: HapticType)
