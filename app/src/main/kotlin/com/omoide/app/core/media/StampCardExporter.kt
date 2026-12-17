package com.omoide.app.core.media

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.ImageDecoder
import android.graphics.Paint
import android.graphics.Path
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Typeface
import android.net.Uri
import android.os.Build
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import androidx.core.content.res.ResourcesCompat
import com.omoide.app.R
import com.omoide.app.data.model.MediaItem
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.time.format.DateTimeFormatter
import java.util.Locale

object StampCardExporter {

  suspend fun exportAndShareStamp(
    context: Context,
    media: MediaItem,
    locationName: String?,
  ): Intent? = withContext(Dispatchers.IO) {
    val file = exportStampPng(context, media, locationName) ?: return@withContext null
    val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
    Intent(Intent.ACTION_SEND).apply {
      type = "image/png"
      putExtra(Intent.EXTRA_STREAM, uri)
      putExtra(Intent.EXTRA_TEXT, media.stampCaption ?: "Omoide Memory • ${media.date}")
      addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
  }

  private fun exportStampPng(
    context: Context,
    media: MediaItem,
    locationName: String?,
  ): File? {
    val srcBitmap = loadBitmap(context, Uri.parse(media.uri)) ?: return null
    val w = 1080
    val h = 1350
    val outBmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(outBmp)

    // Pure black editorial background
    canvas.drawColor(0xFF000000.toInt())

    val sansTypeface = ResourcesCompat.getFont(context, R.font.plus_jakarta_sans) ?: Typeface.SANS_SERIF
    val handTypeface = ResourcesCompat.getFont(context, R.font.caveat) ?: Typeface.SERIF
    val monoTypeface = ResourcesCompat.getFont(context, R.font.jetbrains_mono) ?: Typeface.MONOSPACE

    // Header with Omoide logo
    val logoDrawable = ContextCompat.getDrawable(context, R.drawable.ic_omoide_logo)
    logoDrawable?.setBounds(88, 84, 144, 140)
    logoDrawable?.draw(canvas)

    val headerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = 0xFFF5F5F7.toInt()
      textSize = 44f
      typeface = Typeface.create(sansTypeface, Typeface.BOLD)
      letterSpacing = 0.08f
    }
    canvas.drawText("OMOIDE  •  YOUR MUSEUM", 168f, 128f, headerPaint)

    // Stamp body
    val stampLeft = 120f
    val stampTop = 210f
    val stampW = 840f
    val stampH = 880f

    canvas.save()
    canvas.rotate(-1.8f, stampLeft + stampW / 2f, stampTop + stampH / 2f)

    val stampPath = buildStampPath(stampLeft, stampTop, stampW, stampH, teeth = 11)
    val paperPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = 0xFFFFFFFF.toInt()
      setShadowLayer(28f, 0f, 18f, Color.argb(180, 0, 0, 0))
    }
    canvas.drawPath(stampPath, paperPaint)

    val inset = 36f
    val photoRect = RectF(
      stampLeft + inset,
      stampTop + inset,
      stampLeft + stampW - inset,
      stampTop + stampH - inset,
    )
    canvas.save()
    val clipPath = Path().apply { addRoundRect(photoRect, 12f, 12f, Path.Direction.CW) }
    canvas.clipPath(clipPath)
    drawCenterCropBitmap(canvas, srcBitmap, photoRect)
    canvas.restore()

