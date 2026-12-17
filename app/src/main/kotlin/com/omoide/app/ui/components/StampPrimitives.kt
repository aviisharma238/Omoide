package com.omoide.app.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.Shape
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
import com.omoide.app.ui.theme.JetBrainsMonoFamily
import com.omoide.app.ui.theme.OmoideBlack
import com.omoide.app.ui.theme.OmoideGlassBorder
import com.omoide.app.ui.theme.OmoideGlassFill
import com.omoide.app.ui.theme.OmoidePaperMono
import com.omoide.app.ui.theme.OmoideSlateMono
import com.omoide.app.ui.theme.OmoideSurfaceDark
import com.omoide.app.ui.theme.OmoideSurfaceElevated
import com.omoide.app.ui.theme.OmoideTextPrimary
import com.omoide.app.ui.theme.OmoideTextSecondary
import com.omoide.app.ui.theme.OmoideWhite
import java.time.LocalDate
import kotlin.math.abs
import kotlin.math.max

/**
 * Die-cut perforated postage stamp shape with cached Path geometry per size for 120fps scrolling.
 */
class PostageStampShape(
  private val teethPerSide: Int = 7,
  private val cornerMarginRatio: Float = 0.08f,
) : Shape {

  private var cachedSize: Size = Size.Unspecified
  private var cachedOutline: Outline.Generic? = null

  override fun createOutline(
    size: Size,
    layoutDirection: LayoutDirection,
    density: Density,
  ): Outline {
    if (size == cachedSize && cachedOutline != null) {
      return cachedOutline!!
    }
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
    val outline = Outline.Generic(path)
    cachedSize = size
    cachedOutline = outline
    return outline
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
  framePadding: Dp = 3.dp,
  teethPerSide: Int = 7,
  content: @Composable BoxScope.() -> Unit,
) {
  val shape = remember(teethPerSide) { PostageStampShape(teethPerSide = teethPerSide) }
  val baseTilt = if (isToday || isSelected) -1.2f else stampTiltForDate(date)
  val frameColor = when {
    isToday || isSelected -> OmoideWhite
    else -> OmoidePaperMono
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
    if (mediaCount > 1) {
      Box(
        modifier = Modifier
          .fillMaxSize()
          .offset(x = (-2).dp, y = (-2).dp)
          .graphicsLayer { rotationZ = -6.5f }
          .clip(RoundedCornerShape(3.dp))
          .background(OmoideSlateMono)
          .border(0.75.dp, Color.White.copy(alpha = 0.45f), RoundedCornerShape(3.dp)),
      )
    }

    Box(
      modifier = Modifier
        .fillMaxSize()
        .clip(shape)
        .background(frameColor)
        .padding(framePadding),
    ) {
      Box(
        modifier = Modifier
          .fillMaxSize()
          .clip(RoundedCornerShape(2.dp))
          .background(OmoideBlack),
      ) {
        content()

        if (!caption.isNullOrBlank()) {
          Box(
            modifier = Modifier
              .align(Alignment.BottomStart)
              .fillMaxWidth()
              .background(
                Brush.verticalGradient(
                  colors = listOf(Color.Transparent, Color.Black.copy(alpha = 0.78f)),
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
                color = OmoideWhite,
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
  val safeAmps = remember(amplitudes) { if (amplitudes.isEmpty()) defaultWaveform() else amplitudes }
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
        cornerRadius = CornerRadius(barWidth / 2f, barWidth / 2f),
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
      .clip(shape)
      .background(OmoideGlassFill)
      .border(1.dp, OmoideGlassBorder, shape),
    content = content,
  )
}

@Composable
fun MonochromeCheckBadge(
  checked: Boolean,
  modifier: Modifier = Modifier,
  size: Dp = 18.dp,
) {
  Box(
    modifier = modifier
      .size(size)
      .clip(CircleShape)
      .background(if (checked) OmoideWhite else Color(0x99000000))
      .then(
        if (!checked) Modifier.border(1.dp, Color(0x4DFFFFFF), CircleShape) else Modifier,
      ),
    contentAlignment = Alignment.Center,
  ) {
    if (checked) {
      Icon(
        imageVector = Icons.Rounded.Check,
        contentDescription = "Curated",
        tint = OmoideBlack,
        modifier = Modifier.size(size * 0.68f),
      )
    }
  }
}

@Composable
fun MonochromeStreakPill(
  streakDays: Int,
  modifier: Modifier = Modifier,
  onClick: (() -> Unit)? = null,
) {
  Row(
    modifier = modifier
      .clip(CircleShape)
      .background(OmoideSurfaceDark)
      .border(1.dp, OmoideGlassBorder, CircleShape)
      .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
      .padding(horizontal = 10.dp, vertical = 6.dp),
    verticalAlignment = Alignment.CenterVertically,
  ) {
    Icon(
      imageVector = Icons.Rounded.LocalFireDepartment,
      contentDescription = "Day streak",
      tint = OmoideWhite,
      modifier = Modifier.size(15.dp),
    )
    Spacer(Modifier.width(4.dp))
    Text(
      text = streakDays.toString(),
      fontFamily = JetBrainsMonoFamily,
      fontWeight = FontWeight.Medium,
      fontSize = 12.sp,
      color = OmoideWhite,
    )
  }
}

@Immutable
enum class OmoideTopTab {
  HOME,
  CALENDAR,
  PROFILE,
}

@Composable
fun FloatingBottomDock(
  activeTab: OmoideTopTab,
  hasPendingTrashBadge: Boolean,
  onSelectTab: (OmoideTopTab) -> Unit,
  modifier: Modifier = Modifier,
) {
  FrostedGlassPill(
    modifier = modifier.height(54.dp),
    shape = RoundedCornerShape(27.dp),
  ) {
    Row(
      modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
      horizontalArrangement = Arrangement.spacedBy(6.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      DockIconItem(
        selected = activeTab == OmoideTopTab.HOME,
        icon = if (activeTab == OmoideTopTab.HOME) Icons.Rounded.Home else Icons.Outlined.Home,
        contentDescription = "Home",
        showDot = false,
        onClick = { onSelectTab(OmoideTopTab.HOME) },
      )
      DockIconItem(
        selected = activeTab == OmoideTopTab.CALENDAR,
        icon = if (activeTab == OmoideTopTab.CALENDAR) Icons.Rounded.CalendarMonth else Icons.Outlined.CalendarMonth,
        contentDescription = "Calendar",
        showDot = false,
        onClick = { onSelectTab(OmoideTopTab.CALENDAR) },
      )
      DockIconItem(
        selected = activeTab == OmoideTopTab.PROFILE,
        icon = if (activeTab == OmoideTopTab.PROFILE) Icons.Rounded.Person else Icons.Outlined.Person,
        contentDescription = "Profile",
        showDot = hasPendingTrashBadge,
        onClick = { onSelectTab(OmoideTopTab.PROFILE) },
      )
    }
  }
}

@Composable
private fun DockIconItem(
  selected: Boolean,
  icon: androidx.compose.ui.graphics.vector.ImageVector,
  contentDescription: String,
  showDot: Boolean,
  onClick: () -> Unit,
) {
  Box(
    modifier = Modifier
      .size(width = 56.dp, height = 42.dp)
      .clip(RoundedCornerShape(21.dp))
      .background(if (selected) OmoideSurfaceElevated else Color.Transparent)
      .clickable(onClick = onClick),
    contentAlignment = Alignment.Center,
  ) {
    Icon(
      imageVector = icon,
      contentDescription = contentDescription,
      tint = if (selected) OmoideWhite else OmoideTextSecondary,
      modifier = Modifier.size(22.dp),
    )
    if (showDot) {
      Box(
        modifier = Modifier
          .align(Alignment.TopEnd)
          .padding(top = 7.dp, end = 12.dp)
          .size(6.dp)
          .clip(CircleShape)
          .background(OmoideWhite),
      )
    }
  }
}
