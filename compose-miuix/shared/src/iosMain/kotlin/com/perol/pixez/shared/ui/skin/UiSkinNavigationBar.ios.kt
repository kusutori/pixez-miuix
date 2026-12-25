package com.perol.pixez.shared.ui.skin

import androidx.compose.foundation.pager.PagerState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier

@Composable
internal actual fun CouiSkinNavigationBar(
    items: List<SkinNavItem>,
    selectedIndex: Int,
    isFloating: Boolean,
    onSelect: (Int) -> Unit,
    pagerState: PagerState,
    onLeftAccessoryClick: (() -> Unit)?,
    onRightAccessoryClick: (() -> Unit)?,
    modifier: Modifier,
    visible: Boolean,
) = Unit

@Composable
internal actual fun CouiSkinNavigationRail(
    items: List<SkinNavItem>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    onSearchClick: (() -> Unit)?,
    modifier: Modifier,
) = Unit

internal actual fun resolveEffectiveFloatingBottomBar(
    isCouiSkin: Boolean,
    isWideScreen: Boolean,
    useFloatingBottomBar: Boolean,
): Boolean = useFloatingBottomBar && !isWideScreen

@Composable
internal actual fun ProvideCouiFloatingBarBackdropNeeded(
    needed: Boolean,
    content: @Composable () -> Unit,
) {
    content()
}
