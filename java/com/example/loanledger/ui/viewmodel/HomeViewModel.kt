package com.example.loanledger.ui.viewmodel

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.loanledger.data.local.AppDatabase
import com.example.loanledger.data.local.Contact
import com.example.loanledger.data.repository.LoanRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.launch

// NEW: Data class for dashboard state
data class DashboardState(
    val totalLent: Double = 0.0,
    val totalBorrowed: Double = 0.0,
    val netBalance: Double = 0.0
)

class HomeViewModel(private val repository: LoanRepository) : ViewModel() {

    var searchQuery by mutableStateOf("")
        private set

    var showAddDialog by mutableStateOf(false)
        private set

    var contactToDelete by mutableStateOf<Contact?>(null)
        private set

    // FIXED: Use StateFlow for reactive dashboard updates
    private val _dashboardState = MutableStateFlow(DashboardState())
    val dashboardState: StateFlow<DashboardState> = _dashboardState.asStateFlow()

    // NEW: Expose individual values for backward compatibility
    val totalLent: Double get() = _dashboardState.value.totalLent
    val totalBorrowed: Double get() = _dashboardState.value.totalBorrowed
    val netBalance: Double get() = _dashboardState.value.netBalance

    // Snackbar message
    private val _snackbarMessage = MutableStateFlow<String?>(null)
    val snackbarMessage: StateFlow<String?> = _snackbarMessage.asStateFlow()

    // Data flows
    val contacts: Flow<List<Contact>> = repository.getAllContacts()
    val contactCount: Flow<Int> = repository.getContactCount()
    val transactionCount: Flow<Int> = repository.getTransactionCount()

    // Contact balances cache
    private val _contactBalances = MutableStateFlow<Map<Int, Double>>(emptyMap())
    val contactBalances: StateFlow<Map<Int, Double>> = _contactBalances.asStateFlow()

    init {
        // FIXED: Observe transaction count changes to auto-refresh dashboard
        transactionCount.onEach {
            refreshDashboard()
        }.launchIn(viewModelScope)

        // Initial load
        refreshDashboard()
    }

    fun refreshDashboard() {
        viewModelScope.launch {
            val balance = repository.getTotalBalance()
            _dashboardState.value = DashboardState(
                totalLent = balance.lent ?: 0.0,
                totalBorrowed = balance.borrowed ?: 0.0,
                netBalance = balance.total()
            )
        }
    }

    fun updateSearchQuery(query: String) {
        searchQuery = query
    }

    fun updateShowAddDialog(show: Boolean) {
        showAddDialog = show
    }

    fun updateContactToDelete(contact: Contact?) {
        contactToDelete = contact
    }

    fun addContact(name: String, phone: String, onResult: (Boolean, String) -> Unit) {
        viewModelScope.launch {
            val trimmedName = name.trim()
            if (trimmedName.isBlank()) {
                onResult(false, "Name is required")
                return@launch
            }

            val existing = repository.getContactByName(trimmedName)
            if (existing != null) {
                onResult(false, "Contact already exists")
                return@launch
            }

            repository.insertContact(Contact(name = trimmedName, phone = phone))
            refreshDashboard()
            onResult(true, "Contact added")
        }
    }

    fun deleteContact(contact: Contact) {
        viewModelScope.launch {
            repository.deleteContact(contact)
            refreshDashboard()
            _snackbarMessage.value = "${contact.name} deleted"
        }
    }

    fun undoDeleteContact(contact: Contact) {
        viewModelScope.launch {
            repository.insertContact(contact)
            refreshDashboard()
            _snackbarMessage.value = "${contact.name} restored"
        }
    }

    fun onUndoRequested() {
        // Handled by UI observing snackbar
    }

    fun clearSnackbar() {
        _snackbarMessage.value = null
    }

    fun loadContactBalances(contacts: List<Contact>) {
        viewModelScope.launch {
            val balances = mutableMapOf<Int, Double>()
            contacts.forEach { contact ->
                balances[contact.id] = repository.getBalance(contact.id).total()
            }
            _contactBalances.value = balances
        }
    }

    class Factory(private val database: AppDatabase) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            if (modelClass.isAssignableFrom(HomeViewModel::class.java)) {
                return HomeViewModel(LoanRepository(database)) as T
            }
            throw IllegalArgumentException("Unknown ViewModel class")
        }
    }
}