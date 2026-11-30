package com.example.mtslab.models

data class Transaction(
    val transactionID: Int,
    val userID: Int,
    val concertID: Int,
    val quantity: Int
)