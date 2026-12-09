package com.example.ui.util

import android.content.Context
import android.content.Intent
import android.graphics.Color as AndroidColor
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import androidx.compose.runtime.Immutable
import androidx.core.content.FileProvider
import com.example.data.preferences.UserPreferences
import com.example.data.repository.TotalPrayerStatsDashboard
import com.example.ui.i18n.SadiStrings
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.time.LocalDate
import java.util.Locale
import kotlin.math.roundToInt

enum class WorshipTier {
    NEW_STARTER,
    GENTLE_ENCOURAGEMENT,
    RISING_DEVOTEE,
    GOLDEN_STEADFAST,
    APEX_GOLDEN
}

@Immutable
data class WorshipRatingSummary(
    val scorePercent: Int = 0,
    val starsOutOfFive: Float = 0f,
    val tier: WorshipTier = WorshipTier.NEW_STARTER,
    val hasGoldenMark: Boolean = false,
    val isTopGoldenCelebration: Boolean = false,
    val performedOnTime: Int = 0,
    val totalMissed: Int = 0,
    val completedQaza: Int = 0,
    val remainingQaza: Int = 0,
    val totalRecorded: Int = 0,
    val weeklyConsistencyPercent: Float = 0f,
    val dhikrSessionsCount: Int = 0,
    val todayPracticeCount: Int = 0,
    val diaryEntriesCount: Int = 0
)

object WorshipRatingCalculator {

    fun calculate(
        dashboard: TotalPrayerStatsDashboard,
        prefs: UserPreferences,
        dhikrSessionsCount: Int = 0,
        diaryEntriesCount: Int = 0
    ): WorshipRatingSummary {
        val allTime = dashboard.allTime
        val weekly = dashboard.weekly
        val todayPracticeCount = if (prefs.practiceTrackerDate == BanglaUtil.todayDateString()) {
            prefs.completedPracticeIds.size
        } else 0

        val totalRecorded = allTime.totalRecorded
        val performedOnTime = allTime.performedOnTime
        val totalMissed = allTime.totalMissed
        val completedQaza = allTime.completedQaza
        val remainingQaza = allTime.remainingQaza
        val weeklyPct = weekly.overallCompletionPercentage ?: 0f

        if (totalRecorded == 0 && dhikrSessionsCount == 0 && todayPracticeCount == 0) {
            return WorshipRatingSummary(
                scorePercent = 0,
                starsOutOfFive = 0f,
                tier = WorshipTier.NEW_STARTER,
                hasGoldenMark = false,
                isTopGoldenCelebration = false,
                performedOnTime = 0,
                totalMissed = 0,
                completedQaza = 0,
                remainingQaza = 0,
                totalRecorded = 0,
                weeklyConsistencyPercent = 0f,
                dhikrSessionsCount = 0,
                todayPracticeCount = 0,
                diaryEntriesCount = diaryEntriesCount
            )
        }

        // 1. On-time prayer performance (up to 55 pts)
        val onTimePts = if (totalRecorded > 0) {
            (performedOnTime.toFloat() / totalRecorded.toFloat()) * 55f
        } else 0f

        // 2. Qaza recovery / discipline (up to 15 pts; full 15 if zero missed/remaining)
        val qazaPts = when {
            totalRecorded == 0 -> 0f
            totalMissed == 0 -> 15f
            else -> (completedQaza.toFloat() / totalMissed.toFloat()).coerceIn(0f, 1f) * 15f
        }

        // 3. Weekly consistency (up to 20 pts)
        val consistencyPts = (weeklyPct / 100f).coerceIn(0f, 1f) * 20f

        // 4. Extra worship & devotion: Dhikr, daily Amal tracker, Islamic diary (up to 10 pts)
        val devotionPts = (todayPracticeCount * 1.5f + dhikrSessionsCount * 1.5f + diaryEntriesCount * 1f)
            .coerceIn(0f, 10f)

        val rawScore = (onTimePts + qazaPts + consistencyPts + devotionPts).roundToInt().coerceIn(0, 100)
        val stars = ((rawScore / 20f) * 10f).roundToInt() / 10f

        val hasGoldenMark = rawScore >= 75 && totalRecorded >= 5
        val isTopGoldenCelebration = rawScore >= 90 && totalRecorded >= 10

        val tier = when {
            isTopGoldenCelebration -> WorshipTier.APEX_GOLDEN
            hasGoldenMark -> WorshipTier.GOLDEN_STEADFAST
            rawScore >= 45 -> WorshipTier.RISING_DEVOTEE
            else -> WorshipTier.GENTLE_ENCOURAGEMENT
        }

        return WorshipRatingSummary(
            scorePercent = rawScore,
            starsOutOfFive = stars,
            tier = tier,
            hasGoldenMark = hasGoldenMark,
            isTopGoldenCelebration = isTopGoldenCelebration,
            performedOnTime = performedOnTime,
            totalMissed = totalMissed,
            completedQaza = completedQaza,
            remainingQaza = remainingQaza,
            totalRecorded = totalRecorded,
            weeklyConsistencyPercent = weeklyPct,
            dhikrSessionsCount = dhikrSessionsCount,
            todayPracticeCount = todayPracticeCount,
            diaryEntriesCount = diaryEntriesCount
        )
    }

