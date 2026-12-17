package com.omoide.app.data.seed

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RadialGradient
import android.graphics.Shader
import androidx.core.net.toUri
import java.io.File
import java.io.FileOutputStream
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

/**
 * Generates crisp editorial sample artwork into app filesDir so first-time users
 * immediately see the Omoide postage-stamp museum and Todays Board aesthetic even on an
 * empty emulator without preloaded photos.
 */
object SampleArtGenerator {

  enum class ArtPreset(
    val fileName: String,
    val bgTop: Int,
    val bgBottom: Int,
    val accentA: Int,
    val accentB: Int,
    val motif: Motif,
  ) {
    BEANIE_PORTRAIT("sample_beanie.png", 0xFF33261E.toInt(), 0xFF141112.toInt(), 0xFFD94B2B.toInt(), 0xFF284D7B.toInt(), Motif.BEANIE),
    BEACH_FRIENDS("sample_beach.png", 0xFF2386C4.toInt(), 0xFF0E4A5C.toInt(), 0xFFE94E66.toInt(), 0xFFF3BA4F.toInt(), Motif.FRIENDS),
    GRILLS_CLOSEUP("sample_grills.png", 0xFF5A2729.toInt(), 0xFF1A0F10.toInt(), 0xFFE29587.toInt(), 0xFFDDE3EA.toInt(), Motif.FLASH_PORTRAIT),
    NIGHT_DATE("sample_date.png", 0xFF1E222E.toInt(), 0xFF0B0C10.toInt(), 0xFFEB9B47.toInt(), 0xFF5E7CE2.toInt(), Motif.CITY_LIGHTS),
    REUNION_BOOTH("sample_reunion.png", 0xFF3A1C16.toInt(), 0xFF120C0C.toInt(), 0xFFF06038.toInt(), 0xFFF8D08B.toInt(), Motif.POLAROID_DUO),
    CROISSANT_CAFE("sample_croissant.png", 0xFF5B4327.toInt(), 0xFF23180E.toInt(), 0xFFD89A48.toInt(), 0xFFF5E6C8.toInt(), Motif.CAFE_MORNING),
    NIGHT_EVENTS("sample_events.png", 0xFF1F2A56.toInt(), 0xFF0C0F1D.toInt(), 0xFF6B8AFF.toInt(), 0xFFFF6E6E.toInt(), Motif.STAGE_GLOW),
    MIDNIGHT_HANGOUT("sample_night15.png", 0xFF191D24.toInt(), 0xFF0A0A0E.toInt(), 0xFFF2B66D.toInt(), 0xFF7B8FA1.toInt(), Motif.CITY_LIGHTS),
    STUDY_DESK("sample_study.png", 0xFF3E352D.toInt(), 0xFF181412.toInt(), 0xFFEDD2A4.toInt(), 0xFF8FB8B2.toInt(), Motif.CAFE_MORNING),
    DINNER_CANDLE("sample_dinner.png", 0xFF422A1B.toInt(), 0xFF140D09.toInt(), 0xFFFF9843.toInt(), 0xFF8AC47A.toInt(), Motif.CANDLE_TABLE),
    FASHION_RUNWAY("sample_fashion.png", 0xFF452437.toInt(), 0xFF150E17.toInt(), 0xFFFF5E7E.toInt(), 0xFFA4C8FF.toInt(), Motif.STAGE_GLOW),
    SUNSET_DRESS("sample_dress.png", 0xFF4E3629.toInt(), 0xFF1E1410.toInt(), 0xFFE3A66F.toInt(), 0xFFE8DED1.toInt(), Motif.FLASH_PORTRAIT),
  }

  enum class Motif {
    BEANIE,
    FRIENDS,
    FLASH_PORTRAIT,
    CITY_LIGHTS,
    POLAROID_DUO,
    CAFE_MORNING,
    STAGE_GLOW,
    CANDLE_TABLE,
  }

  fun ensureGenerated(context: Context, preset: ArtPreset): String {
    val dir = File(context.filesDir, "sample_memories").apply { mkdirs() }
    val target = File(dir, preset.fileName)
    if (target.exists() && target.length() > 1024L) {
      return target.toUri().toString()
    }

    val width = 540
    val height = 540
    val bmp = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bmp)

