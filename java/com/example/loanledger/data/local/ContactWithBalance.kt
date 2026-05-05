package com.example.loanledger.data.local

data class ContactWithBalance(
    val id: Int,
    val name: String,
    val phone: String,
    val createdAt: Long,
    val netBalance: Double
)
