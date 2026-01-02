package com.finance.manager.domain.model

data class Account(
    val id: Long = 0,
    val userId: Long,
    val name: String,
    val balance: Double,
    val currency: String = "UAH", // за замовчуванням гривня
    val type: AccountType,
    val color: String, // hex колір для градієнту
    val icon: String // назва іконки
)

enum class AccountType {
    CASH,      // готівка
    CARD,      // картка
    BANK       // банківський рахунок
}
