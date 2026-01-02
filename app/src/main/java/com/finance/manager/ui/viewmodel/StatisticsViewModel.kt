package com.finance.manager.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.finance.manager.data.local.AuthDataStore
import com.finance.manager.data.repository.CategoryRepository
import com.finance.manager.data.repository.TransactionRepository
import com.finance.manager.domain.model.Category
import com.finance.manager.domain.model.Transaction
import com.finance.manager.domain.model.TransactionType
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.util.*
import javax.inject.Inject

// період для статистики
enum class StatisticsPeriod {
    WEEK,      // тиждень
    MONTH,     // місяць
    YEAR       // рік
}

// витрати по категорії
data class CategoryExpense(
    val category: Category,
    val amount: Double,
    val percentage: Float  // відсоток від загальних витрат
)

// дохід/витрата по дню/місяцю
data class PeriodData(
    val label: String,      // назва дня/місяця
    val income: Double,     // дохід
    val expense: Double     // витрата
)

// загальна статистика
data class TotalStats(
    val totalIncome: Double,
    val totalExpense: Double,
    val difference: Double
)

// стан UI
data class StatisticsUiState(
    val period: StatisticsPeriod = StatisticsPeriod.MONTH,
    val categoryExpenses: List<CategoryExpense> = emptyList(),
    val periodData: List<PeriodData> = emptyList(),
    val totalStats: TotalStats = TotalStats(0.0, 0.0, 0.0),
    val topCategories: List<CategoryExpense> = emptyList(),
    val isLoading: Boolean = true
)

