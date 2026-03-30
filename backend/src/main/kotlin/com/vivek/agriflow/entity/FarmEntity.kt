package com.vivek.agriflow.entity

import jakarta.persistence.*
import java.time.LocalDateTime
import java.util.UUID

@Entity
@Table(name = "farms")
data class FarmEntity(
    @Id
    @Column(length = 36)
    val id: String = UUID.randomUUID().toString(),
    @Column(nullable = false, length = 200)
    var name: String = "",
    @Column(name = "owner_id", length = 36)
    var ownerId: String? = null,
    @Column(name = "location_lat")
    var locationLat: Double? = null,
    @Column(name = "location_lng")
    var locationLng: Double? = null,
    @Column(name = "total_acres")
    var totalAcres: Double? = null,
    @Column(length = 100)
    var state: String? = null,
    @Column(length = 100)
    var district: String? = null,
    @Column(name = "created_at")
    val createdAt: LocalDateTime = LocalDateTime.now(),
)
