package com.example.ai

import android.graphics.Bitmap
import android.util.Log
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.withTimeout
import org.json.JSONObject

private const val TAG = "GeminiStoryEngine"

class GeminiStoryEngine : StoryAndSceneAiEngine {

    private val storySchema = Schema.obj(
        properties = mapOf(
            "title" to Schema.string(description = "Short compelling story title"),
            "moralLesson" to Schema.string(description = "One-sentence moral lesson or core theme"),
            "characters" to Schema.array(
                items = Schema.obj(
                    properties = mapOf(
                        "name" to Schema.string(description = "Character name"),
                        "role" to Schema.string(description = "Lead, Mentor, or Companion"),
                        "visualDna" to Schema.string(description = "Concise physical traits in English: age, face, hair, skin tone"),
                        "outfitAndColors" to Schema.string(description = "Concise clothing and signature colors in English")
                    )
                ),
                description = "1 to 2 main characters"
            ),
            "scenes" to Schema.array(
                items = Schema.obj(
                    properties = mapOf(
                        "title" to Schema.string(description = "Short scene title"),
                        "visualPrompt" to Schema.string(description = "Concise 1-sentence English visual prompt naming characters and setting"),
                        "narrationText" to Schema.string(description = "1-2 sentences of spoken narration"),
                        "subtitleText" to Schema.string(description = "Short 1-line on-screen subtitle"),
                        "cameraAngle" to Schema.string(description = "Wide Shot, Medium Shot, or Close-Up"),
                        "mood" to Schema.string(description = "Lighting mood"),
                        "durationSeconds" to Schema.integer(description = "Integer duration 4 to 7"),
                        "motionEffect" to Schema.enumeration(
                            values = listOf("ZOOM_IN", "ZOOM_OUT", "PAN_LEFT", "PAN_RIGHT", "STATIC"),
                            description = "Camera motion"
                        )
                    )
                ),
                description = "Ordered list of scenes"
            )
        )
    )

    private val singleSceneSchema = Schema.obj(
        properties = mapOf(
            "title" to Schema.string(description = "Short scene title"),
            "visualPrompt" to Schema.string(description = "Concise English visual prompt respecting character lock traits"),
            "narrationText" to Schema.string(description = "1-2 sentences of spoken narration"),
            "subtitleText" to Schema.string(description = "Short on-screen subtitle"),
            "cameraAngle" to Schema.string(description = "Camera framing"),
            "mood" to Schema.string(description = "Lighting mood"),
            "durationSeconds" to Schema.integer(description = "Duration 4 to 7"),
            "motionEffect" to Schema.enumeration(
                values = listOf("ZOOM_IN", "ZOOM_OUT", "PAN_LEFT", "PAN_RIGHT", "STATIC"),
                description = "Camera motion"
            )
        )
    )

    private val storyConfig = generationConfig {
        responseMimeType = "application/json"
        responseSchema = storySchema
        temperature = 0.7f
        maxOutputTokens = 2048
    }

