package com.duxtami.rapleify.ui.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.duxtami.rapleify.ui.theme.GoogleSansFlex

/** Minimalist Rapleify emblem: pure solid black with crisp bold white "5G" text. */
@Composable
fun RapleifyBrandMark(
    modifier: Modifier = Modifier,
    size: Dp = 64.dp
) {
    Surface(
        modifier = modifier.size(size),
        shape = RoundedCornerShape(size * 0.28f),
        color = Color.Black
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(
                text = "5G",
                color = Color.White,
                fontFamily = GoogleSansFlex,
                fontWeight = FontWeight.Bold,
                fontSize = (size.value * 0.38f).sp,
                letterSpacing = (-0.5).sp,
                maxLines = 1
            )
        }
    }
}
