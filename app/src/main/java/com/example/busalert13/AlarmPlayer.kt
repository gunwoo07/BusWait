package com.example.busalert13

import android.content.Context
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.net.Uri
import android.util.Log

class AlarmPlayer(private val context: Context) {
    companion object {
        private const val TAG = "AlarmPlayer"
    }

    private var mediaPlayer: MediaPlayer? = null

    fun playLoop() {
        if (mediaPlayer?.isPlaying == true) return

        stop()

        try {
            val alarmUri = Uri.parse(
                "android.resource://${context.packageName}/${R.raw.alarm}"
            )

            mediaPlayer = MediaPlayer().apply {
                setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_ALARM)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                        .build()
                )

                setDataSource(context, alarmUri)
                isLooping = true
                prepare()
                start()
            }

            Log.d(TAG, "alarm.mp3 반복 재생 시작")
        } catch (e: Exception) {
            Log.e(TAG, "alarm.mp3 재생 실패", e)
            stop()
        }
    }

    fun stop() {
        val player = mediaPlayer ?: return

        try {
            if (player.isPlaying) {
                player.stop()
            }
        } catch (e: Exception) {
            Log.w(TAG, "알람 정지 중 오류", e)
        } finally {
            player.release()
            mediaPlayer = null
            Log.d(TAG, "알람 정지")
        }
    }
}