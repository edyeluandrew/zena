package com.example.zena.domain.usecase

import com.example.zena.data.model.ZenaIntent
import com.example.zena.data.model.ZenaResult
import com.example.zena.data.repository.ZenaRepository
import javax.inject.Inject

class ProcessVoiceCommandUseCase @Inject constructor(
    private val repository: ZenaRepository
) {

    suspend operator fun invoke(audioFilePath: String): ZenaResult<ZenaIntent> {
        // 1. Detect language from audio
        val languageResult = repository.detectLanguage(audioFilePath)
        val language = when (languageResult) {
            is ZenaResult.Success -> languageResult.data
            is ZenaResult.Error -> return ZenaResult.Error(
                message = languageResult.message,
                spokenError = "Sisobola kukutegeera olulimi. Ddamu oyogere"
            )
            is ZenaResult.Loading -> return ZenaResult.Error(
                message = "Unexpected loading state",
                spokenError = "Waliwo ekikyamu. Ddamu oyogere"
            )
        }

        // 2. Transcribe audio to text
        val transcriptResult = repository.transcribeAudio(audioFilePath)
        val transcript = when (transcriptResult) {
            is ZenaResult.Success -> transcriptResult.data
            is ZenaResult.Error -> return ZenaResult.Error(
                message = transcriptResult.message,
                spokenError = "Sisobola kuwulira by'oyogedde. Ddamu oyogere"
            )
            is ZenaResult.Loading -> return ZenaResult.Error(
                message = "Unexpected loading state",
                spokenError = "Waliwo ekikyamu. Ddamu oyogere"
            )
        }

        // 3. Parse intent from transcript + detected language
        val intentResult = repository.parseIntent(transcript, language)
        return when (intentResult) {
            is ZenaResult.Success -> intentResult
            is ZenaResult.Error -> ZenaResult.Error(
                message = intentResult.message,
                spokenError = intentResult.spokenError
            )
            is ZenaResult.Loading -> ZenaResult.Error(
                message = "Unexpected loading state",
                spokenError = "Waliwo ekikyamu. Ddamu oyogere"
            )
        }
    }
}
