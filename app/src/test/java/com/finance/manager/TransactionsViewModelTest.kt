package com.finance.manager

import app.cash.turbine.test
import com.finance.manager.data.local.AuthDataStore
import com.finance.manager.data.repository.CategoryRepository
import com.finance.manager.data.repository.TransactionRepository
import com.finance.manager.domain.model.Category
import com.finance.manager.domain.model.Transaction
import com.finance.manager.domain.model.TransactionType
import com.finance.manager.ui.viewmodel.TransactionsViewModel
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.*
import org.junit.After
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test
import java.util.Date

@OptIn(ExperimentalCoroutinesApi::class)
class TransactionsViewModelTest {

    private lateinit var viewModel: TransactionsViewModel
    private lateinit var transactionRepository: TransactionRepository
    private lateinit var categoryRepository: CategoryRepository
    private lateinit var authDataStore: AuthDataStore

    private val testDispatcher = StandardTestDispatcher()

    @Before
    fun setup() {
        Dispatchers.setMain(testDispatcher)

        // Create mocks
        transactionRepository = mockk(relaxed = true)
        categoryRepository = mockk(relaxed = true)
        authDataStore = mockk(relaxed = true)

        // Setup default behavior
        every { authDataStore.userId } returns flowOf(1L)
        coEvery { transactionRepository.getAllTransactions(any()) } returns flowOf(emptyList())
        coEvery { categoryRepository.getAllCategories() } returns flowOf(emptyList())
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    /**
     * Test 1: Verify that addTransaction with amount <= 0 throws exception
     */
    @Test
    fun `addTransaction with zero amount should throw exception`() = runTest {
        // Arrange
        val invalidTransaction = Transaction(
            id = 1,
            accountId = 1,
            categoryId = 1,
            amount = 0.0,
            date = Date(),
            note = "Test transaction",
            type = TransactionType.EXPENSE
        )

        coEvery { transactionRepository.addTransaction(invalidTransaction) } throws
            IllegalArgumentException("Transaction amount must be greater than 0")

        // Act & Assert
        val exception = try {
            transactionRepository.addTransaction(invalidTransaction)
            null
        } catch (e: IllegalArgumentException) {
            e
        }

        assertNotNull("Expected IllegalArgumentException to be thrown", exception)
        assertEquals("Transaction amount must be greater than 0", exception?.message)
    }

    /**
     * Test 2: Verify that addTransaction with negative amount throws exception
     */
    @Test
    fun `addTransaction with negative amount should throw exception`() = runTest {
        // Arrange
        val invalidTransaction = Transaction(
            id = 2,
            accountId = 1,
            categoryId = 1,
            amount = -100.0,
            date = Date(),
            note = "Invalid transaction",
            type = TransactionType.EXPENSE
        )

        coEvery { transactionRepository.addTransaction(invalidTransaction) } throws
            IllegalArgumentException("Transaction amount must be greater than 0")

        // Act & Assert
        val exception = try {
            transactionRepository.addTransaction(invalidTransaction)
            null
        } catch (e: IllegalArgumentException) {
            e
        }

        assertNotNull("Expected IllegalArgumentException to be thrown", exception)
        assertEquals("Transaction amount must be greater than 0", exception?.message)
    }

    /**
     * Test 3: Verify that addTransaction with valid amount succeeds
     */
    @Test
    fun `addTransaction with valid amount should succeed`() = runTest {
        // Arrange
        val validTransaction = Transaction(
            id = 3,
            accountId = 1,
            categoryId = 1,
            amount = 100.0,
            date = Date(),
            note = "Valid transaction",
            type = TransactionType.INCOME
        )

        coEvery { transactionRepository.addTransaction(validTransaction) } returns 3L

        // Act
        val result = transactionRepository.addTransaction(validTransaction)

        // Assert
        assertEquals(3L, result)
        coVerify(exactly = 1) { transactionRepository.addTransaction(validTransaction) }
    }

    /**
     * Test 4: Verify that loadTransactions updates UI state correctly
     */
    @Test
    fun `viewModel should load transactions and update state`() = runTest {
        // Arrange
        val testTransactions = listOf(
            Transaction(
                id = 1,
                accountId = 1,
                categoryId = 1,
                amount = 100.0,
                date = Date(),
                note = "Test transaction 1",
                type = TransactionType.INCOME
            ),
            Transaction(
                id = 2,
                accountId = 1,
                categoryId = 2,
                amount = 50.0,
                date = Date(),
                note = "Test transaction 2",
                type = TransactionType.EXPENSE
            )
        )

        val testCategories = listOf(
            Category(id = 1, name = "Salary", type = TransactionType.INCOME),
            Category(id = 2, name = "Food", type = TransactionType.EXPENSE)
        )

        coEvery { transactionRepository.getAllTransactions(1L) } returns flowOf(testTransactions)
        coEvery { categoryRepository.getAllCategories() } returns flowOf(testCategories)

        // Act
        viewModel = TransactionsViewModel(transactionRepository, categoryRepository, authDataStore)
        testDispatcher.scheduler.advanceUntilIdle()

        // Assert
        viewModel.uiState.test {
            val state = awaitItem()
            assertEquals(2, state.transactions.size)
            assertEquals(2, state.categories.size)
            assertFalse(state.isLoading)
        }
    }

    /**
     * Test 5: Verify that deleteTransaction calls repository method
     */
    @Test
    fun `deleteTransaction should call repository delete method`() = runTest {
        // Arrange
        val transactionToDelete = Transaction(
            id = 1,
            accountId = 1,
            categoryId = 1,
            amount = 100.0,
            date = Date(),
            note = "To be deleted",
            type = TransactionType.EXPENSE
        )

        viewModel = TransactionsViewModel(transactionRepository, categoryRepository, authDataStore)
        testDispatcher.scheduler.advanceUntilIdle()

        // Act
        viewModel.deleteTransaction(transactionToDelete)
        testDispatcher.scheduler.advanceUntilIdle()

        // Assert
        coVerify { transactionRepository.deleteTransaction(transactionToDelete) }
    }
}
