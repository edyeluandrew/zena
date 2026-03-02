package com.example.zena.data.remote

import com.example.zena.data.remote.dto.IntentResponse
import com.example.zena.data.remote.dto.SttResponse
import com.example.zena.data.remote.dto.TtsRequest
import okhttp3.MultipartBody
import okhttp3.ResponseBody
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.Multipart
import retrofit2.http.POST
import retrofit2.http.Part
import retrofit2.http.Query

/**
 * Retrofit interface for the Sunbird AI API.
 * Endpoints will be finalized when the backend friend shares the exact API contract.
 */
interface SunbirdApi {

    @Multipart
    @POST("stt")
    suspend fun transcribeAudio(
        @Part audio: MultipartBody.Part,
        @Query("language") language: String = "lug"
    ): Response<SttResponse>

    @POST("intent")
    suspend fun parseIntent(
        @Body body: Map<String, String>
    ): Response<IntentResponse>

    @POST("tts")
    suspend fun synthesizeSpeech(
        @Body request: TtsRequest
    ): Response<ResponseBody>
}
