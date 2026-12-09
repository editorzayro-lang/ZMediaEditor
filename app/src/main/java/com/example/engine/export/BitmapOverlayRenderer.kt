package com.example.engine.export

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import androidx.core.content.res.ResourcesCompat
import androidx.media3.common.util.UnstableApi
import androidx.media3.effect.BitmapOverlay
import com.example.R
import com.example.domain.model.GraphicTemplateType
import com.example.domain.model.MotionGraphicOverlay
import com.example.domain.model.SubtitleCue
import com.example.domain.model.SubtitleFontChoice
import com.example.domain.model.SubtitleStyleConfig

/**
 * Generates dynamic, time-synced BitmapOverlay instances for Media3 Transformer
 * so styled subtitles (Hindi/English/Hinglish) and motion graphics are genuinely
 * composited into exported MP4 frames.
 */
@UnstableApi
object BitmapOverlayRenderer {

    fun createExportOverlay(
        context: Context,
        width: Int,
        height: Int,
        subtitles: List<SubtitleCue>,
        subtitleStyle: SubtitleStyleConfig,
        graphics: List<MotionGraphicOverlay>,
        burnSubtitles: Boolean,
        burnGraphics: Boolean
    ): BitmapOverlay {
        val typeface = resolveTypeface(context, subtitleStyle.fontChoice)
        val bitmap = Bitmap.createBitmap(width.coerceAtLeast(320), height.coerceAtLeast(180), Bitmap.Config.ARGB_8888)

        return object : BitmapOverlay() {
            override fun getBitmap(presentationTimeUs: Long): Bitmap {
                val timeMs = presentationTimeUs / 1000L
                val canvas = Canvas(bitmap)
                canvas.drawColor(Color.TRANSPARENT, android.graphics.PorterDuff.Mode.CLEAR)

                if (burnGraphics) {
                    graphics
                        .filter { it.isEnabled && timeMs in it.startMs..it.endMs }
                        .forEach { g ->
                            drawMotionGraphic(canvas, width, height, g, timeMs, typeface)
                        }
                }

                if (burnSubtitles) {
                    val activeCue = subtitles.firstOrNull {
                        it.isEnabled && timeMs in (it.startMs + subtitleStyle.timingOffsetMs)..(it.endMs + subtitleStyle.timingOffsetMs)
                    }
                    if (activeCue != null) {
                        drawSubtitleCue(canvas, width, height, activeCue, subtitleStyle, timeMs, typeface)
                    }
                }

                return bitmap
            }
        }
    }

    private fun resolveTypeface(context: Context, choice: SubtitleFontChoice): Typeface {
        val resId = when (choice) {
            SubtitleFontChoice.SPACE_GROTESK -> R.font.space_grotesk
            SubtitleFontChoice.PLUS_JAKARTA -> R.font.plus_jakarta_sans
            SubtitleFontChoice.NOTO_DEVANAGARI -> R.font.noto_sans_devanagari
            SubtitleFontChoice.JETBRAINS_MONO -> R.font.jetbrains_mono
        }
        return try {
            ResourcesCompat.getFont(context, resId) ?: Typeface.DEFAULT_BOLD
        } catch (_: Throwable) {
            Typeface.DEFAULT_BOLD
        }
    }

    private fun drawSubtitleCue(
        canvas: Canvas,
        w: Int,
        h: Int,
        cue: SubtitleCue,
        style: SubtitleStyleConfig,
        timeMs: Long,
        typeface: Typeface
    ) {
        val scaleFactor = w / 720f
        val textSizePx = (style.fontSizeSp * 1.4f * scaleFactor).coerceIn(20f, 96f)
        val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            this.typeface = typeface
            textSize = textSizePx
            textAlign = Paint.Align.CENTER
            isFakeBoldText = true
        }
        val outlinePaint = Paint(textPaint).apply {
            this.style = Paint.Style.STROKE
            strokeWidth = style.outlineWidth * scaleFactor
            color = style.outlineColorHex.toInt()
        }

        val yCenter = h * style.verticalPositionFraction
        val displayText = if (style.showSpeakerLabels && !cue.speakerLabel.isNullOrBlank()) {
            "${cue.speakerLabel}: ${cue.text}"
        } else {
            cue.text
        }