    fun tierTitle(tier: WorshipTier, strings: SadiStrings): String = when (tier) {
        WorshipTier.APEX_GOLDEN -> strings.tierApexTitle
        WorshipTier.GOLDEN_STEADFAST -> strings.tierGoldenTitle
        WorshipTier.RISING_DEVOTEE -> strings.tierRisingTitle
        WorshipTier.GENTLE_ENCOURAGEMENT -> strings.tierEncouragingTitle
        WorshipTier.NEW_STARTER -> strings.tierStarterTitle
    }

    fun inspiringMessage(tier: WorshipTier, strings: SadiStrings): String = when (tier) {
        WorshipTier.APEX_GOLDEN -> strings.quoteApex
        WorshipTier.GOLDEN_STEADFAST -> strings.quoteGolden
        WorshipTier.RISING_DEVOTEE -> strings.quoteRising
        WorshipTier.GENTLE_ENCOURAGEMENT -> strings.quoteEncouraging
        WorshipTier.NEW_STARTER -> strings.quoteStarter
    }

    fun buildShareProfileText(
        userName: String,
        userBio: String,
        rating: WorshipRatingSummary,
        strings: SadiStrings,
        useBangla: Boolean
    ): String {
        val ratingStr = String.format(Locale.US, "%.1f", rating.starsOutOfFive)
        val goldenTag = if (rating.hasGoldenMark) " | ★ ${strings.goldenMarkBadge}" else ""
        return buildString {
            appendLine("🌙 ${strings.appInfoTitle}")
            appendLine("━━━━━━━━━━━━━━━━━━━━━━")
            appendLine("👤 $userName")
            if (userBio.isNotBlank()) appendLine("✨ $userBio")
            appendLine()
            appendLine("⭐ ${strings.worshipRatingTitle}: $ratingStr / 5.0 (${BanglaUtil.toBangla(rating.scorePercent, useBangla)}%)$goldenTag")
            appendLine("🏅 ${tierTitle(rating.tier, strings)}")
            appendLine()
            appendLine("📊 ${strings.totalStatsTitle}:")
            appendLine("• ${strings.statRecorded}: ${BanglaUtil.toBangla(rating.totalRecorded, useBangla)}")
            appendLine("• ${strings.ratingPerformedLabel}: ${BanglaUtil.toBangla(rating.performedOnTime, useBangla)}")
            appendLine("• ${strings.ratingQazaDoneLabel}: ${BanglaUtil.toBangla(rating.completedQaza, useBangla)}")
            appendLine("• ${strings.ratingMissedLabel}: ${BanglaUtil.toBangla(rating.remainingQaza, useBangla)}")
            appendLine("• ${strings.ratingDhikrAmalLabel}: ${BanglaUtil.toBangla(rating.dhikrSessionsCount + rating.todayPracticeCount, useBangla)}")
            appendLine()
            appendLine("💬 ${inspiringMessage(rating.tier, strings)}")
            appendLine()
            appendLine("📱 ${strings.appInfoTitle}")
            appendLine("${strings.appInfoSubtitle}")
            appendLine(strings.appInfoDesc)
            appendLine("Developer: Abu Said")
        }
    }

