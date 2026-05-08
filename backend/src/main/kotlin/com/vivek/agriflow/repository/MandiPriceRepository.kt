package com.vivek.agriflow.repository

import com.vivek.agriflow.entity.MandiPriceEntity
import org.springframework.data.jpa.repository.JpaRepository
import java.time.LocalDate

interface MandiPriceRepository : JpaRepository<MandiPriceEntity, String> {
    fun findByStateIgnoreCaseAndDistrictIgnoreCaseAndCropTypeInAndPriceDate(
        state: String,
        district: String,
        cropTypes: Collection<String>,
        priceDate: LocalDate,
    ): List<MandiPriceEntity>

    fun findByStateIgnoreCaseAndCropTypeInAndPriceDate(
        state: String,
        cropTypes: Collection<String>,
        priceDate: LocalDate,
    ): List<MandiPriceEntity>

    fun findByStateIgnoreCaseAndDistrictIgnoreCaseAndCropTypeInAndPriceDateBetween(
        state: String,
        district: String,
        cropTypes: Collection<String>,
        startDate: LocalDate,
        endDate: LocalDate,
    ): List<MandiPriceEntity>

    fun findByStateIgnoreCaseAndCropTypeInAndPriceDateBetween(
        state: String,
        cropTypes: Collection<String>,
        startDate: LocalDate,
        endDate: LocalDate,
    ): List<MandiPriceEntity>

    fun findByStateIgnoreCaseAndDistrictIgnoreCaseAndMandiNameIgnoreCaseAndCropTypeAndPriceDate(
        state: String,
        district: String,
        mandiName: String,
        cropType: String,
        priceDate: LocalDate,
    ): MandiPriceEntity?
}
