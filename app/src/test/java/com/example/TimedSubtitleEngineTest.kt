package com.example

import com.example.data.local.SceneEntity
import com.example.data.local.StoryTranscriptEntity
import com.example.media.TimedSubtitleEngine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class TimedSubtitleEngineTest {

    @Test
    fun `generates contiguous timed cues for English narration`() {
        val text = "Once upon a time, a kind woodcutter lost his axe in the river. He cried softly by the shore."
        val cues = TimedSubtitleEngine.generateCuesForText(text, durationSeconds = 6)

        assertTrue(cues.size >= 2)
        assertEquals(0L, cues.first().startMs)
        assertEquals(6000L, cues.last().endMs)
        for (i in 0 until cues.lastIndex) {
            assertEquals(cues[i].endMs, cues[i + 1].startMs)
            assertTrue(cues[i].endMs > cues[i].startMs)
        }

        val midCue = TimedSubtitleEngine.activeCueAt(cues, 3100L)
        assertNotNull(midCue)
    }

    @Test
    fun `generates timed cues for Hindi Devanagari transcript`() {
        val hindi = "एक गाँव में एक ईमानदार लकड़हारा रहता था। वह रोज़ जंगल से लकड़ियाँ काटकर लाता था।"
        val cues = TimedSubtitleEngine.generateCuesForText(hindi, durationSeconds = 5)

        assertTrue(cues.size >= 2)
        assertEquals(0L, cues.first().startMs)
        assertEquals(5000L, cues.last().endMs)
    }

    @Test
    fun `resolves cues from StoryTranscriptEntity when scene narration is blank`() {
        val scene = SceneEntity(
            id = 10L,
            projectId = 1L,
            orderIndex = 0,
            title = "By the River",
            visualPrompt = "Woodcutter by river",
            narrationText = "",
            subtitleText = "",
            cameraAngle = "Wide Shot",
            mood = "Emotional",
            durationSeconds = 4
        )
        val transcript = StoryTranscriptEntity(
            projectId = 1L,
            title = "The Honest Woodcutter",
            topic = "Honesty",
            moralLesson = "Honesty is the best policy",
            fullTranscript = """
                The Honest Woodcutter

                Moral: Honesty is the best policy

                Scene 1: By the River
                His iron axe slipped into the deep river. The angel appeared with a golden axe.
            """.trimIndent(),
            style = "CARTOON_3D",
            contentLanguage = "ENGLISH"
        )

        val timeline = TimedSubtitleEngine.buildFullTimelineCues(listOf(scene), transcript)
        assertTrue(timeline.isNotEmpty())
        assertEquals(0L, timeline.first().globalStartMs)
        assertEquals(4000L, timeline.last().globalEndMs)

        val srt = TimedSubtitleEngine.formatSrt(timeline)
        assertTrue(srt.contains("00:00:00,000 -->"))
    }

    @Test
    fun `json encode and decode roundtrip preserves cues`() {
        val cues = TimedSubtitleEngine.generateCuesForText(
            "Honesty always brings lasting peace. Never give up on truth.",
            durationSeconds = 5
        )
        val json = TimedSubtitleEngine.encodeCuesToJson(cues)
        val decoded = TimedSubtitleEngine.decodeCuesFromJson(json)
        assertEquals(cues.size, decoded.size)
        assertEquals(cues.first().text, decoded.first().text)
        assertEquals(5000L, decoded.last().endMs)
    }
}
