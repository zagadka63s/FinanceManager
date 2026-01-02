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

// фільтри періоду
enum class PeriodFilter {
    ALL,           // всі
    THIS_WEEK,     // цього тижня
    THIS_MONTH,    // цього місяця
    LAST_MONTH     // минулого місяця
}

// стан фільтрів
data class TransactionFilters(
    val type: TransactionType? = null,  // null = всі
    val categoryId: Long? = null,       // null = всі категорії
    val period: PeriodFilter = PeriodFilter.ALL
)

// стан UI
data class TransactionsUiState(
    val transactions: List<Transaction> = emptyList(),
    val categories: List<Category> = emptyList(),
    val filters: TransactionFilters = TransactionFilters(),
    val isLoading: Boolean = true
)

@HiltViewModel
class TransactionsViewModel @Inject constructor(
    private val transactionRepository: TransactionRepository,
    private val categoryRepository: CategoryRepository,
    private val authDataStore: AuthDataStore
) : ViewModel() {

    private val currentUserId: Flow<Long> = authDataStore.userId.map { it ?: 1L }

    private val _uiState = MutableStateFlow(TransactionsUiState())
    val uiState: StateFlow<TransactionsUiState> = _uiState.asStateFlow()

    init {
        loadData()
    }

    private fun loadData() {
        viewModelScope.launch {
            currentUserId.collectLatest { userId ->
                // завантажуємо категорії та транзакції
                combine(
                    transactionRepository.getAllTransactions(userId),
                    categoryRepository.getAllCategories()
                ) { transactions, categories ->
                    val filteredTransactions = applyFilters(transactions, _uiState.value.filters)
                    TransactionsUiState(
                        transactions = filteredTransactions,
                        categories = categories,
                        filters = _uiState.value.filters,
                        isLoading = false
                    )
                }.collectLatest { state ->
                    _uiState.value = state
                }
            }
        }
    }

    // застосування фільтрів
    private fun applyFilters(
        transactions: List<Transaction>,
        filters: TransactionFilters
    ): List<Transaction> {
        var filtered = transactions

        // фільтр по типу
        if (filters.type != null) {
            filtered = filtered.filter { it.type == filters.type }
        }

        // фільтр по категорії
        if (filters.categoryId != null) {
            filtered = filtered.filter { it.categoryId == filters.categoryId }
        }

        // фільтр по періоду
        filtered = when (filters.period) {
            PeriodFilter.THIS_WEEK -> {
                val (start, end) = getCurrentWeekDateRange()
                filtered.filter { it.date in start..end }
            }
            PeriodFilter.THIS_MONTH -> {
                val (start, end) = getCurrentMonthDateRange()
                filtered.filter { it.date in start..end }
            }
            PeriodFilter.LAST_MONTH -> {
                val (start, end) = getLastMonthDateRange()
                filtered.filter { it.date in start..end }
            }
            PeriodFilter.ALL -> filtered
        }

        // сортуємо по даті (новіші спочатку)
        return filtered.sortedByDescending { it.date }
    }

    // зміна фільтру типу
    fun onTypeFilterChange(type: TransactionType?) {
        val newFilters = _uiState.value.filters.copy(type = type)
        updateFilters(newFilters)
    }

    // зміна фільтру категорії
    fun onCategoryFilterChange(categoryId: Long?) {
        val newFilters = _uiState.value.filters.copy(categoryId = categoryId)
        updateFilters(newFilters)
    }

    // зміна фільтру періоду
    fun onPeriodFilterChange(period: PeriodFilter) {
        val newFilters = _uiState.value.filters.copy(period = period)
        updateFilters(newFilters)
    }

    // оновлення фільтрів
    private fun updateFilters(filters: TransactionFilters) {
        viewModelScope.launch {
            currentUserId.first { userId ->
                transactionRepository.getAllTransactions(userId).first { transactions ->
                    val filteredTransactions = applyFilters(transactions, filters)
                    _uiState.value = _uiState.value.copy(
                        transactions = filteredTransactions,
                        filters = filters
                    )
                    true
                }
                true
            }
        }
    }

    // видалення транзакції
    fun deleteTransaction(transaction: Transaction) {
        viewModelScope.launch {
            try {
                transactionRepository.deleteTransaction(transaction)
            } catch (e: Exception) {
                // обробка помилок
            }
        }
    }

    // скидання фільтрів
    fun resetFilters() {
        updateFilters(TransactionFilters())
    }

    // діапазон дат для поточного тижня
    private fun getCurrentWeekDateRange(): Pair<Date, Date> {
        val calendar = Calendar.getInstance()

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
        calendar.set(Calendar.MILLISECOND, 999)
        val endDate = calendar.time

        return Pair(startDate, endDate)
    }

    // діапазон дат для поточного місяця
    private fun getCurrentMonthDateRange(): Pair<Date, Date> {
        val calendar = Calendar.getInstance()

        calendar.set(Calendar.DAY_OF_MONTH, 1)
        calendar.set(Calendar.HOUR_OF_DAY, 0)
        calendar.set(Calendar.MINUTE, 0)
        calendar.set(Calendar.SECOND, 0)
        calendar.set(Calendar.MILLISECOND, 0)
        val startDate = calendar.time

        calendar.set(Calendar.DAY_OF_MONTH, calendar.getActualMaximum(Calendar.DAY_OF_MONTH))
        calendar.set(Calendar.HOUR_OF_DAY, 23)
        calendar.set(Calendar.MINUTE, 59)
        calendar.set(Calendar.SECOND, 59)
        calendar.set(Calendar.MILLISECOND, 999)
        val endDate = calendar.time

        return Pair(startDate, endDate)
    }

    // діапазон дат для минулого місяця
    private fun getLastMonthDateRange(): Pair<Date, Date> {
        val calendar = Calendar.getInstance()
        calendar.add(Calendar.MONTH, -1)

        calendar.set(Calendar.DAY_OF_MONTH, 1)
        calendar.set(Calendar.HOUR_OF_DAY, 0)
        calendar.set(Calendar.MINUTE, 0)
        calendar.set(Calendar.SECOND, 0)
        calendar.set(Calendar.MILLISECOND, 0)
        val startDate = calendar.time

        calendar.set(Calendar.DAY_OF_MONTH, calendar.getActualMaximum(Calendar.DAY_OF_MONTH))
        calendar.set(Calendar.HOUR_OF_DAY, 23)
        calendar.set(Calendar.MINUTE, 59)
        calendar.set(Calendar.SECOND, 59)
        calendar.set(Calendar.MILLISECOND, 999)
        val endDate = calendar.time

        return Pair(startDate, endDate)
    }
}
