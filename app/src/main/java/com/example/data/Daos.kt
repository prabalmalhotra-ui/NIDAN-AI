package com.example.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface VitalRecordDao {
    @Query("SELECT * FROM vital_records ORDER BY timestamp DESC")
    fun getAllVitals(): Flow<List<VitalRecord>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertVital(vital: VitalRecord)

    @Query("DELETE FROM vital_records WHERE id = :id")
    suspend fun deleteVitalById(id: Int)

    @Query("DELETE FROM vital_records")
    suspend fun clearAllVitals()
}

@Dao
interface ChatMessageDao {
    @Query("SELECT * FROM chat_messages ORDER BY timestamp ASC")
    fun getAllMessages(): Flow<List<ChatMessage>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMessage(message: ChatMessage)

    @Query("DELETE FROM chat_messages")
    suspend fun clearChat()
}

@Dao
interface MedicineReminderDao {
    @Query("SELECT * FROM medicine_reminders ORDER BY timestamp DESC")
    fun getAllReminders(): Flow<List<MedicineReminder>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertReminder(reminder: MedicineReminder)

    @Query("UPDATE medicine_reminders SET isCompletedToday = :isCompleted, lastTakenTimestamp = :lastTaken WHERE id = :id")
    suspend fun updateReminderCompletion(id: Int, isCompleted: Boolean, lastTaken: Long)

    @Query("DELETE FROM medicine_reminders WHERE id = :id")
    suspend fun deleteReminderById(id: Int)

    @Query("DELETE FROM medicine_reminders")
    suspend fun clearAllReminders()
}
