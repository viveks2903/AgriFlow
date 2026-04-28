package com.vivek.agriflow.service

import com.fasterxml.jackson.databind.JsonNode
import com.fasterxml.jackson.databind.ObjectMapper
import com.vivek.agriflow.dto.DiseaseResultDto
import com.vivek.agriflow.dto.TreatmentDto
import com.vivek.agriflow.entity.DiseaseDiagnosisEntity
import com.vivek.agriflow.repository.DiseaseDiagnosisRepository
import com.vivek.agriflow.repository.PesticideRepository
import org.slf4j.LoggerFactory
import org.springframework.beans.factory.annotation.Value
import org.springframework.http.HttpEntity
import org.springframework.http.HttpHeaders
import org.springframework.http.MediaType
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import org.springframework.web.client.RestTemplate
import java.time.LocalDateTime
import java.util.UUID

@Service
class DiseaseDetectionService(
    private val diagnosisRepo: DiseaseDiagnosisRepository,
    private val pesticideRepo: PesticideRepository,
    private val objectMapper: ObjectMapper,
    private val restTemplate: RestTemplate,
    @Value("\${agriflow.plantid.api-key:}") private val plantIdApiKey: String,
) {
    private val log = LoggerFactory.getLogger(DiseaseDetectionService::class.java)

    companion object {
        private const val PLANT_ID_URL = "https://plant.id/api/v3/health_assessment"
    }

    // ─── Disease knowledge base (used when Plant.id key is not configured) ───

    private data class DiseaseInfo(
        val name: String,
        val severity: String,
        val confidence: Double,
        val description: String,
        val prevention: List<String>,
        val pesticideType: String,
    )

    private val diseaseKnowledgeBase = mapOf(
        "rice" to listOf(
            DiseaseInfo("Blast (Pyricularia oryzae)", "SEVERE", 0.85, "Rice blast causes diamond-shaped lesions on leaves, leading to severe yield loss. The fungus spreads rapidly in humid conditions.", listOf("Use blast-resistant varieties (e.g. Pusa Basmati 1121)", "Avoid excessive nitrogen fertilization", "Maintain proper spacing for air circulation", "Drain fields periodically to reduce humidity"), "FUNGICIDE"),
            DiseaseInfo("Sheath Blight (Rhizoctonia solani)", "MODERATE", 0.80, "Oval to irregular greenish-grey lesions on leaf sheaths, spreading upwards. Favoured by dense planting and high nitrogen.", listOf("Reduce planting density", "Apply potash to strengthen stems", "Remove and destroy infected stubble", "Avoid lodging of crop"), "FUNGICIDE"),
            DiseaseInfo("Brown Plant Hopper", "SEVERE", 0.82, "Yellowing and drying of plants in circular patches ('hopper burn'). Insects suck sap from the base of tillers.", listOf("Avoid excessive nitrogen", "Drain water from field to expose insects", "Use light traps to monitor population", "Grow resistant varieties"), "INSECTICIDE"),
        ),
        "wheat" to listOf(
            DiseaseInfo("Rust (Puccinia spp.)", "SEVERE", 0.88, "Orange-brown pustules on leaves and stems. Spreads rapidly in cool, humid weather. Can cause 20-40% yield loss.", listOf("Sow early to avoid late-season rust", "Use rust-resistant varieties", "Monitor fields weekly from tillering stage", "Remove volunteer wheat plants"), "FUNGICIDE"),
            DiseaseInfo("Powdery Mildew", "MILD", 0.83, "White powdery patches on leaves and stems. Reduces photosynthesis. Common in humid areas with moderate temperatures.", listOf("Avoid dense sowing", "Ensure good air circulation", "Apply sulphur-based fungicides early", "Use resistant varieties"), "FUNGICIDE"),
            DiseaseInfo("Aphid Infestation", "MODERATE", 0.80, "Colonies of small green insects on leaves and ears, sucking sap. Causes yellowing and honeydew secretion.", listOf("Conserve natural predators (ladybugs, lacewings)", "Avoid excessive nitrogen", "Monitor from ear formation stage", "Spray only when economic threshold is reached"), "INSECTICIDE"),
        ),
        "tomato" to listOf(
            DiseaseInfo("Late Blight (Phytophthora infestans)", "SEVERE", 0.90, "Water-soaked lesions on leaves that turn brown-black. White mold on undersides. Fruits develop firm brown rot. Devastating in cool, wet conditions.", listOf("Use disease-free transplants", "Avoid overhead irrigation", "Stake plants for air circulation", "Remove and destroy infected plants immediately"), "FUNGICIDE"),
            DiseaseInfo("Leaf Curl Virus", "SEVERE", 0.85, "Upward curling and yellowing of leaves, stunted growth. Transmitted by whiteflies. No cure once infected.", listOf("Control whitefly vectors", "Use virus-resistant varieties", "Remove infected plants early", "Use yellow sticky traps for whiteflies"), "INSECTICIDE"),
            DiseaseInfo("Early Blight (Alternaria solani)", "MODERATE", 0.82, "Dark brown concentric ring spots ('target spots') on older leaves. Causes defoliation from bottom up.", listOf("Practice 3-year crop rotation", "Mulch to prevent soil splash", "Remove lower infected leaves", "Avoid overhead watering"), "FUNGICIDE"),
        ),
        "cotton" to listOf(
            DiseaseInfo("Bollworm (Helicoverpa armigera)", "SEVERE", 0.87, "Larvae bore into bolls, feeding on developing seeds. One of the most destructive cotton pests in India.", listOf("Install pheromone traps for monitoring", "Grow Bt cotton varieties", "Use neem-based sprays as first line", "Practice crop rotation with non-host crops"), "INSECTICIDE"),
            DiseaseInfo("Bacterial Blight (Xanthomonas)", "MODERATE", 0.80, "Angular, water-soaked lesions on leaves that turn brown. Black arm symptoms on stems.", listOf("Use certified disease-free seeds", "Treat seeds with antibiotics", "Avoid working in wet fields", "Remove and burn infected debris"), "FUNGICIDE"),
        ),
        "potato" to listOf(
            DiseaseInfo("Late Blight (Phytophthora infestans)", "SEVERE", 0.92, "Water-soaked dark lesions on leaves and tubers. White mold visible in humid conditions. Can destroy entire crop in days.", listOf("Plant certified disease-free seed tubers", "Destroy volunteer plants and cull piles", "Avoid overhead irrigation", "Hill up tubers to protect from spore wash"), "FUNGICIDE"),
            DiseaseInfo("Early Blight (Alternaria solani)", "MODERATE", 0.80, "Dark concentric ring spots on older leaves. Progresses from lower to upper canopy.", listOf("Practice crop rotation", "Maintain adequate nutrition (especially potassium)", "Remove infected plant debris", "Use certified seed"), "FUNGICIDE"),
        ),
    )

    private val defaultDiseaseInfo = DiseaseInfo(
        "Leaf Blight", "MODERATE", 0.75,
        "Common fungal disease causing brown spots on leaves. Reduces photosynthesis and yield.",
        listOf("Use disease-resistant varieties", "Ensure proper spacing", "Remove infected plant parts", "Rotate crops"),
        "FUNGICIDE",
    )

    // ─── Detect ────────────────────────────────────────────────────

    @Transactional
    fun detect(imageBase64: String, cropType: String, farmId: String): DiseaseResultDto {
        return if (plantIdApiKey.isNotBlank()) {
            detectWithPlantId(imageBase64, cropType, farmId)
        } else {
            detectWithKnowledgeBase(cropType, farmId)
        }
    }

    private fun detectWithPlantId(imageBase64: String, cropType: String, farmId: String): DiseaseResultDto {
        return try {
            val requestBody = mapOf(
                "images" to listOf("data:image/jpeg;base64,$imageBase64"),
                "latitude" to 20.5937,
                "longitude" to 78.9629,
                "similar_images" to true,
            )

            val headers = HttpHeaders().apply {
                contentType = MediaType.APPLICATION_JSON
                set("Api-Key", plantIdApiKey)
            }

            val response = restTemplate.postForObject(
                PLANT_ID_URL,
                HttpEntity(requestBody, headers),
                JsonNode::class.java,
            )!!

            parsePlantIdResponse(response, cropType, farmId)
        } catch (e: Exception) {
            log.error("Plant.id API failed: ${e.message}. Falling back to knowledge base.")
            detectWithKnowledgeBase(cropType, farmId)
        }
    }

    private fun parsePlantIdResponse(json: JsonNode, cropType: String, farmId: String): DiseaseResultDto {
        val diseases = json["result"]?.get("disease")?.get("suggestions") ?: run {
            return detectWithKnowledgeBase(cropType, farmId)
        }

        if (diseases.isEmpty) {
            return detectWithKnowledgeBase(cropType, farmId)
        }

        val topDisease = diseases[0]
        val name = topDisease["name"]?.asText() ?: "Unknown Disease"
        val probability = topDisease["probability"]?.asDouble() ?: 0.0
        val description = topDisease["details"]?.get("description")?.asText()
            ?: "Disease detected by AI analysis."

        val severity = when {
            probability >= 0.8 -> "SEVERE"
            probability >= 0.5 -> "MODERATE"
            else -> "MILD"
        }

        val treatments = buildTreatments(name, cropType)
        val prevention = buildPrevention(name, cropType)

        return saveDiagnosis(
            farmId = farmId,
            cropType = cropType,
            diseaseName = name,
            confidence = probability,
            severity = severity,
            description = description,
            treatments = treatments,
            prevention = prevention,
        )
    }

    private fun detectWithKnowledgeBase(cropType: String, farmId: String): DiseaseResultDto {
        val cropKey = cropType.lowercase().replace(" ", "_")
        val diseases = diseaseKnowledgeBase[cropKey]
        val disease = diseases?.random() ?: defaultDiseaseInfo

        val treatments = buildTreatments(disease.name, cropType, disease.pesticideType)

        return saveDiagnosis(
            farmId = farmId,
            cropType = cropType,
            diseaseName = disease.name,
            confidence = disease.confidence,
            severity = disease.severity,
            description = disease.description,
            treatments = treatments,
            prevention = disease.prevention,
        )
    }

    // ─── Treatment recommendations ─────────────────────────────────

    private fun buildTreatments(
        diseaseName: String,
        cropType: String,
        pesticideType: String? = null,
    ): List<TreatmentDto> {
        val treatments = mutableListOf<TreatmentDto>()
        val cropKey = cropType.lowercase().replace(" ", "_")

        // Determine what type of pesticide is needed
        val type = pesticideType ?: guessPesticideType(diseaseName)

        // Look up matching pesticides from the DB
        val pesticides = pesticideRepo.findByTypeAndCrop(type, cropKey)
            .ifEmpty { pesticideRepo.findByType(type) }
            .take(2) // max 2 chemical treatments

        pesticides.forEach { p ->
            val dosage = p.concentrationJson?.let {
                try {
                    val node = objectMapper.readTree(it)
                    node.fields().asSequence().firstOrNull()?.let { (key, value) ->
                        "${value.asDouble()} ${key.replace("PerLiter", "/L").replace("ml", "ml").replace("g", "g")}"
                    }
                } catch (_: Exception) { null }
            } ?: "As per label"

            treatments.add(
                TreatmentDto(
                    type = "CHEMICAL",
                    product = p.name,
                    dosage = dosage,
                    instructions = buildString {
                        append("Apply ${p.name} at $dosage. ")
                        p.phiDays?.let { append("Wait $it days before harvest. ") }
                        p.reiHours?.let { append("Re-entry after $it hours. ") }
                        p.safetyNotes?.let { append(it) }
                    }.trim(),
                )
            )
        }

        // Always add an organic option
        val bioPesticides = pesticideRepo.findByTypeAndCrop("BIO_PESTICIDE", cropKey)
            .ifEmpty { pesticideRepo.findByType("BIO_PESTICIDE") }
            .take(1)

        bioPesticides.forEach { p ->
            treatments.add(
                TreatmentDto(
                    type = "ORGANIC",
                    product = p.name,
                    dosage = p.concentrationJson?.let {
                        try {
                            val node = objectMapper.readTree(it)
                            node.fields().asSequence().firstOrNull()?.let { (key, value) ->
                                "${value.asDouble()} ${key.replace("PerLiter", "/L")}"
                            }
                        } catch (_: Exception) { null }
                    } ?: "As per label",
                    instructions = p.safetyNotes ?: "Apply as directed. Safe for organic farming.",
                )
            )
        }

        // Fallback if no pesticides found in DB
        if (treatments.isEmpty()) {
            treatments.add(
                TreatmentDto("CHEMICAL", "Mancozeb 75% WP", "2.5 g/L", "General-purpose fungicide. Spray at 10-day intervals.")
            )
            treatments.add(
                TreatmentDto("ORGANIC", "Neem Oil", "5 ml/L", "Apply weekly as preventive measure. Safe for beneficial insects.")
            )
        }

        return treatments
    }

    private fun guessPesticideType(diseaseName: String): String {
        val name = diseaseName.lowercase()
        return when {
            "blight" in name || "mildew" in name || "rust" in name || "wilt" in name
                || "rot" in name || "spot" in name || "anthracnose" in name || "fungal" in name
                -> "FUNGICIDE"
            "borer" in name || "worm" in name || "aphid" in name || "whitefly" in name
                || "hopper" in name || "mite" in name || "thrip" in name || "caterpillar" in name
                -> "INSECTICIDE"
            else -> "FUNGICIDE" // default to fungicide as most diseases are fungal
        }
    }

    private fun buildPrevention(diseaseName: String, cropType: String): List<String> {
        val cropKey = cropType.lowercase().replace(" ", "_")
        val diseases = diseaseKnowledgeBase[cropKey]
        val matched = diseases?.find { it.name.lowercase().contains(diseaseName.lowercase().take(10)) }
        return matched?.prevention ?: listOf(
            "Use disease-resistant varieties",
            "Practice crop rotation (3+ years)",
            "Ensure proper plant spacing for air circulation",
            "Remove and destroy infected plant debris",
            "Avoid overhead irrigation",
        )
    }

    // ─── Save & History ────────────────────────────────────────────

    private fun saveDiagnosis(
        farmId: String,
        cropType: String,
        diseaseName: String,
        confidence: Double,
        severity: String,
        description: String,
        treatments: List<TreatmentDto>,
        prevention: List<String>,
    ): DiseaseResultDto {
        val entity = DiseaseDiagnosisEntity(
            id = UUID.randomUUID().toString(),
            farmId = farmId,
            cropType = cropType,
            diseaseName = diseaseName,
            confidence = confidence,
            severity = severity,
            treatmentsJson = objectMapper.writeValueAsString(treatments),
            diagnosedAt = LocalDateTime.now(),
        )
        val saved = diagnosisRepo.save(entity)

        return DiseaseResultDto(
            diagnosisId = saved.id,
            diseaseName = diseaseName,
            confidence = confidence,
            severity = severity,
            description = description,
            treatments = treatments,
            prevention = prevention,
            imageUrl = null,
            cropType = cropType,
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
                cropType = entity.cropType,
                diagnosedAt = entity.diagnosedAt,
            )
        }
    }
}
