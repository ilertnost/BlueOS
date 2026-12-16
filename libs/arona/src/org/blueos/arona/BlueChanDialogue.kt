/*
 * SPDX-FileCopyrightText: 2026 m89wppy (BlueOS)
 * SPDX-License-Identifier: Apache-2.0
 *
 * Part of BlueOS by m89wppy: https://github.com/m89wppy/BlueOS
 * Reusing this code (as it is, changed or renamed)? Keep this notice, copy NOTICE and say
 * "based on BlueOS by m89wppy" with the link in your project's description. See LICENSE.
 */

package org.blueos.arona

import android.util.Log
import org.json.JSONObject
import java.io.File
import java.util.Locale

/** The one offline catalog used by all Blue-chan hosts. Its text is read from the matching voice manifest. */
internal object BlueChanDialogue {
    private const val TAG = "BlueOSBlueChan"
    private const val VOICE = "bluechan/voice"
    private const val MAX_MANIFEST_BYTES = 192_000L
    private val languages = setOf("ru", "en", "es", "zh", "ja", "ko", "hi")
    private val badges = mapOf(
        "tap_01" to Pair("14", "!"), "tap_02" to Pair("01", "?"),
        "tap_03" to Pair("02", "~"), "tap_04" to Pair("05", "z"),
        "tap_05" to Pair("05", "!"), "tap_06" to Pair("00", "~"),
        "pat_01" to Pair("10", "<3"), "pat_02" to Pair("03", "<3"),
        "pat_03" to Pair("03", "<3"), "pat_04" to Pair("07", "<3"),
        "pat_05" to Pair("10", "<3"), "shake_01" to Pair("30", "!"),
        "shake_02" to Pair("30", "!"), "fall_01" to Pair("28", "!"),
        "fall_02" to Pair("14", "!")
    )
    private val kinds = mapOf(
        AronaReplies.Kind.TAP to "tap", AronaReplies.Kind.PAT to "pat",
        AronaReplies.Kind.SHAKE to "shake", AronaReplies.Kind.FALL to "fall",
    )
    private data class Entry(val key: String, val text: String, val hasOgg: Boolean)
    private class Catalog(
        val dir: File, val stamp: Long, val bytes: Long, val locales: Map<String, List<Entry>>,
    ) {
        // Per manifest and resolved locale. Never retain a voice/text pair across a reload.
        val rotations = mutableMapOf<String, Rotation>()
    }

    private class Rotation {
        private val remaining = mutableListOf<Entry>()
        private var last: Entry? = null

        fun next(entries: List<Entry>, prefix: String, waking: Boolean): Entry? {
            // Waking uses a fixed line, but the next ordinary tap must not repeat it.
            if (waking) {
                val wake = entries.firstOrNull { it.key == "tap_01" } ?: return null
                remaining.remove(wake)
                last = wake
                return wake
            }
            if (remaining.isEmpty()) {
                entries.filterTo(remaining) { it.key.startsWith(prefix + "_") && it.key != "tap_04" }
                if (remaining.isEmpty()) return null
                remaining.shuffle()
                if (remaining.size > 1 && remaining.last() == last) {
                    java.util.Collections.swap(remaining, 0, remaining.lastIndex)
                }
            }
            return remaining.removeAt(remaining.lastIndex).also { last = it }
        }
    }

    private var cache: Catalog? = null

    /** Locale choice is atomic with line selection. Unknown locales use EN for *both* text and audio. */
    fun language(tag: String): String =
        tag.trim().substringBefore('-').substringBefore('_').lowercase(Locale.ROOT)
            .takeIf { it in languages } ?: "en"

    @Synchronized
    private fun catalog(): Catalog {
        val dir = File(BlueOSMedia.dir(VOICE, "manifest.json"))
        val file = File(dir, "manifest.json")
        val stamp = file.lastModified()
        val bytes = file.length()
        cache?.takeIf { it.dir == dir && it.stamp == stamp && it.bytes == bytes }?.let { return it }
        val table = runCatching {
            if (!file.isFile || bytes !in 1L..MAX_MANIFEST_BYTES) return@runCatching emptyMap()
            val document = JSONObject(file.readText(Charsets.UTF_8))
            val lines = document.getJSONArray("lines")
            val local = linkedMapOf<String, LinkedHashMap<String, Entry>>()
            for (i in 0 until lines.length().coerceAtMost(105)) {
                val row = lines.optJSONObject(i) ?: continue
                val lang = row.optString("locale")
                val key = row.optString("key")
                val text = row.optString("text")
                if (lang !in languages || key !in badges || text.isBlank() || text.length > 240) continue
                // The path is never used verbatim. It must match the validated locale/key pair.
                val base = "$lang/$key"
                val ogg = row.optString("audio") == "$base.ogg"
                local.getOrPut(lang) { linkedMapOf() }
                    .putIfAbsent(key, Entry(key, text, ogg))
            }
            local.mapValues { it.value.values.toList() }
        }.onFailure { Log.w(TAG, "Cannot read the character dialogue catalog", it) }
            .getOrDefault(emptyMap())
        return Catalog(dir, stamp, bytes, table).also { cache = it }
    }

    private val none = AronaReplies.Line(null, null, "", "", "", "", absent = true)

    @Synchronized
    fun pick(kind: AronaReplies.Kind, tag: String): AronaReplies.Line {
        val data = catalog()
        val preferred = language(tag)
        // Missing locale means a complete EN response, never foreign audio over a localized subtitle.
        val lang = if (preferred in data.locales) preferred else "en"
        val entries = data.locales[lang] ?: return none
        val variant = if (kind == AronaReplies.Kind.SLEEP) {
            entries.firstOrNull { it.key == "tap_04" }
        } else {
            val waking = kind == AronaReplies.Kind.SLEEP_WAKE
            val prefix = if (waking) "tap" else kinds[kind] ?: return none
            data.rotations.getOrPut("$lang/$prefix") { Rotation() }.next(entries, prefix, waking)
        } ?: return none
        val (face, badge) = badges.getValue(variant.key)
        val stem = "$lang/${variant.key}"
        val emoji = when (badge) {
            "<3" -> "\u2665"
            "~" -> "\u266a"
            else -> badge
        }
        return AronaReplies.Line(
            voice = null, sfx = null, emo = emoji, ru = "", en = "", ja = "",
            fixedText = variant.text, faceClip = face,
            speechOgg = File(data.dir, "$stem.ogg").takeIf { variant.hasOgg },
        )
    }

    fun voices(tag: String): List<File> {
        val data = catalog()
        val preferred = language(tag)
        val lang = if (preferred in data.locales) preferred else "en"
        return data.locales[lang].orEmpty().filter { it.hasOgg }
            .map { File(data.dir, "$lang/${it.key}.ogg") }.filter(File::isFile)
    }

    /** The Updater's non-spoken status moods use the same existing native Spine expressions. */
    fun face(kind: AronaReplies.Kind, line: AronaReplies.Line): String? =
        line.faceClip ?: when {
            kind == AronaReplies.Kind.FALL -> "28"
            kind == AronaReplies.Kind.SHAKE -> "30"
            line.sfx == "Think" -> "05"
            line.sfx == "Respond" -> "01"
            line.sfx == "Twinkle" -> "03"
            line.sfx == "Exclaim" -> "14"
            line.sfx == "Sweat" -> "07"
            else -> null
        }
}
