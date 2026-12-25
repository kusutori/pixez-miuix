package com.perol.pixez.shared.platform

expect class PlatformPhotoPicker() {
    fun pickPhoto(
        title: String = PlatformDialogDefaults.PICK_PHOTO_TITLE,
        onResult: (byteArray: ByteArray?, fileName: String?) -> Unit,
    )
}
