package com.omoide.app.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.omoide.app.ui.theme.CaveatFamily
import com.omoide.app.ui.theme.OmoideAccentCobalt
import com.omoide.app.ui.theme.OmoideAccentOrange
import com.omoide.app.ui.theme.OmoideGlassBorder
import com.omoide.app.ui.theme.OmoideGlassFill
import com.omoide.app.ui.theme.OmoideStampCream
import com.omoide.app.ui.theme.OmoideTextPrimary
import java.time.LocalDate
import kotlin.math.abs
import kotlin.math.max

/**
 * Die-cut perforated postage stamp shape with semicircular notches along all four edges.
 */
class PostageStampShape(
  private val teethPerSide: Int = 7,
  private val cornerMarginRatio: Float = 0.08f,
) : Shape {
  override fun createOutline(
    size: Size,
    layoutDirection: LayoutDirection,
    density: Density,
  ): Outline {
    val w = size.width
    val h = size.height
    val count = max(3, teethPerSide)
    val marginX = w * cornerMarginRatio
    val marginY = h * cornerMarginRatio
    val spanX = (w - 2f * marginX).coerceAtLeast(1f)
    val spanY = (h - 2f * marginY).coerceAtLeast(1f)

    val pitchX = spanX / count
    val radiusX = pitchX * 0.34f
    val landX = (pitchX - 2f * radiusX) * 0.5f

    val pitchY = spanY / count
    val radiusY = pitchY * 0.34f
    val landY = (pitchY - 2f * radiusY) * 0.5f

    val path = Path().apply {
      moveTo(0f, 0f)
      // Top edge (left -> right)
      lineTo(marginX, 0f)
      for (i in 0 until count) {
        val startX = marginX + i * pitchX + landX
        lineTo(startX, 0f)
        arcTo(
          rect = Rect(startX, -radiusX, startX + 2f * radiusX, radiusX),
          startAngleDegrees = 180f,
          sweepAngleDegrees = -180f,
          forceMoveTo = false,
        )
      }
      lineTo(w, 0f)

      // Right edge (top -> bottom)
      lineTo(w, marginY)
      for (i in 0 until count) {
        val startY = marginY + i * pitchY + landY
        lineTo(w, startY)
        arcTo(
          rect = Rect(w - radiusY, startY, w + radiusY, startY + 2f * radiusY),
          startAngleDegrees = 270f,
          sweepAngleDegrees = -180f,
          forceMoveTo = false,
        )
      }
      lineTo(w, h)

      // Bottom edge (right -> left)
      lineTo(w - marginX, h)
      for (i in 0 until count) {
        val rightX = w - marginX - i * pitchX - landX
        val leftX = rightX - 2f * radiusX
        lineTo(rightX, h)
        arcTo(
          rect = Rect(leftX, h - radiusX, rightX, h + radiusX),
          startAngleDegrees = 0f,
          sweepAngleDegrees = -180f,
          forceMoveTo = false,
        )
      }
      lineTo(0f, h)

      // Left edge (bottom -> top)
      lineTo(0f, h - marginY)
      for (i in 0 until count) {
        val bottomY = h - marginY - i * pitchY - landY
        val topY = bottomY - 2f * radiusY
        lineTo(0f, bottomY)
        arcTo(
          rect = Rect(-radiusY, topY, radiusY, bottomY),
          startAngleDegrees = 90f,
          sweepAngleDegrees = -180f,
          forceMoveTo = false,
        )
      }
      lineTo(0f, 0f)
      close()
    }
    return Outline.Generic(path)
  }
}

fun stampTiltForDate(date: LocalDate): Float {
  val seed = abs((date.toEpochDay() * 2654435761L) % 11L).toInt()
  val angles = floatArrayOf(-5.2f, 3.8f, -3.4f, 4.6f, -2.5f, 2.9f, -4.8f, 5.1f, -1.9f, 3.2f, -4.1f)
  return angles[seed]
}

