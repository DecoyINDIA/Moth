package com.moth.app.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.colorResource
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.moth.app.R

internal val LocalMothDarkTheme = staticCompositionLocalOf { false }

@Composable
private fun brandBackground() = colorResource(
    if (LocalMothDarkTheme.current) R.color.moth_brand_spruce else R.color.moth_brand_pomelo,
)

@Composable
internal fun MothMark(size: Dp, shape: Shape = RoundedCornerShape(30)) {
    MothSymbol(
        size = size - size / 4,
        modifier = Modifier.size(size).background(brandBackground(), shape).padding(size / 8),
    )
}

@Composable
private fun MothSymbol(size: Dp, modifier: Modifier = Modifier, colorFilter: ColorFilter? = null) {
    val dark = LocalMothDarkTheme.current
    val symbol = if (size < 48.dp) {
        if (dark) R.drawable.moth_brand_small_symbol_dark else R.drawable.moth_brand_small_symbol_light
    } else {
        if (dark) R.drawable.moth_brand_symbol_dark else R.drawable.moth_brand_symbol_light
    }
    Image(
        painter = painterResource(symbol),
        contentDescription = null,
        modifier = modifier.size(size),
        colorFilter = colorFilter,
    )
}

@Composable
internal fun MothLogo(contentDescription: String? = null) {
    val logo = if (LocalMothDarkTheme.current) R.drawable.moth_brand_horizontal_dark else R.drawable.moth_brand_horizontal_light
    Image(
        painter = painterResource(logo),
        contentDescription = contentDescription,
        modifier = Modifier.width(222.dp).background(brandBackground(), RoundedCornerShape(16.dp))
            .padding(horizontal = 13.dp, vertical = 11.dp).aspectRatio(392f / 160f),
    )
}

@Composable
internal fun MothHeaderBrand(modifier: Modifier = Modifier) {
    val wordmark = if (LocalMothDarkTheme.current) R.drawable.moth_brand_wordmark_dark else R.drawable.moth_brand_wordmark_light
    val tint = ColorFilter.tint(MaterialTheme.colorScheme.onBackground)
    Box(modifier) {
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
            Row(
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                MothSymbol(size = 30.dp, colorFilter = tint)
                Image(
                    painter = painterResource(wordmark),
                    contentDescription = stringResource(R.string.app_name),
                    modifier = Modifier.width(94.dp).aspectRatio(212f / 79f),
                    colorFilter = tint,
                )
            }
        }
    }
}
