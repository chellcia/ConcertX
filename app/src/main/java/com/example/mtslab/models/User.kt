package com.example.mtslab.models

data class User(
    val userID: Int = 0,
    val email: String,
    val username: String,
    val phoneNumber: String,
    val password: String
)