@Composable
fun PostageStampFrame(
  date: LocalDate,
  isToday: Boolean,
  isSelected: Boolean,
  mediaCount: Int,
  caption: String?,
  modifier: Modifier = Modifier,
  framePadding: Dp = 3.5.dp,
  teethPerSide: Int = 7,
  content: @Composable BoxScope.() -> Unit,
) {
  val shape = PostageStampShape(teethPerSide = teethPerSide)
  val baseTilt = if (isToday || isSelected) -1.2f else stampTiltForDate(date)
  val frameColor = when {
    isToday -> OmoideAccentOrange
    isSelected -> OmoideAccentOrange.copy(alpha = 0.92f)
    else -> OmoideStampCream
  }
  val scale = if (isSelected) 1.07f else 1f

  Box(
    modifier = modifier.graphicsLayer {
      rotationZ = baseTilt
      scaleX = scale
      scaleY = scale
    },
    contentAlignment = Alignment.Center,
  ) {
    // Stacked cobalt/slate backing card when a day holds multiple memories (like Day 14 in reference)
    if (mediaCount > 1) {
      Box(
        modifier = Modifier
          .fillMaxSize()
          .offset(x = (-2).dp, y = (-2).dp)
          .graphicsLayer { rotationZ = -6.5f }
          .clip(RoundedCornerShape(3.dp))
          .background(OmoideAccentCobalt)
          .border(0.75.dp, Color.White.copy(alpha = 0.35f), RoundedCornerShape(3.dp)),
      )
    }

    Box(
      modifier = Modifier
        .fillMaxSize()
        .shadow(
          elevation = if (isSelected || isToday) 10.dp else 5.dp,
          shape = shape,
          ambientColor = if (isToday) OmoideAccentOrange else Color.Black,
          spotColor = if (isToday) OmoideAccentOrange else Color.Black,
        )
        .clip(shape)
        .background(frameColor)
        .padding(framePadding),
    ) {
      Box(
        modifier = Modifier
          .fillMaxSize()
          .clip(RoundedCornerShape(2.dp))
          .background(Color(0xFF141417)),
      ) {
        content()

        if (!caption.isNullOrBlank()) {
          Box(
            modifier = Modifier
              .align(Alignment.BottomStart)
              .fillMaxWidth()
              .background(
                Brush.verticalGradient(
                  colors = listOf(Color.Transparent, Color.Black.copy(alpha = 0.72f)),
                ),
              )
              .padding(horizontal = 3.dp, vertical = 2.dp),
          ) {
            Text(
              text = caption,
              style = TextStyle(
                fontFamily = CaveatFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 9.sp,
                lineHeight = 9.sp,
                color = OmoideTextPrimary,
                shadow = Shadow(
                  color = Color.Black.copy(alpha = 0.9f),
                  offset = Offset(1f, 1.5f),
                  blurRadius = 3f,
                ),
              ),
              maxLines = 2,
              overflow = TextOverflow.Ellipsis,
            )
          }
        }
      }
    }
  }
}

@Composable
fun AudioWaveformBar(
  amplitudes: List<Float>,
  progress: Float,
  activeColor: Color,
  inactiveColor: Color,
  modifier: Modifier = Modifier,
  onSeek: ((Float) -> Unit)? = null,
) {
  val safeAmps = if (amplitudes.isEmpty()) defaultWaveform() else amplitudes
  Canvas(
    modifier = modifier
      .height(26.dp)
      .then(
        if (onSeek != null) {
          Modifier.pointerInput(onSeek) {
            detectTapGestures { offset ->
              val fraction = (offset.x / size.width.coerceAtLeast(1)).coerceIn(0f, 1f)
              onSeek(fraction)
            }
          }
        } else {
          Modifier
        },
      ),
  ) {
    val count = safeAmps.size
    val gap = size.width / (count * 1.85f).coerceAtLeast(1f)
    val barWidth = ((size.width - gap * (count - 1)) / count).coerceAtLeast(2f)
    val centerY = size.height / 2f

    for (i in 0 until count) {
      val amp = safeAmps[i].coerceIn(0.14f, 1f)
      val barHeight = (size.height * 0.92f) * amp
      val x = i * (barWidth + gap)
      val barProgress = (i + 0.5f) / count
      val color = if (barProgress <= progress) activeColor else inactiveColor
      drawRoundRect(
        color = color,
        topLeft = Offset(x, centerY - barHeight / 2f),
        size = Size(barWidth, barHeight),
        cornerRadius = androidx.compose.ui.geometry.CornerRadius(barWidth / 2f, barWidth / 2f),
      )
    }
  }
}

fun defaultWaveform(seed: Int = 7): List<Float> = List(28) { idx ->
  val wave = ((idx * 19 + seed * 11) % 17) / 16f
  0.22f + wave * 0.75f
}

@Composable
fun FrostedGlassPill(
  modifier: Modifier = Modifier,
  shape: Shape = CircleShape,
  content: @Composable BoxScope.() -> Unit,
) {
  Box(
    modifier = modifier
      .shadow(16.dp, shape, ambientColor = Color.Black, spotColor = Color.Black)
      .clip(shape)
      .background(
        Brush.verticalGradient(
          colors = listOf(
            Color(0xD62A2A31),
            OmoideGlassFill,
          ),
        ),
      )
      .border(1.dp, OmoideGlassBorder, shape),
    content = content,
  )
}
