package com.example.loanledger.ui.components

import android.app.DatePickerDialog
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.EditNote
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.loanledger.data.local.Transaction
import com.example.loanledger.ui.theme.BorrowedRed
import com.example.loanledger.ui.theme.LentGreen
import com.example.loanledger.util.formatDateFull
import java.util.Calendar

@Composable
fun AddTransactionDialog(
    contactName: String,
    onDismiss: () -> Unit,
    // NEW: Unified callback for add or edit
    onSave: (Double, String, String, Long) -> Unit,
    // NEW: Optional transaction for edit mode
    existingTransaction: Transaction? = null
) {
    val context = LocalContext.current
    val cal = Calendar.getInstance()
    // NEW: Today at midnight for date comparison
    val todayMillis = Calendar.getInstance().apply {
        set(Calendar.HOUR_OF_DAY, 0)
        set(Calendar.MINUTE, 0)
        set(Calendar.SECOND, 0)
        set(Calendar.MILLISECOND, 0)
    }.timeInMillis

    // NEW: Pre-fill values if editing
    var amount by remember(existingTransaction) {
        mutableStateOf(existingTransaction?.amount?.toString() ?: "")
    }
    var type by remember(existingTransaction) {
        mutableStateOf(existingTransaction?.type ?: "LENT")
    }
    var note by remember(existingTransaction) {
        mutableStateOf(existingTransaction?.note ?: "")
    }
    var date by remember(existingTransaction) {
        mutableStateOf(existingTransaction?.date ?: todayMillis)
    }

    // NEW: Date picker with future date restriction
    val picker = DatePickerDialog(
        context,
        { _, y, m, d ->
            Calendar.getInstance().apply {
                set(y, m, d, 0, 0, 0)
                set(Calendar.MILLISECOND, 0)
                date = timeInMillis
            }
        },
        Calendar.getInstance().get(Calendar.YEAR),
        Calendar.getInstance().get(Calendar.MONTH),
        Calendar.getInstance().get(Calendar.DAY_OF_MONTH)
    ).apply {
        // NEW: Disable future dates
        datePicker.maxDate = todayMillis
    }

    // NEW: Dialog title based on mode
    val dialogTitle = if (existingTransaction != null) "Edit Transaction" else "Add Transaction"
    val confirmText = if (existingTransaction != null) "Update" else "Add Transaction"

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Column {
                Text(
                    dialogTitle,
                    style = MaterialTheme.typography.headlineSmall
                )
                Text(
                    "with $contactName",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        },
        text = {
            Column(modifier = Modifier.padding(top = 8.dp)) {
                // Type selector
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    TypeButton(
                        text = "I Lent",
                        selected = type == "LENT",
                        color = LentGreen,
                        onClick = { type = "LENT" },
                        modifier = Modifier.weight(1f)
                    )
                    TypeButton(
                        text = "I Borrowed",
                        selected = type == "BORROWED",
                        color = BorrowedRed,
                        onClick = { type = "BORROWED" },
                        modifier = Modifier.weight(1f)
                    )
                }

                Spacer(modifier = Modifier.height(16.dp))

                OutlinedTextField(
                    value = amount,
                    onValueChange = {
                        amount = it.filter { c -> c.isDigit() || c == '.' }
                    },
                    label = { Text("Amount *") },
                    leadingIcon = {
                        Icon(Icons.Default.Payments, contentDescription = null)
                    },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(modifier = Modifier.height(12.dp))

                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it },
                    label = { Text("Note (optional)") },
                    leadingIcon = {
                        Icon(Icons.Default.EditNote, contentDescription = null)
                    },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(modifier = Modifier.height(12.dp))

                Button(
                    onClick = { picker.show() },
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.secondaryContainer,
                        contentColor = MaterialTheme.colorScheme.onSecondaryContainer
                    ),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(Icons.Default.CalendarToday, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(formatDateFull(date))
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    amount.toDoubleOrNull()?.let {
                        if (it > 0) onSave(it, type, note, date)
                    }
                },
                enabled = amount.toDoubleOrNull() != null && amount.toDouble() > 0,
                shape = RoundedCornerShape(12.dp)
            ) {
                Text(confirmText)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}

@Composable
private fun TypeButton(
    text: String,
    selected: Boolean,
    color: androidx.compose.ui.graphics.Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Button(
        onClick = onClick,
        modifier = modifier.height(48.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = if (selected) color else MaterialTheme.colorScheme.surfaceVariant,
            contentColor = if (selected) androidx.compose.ui.graphics.Color.White else MaterialTheme.colorScheme.onSurfaceVariant
        ),
        shape = RoundedCornerShape(12.dp)
    ) {
        Text(text, style = MaterialTheme.typography.labelLarge)
    }
}