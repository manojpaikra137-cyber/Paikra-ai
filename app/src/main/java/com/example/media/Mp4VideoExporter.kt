package com.example.media

import android.content.ContentValues
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Typeface
import android.media.Image
import android.media.MediaCodec
import android.media.MediaCodecInfo
import android.media.MediaFormat
import android.media.MediaMuxer
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import android.util.Log
import com.example.R
import com.example.ai.MotionEffect
import com.example.data.local.SceneEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileInputStream
import kotlin.coroutines.coroutineContext

private const val TAG = "Mp4VideoExporter"
private const val VIDEO_WIDTH = 1280
private const val VIDEO_HEIGHT = 720
private const val FPS = 24
private const val BIT_RATE = 4_000_000
private const val WATERMARK_TEXT = "Paikra Ai"
private const val WATERMARK_ALPHA = 77 // 30% opacity (0.30 * 255)
private const val WATERMARK_TEXT_SIZE_PX = 24f
private const val LOGO_SIZE_PX = 76
private const val LOGO_MARGIN_RIGHT_PX = 28f
private const val LOGO_MARGIN_TOP_PX = 24f

object Mp4VideoExporter {

    suspend fun exportScenesToMp4(
        context: Context,
        scenes: List<SceneEntity>,
        showSubtitles: Boolean,
        outputFile: File,
        timedCuesBySceneId: Map<Long, List<TimedSubtitleCue>> = emptyMap(),
        onProgress: (Float) -> Unit
    ): File = withContext(Dispatchers.Default) {
        require(scenes.isNotEmpty()) { "At least one scene is required to export MP4." }
        val framedScenes = scenes.filter { !it.frameImagePath.isNullOrBlank() && File(it.frameImagePath).exists() }
        require(framedScenes.size == scenes.size) {
            "All scenes must have a generated or selected image frame before exporting MP4."
        }

        outputFile.parentFile?.mkdirs()
        if (outputFile.exists()) outputFile.delete()

        val format = MediaFormat.createVideoFormat(MediaFormat.MIMETYPE_VIDEO_AVC, VIDEO_WIDTH, VIDEO_HEIGHT).apply {
            setInteger(MediaFormat.KEY_COLOR_FORMAT, MediaCodecInfo.CodecCapabilities.COLOR_FormatYUV420Flexible)
            setInteger(MediaFormat.KEY_BIT_RATE, BIT_RATE)
            setInteger(MediaFormat.KEY_FRAME_RATE, FPS)
            setInteger(MediaFormat.KEY_I_FRAME_INTERVAL, 1)
        }

        val codec = MediaCodec.createEncoderByType(MediaFormat.MIMETYPE_VIDEO_AVC)
        codec.configure(format, null, null, MediaCodec.CONFIGURE_FLAG_ENCODE)
        codec.start()

        val muxer = MediaMuxer(outputFile.absolutePath, MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4)
        var trackIndex = -1
        var muxerStarted = false

        val totalFrames = scenes.sumOf { (it.durationSeconds.coerceIn(2, 12) * FPS) }
        var globalFrameIndex = 0
        val argbPixels = IntArray(VIDEO_WIDTH * VIDEO_HEIGHT)
        val frameBitmap = Bitmap.createBitmap(VIDEO_WIDTH, VIDEO_HEIGHT, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(frameBitmap)
        val logoBadgeBitmap = createCircularLogoBadge(context, LOGO_SIZE_PX)

        val bufferInfo = MediaCodec.BufferInfo()

        try {
            for (scene in scenes) {
                coroutineContext.ensureActive()
                val sourceBmp = decodeScaledBitmap(scene.frameImagePath!!)
                    ?: throw IllegalStateException("Unable to read frame for scene '${scene.title}'.")
                val sceneDurationSec = scene.durationSeconds.coerceIn(2, 12)
                val sceneDurationMs = sceneDurationSec * 1000L
                val sceneFrames = sceneDurationSec * FPS
                val sceneCues = timedCuesBySceneId[scene.id]
                    ?: TimedSubtitleEngine.resolveCuesForScene(scene)
                val motion = runCatching { MotionEffect.valueOf(scene.motionEffect) }.getOrDefault(MotionEffect.ZOOM_IN)

                for (f in 0 until sceneFrames) {
                    coroutineContext.ensureActive()
                    val t = if (sceneFrames <= 1) 0f else f.toFloat() / (sceneFrames - 1).toFloat()
                    val sceneTimeMs = ((f.toLong() * sceneDurationMs) / sceneFrames.coerceAtLeast(1))
                        .coerceIn(0L, (sceneDurationMs - 1L).coerceAtLeast(0L))
                    val activeSubtitle = if (showSubtitles) {
                        TimedSubtitleEngine.activeCueAt(sceneCues, sceneTimeMs)?.text
                            ?.takeIf { it.isNotBlank() }
                            ?: scene.subtitleText
                    } else {
                        ""
                    }
                    renderKenBurnsFrame(
                        canvas = canvas,
                        source = sourceBmp,
                        logoBadge = logoBadgeBitmap,
                        progress = t,
                        motion = motion,
                        subtitle = activeSubtitle
                    )

                    frameBitmap.getPixels(argbPixels, 0, VIDEO_WIDTH, 0, 0, VIDEO_WIDTH, VIDEO_HEIGHT)
                    val ptsUs = (globalFrameIndex * 1_000_000L) / FPS

                    val inputIndex = codec.dequeueInputBuffer(10_000L)
                    if (inputIndex >= 0) {
                        val image = codec.getInputImage(inputIndex)
                        if (image != null) {
                            writeArgbToYuvImage(argbPixels, VIDEO_WIDTH, VIDEO_HEIGHT, image)
                            codec.queueInputBuffer(inputIndex, 0, VIDEO_WIDTH * VIDEO_HEIGHT * 3 / 2, ptsUs, 0)
                        } else {
                            val buf = codec.getInputBuffer(inputIndex)
                            if (buf != null) {
                                buf.clear()
                                writeArgbToYuvBuffer(argbPixels, VIDEO_WIDTH, VIDEO_HEIGHT, buf)
                                codec.queueInputBuffer(inputIndex, 0, VIDEO_WIDTH * VIDEO_HEIGHT * 3 / 2, ptsUs, 0)
                            }
                        }
                    }

                    drainEncoder(codec, bufferInfo, muxer, trackIndex, muxerStarted).let { (newTrack, started) ->
                        trackIndex = newTrack
                        muxerStarted = started
                    }

                    globalFrameIndex++
                    onProgress((globalFrameIndex.toFloat() / totalFrames.toFloat()).coerceIn(0f, 0.96f))
                }
                sourceBmp.recycle()
            }

            // Signal end of stream
            val eosIndex = codec.dequeueInputBuffer(10_000L)
            if (eosIndex >= 0) {
                val ptsUs = (globalFrameIndex * 1_000_000L) / FPS
                codec.queueInputBuffer(eosIndex, 0, 0, ptsUs, MediaCodec.BUFFER_FLAG_END_OF_STREAM)
            }

            // Drain remaining output buffers
            var eosReached = false
            var attempts = 0
            while (!eosReached && attempts < 200) {
                attempts++
                val outIndex = codec.dequeueOutputBuffer(bufferInfo, 10_000L)
                when {
                    outIndex == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED -> {
                        if (!muxerStarted) {
                            trackIndex = muxer.addTrack(codec.outputFormat)
                            muxer.start()
                            muxerStarted = true
                        }
                    }
                    outIndex >= 0 -> {
                        val encodedData = codec.getOutputBuffer(outIndex)
                        if (encodedData != null && (bufferInfo.flags and MediaCodec.BUFFER_FLAG_CODEC_CONFIG) == 0 && bufferInfo.size > 0 && muxerStarted) {
                            encodedData.position(bufferInfo.offset)
                            encodedData.limit(bufferInfo.offset + bufferInfo.size)
                            muxer.writeSampleData(trackIndex, encodedData, bufferInfo)
                        }
                        if ((bufferInfo.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM) != 0) {
                            eosReached = true
                        }
                        codec.releaseOutputBuffer(outIndex, false)
                    }
                }
            }
            onProgress(1f)
            outputFile
        } finally {
            logoBadgeBitmap?.recycle()
            frameBitmap.recycle()
            runCatching { codec.stop() }
            runCatching { codec.release() }
            if (muxerStarted) {
                runCatching { muxer.stop() }
            }
            runCatching { muxer.release() }
        }
    }

    private fun drainEncoder(
        codec: MediaCodec,
        bufferInfo: MediaCodec.BufferInfo,
        muxer: MediaMuxer,
        currentTrackIndex: Int,
        currentMuxerStarted: Boolean
    ): Pair<Int, Boolean> {
        var trackIndex = currentTrackIndex
        var muxerStarted = currentMuxerStarted
        while (true) {
            val outIndex = codec.dequeueOutputBuffer(bufferInfo, 0L)
            if (outIndex == MediaCodec.INFO_TRY_AGAIN_LATER) break
            if (outIndex == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED) {
                if (!muxerStarted) {
                    trackIndex = muxer.addTrack(codec.outputFormat)
                    muxer.start()
                    muxerStarted = true
                }
            } else if (outIndex >= 0) {
                val encodedData = codec.getOutputBuffer(outIndex)
                if (encodedData != null && (bufferInfo.flags and MediaCodec.BUFFER_FLAG_CODEC_CONFIG) == 0 && bufferInfo.size > 0 && muxerStarted) {
                    encodedData.position(bufferInfo.offset)
                    encodedData.limit(bufferInfo.offset + bufferInfo.size)
                    muxer.writeSampleData(trackIndex, encodedData, bufferInfo)
                }
                codec.releaseOutputBuffer(outIndex, false)
            }
        }
        return trackIndex to muxerStarted
    }

    private fun decodeScaledBitmap(path: String): Bitmap? {
        val raw = BitmapFactory.decodeFile(path) ?: return null
        val scale = maxOf(
            VIDEO_WIDTH.toFloat() / raw.width.toFloat(),
            VIDEO_HEIGHT.toFloat() / raw.height.toFloat()
        ) * 1.18f // Extra headroom for smooth Ken Burns pan/zoom
        val targetW = (raw.width * scale).toInt().coerceAtLeast(VIDEO_WIDTH)
        val targetH = (raw.height * scale).toInt().coerceAtLeast(VIDEO_HEIGHT)
        val scaled = Bitmap.createScaledBitmap(raw, targetW, targetH, true)
        if (scaled != raw) raw.recycle()
        return scaled
    }

    private fun createCircularLogoBadge(context: Context, sizePx: Int): Bitmap? {
        val rawLogo = runCatching {
            BitmapFactory.decodeResource(context.resources, R.drawable.img_paikra_logo)
        }.getOrNull() ?: return null

        return try {
            val badge = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
            val badgeCanvas = Canvas(badge)
            val radius = sizePx / 2f
            val borderStroke = 3f

            val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.rgb(9, 13, 22)
            }
            badgeCanvas.drawCircle(radius, radius, radius - 1f, bgPaint)

            val clipPath = Path().apply {
                addCircle(radius, radius, radius - borderStroke, Path.Direction.CW)
            }
            badgeCanvas.save()
            badgeCanvas.clipPath(clipPath)
            val inset = borderStroke
            val dest = RectF(inset, inset, sizePx - inset, sizePx - inset)
            val bmpPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
            badgeCanvas.drawBitmap(rawLogo, null, dest, bmpPaint)
            badgeCanvas.restore()

            val ringPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                strokeWidth = borderStroke
                color = Color.rgb(212, 175, 55) // ImperialGold
            }
            badgeCanvas.drawCircle(radius, radius, radius - (borderStroke / 2f), ringPaint)
            badge
        } finally {
            rawLogo.recycle()
        }
    }

    private fun renderKenBurnsFrame(
        canvas: Canvas,
        source: Bitmap,
        logoBadge: Bitmap?,
        progress: Float,
        motion: MotionEffect,
        subtitle: String
    ) {
        canvas.drawColor(Color.BLACK)

        val baseZoom = 1.0f
        val extraZoom = 0.14f
        val zoom = when (motion) {
            MotionEffect.ZOOM_IN -> baseZoom + extraZoom * progress
            MotionEffect.ZOOM_OUT -> baseZoom + extraZoom * (1f - progress)
            MotionEffect.PAN_LEFT, MotionEffect.PAN_RIGHT -> 1.12f
            MotionEffect.STATIC -> 1.0f
        }

        val panX = when (motion) {
            MotionEffect.PAN_LEFT -> (0.5f - progress) * (VIDEO_WIDTH * 0.08f)
            MotionEffect.PAN_RIGHT -> (progress - 0.5f) * (VIDEO_WIDTH * 0.08f)
            else -> 0f
        }

        val drawW = VIDEO_WIDTH * zoom
        val drawH = VIDEO_HEIGHT * zoom
        val left = (VIDEO_WIDTH - drawW) / 2f + panX
        val top = (VIDEO_HEIGHT - drawH) / 2f
        val destRect = RectF(left, top, left + drawW, top + drawH)
        canvas.drawBitmap(source, null, destRect, Paint(Paint.FILTER_BITMAP_FLAG))

        // Centered "Paikra Ai" watermark at 30% opacity and compact size
        val watermarkPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(WATERMARK_ALPHA, 255, 255, 255)
            textSize = WATERMARK_TEXT_SIZE_PX
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
            setShadowLayer(4f, 1f, 1f, Color.argb(WATERMARK_ALPHA, 0, 0, 0))
        }
        val watermarkMetrics = watermarkPaint.fontMetrics
        val watermarkY = (VIDEO_HEIGHT / 2f) - ((watermarkMetrics.ascent + watermarkMetrics.descent) / 2f)
        canvas.drawText(WATERMARK_TEXT, VIDEO_WIDTH / 2f, watermarkY, watermarkPaint)

        // Top-right circular gold-bordered app logo badge
        if (logoBadge != null && !logoBadge.isRecycled) {
            val logoLeft = VIDEO_WIDTH - logoBadge.width - LOGO_MARGIN_RIGHT_PX
            val logoTop = LOGO_MARGIN_TOP_PX
            val logoPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG).apply {
                alpha = 242
            }
            canvas.drawBitmap(logoBadge, logoLeft, logoTop, logoPaint)
        }

        // Burned-in subtitle bar (supports English & Hindi Devanagari)
        if (subtitle.isNotBlank()) {
            val textPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.WHITE
                textSize = 34f
                typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            }
            val maxTextWidth = VIDEO_WIDTH - 160
            val layout = StaticLayout.Builder
                .obtain(subtitle, 0, subtitle.length, textPaint, maxTextWidth)
                .setAlignment(Layout.Alignment.ALIGN_CENTER)
                .setMaxLines(2)
                .build()

            val boxTop = VIDEO_HEIGHT - layout.height - 64f
            val boxRect = RectF(56f, boxTop - 16f, VIDEO_WIDTH - 56f, VIDEO_HEIGHT - 28f)
            val subBgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.argb(195, 9, 13, 22)
            }
            val goldBorderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                strokeWidth = 2f
                color = Color.rgb(212, 175, 55)
            }
            canvas.drawRoundRect(boxRect, 18f, 18f, subBgPaint)
            canvas.drawRoundRect(boxRect, 18f, 18f, goldBorderPaint)

            canvas.save()
            canvas.translate(80f, boxTop)
            layout.draw(canvas)
            canvas.restore()
        }
    }

    private fun writeArgbToYuvImage(argb: IntArray, width: Int, height: Int, image: Image) {
        val planes = image.planes
        val yPlane = planes[0]
        val uPlane = planes[1]
        val vPlane = planes[2]

        val yBuf = yPlane.buffer
        val uBuf = uPlane.buffer
        val vBuf = vPlane.buffer

        val yRowStride = yPlane.rowStride
        val yPixelStride = yPlane.pixelStride
        val uvRowStride = uPlane.rowStride
        val uvPixelStride = uPlane.pixelStride

        for (j in 0 until height) {
            val yRowOffset = j * yRowStride
            val uvRowOffset = (j / 2) * uvRowStride
            val srcRow = j * width
            for (i in 0 until width) {
                val c = argb[srcRow + i]
                val r = (c shr 16) and 0xFF
                val g = (c shr 8) and 0xFF
                val b = c and 0xFF

                val y = ((66 * r + 129 * g + 25 * b + 128) shr 8) + 16
                yBuf.put(yRowOffset + i * yPixelStride, y.coerceIn(0, 255).toByte())

                if ((j and 1) == 0 && (i and 1) == 0) {
                    val u = ((-38 * r - 74 * g + 112 * b + 128) shr 8) + 128
                    val v = ((112 * r - 94 * g - 18 * b + 128) shr 8) + 128
                    val uvIndex = uvRowOffset + (i / 2) * uvPixelStride
                    uBuf.put(uvIndex, u.coerceIn(0, 255).toByte())
                    vBuf.put(uvIndex, v.coerceIn(0, 255).toByte())
                }
            }
        }
    }

    private fun writeArgbToYuvBuffer(argb: IntArray, width: Int, height: Int, out: java.nio.ByteBuffer) {
        val frameSize = width * height
        var yIndex = 0
        var uvIndex = frameSize
        for (j in 0 until height) {
            for (i in 0 until width) {
                val c = argb[j * width + i]
                val r = (c shr 16) and 0xFF
                val g = (c shr 8) and 0xFF
                val b = c and 0xFF
                val y = (((66 * r + 129 * g + 25 * b + 128) shr 8) + 16).coerceIn(0, 255)
                out.put(yIndex++, y.toByte())
                if ((j and 1) == 0 && (i and 1) == 0) {
                    val u = (((-38 * r - 74 * g + 112 * b + 128) shr 8) + 128).coerceIn(0, 255)
                    val v = (((112 * r - 94 * g - 18 * b + 128) shr 8) + 128).coerceIn(0, 255)
                    out.put(uvIndex++, u.toByte())
                    out.put(uvIndex++, v.toByte())
                }
            }
        }
    }

    suspend fun saveMp4ToGallery(
        context: Context,
        mp4File: File,
        displayTitle: String
    ): Uri? = withContext(Dispatchers.IO) {
        try {
            val safeName = displayTitle.replace(Regex("[^a-zA-Z0-9_-]"), "_").take(32)
                .ifBlank { "paikra_video" }
            val fileName = "${safeName}_${System.currentTimeMillis()}.mp4"
            val values = ContentValues().apply {
                put(MediaStore.Video.Media.DISPLAY_NAME, fileName)
                put(MediaStore.Video.Media.MIME_TYPE, "video/mp4")
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    put(MediaStore.Video.Media.RELATIVE_PATH, "${Environment.DIRECTORY_MOVIES}/PAIKRA_AI")
                    put(MediaStore.Video.Media.IS_PENDING, 1)
                }
            }
            val resolver = context.contentResolver
            val uri = resolver.insert(MediaStore.Video.Media.EXTERNAL_CONTENT_URI, values) ?: return@withContext null
            resolver.openOutputStream(uri)?.use { outStream ->
                FileInputStream(mp4File).use { inStream ->
                    inStream.copyTo(outStream)
                }
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                values.clear()
                values.put(MediaStore.Video.Media.IS_PENDING, 0)
                resolver.update(uri, values, null, null)
            }
            uri
        } catch (e: Exception) {
            Log.e(TAG, "Failed to save MP4 to MediaStore gallery", e)
            null
        }
    }
}
