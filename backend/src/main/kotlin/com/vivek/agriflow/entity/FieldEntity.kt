package com.vivek.agriflow.entity

import jakarta.persistence.*
import java.time.LocalDateTime
import java.util.UUID

@Entity
@Table(name = "fields")
data class FieldEntity(
    @Id
    @Column(length = 36)
    val id: String = UUID.randomUUID().toString(),
    @Column(name = "farm_id", nullable = false, length = 36)
    val farmId: String = "",
    @Column(nullable = false, length = 200)
    var name: String = "",
    @Column(name = "area_acres")
    var areaAcres: Double? = null,
    @Column(name = "soil_type", length = 30)
    var soilType: String? = null,
    @Column(name = "gps_polygon")
    var gpsPolygon: String? = null,
    @Column(name = "created_at")
    val createdAt: LocalDateTime = LocalDateTime.now(),
)