    suspend fun exportProfileToPdf(
        context: Context,
        userName: String,
        userBio: String,
        rating: WorshipRatingSummary,
        strings: SadiStrings,
        useBangla: Boolean
    ): Result<File> = withContext(Dispatchers.IO) {
        runCatching {
            val exportDir = File(context.cacheDir, "exports").apply { mkdirs() }
            val outFile = File(exportDir, "Sadi_Profile_${System.currentTimeMillis()}.pdf")

            val pageWidth = 595
            val pageHeight = 842
            val renderedWithNative = runCatching {
                val document = PdfDocument()
                try {
                    val pageInfo = PdfDocument.PageInfo.Builder(pageWidth, pageHeight, 1).create()
                    val page = document.startPage(pageInfo)
                    val canvas = page.canvas

                    // Background ivory tint
                    val bgPaint = Paint().apply { color = AndroidColor.parseColor("#FBF9F5") }
                    canvas.drawRect(0f, 0f, pageWidth.toFloat(), pageHeight.toFloat(), bgPaint)

                    // Emerald Header Banner
                    val headerPaint = Paint().apply { color = AndroidColor.parseColor("#064E3B") }
                    canvas.drawRect(0f, 0f, pageWidth.toFloat(), 132f, headerPaint)

                    // Gold accent stripe
                    val goldPaint = Paint().apply { color = AndroidColor.parseColor("#C59B27") }
                    canvas.drawRect(0f, 132f, pageWidth.toFloat(), 138f, goldPaint)

                    val titlePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                        color = AndroidColor.WHITE
                        textSize = 22f
                        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                    }
                    val subHeaderPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                        color = AndroidColor.parseColor("#A7F3D0")
                        textSize = 12f
                    }
                    canvas.drawText("Sadi (সাদি) — Islamic Daily Companion", 36f, 48f, titlePaint)
                    canvas.drawText(strings.appInfoSubtitle, 36f, 72f, subHeaderPaint)
                    canvas.drawText("Date: ${LocalDate.now()}  •  Developer: Abu Said", 36f, 96f, subHeaderPaint)

                    var y = 166f
                    val cardPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = AndroidColor.WHITE }
                    val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        color = AndroidColor.parseColor("#D6CEBF")
                        style = Paint.Style.STROKE
                        strokeWidth = 1.5f
                    }

                    // User Profile Box
                    val userRect = RectF(32f, y, pageWidth - 32f, y + 86f)
                    canvas.drawRoundRect(userRect, 14f, 14f, cardPaint)
                    canvas.drawRoundRect(userRect, 14f, 14f, borderPaint)

