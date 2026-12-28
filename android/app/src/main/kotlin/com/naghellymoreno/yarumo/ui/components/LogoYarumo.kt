package com.naghellymoreno.yarumo.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Dp
import com.naghellymoreno.yarumo.R

/** Logo de la app, con un resplandor verde en el tema oscuro. Es decorativo: TalkBack no lo lee. */
@Composable
fun LogoYarumo(tamano: Dp, modifier: Modifier = Modifier) {
    val resplandor = isSystemInDarkTheme()
    Image(
        painter = painterResource(R.drawable.logo_yarumo),
        contentDescription = null,
        modifier = modifier
            .size(tamano)
            .drawBehind {
                if (resplandor) {
                    val radio = size.minDimension * 0.65f
                    drawCircle(Brush.radialGradient(listOf(Resplandor, Color.Transparent), radius = radio), radio)
                }
            },
    )
}

private val Resplandor = Color(0xB32A835F)
