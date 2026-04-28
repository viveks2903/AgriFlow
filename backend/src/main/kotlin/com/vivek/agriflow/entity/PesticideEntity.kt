package com.vivek.agriflow.entity

import jakarta.persistence.*
import java.util.UUID

@Entity
@Table(name = "pesticides")
data class PesticideEntity(
    @Id
    @Column(length = 36)
    val id: String = UUID.randomUUID().toString(),
    @Column(nullable = false, length = 200)
    val name: String = "",
    @Column(name = "active_ingredient", length = 200)
    val activeIngredient: String? = null,
    @Column(length = 30)
    val type: String? = null, // FUNGICIDE, INSECTICIDE, etc.
    @Column(name = "crops_json")
    val cropsJson: String? = null, // JSON array of crop names
    @Column(name = "concentration_json")
    val concentrationJson: String? = null,
    @Column(name = "phi_days")
    val phiDays: Int? = null, // Pre-harvest interval
    @Column(name = "rei_hours")
    val reiHours: Int? = null, // Re-entry interval
    @Column(name = "safety_notes")
    val safetyNotes: String? = null,
)
