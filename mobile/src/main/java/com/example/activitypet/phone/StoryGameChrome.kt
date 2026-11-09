package com.example.activitypet.phone

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp

/** Ornamental chrome only: it never participates in combat timing or input. */
@Composable
internal fun StoryGameSurface(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(18.dp),
    content: @Composable BoxScope.() -> Unit,
) {
    Surface(
        modifier = modifier,
        shape = shape,
        color = Color.Transparent,
        border = BorderStroke(1.dp, StoryPalette.Gold.copy(alpha = .62f)),
        shadowElevation = 5.dp,
    ) {
        Box(
            Modifier
                .background(Brush.verticalGradient(listOf(Color(0xFF392A3E), Color(0xFF211A30), Color(0xFF191625))))
                .drawWithCache {
                    val inset = 7.dp.toPx()
                    val arm = 15.dp.toPx()
                    val stroke = .8.dp.toPx()
                    val corners = listOf(
                        Triple(Offset(inset, inset), 1f, 1f),
                        Triple(Offset(size.width - inset, inset), -1f, 1f),
                        Triple(Offset(inset, size.height - inset), 1f, -1f),
                        Triple(Offset(size.width - inset, size.height - inset), -1f, -1f),
                    )
                    val ornament = Path().apply {
                        corners.forEach { (o, dx, dy) ->
                            moveTo(o.x, o.y + arm * dy)
                            lineTo(o.x, o.y)
                            lineTo(o.x + arm * dx, o.y)
                            moveTo(o.x + arm * .28f * dx, o.y + arm * .28f * dy)
                            quadraticBezierTo(o.x + arm * dx, o.y + arm * .16f * dy, o.x + arm * .55f * dx, o.y + arm * .55f * dy)
                            quadraticBezierTo(o.x + arm * .16f * dx, o.y + arm * dx, o.x + arm * .28f * dx, o.y + arm * .28f * dy)
                        }
                    }
                    onDrawBehind {
                        drawPath(ornament, StoryPalette.Gold.copy(alpha = .54f), style = Stroke(stroke))
                        // A few subtle horizontal grain lines keep small panels textured.
                        repeat(4) { index ->
                            val y = size.height * (index + 1) / 5f
                            drawLine(Color(0xFFE8C99A).copy(alpha = .025f), Offset(18.dp.toPx(), y), Offset(size.width - 18.dp.toPx(), y - 2.dp.toPx()), stroke)
                        }
                    }
                },
            content = content,
        )
    }
}
