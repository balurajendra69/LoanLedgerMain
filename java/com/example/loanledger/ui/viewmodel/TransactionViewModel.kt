package com.example.loanledger.ui.viewmodel

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.loanledger.data.local.AppDatabase
import com.example.loanledger.data.local.Contact
import com.example.loanledger.data.local.Transaction
import com.example.loanledger.data.repository.LoanRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class TransactionViewModel(
    private val repository: LoanRepository,
    private val contactId: Int
) : ViewModel() {

    var contact by mutableStateOf<Contact?>(null)
        private set

    var balance by mutableDoubleStateOf(0.0)
        private set

    var showAddDialog by mutableStateOf(false)
        private set

    var transactionToDelete by mutableStateOf<Transaction?>(null)
        private set

    var transactionToEdit by mutableStateOf<Transaction?>(null)
        private set

    // NEW: Selection mode state
    var isSelectionMode by mutableStateOf(false)
        private set

    // NEW: Selected transaction IDs
    private val _selectedTransactions = MutableStateFlow<Set<Int>>(emptySet())
    val selectedTransactions: StateFlow<Set<Int>> = _selectedTransactions.asStateFlow()

    private var lastDeletedTransaction: Transaction? = null

    private val _snackbarMessage = MutableStateFlow<String?>(null)
    val snackbarMessage: StateFlow<String?> = _snackbarMessage.asStateFlow()

    val transactions: Flow<List<Transaction>> = repository.getTransactions(contactId)

    init {
        loadContact()
        refreshBalance()
    }

    fun loadContact() {
        viewModelScope.launch {
            contact = repository.getContactById(contactId)
        }
    }

    fun refreshBalance() {
        viewModelScope.launch {
            balance = repository.getBalance(contactId).total()
        }
    }

    fun updateShowAddDialog(show: Boolean) {
        showAddDialog = show
    }

    fun updateTransactionToDelete(transaction: Transaction?) {
        transactionToDelete = transaction
    }

    fun updateTransactionToEdit(transaction: Transaction?) {
        transactionToEdit = transaction
    }

    // NEW: Toggle selection mode
    fun toggleSelectionMode() {
        isSelectionMode = !isSelectionMode
        if (!isSelectionMode) {
            _selectedTransactions.value = emptySet()
        }
    }

    // NEW: Toggle individual transaction selection
    fun toggleTransactionSelection(transaction: Transaction) {
        val current = _selectedTransactions.value.toMutableSet()
        if (current.contains(transaction.id)) {
            current.remove(transaction.id)
        } else {
            current.add(transaction.id)
        }
        _selectedTransactions.value = current
        if (current.isEmpty()) {
            isSelectionMode = false
        }
    }

    // NEW: Select all transactions
    fun selectAll(transactionIds: List<Int>) {
        _selectedTransactions.value = transactionIds.toSet()
    }

    // NEW: Clear selection
    fun clearSelection() {
        _selectedTransactions.value = emptySet()
        isSelectionMode = false
    }

    fun addTransaction(amount: Double, type: String, note: String, date: Long) {
        viewModelScope.launch {
            repository.insertTransaction(
                Transaction(
                    contactId = contactId,
                    type = type,
                    amount = amount,
                    date = date,
                    note = note
                )
            )
            refreshBalance()
            _snackbarMessage.value = "Transaction added"
        }
    }

    fun updateTransaction(id: Int, amount: Double, type: String, note: String, date: Long) {
        viewModelScope.launch {
            repository.updateTransaction(
                Transaction(
                    id = id,
                    contactId = contactId,
                    type = type,
                    amount = amount,
                    date = date,
                    note = note
                )
            )
            refreshBalance()
            _snackbarMessage.value = "Transaction updated"
            transactionToEdit = null
        }
    }

    fun deleteTransaction(transaction: Transaction) {
        viewModelScope.launch {
            lastDeletedTransaction = transaction
            repository.deleteTransaction(transaction)
            refreshBalance()
            _snackbarMessage.value = "Transaction deleted"
        }
    }

    fun onUndoRequested() {
        viewModelScope.launch {
            lastDeletedTransaction?.let { txn ->
                repository.insertTransaction(txn)
                lastDeletedTransaction = null
                refreshBalance()
                _snackbarMessage.value = "Transaction restored"
            }
        }
    }

    fun undoDeleteTransaction(transaction: Transaction) {
        viewModelScope.launch {
            repository.insertTransaction(transaction)
            refreshBalance()
            _snackbarMessage.value = null
        }
    }

    fun clearSnackbar() {
        _snackbarMessage.value = null
    }

    class Factory(
        private val database: AppDatabase,
        private val contactId: Int
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            if (modelClass.isAssignableFrom(TransactionViewModel::class.java)) {
                return TransactionViewModel(LoanRepository(database), contactId) as T
            }
            throw IllegalArgumentException("Unknown ViewModel class")
        }
    }
}