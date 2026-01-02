package com.finance.manager.domain.model

import androidx.room.Entity
import androidx.room.PrimaryKey
import java.util.Date

// період бюджету
enum class BudgetPeriod {
    MONTH,     // місяць
    WEEK,      // тиждень
    YEAR       // рік
}

@Entity(tableName = "budgets")
data class Budget(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val userId: Long,              // id користувача
    val categoryId: Long,          // id категорії
    val amount: Double,            // ліміт бюджету
    val period: BudgetPeriod,      // період бюджету
    val startDate: Date            // дата початку
)
