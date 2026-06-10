package com.example.syncandsink.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.unit.dp
import com.example.syncandsink.model.ShipPart

// Rysunek statku
@Composable
fun ShipPartView(part: ShipPart, color: Color, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier.fillMaxSize().padding(2.dp)) {
        val width = size.width
        val height = size.height
        
        when (part) {
            ShipPart.HORIZONTAL_BOW -> drawHorizontalBow(color, width, height)
            ShipPart.HORIZONTAL_MIDDLE -> drawMiddle(color, width, height, isHorizontal = true)
            ShipPart.HORIZONTAL_STERN -> drawHorizontalStern(color, width, height)
            ShipPart.VERTICAL_BOW -> drawVerticalBow(color, width, height)
            ShipPart.VERTICAL_MIDDLE -> drawMiddle(color, width, height, isHorizontal = false)
            ShipPart.VERTICAL_STERN -> drawVerticalStern(color, width, height)
            ShipPart.SINGLE -> drawSingle(color, width, height)
        }
    }
}

private fun DrawScope.drawHorizontalBow(color: Color, w: Float, h: Float) {
    val path = Path().apply {
        moveTo(w, 0f)
        lineTo(w * 0.4f, 0f)
        cubicTo(0f, 0f, 0f, h, w * 0.4f, h)
        lineTo(w, h)
        close()
    }
    drawPath(path, color)
    drawCircle(Color.LightGray, radius = h * 0.15f, center = Offset(w * 0.4f, h * 0.5f))
}

private fun DrawScope.drawHorizontalStern(color: Color, w: Float, h: Float) {
    val path = Path().apply {
        moveTo(0f, 0f)
        lineTo(w * 0.6f, 0f)
        lineTo(w, h * 0.2f)
        lineTo(w, h * 0.8f)
        lineTo(w * 0.6f, h)
        lineTo(0f, h)
        close()
    }
    drawPath(path, color)
}

private fun DrawScope.drawVerticalBow(color: Color, w: Float, h: Float) {
    val path = Path().apply {
        moveTo(0f, h)
        lineTo(0f, h * 0.4f)
        cubicTo(0f, 0f, w, 0f, w, h * 0.4f)
        lineTo(w, h)
        close()
    }
    drawPath(path, color)
    drawCircle(Color.LightGray, radius = w * 0.15f, center = Offset(w * 0.5f, h * 0.4f))
}

private fun DrawScope.drawVerticalStern(color: Color, w: Float, h: Float) {
    val path = Path().apply {
        moveTo(0f, 0f)
        lineTo(w, 0f)
        lineTo(w, h * 0.6f)
        lineTo(w * 0.8f, h)
        lineTo(w * 0.2f, h)
        lineTo(0f, h * 0.6f)
        close()
    }
    drawPath(path, color)
}

private fun DrawScope.drawMiddle(color: Color, w: Float, h: Float, isHorizontal: Boolean) {
    drawRect(color, size = Size(w, h))
    if (isHorizontal) {
        drawLine(Color.Black.copy(alpha = 0.3f), start = Offset(0f, h * 0.5f), end = Offset(w, h * 0.5f), strokeWidth = 2f)
    } else {
        drawLine(Color.Black.copy(alpha = 0.3f), start = Offset(w * 0.5f, 0f), end = Offset(w * 0.5f, h), strokeWidth = 2f)
    }
}

private fun DrawScope.drawSingle(color: Color, w: Float, h: Float) {
    val path = Path().apply {
        moveTo(w * 0.5f, 0f)
        cubicTo(w, 0f, w, h, w * 0.5f, h)
        cubicTo(0f, h, 0f, 0f, w * 0.5f, 0f)
        close()
    }
    drawPath(path, color)
    drawCircle(Color.LightGray, radius = w * 0.1f, center = Offset(w * 0.5f, h * 0.5f))
}
