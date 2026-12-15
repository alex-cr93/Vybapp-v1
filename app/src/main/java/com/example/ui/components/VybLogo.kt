package com.example.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.theme.LocalVybColors

/**
 * Insignia oficial de marca VYB (cinta luminosa degradada coral -> magenta -> violeta
 * sobre contenedor oscuro redondeado con el logotipo "VYB"), optimizada para mantenerse
 * nítida en tamaños compactos y grandes.
 */
@Composable
fun VybLogoBadge(
    size: Dp = 44.dp,
    modifier: Modifier = Modifier,
    useActiveTheme: Boolean = true
) {
    val vybColors = LocalVybColors.current
    val cornerRadius = (size * 0.24f).coerceAtLeast(8.dp)
    val shape = RoundedCornerShape(cornerRadius)

    Box(
        modifier = modifier
            .size(size)
            .clip(shape)
            .background(Color(0xFF141824))
            .then(
                if (useActiveTheme && vybColors.activeGradientPresetKey != "default") {
                    Modifier.border(
                        width = 1.dp,
                        brush = vybColors.accentBrush,
                        shape = shape
                    )
                } else {
                    Modifier.border(
                        width = 0.85.dp,
                        color = if (vybColors.isDark) {
                            Color.White.copy(alpha = 0.14f)
                        } else {
                            Color.Black.copy(alpha = 0.08f)
                        },
                        shape = shape
                    )
                }
            )
            .semantics { contentDescription = "Insignia VYB" },
        contentAlignment = Alignment.Center
    ) {
        Image(
            painter = painterResource(id = R.drawable.ic_vyb_brand_logo),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )
    }
}

/**
 * Emblema VYB para estados vacíos e ilustraciones de marca.
 */
@Composable
fun VybLogoEmblem(
    size: Dp = 64.dp,
    modifier: Modifier = Modifier
) {
    VybLogoBadge(
        size = size,
        modifier = modifier.semantics { contentDescription = "Emblema VYB" },
        useActiveTheme = false
    )
}
