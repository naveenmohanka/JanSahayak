package com.kiit.jansahayak.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.unit.dp

// Small, consistent line icons with no external icon dependency.
@Composable
fun CivicIcon(name: String, color: Color, modifier: Modifier = Modifier) {
    Canvas(modifier.size(24.dp)) {
        scale(size.width / 24f, size.height / 24f, pivot = Offset.Zero) {
            val stroke = Stroke(1.8f, cap = StrokeCap.Round, join = StrokeJoin.Round)
            fun line(x: Float, y: Float, a: Float, b: Float) =
                drawLine(color, Offset(x, y), Offset(a, b), 1.8f, StrokeCap.Round)
            fun path(block: Path.() -> Unit) = drawPath(Path().apply(block), color, style = stroke)
            when (name) {
                "home" -> path {
                    moveTo(3f, 10f); lineTo(12f, 3f); lineTo(21f, 10f)
                    lineTo(21f, 21f); lineTo(15f, 21f); lineTo(15f, 14f)
                    lineTo(9f, 14f); lineTo(9f, 21f); lineTo(3f, 21f); close()
                }
                "schemes" -> {
                    drawRoundRect(color, Offset(5f, 3f), Size(14f, 18f),
                        androidx.compose.ui.geometry.CornerRadius(2f), style = stroke)
                    line(9f, 8f, 15f, 8f); line(9f, 12f, 15f, 12f); line(9f, 16f, 13f, 16f)
                }
                "saved" -> path {
                    moveTo(6f, 3f); lineTo(18f, 3f); lineTo(18f, 21f)
                    lineTo(12f, 16f); lineTo(6f, 21f); close()
                }
                "profile" -> {
                    drawCircle(color, 3.7f, Offset(12f, 7f), style = stroke)
                    path { moveTo(4f, 21f); cubicTo(4f, 11f, 20f, 11f, 20f, 21f); close() }
                }
                "health" -> {
                    drawCircle(color, 9f, Offset(12f,12f), style = stroke)
                    line(12f,7f,12f,17f); line(7f,12f,17f,12f)
                }
                "book" -> {
                    path {
                        moveTo(12f,5f); cubicTo(9f,2f,5f,3f,3f,4f)
                        lineTo(3f,19f); cubicTo(5f,18f,9f,17f,12f,20f)
                        cubicTo(15f,17f,19f,18f,21f,19f)
                        lineTo(21f,4f); cubicTo(19f,3f,15f,2f,12f,5f)
                        close()
                    }
                    line(12f,5f,12f,20f)
                }
                "leaf" -> {
                    path {
                        moveTo(5f,19f); cubicTo(2f,8f,10f,3f,21f,3f)
                        cubicTo(21f,15f,13f,21f,5f,19f); close()
                    }
                    line(3f,21f,15f,9f)
                }
                "new_chat" -> {
                    path {
                        moveTo(7f, 3f)
                        lineTo(17f, 3f)
                        cubicTo(19.2f, 3f, 21f, 4.8f, 21f, 7f)
                        lineTo(21f, 14f)
                        cubicTo(21f, 16.2f, 19.2f, 18f, 17f, 18f)
                        lineTo(10f, 18f)
                        lineTo(4f, 21.5f)
                        lineTo(4f, 16.7f)
                        cubicTo(3.3f, 16f, 3f, 15f, 3f, 14f)
                        lineTo(3f, 7f)
                        cubicTo(3f, 4.8f, 4.8f, 3f, 7f, 3f)
                        close()
                    }
                    line(8.5f, 10.5f, 15.5f, 10.5f)
                    line(12f, 7f, 12f, 14f)
                }
                "refresh" -> {
                    drawArc(color, startAngle = -40f, sweepAngle = 290f, useCenter = false,
                        topLeft = Offset(4f,4f), size = Size(16f,16f), style = stroke)
                    line(20f,4f,20f,10f); line(20f,10f,14f,10f)
                }
                "search" -> {
                    drawCircle(color, 6.5f, Offset(10f, 10f), style = stroke)
                    line(15f, 15f, 21f, 21f)
                }
                "mic" -> {
                    drawRoundRect(color, Offset(9f, 2f), Size(6f, 13f),
                        androidx.compose.ui.geometry.CornerRadius(3f), style = stroke)
                    path { moveTo(5f, 10f); cubicTo(5f, 20f, 19f, 20f, 19f, 10f) }
                    line(12f, 18f, 12f, 22f); line(8f, 22f, 16f, 22f)
                }
                "stop" -> drawRoundRect(color, Offset(6f, 6f), Size(12f,12f),
                    androidx.compose.ui.geometry.CornerRadius(2f))
                "settings" -> {
                    drawCircle(color, 7f, Offset(12f,12f), style = stroke)
                    drawCircle(color, 2.5f, Offset(12f,12f), style = stroke)
                    line(12f,2f,12f,5f); line(12f,19f,12f,22f)
                    line(2f,12f,5f,12f); line(19f,12f,22f,12f)
                }
                "shield" -> path {
                    moveTo(12f,3f); lineTo(20f,6f); lineTo(20f,12f)
                    cubicTo(20f,17f,15f,21f,12f,22f)
                    cubicTo(9f,21f,4f,17f,4f,12f); lineTo(4f,6f); close()
                }
                "language" -> {
                    drawCircle(color, 9f, Offset(12f,12f), style = stroke)
                    drawOval(color, Offset(8f,3f), Size(8f,18f), style = stroke)
                    line(3f,12f,21f,12f)
                }
                "info" -> {
                    drawCircle(color, 9f, Offset(12f,12f), style = stroke)
                    drawCircle(color, 1f, Offset(12f,8f))
                    line(12f,11f,12f,17f)
                }
                "help" -> {
                    drawCircle(color, 9f, Offset(12f,12f), style = stroke)
                    path { moveTo(9f,8f); cubicTo(9f,4f,16f,6f,15f,10f)
                        cubicTo(14f,12f,12f,12f,12f,14f) }
                    drawCircle(color, 1f, Offset(12f,17f))
                }
                "edit" -> path {
                    moveTo(4f,16f); lineTo(16f,4f); lineTo(20f,8f)
                    lineTo(8f,20f); lineTo(3f,21f); close()
                }
                "back" -> { line(20f, 12f, 4f, 12f); line(4f,12f,11f,5f); line(4f,12f,11f,19f) }
                "send" -> { line(12f, 20f, 12f, 4f); line(12f,4f,5f,11f); line(12f,4f,19f,11f) }
                else -> { line(4f, 12f, 20f, 12f); line(20f,12f,13f,5f); line(20f,12f,13f,19f) }
            }
        }
    }
}
