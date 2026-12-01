package com.example.ai

import android.graphics.Bitmap
import android.util.Log
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.AspectRatio
import com.google.firebase.ai.type.GenerateContentResponse
import com.google.firebase.ai.type.ImageConfig
import com.google.firebase.ai.type.ImagePart
import com.google.firebase.ai.type.ImageSize
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.ResponseModality
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.withTimeout

private const val TAG = "GeminiFrameEngine"

class GeminiFrameEngine : FrameSynthesisEngine {

    private val sceneImageConfig = generationConfig {
        responseModalities = listOf(ResponseModality.IMAGE)
        imageConfig = ImageConfig.builder()
            .setAspectRatio(AspectRatio.LANDSCAPE_16x9)
            .setImageSize(ImageSize.SIZE_1K)
            .build()
    }

    private val portraitImageConfig = generationConfig {
        responseModalities = listOf(ResponseModality.IMAGE)
        imageConfig = ImageConfig.builder()
            .setImageSize(ImageSize.SIZE_1K)
            .build()
    }

    private val sceneImageModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-nano-banana-2.1",
            generationConfig = sceneImageConfig
        )
    }

    private val fallbackSceneImageModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.1-flash-lite-image",
            generationConfig = sceneImageConfig
        )
    }

    private val portraitImageModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-nano-banana-2.1",
            generationConfig = portraitImageConfig
        )
    }

    private val fallbackPortraitImageModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.1-flash-lite-image",
            generationConfig = portraitImageConfig
        )
    }

    override suspend fun generateCharacterPortrait(
        name: String,
        role: String,
        visualDna: String,
        outfitAndColors: String,
        style: VideoStyle
    ): Bitmap {
        val prompt = buildString {
            append(style.promptDirective)
            append(". Clean character consistency reference portrait of ")
            append(name.ifBlank { "Lead Character" })
            if (role.isNotBlank()) append(" ($role)")
            append(". Physical traits: ")
            append(visualDna)
            if (outfitAndColors.isNotBlank()) {
                append(". Wearing: ")
                append(outfitAndColors)
            }
            append(". Centered upper-body studio portrait, clear facial features, neutral soft blue-gray backdrop, no text, no watermarks.")
        }

        try {
            val response = generateImageWithFallback(
                models = listOf(portraitImageModel, fallbackPortraitImageModel, fallbackPortraitImageModel)
            ) { model ->
                model.generateContent(prompt)
            }
            val imagePart = response.candidates.firstOrNull()
                ?.content?.parts?.filterIsInstance<ImagePart>()
                ?.firstOrNull()
            return imagePart?.image
                ?: throw IllegalStateException("Image model returned no character portrait.")
        } catch (e: TimeoutCancellationException) {
            Log.e(TAG, "Character portrait generation timed out", e)
            throw IllegalStateException("Character portrait generation timed out after 60s.", e)
        } catch (e: QuotaExceededException) {
            Log.e(TAG, "Image generation quota exceeded or Blaze billing required", e)
            throw IllegalStateException(
                "Gemini image generation quota exceeded or requires Firebase Blaze billing.",
                e
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Character portrait generation failed", e)
            throw IllegalStateException(e.localizedMessage ?: "Character portrait generation failed.", e)
        }
    }

    override suspend fun generateSceneFrame(
        visualPrompt: String,
        style: VideoStyle,
        lockedCharactersPrompt: String,
        referenceBitmap: Bitmap?,
        characterReferenceBitmaps: List<Bitmap>
    ): Bitmap {
        val consistencyBlock = if (lockedCharactersPrompt.isNotBlank()) {
            "CHARACTER CONSISTENCY LOCK (strictly preserve exact appearance, face, hair, and outfit): $lockedCharactersPrompt. "
        } else {
            ""
        }

        val composedPrompt = buildString {
            append(style.promptDirective)
            append(". ")
            append(consistencyBlock)
            append("Scene composition: ")
            append(visualPrompt)
            append(". Clean cinematic 16:9 frame, no text, no watermarks, no speech bubbles.")
        }

        try {
            val hasRefs = referenceBitmap != null || characterReferenceBitmaps.isNotEmpty()
            val response = generateImageWithFallback(
                models = listOf(sceneImageModel, fallbackSceneImageModel, fallbackSceneImageModel)
            ) { model ->
                if (hasRefs) {
                    model.generateContent(
                        content {
                            characterReferenceBitmaps.take(2).forEach { charBmp ->
                                image(charBmp)
                            }
                            if (referenceBitmap != null) {
                                image(referenceBitmap)
                            }
                            text("Preserve the exact character appearance from the attached reference visual(s). $composedPrompt")
                        }
                    )
                } else {
                    model.generateContent(composedPrompt)
                }
            }

            val imagePart = response.candidates.firstOrNull()
                ?.content?.parts?.filterIsInstance<ImagePart>()
                ?.firstOrNull()

            return imagePart?.image
                ?: throw IllegalStateException("Image model returned no image frame.")
        } catch (e: TimeoutCancellationException) {
            Log.e(TAG, "Frame synthesis timed out", e)
            throw IllegalStateException("Frame generation timed out after 60s. Please try again.", e)
        } catch (e: QuotaExceededException) {
            Log.e(TAG, "Image generation quota exceeded or Blaze billing required", e)
            throw IllegalStateException(
                "Gemini image generation quota exceeded or requires Firebase Blaze billing.",
                e
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Frame synthesis failed", e)
            val msg = if (isTransientDemandError(e)) {
                "AI image servers are experiencing high demand right now. Please try again in a few seconds."
            } else {
                e.localizedMessage ?: "Frame generation failed."
            }
            throw IllegalStateException(msg, e)
        }
    }

    private suspend fun generateImageWithFallback(
        models: List<GenerativeModel>,
        invoke: suspend (GenerativeModel) -> GenerateContentResponse
    ): GenerateContentResponse {
        var lastError: Throwable? = null
        for ((idx, model) in models.withIndex()) {
            try {
                if (idx > 0) delay(if (idx == 1) 1_200L else 2_000L)
                return withTimeout(60_000L) {
                    invoke(model)
                }
            } catch (e: CancellationException) {
                if (e is TimeoutCancellationException && idx < models.lastIndex) {
                    Log.w(TAG, "Image attempt #${idx + 1} timed out; trying fallback image model", e)
                    lastError = e
                } else {
                    throw e
                }
            } catch (e: Exception) {
                if (isTransientDemandError(e) && idx < models.lastIndex) {
                    Log.w(TAG, "Image attempt #${idx + 1} hit transient high demand; retrying/falling back", e)
                    lastError = e
                } else {
                    throw e
                }
            }
        }
        throw lastError ?: IllegalStateException("Image generation failed.")
    }

    private fun isTransientDemandError(e: Throwable): Boolean {
        if (e is TimeoutCancellationException) return true
        val combined = buildString {
            append(e.javaClass.simpleName).append(' ')
            append(e.message.orEmpty()).append(' ')
            append(e.cause?.message.orEmpty())
        }.lowercase()
        return combined.contains("high demand") ||
            combined.contains("spikes in demand") ||
            combined.contains("overloaded") ||
            combined.contains("503") ||
            combined.contains("429") ||
            combined.contains("unavailable") ||
            combined.contains("temporarily") ||
            combined.contains("try again") ||
            combined.contains("serverexception")
    }
}
