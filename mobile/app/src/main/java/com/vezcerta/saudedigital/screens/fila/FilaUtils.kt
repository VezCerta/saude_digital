package com.vezcerta.saudedigital.screens.fila

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.unit.dp

@Composable
fun getDoctorIcon(silhouetteColor: Color, stethoscopeColor: Color): ImageVector {
    return remember(silhouetteColor, stethoscopeColor) {
        ImageVector.Builder(
            name = "Doctor",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).apply {
            path(fill = SolidColor(silhouetteColor)) {
                moveTo(12f, 3f)
                arcTo(4f, 4f, 0f, isMoreThanHalf = false, isPositiveArc = true, 12f, 11f)
                arcTo(4f, 4f, 0f, isMoreThanHalf = false, isPositiveArc = true, 12f, 3f)
                close()
                moveTo(12f, 13f)
                curveTo(7.33f, 13f, 2f, 15.33f, 2f, 20f)
                lineTo(2f, 22f)
                lineTo(22f, 22f)
                lineTo(22f, 20f)
                curveTo(22f, 15.33f, 16.67f, 13f, 12f, 13f)
                close()
            }
            path(
                stroke = SolidColor(stethoscopeColor),
                strokeLineWidth = 1.5f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(8.5f, 15f)
                curveTo(8.5f, 18.5f, 15.5f, 18.5f, 15.5f, 15f)
                moveTo(12f, 17.5f)
                lineTo(12f, 19f)
            }
            path(fill = SolidColor(stethoscopeColor)) {
                moveTo(12f, 21.5f)
                arcTo(1.5f, 1.5f, 0f, isMoreThanHalf = false, isPositiveArc = true, 12f, 18.5f)
                arcTo(1.5f, 1.5f, 0f, isMoreThanHalf = false, isPositiveArc = true, 12f, 21.5f)
                close()
            }
        }.build()
    }
}