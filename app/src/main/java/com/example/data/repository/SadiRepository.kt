package com.example.data.repository

import androidx.compose.runtime.Immutable
import androidx.room.withTransaction
import com.example.data.local.AppDatabase
import com.example.data.local.DhikrSessionRecord
import com.example.data.local.DiaryEntry
import com.example.data.local.PrayerDao
import com.example.data.local.PrayerRecord
import com.example.data.local.PrayerStatus
import com.example.data.local.PrayerType
import com.example.data.local.QadaDao
import com.example.data.local.QadaRecord
import com.example.ui.util.BanglaUtil
import com.example.ui.util.CalendarUtil
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import java.time.LocalDate
import java.time.temporal.ChronoUnit

@Immutable
data class DayPrayerSummary(
    val date: String,
    val fajr: PrayerRecord?,
    val dhuhr: PrayerRecord?,
    val asr: PrayerRecord?,
    val maghrib: PrayerRecord?,
    val isha: PrayerRecord?
) {
    val totalRecorded: Int
        get() = listOfNotNull(fajr, dhuhr, asr, maghrib, isha).count {
            it.status != PrayerStatus.NOT_RECORDED.name
        }

    val performedOnTimeCount: Int
        get() = listOfNotNull(fajr, dhuhr, asr, maghrib, isha).count {
            it.status == PrayerStatus.PERFORMED_ON_TIME.name
        }

    val missedCount: Int
        get() = listOfNotNull(fajr, dhuhr, asr, maghrib, isha).count {
            it.status == PrayerStatus.MISSED.name
        }

    val qadaCompletedCount: Int
        get() = listOfNotNull(fajr, dhuhr, asr, maghrib, isha).count {
            it.status == PrayerStatus.QADA_COMPLETED.name
        }
}

@Immutable
data class QadaSummary(
    val totalOutstanding: Int,
    val totalCompleted: Int,
    val outstandingByPrayer: Map<PrayerType, Int>,
    val completedByPrayer: Map<PrayerType, Int>
)

@Immutable
data class PrayerReport(
    val startDate: String,
    val endDate: String,
    val totalDays: Int,
    val expectedPrayers: Int, // totalDays * 5
    val onTimeCount: Int,
    val qadaCompletedCount: Int,
    val missedOutstandingCount: Int,
    val unrecordedCount: Int,
    val recordedTotal: Int
) {
    val onTimePercentageOfRecorded: Float?
        get() = if (recordedTotal > 0) (onTimeCount.toFloat() / recordedTotal.toFloat()) * 100f else null

    val totalFulfilledPercentageOfRecorded: Float?
        get() = if (recordedTotal > 0) ((onTimeCount + qadaCompletedCount).toFloat() / recordedTotal.toFloat()) * 100f else null
}

enum class PrayerHistoryFilter(val labelBangla: String) {
    ALL("সর্বমোট নামাজ"),
    PERFORMED_ON_TIME("সময়মতো আদায়"),
    TOTAL_MISSED("মোট ছুটে যাওয়া"),
    TOTAL_QAZA("মোট কাজা"),
    QADA_COMPLETED("আদায়কৃত কাজা"),
    REMAINING_QAZA("বাকি কাজা");

    companion object {
        fun fromName(name: String?): PrayerHistoryFilter {
            return entries.firstOrNull { it.name.equals(name, ignoreCase = true) } ?: ALL
        }
    }
}

@Immutable
data class PrayerHistoryItem(
    val uniqueKey: String,
    val prayerRecordId: Long?,
    val qadaRecordId: Long?,
    val prayerType: PrayerType,
    val originalDate: String,
    val englishWeekday: String,
    val banglaWeekday: String,
    val status: PrayerStatus,
    val completionDate: String? = null,
    val notes: String? = null,
    val isHistoricalStandaloneQada: Boolean = false
)

@Immutable
data class PeriodPrayerStats(
    val periodKey: String,
    val labelBangla: String,
    val totalRecorded: Int = 0,
    val performedOnTime: Int = 0,
    val totalMissed: Int = 0,      // Remaining Qaza + Completed Qaza (every originally missed prayer)
    val totalQaza: Int = 0,        // Remaining Qaza + Completed Qaza
    val completedQaza: Int = 0,
    val remainingQaza: Int = 0
) {
    /** Strictly on-time prayers ONLY. Never counts Qaza completed later as on-time. */
    val onTimePercentage: Float?
        get() = if (totalRecorded > 0) (performedOnTime.toFloat() / totalRecorded.toFloat()) * 100f else null

    /** Overall completion including both on-time and later completed Qaza prayers. */
    val overallCompletionPercentage: Float?
        get() = if (totalRecorded > 0) ((performedOnTime + completedQaza).toFloat() / totalRecorded.toFloat()) * 100f else null
}

