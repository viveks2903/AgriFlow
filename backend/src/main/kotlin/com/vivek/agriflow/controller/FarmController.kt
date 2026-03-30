package com.vivek.agriflow.controller

import com.vivek.agriflow.entity.CropSeasonEntity
import com.vivek.agriflow.entity.FieldEntity
import com.vivek.agriflow.repository.CropSeasonRepository
import com.vivek.agriflow.repository.FieldRepository
import org.springframework.http.ResponseEntity
import org.springframework.web.bind.annotation.*
import java.util.UUID

@RestController
@RequestMapping("/api/farms")
class FarmController(
    private val fieldRepo: FieldRepository,
    private val cropSeasonRepo: CropSeasonRepository,
) {
    @GetMapping("/{farmId}/fields")
    fun getFields(@PathVariable farmId: String): ResponseEntity<List<FieldEntity>> =
        ResponseEntity.ok(fieldRepo.findByFarmId(farmId))

    @PostMapping("/{farmId}/fields")
    fun addField(@PathVariable farmId: String, @RequestBody field: FieldEntity): ResponseEntity<FieldEntity> =
        ResponseEntity.ok(fieldRepo.save(field.copy(id = UUID.randomUUID().toString(), farmId = farmId)))

    @GetMapping("/fields/{fieldId}/crop-seasons")
    fun getCropSeasons(@PathVariable fieldId: String): ResponseEntity<List<CropSeasonEntity>> =
        ResponseEntity.ok(cropSeasonRepo.findByFieldId(fieldId))

    @PostMapping("/fields/{fieldId}/crop-seasons")
    fun addCropSeason(@PathVariable fieldId: String, @RequestBody season: CropSeasonEntity): ResponseEntity<CropSeasonEntity> =
        ResponseEntity.ok(cropSeasonRepo.save(season.copy(id = UUID.randomUUID().toString(), fieldId = fieldId)))
}
