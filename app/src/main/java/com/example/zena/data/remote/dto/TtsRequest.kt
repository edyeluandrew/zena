package com.example.zena.data.remote.dto

import com.google.gson.annotations.SerializedName

data class TtsRequest(
    @SerializedName("text")
    val text: String,
    @SerializedName("language")
    val language: String = "lug",
    @SerializedName("speaker_id")
    val speakerId: String = "default",
    @SerializedName("audio_format")
    val audioFormat: String = "wav"
)