    private val primaryStoryModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.8-flash",
            generationConfig = storyConfig
        )
    }

    private val fastStoryModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.5-flash-lite",
            generationConfig = storyConfig
        )
    }

    private val fastSingleSceneModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.5-flash-lite",
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = singleSceneSchema
                temperature = 0.7f
                maxOutputTokens = 768
            }
        )
    }

    private val primarySingleSceneModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.8-flash",
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = singleSceneSchema
                temperature = 0.7f
                maxOutputTokens = 768
            }
        )
    }

    private val characterDnaSchema = Schema.obj(
        properties = mapOf(
            "name" to Schema.string(description = "Suggested character name or Hero"),
            "role" to Schema.string(description = "Lead, Mentor, or Companion"),
            "visualDna" to Schema.string(description = "Detailed immutable physical traits in English: approximate age, face shape, hair style/color, skin tone, eyes"),
            "outfitAndColors" to Schema.string(description = "Detailed clothing, patterns, signature colors, and accessories in English")
        )
    )

    private val fastCharacterDnaModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.5-flash-lite",
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = characterDnaSchema
                temperature = 0.4f
                maxOutputTokens = 512
            }
        )
    }

    private val primaryCharacterDnaModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.8-flash",
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = characterDnaSchema
                temperature = 0.4f
                maxOutputTokens = 512
            }
        )
    }

    override suspend fun generateStoryPackage(
        topic: String,
        mode: CreationMode,
        style: VideoStyle,
        language: StoryContentLanguage,
        mood: StoryMood,
        sceneCount: Int,
        referenceImage: Bitmap?,
        injectedCharacterDna: String,
        onProgressChars: (Int) -> Unit
    ): GeneratedStoryPackage {
        val modePrompt = when (mode) {
            CreationMode.MORAL_STORY ->
                "Create a concise moral story with 1-2 characters and exactly $sceneCount visual scenes."
            CreationMode.TEXT_TO_VIDEO ->
                "Turn this video concept into a cohesive $sceneCount-scene storyboard with 1-2 characters."
            CreationMode.IMAGE_TO_VIDEO ->
                "Analyze the attached image, capture its subject in Character DNA, and create $sceneCount continuation scenes."
        }

        val lockedBlock = if (injectedCharacterDna.isNotBlank()) {
            "\nMANDATORY LOCKED CHARACTERS (must appear in story and every scene visualPrompt with exact traits): $injectedCharacterDna"
        } else {
            ""
        }

        val fullPrompt = """
            Director for PAIKRA AI Video Studio.
            $modePrompt
            Topic: "$topic"
            Story Mood & Emotional Tone: ${mood.labelEn} (${mood.promptDirective}) — ensure the narrative pacing, scene lighting mood, and visualPrompt atmosphere strongly reflect this ${mood.labelEn} tone.
            Style: ${style.labelEn} (${style.promptDirective})$lockedBlock
            Language: ${language.instruction}
            Keep all fields concise: visualPrompt 1 sentence in English, narrationText 1-2 sentences, subtitleText 1 short line.
        """.trimIndent()

        try {
            val jsonString = runStoryWithFallback(
                prompt = fullPrompt,
                referenceImage = referenceImage,
                onProgressChars = onProgressChars
            )
            return parseStoryPackageJson(jsonString)
        } catch (e: TimeoutCancellationException) {
            Log.e(TAG, "Story generation timed out on both primary and fast models", e)
            throw IllegalStateException("Story generation timed out. Check your internet connection and try again.", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Story generation failed", e)
            val msg = if (isTransientDemandError(e)) {
                "AI servers are temporarily busy due to high demand. Please wait a moment and try again."
            } else {
                e.localizedMessage ?: "Story generation failed."
            }
            throw IllegalStateException(msg, e)
        }
    }

    private suspend fun runStoryWithFallback(
        prompt: String,
        referenceImage: Bitmap?,
        onProgressChars: (Int) -> Unit
    ): String {
        val attempts = listOf(
            primaryStoryModel to 35_000L,
            fastStoryModel to 45_000L,
            fastStoryModel to 55_000L
        )
        var lastError: Throwable? = null
        for ((idx, pair) in attempts.withIndex()) {
            val (model, timeoutMs) = pair
            try {
                if (idx > 0) {
                    onProgressChars(0)
                    delay(if (idx == 1) 900L else 1_800L)
                }
                return streamStoryJson(
                    model = model,
                    prompt = prompt,
                    referenceImage = referenceImage,
                    timeoutMs = timeoutMs,
                    onProgressChars = onProgressChars
                )
            } catch (e: TimeoutCancellationException) {
                Log.w(TAG, "Story attempt #${idx + 1} timed out after ${timeoutMs}ms", e)
                lastError = e
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                if (isTransientDemandError(e) && idx < attempts.lastIndex) {
                    Log.w(TAG, "Story attempt #${idx + 1} hit transient high demand; falling back/retrying", e)
                    lastError = e
                } else {
                    throw e
                }
            }
        }
        throw lastError ?: IllegalStateException("Story generation failed across fallback models.")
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
            combined.contains("resource exhausted") ||
            combined.contains("rate limit") ||
            combined.contains("try again") ||
            combined.contains("serverexception")
    }

    private suspend fun streamStoryJson(
        model: GenerativeModel,
        prompt: String,
        referenceImage: Bitmap?,
        timeoutMs: Long,
        onProgressChars: (Int) -> Unit
    ): String {
        val sb = StringBuilder()
        withTimeout(timeoutMs) {
            val flow = if (referenceImage != null) {
                model.generateContentStream(
                    content {
                        image(referenceImage)
                        text(prompt)
                    }
                )
            } else {
                model.generateContentStream(prompt)
            }
            flow.collect { chunk ->
                val text = chunk.text.orEmpty()
                if (text.isNotEmpty()) {
                    sb.append(text)
                    onProgressChars(sb.length)
                }
            }
        }
        val result = sb.toString().trim()
        if (result.isEmpty()) {
            throw IllegalStateException("AI model returned an empty response.")
        }
        return result
    }

    override suspend fun regenerateScene(
        storyTitle: String,
        moralLesson: String,
        lockedCharactersPrompt: String,
        sceneIndex: Int,
        style: VideoStyle,
        language: StoryContentLanguage
    ): GeneratedScene {
        val prompt = """
            Regenerate Scene #${sceneIndex + 1} for "$storyTitle" (Theme: $moralLesson).
            Style: ${style.labelEn}.
            Locked Characters: ${lockedCharactersPrompt.ifBlank { "None" }}.
            Language: ${language.instruction}
            Keep visualPrompt 1 concise English sentence, narrationText 1-2 sentences, subtitleText 1 short line.
        """.trimIndent()

        try {
            val jsonString = generateSingleWithFallback(
                models = listOf(fastSingleSceneModel, primarySingleSceneModel, fastSingleSceneModel)
            ) { model ->
                model.generateContent(prompt).text
                    ?: throw IllegalStateException("AI model returned an empty scene response.")
            }
            return parseSceneJson(JSONObject(jsonString), sceneIndex)
        } catch (e: TimeoutCancellationException) {
            Log.e(TAG, "Scene regeneration timed out", e)
            throw IllegalStateException("Scene regeneration timed out.", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Scene regeneration failed", e)
            throw IllegalStateException(e.localizedMessage ?: "Scene regeneration failed.", e)
        }
    }

    override suspend fun extractCharacterDnaFromImage(bitmap: Bitmap): GeneratedCharacter {
        val prompt = """
            Analyze the character in this image for PAIKRA AI Character Consistency Lock.
            Describe their physical appearance (age, face, hairstyle, skin tone, expression) in `visualDna`
            and their exact clothing, colors, and accessories in `outfitAndColors`.
            Always write `visualDna` and `outfitAndColors` in clear, detailed English for image prompt injection.
        """.trimIndent()

        try {
            val jsonString = generateSingleWithFallback(
                models = listOf(fastCharacterDnaModel, primaryCharacterDnaModel, fastCharacterDnaModel)
            ) { model ->
                model.generateContent(
                    content {
                        image(bitmap)
                        text(prompt)
                    }
                ).text ?: throw IllegalStateException("AI model returned empty character analysis.")
            }
            val obj = JSONObject(jsonString)
            return GeneratedCharacter(
                name = obj.optString("name", "Hero"),
                role = obj.optString("role", "Lead"),
                visualDna = obj.optString("visualDna", ""),
                outfitAndColors = obj.optString("outfitAndColors", "")
            )
        } catch (e: TimeoutCancellationException) {
            Log.e(TAG, "Character DNA extraction timed out", e)
            throw IllegalStateException("Character analysis timed out.", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Character DNA extraction failed", e)
            throw IllegalStateException(e.localizedMessage ?: "Character analysis failed.", e)
        }
    }

    private suspend fun generateSingleWithFallback(
        models: List<GenerativeModel>,
        invoke: suspend (GenerativeModel) -> String
    ): String {
        var lastError: Throwable? = null
        for ((idx, model) in models.withIndex()) {
            try {
                if (idx > 0) delay(if (idx == 1) 900L else 1_600L)
                return withTimeout(45_000L) {
                    invoke(model)
                }
            } catch (e: CancellationException) {
                if (e is TimeoutCancellationException && idx < models.lastIndex) {
                    lastError = e
                } else {
                    throw e
                }
            } catch (e: Exception) {
                if (isTransientDemandError(e) && idx < models.lastIndex) {
                    lastError = e
                } else {
                    throw e
                }
            }
        }
        throw lastError ?: IllegalStateException("AI request failed.")
    }

    private fun parseStoryPackageJson(jsonString: String): GeneratedStoryPackage {
        val root = JSONObject(jsonString)
        val title = root.optString("title", "Untitled Story")
        val moral = root.optString("moralLesson", "")

        val charsArray = root.optJSONArray("characters")
        val characters = mutableListOf<GeneratedCharacter>()
        if (charsArray != null) {
            for (i in 0 until charsArray.length()) {
                val c = charsArray.getJSONObject(i)
                characters.add(
                    GeneratedCharacter(
                        name = c.optString("name", "Character ${i + 1}"),
                        role = c.optString("role", "Lead"),
                        visualDna = c.optString("visualDna", ""),
                        outfitAndColors = c.optString("outfitAndColors", "")
                    )
                )
            }
        }

        val scenesArray = root.optJSONArray("scenes")
        val scenes = mutableListOf<GeneratedScene>()
        if (scenesArray != null) {
            for (i in 0 until scenesArray.length()) {
                scenes.add(parseSceneJson(scenesArray.getJSONObject(i), i))
            }
        }

        if (scenes.isEmpty()) {
            throw IllegalStateException("AI generated zero scenes. Please try refining your topic.")
        }

        return GeneratedStoryPackage(
            title = title,
            moralLesson = moral,
            characters = characters,
            scenes = scenes
        )
    }

    private fun parseSceneJson(obj: JSONObject, index: Int): GeneratedScene {
        val motionRaw = obj.optString("motionEffect", "ZOOM_IN")
        val motion = runCatching { MotionEffect.valueOf(motionRaw) }.getOrDefault(MotionEffect.ZOOM_IN)
        val duration = obj.optInt("durationSeconds", 5).coerceIn(3, 12)
        return GeneratedScene(
            orderIndex = index,
            title = obj.optString("title", "Scene ${index + 1}"),
            visualPrompt = obj.optString("visualPrompt", ""),
            narrationText = obj.optString("narrationText", ""),
            subtitleText = obj.optString("subtitleText", ""),
            cameraAngle = obj.optString("cameraAngle", "Medium Shot"),
            mood = obj.optString("mood", "Warm Cinematic"),
            durationSeconds = duration,
            motionEffect = motion
        )
    }
}
