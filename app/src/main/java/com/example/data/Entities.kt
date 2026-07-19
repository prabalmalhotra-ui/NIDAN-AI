package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "vital_records")
data class VitalRecord(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val systolic: Int = 0, // mmHg (e.g. 120)
    val diastolic: Int = 0, // mmHg (e.g. 80)
    val heartRate: Int = 0, // bpm (e.g. 72)
    val bloodSugar: Int = 0, // mg/dL (e.g. 95)
    val temperature: Double = 0.0, // °F (e.g. 98.6)
    val timestamp: Long = System.currentTimeMillis(),
    val note: String = ""
)

@Entity(tableName = "chat_messages")
data class ChatMessage(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val sender: String, // "user" or "ai"
    val text: String,
    val timestamp: Long = System.currentTimeMillis()
)

@Entity(tableName = "medicine_reminders")
data class MedicineReminder(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val name: String,
    val dosage: String,
    val time: String, // e.g. "08:00 AM", "09:00 PM"
    val frequency: String, // e.g. "Daily", "Weekly", "As needed"
    val isCompletedToday: Boolean = false,
    val lastTakenTimestamp: Long = 0L,
    val timestamp: Long = System.currentTimeMillis()
)
