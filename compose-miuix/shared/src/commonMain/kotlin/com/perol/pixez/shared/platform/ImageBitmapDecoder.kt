package com.perol.pixez.shared.platform

import androidx.compose.ui.graphics.ImageBitmap

internal expect fun decodeImageBitmap(bytes: ByteArray): ImageBitmap?