                    val darkTitlePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                        color = AndroidColor.parseColor("#042F24")
                        textSize = 18f
                        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                    }
                    val bodyPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                        color = AndroidColor.parseColor("#334155")
                        textSize = 12.5f
                    }
                    val emeraldBoldPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                        color = AndroidColor.parseColor("#0D5C3A")
                        textSize = 14f
                        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                    }

                    canvas.drawText(userName, 50f, y + 34f, darkTitlePaint)
                    drawWrappedText(canvas, userBio, bodyPaint, 50f, y + 46f, (pageWidth - 100))

                    if (rating.hasGoldenMark) {
                        val badgePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = AndroidColor.parseColor("#FEF3C7") }
                        val badgeRect = RectF(pageWidth - 190f, y + 18f, pageWidth - 46f, y + 46f)
                        canvas.drawRoundRect(badgeRect, 10f, 10f, badgePaint)
                        val badgeTextPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                            color = AndroidColor.parseColor("#946F12")
                            textSize = 11.5f
                            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                        }
                        canvas.drawText("★ ${strings.goldenMarkBadge}", badgeRect.left + 12f, badgeRect.top + 18f, badgeTextPaint)
                    }

                    y += 108f

                    // Worship Rating Card
                    val ratingRect = RectF(32f, y, pageWidth - 32f, y + 215f)
                    canvas.drawRoundRect(ratingRect, 14f, 14f, cardPaint)
                    canvas.drawRoundRect(ratingRect, 14f, 14f, borderPaint)

                    val ratingStr = String.format(Locale.US, "%.1f", rating.starsOutOfFive)
                    canvas.drawText(strings.worshipRatingTitle, 50f, y + 30f, emeraldBoldPaint)
                    canvas.drawText(
                        "$ratingStr / 5.0 ★  (${BanglaUtil.toBangla(rating.scorePercent, useBangla)}%) — ${tierTitle(rating.tier, strings)}",
                        50f,
                        y + 56f,
                        darkTitlePaint
                    )

                    val statRows = listOf(
                        "${strings.statRecorded}: ${BanglaUtil.toBangla(rating.totalRecorded, useBangla)}",
                        "${strings.ratingPerformedLabel}: ${BanglaUtil.toBangla(rating.performedOnTime, useBangla)}",
                        "${strings.ratingQazaDoneLabel}: ${BanglaUtil.toBangla(rating.completedQaza, useBangla)}",
                        "${strings.ratingMissedLabel}: ${BanglaUtil.toBangla(rating.remainingQaza, useBangla)}",
                        "${strings.ratingConsistencyLabel}: ${BanglaUtil.toBangla(rating.weeklyConsistencyPercent.roundToInt(), useBangla)}%",
                        "${strings.ratingDhikrAmalLabel}: ${BanglaUtil.toBangla(rating.dhikrSessionsCount + rating.todayPracticeCount, useBangla)}"
                    )
                    var statY = y + 88f
                    statRows.chunked(2).forEach { pair ->
                        canvas.drawText("• ${pair[0]}", 52f, statY, bodyPaint)
                        if (pair.size > 1) {
                            canvas.drawText("• ${pair[1]}", 305f, statY, bodyPaint)
                        }
                        statY += 24f
                    }

                    y += 235f

                    // Inspiring Islamic Message Box
                    val quoteRect = RectF(32f, y, pageWidth - 32f, y + 115f)
                    val quoteBg = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = AndroidColor.parseColor("#ECFDF5") }
                    canvas.drawRoundRect(quoteRect, 14f, 14f, quoteBg)
                    canvas.drawRoundRect(quoteRect, 14f, 14f, borderPaint)
                    drawWrappedText(
                        canvas,
                        inspiringMessage(rating.tier, strings),
                        bodyPaint,
                        50f,
                        y + 20f,
                        pageWidth - 100
                    )

                    y += 136f

                    // About Sadi App Box
                    val aboutRect = RectF(32f, y, pageWidth - 32f, y + 120f)
                    canvas.drawRoundRect(aboutRect, 14f, 14f, cardPaint)
                    canvas.drawRoundRect(aboutRect, 14f, 14f, borderPaint)
                    canvas.drawText(strings.appInfoTitle, 50f, y + 28f, emeraldBoldPaint)
                    drawWrappedText(
                        canvas,
                        "${strings.appInfoSubtitle}\n${strings.appInfoDesc}\nDeveloper: Abu Said | GitHub: github.com/saiddeveloper660",
                        bodyPaint,
                        50f,
                        y + 40f,
                        pageWidth - 100
                    )

                    document.finishPage(page)
                    FileOutputStream(outFile).use { fos ->
                        document.writeTo(fos)
                    }
                } finally {
                    runCatching { document.close() }
                }
            }

            if (renderedWithNative.isFailure) {
                writeMinimalFallbackPdf(
                    outFile = outFile,
                    lines = listOf(
                        "Sadi - Islamic Daily Companion",
                        "Profile: $userName",
                        "Rating: ${String.format(Locale.US, "%.1f", rating.starsOutOfFive)} / 5.0 (${rating.scorePercent}%)",
                        "Performed On Time: ${rating.performedOnTime}, Missed: ${rating.remainingQaza}, Qaza Done: ${rating.completedQaza}",
                        "Developer: Abu Said | GitHub: github.com/saiddeveloper660"
                    )
                )
            }
            outFile
        }
    }

    private fun writeMinimalFallbackPdf(outFile: File, lines: List<String>) {
        val streamContent = buildString {
            appendLine("BT")
            appendLine("/F1 12 Tf")
            var y = 760
            for (line in lines) {
                val escaped = line.replace("\\", "\\\\").replace("(", "\\(").replace(")", "\\)")
                appendLine("1 0 0 1 50 $y Tm ($escaped) Tj")
                y -= 20
            }
            append("ET")
        }
        val objs = listOf(
            "1 0 obj\n<< /Type /Catalog /Pages 2 0 R >>\nendobj\n",
            "2 0 obj\n<< /Type /Pages /Kids [3 0 R] /Count 1 >>\nendobj\n",
            "3 0 obj\n<< /Type /Page /Parent 2 0 R /MediaBox [0 0 595 842] /Contents 4 0 R /Resources << /Font << /F1 5 0 R >> >> >>\nendobj\n",
            "4 0 obj\n<< /Length ${streamContent.length} >>\nstream\n$streamContent\nendstream\nendobj\n",
            "5 0 obj\n<< /Type /Font /Subtype /Type1 /BaseFont /Helvetica >>\nendobj\n"
        )
        val header = "%PDF-1.4\n"
        val sb = StringBuilder(header)
        val offsets = mutableListOf<Int>()
        for (obj in objs) {
            offsets.add(sb.length)
            sb.append(obj)
        }
        val xrefPos = sb.length
        sb.append("xref\n0 ${objs.size + 1}\n0000000000 65535 f \n")
        for (offset in offsets) {
            sb.append(String.format(Locale.US, "%010d 00000 n \n", offset))
        }
        sb.append("trailer\n<< /Size ${objs.size + 1} /Root 1 0 R >>\nstartxref\n$xrefPos\n%%EOF\n")
        outFile.writeText(sb.toString(), Charsets.ISO_8859_1)
    }

    fun createPdfShareIntent(context: Context, pdfFile: File): Intent {
        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            pdfFile
        )
        return Intent(Intent.ACTION_SEND).apply {
            type = "application/pdf"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, "Sadi Profile & Worship Report")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
    }

    private fun drawWrappedText(
        canvas: android.graphics.Canvas,
        text: String,
        paint: TextPaint,
        x: Float,
        y: Float,
        width: Int
    ) {
        val layout = StaticLayout.Builder.obtain(text, 0, text.length, paint, width.coerceAtLeast(100))
            .setAlignment(Layout.Alignment.ALIGN_NORMAL)
            .setLineSpacing(2f, 1.15f)
            .build()
        canvas.save()
        canvas.translate(x, y)
        layout.draw(canvas)
        canvas.restore()
    }
}
