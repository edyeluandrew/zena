package com.example.zena.data.remote.dto

import com.google.gson.annotations.SerializedName

data class SttResponse(
    @SerializedName("transcript")
    val transcript: String,
    @SerializedName("confidence")
    val confidence: Double = 0.0,
    @SerializedName("language")
    val language: String = "lug",
    @SerializedName("audio_duration")
    val audioDuration: Double = 0.0
)