@Immutable
data class TotalPrayerStatsDashboard(
    val allTime: PeriodPrayerStats = PeriodPrayerStats("ALL", "সর্বমোট"),
    val daily: PeriodPrayerStats = PeriodPrayerStats("DAILY", "আজকের (দৈনিক)"),
    val weekly: PeriodPrayerStats = PeriodPrayerStats("WEEKLY", "সাপ্তাহিক (৭ দিন)"),
    val monthly: PeriodPrayerStats = PeriodPrayerStats("MONTHLY", "মাসিক (এই মাস)"),
    val yearly: PeriodPrayerStats = PeriodPrayerStats("YEARLY", "বার্ষিক (এই বছর)"),
    val historyItems: List<PrayerHistoryItem> = emptyList()
)

class SadiRepository(private val database: AppDatabase) {
    private val prayerDao: PrayerDao = database.prayerDao()
    private val qadaDao: QadaDao = database.qadaDao()
    private val diaryDao = database.diaryDao()
    private val dhikrDao = database.dhikrDao()

    fun getPrayersForDate(date: String): Flow<DayPrayerSummary> {
        return prayerDao.getPrayersForDate(date).map { list ->
            DayPrayerSummary(
                date = date,
                fajr = list.firstOrNull { it.prayerName == PrayerType.FAJR.name },
                dhuhr = list.firstOrNull { it.prayerName == PrayerType.DHUHR.name },
                asr = list.firstOrNull { it.prayerName == PrayerType.ASR.name },
                maghrib = list.firstOrNull { it.prayerName == PrayerType.MAGHRIB.name },
                isha = list.firstOrNull { it.prayerName == PrayerType.ISHA.name }
            )
        }.flowOn(Dispatchers.Default)
    }

    suspend fun getRecordedCountForDateSync(date: String): Int {
        return prayerDao.getRecordedCountForDateSync(date)
    }

    suspend fun updatePrayerStatus(
        date: String,
        prayerType: PrayerType,
        newStatus: PrayerStatus,
        notes: String? = null
    ) {
        database.withTransaction {
            val existing = prayerDao.getPrayer(date, prayerType.name)
            val now = System.currentTimeMillis()
            val todayStr = BanglaUtil.todayDateString()

            if (newStatus == PrayerStatus.NOT_RECORDED) {
                if (existing != null) {
                    qadaDao.deleteQadaByPrayerRecordId(existing.id)
                    prayerDao.deletePrayerById(existing.id)
                }
                return@withTransaction
            }

            val completionDateToSave: String?
            val completionTimestampToSave: Long?
            when (newStatus) {
                PrayerStatus.QADA_COMPLETED -> {
                    completionDateToSave = existing?.completionDate ?: todayStr
                    completionTimestampToSave = existing?.completionTimestamp ?: now
                }
                PrayerStatus.MISSED, PrayerStatus.PERFORMED_ON_TIME, PrayerStatus.NOT_RECORDED -> {
                    completionDateToSave = null
                    completionTimestampToSave = null
                }
            }

            val recordToSave = existing?.copy(
                status = newStatus.name,
                recordedAt = now,
                notes = notes ?: existing.notes,
                completionDate = completionDateToSave,
                completionTimestamp = completionTimestampToSave
            ) ?: PrayerRecord(
                date = date,
                prayerName = prayerType.name,
                status = newStatus.name,
                recordedAt = now,
                notes = notes,
                completionDate = completionDateToSave,
                completionTimestamp = completionTimestampToSave
            )

            val recordId = prayerDao.insertOrUpdate(recordToSave)
            val finalRecordId = if (recordToSave.id != 0L) recordToSave.id else recordId

            val existingQada = qadaDao.getQadaByPrayerRecordId(finalRecordId)

            when (newStatus) {
                PrayerStatus.MISSED -> {
                    if (existingQada == null) {
                        qadaDao.insertQada(
                            QadaRecord(
                                prayerRecordId = finalRecordId,
                                prayerName = prayerType.name,
                                originalMissedDate = date,
                                isCompleted = false,
                                notes = notes ?: existing?.notes
                            )
                        )
                    } else if (existingQada.isCompleted) {
                        qadaDao.updateQada(
                            existingQada.copy(
                                isCompleted = false,
                                completionDate = null,
                                completionTimestamp = null,
                                notes = notes ?: existingQada.notes
                            )
                        )
                    }
                }
                PrayerStatus.QADA_COMPLETED -> {
                    val compDate = completionDateToSave ?: todayStr
                    val compTs = completionTimestampToSave ?: now
                    if (existingQada == null) {
                        qadaDao.insertQada(
                            QadaRecord(
                                prayerRecordId = finalRecordId,
                                prayerName = prayerType.name,
                                originalMissedDate = date,
                                isCompleted = true,
                                completionDate = compDate,
                                completionTimestamp = compTs,
                                notes = notes ?: existing?.notes
                            )
                        )
                    } else {
                        qadaDao.updateQada(
                            existingQada.copy(
                                isCompleted = true,
                                completionDate = existingQada.completionDate ?: compDate,
                                completionTimestamp = existingQada.completionTimestamp ?: compTs,
                                notes = notes ?: existingQada.notes
                            )
                        )
                    }
                }
                PrayerStatus.PERFORMED_ON_TIME -> {
                    if (existingQada != null) {
                        qadaDao.deleteQada(existingQada.id)
                    }
                }
                PrayerStatus.NOT_RECORDED -> {}
            }
        }
    }

