package com.naghellymoreno.yarumo.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.unit.sp

private val base = Typography()

// Fuente del sistema (no suma peso al APK) con textos más grandes que los de Material.
// Los tamaños en sp respetan el tamaño de letra elegido en el celular.
internal val TipografiaYarumo = Typography(
    bodyLarge = base.bodyLarge.copy(fontSize = 18.sp, lineHeight = 26.sp),
    bodyMedium = base.bodyMedium.copy(fontSize = 16.sp, lineHeight = 24.sp),
    bodySmall = base.bodySmall.copy(fontSize = 14.sp, lineHeight = 20.sp),
    labelLarge = base.labelLarge.copy(fontSize = 16.sp, lineHeight = 22.sp),
)
