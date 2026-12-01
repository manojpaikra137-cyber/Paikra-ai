package com.example.ai

import android.graphics.Bitmap

enum class CreationMode(val labelEn: String, val labelHi: String) {
    MORAL_STORY("Moral Story", "नैतिक कहानी"),
    TEXT_TO_VIDEO("Text to Video", "टेक्स्ट से वीडियो"),
    IMAGE_TO_VIDEO("Image to Video", "इमेज से वीडियो")
}

enum class VideoStyle(
    val labelEn: String,
    val labelHi: String,
    val promptDirective: String
) {
    CARTOON_3D(
        labelEn = "3D Cartoon",
        labelHi = "3D कार्टून",
        promptDirective = "Pixar-inspired 3D animated film still, expressive stylized 3D characters, subsurface scattering, soft volumetric studio lighting, rich vibrant colors, ultra clean 3D render"
    ),
    REALISTIC(
        labelEn = "Realistic AI",
        labelHi = "रियलिस्टिक AI",
        promptDirective = "Photorealistic 8K cinematic live-action movie still, 35mm anamorphic lens, natural skin and fabric textures, dramatic golden hour lighting, shallow depth of field"
    ),
    ILLUSTRATED(
        labelEn = "Storybook",
        labelHi = "चित्रकथा",
        promptDirective = "Luxury hand-painted digital storybook illustration, warm luminous highlights, rich atmospheric depth, expressive character acting"
    )
}

enum class StoryMood(
    val labelEn: String,
    val labelHi: String,
    val promptDirective: String
) {
    HAPPY(
        labelEn = "Happy",
        labelHi = "खुशहाल",
        promptDirective = "Joyful, uplifting, warm golden sunlight, hopeful smiles, cheerful and heartwarming energy"
    ),
    ADVENTUROUS(
        labelEn = "Adventurous",
        labelHi = "रोमांचक",
        promptDirective = "Thrilling, courageous quest, dynamic action, sweeping scenic vistas, bold and energetic atmosphere"
    ),
    SAD(
        labelEn = "Sad",
        labelHi = "भावुक",
        promptDirective = "Poignant, deeply emotional, heartfelt empathy, soft twilight or gentle rain ambiance, touching reflection"
    ),
    EDUCATIONAL(
        labelEn = "Educational",
        labelHi = "शैक्षिक",
        promptDirective = "Inspiring wisdom, curious discovery, thoughtful mentorship, clear and memorable moral insight"
    ),
    MYSTICAL(
        labelEn = "Mystical",
        labelHi = "रहस्यमय",
        promptDirective = "Enchanting wonder, luminous twilight glow, magical folklore atmosphere, serene cosmic charm"
    )
}

enum class StoryContentLanguage(
    val labelEn: String,
    val labelHi: String,
    val instruction: String
) {
    ENGLISH(
        labelEn = "English",
        labelHi = "अंग्रेज़ी",
        instruction = "Write the story title, moral lesson, narration, and subtitles in clear, engaging English."
    ),
    HINDI(
        labelEn = "Hindi (हिन्दी)",
        labelHi = "हिन्दी",
        instruction = "Write the story title, moral lesson, narration, and subtitles in natural, expressive Hindi (Devanagari script). Keep visualPrompt in descriptive English for image synthesis."
    ),
    BILINGUAL(
        labelEn = "Hindi + English",
        labelHi = "हिंदी + अंग्रेज़ी",
        instruction = "Write narration in natural Hindi (Devanagari) and subtitles with concise Hindi + English bilingual lines. Keep visualPrompt in descriptive English for image synthesis."
    )
}

enum class MotionEffect(val labelEn: String, val labelHi: String) {
    ZOOM_IN("Zoom In", "ज़ूम इन"),
    ZOOM_OUT("Zoom Out", "ज़ूम आउट"),
    PAN_LEFT("Pan Left", "बाएँ पैन"),
    PAN_RIGHT("Pan Right", "दाएँ पैन"),
    STATIC("Static Frame", "स्थिर फ्रेम")
}

