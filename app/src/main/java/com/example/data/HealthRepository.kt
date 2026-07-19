package com.example.data

import kotlinx.coroutines.flow.Flow

class HealthRepository(
    private val vitalDao: VitalRecordDao,
    private val chatDao: ChatMessageDao,
    private val medicineReminderDao: MedicineReminderDao
) {
    val allVitals: Flow<List<VitalRecord>> = vitalDao.getAllVitals()
    val allChatMessages: Flow<List<ChatMessage>> = chatDao.getAllMessages()
    val allReminders: Flow<List<MedicineReminder>> = medicineReminderDao.getAllReminders()

    suspend fun insertVital(vital: VitalRecord) {
        vitalDao.insertVital(vital)
    }

    suspend fun deleteVitalById(id: Int) {
        vitalDao.deleteVitalById(id)
    }

    suspend fun clearAllVitals() {
        vitalDao.clearAllVitals()
    }

    suspend fun insertChatMessage(message: ChatMessage) {
        chatDao.insertMessage(message)
    }

    suspend fun clearChat() {
        chatDao.clearChat()
    }

    suspend fun insertReminder(reminder: MedicineReminder) {
        medicineReminderDao.insertReminder(reminder)
    }

    suspend fun updateReminderCompletion(id: Int, isCompleted: Boolean, lastTaken: Long) {
        medicineReminderDao.updateReminderCompletion(id, isCompleted, lastTaken)
    }

    suspend fun deleteReminderById(id: Int) {
        medicineReminderDao.deleteReminderById(id)
    }

    suspend fun clearAllReminders() {
        medicineReminderDao.clearAllReminders()
    }
}
