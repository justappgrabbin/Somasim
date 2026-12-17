package com.example.engine

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.net.Uri
import androidx.core.content.FileProvider
import com.example.model.MotionStyle
import com.example.model.PhotoFilterStyle
import com.example.model.RpgActionType
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

object ProceduralPhotoRenderer {

    suspend fun loadDownsampledBackdrop(context: Context, uri: Uri): Bitmap? = withContext(Dispatchers.IO) {
        runCatching {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            context.contentResolver.openInputStream(uri)?.use {
                BitmapFactory.decodeStream(it, null, bounds)
            }
            var sample = 1
            while (bounds.outWidth / sample > 1024 || bounds.outHeight / sample > 1024) {
                sample *= 2
            }
            val opts = BitmapFactory.Options().apply { inSampleSize = sample }
            context.contentResolver.openInputStream(uri)?.use {
                BitmapFactory.decodeStream(it, null, opts)
            }
        }.getOrNull()
    }

    suspend fun renderProceduralScenePhoto(
        tick: Int,
        progress: Float,
        motionStyle: MotionStyle,
        actionType: RpgActionType,
        filter: PhotoFilterStyle,
        tripleTag: String,
        backdrop: Bitmap?
    ): Bitmap = withContext(Dispatchers.Default) {
        val width = 960
        val height = 640
        val out = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(out)

        val (bgTop, bgBottom, accentHex, gridHex) = when (filter) {
            PhotoFilterStyle.PLOTTER_1973 -> listOf("#07130D", "#0E291A", "#34D399", "#1E5238")
            PhotoFilterStyle.NOIR_MANOR -> listOf("#090B10", "#1C2029", "#FB7185", "#363D4E")
            PhotoFilterStyle.SIMS_WIREFRAME -> listOf("#0B101B", "#13213B", "#38BDF8", "#2B4A73")
            PhotoFilterStyle.WARM_RPG -> listOf("#1B120B", "#362013", "#FBBF24", "#5C3A21")
        }

        // 1. Background gradient
        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                0f, 0f, 0f, height.toFloat(),
                Color.parseColor(bgTop),
                Color.parseColor(bgBottom),
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), bgPaint)

        // 2. Optional user-picked backdrop blended seamlessly
        if (backdrop != null) {
            val destRect = RectF(0f, 0f, width.toFloat(), height - 96f)
            val bmpPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { alpha = 105 }
            canvas.drawBitmap(backdrop, null, destRect, bmpPaint)
            val tintPaint = Paint().apply {
                color = Color.parseColor(bgTop)
                alpha = 135
            }
            canvas.drawRect(destRect, tintPaint)
        }

        val accentColor = Color.parseColor(accentHex)
        val gridColor = Color.parseColor(gridHex)

        // 3. Perspective floor grid
        val gridPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = gridColor
            strokeWidth = 2f
            style = Paint.Style.STROKE
        }
        val horizonY = height * 0.30f
        canvas.drawLine(0f, horizonY, width.toFloat(), horizonY, gridPaint)
        for (i in 1..6) {
            val t = i / 6f
            val y = horizonY + (height - 96f - horizonY) * (t * t * 0.35f + t * 0.65f)
            canvas.drawLine(0f, y, width.toFloat(), y, gridPaint)
        }
        for (i in 0..8) {
            val tx = width * (0.1f + 0.8f * (i / 8f))
            val bx = width * (-0.15f + 1.3f * (i / 8f))
            canvas.drawLine(tx, horizonY, bx, height - 96f, gridPaint)
        }

        // 4. Manor furniture (Table + Armchair)
        val furnitureFill = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(180, 22, 32, 52)
            style = Paint.Style.FILL
        }
        val furnitureStroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = accentColor
            alpha = 180
            strokeWidth = 3f
            style = Paint.Style.STROKE
        }
        val tableRect = RectF(width * 0.38f, height * 0.50f, width * 0.55f, height * 0.63f)
        canvas.drawRoundRect(tableRect, 14f, 14f, furnitureFill)
        canvas.drawRoundRect(tableRect, 14f, 14f, furnitureStroke)

        val sofaRect = RectF(width * 0.72f, height * 0.43f, width * 0.90f, height * 0.64f)
        canvas.drawRoundRect(sofaRect, 16f, 16f, furnitureFill)
        canvas.drawRoundRect(sofaRect, 16f, 16f, furnitureStroke)

        // 5. NPC (Lady Evelina) standing near sofa
        drawMeshCharacterOnBitmap(
            canvas = canvas,
            x = width * 0.64f,
            groundY = height * 0.54f,
            phase = tick * 0.9f,
            leanDeg = 2f,
            sitBlend = 0f,
            primaryColor = Color.parseColor("#A78BFA"),
            outlineColor = Color.WHITE
        )

        // 6. Hero SIMS Articulated Mesh
        val walkT = (progress / 0.75f).coerceIn(0f, 1f)
        val sitBlend = if (actionType == RpgActionType.SIT_REFLECT) {
            ((progress - 0.7f) / 0.2f).coerceIn(0f, 1f)
        } else {
            0f
        }
        val heroX = width * (0.18f + 0.54f * walkT)
        val heroY = height * (0.72f - 0.14f * sin(walkT * PI).toFloat())
        drawMeshCharacterOnBitmap(
            canvas = canvas,
            x = heroX,
            groundY = heroY,
            phase = progress * 16f * motionStyle.cadenceMultiplier,
            leanDeg = motionStyle.torsoLeanDeg,
            sitBlend = sitBlend,
            primaryColor = accentColor,
            outlineColor = Color.WHITE
        )

        // 7. Scanlines for 1973 Plotter aesthetic
        if (filter == PhotoFilterStyle.PLOTTER_1973) {
            val scanPaint = Paint().apply {
                color = Color.argb(35, 0, 0, 0)
                strokeWidth = 2f
            }
            var y = 0f
            while (y < height - 96f) {
                canvas.drawLine(0f, y, width.toFloat(), y, scanPaint)
                y += 6f
            }
        }

        // 8. Bottom Manuscript / Polaroid Footer Strip
        val footerPaint = Paint().apply { color = Color.parseColor("#080D16") }
        canvas.drawRect(0f, height - 96f, width.toFloat(), height.toFloat(), footerPaint)

        val borderPaint = Paint().apply {
            color = accentColor
            strokeWidth = 3f
        }
        canvas.drawLine(0f, height - 96f, width.toFloat(), height - 96f, borderPaint)

        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 26f
            typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
        }
        val metaPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = accentColor
            textSize = 20f
            typeface = Typeface.MONOSPACE
        }
        canvas.drawText("TR183×SIMS FRAME #${tick.toString().padStart(2, '0')} · ${motionStyle.label.uppercase()}", 28f, height - 54f, titlePaint)
        canvas.drawText("$tripleTag · ${actionType.fsmLabel}", 28f, height - 22f, metaPaint)

        out
    }

    private fun drawMeshCharacterOnBitmap(
        canvas: Canvas,
        x: Float,
        groundY: Float,
        phase: Float,
        leanDeg: Float,
        sitBlend: Float,
        primaryColor: Int,
        outlineColor: Int
    ) {
        val ringPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#34D399")
            style = Paint.Style.STROKE
            strokeWidth = 4f
        }
        canvas.drawOval(RectF(x - 36f, groundY - 12f, x + 36f, groundY + 12f), ringPaint)

        val leanRad = leanDeg * PI.toFloat() / 180f
        val stride = sin(phase) * (1f - sitBlend)
        val bob = abs(sin(phase)) * 8f * (1f - sitBlend)

        val footY = groundY - sitBlend * 22f
        val pelvisY = footY - (108f - sitBlend * 40f) - bob
        val shoulderX = x + sin(leanRad) * 80f
        val shoulderY = pelvisY - cos(leanRad) * 80f
        val headX = shoulderX + sin(leanRad) * 24f
        val headY = shoulderY - 34f

        val limbPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = primaryColor
            strokeWidth = 14f
            strokeCap = Paint.Cap.ROUND
        }
        val secondaryPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = outlineColor
            alpha = 215
            strokeWidth = 12f
            strokeCap = Paint.Cap.ROUND
        }

        // Legs
        canvas.drawLine(x, pelvisY, x - 18f + stride * 32f, footY, limbPaint)
        canvas.drawLine(x, pelvisY, x + 18f - stride * 32f, footY, secondaryPaint)
        // Torso
        val torsoPaint = Paint(limbPaint).apply { strokeWidth = 18f }
        canvas.drawLine(x, pelvisY, shoulderX, shoulderY, torsoPaint)
        // Arms
        canvas.drawLine(shoulderX, shoulderY, shoulderX - 24f - stride * 26f, shoulderY + 54f, secondaryPaint)
        canvas.drawLine(shoulderX, shoulderY, shoulderX + 24f + stride * 26f, shoulderY + 54f, limbPaint)
        // Head
        val headFill = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = primaryColor }
        val headStroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = outlineColor
            style = Paint.Style.STROKE
            strokeWidth = 4f
        }
        canvas.drawCircle(headX, headY, 22f, headFill)
        canvas.drawCircle(headX, headY, 22f, headStroke)
    }

    fun sharePhoto(context: Context, bitmap: Bitmap, title: String) {
        val dir = File(context.cacheDir, "rpg_photos").apply { mkdirs() }
        val file = File(dir, "tr183_sims_${System.currentTimeMillis()}.png")
        FileOutputStream(file).use { out ->
            bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
        }
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "image/png"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, title)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(intent, "Share Procedural RPG Photo"))
    }
}