enum class VoicePersona(
    val labelEn: String,
    val labelHi: String,
    val defaultPitch: Float,
    val defaultRate: Float
) {
    STORYTELLER("Warm Storyteller", "मधुर कथावाचक", 1.0f, 0.96f),
    DRAMATIC("Cinema Narrator", "सिनेमा नरेटर", 0.90f, 0.92f),
    ELDER("Wise Moral Elder", "अनुभवी बुजुर्ग", 0.84f, 0.88f),
    YOUTHFUL("Bright Youthful", "उत्साही युवा", 1.12f, 1.04f)
}

enum class NarratorVoiceProfile(
    val labelEn: String,
    val labelHi: String,
    val descEn: String,
    val descHi: String,
    val defaultPitch: Float,
    val defaultRate: Float,
    val persona: VoicePersona
) {
    FEMALE(
        labelEn = "Female Narrator",
        labelHi = "महिला कथावाचक",
        descEn = "Warm, expressive & clear",
        descHi = "मधुर, भावपूर्ण और स्पष्ट",
        defaultPitch = 1.08f,
        defaultRate = 0.96f,
        persona = VoicePersona.STORYTELLER
    ),
    MALE(
        labelEn = "Male Narrator",
        labelHi = "पुरुष कथावाचक",
        descEn = "Deep, calm & cinematic",
        descHi = "गहरी, शांत और सिनेमाई",
        defaultPitch = 0.84f,
        defaultRate = 0.93f,
        persona = VoicePersona.DRAMATIC
    ),
    CHILD(
        labelEn = "Child Narrator",
        labelHi = "बाल कथावाचक",
        descEn = "Bright, playful & cheerful",
        descHi = "चंचल, उत्साही और प्यारी",
        defaultPitch = 1.28f,
        defaultRate = 1.03f,
        persona = VoicePersona.YOUTHFUL
    ),
    ELDER(
        labelEn = "Wise Elder",
        labelHi = "अनुभवी बुजुर्ग",
        descEn = "Gentle, wise & grounded",
        descHi = "सौम्य, गंभीर और ज्ञानी",
        defaultPitch = 0.78f,
        defaultRate = 0.88f,
        persona = VoicePersona.ELDER
    )
}

data class GeneratedCharacter(
    val name: String,
    val role: String,
    val visualDna: String,
    val outfitAndColors: String
)

data class GeneratedScene(
    val orderIndex: Int,
    val title: String,
    val visualPrompt: String,
    val narrationText: String,
    val subtitleText: String,
    val cameraAngle: String,
    val mood: String,
    val durationSeconds: Int,
    val motionEffect: MotionEffect
)

data class GeneratedStoryPackage(
    val title: String,
    val moralLesson: String,
    val characters: List<GeneratedCharacter>,
    val scenes: List<GeneratedScene>
)

/**
 * Modular AI interface for Story, Character Consistency DNA, Scene Splitting & Prompt Generation.
 */
interface StoryAndSceneAiEngine {
    suspend fun generateStoryPackage(
        topic: String,
        mode: CreationMode,
        style: VideoStyle,
        language: StoryContentLanguage,
        mood: StoryMood = StoryMood.HAPPY,
        sceneCount: Int = 4,
        referenceImage: Bitmap? = null,
        injectedCharacterDna: String = "",
        onProgressChars: (Int) -> Unit = {}
    ): GeneratedStoryPackage

    suspend fun regenerateScene(
        storyTitle: String,
        moralLesson: String,
        lockedCharactersPrompt: String,
        sceneIndex: Int,
        style: VideoStyle,
        language: StoryContentLanguage
    ): GeneratedScene

    suspend fun extractCharacterDnaFromImage(bitmap: Bitmap): GeneratedCharacter
}

/**
 * Modular AI interface for Scene Keyframe & Base Character Visual Synthesis.
 */
interface FrameSynthesisEngine {
    suspend fun generateCharacterPortrait(
        name: String,
        role: String,
        visualDna: String,
        outfitAndColors: String,
        style: VideoStyle
    ): Bitmap

    suspend fun generateSceneFrame(
        visualPrompt: String,
        style: VideoStyle,
        lockedCharactersPrompt: String,
        referenceBitmap: Bitmap? = null,
        characterReferenceBitmaps: List<Bitmap> = emptyList()
    ): Bitmap
}

