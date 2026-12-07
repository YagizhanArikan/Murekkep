package com.example.murekkep.ui.components

import androidx.compose.foundation.Image
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.res.painterResource
import com.example.murekkep.R

@Composable
internal fun MurekkepMark(modifier: Modifier = Modifier) {
    Image(
        painter = painterResource(R.drawable.ic_brand_nib),
        contentDescription = null,
        modifier = modifier,
        colorFilter = ColorFilter.tint(Color(0xFF817D74))
    )
}
