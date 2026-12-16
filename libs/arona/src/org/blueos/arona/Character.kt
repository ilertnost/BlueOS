/*
 * SPDX-FileCopyrightText: 2026 m89wppy (BlueOS)
 * SPDX-License-Identifier: Apache-2.0
 *
 * Part of BlueOS by m89wppy: https://github.com/m89wppy/BlueOS
 * Reusing this code (as it is, changed or renamed)? Keep this notice, copy NOTICE and say
 * "based on BlueOS by m89wppy" with the link in your project's description. See LICENSE.
 */

package org.blueos.arona

import android.content.ContentResolver

/**
 * Who lives on the lock screen and in the widget. The IDs are persisted, so Arona and Plana keep their
 * original IDs. Blue-chan uses an original, offline Spine rig with the same interaction contract.
 */
enum class Character(
    val id: Int,
    /** Spine model: [dir]/[model].{atlas,skel,png}; [spine] = the folder under /product/media/blueos (BlueOSMedia). */
    private val spine: String,
    val model: String,
    /** Her voice lines, named as on the wiki without the character prefix (Work_In_1.ogg). */
    private val voice: String,
    /** The head bone (the chip beside it, what counts as her body). */
    val head: String,
    /** The mouth attachments' prefix and her open mouths small → wide (she speaks with her voice). */
    val mouthPrefix: String,
    val mouths: List<String>,
    val fullBody: AronaView.Viewport,
    val upperBody: AronaView.Viewport,
    /** Expressions: shaken (spiral eyes), a fall (shocked). */
    val dizzyFace: String,
    val startleFace: String,
    /** The work page scene has Arona sitting at her desk (the widget, «Садится на парту»); none for Plana. */
    val hasDesk: Boolean,
) {
    ARONA(0, "spine/arona", "arona_spr", "arona/voice", "Head",
        "Mouse_", listOf("Mouse_04", "Mouse_13", "Mouse_03"),
        AronaView.FULL_BODY, AronaView.UPPER_BODY, "30", "28", true),
    PLANA(1, "spine/plana", "NP0035_spr", "plana/voice", "Head_set",
        "Mouth_", listOf("Mouth_04", "Mouth_05", "Mouth_08"),
        // measured in spine-models (setup pose bounds; the eye bone at −24, 910 vs Arona's 3, 874)
        AronaView.Viewport(-620f, -848f, 1154f, 2216f), AronaView.Viewport(-357f, 186f, 660f, 1187f), "13", "10", false),
    BLUECHAN(2, "spine/bluechan", "bluechan", "bluechan/voice", "Head",
        "Mouse_", listOf("Mouse_04", "Mouse_13", "Mouse_03"),
        // Spine 4.2.12 sweep of all 47 clips gave x=[-163.2, 166.8], y=[-4.1, 980.7].
        AronaView.Viewport(-176f, -9f, 356f, 1005f), AronaView.Viewport(-169f, 465f, 338f, 530f), "30", "28", false);

    /** Blue-chan works in a roughly half-sized coordinate system; do not shrink the gesture key limits. */
    internal val viewUnitScale: Float get() = if (this == BLUECHAN) fullBody.h / AronaView.FULL_BODY.h else 1f

    val dir: String get() = BlueOSMedia.dir(spine, "$model.skel")
    val voiceDir: String get() = BlueOSMedia.dir(voice)

    /**
     * 0.8: her model is on /product. A public build has no files from the game (vendor/blueos/ASSETS.md: the builder
     * adds them; 0.8.1: or the user, on the phone); without any character everything about her stays off
     * (BlueOSSettings: ARONA_SHOW reads 0).
     */
    val available: Boolean get() = BlueOSMedia.has(spine, "$model.skel")

    /** 0.8.1: she has a desk and its files are there (a user may add her without the work page scene). */
    val deskAvailable: Boolean get() = hasDesk && BlueOSMedia.has("spine/arona_desk", "arona_desk.skel")

    companion object {
        /** Preserve the legacy Arona/Plana fallback. The bundled mascot is always opt-in (ID 2). */
        @JvmStatic
        fun current(cr: ContentResolver): Character {
            val id = BlueOSSettings.int(cr, BlueOSSettings.CHARACTER)
            val chosen = entries.firstOrNull { it.id == id } ?: ARONA
            if (chosen.available) return chosen
            return when {
                ARONA.available -> ARONA
                PLANA.available -> PLANA
                else -> chosen
            }
        }

        /** Any character's files are on this phone. */
        @JvmStatic
        val anyAvailable: Boolean get() = entries.any { it.available }
    }
}
