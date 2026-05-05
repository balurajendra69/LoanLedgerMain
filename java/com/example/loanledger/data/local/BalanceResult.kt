package com.example.loanledger.data.local

data class BalanceResult(
    val lent: Double?,
    val borrowed: Double?
) {
    fun total(): Double {
        return (lent ?: 0.0) - (borrowed ?: 0.0)
    }
}
