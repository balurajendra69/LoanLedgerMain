package com.example.loanledger.data.local

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface ContactDao {

    @Insert
    suspend fun insert(contact: Contact): Long

    @Update
    suspend fun update(contact: Contact)

    @Delete
    suspend fun deleteContact(contact: Contact)

    @Query("SELECT * FROM contacts ORDER BY name ASC")
    fun getAllContacts(): Flow<List<Contact>>

    @Query("SELECT * FROM contacts WHERE id = :id")
    suspend fun getContactById(id: Int): Contact?

    @Query("SELECT * FROM contacts WHERE name = :name LIMIT 1")
    suspend fun getContactByName(name: String): Contact?

    // Transactions
    @Insert
    suspend fun insertTransaction(transaction: Transaction): Long

    // NEW: Update transaction for edit feature
    @Update
    suspend fun updateTransaction(transaction: Transaction)

    @Delete
    suspend fun deleteTransaction(transaction: Transaction)

    @Query("DELETE FROM transactions WHERE contactId = :contactId")
    suspend fun deleteTransactionsByContact(contactId: Int)

    @Query("""
        SELECT 
        SUM(CASE WHEN type = 'LENT' THEN amount ELSE 0 END) as lent,
        SUM(CASE WHEN type = 'BORROWED' THEN amount ELSE 0 END) as borrowed
        FROM transactions
        WHERE contactId = :contactId
    """)
    suspend fun getBalance(contactId: Int): BalanceResult

    @Query("SELECT * FROM transactions WHERE contactId = :contactId ORDER BY date DESC, createdAt DESC")
    fun getTransactions(contactId: Int): Flow<List<Transaction>>

    // Dashboard queries
    @Query("""
        SELECT 
        SUM(CASE WHEN type = 'LENT' THEN amount ELSE 0 END) as lent,
        SUM(CASE WHEN type = 'BORROWED' THEN amount ELSE 0 END) as borrowed
        FROM transactions
    """)
    suspend fun getTotalBalance(): BalanceResult

    @Query("""
        SELECT c.*, 
        COALESCE(SUM(CASE WHEN t.type = 'LENT' THEN t.amount ELSE -t.amount END), 0) as netBalance
        FROM contacts c
        LEFT JOIN transactions t ON c.id = t.contactId
        GROUP BY c.id
        ORDER BY ABS(COALESCE(SUM(CASE WHEN t.type = 'LENT' THEN t.amount ELSE -t.amount END), 0)) DESC
        LIMIT 5
    """)
    fun getTopContacts(): Flow<List<ContactWithBalance>>

    @Query("SELECT COUNT(*) FROM contacts")
    fun getContactCount(): Flow<Int>

    @Query("SELECT COUNT(*) FROM transactions")
    fun getTransactionCount(): Flow<Int>

}