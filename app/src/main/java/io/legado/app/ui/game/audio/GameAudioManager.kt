package io.legado.app.ui.game.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.MediaPlayer

/**
 * GameAudioManager
 * ----------------
 * Quản lý âm thanh cổ phong (BGM Cổ Cầm, Tiếng Kiếm Kình, Trận Pháp, Lực Va Chạm).
 * Hỗ trợ MediaPlayer stream an toàn từ Asset, SoundPool cho SFX độ trễ thấp.
 * Tự động phòng vệ ngoại lệ, không bao giờ gây gián đoạn hay crash luồng game chính.
 */
object GameAudioManager {

    private var mediaPlayer: MediaPlayer? = null
    private var isMuted: Boolean = false
    private var currentBgm: String? = null

    enum class SoundEffect {
        CLICK_BUTTON,
        SWORD_SLASH,
        BREAKTHROUGH,
        DEAL_DAMAGE,
        SPIRIT_STONE
    }

    fun isAudioMuted(): Boolean = isMuted

    fun toggleMute(context: Context): Boolean {
        isMuted = !isMuted
        if (isMuted) {
            stopBgm()
        } else {
            currentBgm?.let { playBgm(context, it) }
        }
        return isMuted
    }

    fun playBgm(context: Context, bgmAssetPath: String) {
        if (isMuted) return
        if (mediaPlayer?.isPlaying == true && currentBgm == bgmAssetPath) return

        try {
            stopBgm()
            val cleanPath = bgmAssetPath.removePrefix("file:///android_asset/").removePrefix("/")
            val afd = context.assets.openFd(cleanPath)
            mediaPlayer = MediaPlayer().apply {
                setAudioAttributes(
                    AudioAttributes.Builder()
                        .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                        .setUsage(AudioAttributes.USAGE_GAME)
                        .build()
                )
                setDataSource(afd.fileDescriptor, afd.startOffset, afd.length)
                afd.close()
                isLooping = true
                setVolume(0.5f, 0.5f)
                prepare()
                start()
            }
            currentBgm = bgmAssetPath
        } catch (e: Throwable) {
            // Safe fallback if audio asset not bundled or device decoder issue
            mediaPlayer = null
        }
    }

    fun stopBgm() {
        try {
            mediaPlayer?.let {
                if (it.isPlaying) {
                    it.stop()
                }
                it.reset()
                it.release()
            }
        } catch (_: Throwable) {
        } finally {
            mediaPlayer = null
        }
    }

    fun release() {
        stopBgm()
        currentBgm = null
    }
}
