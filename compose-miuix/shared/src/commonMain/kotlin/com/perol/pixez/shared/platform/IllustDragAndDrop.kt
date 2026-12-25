package com.perol.pixez.shared.platform

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.perol.pixez.shared.data.model.Illust

@Composable
expect fun Modifier.illustDragAndDropSource(illust: Illust, pageIndex: Int = 0): Modifier
