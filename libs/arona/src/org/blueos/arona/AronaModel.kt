/*
 * SPDX-FileCopyrightText: 2026 m89wppy (BlueOS)
 * SPDX-License-Identifier: Apache-2.0
 *
 * Part of BlueOS by m89wppy: https://github.com/m89wppy/BlueOS
 * Reusing this code (as it is, changed or renamed)? Keep this notice, copy NOTICE and say
 * "based on BlueOS by m89wppy" with the link in your project's description. See LICENSE.
 */

package org.blueos.arona

import android.os.Handler
import android.os.Looper
import android.util.Log
import com.badlogic.gdx.files.FileHandle
import com.esotericsoftware.spine.Skeleton
import com.esotericsoftware.spine.SkeletonBinary
import com.esotericsoftware.spine.SkeletonData
import com.esotericsoftware.spine.Skin
import com.esotericsoftware.spine.android.AndroidAtlasAttachmentLoader
import com.esotericsoftware.spine.android.AndroidSkeletonDrawable
import com.esotericsoftware.spine.android.AndroidTextureAtlas
import com.esotericsoftware.spine.attachments.AttachmentLoader
import com.esotericsoftware.spine.attachments.BoundingBoxAttachment
import com.esotericsoftware.spine.attachments.ClippingAttachment
import com.esotericsoftware.spine.attachments.MeshAttachment
import com.esotericsoftware.spine.attachments.PathAttachment
import com.esotericsoftware.spine.attachments.PointAttachment
import com.esotericsoftware.spine.attachments.RegionAttachment
import com.esotericsoftware.spine.attachments.Sequence
import java.io.File
import java.util.concurrent.Executors

/**
 * Spine models on /product or imported by the user: original Blue-chan, Arona, Plana and Arona at her desk.
 * Each is loaded once per process off the main thread; every
 * view gets its own skeleton + animation state but shares the atlas bitmaps and data.
 */
object AronaModel {
    private const val TAG = "BlueOSArona"
    /** 0.8.1: on /product or added by the user (BlueOSMedia). */
    val DESK_DIR: String get() = BlueOSMedia.dir("spine/arona_desk", "arona_desk.skel")

    private class Model(val atlas: AndroidTextureAtlas, val data: SkeletonData)

    private val io = Executors.newSingleThreadExecutor { r -> Thread(r, "BlueOSAronaLoad").apply { isDaemon = true } }
    private val main = Handler(Looper.getMainLooper())
    private val models = HashMap<String, Model>()
    private val waiting = HashMap<String, MutableList<(AndroidSkeletonDrawable?) -> Unit>>()

    /** Main thread only. [onReady] gets a new drawable on the main thread, or null if the model is missing. */
    fun newDrawable(onReady: (AndroidSkeletonDrawable?) -> Unit) = newDrawable(Character.ARONA, onReady)

    fun newDrawable(c: Character, onReady: (AndroidSkeletonDrawable?) -> Unit) {
        // one character at a time: the other one's bitmaps (~16 MB) go once nobody draws her any more
        Character.values().filter { it != c }.forEach { models.remove(key(it.dir, it.model)) }
        load(c.dir, c.model, lenient = false, onReady)
    }

    /** Arona at her desk: only her and the desk are in the atlas, the rest of the scene's attachments are skipped. */
    fun newDesk(onReady: (AndroidSkeletonDrawable?) -> Unit) = load(DESK_DIR, "arona_desk", lenient = true, onReady)

    private fun key(dir: String, name: String) = "$dir/$name"

    private fun load(dir: String, name: String, lenient: Boolean, onReady: (AndroidSkeletonDrawable?) -> Unit) {
        val k = key(dir, name)
        models[k]?.let { onReady(AndroidSkeletonDrawable(it.atlas, it.data)); return }
        val list = waiting.getOrPut(k) { mutableListOf() }
        list += onReady
        if (list.size > 1) return                                         // already loading
        io.execute {
            val m = try {
                val atlas = BlueOSLobbies.fixBlend(AndroidTextureAtlas.fromFile(File(dir, "$name.atlas")))
                val loader: AttachmentLoader = AndroidAtlasAttachmentLoader(atlas).let { if (lenient) Lenient(it) else it }
                Model(atlas, SkeletonBinary(loader).readSkeletonData(FileHandle(File(dir, "$name.skel"))))
            } catch (t: Throwable) {
                Log.e(TAG, "Can't load $name from $dir", t)
                null
            }
            main.post {
                if (m != null) models[k] = m
                val callbacks = waiting.remove(k).orEmpty()
                callbacks.forEach { it(m?.let { AndroidSkeletonDrawable(it.atlas, it.data) }) }
            }
        }
    }

