// GameResultPoster.kt
// F3 — the result as one shareable picture: total points, how many rounds were right,
// the "Rekor baru!" badge when it applies, saved to the gallery and handed to the chooser.

package com.mochyy.mochymusic.ui.screens.game

import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Shader
import android.os.Build
import android.provider.MediaStore

object GameResultPoster {

    /** the poster as one picture, 1080x1350 — tall like the share cards social apps like */
    fun generate(progress: GameProgress, rounds: Int, newRecord: Boolean, best: Int): Bitmap {
        val width = 1080
        val height = 1350
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)

        val background = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                0f, 0f, 0f, height.toFloat(),
                0xFF101826.toInt(), 0xFF060A12.toInt(),
                Shader.TileMode.CLAMP,
            )
        }
        canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), background)

        val white = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFFFFFFFF.toInt() }
        val dim = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xB3FFFFFF.toInt() }
        val accent = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFF7CD4FF.toInt() }

        white.textSize = 52f
        white.textAlign = Paint.Align.CENTER
        canvas.drawText("Mochy — Game Tebak Lagu", width / 2f, 140f, white)

        accent.textSize = 260f
        canvas.drawText(progress.totalPoints.toString(), width / 2f, height * 0.42f, accent)

        dim.textSize = 52f
        canvas.drawText("${progress.correctCount} dari $rounds benar", width / 2f, height * 0.54f, dim)

        if (newRecord) {
            val badge = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFF2E7D32.toInt() }
            val badgeRect = RectF(width * 0.28f, height * 0.60f, width * 0.72f, height * 0.66f)
            canvas.drawRoundRect(badgeRect, 40f, 40f, badge)
            white.textSize = 44f
            canvas.drawText("Rekor baru!", width / 2f, height * 0.645f, white)
        }

        dim.textSize = 40f
        canvas.drawText("Skor tertinggi: ${maxOf(best, progress.totalPoints)}", width / 2f, height - 120f, dim)
        return bitmap
    }

    /** saves the poster to the gallery and opens the share sheet; false when it could not */
    fun saveAndShare(context: Context, bitmap: Bitmap): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) return false
        return try {
            val values = ContentValues().apply {
                put(MediaStore.Images.Media.DISPLAY_NAME, "mochy-tebak-lagu-${System.currentTimeMillis()}.png")
                put(MediaStore.Images.Media.MIME_TYPE, "image/png")
                put(MediaStore.Images.Media.RELATIVE_PATH, "Pictures/Mochy")
            }
            val uri = context.contentResolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
                ?: return false
            context.contentResolver.openOutputStream(uri)?.use { out ->
                bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
            }
            val share = Intent(Intent.ACTION_SEND).apply {
                type = "image/png"
                putExtra(Intent.EXTRA_STREAM, uri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            context.startActivity(Intent.createChooser(share, null).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            })
            true
        } catch (e: Exception) {
            false
        }
    }
}