        val textWidth = textPaint.measureText(displayText).coerceAtMost(w * 0.88f)
        val platePaddingX = 24f * scaleFactor
        val platePaddingY = 14f * scaleFactor
        val rect = RectF(
            w / 2f - textWidth / 2f - platePaddingX,
            yCenter - textSizePx - platePaddingY * 0.5f,
            w / 2f + textWidth / 2f + platePaddingX,
            yCenter + platePaddingY
        )

        if (style.backgroundPlateAlpha > 0.02f) {
            val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.argb((style.backgroundPlateAlpha * 255).toInt(), 9, 11, 16)
            }
            canvas.drawRoundRect(rect, 14f * scaleFactor, 14f * scaleFactor, bgPaint)
        }

        if (style.useGradientText) {
            textPaint.shader = LinearGradient(
                rect.left, yCenter - textSizePx, rect.right, yCenter,
                style.primaryColorHex.toInt(),
                style.gradientEndColorHex.toInt(),
                Shader.TileMode.CLAMP
            )
        } else {
            textPaint.shader = null
            val activeWord = cue.words.firstOrNull { timeMs in it.startMs..it.endMs }
            textPaint.color = if (activeWord != null) style.highlightColorHex.toInt() else style.primaryColorHex.toInt()
        }

        if (style.outlineWidth > 0f) {
            canvas.drawText(displayText, w / 2f, yCenter, outlinePaint)
        }
        canvas.drawText(displayText, w / 2f, yCenter, textPaint)
    }

    private fun drawMotionGraphic(
        canvas: Canvas,
        w: Int,
        h: Int,
        g: MotionGraphicOverlay,
        timeMs: Long,
        typeface: Typeface
    ) {
        val scaleFactor = (w / 720f) * g.scale
        val cx = w * g.xFraction
        val cy = h * g.yFraction
        val progress = ((timeMs - g.startMs).toFloat() / (g.endMs - g.startMs).coerceAtLeast(1L)).coerceIn(0f, 1f)
        val alpha = (g.opacity * 255 * if (progress < 0.15f) progress / 0.15f else 1f).toInt().coerceIn(0, 255)
        val accent = g.accentColorHex.toInt()

        canvas.save()
        canvas.rotate(g.rotationDeg, cx, cy)

        val cardPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb((alpha * 0.85f).toInt(), 17, 21, 30)
        }
        val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 3f * scaleFactor
            color = Color.argb(alpha, Color.red(accent), Color.green(accent), Color.blue(accent))
        }
        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            this.typeface = typeface
            color = Color.argb(alpha, 243, 246, 252)
            textSize = 26f * scaleFactor
            isFakeBoldText = true
            textAlign = Paint.Align.CENTER
        }
        val subPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            this.typeface = typeface
            color = Color.argb(alpha, Color.red(accent), Color.green(accent), Color.blue(accent))
            textSize = 17f * scaleFactor
            textAlign = Paint.Align.CENTER
        }

        when (g.template) {
            GraphicTemplateType.PROGRESS_BAR -> {
                val barPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = accent
                }
                canvas.drawRect(0f, h - 8f * scaleFactor, w * progress, h.toFloat(), barPaint)
            }
            GraphicTemplateType.HIGHLIGHT_CIRCLE -> {
                canvas.drawCircle(cx, cy, 70f * scaleFactor, borderPaint)
            }
            else -> {
                val boxW = (340f * scaleFactor).coerceAtMost(w * 0.84f)
                val boxH = 82f * scaleFactor
                val rect = RectF(cx - boxW / 2f, cy - boxH / 2f, cx + boxW / 2f, cy + boxH / 2f)
                canvas.drawRoundRect(rect, 16f * scaleFactor, 16f * scaleFactor, cardPaint)
                canvas.drawRoundRect(rect, 16f * scaleFactor, 16f * scaleFactor, borderPaint)
                canvas.drawText(g.titleText, cx, cy - 4f * scaleFactor, titlePaint)
                if (g.subtitleText.isNotBlank()) {
                    canvas.drawText(g.subtitleText, cx, cy + 22f * scaleFactor, subPaint)
                }
            }
        }
        canvas.restore()
    }
}