    // Atmospheric backdrop gradient
    val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      shader = LinearGradient(
        0f, 0f, width.toFloat(), height.toFloat(),
        preset.bgTop, preset.bgBottom, Shader.TileMode.CLAMP,
      )
    }
    canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), bgPaint)

    // Warm radial highlight
    val glowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      shader = RadialGradient(
        width * 0.38f, height * 0.34f, width * 0.65f,
        intArrayOf(
          Color.argb(120, Color.red(preset.accentA), Color.green(preset.accentA), Color.blue(preset.accentA)),
          Color.TRANSPARENT,
        ),
        null,
        Shader.TileMode.CLAMP,
      )
    }
    canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), glowPaint)

    // Motif shapes so each sample tile looks distinct and photogenic
    val motifPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    when (preset.motif) {
      Motif.BEANIE -> {
        // Stylized knit beanie + portrait silhouette matching reference Day 26
        motifPaint.color = 0xFFD9C3B0.toInt()
        canvas.drawCircle(width * 0.5f, height * 0.66f, 118f, motifPaint)
        motifPaint.color = preset.accentB
        canvas.drawArc(width * 0.25f, height * 0.14f, width * 0.75f, height * 0.66f, 180f, 180f, true, motifPaint)
        motifPaint.color = preset.accentA
        canvas.drawRoundRect(width * 0.23f, height * 0.34f, width * 0.77f, height * 0.43f, 24f, 24f, motifPaint)
        motifPaint.color = 0xFFF4EFE6.toInt()
        canvas.drawRoundRect(width * 0.23f, height * 0.42f, width * 0.77f, height * 0.48f, 18f, 18f, motifPaint)
        motifPaint.color = 0xFF1A1618.toInt()
        canvas.drawOval(width * 0.37f, height * 0.56f, width * 0.46f, height * 0.62f, motifPaint)
        canvas.drawOval(width * 0.54f, height * 0.56f, width * 0.63f, height * 0.62f, motifPaint)
      }
      Motif.FRIENDS -> {
        // Sunny sky + shoreline + vivid silhouettes
        motifPaint.color = 0xFF42A8E8.toInt()
        canvas.drawRect(0f, 0f, width.toFloat(), height * 0.52f, motifPaint)
        motifPaint.color = preset.accentB
        canvas.drawCircle(width * 0.8f, height * 0.18f, 44f, motifPaint)
        motifPaint.color = preset.accentA
        canvas.drawCircle(width * 0.54f, height * 0.54f, 64f, motifPaint)
        canvas.drawRoundRect(width * 0.38f, height * 0.60f, width * 0.70f, height.toFloat(), 48f, 48f, motifPaint)
        motifPaint.color = 0xFF1B3A4B.toInt()
        canvas.drawCircle(width * 0.26f, height * 0.58f, 42f, motifPaint)
      }
      Motif.CITY_LIGHTS -> {
        val rng = Random(preset.ordinal * 31 + 7)
        for (i in 0 until 26) {
          val cx = rng.nextFloat() * width
          val cy = rng.nextFloat() * height
          val r = 10f + rng.nextFloat() * 38f
          val col = if (i % 2 == 0) preset.accentA else preset.accentB
          motifPaint.color = Color.argb(65 + rng.nextInt(95), Color.red(col), Color.green(col), Color.blue(col))
          canvas.drawCircle(cx, cy, r, motifPaint)
        }
      }
      Motif.CAFE_MORNING -> {
        // Warm tabletop plate & golden croissant crescent
        motifPaint.color = 0xFFEFE6D6.toInt()
        canvas.drawCircle(width * 0.5f, height * 0.54f, 165f, motifPaint)
        motifPaint.color = preset.accentA
        val arcPath = Path().apply {
          addOval(width * 0.28f, height * 0.38f, width * 0.72f, height * 0.68f, Path.Direction.CW)
        }
        canvas.drawPath(arcPath, motifPaint)
        motifPaint.color = 0xFF3A2414.toInt()
        canvas.drawCircle(width * 0.78f, height * 0.22f, 48f, motifPaint)
      }
      Motif.STAGE_GLOW -> {
        for (i in 0 until 5) {
          val angle = -0.5 + i * 0.25
          val x2 = (width * 0.5f + sin(angle) * 420f).toFloat()
          val y2 = (height * 0.85f - cos(angle) * 420f).toFloat()
          motifPaint.color = Color.argb(55, Color.red(preset.accentA), Color.green(preset.accentA), Color.blue(preset.accentA))
          motifPaint.strokeWidth = 54f
          canvas.drawLine(width * 0.5f, height.toFloat(), x2, y2, motifPaint)
        }
        motifPaint.strokeWidth = 0f
        motifPaint.color = 0xCC11131A.toInt()
        canvas.drawCircle(width * 0.5f, height * 0.62f, 70f, motifPaint)
      }
      Motif.CANDLE_TABLE -> {
        motifPaint.color = 0xFF734B2D.toInt()
        canvas.drawRoundRect(width * 0.14f, height * 0.44f, width * 0.86f, height * 0.84f, 36f, 36f, motifPaint)
        motifPaint.color = preset.accentB
        canvas.drawCircle(width * 0.36f, height * 0.60f, 52f, motifPaint)
        motifPaint.color = preset.accentA
        canvas.drawCircle(width * 0.64f, height * 0.56f, 48f, motifPaint)
        motifPaint.color = 0xFFFFE4A1.toInt()
        canvas.drawCircle(width * 0.50f, height * 0.30f, 18f, motifPaint)
      }
      Motif.POLAROID_DUO -> {
        motifPaint.color = 0x55FFFFFF
        canvas.drawRoundRect(width * 0.16f, height * 0.20f, width * 0.58f, height * 0.72f, 22f, 22f, motifPaint)
        canvas.drawRoundRect(width * 0.44f, height * 0.26f, width * 0.84f, height * 0.78f, 22f, 22f, motifPaint)
        motifPaint.color = preset.accentA
        canvas.drawCircle(width * 0.37f, height * 0.45f, 58f, motifPaint)
        motifPaint.color = preset.accentB
        canvas.drawCircle(width * 0.64f, height * 0.50f, 54f, motifPaint)
      }
      Motif.FLASH_PORTRAIT -> {
        motifPaint.color = preset.accentA
        canvas.drawCircle(width * 0.5f, height * 0.48f, 130f, motifPaint)
        motifPaint.color = preset.accentB
        canvas.drawRoundRect(width * 0.28f, height * 0.48f, width * 0.72f, height * 0.62f, 28f, 28f, motifPaint)
      }
    }

    // Subtle film-grain vignette for analog editorial warmth
    val vignette = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      shader = RadialGradient(
        width / 2f, height / 2f, width * 0.68f,
        intArrayOf(Color.TRANSPARENT, Color.argb(115, 6, 6, 8)),
        floatArrayOf(0.55f, 1f),
        Shader.TileMode.CLAMP,
      )
    }
    canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), vignette)

    FileOutputStream(target).use { out ->
      bmp.compress(Bitmap.CompressFormat.PNG, 92, out)
    }
    bmp.recycle()
    return target.toUri().toString()
  }
}
