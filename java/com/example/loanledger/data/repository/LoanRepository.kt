package com.example.loanledger.data.repository

import com.example.loanledger.data.local.AppDatabase
import com.example.loanledger.data.local.BalanceResult
import com.example.loanledger.data.local.Contact
import com.example.loanledger.data.local.ContactWithBalance
import com.example.loanledger.data.local.Transaction
import kotlinx.coroutines.flow.Flow

class LoanRepository(database: AppDatabase) {

    private val dao = database.contactDao()

    // Contacts
    fun getAllContacts(): Flow<List<Contact>> = dao.getAllContacts()

    suspend fun getContactById(id: Int): Contact? = dao.getContactById(id)

    suspend fun getContactByName(name: String): Contact? = dao.getContactByName(name)

    suspend fun insertContact(contact: Contact): Long = dao.insert(contact)

    suspend fun updateContact(contact: Contact) = dao.update(contact)

    suspend fun deleteContact(contact: Contact) = dao.deleteContact(contact)

    // Transactions
    fun getTransactions(contactId: Int): Flow<List<Transaction>> = dao.getTransactions(contactId)

    suspend fun insertTransaction(transaction: Transaction): Long = dao.insertTransaction(transaction)

    // NEW: Update transaction for edit
    suspend fun updateTransaction(transaction: Transaction) = dao.updateTransaction(transaction)

    suspend fun deleteTransaction(transaction: Transaction) = dao.deleteTransaction(transaction)

    suspend fun deleteTransactionsByContact(contactId: Int) = dao.deleteTransactionsByContact(contactId)

    // Balance
    suspend fun getBalance(contactId: Int): BalanceResult = dao.getBalance(contactId)

    suspend fun getTotalBalance(): BalanceResult = dao.getTotalBalance()

    // Dashboard
    fun getTopContacts(): Flow<List<ContactWithBalance>> = dao.getTopContacts()

    fun getContactCount(): Flow<Int> = dao.getContactCount()

    fun getTransactionCount(): Flow<Int> = dao.getTransactionCount()
}