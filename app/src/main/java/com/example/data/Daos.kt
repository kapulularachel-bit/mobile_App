package com.example.data

import androidx.room.*
import kotlinx.coroutines.flow.Flow

@Dao
interface HealthDao {
    // Caregiver
    @Query("SELECT * FROM caregivers LIMIT 1")
    fun getCaregiverFlow(): Flow<CaregiverEntity?>

    @Query("SELECT * FROM caregivers LIMIT 1")
    suspend fun getCaregiver(): CaregiverEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCaregiver(caregiver: CaregiverEntity)

    // Children
    @Query("SELECT * FROM children ORDER BY name ASC")
    fun getAllChildrenFlow(): Flow<List<ChildEntity>>

    @Query("SELECT * FROM children WHERE id = :childId")
    suspend fun getChildById(childId: Int): ChildEntity?

    @Query("SELECT * FROM children WHERE id = :childId")
    fun getChildByIdFlow(childId: Int): Flow<ChildEntity?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertChild(child: ChildEntity): Long

    @Query("DELETE FROM children WHERE id = :childId")
    suspend fun deleteChild(childId: Int)

    // Growth Records
    @Query("SELECT * FROM growth_records WHERE childId = :childId ORDER BY date DESC")
    fun getGrowthRecordsForChildFlow(childId: Int): Flow<List<GrowthRecordEntity>>

    @Query("SELECT * FROM growth_records WHERE childId = :childId ORDER BY date DESC")
    suspend fun getGrowthRecordsForChild(childId: Int): List<GrowthRecordEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertGrowthRecord(record: GrowthRecordEntity)

    @Query("DELETE FROM growth_records WHERE id = :recordId")
    suspend fun deleteGrowthRecord(recordId: Int)

    // Vaccines
    @Query("SELECT * FROM vaccines WHERE childId = :childId ORDER BY dueDate ASC")
    fun getVaccinesForChildFlow(childId: Int): Flow<List<VaccineReminderEntity>>

    @Query("SELECT * FROM vaccines WHERE childId = :childId ORDER BY dueDate ASC")
    suspend fun getVaccinesForChild(childId: Int): List<VaccineReminderEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertVaccine(vaccine: VaccineReminderEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertVaccines(vaccines: List<VaccineReminderEntity>)

    @Update
    suspend fun updateVaccine(vaccine: VaccineReminderEntity)

    // Chatbot Message Log
    @Query("SELECT * FROM chatbot_messages ORDER BY timestamp ASC")
    fun getChatbotMessagesFlow(): Flow<List<ChatbotMessageEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertChatbotMessage(message: ChatbotMessageEntity)

    @Query("DELETE FROM chatbot_messages")
    suspend fun clearChatbotHistory()

    // Doctor Messages
    @Query("SELECT * FROM doctor_messages WHERE childId = :childId ORDER BY timestamp ASC")
    fun getDoctorMessagesFlow(childId: Int): Flow<List<DoctorMessageEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertDoctorMessage(message: DoctorMessageEntity)

    @Query("UPDATE doctor_messages SET isRead = 1 WHERE childId = :childId AND sender = 'Doctor'")
    suspend fun markDoctorMessagesAsRead(childId: Int)

    // Clinics
    @Query("SELECT * FROM clinics ORDER BY name ASC")
    fun getAllClinicsFlow(): Flow<List<ClinicEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertClinics(clinics: List<ClinicEntity>)
}
