package com.naghellymoreno.yarumo.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Dp
import com.naghellymoreno.yarumo.R

/** Logo de la app, con un resplandor verde tenue en el tema oscuro. Es decorativo: TalkBack no lo lee. */
@Composable
fun LogoYarumo(tamano: Dp, modifier: Modifier = Modifier) {
    val conResplandor = isSystemInDarkTheme()
    val resplandor = MaterialTheme.colorScheme.primaryContainer
    Image(
        painter = painterResource(R.drawable.logo_yarumo),
        contentDescription = null,
        modifier = modifier
            .size(tamano)
            .drawBehind {
                if (conResplandor) {
                    val radio = size.minDimension * 0.65f
                    drawCircle(Brush.radialGradient(listOf(resplandor, Color.Transparent), radius = radio), radio)
                }
            },
    )
}
