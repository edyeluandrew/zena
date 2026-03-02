package com.example.zena.data.remote.dto

import com.google.gson.annotations.SerializedName

data class IntentResponse(
    @SerializedName("action")
    val action: String,
    @SerializedName("contact")
    val contact: String? = null,
    @SerializedName("phone_number")
    val phoneNumber: String? = null,
    @SerializedName("amount")
    val amount: Long? = null,
    @SerializedName("message")
    val message: String? = null,
    @SerializedName("language")
    val language: String = "lug",
    @SerializedName("confirmation_prompt")
    val confirmationPrompt: String = ""
)
