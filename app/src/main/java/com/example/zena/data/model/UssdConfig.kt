package com.example.zena.data.model

data class UssdConfig(
    val network: String,        // "MTN" or "AIRTEL"
    val action: String,         // "SEND_MONEY", "CHECK_BALANCE", etc.
    val ussdCode: String,       // "*165#"
    val menuFlow: List<String> = emptyList()  // Steps to navigate the USSD menu
)