    // Complete Prayer Statistics & History Dashboard flow (strictly separates PERFORMED_ON_TIME, MISSED, QADA_COMPLETED)
    fun getTotalPrayerStatsDashboard(): Flow<TotalPrayerStatsDashboard> {
        return combine(
            prayerDao.getAllPrayerRecords(),
            qadaDao.getAllQadaRecords()
        ) { prayers, qadas ->
            val qadaByPrayerId = qadas.filter { it.prayerRecordId != null }.associateBy { it.prayerRecordId!! }
            val standaloneQadas = qadas.filter { it.prayerRecordId == null }

            val items = mutableListOf<PrayerHistoryItem>()

            for (p in prayers) {
                val status = PrayerStatus.fromName(p.status)
                if (status == PrayerStatus.NOT_RECORDED) continue
                val type = PrayerType.fromName(p.prayerName)
                val parsed = BanglaUtil.parseDate(p.date)
                val linkedQada = qadaByPrayerId[p.id]

                val resolvedCompletionDate = when (status) {
                    PrayerStatus.QADA_COMPLETED -> p.completionDate ?: linkedQada?.completionDate
                    else -> null
                }

                items.add(
                    PrayerHistoryItem(
                        uniqueKey = "prayer_${p.id}",
                        prayerRecordId = p.id,
                        qadaRecordId = linkedQada?.id,
                        prayerType = type,
                        originalDate = p.date,
                        englishWeekday = CalendarUtil.getEnglishWeekday(parsed.dayOfWeek),
                        banglaWeekday = CalendarUtil.getBanglaWeekday(parsed.dayOfWeek),
                        status = status,
                        completionDate = resolvedCompletionDate,
                        notes = p.notes ?: linkedQada?.notes,
                        isHistoricalStandaloneQada = false
                    )
                )
            }

            // Include standalone historical Qada records (added manually in Qada Ledger without PrayerRecord)
            for (q in standaloneQadas) {
                val type = PrayerType.fromName(q.prayerName)
                val parsed = BanglaUtil.parseDate(q.originalMissedDate)
                val status = if (q.isCompleted) PrayerStatus.QADA_COMPLETED else PrayerStatus.MISSED
                items.add(
                    PrayerHistoryItem(
                        uniqueKey = "qada_${q.id}",
                        prayerRecordId = null,
                        qadaRecordId = q.id,
                        prayerType = type,
                        originalDate = q.originalMissedDate,
                        englishWeekday = CalendarUtil.getEnglishWeekday(parsed.dayOfWeek),
                        banglaWeekday = CalendarUtil.getBanglaWeekday(parsed.dayOfWeek),
                        status = status,
                        completionDate = if (q.isCompleted) q.completionDate else null,
                        notes = q.notes,
                        isHistoricalStandaloneQada = true
                    )
                )
            }

            // Sort newest original date first, then Fajr..Isha order
            val sortedItems = items.sortedWith(
                compareByDescending<PrayerHistoryItem> { it.originalDate }
                    .thenBy { it.prayerType.orderIndex }
            )

            val today = LocalDate.now()
            val todayStr = today.toString()
            val weekStartStr = today.minusDays(6).toString()
            val monthStartStr = today.withDayOfMonth(1).toString()
            val yearStartStr = today.withDayOfYear(1).toString()

            TotalPrayerStatsDashboard(
                allTime = computePeriodStats("ALL", "সর্বমোট", sortedItems),
                daily = computePeriodStats("DAILY", "আজকের (দৈনিক)", sortedItems.filter { it.originalDate == todayStr }),
                weekly = computePeriodStats("WEEKLY", "সাপ্তাহিক (৭ দিন)", sortedItems.filter { it.originalDate in weekStartStr..todayStr }),
                monthly = computePeriodStats("MONTHLY", "মাসিক (এই মাস)", sortedItems.filter { it.originalDate in monthStartStr..todayStr }),
                yearly = computePeriodStats("YEARLY", "বার্ষিক (এই বছর)", sortedItems.filter { it.originalDate in yearStartStr..todayStr }),
                historyItems = sortedItems
            )
        }.flowOn(Dispatchers.Default)
    }