@HiltViewModel
class StatisticsViewModel @Inject constructor(
    private val transactionRepository: TransactionRepository,
    private val categoryRepository: CategoryRepository,
    private val authDataStore: AuthDataStore
) : ViewModel() {

    private val currentUserId: Flow<Long> = authDataStore.userId.map { it ?: 1L }

    private val _uiState = MutableStateFlow(StatisticsUiState())
    val uiState: StateFlow<StatisticsUiState> = _uiState.asStateFlow()

    init {
        loadData()
    }

    private fun loadData() {
        viewModelScope.launch {
            currentUserId.collectLatest { userId ->
                combine(
                    transactionRepository.getAllTransactions(userId),
                    categoryRepository.getAllCategories()
                ) { transactions, categories ->
                    calculateStatistics(transactions, categories, _uiState.value.period)
                }.collectLatest { state ->
                    _uiState.value = state
                }
            }
        }
    }

    // зміна періоду
    fun onPeriodChange(period: StatisticsPeriod) {
        viewModelScope.launch {
            currentUserId.first { userId ->
                transactionRepository.getAllTransactions(userId).first { transactions ->
                    categoryRepository.getAllCategories().first { categories ->
                        _uiState.value = calculateStatistics(transactions, categories, period)
                        true
                    }
                }
                true
            }
        }
    }

    // розрахунок всієї статистики
    private fun calculateStatistics(
        transactions: List<Transaction>,
        categories: List<Category>,
        period: StatisticsPeriod
    ): StatisticsUiState {
        // фільтруємо транзакції по періоду
        val (startDate, endDate) = getDateRangeForPeriod(period)
        val filteredTransactions = transactions.filter { it.date in startDate..endDate }

        // витрати по категоріях
        val categoryExpenses = calculateCategoryExpenses(filteredTransactions, categories)

        // дані по днях/місяцях
        val periodData = calculatePeriodData(filteredTransactions, period)

        // загальна статистика
        val totalIncome = filteredTransactions
            .filter { it.type == TransactionType.INCOME }
            .sumOf { it.amount }
        val totalExpense = filteredTransactions
            .filter { it.type == TransactionType.EXPENSE }
            .sumOf { it.amount }

        // топ 5 категорій
        val topCategories = categoryExpenses.take(5)

        return StatisticsUiState(
            period = period,
            categoryExpenses = categoryExpenses,
            periodData = periodData,
            totalStats = TotalStats(totalIncome, totalExpense, totalIncome - totalExpense),
            topCategories = topCategories,
            isLoading = false
        )
    }

    // розрахунок витрат по категоріях
    private fun calculateCategoryExpenses(
        transactions: List<Transaction>,
        categories: List<Category>
    ): List<CategoryExpense> {
        // фільтруємо тільки витрати
        val expenses = transactions.filter { it.type == TransactionType.EXPENSE }
        val totalExpense = expenses.sumOf { it.amount }

        if (totalExpense == 0.0) return emptyList()

        // групуємо по категоріях
        val expensesByCategory = expenses.groupBy { it.categoryId }

        return expensesByCategory.map { (categoryId, transactions) ->
            val category = categories.find { it.id == categoryId }
                ?: Category(id = categoryId, name = "Інше", icon = "help", color = "#999999", type = TransactionType.EXPENSE)
            val amount = transactions.sumOf { it.amount }
            val percentage = (amount / totalExpense * 100).toFloat()

            CategoryExpense(category, amount, percentage)
        }.sortedByDescending { it.amount }
    }

    // розрахунок доходів/витрат по днях або місяцях
    private fun calculatePeriodData(
        transactions: List<Transaction>,
        period: StatisticsPeriod
    ): List<PeriodData> {
        return when (period) {
            StatisticsPeriod.WEEK -> calculateWeekData(transactions)
            StatisticsPeriod.MONTH -> calculateMonthData(transactions)
            StatisticsPeriod.YEAR -> calculateYearData(transactions)
        }
    }

    // дані по днях тижня
    private fun calculateWeekData(transactions: List<Transaction>): List<PeriodData> {
        val calendar = Calendar.getInstance()
        val today = calendar.get(Calendar.DAY_OF_WEEK)

        // створюємо список днів тижня
        val daysOfWeek = listOf("Пн", "Вт", "Ср", "Чт", "Пт", "Сб", "Нд")

        return daysOfWeek.mapIndexed { index, dayName ->
            val dayOfWeek = if (index == 6) Calendar.SUNDAY else Calendar.MONDAY + index

            // фільтруємо транзакції цього дня
            val dayTransactions = transactions.filter { transaction ->
                val transactionCalendar = Calendar.getInstance()
                transactionCalendar.time = transaction.date
                transactionCalendar.get(Calendar.DAY_OF_WEEK) == dayOfWeek
            }

            val income = dayTransactions
                .filter { it.type == TransactionType.INCOME }
                .sumOf { it.amount }
            val expense = dayTransactions
                .filter { it.type == TransactionType.EXPENSE }
                .sumOf { it.amount }

            PeriodData(dayName, income, expense)
        }
    }

    // дані по днях місяця
    private fun calculateMonthData(transactions: List<Transaction>): List<PeriodData> {
        val calendar = Calendar.getInstance()
        val daysInMonth = calendar.getActualMaximum(Calendar.DAY_OF_MONTH)

        return (1..daysInMonth).map { day ->
            // фільтруємо транзакції цього дня
            val dayTransactions = transactions.filter { transaction ->
                val transactionCalendar = Calendar.getInstance()
                transactionCalendar.time = transaction.date
                transactionCalendar.get(Calendar.DAY_OF_MONTH) == day
            }

            val income = dayTransactions
                .filter { it.type == TransactionType.INCOME }
                .sumOf { it.amount }
            val expense = dayTransactions
                .filter { it.type == TransactionType.EXPENSE }
                .sumOf { it.amount }

            PeriodData(day.toString(), income, expense)
        }
    }

    // дані по місяцях року
    private fun calculateYearData(transactions: List<Transaction>): List<PeriodData> {
        val monthNames = listOf(
            "Січ", "Лют", "Бер", "Кві", "Тра", "Чер",
            "Лип", "Сер", "Вер", "Жов", "Лис", "Гру"
        )

        return monthNames.mapIndexed { index, monthName ->
            // фільтруємо транзакції цього місяця
            val monthTransactions = transactions.filter { transaction ->
                val transactionCalendar = Calendar.getInstance()
                transactionCalendar.time = transaction.date
                transactionCalendar.get(Calendar.MONTH) == index
            }

            val income = monthTransactions
                .filter { it.type == TransactionType.INCOME }
                .sumOf { it.amount }
            val expense = monthTransactions
                .filter { it.type == TransactionType.EXPENSE }
                .sumOf { it.amount }

            PeriodData(monthName, income, expense)
        }
    }

    // діапазон дат для періоду
    private fun getDateRangeForPeriod(period: StatisticsPeriod): Pair<Date, Date> {
        val calendar = Calendar.getInstance()

        return when (period) {
            StatisticsPeriod.WEEK -> {
                // початок тижня (понеділок)
                calendar.set(Calendar.DAY_OF_WEEK, Calendar.MONDAY)
                calendar.set(Calendar.HOUR_OF_DAY, 0)
                calendar.set(Calendar.MINUTE, 0)
                calendar.set(Calendar.SECOND, 0)
                calendar.set(Calendar.MILLISECOND, 0)
                val startDate = calendar.time

                // кінець тижня (неділя)
                calendar.set(Calendar.DAY_OF_WEEK, Calendar.SUNDAY)
                calendar.set(Calendar.HOUR_OF_DAY, 23)
                calendar.set(Calendar.MINUTE, 59)
                calendar.set(Calendar.SECOND, 59)
                val endDate = calendar.time

                Pair(startDate, endDate)
            }
            StatisticsPeriod.MONTH -> {
                // початок місяця
                calendar.set(Calendar.DAY_OF_MONTH, 1)
                calendar.set(Calendar.HOUR_OF_DAY, 0)
                calendar.set(Calendar.MINUTE, 0)
                calendar.set(Calendar.SECOND, 0)
                calendar.set(Calendar.MILLISECOND, 0)
                val startDate = calendar.time

                // кінець місяця
                calendar.set(Calendar.DAY_OF_MONTH, calendar.getActualMaximum(Calendar.DAY_OF_MONTH))
                calendar.set(Calendar.HOUR_OF_DAY, 23)
                calendar.set(Calendar.MINUTE, 59)
                calendar.set(Calendar.SECOND, 59)
                val endDate = calendar.time

                Pair(startDate, endDate)
            }
            StatisticsPeriod.YEAR -> {
                // початок року
                calendar.set(Calendar.DAY_OF_YEAR, 1)
                calendar.set(Calendar.HOUR_OF_DAY, 0)
                calendar.set(Calendar.MINUTE, 0)
                calendar.set(Calendar.SECOND, 0)
                calendar.set(Calendar.MILLISECOND, 0)
                val startDate = calendar.time

                // кінець року
                calendar.set(Calendar.DAY_OF_YEAR, calendar.getActualMaximum(Calendar.DAY_OF_YEAR))
                calendar.set(Calendar.HOUR_OF_DAY, 23)
                calendar.set(Calendar.MINUTE, 59)
                calendar.set(Calendar.SECOND, 59)
                val endDate = calendar.time

                Pair(startDate, endDate)
            }
        }
    }
}
