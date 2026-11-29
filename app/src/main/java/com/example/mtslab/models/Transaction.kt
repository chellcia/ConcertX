package com.example.mtslab.models

data class Transaction(
    val transactionID: Int = 0,
    val userID: Int,
    val concertID: Int,
    val quantity: Int
)