    private fun computePeriodStats(
        key: String,
        label: String,
        items: List<PrayerHistoryItem>
    ): PeriodPrayerStats {
        var onTime = 0
        var remainingQaza = 0
        var completedQaza = 0
        for (item in items) {
            when (item.status) {
                PrayerStatus.PERFORMED_ON_TIME -> onTime++
                PrayerStatus.MISSED -> remainingQaza++
                PrayerStatus.QADA_COMPLETED -> completedQaza++
                PrayerStatus.NOT_RECORDED -> {}
            }
        }
        val totalQaza = remainingQaza + completedQaza
        val totalRecorded = onTime + totalQaza
        return PeriodPrayerStats(
            periodKey = key,
            labelBangla = label,
            totalRecorded = totalRecorded,
            performedOnTime = onTime,
            totalMissed = totalQaza,
            totalQaza = totalQaza,
            completedQaza = completedQaza,
            remainingQaza = remainingQaza
        )
    }

    /**
     * Marks any missed prayer item from History or Qada Ledger as Qaza Completed.
     * Preserves originalMissedDate, saves completionDate separately, prevents duplicates.
     */
    suspend fun markHistoryItemAsQazaCompleted(
        item: PrayerHistoryItem,
        completionDate: String = BanglaUtil.todayDateString(),
        notes: String? = null
    ) {
        if (item.status == PrayerStatus.QADA_COMPLETED) return
        database.withTransaction {
            val now = System.currentTimeMillis()
            val existingQada = when {
                item.qadaRecordId != null -> qadaDao.getQadaById(item.qadaRecordId)
                item.prayerRecordId != null -> qadaDao.getQadaByPrayerRecordId(item.prayerRecordId)
                else -> null
            }

            if (existingQada != null) {
                qadaDao.updateQada(
                    existingQada.copy(
                        isCompleted = true,
                        completionDate = completionDate,
                        completionTimestamp = now,
                        notes = notes ?: existingQada.notes
                    )
                )
            } else {
                qadaDao.insertQada(
                    QadaRecord(
                        prayerRecordId = item.prayerRecordId,
                        prayerName = item.prayerType.name,
                        originalMissedDate = item.originalDate,
                        isCompleted = true,
                        completionDate = completionDate,
                        completionTimestamp = now,
                        notes = notes ?: item.notes
                    )
                )
            }

            item.prayerRecordId?.let { pId ->
                val prayer = prayerDao.getPrayerById(pId)
                if (prayer != null) {
                    prayerDao.update(
                        prayer.copy(
                            status = PrayerStatus.QADA_COMPLETED.name,
                            completionDate = completionDate,
                            completionTimestamp = now,
                            notes = notes ?: prayer.notes
                        )
                    )
                }
            }
        }
    }

    suspend fun revertHistoryItemToMissed(item: PrayerHistoryItem) {
        if (item.status != PrayerStatus.QADA_COMPLETED) return
        database.withTransaction {
            val existingQada = when {
                item.qadaRecordId != null -> qadaDao.getQadaById(item.qadaRecordId)
                item.prayerRecordId != null -> qadaDao.getQadaByPrayerRecordId(item.prayerRecordId)
                else -> null
            }

            if (existingQada != null) {
                qadaDao.updateQada(
                    existingQada.copy(
                        isCompleted = false,
                        completionDate = null,
                        completionTimestamp = null
                    )
                )
            }

            item.prayerRecordId?.let { pId ->
                val prayer = prayerDao.getPrayerById(pId)
                if (prayer != null) {
                    prayerDao.update(
                        prayer.copy(
                            status = PrayerStatus.MISSED.name,
                            completionDate = null,
                            completionTimestamp = null
                        )
                    )
                }
            }
        }
    }

