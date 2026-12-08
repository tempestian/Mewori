package com.mewori.app.core.media

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioManager
import android.media.SoundPool
import android.os.SystemClock
import com.mewori.app.R
import kotlin.random.Random

class PageTurnSoundPlayer private constructor(context: Context) {

    private val audioManager: AudioManager? =
        context.applicationContext.getSystemService(AudioManager::class.java)
    @Volatile
    private var soundPool: SoundPool? = null
    private var pageTurnId: Int = 0
    private var pencilId: Int = 0
    private var eraserId: Int = 0
    private var checkPopId: Int = 0
    private var softPopId: Int = 0
    private val loadedIds = mutableSetOf<Int>()

    @Volatile
    private var lastDrawSoundAtMs: Long = 0L

    init {
        val attrs = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_MEDIA)
            .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
            .build()

        val pool = SoundPool.Builder()
            .setMaxStreams(4)
            .setAudioAttributes(attrs)
            .build()

        pool.setOnLoadCompleteListener { _, sampleId, status ->
            if (status == 0) {
                synchronized(loadedIds) {
                    loadedIds += sampleId
                }
            }
        }

        val appContext = context.applicationContext
        pageTurnId = pool.load(appContext, R.raw.sfx_page_turn, 1)
        pencilId = pool.load(appContext, R.raw.sfx_pencil_stroke, 1)
        eraserId = pool.load(appContext, R.raw.sfx_eraser, 1)
        checkPopId = pool.load(appContext, R.raw.sfx_check_pop, 1)
        softPopId = pool.load(appContext, R.raw.sfx_soft_pop, 1)
        soundPool = pool
    }

    private fun isMediaAudible(): Boolean {
        val manager = audioManager ?: return true
        return manager.getStreamVolume(AudioManager.STREAM_MUSIC) > 0
    }

    private fun isReady(id: Int): Boolean {
        if (id == 0) return false
        return synchronized(loadedIds) { id in loadedIds }
    }

    fun play() {
        if (!isMediaAudible()) return
        val pool = soundPool ?: return
        if (!isReady(pageTurnId)) return
        pool.play(pageTurnId, 0.26f, 0.26f, 1, 0, 1.0f)
    }

    fun playPencil(force: Boolean = false) {
        if (!isMediaAudible()) return
        val pool = soundPool ?: return
        if (!isReady(pencilId)) return
        val now = SystemClock.elapsedRealtime()
        if (!force && now - lastDrawSoundAtMs < 155L) return
        lastDrawSoundAtMs = now
        val rate = 0.94f + Random.nextFloat() * 0.14f
        pool.play(pencilId, 0.24f, 0.24f, 1, 0, rate)
    }

    fun playEraser(force: Boolean = false) {
        if (!isMediaAudible()) return
        val pool = soundPool ?: return
        if (!isReady(eraserId)) return
        val now = SystemClock.elapsedRealtime()
        if (!force && now - lastDrawSoundAtMs < 150L) return
        lastDrawSoundAtMs = now
        val rate = 0.92f + Random.nextFloat() * 0.14f
        pool.play(eraserId, 0.26f, 0.26f, 1, 0, rate)
    }

    fun playCheckComplete() {
        if (!isMediaAudible()) return
        val pool = soundPool ?: return
        if (!isReady(checkPopId)) return
        pool.play(checkPopId, 0.28f, 0.28f, 1, 0, 1.0f)
    }

    fun playSoftPop() {
        if (!isMediaAudible()) return
        val pool = soundPool ?: return
        if (!isReady(softPopId)) return
        val rate = 0.96f + Random.nextFloat() * 0.08f
        pool.play(softPopId, 0.24f, 0.24f, 1, 0, rate)
    }

    fun release() {
        synchronized(this) {
            soundPool?.release()
            soundPool = null
            synchronized(loadedIds) {
                loadedIds.clear()
            }
            pageTurnId = 0
            pencilId = 0
            eraserId = 0
            checkPopId = 0
            softPopId = 0
        }
        synchronized(Companion) {
            if (instance === this) {
                instance = null
            }
        }
    }

    companion object {
        @Volatile
        private var instance: PageTurnSoundPlayer? = null

        fun get(context: Context): PageTurnSoundPlayer {
            return instance ?: synchronized(this) {
                instance ?: PageTurnSoundPlayer(context.applicationContext).also { instance = it }
            }
        }
    }
}
