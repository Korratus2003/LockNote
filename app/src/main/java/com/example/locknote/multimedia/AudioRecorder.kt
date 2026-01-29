package com.example.locknote.multimedia

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.media.MediaRecorder
import android.os.Build
import androidx.core.content.ContextCompat
import java.io.File
import java.io.IOException

class AudioRecorder(private val context: Context) {

    private var mediaRecorder: MediaRecorder? = null
    private var outputFile: String? = null

    fun startRecording(file: File) {
        if (!hasRecordAudioPermission(context)) {
            throw SecurityException("RECORD_AUDIO permission not granted")
        }

        outputFile = file.absolutePath

        mediaRecorder = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            MediaRecorder(context)
        } else {
            @Suppress("DEPRECATION") // Suppress warning for deprecated constructor
            MediaRecorder()
        }.apply {
            setAudioSource(MediaRecorder.AudioSource.MIC)
            setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
            setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
            setOutputFile(outputFile)
            try {
                prepare()
                start()
            } catch (e: IOException) {
                // Handle prepare or start failure
                releaseRecorder()
                throw e
            }
        }
    }

    fun stopRecording() {
        mediaRecorder?.apply {
            try {
                stop()
                release()
            } catch (e: RuntimeException) {
                // Handle stop failure (e.g., if start was not called successfully)
                releaseRecorder()
                throw e
            }
        }
        mediaRecorder = null
    }

    fun getOutputFile(): String? = outputFile

    private fun releaseRecorder() {
        mediaRecorder?.release()
        mediaRecorder = null
    }

    companion object {
        fun hasRecordAudioPermission(context: Context): Boolean {
            return ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.RECORD_AUDIO
            ) == PackageManager.PERMISSION_GRANTED
        }
    }
}