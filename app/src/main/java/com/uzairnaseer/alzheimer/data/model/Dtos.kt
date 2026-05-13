package com.uzairnaseer.alzheimer.data.model

data class UserDto(
    val id: Int,
    val username: String
)

data class LoginResponse(
    val message: String,
    val user: UserDto? = null,
    val error: String? = null
)

data class RegisterResponse(
    val message: String? = null,
    val error: String? = null
)

data class PredictionDto(
    val id: Int,
    val image_filename: String,
    val predicted_class: String,
    val confidence: Double,
    val timestamp: String
)

data class UploadResponse(
    val id: Int? = null,
    val predicted_class: String? = null,
    val confidence: Double? = null,
    val timestamp: String? = null,
    val error: String? = null
)
