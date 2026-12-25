package com.perol.pixez.shared.platform

import androidx.compose.runtime.Composable

@Composable
expect fun rememberDirectoryPicker(
    initialDirectory: String? = null,
    dialogTitle: String? = null,
    onResult: (String?) -> Unit,
): () -> Unit