    // Handwritten caption inside bottom of stamp
    if (!media.stampCaption.isNullOrBlank()) {
      val captionPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = 0xFFF5F5F7.toInt()
        textSize = 68f
        typeface = Typeface.create(handTypeface, Typeface.BOLD)
        setShadowLayer(10f, 2f, 3f, Color.argb(230, 0, 0, 0))
      }
      canvas.drawText(media.stampCaption, photoRect.left + 28f, photoRect.bottom - 34f, captionPaint)
    }
    canvas.restore()

    // Footer metadata
    val dateFmt = DateTimeFormatter.ofPattern("MMM d, yyyy", Locale.getDefault())
    val footerText = buildList {
      locationName?.takeIf { it.isNotBlank() }?.let { add(it.uppercase(Locale.getDefault())) }
      add(media.date.format(dateFmt).uppercase(Locale.getDefault()))
    }.joinToString("   •   ")

    val footerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = 0xFF9898A0.toInt()
      textSize = 32f
      typeface = monoTypeface
      textAlign = Paint.Align.CENTER
    }
    canvas.drawText(footerText, w / 2f, 1218f, footerPaint)

    srcBitmap.recycle()
    val cacheDir = File(context.cacheDir, "shared_stamps").apply { mkdirs() }
    val outFile = File(cacheDir, "omoide_stamp_${media.date}.png")
    FileOutputStream(outFile).use { out ->
      outBmp.compress(Bitmap.CompressFormat.PNG, 95, out)
    }
    outBmp.recycle()
    return outFile
  }

  private fun loadBitmap(context: Context, uri: Uri): Bitmap? = runCatching {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
      val src = ImageDecoder.createSource(context.contentResolver, uri)
      ImageDecoder.decodeBitmap(src) { decoder, info, _ ->
        decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
        val maxDim = 1200
        val w = info.size.width
        val h = info.size.height
        if (w > maxDim || h > maxDim) {
          val scale = maxDim.toFloat() / maxOf(w, h)
          decoder.setTargetSize((w * scale).toInt().coerceAtLeast(1), (h * scale).toInt().coerceAtLeast(1))
        }
      }
    } else {
      context.contentResolver.openInputStream(uri)?.use { stream ->
        BitmapFactory.decodeStream(stream)
      }
    }
  }.getOrNull()

  private fun drawCenterCropBitmap(canvas: Canvas, bitmap: Bitmap, dest: RectF) {
    val srcRatio = bitmap.width.toFloat() / bitmap.height.coerceAtLeast(1)
    val dstRatio = dest.width() / dest.height()
    val srcRect = if (srcRatio > dstRatio) {
      val newW = (bitmap.height * dstRatio).toInt()
      val left = (bitmap.width - newW) / 2
      Rect(left, 0, left + newW, bitmap.height)
    } else {
      val newH = (bitmap.width / dstRatio).toInt()
      val top = (bitmap.height - newH) / 2
      Rect(0, top, bitmap.width, top + newH)
    }
    canvas.drawBitmap(bitmap, srcRect, dest, Paint(Paint.FILTER_BITMAP_FLAG))
  }

  private fun buildStampPath(x: Float, y: Float, w: Float, h: Float, teeth: Int): Path {
    val margin = w * 0.06f
    val span = w - 2f * margin
    val pitch = span / teeth
    val r = pitch * 0.34f
    val land = (pitch - 2f * r) * 0.5f

    return Path().apply {
      moveTo(x, y)
      lineTo(x + margin, y)
      for (i in 0 until teeth) {
        val sx = x + margin + i * pitch + land
        lineTo(sx, y)
        arcTo(RectF(sx, y - r, sx + 2f * r, y + r), 180f, -180f, false)
      }
      lineTo(x + w, y)

      val spanY = h - 2f * margin
      val pitchY = spanY / teeth
      val rY = pitchY * 0.34f
      val landY = (pitchY - 2f * rY) * 0.5f
      lineTo(x + w, y + margin)
      for (i in 0 until teeth) {
        val sy = y + margin + i * pitchY + landY
        lineTo(x + w, sy)
        arcTo(RectF(x + w - rY, sy, x + w + rY, sy + 2f * rY), 270f, -180f, false)
      }
      lineTo(x + w, y + h)

      lineTo(x + w - margin, y + h)
      for (i in 0 until teeth) {
        val rx = x + w - margin - i * pitch - land
        lineTo(rx, y + h)
        arcTo(RectF(rx - 2f * r, y + h - r, rx, y + h + r), 0f, -180f, false)
      }
      lineTo(x, y + h)

      lineTo(x, y + h - margin)
      for (i in 0 until teeth) {
        val by = y + h - margin - i * pitchY - landY
        lineTo(x, by)
        arcTo(RectF(x - rY, by - 2f * rY, x + rY, by), 90f, -180f, false)
      }
      close()
    }
  }
}
