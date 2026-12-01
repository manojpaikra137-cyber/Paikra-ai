package com.example.media

import com.example.data.local.SceneEntity
import com.example.data.local.StoryTranscriptEntity
import org.json.JSONArray
import org.json.JSONObject
import java.util.Locale
import kotlin.math.roundToLong

data class TimedSubtitleCue(
    val index: Int,
    val startMs: Long,
    val endMs: Long,
    val text: String
)

data class TimelineSubtitleCue(
    val globalIndex: Int,
    val sceneId: Long,
    val sceneOrderIndex: Int,
    val sceneTitle: String,
    val sceneStartMs: Long,
    val sceneEndMs: Long,
    val globalStartMs: Long,
    val globalEndMs: Long,
    val text: String
)

object TimedSubtitleEngine {

    private const val MAX_CUE_CHARS = 44
    private const val MIN_CUE_DURATION_MS = 900L

    fun generateCuesForText(
        transcriptText: String,
        durationSeconds: Int
    ): List<TimedSubtitleCue> {
        val clean = transcriptText.replace(Regex("\\s+"), " ").trim()
        if (clean.isBlank()) return emptyList()

        val totalMs = durationSeconds.coerceIn(2, 12) * 1000L
        val chunks = splitTranscriptIntoPhrases(clean)
        if (chunks.isEmpty()) return emptyList()

        val totalWeight = chunks.sumOf { it.length.coerceAtLeast(6) }.toDouble()
        val rawDurations = chunks.map { chunk ->
            val ratio = chunk.length.coerceAtLeast(6) / totalWeight
            (ratio * totalMs).roundToLong()
        }.toMutableList()

        val minAllowed = minOf(MIN_CUE_DURATION_MS, totalMs / chunks.size.coerceAtLeast(1))
        for (i in rawDurations.indices) {
            if (rawDurations[i] < minAllowed) {
                rawDurations[i] = minAllowed
            }
        }

        // Normalize durations so they sum exactly to totalMs
        val currentSum = rawDurations.sum().coerceAtLeast(1L)
        val scale = totalMs.toDouble() / currentSum.toDouble()
        var cursorMs = 0L
        val cues = ArrayList<TimedSubtitleCue>(chunks.size)
        for (i in chunks.indices) {
            val endMs = if (i == chunks.lastIndex) {
                totalMs
            } else {
                val scaledDur = (rawDurations[i] * scale).roundToLong().coerceAtLeast(400L)
                (cursorMs + scaledDur).coerceAtMost(totalMs - (chunks.size - 1 - i) * 350L)
            }
            cues.add(
                TimedSubtitleCue(
                    index = i,
                    startMs = cursorMs,
                    endMs = endMs.coerceAtLeast(cursorMs + 1L),
                    text = chunks[i]
                )
            )
            cursorMs = endMs
        }
        return cues
    }

    fun resolveCuesForScene(
        scene: SceneEntity,
        transcript: StoryTranscriptEntity? = null
    ): List<TimedSubtitleCue> {
        val targetTotalMs = scene.durationSeconds.coerceIn(2, 12) * 1000L
        if (scene.timedSubtitlesJson.isNotBlank()) {
            val parsed = decodeCuesFromJson(scene.timedSubtitlesJson)
            if (parsed.isNotEmpty()) {
                return rescaleCuesIfNeeded(parsed, targetTotalMs)
            }
        }
        val transcriptMap = transcript?.fullTranscript
            ?.takeIf { it.isNotBlank() }
            ?.let(::extractSceneTranscriptMap)
            .orEmpty()
        val sourceText = scene.narrationText.ifBlank {
            transcriptMap[scene.orderIndex].orEmpty()
        }.ifBlank {
            scene.subtitleText
        }
        return generateCuesForText(sourceText, scene.durationSeconds)
    }

