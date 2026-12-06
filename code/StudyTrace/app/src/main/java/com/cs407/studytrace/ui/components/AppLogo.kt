package com.cs407.studytrace.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.cs407.studytrace.R


@Composable
fun AppLogo(size: Dp, modifier: Modifier = Modifier, decorative: Boolean = false) {
    Image(
        painter = painterResource(R.drawable.ic_logo),
        contentDescription = if (decorative) null else stringResource(R.string.app_name),
        modifier = modifier.size(size),
    )
}

@Composable
fun TopBarLogo() {
    AppLogo(size = 28.dp, decorative = true, modifier = Modifier.padding(start = 16.dp, end = 4.dp))
}