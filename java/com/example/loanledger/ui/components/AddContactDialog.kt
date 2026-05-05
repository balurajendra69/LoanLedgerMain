package com.example.loanledger.ui.components

import android.Manifest
import android.content.ContentResolver
import android.content.pm.PackageManager
import android.provider.ContactsContract
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Contacts
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Divider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat

data class PhoneContact(
    val name: String,
    val phoneNumber: String
)

@Composable
fun AddContactDialog(
    onDismiss: () -> Unit,
    onAdd: (String, String) -> Unit,
    // NEW: Pass existing contact names for duplicate check
    existingContactNames: List<String> = emptyList(),
    errorMessage: String? = null
) {
    val context = LocalContext.current
    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current

    var name by remember { mutableStateOf("") }
    var phone by remember { mutableStateOf("") }
    var nameError by remember { mutableStateOf(false) }
    var localError by remember { mutableStateOf<String?>(null) }

    var phoneContacts by remember { mutableStateOf<List<PhoneContact>>(emptyList()) }
    var isNameFieldFocused by remember { mutableStateOf(false) }
    var hasPermission by remember { mutableStateOf(false) }

    var hideDropdown by remember { mutableStateOf(false) }
    var isSelecting by remember { mutableStateOf(false) }

    val addButtonFocusRequester = remember { FocusRequester() }
    val nameFieldFocusRequester = remember { FocusRequester() }

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        hasPermission = isGranted
        if (isGranted) {
            phoneContacts = loadPhoneContacts(context.contentResolver)
        }
    }

    LaunchedEffect(Unit) {
        hasPermission = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.READ_CONTACTS
        ) == PackageManager.PERMISSION_GRANTED
        if (hasPermission) {
            phoneContacts = loadPhoneContacts(context.contentResolver)
        }
    }

    // NEW: Real-time duplicate check
    val isDuplicate by remember(name, existingContactNames) {
        derivedStateOf {
            name.isNotBlank() && existingContactNames.any {
                it.equals(name.trim(), ignoreCase = true)
            }
        }
    }

    val filteredContacts by remember(name, phoneContacts, hideDropdown, isSelecting) {
        derivedStateOf {
            if (hideDropdown || isSelecting || name.isBlank() || name.length < 2) emptyList()
            else phoneContacts.filter {
                it.name.contains(name, ignoreCase = true) ||
                        it.phoneNumber.contains(name)
            }.take(8)
        }
    }

    val showDropdown by remember(isNameFieldFocused, filteredContacts, name, hideDropdown, isSelecting) {
        derivedStateOf {
            if (hideDropdown || isSelecting) false
            else isNameFieldFocused && filteredContacts.isNotEmpty() && name.isNotBlank()
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                "Add New Contact",
                style = MaterialTheme.typography.headlineSmall
            )
        },
        text = {
            Column(modifier = Modifier.padding(top = 8.dp)) {

                OutlinedTextField(
                    value = name,
                    onValueChange = { newValue ->
                        name = newValue
                        nameError = false
                        localError = null
                        if (hideDropdown) hideDropdown = false
                        if (isSelecting) isSelecting = false
                    },
                    label = { Text("Name *") },
                    leadingIcon = {
                        Icon(Icons.Default.Person, contentDescription = null)
                    },
                    trailingIcon = {
                        IconButton(
                            onClick = {
                                if (!hasPermission) {
                                    permissionLauncher.launch(Manifest.permission.READ_CONTACTS)
                                }
                            }
                        ) {
                            Icon(
                                imageVector = Icons.Default.Contacts,
                                contentDescription = if (hasPermission) "Contacts loaded" else "Grant contact permission",
                                tint = if (hasPermission)
                                    MaterialTheme.colorScheme.primary
                                else
                                    MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f)
                            )
                        }
                    },
                    // UPDATED: Show duplicate error inline
                    isError = nameError || localError != null || isDuplicate,
                    supportingText = when {
                        nameError -> { { Text("Name is required") } }
                        localError != null -> { { Text(localError!!) } }
                        // NEW: Duplicate error message
                        isDuplicate -> { {
                            Text(
                                "Contact already exists",
                                color = MaterialTheme.colorScheme.error
                            )
                        } }
                        showDropdown -> { { Text("${filteredContacts.size} matches found") } }
                        hasPermission && name.length >= 2 && filteredContacts.isEmpty() && !hideDropdown -> {
                            { Text("No phone contacts match") }
                        }
                        else -> null
                    },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Text,
                        imeAction = ImeAction.Next
                    ),
                    keyboardActions = KeyboardActions(
                        onNext = {
                            focusManager.moveFocus(androidx.compose.ui.focus.FocusDirection.Down)
                        }
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .focusRequester(nameFieldFocusRequester)
                        .onFocusChanged { focusState ->
                            isNameFieldFocused = focusState.isFocused
                        }
                )

                AnimatedVisibility(
                    visible = showDropdown,
                    enter = fadeIn(tween(150)) + slideInVertically { -it / 2 },
                    exit = fadeOut(tween(80)) + slideOutVertically { -it / 4 }
                ) {
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 4.dp)
                            .heightIn(max = 220.dp),
                        shape = RoundedCornerShape(12.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.surface
                        ),
                        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
                    ) {
                        LazyColumn {
                            items(
                                items = filteredContacts,
                                key = { "${it.name}_${it.phoneNumber}" }
                            ) { contact ->
                                PhoneContactDropdownItem(
                                    contact = contact,
                                    onClick = {
                                        isSelecting = true
                                        hideDropdown = true

                                        keyboardController?.hide()
                                        focusManager.clearFocus()

                                        name = contact.name
                                        phone = contact.phoneNumber.filter { it.isDigit() }.takeLast(10)

                                        addButtonFocusRequester.requestFocus()
                                    }
                                )
                                if (contact != filteredContacts.lastOrNull()) {
                                    Divider(
                                        modifier = Modifier.padding(horizontal = 12.dp),
                                        color = MaterialTheme.colorScheme.outline.copy(alpha = 0.15f)
                                    )
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                OutlinedTextField(
                    value = phone,
                    onValueChange = {
                        phone = it.filter { char -> char.isDigit() }.take(10)
                    },
                    label = { Text("Phone Number") },
                    leadingIcon = {
                        Icon(Icons.Default.Phone, contentDescription = null)
                    },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    when {
                        name.isBlank() -> nameError = true
                        // NEW: Block add if duplicate
                        isDuplicate -> localError = "Contact already exists"
                        else -> onAdd(name.trim(), phone)
                    }
                },
                // NEW: Disable when duplicate
                enabled = name.isNotBlank() && !isDuplicate,
                modifier = Modifier.focusRequester(addButtonFocusRequester)
            ) {
                Text("Add Contact")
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
private fun PhoneContactDropdownItem(
    contact: PhoneContact,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Surface(
            modifier = Modifier.size(32.dp),
            shape = RoundedCornerShape(8.dp),
            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f)
        ) {
            Icon(
                imageVector = Icons.Default.Search,
                contentDescription = null,
                modifier = Modifier
                    .padding(6.dp)
                    .size(20.dp),
                tint = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.7f)
            )
        }

        Spacer(modifier = Modifier.width(10.dp))

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = contact.name,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Medium,
                color = MaterialTheme.colorScheme.onSurface
            )
            if (contact.phoneNumber.isNotEmpty()) {
                Text(
                    text = contact.phoneNumber,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

private fun loadPhoneContacts(contentResolver: ContentResolver): List<PhoneContact> {
    val contacts = mutableListOf<PhoneContact>()
    val seenNumbers = mutableSetOf<String>()

    val cursor = contentResolver.query(
        ContactsContract.CommonDataKinds.Phone.CONTENT_URI,
        arrayOf(
            ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME_PRIMARY,
            ContactsContract.CommonDataKinds.Phone.NUMBER
        ),
        null,
        null,
        ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME_PRIMARY + " ASC"
    )

    cursor?.use {
        val nameIndex = it.getColumnIndex(ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME_PRIMARY)
        val numberIndex = it.getColumnIndex(ContactsContract.CommonDataKinds.Phone.NUMBER)

        while (it.moveToNext()) {
            val name = if (nameIndex >= 0) it.getString(nameIndex) ?: "" else ""
            val number = if (numberIndex >= 0) it.getString(numberIndex) ?: "" else ""
            val cleanNumber = number.replace(Regex("[^0-9]"), "")

            if (cleanNumber.isNotEmpty() && seenNumbers.add(cleanNumber)) {
                contacts.add(PhoneContact(name = name, phoneNumber = number))
            }
        }
    }

    return contacts
}