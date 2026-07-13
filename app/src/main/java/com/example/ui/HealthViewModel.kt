package com.example.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.api.GeminiClient
import com.example.data.*
import com.example.util.WhoCalculator
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

class HealthViewModel(application: Application) : AndroidViewModel(application) {

    private val database = AppDatabase.getDatabase(application)
    private val repository = HealthRepository(database.healthDao())

    // Caregiver profile
    val caregiver: StateFlow<CaregiverEntity?> = repository.caregiver
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    // Children list
    val allChildren: StateFlow<List<ChildEntity>> = repository.allChildren
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Clinics
    val clinics: StateFlow<List<ClinicEntity>> = repository.clinics
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Chatbot message log
    val chatbotMessages: StateFlow<List<ChatbotMessageEntity>> = repository.chatbotMessages
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Active Selected Child state
    private val _selectedChildId = MutableStateFlow<Int?>(null)
    val selectedChildId: StateFlow<Int?> = _selectedChildId.asStateFlow()

    val selectedChild: StateFlow<ChildEntity?> = _selectedChildId
        .flatMapLatest { id ->
            if (id != null) repository.getChildByIdFlow(id) else flowOf(null)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    val selectedChildGrowth: StateFlow<List<GrowthRecordEntity>> = _selectedChildId
        .flatMapLatest { id ->
            if (id != null) repository.getGrowthRecordsFlow(id) else flowOf(emptyList())
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val selectedChildVaccines: StateFlow<List<VaccineReminderEntity>> = _selectedChildId
        .flatMapLatest { id ->
            if (id != null) repository.getVaccinesFlow(id) else flowOf(emptyList())
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val selectedChildDoctorMessages: StateFlow<List<DoctorMessageEntity>> = _selectedChildId
        .flatMapLatest { id ->
            if (id != null) repository.getDoctorMessagesFlow(id) else flowOf(emptyList())
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // UI States
    private val _isChatbotLoading = MutableStateFlow(false)
    val isChatbotLoading: StateFlow<Boolean> = _isChatbotLoading.asStateFlow()

    private val _activeRole = MutableStateFlow("Caregiver") // "Caregiver" or "Health Worker"
    val activeRole: StateFlow<String> = _activeRole.asStateFlow()

    init {
        viewModelScope.launch {
            // Prepopulate clinics if empty
            repository.prepopulateClinicsIfEmpty()
            // If no caregiver is saved yet, initialize a blank caregiver Flow trigger or let the user register
            val current = repository.getCaregiverDirect()
            if (current == null) {
                // Pre-create standard default caregiver profile for demo convenience,
                // but let them edit/create their own too!
                repository.saveCaregiver(
                    CaregiverEntity(
                        name = "Rachel Kapulula",
                        phone = "+265 888 765 432",
                        preferredLanguage = "English"
                    )
                )
            }
        }
    }

    fun selectChild(childId: Int) {
        _selectedChildId.value = childId
        viewModelScope.launch {
            repository.markDoctorMessagesAsRead(childId)
        }
    }

    fun toggleRole() {
        _activeRole.value = if (_activeRole.value == "Caregiver") "Health Worker" else "Caregiver"
    }

    // Caregiver CRUD
    fun updateCaregiver(name: String, phone: String, language: String) {
        viewModelScope.launch {
            repository.saveCaregiver(CaregiverEntity(id = 1, name = name, phone = phone, preferredLanguage = language))
        }
    }

    // Child CRUD
    fun registerChild(name: String, dob: String, gender: String, onComplete: (Int) -> Unit) {
        viewModelScope.launch {
            val childId = repository.registerChild(name, dob, gender)
            _selectedChildId.value = childId.toInt()
            onComplete(childId.toInt())
        }
    }

    fun deleteChild(childId: Int) {
        viewModelScope.launch {
            repository.deleteChild(childId)
            if (_selectedChildId.value == childId) {
                _selectedChildId.value = null
            }
        }
    }

    // Growth Record CRUD
    fun addGrowthRecord(weight: Double, height: Double, muac: Double, date: String) {
        val childId = _selectedChildId.value ?: return
        viewModelScope.launch {
            val child = repository.getChildById(childId) ?: return@launch
            val ageMonths = WhoCalculator.calculateAgeInMonths(child.dob, date)

            val wfaZ = WhoCalculator.calculateWfaZScore(weight, ageMonths, child.gender)
            val hfaZ = WhoCalculator.calculateHfaZScore(height, ageMonths, child.gender)
            val wfhZ = WhoCalculator.calculateWfhZScore(weight, height)

            val status = WhoCalculator.determineStatus(wfaZ, hfaZ, wfhZ, muac)

            val record = GrowthRecordEntity(
                childId = childId,
                date = date,
                weight = weight,
                height = height,
                muac = muac,
                weightForAgeZScore = wfaZ,
                heightForAgeZScore = hfaZ,
                weightForHeightZScore = wfhZ,
                status = status
            )
            repository.addGrowthRecord(record)

            // If the status is Risk (MAM or SAM), automatically generate a doctor message/alert for simulation!
            if (status.contains("Risk")) {
                val clinicAlert = if (status.contains("SAM")) {
                    "⚠️ Health Worker Alert triggered! Child ${child.name} has been screened with Severe Acute Malnutrition (WFH Z-Score: $wfhZ, MUAC: ${muac}cm). Please visit Kamuzu Central Hospital immediately or consult the Doctor chat."
                } else {
                    "⚠️ Nutrition Warning: Child ${child.name} has been flagged with Moderate Acute Malnutrition. Please refer to feeding advice and recipes like Likuni Phala porridge."
                }
                repository.insertDoctorMessage(
                    DoctorMessageEntity(
                        childId = childId,
                        sender = "System",
                        content = clinicAlert,
                        isRead = false
                    )
                )
            }
        }
    }

    fun deleteGrowthRecord(recordId: Int) {
        viewModelScope.launch {
            repository.deleteGrowthRecord(recordId)
        }
    }

    // Vaccine Completion
    fun toggleVaccineCompleted(vaccine: VaccineReminderEntity) {
        viewModelScope.launch {
            val updated = vaccine.copy(
                isCompleted = !vaccine.isCompleted,
                completedDate = if (!vaccine.isCompleted) WhoCalculator.getTodayStr() else null
            )
            repository.updateVaccine(updated)
        }
    }

    // Chatbot Interaction
    fun sendChatbotMessage(message: String) {
        if (message.isBlank()) return
        viewModelScope.launch {
            // Log user message
            repository.insertChatbotMessage(isUser = true, message = message)
            _isChatbotLoading.value = true

            // Get current language context
            val currentCaregiver = repository.getCaregiverDirect()
            val lang = currentCaregiver?.preferredLanguage ?: "English"

            // Call Gemini
            val reply = GeminiClient.generateNutritionAdvice(message, lang)

            // Log bot reply
            repository.insertChatbotMessage(isUser = false, message = reply)
            _isChatbotLoading.value = false
        }
    }

    fun clearChatbotHistory() {
        viewModelScope.launch {
            repository.clearChatbotHistory()
        }
    }

    // Doctor Messaging (Caregiver sends)
    fun sendDoctorMessage(content: String) {
        val childId = _selectedChildId.value ?: return
        if (content.isBlank()) return
        viewModelScope.launch {
            repository.insertDoctorMessage(
                DoctorMessageEntity(
                    childId = childId,
                    sender = "Caregiver",
                    content = content
                )
            )

            // SIMULATED DOCTOR REPLY: In a real app this syncs with the server.
            // For capstone & offline excellence, let's trigger an automatic, intelligent, context-aware reply from the Doctor/Nurse after 1.5 seconds!
            kotlinx.coroutines.delay(1500)
            val doctorReply = getSimulatedDoctorResponse(content)
            repository.insertDoctorMessage(
                DoctorMessageEntity(
                    childId = childId,
                    sender = "Doctor",
                    content = doctorReply
                )
            )
        }
    }

    // Doctor/Nurse sends message to child profile from Dashboard
    fun sendOfficialDoctorMessage(childId: Int, content: String) {
        if (content.isBlank()) return
        viewModelScope.launch {
            repository.insertDoctorMessage(
                DoctorMessageEntity(
                    childId = childId,
                    sender = "Doctor",
                    content = content
                )
            )
        }
    }

    private fun getSimulatedDoctorResponse(userMsg: String): String {
        val m = userMsg.lowercase()
        return when {
            m.contains("fever") || m.contains("kutentha") -> {
                "Hello, this is Nurse Banda from Bwaila Hospital. A persistent fever can indicate an infection or malaria. Please bring your child to the Under-5 clinic tomorrow morning for a blood test. Give paracetamol to control the temperature in the meantime."
            }
            m.contains("diarrhea") || m.contains("segula") -> {
                "Hello, this is Dr. Chimwemwe from Kamuzu Central. Diarrhea leads to rapid dehydration. Give your child ORS (Oral Rehydration Salts) with clean boiled water after every loose stool. If they are lethargic or vomiting, bring them to the emergency ward immediately."
            }
            m.contains("phala") || m.contains("porridge") || m.contains("feed") -> {
                "Hello! This is the community nutritionist. Your porridge recipe sounds great! Try adding a spoonful of groundnut flour (soya/groundnuts) and a bit of oil or avocado to increase density. We are happy to review your child's growth at the next health post session."
            }
            else -> {
                "Hello, I have received your query. This is the duty clinician. We have reviewed your child's recent anthropometric measurements. Please ensure you keep up with their immunizations and do not hesitate to bring them to the clinic if you note any lethargy, vomiting, or breathing difficulty."
            }
        }
    }
}
