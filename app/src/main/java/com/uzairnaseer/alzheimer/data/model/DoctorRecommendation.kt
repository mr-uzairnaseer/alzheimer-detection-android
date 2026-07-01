package com.uzairnaseer.alzheimer.data.model

data class DoctorInfo(
    val name: String,
    val specialty: String,
    val hospital: String,
    val phone: String
)

object DoctorRecommendations {

    private val doctors = listOf(
        DoctorInfo(
            name = "Dr. Ahmed Hassan",
            specialty = "Neurologist",
            hospital = "City Medical Center",
            phone = "+92 300 1112233"
        ),
        DoctorInfo(
            name = "Dr. Sara Khan",
            specialty = "Geriatric Neurologist",
            hospital = "National Brain Institute",
            phone = "+92 321 4445566"
        ),
        DoctorInfo(
            name = "Dr. Usman Ali",
            specialty = "Alzheimer's Specialist",
            hospital = "Memorial Hospital",
            phone = "+92 333 7778899"
        ),
        DoctorInfo(
            name = "Dr. Fatima Raza",
            specialty = "Senior Neurologist",
            hospital = "Care Plus Hospital",
            phone = "+92 345 2223344"
        ),
        DoctorInfo(
            name = "Dr. Imran Siddiqui",
            specialty = "Neuropsychiatrist",
            hospital = "Health First Clinic",
            phone = "+92 312 9998877"
        )
    )

    fun forStage(predictedClass: String): DoctorInfo? {
        val stage = predictedClass.lowercase()
        return when {
            stage.contains("non") && stage.contains("dement") -> doctors[0]
            stage.contains("very mild") -> doctors[1]
            stage.contains("mild") && !stage.contains("very") -> doctors[2]
            stage.contains("moderate") -> doctors[3]
            else -> doctors[4]
        }
    }

    fun consultationMessage(predictedClass: String): String {
        val doctor = forStage(predictedClass) ?: return "Please consult a neurologist for further evaluation."
        return "If this stage is detected, please consult ${doctor.name} (${doctor.specialty})."
    }
}
