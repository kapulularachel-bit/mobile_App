package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "caregivers")
data class CaregiverEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val name: String,
    val phone: String,
    val preferredLanguage: String // "English" or "Chichewa"
)

@Entity(tableName = "children")
data class ChildEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val caregiverId: Int = 1,
    val name: String,
    val dob: String, // YYYY-MM-DD
    val gender: String, // "Boy" or "Girl"
    val imageUrl: String? = null
)

@Entity(tableName = "growth_records")
data class GrowthRecordEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val childId: Int,
    val date: String, // YYYY-MM-DD
    val weight: Double, // kg
    val height: Double, // cm
    val muac: Double, // cm
    val weightForAgeZScore: Double,
    val heightForAgeZScore: Double,
    val weightForHeightZScore: Double,
    val status: String // "Normal", "Moderate Risk (MAM)", "Severe Risk (SAM)"
)

@Entity(tableName = "vaccines")
data class VaccineReminderEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val childId: Int,
    val vaccineName: String,
    val dueDate: String, // YYYY-MM-DD
    val completedDate: String? = null,
    val isCompleted: Boolean = false
)

@Entity(tableName = "chatbot_messages")
data class ChatbotMessageEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val isUser: Boolean,
    val message: String,
    val timestamp: Long = System.currentTimeMillis()
)

@Entity(tableName = "doctor_messages")
data class DoctorMessageEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val childId: Int,
    val sender: String, // "Doctor" or "Caregiver"
    val content: String,
    val timestamp: Long = System.currentTimeMillis(),
    val isRead: Boolean = false
)

@Entity(tableName = "clinics")
data class ClinicEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val name: String,
    val type: String, // e.g., "District Hospital", "Health Centre"
    val latitude: Double,
    val longitude: Double,
    val phone: String,
    val services: String // Comma separated services
)