    fun buildFullTimelineCues(
        scenes: List<SceneEntity>,
        transcript: StoryTranscriptEntity? = null
    ): List<TimelineSubtitleCue> {
        if (scenes.isEmpty()) return emptyList()
        val result = mutableListOf<TimelineSubtitleCue>()
        var timelineOffsetMs = 0L
        var globalIdx = 0
        scenes.forEach { scene ->
            val sceneDurationMs = scene.durationSeconds.coerceIn(2, 12) * 1000L
            val sceneCues = resolveCuesForScene(scene, transcript)
            sceneCues.forEach { cue ->
                result.add(
                    TimelineSubtitleCue(
                        globalIndex = globalIdx++,
                        sceneId = scene.id,
                        sceneOrderIndex = scene.orderIndex,
                        sceneTitle = scene.title,
                        sceneStartMs = cue.startMs,
                        sceneEndMs = cue.endMs,
                        globalStartMs = timelineOffsetMs + cue.startMs,
                        globalEndMs = timelineOffsetMs + cue.endMs,
                        text = cue.text
                    )
                )
            }
            timelineOffsetMs += sceneDurationMs
        }
        return result
    }

    fun activeCueAt(
        cues: List<TimedSubtitleCue>,
        sceneTimeMs: Long
    ): TimedSubtitleCue? {
        if (cues.isEmpty()) return null
        val clamped = sceneTimeMs.coerceAtLeast(0L)
        return cues.firstOrNull { clamped in it.startMs until it.endMs }
            ?: if (clamped >= cues.last().endMs) cues.last() else cues.first()
    }

    fun extractSceneTranscriptMap(fullTranscript: String): Map<Int, String> {
        if (fullTranscript.isBlank()) return emptyMap()
        val lines = fullTranscript.lines()
        val sceneHeaderRegex = Regex("^Scene\\s+(\\d+)\\s*:.*$", RegexOption.IGNORE_CASE)
        val result = mutableMapOf<Int, StringBuilder>()
        var currentSceneIdx: Int? = null

        for (rawLine in lines) {
            val line = rawLine.trim()
            val match = sceneHeaderRegex.matchEntire(line)
            if (match != null) {
                val sceneNum = match.groupValues[1].toIntOrNull()
                if (sceneNum != null && sceneNum >= 1) {
                    currentSceneIdx = sceneNum - 1
                    result.getOrPut(currentSceneIdx) { StringBuilder() }
                }
                continue
            }
            val activeIdx = currentSceneIdx ?: continue
            if (line.isBlank() || (line.startsWith("[Subtitle:") && line.endsWith("]"))) {
                continue
            }
            val sb = result.getOrPut(activeIdx) { StringBuilder() }
            if (sb.isNotEmpty()) sb.append(' ')
            sb.append(line)
        }
        return result.mapValues { it.value.toString().trim() }.filterValues { it.isNotBlank() }
    }

    fun encodeCuesToJson(cues: List<TimedSubtitleCue>): String {
        if (cues.isEmpty()) return ""
        val arr = JSONArray()
        cues.forEach { cue ->
            arr.put(
                JSONObject().apply {
                    put("index", cue.index)
                    put("startMs", cue.startMs)
                    put("endMs", cue.endMs)
                    put("text", cue.text)
                }
            )
        }
        return arr.toString()
    }

    fun decodeCuesFromJson(json: String): List<TimedSubtitleCue> {
        if (json.isBlank()) return emptyList()
        return runCatching {
            val arr = JSONArray(json)
            buildList {
                for (i in 0 until arr.length()) {
                    val obj = arr.getJSONObject(i)
                    val text = obj.optString("text", "").trim()
                    if (text.isNotEmpty()) {
                        add(
                            TimedSubtitleCue(
                                index = obj.optInt("index", i),
                                startMs = obj.optLong("startMs", 0L).coerceAtLeast(0L),
                                endMs = obj.optLong("endMs", 1000L).coerceAtLeast(1L),
                                text = text
                            )
                        )
                    }
                }
            }
        }.getOrDefault(emptyList())
    }

    fun formatTimestampShort(ms: Long): String {
        val totalSeconds = (ms.coerceAtLeast(0L) / 1000L)
        val minutes = totalSeconds / 60L
        val seconds = totalSeconds % 60L
        val tenths = (ms.coerceAtLeast(0L) % 1000L) / 100L
        return String.format(Locale.US, "%02d:%02d.%d", minutes, seconds, tenths)
    }

