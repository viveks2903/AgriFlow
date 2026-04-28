package com.vivek.agriflow.service

import com.vivek.agriflow.dto.DiseaseResultDto
import com.vivek.agriflow.dto.TreatmentDto
import com.vivek.agriflow.entity.DiseaseDiagnosisEntity
import com.vivek.agriflow.repository.DiseaseDiagnosisRepository
import com.fasterxml.jackson.databind.ObjectMapper
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.time.LocalDateTime
import java.util.UUID

@Service
class DiseaseDetectionService(
    private val diagnosisRepo: DiseaseDiagnosisRepository,
    private val objectMapper: ObjectMapper,
) {
    @Transactional
    fun detect(imageBase64: String, cropType: String, farmId: String): DiseaseResultDto {
        // MVP: return mock result. Replace with Plant.id API call.
        val treatments = listOf(
            TreatmentDto("CHEMICAL", "Mancozeb 75% WP", "2g/L", "Spray at 10-day intervals. Avoid spraying during rain."),
            TreatmentDto("ORGANIC", "Neem oil extract", "5ml/L", "Apply weekly as preventive measure."),
        )
        val prevention = listOf(
            "Use disease-resistant varieties",
            "Ensure proper spacing for air circulation",
            "Remove and destroy infected plant parts",
            "Rotate crops to break disease cycle",
        )

        val entity = DiseaseDiagnosisEntity(
            id = UUID.randomUUID().toString(),
            farmId = farmId,
            cropType = cropType,
            diseaseName = "Leaf Blight",
            confidence = 0.87,
            severity = "MODERATE",
            treatmentsJson = objectMapper.writeValueAsString(treatments),
            diagnosedAt = LocalDateTime.now(),
        )
        val saved = diagnosisRepo.save(entity)

        return DiseaseResultDto(
            diagnosisId = saved.id,
            diseaseName = "Leaf Blight",
            confidence = 0.87,
            severity = "MODERATE",
            description = "Leaf blight is a common fungal disease that causes brown lesions on leaves, leading to reduced photosynthesis and yield loss.",
            treatments = treatments,
            prevention = prevention,
            imageUrl = null,
            diagnosedAt = saved.diagnosedAt,
        )
    }

    fun getHistory(farmId: String): List<DiseaseResultDto> {
        return diagnosisRepo.findByFarmIdOrderByDiagnosedAtDesc(farmId).map { entity ->
            val treatments = if (entity.treatmentsJson != null) {
                try {
                    objectMapper.readValue(
                        entity.treatmentsJson,
                        objectMapper.typeFactory.constructCollectionType(List::class.java, TreatmentDto::class.java),
                    )
                } catch (_: Exception) { emptyList() }
            } else emptyList<TreatmentDto>()

            DiseaseResultDto(
                diagnosisId = entity.id,
                diseaseName = entity.diseaseName ?: "Unknown",
                confidence = entity.confidence ?: 0.0,
                severity = entity.severity ?: "UNKNOWN",
                description = "Diagnosis from ${entity.diagnosedAt}",
                treatments = treatments,
                prevention = emptyList(),
                imageUrl = entity.imageUrl,
                diagnosedAt = entity.diagnosedAt,
            )
        }
    }
}
