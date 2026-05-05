package com.example.loanledger.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.outlined.People
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.FloatingActionButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberTopAppBarState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.loanledger.data.local.AppDatabase
import com.example.loanledger.model.ContactUi
import com.example.loanledger.ui.components.AddContactDialog
import com.example.loanledger.ui.components.ContactCard
import com.example.loanledger.ui.components.DeleteConfirmationDialog
import com.example.loanledger.ui.components.EmptyState
import com.example.loanledger.ui.components.LoanSummaryCard
import com.example.loanledger.ui.components.SearchBar
import com.example.loanledger.ui.viewmodel.HomeViewModel
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    onContactClick: (Int) -> Unit,
    viewModel: HomeViewModel = viewModel(
        factory = HomeViewModel.Factory(
            AppDatabase.getDatabase(
                LocalContext.current
            )
        )
    )
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }
    val scrollBehavior = TopAppBarDefaults.pinnedScrollBehavior(rememberTopAppBarState())

    val contacts by viewModel.contacts.collectAsStateWithLifecycle(initialValue = emptyList())
    val contactCount by viewModel.contactCount.collectAsStateWithLifecycle(initialValue = 0)
    val transactionCount by viewModel.transactionCount.collectAsStateWithLifecycle(initialValue = 0)
    val contactBalances by viewModel.contactBalances.collectAsStateWithLifecycle()
    val snackbarMessage by viewModel.snackbarMessage.collectAsStateWithLifecycle()

    // FIXED: Observe dashboard state reactively
    val dashboardState by viewModel.dashboardState.collectAsStateWithLifecycle()

    var showDialog by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("") }
    var addContactError by remember { mutableStateOf<String?>(null) }

    // Listen for snackbar messages
    LaunchedEffect(snackbarMessage) {
        snackbarMessage?.let { message ->
            val result = snackbarHostState.showSnackbar(
                message = message,
                actionLabel = "Undo",
                duration = SnackbarDuration.Short,
                withDismissAction = true
            )
            if (result == SnackbarResult.ActionPerformed) {
                viewModel.onUndoRequested()
            }
            viewModel.clearSnackbar()
        }
    }

    // Load balances when contacts change
    LaunchedEffect(contacts) {
        viewModel.loadContactBalances(contacts)
    }

    val filteredContacts = remember(contacts, searchQuery) {
        if (searchQuery.isBlank()) contacts
        else contacts.filter {
            it.name.contains(searchQuery, ignoreCase = true) ||
                    it.phone.contains(searchQuery)
        }
    }

    Scaffold(
        modifier = Modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
        topBar = {
            CenterAlignedTopAppBar(
                title = {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            "Loan Ledger",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            "$contactCount contacts · $transactionCount transactions",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                },
                scrollBehavior = scrollBehavior,
                colors = TopAppBarDefaults.centerAlignedTopAppBarColors(
                    scrolledContainerColor = MaterialTheme.colorScheme.surface
                )
            )
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = { showDialog = true },
                shape = androidx.compose.foundation.shape.CircleShape,
                elevation = FloatingActionButtonDefaults.elevation(defaultElevation = 4.dp),
                containerColor = MaterialTheme.colorScheme.primary
            ) {
                Icon(
                    imageVector = Icons.Default.Add,
                    contentDescription = "Add Contact",
                    tint = MaterialTheme.colorScheme.onPrimary
                )
            }
        },
        snackbarHost = { SnackbarHost(snackbarHostState) }
    ) { padding ->

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentPadding = PaddingValues(bottom = 80.dp)
        ) {
            // FIXED: Dashboard Summary Card with reactive state
            item {
                AnimatedVisibility(
                    visible = contactCount > 0,
                    enter = fadeIn(tween(500)) + expandVertically(tween(500)),
                    exit = fadeOut() + shrinkVertically()
                ) {
                    LoanSummaryCard(
                        totalLent = dashboardState.totalLent,
                        totalBorrowed = dashboardState.totalBorrowed,
                        netBalance = dashboardState.netBalance
                    )
                }
            }

            // Search Bar
            item {
                AnimatedVisibility(
                    visible = contactCount > 3,
                    enter = fadeIn(tween(400)) + expandVertically(tween(400))
                ) {
                    SearchBar(
                        query = searchQuery,
                        onQueryChange = { searchQuery = it }
                    )
                }
            }

            // Section Title
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (searchQuery.isEmpty()) "Your Contacts" else "Search Results",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    if (filteredContacts.isNotEmpty()) {
                        Text(
                            text = "${filteredContacts.size}",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            // Contacts List
            if (filteredContacts.isEmpty() && searchQuery.isNotEmpty()) {
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(200.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            "No contacts found",
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            } else if (contacts.isEmpty()) {
                item {
                    EmptyState(
                        icon = Icons.Outlined.People,
                        title = "No Contacts Yet",
                        subtitle = "Add your first contact to start tracking loans"
                    )
                }
            } else {
                // In the ContactCard items block, replace with:

                items(
                    items = filteredContacts,
                    key = { it.id }
                ) { contact ->
                    val balance = contactBalances[contact.id] ?: 0.0

                    // NEW: Staggered entry animation
                    androidx.compose.animation.AnimatedVisibility(
                        visible = true,
                        enter = androidx.compose.animation.fadeIn(tween(300, delayMillis = contact.id % 5 * 50)) +
                                androidx.compose.animation.slideInVertically { it / 2 },
                        exit = androidx.compose.animation.fadeOut(tween(200))
                    ) {
                        ContactCard(
                            contact = ContactUi(
                                id = contact.id,
                                name = contact.name,
                                phone = contact.phone,
                                balance = balance
                            ),
                            onClick = { onContactClick(contact.id) },
                            // NEW: Swipe delete
                            onDelete = { viewModel.updateContactToDelete(contact) }
                        )
                    }
                }
            }
        }

        // Add Contact Dialog
        if (showDialog) {
            AddContactDialog(
                onDismiss = {
                    showDialog = false
                    addContactError = null
                },
                onAdd = { name, phone ->
                    viewModel.addContact(name, phone) { success, message ->
                        if (success) {
                            showDialog = false
                            addContactError = null
                            scope.launch {
                                snackbarHostState.showSnackbar(
                                    message = message,
                                    duration = SnackbarDuration.Short
                                )
                            }
                        } else {
                            addContactError = message
                        }
                    }
                },
                errorMessage = addContactError
            )
        }

        // Delete Contact Dialog
        viewModel.contactToDelete?.let { contact ->
            DeleteConfirmationDialog(
                title = "Delete Contact?",
                message = "This will permanently delete ${contact.name} and all their transactions.",
                onConfirm = {
                    viewModel.deleteContact(contact)
                    viewModel.updateContactToDelete(null)
                },
                onDismiss = { viewModel.updateContactToDelete(null) }
            )
        }
    }
}