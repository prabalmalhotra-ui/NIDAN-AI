package com.example.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.api.RetrofitClient
import com.example.data.AppDatabase
import com.example.data.ChatMessage
import com.example.data.HealthRepository
import com.example.data.VitalRecord
import com.example.data.MedicineReminder
import android.content.Context
import android.graphics.Paint
import android.graphics.pdf.PdfDocument
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class HealthViewModel(
    application: Application,
    private val repository: HealthRepository
) : AndroidViewModel(application) {

    // --- Authentication & User Profile ---
    private val _currentUserEmail = MutableStateFlow("prabalmalhotra66@gmail.com")
    val currentUserEmail: StateFlow<String> = _currentUserEmail.asStateFlow()

    private val _isUserLoggedIn = MutableStateFlow(true) // Default is logged-in state to match UI
    val isUserLoggedIn: StateFlow<Boolean> = _isUserLoggedIn.asStateFlow()

    fun login(email: String) {
        if (email.isNotBlank()) {
            _currentUserEmail.value = email
            _isUserLoggedIn.value = true
        }
    }

    fun logout() {
        _isUserLoggedIn.value = false
    }

    // --- Health Vitals Tracking ---
    val vitalRecords: StateFlow<List<VitalRecord>> = repository.allVitals
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    // Form inputs for Vitals
    val systolicInput = MutableStateFlow("")
    val diastolicInput = MutableStateFlow("")
    val heartRateInput = MutableStateFlow("")
    val bloodSugarInput = MutableStateFlow("")
    val temperatureInput = MutableStateFlow("")
    val vitalNoteInput = MutableStateFlow("")

    private val _vitalsLogSuccess = MutableStateFlow(false)
    val vitalsLogSuccess: StateFlow<Boolean> = _vitalsLogSuccess.asStateFlow()

    fun saveVitalRecord() {
        viewModelScope.launch {
            val sys = systolicInput.value.toIntOrNull() ?: 0
            val dia = diastolicInput.value.toIntOrNull() ?: 0
            val hr = heartRateInput.value.toIntOrNull() ?: 0
            val sugar = bloodSugarInput.value.toIntOrNull() ?: 0
            val temp = temperatureInput.value.toDoubleOrNull() ?: 0.0
            val note = vitalNoteInput.value

            if (sys > 0 || dia > 0 || hr > 0 || sugar > 0 || temp > 0.0) {
                val record = VitalRecord(
                    systolic = sys,
                    diastolic = dia,
                    heartRate = hr,
                    bloodSugar = sugar,
                    temperature = temp,
                    note = note
                )
                repository.insertVital(record)

                // Reset inputs
                systolicInput.value = ""
                diastolicInput.value = ""
                heartRateInput.value = ""
                bloodSugarInput.value = ""
                temperatureInput.value = ""
                vitalNoteInput.value = ""

                _vitalsLogSuccess.value = true
                viewModelScope.launch {
                    kotlinx.coroutines.delay(2000)
                    _vitalsLogSuccess.value = false
                }
            }
        }
    }

    fun deleteVitalRecord(id: Int) {
        viewModelScope.launch {
            repository.deleteVitalById(id)
        }
    }

    fun clearAllVitals() {
        viewModelScope.launch {
            repository.clearAllVitals()
        }
    }

    // --- AI Chat ---
    val chatMessages: StateFlow<List<ChatMessage>> = repository.allChatMessages
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    private val _isChatLoading = MutableStateFlow(false)
    val isChatLoading: StateFlow<Boolean> = _isChatLoading.asStateFlow()

    init {
        // Seed initial message if database is empty
        viewModelScope.launch {
            repository.allChatMessages.collect { list ->
                if (list.isEmpty()) {
                    repository.insertChatMessage(
                        ChatMessage(
                            sender = "ai",
                            text = "Hello! I am Nidan AI, your clinical-grade health assistant. Describe your symptoms or ask any health-related questions. How can I help you today?"
                        )
                    )
                }
            }
        }
    }

    fun sendChatMessage(text: String) {
        if (text.isBlank()) return

        viewModelScope.launch {
            // Save User message
            repository.insertChatMessage(ChatMessage(sender = "user", text = text))

            _isChatLoading.value = true

            // Send to Gemini with systematic medical guardrails
            val systemInstruction = """
                You are Nidan AI, an advanced, highly precise and empathetic clinical health assistant.
                Your task is to analyze user symptoms and health queries with medical rigor, formatting responses with clean paragraphs and bulletin points.
                CRITICAL INSTRUCTIONS:
                1. Always include a short, non-alarmist medical disclaimer: 'Nidan AI provides educational insights, not binding medical advice. Please consult a qualified practitioner in person if symptoms persist.'
                2. Structure your analysis into clear sections: 
                   - Possible Causes (be precise but cautious)
                   - Suggested Care Levels (e.g. Self-Care, Primary Doctor, Urgent Care, Emergency)
                   - Helpful Questions to ask a physical doctor.
                   - Recommended vital metrics to monitor.
                3. Speak with professional, reassuring, and objective tone. Do not use overly technical jargon without explaining it.
            """.trimIndent()

            val aiResponse = RetrofitClient.generateMedicalContent(text, systemInstruction)

            _isChatLoading.value = false

            // Save AI Response
            repository.insertChatMessage(ChatMessage(sender = "ai", text = aiResponse))
        }
    }

    fun clearChatMessages() {
        viewModelScope.launch {
            repository.clearChat()
            repository.insertChatMessage(
                ChatMessage(
                    sender = "ai",
                    text = "Chat history cleared. How can I assist you with your health today?"
                )
            )
        }
    }

    // --- Symptom Checker Form & Analysis ---
    val symptomsDescription = MutableStateFlow("")
    val symptomsDuration = MutableStateFlow("")
    val symptomsSeverity = MutableStateFlow("Moderate") // Mild, Moderate, Severe
    val userAge = MutableStateFlow("")
    val userGender = MutableStateFlow("Female") // Male, Female, Other
    val additionalNotes = MutableStateFlow("")

    private val _symptomAnalysisResult = MutableStateFlow<String?>(null)
    val symptomAnalysisResult: StateFlow<String?> = _symptomAnalysisResult.asStateFlow()

    private val _symptomAnalysisState = MutableStateFlow("Idle") // Idle, Analyzing, Success, Error
    val symptomAnalysisState: StateFlow<String> = _symptomAnalysisState.asStateFlow()

    fun runSymptomChecker() {
        val desc = symptomsDescription.value
        val duration = symptomsDuration.value
        val severity = symptomsSeverity.value
        val age = userAge.value
        val gender = userGender.value
        val notes = additionalNotes.value

        if (desc.isBlank()) return

        viewModelScope.launch {
            _symptomAnalysisState.value = "Analyzing"
            _symptomAnalysisResult.value = null

            val prompt = """
                Perform a high-precision, clinical-grade symptom check based on the following patient report:
                - Symptoms described: $desc
                - Duration: $duration days
                - Severity: $severity
                - Patient Age: $age
                - Patient Gender: $gender
                - Additional notes: $notes

                Structure the analysis into:
                1. PRIMARY CONCERN LEVEL (Emergency / Schedule Consultation / Home Management) with clear logic.
                2. PROBABLE CONDITIONAL PATHWAYS (List 2-3 medical possibilities based on symptoms).
                3. PREVENTATIVE CARE & LIFESTYLE ADJUSTMENTS (Immediate practical things the user can do to manage symptoms).
                4. RECOMMENDED CLINICAL VITAL RANGES & WHEN TO IMMEDIATELY SEEK EMERGENCY CARE.
            """.trimIndent()

            val systemInstruction = """
                You are Nidan AI's clinical triage analyzer. Review the patient symptoms carefully and output a detailed, structured health report.
                Provide reassuring but extremely precise, clear clinical guidance. Ensure readability with distinct section headings.
                Always append the standard medical disclaimer at the bottom.
            """.trimIndent()

            val result = RetrofitClient.generateMedicalContent(prompt, systemInstruction)

            _symptomAnalysisResult.value = result
            _symptomAnalysisState.value = "Success"
        }
    }

    fun resetSymptomChecker() {
        symptomsDescription.value = ""
        symptomsDuration.value = ""
        symptomsSeverity.value = "Moderate"
        userAge.value = ""
        userGender.value = "Female"
        additionalNotes.value = ""
        _symptomAnalysisResult.value = null
        _symptomAnalysisState.value = "Idle"
    }

    // --- Nearby Hospitals ---
    val hospitalSearchQuery = MutableStateFlow("")
    val hospitalCategoryFilter = MutableStateFlow("All") // All, General, Emergency, Cardiology, Pediatrics

    // Simulated static database of high-quality verified hospitals
    private val allHospitals = listOf(
        Hospital("Max Super Speciality Hospital", "Emergency & Critical Care, Cardiology, Oncology", "0.8 miles", "Open 24 Hours", "+91 11 2651 5050", "Saket, New Delhi", true),
        Hospital("Apollo Hospital", "Emergency Room, Multi-speciality Care, Pediatrics", "1.4 miles", "Open 24 Hours", "+91 44 2829 0200", "Sarita Vihar, New Delhi", true),
        Hospital("Fortis Memorial Research Institute", "Neurology, Cardiology, General Medicine", "2.1 miles", "Open 24 Hours", "+91 124 496 2200", "Sector 44, Gurugram", true),
        Hospital("Medanta - The Medicity", "Multi-organ Transplants, Cardiology, Urgent Triage", "3.5 miles", "Open 24 Hours", "+91 124 414 1414", "Sector 38, Gurugram", true),
        Hospital("Sir Ganga Ram Hospital", "General Medicine, Diagnostics, Pediatrics", "4.2 miles", "Open 24 Hours", "+91 11 2575 7575", "Rajinder Nagar, New Delhi", false),
        Hospital("St. Stephen's Hospital", "Pediatrics, Maternity Care, General Surgery", "5.0 miles", "Open 24 Hours", "+91 11 2396 6000", "Tis Hazari, Delhi", false),
        Hospital("BLK-Max Super Speciality Hospital", "Cancer Center, Critical Care, Cardiology", "5.6 miles", "Open 24 Hours", "+91 11 3040 3040", "Pusa Road, New Delhi", true)
    )

    private val _filteredHospitals = MutableStateFlow(allHospitals)
    val filteredHospitals: StateFlow<List<Hospital>> = _filteredHospitals.asStateFlow()

    init {
        // Collect search & filter changes to update hospital list dynamically
        viewModelScope.launch {
            kotlinx.coroutines.flow.combine(hospitalSearchQuery, hospitalCategoryFilter) { query, category ->
                allHospitals.filter { hospital ->
                    val matchesSearch = hospital.name.contains(query, ignoreCase = true) ||
                            hospital.address.contains(query, ignoreCase = true) ||
                            hospital.specialties.contains(query, ignoreCase = true)

                    val matchesCategory = when (category) {
                        "All" -> true
                        "Emergency" -> hospital.hasEmergency || hospital.specialties.contains("Emergency", ignoreCase = true)
                        "Cardiology" -> hospital.specialties.contains("Cardiology", ignoreCase = true)
                        "Pediatrics" -> hospital.specialties.contains("Pediatrics", ignoreCase = true)
                        else -> hospital.specialties.contains(category, ignoreCase = true)
                    }

                    matchesSearch && matchesCategory
                }
            }.collect { filtered ->
                _filteredHospitals.value = filtered
            }
        }
    }

    // --- Medicine Reminders ---
    val medicineReminders: StateFlow<List<MedicineReminder>> = repository.allReminders
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    val medNameInput = MutableStateFlow("")
    val medDosageInput = MutableStateFlow("")
    val medTimeInput = MutableStateFlow("09:00 AM")
    val medFrequencyInput = MutableStateFlow("Daily") // Daily, Weekly, As needed

    fun addMedicineReminder() {
        viewModelScope.launch {
            val name = medNameInput.value.trim()
            val dosage = medDosageInput.value.trim()
            val time = medTimeInput.value.trim()
            val frequency = medFrequencyInput.value.trim()

            if (name.isNotBlank()) {
                val reminder = MedicineReminder(
                    name = name,
                    dosage = dosage,
                    time = time,
                    frequency = frequency,
                    isCompletedToday = false,
                    lastTakenTimestamp = 0L
                )
                repository.insertReminder(reminder)
                
                // Clear input
                medNameInput.value = ""
                medDosageInput.value = ""
                medTimeInput.value = "09:00 AM"
                medFrequencyInput.value = "Daily"
            }
        }
    }

    fun toggleReminderCompletion(reminder: MedicineReminder) {
        viewModelScope.launch {
            val nextState = !reminder.isCompletedToday
            val takenTime = if (nextState) System.currentTimeMillis() else 0L
            repository.updateReminderCompletion(reminder.id, nextState, takenTime)
        }
    }

    fun deleteReminder(id: Int) {
        viewModelScope.launch {
            repository.deleteReminderById(id)
        }
    }

    fun clearAllReminders() {
        viewModelScope.launch {
            repository.clearAllReminders()
        }
    }

    // --- PDF Report Generator ---
    private val _pdfFileState = MutableStateFlow<File?>(null)
    val pdfFileState: StateFlow<File?> = _pdfFileState.asStateFlow()

    private val _pdfStatusMessage = MutableStateFlow<String?>(null)
    val pdfStatusMessage: StateFlow<String?> = _pdfStatusMessage.asStateFlow()

    fun generatePdfReport(context: Context) {
        viewModelScope.launch {
            try {
                _pdfStatusMessage.value = "Generating clinical PDF report..."
                
                val pdfDocument = PdfDocument()
                // A4 Size: 595 x 842 points
                val pageInfo = PdfDocument.PageInfo.Builder(595, 842, 1).create()
                val page = pdfDocument.startPage(pageInfo)
                val canvas = page.canvas
                
                val titlePaint = Paint().apply {
                    color = android.graphics.Color.parseColor("#1C1B1F")
                    textSize = 20f
                    isFakeBoldText = true
                }
                
                val subtitlePaint = Paint().apply {
                    color = android.graphics.Color.parseColor("#4F378B")
                    textSize = 12f
                    isFakeBoldText = true
                }
                
                val normalPaint = Paint().apply {
                    color = android.graphics.Color.parseColor("#1C1B1F")
                    textSize = 10f
                }
                
                val smallPaint = Paint().apply {
                    color = android.graphics.Color.parseColor("#49454F")
                    textSize = 8f
                }

                val borderPaint = Paint().apply {
                    color = android.graphics.Color.parseColor("#CAC4D0")
                    strokeWidth = 1f
                    style = Paint.Style.STROKE
                }

                // Header
                canvas.drawText("NIDAN AI - Clinical Health Report", 40f, 50f, titlePaint)
                canvas.drawText("Generated on: ${SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault()).format(Date())}", 40f, 75f, smallPaint)
                canvas.drawText("Patient Email: ${currentUserEmail.value}", 40f, 90f, normalPaint)
                
                // Draw decorative line
                canvas.drawLine(40f, 105f, 555f, 105f, borderPaint)
                
                // Vitals Section
                canvas.drawText("RECENT HEALTH VITALS METRICS", 40f, 130f, subtitlePaint)
                
                var currentY = 155f
                val vitals = vitalRecords.value
                if (vitals.isEmpty()) {
                    canvas.drawText("No tracked health records found.", 40f, currentY, normalPaint)
                    currentY += 20f
                } else {
                    // Draw Table Header
                    canvas.drawText("Date", 40f, currentY, subtitlePaint)
                    canvas.drawText("B.P. (mmHg)", 140f, currentY, subtitlePaint)
                    canvas.drawText("Pulse (bpm)", 240f, currentY, subtitlePaint)
                    canvas.drawText("Sugar (mg/dL)", 340f, currentY, subtitlePaint)
                    canvas.drawText("Temp (deg F)", 440f, currentY, subtitlePaint)
                    
                    canvas.drawLine(40f, currentY + 5f, 555f, currentY + 5f, borderPaint)
                    currentY += 20f
                    
                    val sdf = SimpleDateFormat("MM/dd HH:mm", Locale.getDefault())
                    // Draw up to 10 latest vitals
                    vitals.take(10).forEach { record ->
                        if (currentY < 450f) {
                            val dateStr = sdf.format(Date(record.timestamp))
                            canvas.drawText(dateStr, 40f, currentY, normalPaint)
                            canvas.drawText("${record.systolic}/${record.diastolic}", 140f, currentY, normalPaint)
                            canvas.drawText("${record.heartRate}", 240f, currentY, normalPaint)
                            canvas.drawText("${record.bloodSugar}", 340f, currentY, normalPaint)
                            canvas.drawText("${record.temperature}", 440f, currentY, normalPaint)
                            
                            currentY += 15f
                        }
                    }
                }
                
                canvas.drawLine(40f, currentY + 5f, 555f, currentY + 5f, borderPaint)
                currentY += 25f
                
                // Active Medicine Reminders Section
                canvas.drawText("ACTIVE MEDICINE REMINDERS", 40f, currentY, subtitlePaint)
                currentY += 20f
                
                val reminders = medicineReminders.value
                if (reminders.isEmpty()) {
                    canvas.drawText("No active medicine reminders.", 40f, currentY, normalPaint)
                    currentY += 20f
                } else {
                    reminders.forEach { reminder ->
                        if (currentY < 600f) {
                            val status = if (reminder.isCompletedToday) "[Taken]" else "[Pending]"
                            canvas.drawText("${reminder.name} (${reminder.dosage}) - ${reminder.time} - ${reminder.frequency} $status", 40f, currentY, normalPaint)
                            currentY += 15f
                        }
                    }
                }
                
                canvas.drawLine(40f, currentY + 5f, 555f, currentY + 5f, borderPaint)
                currentY += 25f
                
                // Diagnostic Disclaimer
                canvas.drawText("MEDICAL DISCLAIMER:", 40f, 650f, subtitlePaint)
                val disclaimerText1 = "This clinical report is synthesized automatically by Nidan AI for monitoring purposes only."
                val disclaimerText2 = "It is not a binding clinical diagnostic tool. Please discuss this report with your physical"
                val disclaimerText3 = "doctor or medical practitioner."
                canvas.drawText(disclaimerText1, 40f, 670f, smallPaint)
                canvas.drawText(disclaimerText2, 40f, 682f, smallPaint)
                canvas.drawText(disclaimerText3, 40f, 694f, smallPaint)
                
                pdfDocument.finishPage(page)
                
                // Write PDF to cache dir so it can be shared easily
                val file = File(context.cacheDir, "nidan_health_report.pdf")
                val outputStream = FileOutputStream(file)
                pdfDocument.writeTo(outputStream)
                outputStream.close()
                pdfDocument.close()
                
                _pdfFileState.value = file
                _pdfStatusMessage.value = "PDF Report generated successfully!"
            } catch (e: Exception) {
                e.printStackTrace()
                _pdfStatusMessage.value = "Failed to generate report: ${e.localizedMessage}"
            }
        }
    }

    fun clearPdfStatus() {
        _pdfStatusMessage.value = null
    }
}

data class Hospital(
    val name: String,
    val specialties: String,
    val distance: String,
    val openStatus: String,
    val phone: String,
    val address: String,
    val hasEmergency: Boolean
)

@Suppress("UNCHECKED_CAST")
class HealthViewModelFactory(
    private val application: Application,
    private val repository: HealthRepository
) : ViewModelProvider.Factory {
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(HealthViewModel::class.java)) {
            return HealthViewModel(application, repository) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class")
    }
}