/**
 * Describes modular AI capabilities and clearly separates active Gemini/On-Device engines
 * from features that require an External Cloud Video Diffusion / Neural Dubbing API.
 */
data class AiCapabilityModule(
    val titleEn: String,
    val titleHi: String,
    val providerName: String,
    val isActiveLocallyOrGemini: Boolean,
    val statusNoteEn: String,
    val statusNoteHi: String
)

object PaikraEngineRegistry {
    val modules = listOf(
        AiCapabilityModule(
            titleEn = "Moral Story, Characters & Scene Splitter",
            titleHi = "नैतिक कहानी, पात्र और दृश्य विभाजन",
            providerName = "Firebase AI Logic • Gemini 3.8 Flash",
            isActiveLocallyOrGemini = true,
            statusNoteEn = "Live via App Check (zero client API keys). Generates structured scripts, character DNA & bilingual subtitles.",
            statusNoteHi = "App Check के साथ लाइव (बिना क्लाइंट API Key)। स्क्रिप्ट, कैरेक्टर DNA व सबटायटल बनाता है।"
        ),
        AiCapabilityModule(
            titleEn = "3D Cartoon, Realistic & Image-to-Frame AI",
            titleHi = "3D कार्टून, रियलिस्टिक और इमेज-टू-फ्रेम AI",
            providerName = "Firebase AI Logic • Gemini Nano Banana 2.1",
            isActiveLocallyOrGemini = true,
            statusNoteEn = "Live 16:9 keyframe synthesis with Character Consistency Lock. Requires Firebase Blaze billing.",
            statusNoteHi = "कैरेक्टर लॉक के साथ लाइव 16:9 फ्रेम जनरेशन (Firebase Blaze प्लान आवश्यक)।"
        ),
        AiCapabilityModule(
            titleEn = "Hindi & English AI Voice Generator",
            titleHi = "हिंदी व अंग्रेज़ी AI वॉइस जनरेटर",
            providerName = "On-Device Neural TTS (hi-IN / en-US)",
            isActiveLocallyOrGemini = true,
            statusNoteEn = "Live voice preview and .wav synthesis per scene with pitch, speed & persona tuning.",
            statusNoteHi = "पिच व स्पीड कंट्रोल के साथ लाइव वॉइस प्रीव्यू और .wav ऑडियो निर्माण।"
        ),
        AiCapabilityModule(
            titleEn = "Timeline Editor & MP4 Video Export",
            titleHi = "वीडियो एडिटर और MP4 एक्सपोर्ट",
            providerName = "Android MediaCodec + MediaMuxer (H.264)",
            isActiveLocallyOrGemini = true,
            statusNoteEn = "Live on-device 720p MP4 encoder with Ken Burns camera motion, subtitles & Gallery save.",
            statusNoteHi = "केन बर्न्स मोशन व सबटायटल के साथ डिवाइस पर 720p MP4 एक्सपोर्ट।"
        ),
        AiCapabilityModule(
            titleEn = "Temporal Motion Video Diffusion (Full Lip-Sync / 60fps)",
            titleHi = "पूर्ण टेम्पोरल मोशन वीडियो डिफ्यूज़न (लिप-सिंक)",
            providerName = "External Cloud Video API (Google Veo / Runway / Kling)",
            isActiveLocallyOrGemini = false,
            statusNoteEn = "Requires a server-side Cloud Video API proxy. Currently rendered via AI keyframes + Ken Burns motion.",
            statusNoteHi = "बाहरी क्लाउड वीडियो API सर्वर की आवश्यकता। वर्तमान में AI कीफ्रेम + केन बर्न्स मोशन उपयोग होता है।"
        ),
        AiCapabilityModule(
            titleEn = "Studio Voice Cloning & Multilingual Dubbing",
            titleHi = "स्टूडियो वॉइस क्लोनिंग और डबिंग",
            providerName = "External Cloud Voice API (ElevenLabs / Cloud TTS)",
            isActiveLocallyOrGemini = false,
            statusNoteEn = "Requires external voice API backend. Currently powered by on-device Hindi & English TTS.",
            statusNoteHi = "बाहरी वॉइस API बैकएंड की आवश्यकता। वर्तमान में डिवाइस के हिंदी/अंग्रेज़ी TTS से चलता है।"
        )
    )
}
