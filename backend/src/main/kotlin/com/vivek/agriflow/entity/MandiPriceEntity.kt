package com.vivek.agriflow.entity

import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.Id
import jakarta.persistence.Table
import jakarta.persistence.UniqueConstraint
import java.time.LocalDate
import java.time.LocalDateTime
import java.util.UUID

@Entity
@Table(
    name = "mandi_prices",
    uniqueConstraints = [
        UniqueConstraint(
            name = "uk_mandi_prices_snapshot",
            columnNames = ["state", "district", "mandi_name", "crop_type", "price_date"],
        ),
    ],
)
data class MandiPriceEntity(
    @Id
    @Column(length = 36)
    val id: String = UUID.randomUUID().toString(),
    @Column(nullable = false, length = 100)
    var state: String = "",
    @Column(nullable = false, length = 100)
    var district: String = "",
    @Column(name = "mandi_name", nullable = false, length = 200)
    var mandiName: String = "",
    @Column(name = "crop_type", nullable = false, length = 50)
    var cropType: String = "",
    @Column(length = 120)
    var variety: String? = null,
    @Column(name = "price_date", nullable = false)
    var priceDate: LocalDate = LocalDate.now(),
    @Column(name = "min_price_rs_per_quintal")
    var minPriceRsPerQuintal: Double? = null,
    @Column(name = "max_price_rs_per_quintal")
    var maxPriceRsPerQuintal: Double? = null,
    @Column(name = "modal_price_rs_per_quintal", nullable = false)
    var modalPriceRsPerQuintal: Double = 0.0,
    @Column(name = "arrival_quantity_tonnes")
    var arrivalQuantityTonnes: Double? = null,
    @Column(nullable = false, length = 30)
    var source: String = "SIMULATED",
    @Column(name = "created_at")
    val createdAt: LocalDateTime = LocalDateTime.now(),
)