    /** Attachments whose image isn't in the atlas are left out instead of failing the whole model. */
    private class Lenient(private val base: AndroidAtlasAttachmentLoader) : AttachmentLoader {
        override fun newRegionAttachment(skin: Skin?, name: String?, path: String?, sequence: Sequence?): RegionAttachment? =
            try { base.newRegionAttachment(skin, name, path, sequence) } catch (e: RuntimeException) { null }
        override fun newMeshAttachment(skin: Skin?, name: String?, path: String?, sequence: Sequence?): MeshAttachment? =
            try { base.newMeshAttachment(skin, name, path, sequence) } catch (e: RuntimeException) { null }
        override fun newBoundingBoxAttachment(skin: Skin?, name: String?): BoundingBoxAttachment? =
            base.newBoundingBoxAttachment(skin, name)
        override fun newClippingAttachment(skin: Skin?, name: String?): ClippingAttachment? =
            base.newClippingAttachment(skin, name)
        override fun newPathAttachment(skin: Skin?, name: String?): PathAttachment? = base.newPathAttachment(skin, name)
        override fun newPointAttachment(skin: Skin?, name: String?): PointAttachment? = base.newPointAttachment(skin, name)
    }
}

/**
 * Add a little weight to Blue-chan's Idle_01. Her authored hip and chest turn in opposite
 * directions and nearly cancel at eye level. Let the shoulders lead a change of stance, then
 * the head, then the hair. The original track still owns her breath, feet and facial features.
 */
internal class BlueChanIdle(sk: Skeleton) {
    private val chest = sk.findBone("Spine_Upper")
    private val shoulders = BlueChanPart(sk, "Spine_Upper")
    private val head = BlueChanPart(sk, "Head")
    private val left = BlueChanPart(sk, "Hair_Side_L_2")
    private val right = BlueChanPart(sk, "Hair_Side_R_2")
    private val tuft = BlueChanPart(sk, "Ahoge_2")
    private val halo = BlueChanPart(sk, "Halo_Root")

    private var time = 0f
    private var mix = 0f

    fun restore() {
        shoulders.restore()
        head.restore()
        left.restore()
        right.restore()
        tuft.restore()
        halo.restore()
    }

    /** Apply on top of the fresh Spine pose, before tilt. Yield smoothly to gestures and reactions. */
    fun apply(dt: Float, active: Boolean) {
        val chest = chest ?: return
        mix = (mix + dt * if (active) 2f else -3f).coerceIn(0f, 1f)
        if (mix == 0f) return
        time = (time + dt) % 12f
        val strength = smooth(mix)
        val weight = lean(time) * strength
        val turn = lean(time - 0.14f) * strength
        val drag = lean(time - 0.34f) * strength - turn

        // Reuse the asymmetric inhalations of Idle_01 rather than bobbing the whole skeleton.
        val breath = (chest.y - chest.data.y).coerceIn(-0.33f, 0.49f) * strength
        shoulders.move(2.2f * weight, 1.4f * breath, -0.68f * weight)
        head.move(roll = -1.02f * turn)
        val trail = 1.1f * turn + 4f * drag
        left.move(roll = trail)
        right.move(roll = trail)
        tuft.move(roll = -3f * drag)
        halo.move(3.7f * drag, 0.65f * strength + breath, 0.3f * turn)
    }

    // Unequal holds and a shorter third lean, out of phase with the 6.67 s authored loop.
    private fun lean(t: Float): Float =
        hold(t, 0f, 1.24f, 1.58f, 2.88f) -
            0.84f * hold(t, 2.10f, 3.80f, 4.35f, 5.75f) +
            0.56f * hold(t, 5.25f, 6.60f, 6.85f, 8.35f) -
            hold(t, 7.86f, 9.12f, 9.80f, 11.38f)

    private fun hold(t: Float, start: Float, inEnd: Float, outStart: Float, end: Float) = when {
        t <= start || t >= end -> 0f
        t < inEnd -> smooth((t - start) / (inEnd - start))
        t > outStart -> smooth((end - t) / (end - outStart))
        else -> 1f
    }

    private fun smooth(t: Float) = t * t * (3f - 2f * t)
}

/** Reversible local offset on one drawable, never on the shared Spine setup data. */
internal class BlueChanPart(sk: Skeleton, name: String) {
    private val bone = sk.findBone(name)
    private var baseX = 0f
    private var baseY = 0f
    private var baseRoll = 0f
    private var moved = false

    fun move(x: Float = 0f, y: Float = 0f, roll: Float = 0f) {
        val b = bone ?: return
        baseX = b.x
        baseY = b.y
        baseRoll = b.rotation
        moved = true
        b.x = baseX + x
        b.y = baseY + y
        b.rotation = baseRoll + roll
    }

    fun restore() {
        val b = bone ?: return
        if (!moved) return
        b.x = baseX
        b.y = baseY
        b.rotation = baseRoll
        moved = false
    }
}