    // Qada Ledger methods
    fun getAllQadaRecords(): Flow<List<QadaRecord>> = qadaDao.getAllQadaRecords()

    fun getOutstandingQadaRecords(): Flow<List<QadaRecord>> = qadaDao.getOutstandingQadas()

    fun getCompletedQadaRecords(): Flow<List<QadaRecord>> = qadaDao.getCompletedQadas()

    fun getQadaSummary(): Flow<QadaSummary> {
        return qadaDao.getAllQadaRecords().map { list ->
            val outstanding = list.filter { !it.isCompleted }
            val completed = list.filter { it.isCompleted }

            val outMap = PrayerType.entries.associateWith { type ->
                outstanding.count { it.prayerName == type.name }
            }
            val compMap = PrayerType.entries.associateWith { type ->
                completed.count { it.prayerName == type.name }
            }

            QadaSummary(
                totalOutstanding = outstanding.size,
                totalCompleted = completed.size,
                outstandingByPrayer = outMap,
                completedByPrayer = compMap
            )
        }.flowOn(Dispatchers.Default)
    }

    suspend fun markQadaAsCompleted(
        qadaId: Long,
        completionDate: String = BanglaUtil.todayDateString(),
        notes: String? = null
    ) {
        database.withTransaction {
            val qada = qadaDao.getQadaById(qadaId) ?: return@withTransaction
            if (qada.isCompleted) return@withTransaction
            val now = System.currentTimeMillis()
            val updated = qada.copy(
                isCompleted = true,
                completionDate = completionDate,
                completionTimestamp = now,
                notes = notes ?: qada.notes
            )
            qadaDao.updateQada(updated)

            qada.prayerRecordId?.let { prayerId ->
                val prayer = prayerDao.getPrayerById(prayerId)
                if (prayer != null) {
                    prayerDao.update(
                        prayer.copy(
                            status = PrayerStatus.QADA_COMPLETED.name,
                            completionDate = completionDate,
                            completionTimestamp = now
                        )
                    )
                }
            }
        }
    }

    suspend fun revertQadaCompletion(qadaId: Long) {
        database.withTransaction {
            val qada = qadaDao.getQadaById(qadaId) ?: return@withTransaction
            val updated = qada.copy(
                isCompleted = false,
                completionDate = null,
                completionTimestamp = null
            )
            qadaDao.updateQada(updated)

            qada.prayerRecordId?.let { prayerId ->
                val prayer = prayerDao.getPrayerById(prayerId)
                if (prayer != null) {
                    prayerDao.update(
                        prayer.copy(
                            status = PrayerStatus.MISSED.name,
                            completionDate = null,
                            completionTimestamp = null
                        )
                    )
                }
            }
        }
    }

    suspend fun addHistoricalQada(
        prayerType: PrayerType,
        originalMissedDate: String,
        isCompleted: Boolean = false,
        completionDate: String? = null,
        notes: String? = null
    ) {
        qadaDao.insertQada(
            QadaRecord(
                prayerRecordId = null,
                prayerName = prayerType.name,
                originalMissedDate = originalMissedDate,
                isCompleted = isCompleted,
                completionDate = if (isCompleted) (completionDate ?: BanglaUtil.todayDateString()) else null,
                completionTimestamp = if (isCompleted) System.currentTimeMillis() else null,
                notes = notes
            )
        )
    }

    suspend fun deleteQada(qadaId: Long) {
        database.withTransaction {
            val qada = qadaDao.getQadaById(qadaId) ?: return@withTransaction
            qada.prayerRecordId?.let { prayerId ->
                prayerDao.deletePrayerById(prayerId)
            }
            qadaDao.deleteQada(qadaId)
        }
    }

    // Dhikr methods
    fun getAllDhikrSessions(): Flow<List<DhikrSessionRecord>> = dhikrDao.getAllSessions()

    fun getDhikrSessionCount(): Flow<Int> = dhikrDao.getSessionCount()

    suspend fun saveDhikrSession(
        dhikrName: String,
        arabicText: String,
        targetCount: Int,
        completedCount: Int
    ) {
        if (completedCount <= 0) return
        dhikrDao.insertSession(
            DhikrSessionRecord(
                dhikrName = dhikrName,
                arabicText = arabicText,
                targetCount = targetCount,
                completedCount = completedCount
            )
        )
    }

