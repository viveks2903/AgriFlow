package com.vivek.agriflow.advisor

import com.russhwolf.settings.Settings
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.plus
import kotlinx.datetime.toInstant
import kotlinx.datetime.toLocalDateTime
import kotlinx.serialization.Serializable
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.json.Json

/**
 * One pesticide application on one field.
 *
 * - Re-entry interval (REI): hours after spraying before workers may enter without protective gear.
 * - Pre-harvest interval (PHI): days after spraying before the crop may be harvested, so residues
 *   fall below legal limits (MRLs). Harvesting early risks buyer/export rejection and health harm.
 */
@Serializable
data class SprayRecord(
    val id: String,
    /** Farm field id when known, so harvest reminders on that field can be checked. */
    val fieldId: String? = null,
    val fieldName: String,
    val productName: String,
    val sprayedAt: LocalDateTime,
    val reEntryIntervalHours: Int,
    val preHarvestIntervalDays: Int,
    val notes: String? = null,
) {
    fun reEntryAt(tz: TimeZone): LocalDateTime =
        sprayedAt.toInstant(tz).plus(reEntryIntervalHours, DateTimeUnit.HOUR, tz).toLocalDateTime(tz)

    fun safeHarvestDate(): LocalDate = sprayedAt.date.plus(preHarvestIntervalDays, DateTimeUnit.DAY)
}

/** Status of a spray record at a moment in time. */
data class SprayStatus(
    val record: SprayRecord,
    val reEntryAt: LocalDateTime,
    val safeHarvestDate: LocalDate,
    val fieldRestricted: Boolean,
    val harvestBlocked: Boolean,
)

fun SprayRecord.statusAt(now: LocalDateTime, tz: TimeZone): SprayStatus {
    val reEntry = reEntryAt(tz)
    val harvest = safeHarvestDate()
    return SprayStatus(
        record = this,
        reEntryAt = reEntry,
        safeHarvestDate = harvest,
        fieldRestricted = now < reEntry,
        harvestBlocked = now.date < harvest,
    )
}

/**
 * Device-local spray log. Kept on the device (not synced) so it works fully offline in the field;
 * a backend table can be added later without changing callers.
 */
class SprayLogStore(
    private val settings: Settings,
    private val json: Json,
) {
    private val serializer = ListSerializer(SprayRecord.serializer())
    private val _records = MutableStateFlow(load())
    val records: StateFlow<List<SprayRecord>> = _records.asStateFlow()

    fun add(record: SprayRecord) = save((_records.value + record).sortedByDescending { it.sprayedAt })

    fun delete(id: String) = save(_records.value.filterNot { it.id == id })

    private fun load(): List<SprayRecord> =
        settings.getStringOrNull(KEY)
            ?.let { runCatching { json.decodeFromString(serializer, it) }.getOrNull() }
            .orEmpty()

    private fun save(list: List<SprayRecord>) {
        settings.putString(KEY, json.encodeToString(serializer, list))
        _records.value = list
    }

    private companion object {
        const val KEY = "spray_log_v1"
    }
}