    fun formatClockMmSs(ms: Long): String {
        val totalSeconds = (ms.coerceAtLeast(0L) / 1000L)
        val minutes = totalSeconds / 60L
        val seconds = totalSeconds % 60L
        return String.format(Locale.US, "%02d:%02d", minutes, seconds)
    }

    fun formatSrt(timelineCues: List<TimelineSubtitleCue>): String {
        if (timelineCues.isEmpty()) return ""
        return buildString {
            timelineCues.forEachIndexed { i, cue ->
                appendLine(i + 1)
                appendLine("${formatSrtTime(cue.globalStartMs)} --> ${formatSrtTime(cue.globalEndMs)}")
                appendLine(cue.text)
                if (i < timelineCues.lastIndex) appendLine()
            }
        }
    }

    private fun formatSrtTime(ms: Long): String {
        val safe = ms.coerceAtLeast(0L)
        val hours = safe / 3_600_000L
        val minutes = (safe % 3_600_000L) / 60_000L
        val seconds = (safe % 60_000L) / 1_000L
        val millis = safe % 1_000L
        return String.format(Locale.US, "%02d:%02d:%02d,%03d", hours, minutes, seconds, millis)
    }

    private fun rescaleCuesIfNeeded(
        cues: List<TimedSubtitleCue>,
        targetTotalMs: Long
    ): List<TimedSubtitleCue> {
        val lastEnd = cues.lastOrNull()?.endMs ?: return cues
        if (lastEnd == targetTotalMs || lastEnd <= 0L) return cues
        val factor = targetTotalMs.toDouble() / lastEnd.toDouble()
        var cursor = 0L
        return cues.mapIndexed { idx, cue ->
            val end = if (idx == cues.lastIndex) {
                targetTotalMs
            } else {
                (cue.endMs * factor).roundToLong().coerceIn(cursor + 250L, targetTotalMs)
            }
            val updated = cue.copy(startMs = cursor, endMs = end.coerceAtLeast(cursor + 1L))
            cursor = updated.endMs
            updated
        }
    }

    private fun splitTranscriptIntoPhrases(text: String): List<String> {
        // Split at sentence boundaries (English + Hindi Devanagari danda '।' / '॥')
        val sentences = text
            .split(Regex("(?<=[.!?।॥])\\s+"))
            .map { it.trim() }
            .filter { it.isNotEmpty() }

        val rawChunks = mutableListOf<String>()
        for (sentence in sentences) {
            if (sentence.length <= MAX_CUE_CHARS) {
                rawChunks.add(sentence)
            } else {
                // Split long sentences by comma/semicolon/dash clauses first
                val clauses = sentence
                    .split(Regex("(?<=[,;:\\u2014\\u2013])\\s+"))
                    .map { it.trim() }
                    .filter { it.isNotEmpty() }
                for (clause in clauses) {
                    if (clause.length <= MAX_CUE_CHARS) {
                        rawChunks.add(clause)
                    } else {
                        rawChunks.addAll(splitByWordBudget(clause, MAX_CUE_CHARS))
                    }
                }
            }
        }

        // Merge tiny trailing/short fragments so cues never flash a single short word alone
        val merged = mutableListOf<String>()
        for (chunk in rawChunks) {
            val prev = merged.lastOrNull()
            val wordCount = chunk.split(' ').count { it.isNotBlank() }
            if (prev != null && (chunk.length <= 12 || wordCount <= 1) && prev.length + 1 + chunk.length <= 52) {
                merged[merged.lastIndex] = "$prev $chunk"
            } else {
                merged.add(chunk)
            }
        }
        return merged
    }

    private fun splitByWordBudget(text: String, maxChars: Int): List<String> {
        val words = text.split(' ').filter { it.isNotBlank() }
        if (words.size <= 1) return listOf(text)

        val chunks = mutableListOf<String>()
        val current = StringBuilder()
        for (word in words) {
            if (current.isEmpty()) {
                current.append(word)
            } else if (current.length + 1 + word.length <= maxChars) {
                current.append(' ').append(word)
            } else {
                chunks.add(current.toString())
                current.clear()
                current.append(word)
            }
        }
        if (current.isNotEmpty()) {
            chunks.add(current.toString())
        }
        return chunks
    }
}