    // Diary methods
    fun getAllDiaryEntries(): Flow<List<DiaryEntry>> = diaryDao.getAllEntries()

    fun getDiaryEntryCount(): Flow<Int> = diaryDao.getEntryCount()

    fun getDiaryEntry(date: String): Flow<DiaryEntry?> = diaryDao.getEntryForDate(date)

    fun searchDiary(query: String): Flow<List<DiaryEntry>> = diaryDao.searchEntries(query)

    suspend fun saveDiaryEntry(entry: DiaryEntry) = diaryDao.insertOrUpdate(entry)

    suspend fun deleteDiaryEntry(date: String) = diaryDao.deleteEntry(date)

    suspend fun getEarliestPrayerDate(): String? = prayerDao.getEarliestPrayerDate()

    // Reports calculation
    fun getPrayerReport(startDate: String, endDate: String): Flow<PrayerReport> {
        val start = BanglaUtil.parseDate(startDate)
        val end = BanglaUtil.parseDate(endDate)
        val today = LocalDate.now()

        val effectiveEnd = if (end.isAfter(today)) today else end
        val effectiveStart = if (start.isAfter(today)) today else start

        val days = (ChronoUnit.DAYS.between(effectiveStart, effectiveEnd) + 1).toInt().coerceAtLeast(1)
        val expected = days * 5

        return prayerDao.getPrayersBetweenDates(startDate, endDate).map { records ->
            val onTime = records.count { it.status == PrayerStatus.PERFORMED_ON_TIME.name }
            val qadaCompleted = records.count { it.status == PrayerStatus.QADA_COMPLETED.name }
            val missed = records.count { it.status == PrayerStatus.MISSED.name }
            val recorded = onTime + qadaCompleted + missed
            val unrecorded = (expected - recorded).coerceAtLeast(0)

            PrayerReport(
                startDate = startDate,
                endDate = endDate,
                totalDays = days,
                expectedPrayers = expected,
                onTimeCount = onTime,
                qadaCompletedCount = qadaCompleted,
                missedOutstandingCount = missed,
                unrecordedCount = unrecorded,
                recordedTotal = recorded
            )
        }.flowOn(Dispatchers.Default)
    }

    // Export to CSV
    suspend fun generateCsvExport(): String {
        val prayers = prayerDao.getAllPrayerRecordsSync()
        val qadas = qadaDao.getAllQadaRecordsSync()
        val diaries = diaryDao.getAllEntriesSync()

        val sb = StringBuilder()
        sb.append("=== সাদি (Sadi) নামাজ ট্র্যাকার ডেটা এক্সপোর্ট ===\n\n")
        sb.append("--- দৈনিক নামাজের রেকর্ড ---\n")
        sb.append("তারিখ,নামাজ,স্ট্যাটাস,কাজা আদায়ের তারিখ,রেকর্ডকৃত সময়,মন্তব্য\n")
        for (p in prayers) {
            val statusBangla = PrayerStatus.fromName(p.status).banglaLabel
            val prayerBangla = PrayerType.fromName(p.prayerName).banglaName
            sb.append("\"${p.date}\",\"$prayerBangla\",\"$statusBangla\",\"${p.completionDate ?: ""}\",\"${p.recordedAt}\",\"${p.notes ?: ""}\"\n")
        }

        sb.append("\n--- কাজা খতিয়ান (Qada Ledger) ---\n")
        sb.append("আইডি,নামাজ,মূল ছুটে যাওয়া তারিখ,সম্পন্ন হয়েছে কিনা,আদায়ের তারিখ,মন্তব্য\n")
        for (q in qadas) {
            val prayerBangla = PrayerType.fromName(q.prayerName).banglaName
            val completedBangla = if (q.isCompleted) "সম্পন্ন" else "বাকি"
            sb.append("${q.id},\"$prayerBangla\",\"${q.originalMissedDate}\",\"$completedBangla\",\"${q.completionDate ?: ""}\",\"${q.notes ?: ""}\"\n")
        }

        sb.append("\n--- ব্যক্তিগত ডায়েরি ---\n")
        sb.append("তারিখ,শিরোনাম,রেটিং,বিষয়বস্তু,রুটিন চেকলিস্ট\n")
        for (d in diaries) {
            val safeContent = d.content.replace("\"", "\"\"").replace("\n", " ")
            sb.append("\"${d.date}\",\"${d.title}\",${d.moodRating},\"$safeContent\",\"${d.checklistJson}\"\n")
        }

        return sb.toString()
    }
}
