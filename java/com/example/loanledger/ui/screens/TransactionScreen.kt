package com.example.loanledger.ui.screens

import android.content.Intent
import android.content.pm.PackageManager
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.SelectAll
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.outlined.AccountBalance
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.FloatingActionButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LargeTopAppBar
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
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.loanledger.data.local.AppDatabase
import com.example.loanledger.data.local.Transaction
import com.example.loanledger.ui.components.AddTransactionDialog
import com.example.loanledger.ui.components.DeleteConfirmationDialog
import com.example.loanledger.ui.components.EmptyState
import com.example.loanledger.ui.components.TransactionItem
import com.example.loanledger.ui.theme.BorrowedRed
import com.example.loanledger.ui.theme.LentGreen
import com.example.loanledger.ui.viewmodel.TransactionViewModel
import com.example.loanledger.util.formatCurrency
import com.example.loanledger.util.formatDate
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TransactionScreen(
    contactId: Int,
    onBack: () -> Unit,
    viewModel: TransactionViewModel = viewModel(
        factory = TransactionViewModel.Factory(
            AppDatabase.getDatabase(LocalContext.current),
            contactId
        )
    )
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }
    val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior(rememberTopAppBarState())

    val transactions by viewModel.transactions.collectAsStateWithLifecycle(initialValue = emptyList())
    val snackbarMessage by viewModel.snackbarMessage.collectAsStateWithLifecycle()
    val selectedIds by viewModel.selectedTransactions.collectAsStateWithLifecycle()
    val isSelectionMode = viewModel.isSelectionMode

    val showDialog = viewModel.showAddDialog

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

    Scaffold(
        modifier = Modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
        topBar = {
            if (isSelectionMode) {
                androidx.compose.material3.TopAppBar(
                    title = { Text("${selectedIds.size} selected") },
                    navigationIcon = {
                        IconButton(onClick = { viewModel.clearSelection() }) {
                            Icon(Icons.Default.Close, contentDescription = "Clear")
                        }
                    },
                    actions = {
                        IconButton(onClick = { viewModel.selectAll(transactions.map { it.id }) }) {
                            Icon(Icons.Default.SelectAll, contentDescription = "Select all")
                        }
                        IconButton(
                            onClick = {
                                shareTransactions(context, viewModel.contact?.name ?: "",
                                    viewModel.contact?.phone ?: "",
                                    transactions.filter { selectedIds.contains(it.id) },
                                    viewModel.balance)
                                viewModel.clearSelection()
                            },
                            enabled = selectedIds.isNotEmpty()
                        ) {
                            Icon(Icons.Default.Share, contentDescription = "Share")
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = MaterialTheme.colorScheme.primaryContainer
                    )
                )
            } else {
                LargeTopAppBar(
                    title = {
                        Column {
                            Text(
                                text = viewModel.contact?.name ?: "Loading...",
                                style = MaterialTheme.typography.headlineMedium,
                                fontWeight = FontWeight.Bold
                            )
                            if (viewModel.contact?.phone?.isNotEmpty() == true) {
                                Text(
                                    text = viewModel.contact!!.phone,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    },
                    navigationIcon = {
                        IconButton(onClick = onBack) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                        }
                    },
                    actions = {
                        if (transactions.isNotEmpty()) {
                            IconButton(onClick = { viewModel.toggleSelectionMode() }) {
                                Icon(Icons.Default.Share, contentDescription = "Share")
                            }
                        }
                    },
                    scrollBehavior = scrollBehavior,
                    colors = TopAppBarDefaults.largeTopAppBarColors(
                        scrolledContainerColor = MaterialTheme.colorScheme.surface
                    )
                )
            }
        },
        floatingActionButton = {
            if (!isSelectionMode) {
                FloatingActionButton(
                    onClick = {
                        viewModel.updateTransactionToEdit(null)
                        viewModel.updateShowAddDialog(true)
                    },
                    shape = CircleShape,
                    elevation = FloatingActionButtonDefaults.elevation(defaultElevation = 4.dp),
                    containerColor = MaterialTheme.colorScheme.primary
                ) {
                    Icon(Icons.Default.Add, contentDescription = "Add", tint = MaterialTheme.colorScheme.onPrimary)
                }
            }
        },
        snackbarHost = { SnackbarHost(snackbarHostState) }
    ) { padding ->

        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(bottom = 80.dp)
        ) {
            item {
                AnimatedVisibility(
                    visible = !isSelectionMode,
                    enter = fadeIn(tween(500)) + expandVertically(tween(500))
                ) {
                    BalanceHeaderCard(balance = viewModel.balance)
                }
            }

            item {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Transactions", style = MaterialTheme.typography.titleMedium)
                    if (transactions.isNotEmpty()) {
                        Text(
                            "${transactions.size}",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            if (transactions.isEmpty()) {
                item {
                    EmptyState(
                        icon = Icons.Outlined.AccountBalance,
                        title = "No Transactions",
                        subtitle = "Add your first transaction with ${viewModel.contact?.name ?: "this contact"}"
                    )
                }
            } else {
                items(items = transactions, key = { it.id }) { txn ->
                    TransactionItem(
                        txn = txn,
                        onDelete = { viewModel.updateTransactionToDelete(it) },
                        onEdit = {
                            if (!isSelectionMode) {
                                viewModel.updateTransactionToEdit(it)
                                viewModel.updateShowAddDialog(true)
                            }
                        },
                        // NEW: Pass selection state
                        isSelected = selectedIds.contains(txn.id),
                        isSelectionMode = isSelectionMode,
                        onToggleSelection = { viewModel.toggleTransactionSelection(it) }
                    )
                }
            }
        }
    }

    // FIXED: Uses onSave (your current API)
    if (showDialog) {
        AddTransactionDialog(
            contactName = viewModel.contact?.name ?: "",
            onDismiss = {
                viewModel.updateShowAddDialog(false)
                viewModel.updateTransactionToEdit(null)
            },
            onSave = { amount: Double, type: String, note: String, date: Long ->
                viewModel.transactionToEdit?.let { existing ->
                    viewModel.updateTransaction(existing.id, amount, type, note, date)
                } ?: run {
                    viewModel.addTransaction(amount, type, note, date)
                }
                viewModel.updateShowAddDialog(false)
                viewModel.updateTransactionToEdit(null)
            },
            existingTransaction = viewModel.transactionToEdit
        )
    }

    viewModel.transactionToDelete?.let { txn ->
        DeleteConfirmationDialog(
            title = "Delete Transaction?",
            message = "This will permanently remove this ${txn.type.lowercase()} transaction of ${formatCurrency(txn.amount)}.",
            onConfirm = {
                viewModel.deleteTransaction(txn)
                scope.launch {
                    val result = snackbarHostState.showSnackbar(
                        message = "Transaction deleted",
                        actionLabel = "Undo",
                        duration = SnackbarDuration.Short,
                        withDismissAction = true
                    )
                    if (result == SnackbarResult.ActionPerformed) {
                        viewModel.undoDeleteTransaction(txn)
                    }
                }
                viewModel.updateTransactionToDelete(null)
            },
            onDismiss = { viewModel.updateTransactionToDelete(null) }
        )
    }
}

@Composable
private fun BalanceHeaderCard(balance: Double) {
    val color = when {
        balance > 0 -> LentGreen
        balance < 0 -> BorrowedRed
        else -> MaterialTheme.colorScheme.onSurfaceVariant
    }
    val statusText = when {
        balance > 0 -> "They owe you"
        balance < 0 -> "You owe them"
        else -> "All settled up"
    }
    val emoji = when {
        balance > 0 -> "💰"
        balance < 0 -> "💸"
        else -> "✅"
    }

    Card(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
        shape = androidx.compose.foundation.shape.RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.4f)
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(emoji, style = MaterialTheme.typography.headlineMedium)
            Spacer(modifier = Modifier.height(8.dp))
            Text(statusText, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.7f))
            Text(
                formatCurrency(kotlin.math.abs(balance)),
                style = MaterialTheme.typography.displaySmall,
                color = color,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

// NEW: Share via WhatsApp
private fun shareTransactions(
    context: android.content.Context,
    contactName: String,
    contactPhone: String,
    transactions: List<Transaction>,
    netBalance: Double
) {
    if (transactions.isEmpty()) return

    val sb = StringBuilder()
    sb.appendLine("Loan Ledger Summary")
    sb.appendLine("-------------------------")
    sb.appendLine()
    sb.appendLine("$contactName:")
    sb.appendLine()

    transactions.sortedBy { it.date }.forEach { txn ->
        val sign = if (txn.type == "LENT") "+" else "-"
        val label = if (txn.type == "LENT") "Lent" else "Borrowed"
        sb.appendLine("$sign ${formatCurrency(txn.amount)} ($label) - ${formatDate(txn.date)}")
        if (txn.note.isNotBlank()) sb.appendLine("  Note: ${txn.note}")
    }

    sb.appendLine()
    sb.appendLine("-------------------------")

    val balanceText = formatCurrency(kotlin.math.abs(netBalance))
    val balanceLine = when {
        netBalance < 0 -> "🟢 Balance: $balanceText (You will Receive)"
        netBalance > 0 -> "🔴 Balance: $balanceText (You need to Pay)"
        else -> "⚪ Balance: $balanceText (All Settled)"
    }
    sb.appendLine(balanceLine)

    val shareText = sb.toString()

    val cleanPhone = contactPhone.filter { it.isDigit() }
    val whatsappIntent = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        setPackage("com.whatsapp")
        putExtra(Intent.EXTRA_TEXT, shareText)
    }

    val packageManager = context.packageManager
    val isWhatsappInstalled = try {
        packageManager.getPackageInfo("com.whatsapp", 0)
        true
    } catch (e: PackageManager.NameNotFoundException) { false }

    if (isWhatsappInstalled) {
        try {
            ContextCompat.startActivity(context, whatsappIntent, null)
            return
        } catch (e: Exception) { }
    }

    val whatsappBusinessIntent = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        setPackage("com.whatsapp.w4b")
        putExtra(Intent.EXTRA_TEXT, shareText)
    }

    val isWhatsappBusinessInstalled = try {
        packageManager.getPackageInfo("com.whatsapp.w4b", 0)
        true
    } catch (e: PackageManager.NameNotFoundException) { false }

    if (isWhatsappBusinessInstalled) {
        try {
            ContextCompat.startActivity(context, whatsappBusinessIntent, null)
            return
        } catch (e: Exception) { }
    }

    val generalIntent = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_TEXT, shareText)
    }
    ContextCompat.startActivity(context, Intent.createChooser(generalIntent, "Share via"), null)
}