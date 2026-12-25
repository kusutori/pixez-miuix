package com.perol.pixez.shared.ui.skin

import androidx.compose.foundation.pager.PagerState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier

@Composable
internal expect fun CouiSkinNavigationBar(
    items: List<SkinNavItem>,
    selectedIndex: Int,
    isFloating: Boolean,
    onSelect: (Int) -> Unit,
    pagerState: PagerState,
    onLeftAccessoryClick: (() -> Unit)?,
    onRightAccessoryClick: (() -> Unit)?,
    modifier: Modifier,
    visible: Boolean = true,
)

@Composable
internal expect fun CouiSkinNavigationRail(
    items: List<SkinNavItem>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    onSearchClick: (() -> Unit)?,
    modifier: Modifier,
)

internal expect fun resolveEffectiveFloatingBottomBar(
    isCouiSkin: Boolean,
    isWideScreen: Boolean,
    useFloatingBottomBar: Boolean,
): Boolean

@Composable
internal expect fun ProvideCouiFloatingBarBackdropNeeded(
    needed: Boolean,
    content: @Composable () -> Unit,
)
