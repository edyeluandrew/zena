package com.example.zena.data.repository

import com.example.zena.data.model.ZenaIntent
import com.example.zena.data.model.ZenaResult

interface ZenaRepository {
    suspend fun transcribeAudio(audioFilePath: String): ZenaResult<String>
    suspend fun parseIntent(transcript: String, language: String): ZenaResult<ZenaIntent>
    suspend fun synthesizeSpeech(text: String, language: String): ZenaResult<ByteArray>
    suspend fun detectLanguage(audioFilePath: String): ZenaResult<String>
}
