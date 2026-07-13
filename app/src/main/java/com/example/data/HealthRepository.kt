package com.example.data

import kotlinx.coroutines.flow.Flow
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

class HealthRepository(private val healthDao: HealthDao) {

    val caregiver: Flow<CaregiverEntity?> = healthDao.getCaregiverFlow()
    val allChildren: Flow<List<ChildEntity>> = healthDao.getAllChildrenFlow()
    val clinics: Flow<List<ClinicEntity>> = healthDao.getAllClinicsFlow()
    val chatbotMessages: Flow<List<ChatbotMessageEntity>> = healthDao.getChatbotMessagesFlow()

    suspend fun getCaregiverDirect(): CaregiverEntity? = healthDao.getCaregiver()

    suspend fun saveCaregiver(caregiver: CaregiverEntity) {
        healthDao.insertCaregiver(caregiver)
    }

    fun getChildByIdFlow(childId: Int): Flow<ChildEntity?> {
        return healthDao.getChildByIdFlow(childId)
    }

    suspend fun getChildById(childId: Int): ChildEntity? {
        return healthDao.getChildById(childId)
    }

    suspend fun registerChild(name: String, dob: String, gender: String, imageUrl: String? = null): Long {
        val child = ChildEntity(name = name, dob = dob, gender = gender, imageUrl = imageUrl)
        val childId = healthDao.insertChild(child)
        // Generate vaccine schedule automatically for this child!
        generateVaccinesForChild(childId.toInt(), dob)
        return childId
    }

    suspend fun deleteChild(childId: Int) {
        healthDao.deleteChild(childId)
    }

    fun getGrowthRecordsFlow(childId: Int): Flow<List<GrowthRecordEntity>> {
        return healthDao.getGrowthRecordsForChildFlow(childId)
    }

    suspend fun addGrowthRecord(record: GrowthRecordEntity) {
        healthDao.insertGrowthRecord(record)
    }

    suspend fun deleteGrowthRecord(recordId: Int) {
        healthDao.deleteGrowthRecord(recordId)
    }

    fun getVaccinesFlow(childId: Int): Flow<List<VaccineReminderEntity>> {
        return healthDao.getVaccinesForChildFlow(childId)
    }

    suspend fun updateVaccine(vaccine: VaccineReminderEntity) {
        healthDao.updateVaccine(vaccine)
    }

    suspend fun insertChatbotMessage(isUser: Boolean, message: String) {
        healthDao.insertChatbotMessage(ChatbotMessageEntity(isUser = isUser, message = message))
    }

    suspend fun clearChatbotHistory() {
        healthDao.clearChatbotHistory()
    }

    fun getDoctorMessagesFlow(childId: Int): Flow<List<DoctorMessageEntity>> {
        return healthDao.getDoctorMessagesFlow(childId)
    }

    suspend fun insertDoctorMessage(message: DoctorMessageEntity) {
        healthDao.insertDoctorMessage(message)
    }

    suspend fun markDoctorMessagesAsRead(childId: Int) {
        healthDao.markDoctorMessagesAsRead(childId)
    }

    suspend fun prepopulateClinicsIfEmpty() {
        // Simple manual check
        val currentClinics = healthDao.getAllClinicsFlow()
        // Prepopulate standard clinic list in Malawi
        val list = listOf(
            ClinicEntity(
                name = "Kamuzu Central Hospital",
                type = "Referral Hospital",
                latitude = -13.9744,
                longitude = 33.7891,
                phone = "+265 1 756 166",
                services = "Severe Acute Malnutrition (SAM) Unit, Paediatric Ward, Routine Immunization, Nutrition Counselling"
            ),
            ClinicEntity(
                name = "Bwaila Hospital Under-5 Clinic",
                type = "District Hospital",
                latitude = -13.9833,
                longitude = 33.7833,
                phone = "+265 1 751 622",
                services = "Growth Monitoring, Under-5 Vaccines, Outpatient Therapeutic Programme (OTP)"
            ),
            ClinicEntity(
                name = "Mitundu Community Hospital",
                type = "Community Hospital",
                latitude = -14.1752,
                longitude = 33.7548,
                phone = "+265 888 123 456",
                services = "Outpatient CMAM (Community Management of Acute Malnutrition), Immunization Days, Health Education"
            ),
            ClinicEntity(
                name = "Chikwawa District Hospital Nutrition Centre",
                type = "District Hospital",
                latitude = -16.0333,
                longitude = 34.8000,
                phone = "+265 1 420 211",
                services = "Growth Assessment, Supplementary Feeding Programme, Nutrition Education, Vaccines"
            ),
            ClinicEntity(
                name = "Queen Elizabeth Central Hospital Pediatric SAM Ward",
                type = "Referral Hospital",
                latitude = -15.8034,
                longitude = 35.0169,
                phone = "+265 1 874 333",
                services = "Inpatient Malnutrition Rehabilitation, Under-5 Vaccines, Infant Feeding Support"
            ),
            ClinicEntity(
                name = "Zomba Central Hospital Under-5 Unit",
                type = "Referral Hospital",
                latitude = -15.3833,
                longitude = 35.3333,
                phone = "+265 1 526 211",
                services = "Growth Monitoring, BCG, Polio, Pentavalent, Measles Vaccination, Nutrition Screening"
            )
        )
        healthDao.insertClinics(list)
    }

    private suspend fun generateVaccinesForChild(childId: Int, dobStr: String) {
        val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        val vaccines = mutableListOf<VaccineReminderEntity>()

        fun addVaccine(name: String, daysOffset: Int) {
            try {
                val date = sdf.parse(dobStr) ?: return
                val cal = Calendar.getInstance()
                cal.time = date
                cal.add(Calendar.DAY_OF_YEAR, daysOffset)
                val dueDateStr = sdf.format(cal.time)
                vaccines.add(VaccineReminderEntity(childId = childId, vaccineName = name, dueDate = dueDateStr))
            } catch (e: Exception) {
                // Ignore parsing errors
            }
        }

        // Malawi EPI Schedule offsets
        // Birth (0 days)
        addVaccine("BCG (Tuberculosis)", 0)
        addVaccine("OPV 0 (Polio)", 0)

        // 6 Weeks (42 days)
        addVaccine("OPV 1 (Polio)", 42)
        addVaccine("Pentavalent 1 (DPT-HepB-Hib)", 42)
        addVaccine("Rotavirus 1", 42)
        addVaccine("PCV 1 (Pneumococcal)", 42)

        // 10 Weeks (70 days)
        addVaccine("OPV 2 (Polio)", 70)
        addVaccine("Pentavalent 2 (DPT-HepB-Hib)", 70)
        addVaccine("Rotavirus 2", 70)
        addVaccine("PCV 2 (Pneumococcal)", 70)

        // 14 Weeks (98 days)
        addVaccine("OPV 3 (Polio)", 98)
        addVaccine("Pentavalent 3 (DPT-HepB-Hib)", 98)
        addVaccine("PCV 3 (Pneumococcal)", 98)
        addVaccine("IPV (Inactivated Polio)", 98)

        // 9 Months (273 days)
        addVaccine("Measles-Rubella 1 (MR 1)", 273)

        // 15 Months (456 days)
        addVaccine("Measles-Rubella 2 (MR 2)", 456)

        healthDao.insertVaccines(vaccines)
    }
}
