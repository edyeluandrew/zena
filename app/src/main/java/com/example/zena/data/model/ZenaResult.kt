package com.example.zena.data.model

sealed class ZenaResult<out T> {
    data class Success<T>(val data: T) : ZenaResult<T>()
    data class Error(
        val message: String,
        val spokenError: String  // What Zena speaks to the user in their language
    ) : ZenaResult<Nothing>()
    object Loading : ZenaResult<Nothing>()
}
