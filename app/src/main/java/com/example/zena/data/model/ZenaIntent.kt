package com.example.zena.data.model

data class ZenaIntent(
    val action: ActionType,
    val contact: String? = null,
    val phoneNumber: String? = null,
    val amount: Long? = null,
    val message: String? = null,
    val language: String = "lug",       // lug=Luganda, ach=Acholi, nyn=Runyankole
    val confirmed: Boolean = false,
    val rawTranscript: String = "",
    val confirmationPrompt: String = "" // What Zena says before asking "Kkiriza?"
)
