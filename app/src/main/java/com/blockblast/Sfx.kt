package com.blockblast

import android.content.Context
import android.media.AudioAttributes
import android.media.SoundPool

class Sfx(ctx: Context) {
    private val sp = SoundPool.Builder().setMaxStreams(6).setAudioAttributes(
        AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_GAME).setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION).build()).build()
    private val ids = HashMap<String, Int>()
    var on = true
    init {
        for (n in listOf("pick", "place", "clear1", "clear2", "clear3", "clear4", "oops", "over", "perfect", "tick", "click")) {
            val r = ctx.resources.getIdentifier(n, "raw", ctx.packageName)
            if (r != 0) ids[n] = sp.load(ctx, r, 1)
        }
    }
    fun play(n: String, rate: Float = 1f, vol: Float = 1f) { if (on) ids[n]?.let { sp.play(it, vol, vol, 1, 0, rate.coerceIn(.5f, 2f)) } }
    fun release() = sp.release()
}
