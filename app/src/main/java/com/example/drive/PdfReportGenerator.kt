package com.example.drive

import android.content.Context
import android.content.Intent
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import androidx.core.content.FileProvider
import com.example.data.ActivityDirection
import com.example.data.ActivityRecord
import com.example.data.DueAccountSummary
import com.example.data.DueTransactionType
import com.example.data.FamilyProfile
import com.example.data.NoteItem
import com.example.ui.components.formatDisplayDate
import com.example.ui.components.formatDisplayDateTime
import com.example.ui.components.formatDisplayDateTimeShort
import com.example.ui.components.formatDisplayTime
import com.example.ui.components.formatDisplayTimeWithSeconds
import com.example.ui.components.formatNeondraAmount
import com.example.ui.theme.AppLanguage
import java.io.File
import java.io.FileOutputStream

object PdfReportGenerator {
    private const val PAGE_WIDTH = 595
    private const val PAGE_HEIGHT = 842
    private const val MARGIN = 36f

    fun shareFamilyTextSummary(
        context: Context,
        family: FamilyProfile,
        entries: List<ActivityRecord>
    ) {
        val totalIn = entries.filter { it.parsedDirection == ActivityDirection.IN }.sumOf { it.totalAmount }
        val totalOut = entries.filter { it.parsedDirection == ActivityDirection.OUT }.sumOf { it.totalAmount }
        val net = totalIn - totalOut

        val body = buildString {
            appendLine("*Family Events Statement*")
            appendLine("FN: ${family.familyId} • ${family.name}")
            if (family.fatherName.isNotBlank()) appendLine("Father: ${family.fatherName}")
            if (family.address.isNotBlank()) appendLine("Address: ${family.address}")
            appendLine("------------------------------")
            appendLine("Total In: ${formatNeondraAmount(totalIn)}")
            appendLine("Total Out: ${formatNeondraAmount(totalOut)}")
            appendLine("Net Balance: ${if (net >= 0) "+" else ""}${formatNeondraAmount(net)}")
            appendLine("Total Entries: ${entries.size}")
            if (entries.isNotEmpty()) {
                appendLine()
                appendLine("*Entries:*")
                entries.take(15).forEachIndexed { idx, act ->
                    val dir = if (act.parsedDirection == ActivityDirection.IN) "IN" else "OUT"
                    val title = act.eventDetail.ifBlank { act.eventType }
                    appendLine("${idx + 1}. [${formatDisplayDate(act.eventDateMillis)}] $dir • $title: ${formatNeondraAmount(act.totalAmount)}")
                    if (act.homeItems.isNotBlank()) {
                        appendLine("   Items: ${act.homeItems}")
                    }
                }
                if (entries.size > 15) {
                    appendLine("... +${entries.size - 15} more entries")
                }
            }
        }
        launchTextShare(context, subject = "Family FN ${family.familyId} - ${family.name}", body = body)
    }

    fun shareActivityTextSummary(
        context: Context,
        record: ActivityRecord
    ) {
        val body = buildString {
            appendLine("*Family Events Entry Receipt*")
            appendLine("Name: ${record.name} (FN ${record.familyId})")
            if (record.fatherName.isNotBlank()) appendLine("Father: ${record.fatherName}")
            if (record.address.isNotBlank()) appendLine("Address: ${record.address}")
            appendLine("Event: ${record.eventType}${if (record.eventDetail.isNotBlank()) " - ${record.eventDetail}" else ""}")
            appendLine("Event Date: ${formatDisplayDate(record.eventDateMillis)}")
            if (record.createdAtMillis > 0L) appendLine("Entry Time: ${formatDisplayDateTime(record.createdAtMillis)}")
            appendLine("Type: ${record.parsedDirection.displayLabel}")
            if (record.cashAmount > 0L) appendLine("Cash: ${formatNeondraAmount(record.cashAmount)}")
            if (record.haarAmount > 0L) appendLine("Haar: ${formatNeondraAmount(record.haarAmount)}")
            if (record.salamiAmount > 0L) appendLine("Salami: ${formatNeondraAmount(record.salamiAmount)}")
            if (record.neondraAmount > 0L) appendLine("Neondra: ${formatNeondraAmount(record.neondraAmount)}")
            if (record.homeItems.isNotBlank()) appendLine("Gifts/Items: ${record.homeItems}")
            appendLine("*Total Amount: ${formatNeondraAmount(record.totalAmount)}*")
        }
        launchTextShare(context, subject = "${record.name} - ${record.eventType}", body = body)
    }

    fun shareFamilyPdf(
        context: Context,
        family: FamilyProfile,
        entries: List<ActivityRecord>
    ): Result<Unit> = runCatching {
        val safeName = "Family_FN${family.familyId}_${family.name}"
            .replace(Regex("[^a-zA-Z0-9_-]"), "_")
            .take(40)
        val file = createPdfFile(context, "${safeName}.pdf")
        val totalIn = entries.filter { it.parsedDirection == ActivityDirection.IN }.sumOf { it.totalAmount }
        val totalOut = entries.filter { it.parsedDirection == ActivityDirection.OUT }.sumOf { it.totalAmount }
        val subtitle = buildList {
            if (family.familyId.isNotBlank()) add("FN ${family.familyId}")
            if (family.fatherName.isNotBlank()) add("S/O ${family.fatherName}")
            if (family.address.isNotBlank()) add(family.address)
        }.joinToString("  •  ")

        writeEntriesPdf(
            file = file,
            reportTitle = family.name,
            reportSubtitle = subtitle,
            totalIn = totalIn,
            totalOut = totalOut,
            entries = entries
        )
        launchPdfShare(context, file, "Family FN ${family.familyId} Statement")
    }

    fun shareActivityPdf(
        context: Context,
        record: ActivityRecord
    ): Result<Unit> = runCatching {
        val safeName = "Entry_FN${record.familyId}_${record.name}"
            .replace(Regex("[^a-zA-Z0-9_-]"), "_")
            .take(40)
        val file = createPdfFile(context, "${safeName}.pdf")
        val totalIn = if (record.parsedDirection == ActivityDirection.IN) record.totalAmount else 0L
        val totalOut = if (record.parsedDirection == ActivityDirection.OUT) record.totalAmount else 0L
        val subtitle = buildList {
            if (record.familyId.isNotBlank()) add("FN ${record.familyId}")
            if (record.fatherName.isNotBlank()) add("S/O ${record.fatherName}")
            if (record.address.isNotBlank()) add(record.address)
        }.joinToString("  •  ")

        writeEntriesPdf(
            file = file,
            reportTitle = "${record.name} — ${record.eventType}",
            reportSubtitle = subtitle,
            totalIn = totalIn,
            totalOut = totalOut,
            entries = listOf(record)
        )
        launchPdfShare(context, file, "${record.name} Entry Receipt")
    }

    fun shareLedgerReportPdf(
        context: Context,
        title: String,
        entries: List<ActivityRecord>,
        familiesCount: Int
    ): Result<Unit> = runCatching {
        val file = createPdfFile(context, "Family_Events_Report.pdf")
        val totalIn = entries.filter { it.parsedDirection == ActivityDirection.IN }.sumOf { it.totalAmount }
        val totalOut = entries.filter { it.parsedDirection == ActivityDirection.OUT }.sumOf { it.totalAmount }
        writeEntriesPdf(
            file = file,
            reportTitle = title,
            reportSubtitle = "${entries.size} entries  •  $familiesCount families  •  Generated ${formatDisplayDate(System.currentTimeMillis())}",
            totalIn = totalIn,
            totalOut = totalOut,
            entries = entries
        )
        launchPdfShare(context, file, title)
    }

    fun shareDuesAccountTextSummary(
        context: Context,
        summary: DueAccountSummary
    ) {
        val account = summary.account
        val statusText = when {
            summary.netBalance > 0L -> "You'll Get: ${formatNeondraAmount(summary.netBalance)}"
            summary.netBalance < 0L -> "You'll Give: ${formatNeondraAmount(-summary.netBalance)}"
            else -> "Settled (0)"
        }
        val body = buildString {
            appendLine("*Dues Khata Statement*")
            appendLine("Name: ${account.name}")
            if (account.phone.isNotBlank()) appendLine("Phone: ${account.phone}")
            if (account.note.isNotBlank()) appendLine("Address: ${account.note}")
            appendLine("------------------------------")
            appendLine("Total Gave: ${formatNeondraAmount(summary.totalGave)}")
            appendLine("Total Got: ${formatNeondraAmount(summary.totalGot)}")
            appendLine("*$statusText*")
            if (summary.transactions.isNotEmpty()) {
                appendLine()
                appendLine("*Transactions:*")
                summary.transactions.take(20).forEachIndexed { idx, tx ->
                    val typeLabel = if (tx.type == DueTransactionType.YOU_GAVE) "GAVE (+)" else "GOT (-)"
                    val noteSuffix = if (tx.note.isNotBlank()) " • ${tx.note}" else ""
                    val txTimeMillis = tx.createdAtMillis.takeIf { it > 0L } ?: tx.dateMillis
                    appendLine("${idx + 1}. [${formatDisplayDate(tx.dateMillis)} • ${formatDisplayTimeWithSeconds(txTimeMillis)}] $typeLabel: ${formatNeondraAmount(tx.amount)}$noteSuffix")
                }
                if (summary.transactions.size > 20) {
                    appendLine("... +${summary.transactions.size - 20} more entries")
                }
            }
        }
        launchTextShare(context, subject = "Dues Khata - ${account.name}", body = body)
    }

    fun shareDuesAccountPdf(
        context: Context,
        summary: DueAccountSummary
    ): Result<Unit> = runCatching {
        val safeName = "Dues_${summary.account.name}"
            .replace(Regex("[^a-zA-Z0-9_-]"), "_")
            .take(40)
        val file = createPdfFile(context, "${safeName}.pdf")
        writeDuesAccountPdf(file = file, summary = summary)
        launchPdfShare(context, file, "Dues Statement - ${summary.account.name}")
    }

    fun shareNoteText(
        context: Context,
        note: NoteItem,
        language: AppLanguage
    ) {
        val title = note.title.ifBlank { language.pick("Note", "نوٹ", "नोट") }
        launchTextShare(context, subject = title, body = note.toShareText(language))
    }

    fun shareNotePdf(
        context: Context,
        note: NoteItem,
        language: AppLanguage
    ): Result<Unit> = runCatching {
        val rawTitle = note.title.ifBlank { "Note" }
        val safeName = "Note_$rawTitle"
            .replace(Regex("[^a-zA-Z0-9_-]"), "_")
            .take(40)
        val file = createPdfFile(context, "${safeName}.pdf")
        writeNotesPdf(
            file = file,
            reportTitle = rawTitle.take(46),
            reportSubtitle = "${note.category.localizedLabel(language)}  •  Edited ${formatDisplayDateTimeShortSafe(note.updatedAtMillis)}",
            notes = listOf(note),
            language = language
        )
        launchPdfShare(context, file, rawTitle)
    }

    fun shareAllNotesPdf(
        context: Context,
        notes: List<NoteItem>,
        title: String,
        language: AppLanguage
    ): Result<Unit> = runCatching {
        val file = createPdfFile(context, "Family_Notes_Collection.pdf")
        writeNotesPdf(
            file = file,
            reportTitle = title,
            reportSubtitle = "${notes.size} notes  •  Generated ${formatDisplayDate(System.currentTimeMillis())}",
            notes = notes,
            language = language
        )
        launchPdfShare(context, file, title)
    }

    private fun createPdfFile(context: Context, fileName: String): File {
        val dir = File(context.cacheDir, "pdfs").apply { mkdirs() }
        return File(dir, fileName)
    }

    private fun launchTextShare(context: Context, subject: String, body: String) {
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, subject)
            putExtra(Intent.EXTRA_TEXT, body)
        }
        context.startActivity(Intent.createChooser(intent, "Share Summary"))
    }

    private fun launchPdfShare(context: Context, file: File, title: String) {
        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file
        )
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "application/pdf"
            putExtra(Intent.EXTRA_SUBJECT, title)
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(intent, "Share PDF"))
    }

    private fun writeEntriesPdf(
        file: File,
        reportTitle: String,
        reportSubtitle: String,
        totalIn: Long,
        totalOut: Long,
        entries: List<ActivityRecord>
    ) {
        val doc = PdfDocument()
        val headerBgPaint = Paint().apply { color = Color.rgb(15, 92, 77) }
        val headerTitlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 18f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val headerSubPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(230, 255, 255, 255)
            textSize = 10.5f
        }
        val kpiCardPaint = Paint().apply { color = Color.rgb(242, 246, 245) }
        val kpiLabelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(90, 102, 100)
            textSize = 9.5f
        }
        val kpiValuePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(20, 35, 32)
            textSize = 13f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val rowHeaderPaint = Paint().apply { color = Color.rgb(225, 236, 233) }
        val rowBorderPaint = Paint().apply {
            color = Color.rgb(218, 224, 222)
            strokeWidth = 0.8f
        }
        val cellBoldPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(25, 32, 30)
            textSize = 9.5f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val cellTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(55, 65, 62)
            textSize = 9f
        }
        val inPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(16, 128, 72)
            textSize = 9.5f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val outPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(190, 42, 65)
            textSize = 9.5f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }

        var pageNumber = 1
        var page = doc.startPage(PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNumber).create())
        var canvas = page.canvas

        fun drawHeader(c: Canvas, isFirstPage: Boolean): Float {
            if (isFirstPage) {
                c.drawRoundRect(
                    RectF(MARGIN, MARGIN, PAGE_WIDTH - MARGIN, MARGIN + 68f),
                    12f,
                    12f,
                    headerBgPaint
                )
                c.drawText(reportTitle.take(46), MARGIN + 16f, MARGIN + 29f, headerTitlePaint)
                c.drawText(reportSubtitle.take(80), MARGIN + 16f, MARGIN + 49f, headerSubPaint)

                val kpiTop = MARGIN + 80f
                val cardWidth = (PAGE_WIDTH - 2 * MARGIN - 16f) / 3f
                val net = totalIn - totalOut
                val kpis = listOf(
                    "Total In" to formatNeondraAmount(totalIn),
                    "Total Out" to formatNeondraAmount(totalOut),
                    "Net Balance" to "${if (net >= 0) "+" else ""}${formatNeondraAmount(net)}"
                )
                kpis.forEachIndexed { idx, (lbl, valText) ->
                    val left = MARGIN + idx * (cardWidth + 8f)
                    c.drawRoundRect(RectF(left, kpiTop, left + cardWidth, kpiTop + 44f), 8f, 8f, kpiCardPaint)
                    c.drawText(lbl, left + 10f, kpiTop + 16f, kpiLabelPaint)
                    c.drawText(valText, left + 10f, kpiTop + 34f, kpiValuePaint)
                }
                return kpiTop + 58f
            } else {
                c.drawText("$reportTitle (Page $pageNumber)", MARGIN, MARGIN + 16f, cellBoldPaint)
                return MARGIN + 28f
            }
        }

        fun drawTableHeader(c: Canvas, topY: Float): Float {
            c.drawRect(MARGIN, topY, PAGE_WIDTH - MARGIN, topY + 22f, rowHeaderPaint)
            c.drawText("Date", MARGIN + 6f, topY + 14.5f, cellBoldPaint)
            c.drawText("Name / FN", MARGIN + 78f, topY + 14.5f, cellBoldPaint)
            c.drawText("Event / Items", MARGIN + 222f, topY + 14.5f, cellBoldPaint)
            c.drawText("Type", MARGIN + 422f, topY + 14.5f, cellBoldPaint)
            c.drawText("Amount", PAGE_WIDTH - MARGIN - 64f, topY + 14.5f, cellBoldPaint)
            return topY + 26f
        }

        var y = drawHeader(canvas, isFirstPage = true)
        y = drawTableHeader(canvas, y)

        entries.forEach { act ->
            val hasBreakdown = act.homeItems.isNotBlank() ||
                act.cashAmount > 0L || act.haarAmount > 0L || act.salamiAmount > 0L || act.neondraAmount > 0L
            val rowHeight = if (hasBreakdown) 38f else 24f

            if (y + rowHeight > PAGE_HEIGHT - MARGIN - 24f) {
                doc.finishPage(page)
                pageNumber++
                page = doc.startPage(PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNumber).create())
                canvas = page.canvas
                y = drawHeader(canvas, isFirstPage = false)
                y = drawTableHeader(canvas, y)
            }

            canvas.drawText(formatDisplayDate(act.eventDateMillis), MARGIN + 6f, y + 13f, cellTextPaint)
            val nameText = if (act.familyId.isNotBlank()) "FN${act.familyId} ${act.name}" else act.name
            canvas.drawText(nameText.take(24), MARGIN + 78f, y + 13f, cellBoldPaint)

            val eventSummary = buildString {
                append(act.eventType)
                if (act.eventDetail.isNotBlank()) append(" • ${act.eventDetail}")
            }
            canvas.drawText(eventSummary.take(34), MARGIN + 222f, y + 13f, cellTextPaint)

            val isIn = act.parsedDirection == ActivityDirection.IN
            canvas.drawText(if (isIn) "IN" else "OUT", MARGIN + 422f, y + 13f, if (isIn) inPaint else outPaint)
            canvas.drawText(
                formatNeondraAmount(act.totalAmount),
                PAGE_WIDTH - MARGIN - 64f,
                y + 13f,
                if (isIn) inPaint else outPaint
            )

            if (hasBreakdown) {
                val subLine = buildList {
                    if (act.cashAmount > 0L) add("Cash: ${formatNeondraAmount(act.cashAmount)}")
                    if (act.haarAmount > 0L) add("Haar: ${formatNeondraAmount(act.haarAmount)}")
                    if (act.salamiAmount > 0L) add("Salami: ${formatNeondraAmount(act.salamiAmount)}")
                    if (act.neondraAmount > 0L) add("Neondra: ${formatNeondraAmount(act.neondraAmount)}")
                    if (act.homeItems.isNotBlank()) add("Items: ${act.homeItems}")
                }.joinToString(" | ")
                canvas.drawText(subLine.take(78), MARGIN + 78f, y + 28f, kpiLabelPaint)
            }

            canvas.drawLine(MARGIN, y + rowHeight - 2f, PAGE_WIDTH - MARGIN, y + rowHeight - 2f, rowBorderPaint)
            y += rowHeight
        }

        doc.finishPage(page)
        FileOutputStream(file).use { out ->
            doc.writeTo(out)
        }
        doc.close()
    }

    private fun writeDuesAccountPdf(
        file: File,
        summary: DueAccountSummary
    ) {
        val doc = PdfDocument()
        val headerBgPaint = Paint().apply { color = Color.rgb(18, 78, 102) }
        val headerTitlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 18f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val headerSubPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(230, 255, 255, 255)
            textSize = 10.5f
        }
        val kpiCardPaint = Paint().apply { color = Color.rgb(241, 245, 249) }
        val kpiLabelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(90, 102, 115)
            textSize = 9.5f
        }
        val kpiValuePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(20, 32, 42)
            textSize = 13f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val rowHeaderPaint = Paint().apply { color = Color.rgb(224, 234, 242) }
        val rowBorderPaint = Paint().apply {
            color = Color.rgb(218, 224, 230)
            strokeWidth = 0.8f
        }
        val cellBoldPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(25, 32, 38)
            textSize = 9.5f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val cellTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(55, 65, 74)
            textSize = 9f
        }
        val gavePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(16, 128, 72)
            textSize = 9.5f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val gotPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(190, 42, 65)
            textSize = 9.5f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }

        var pageNumber = 1
        var page = doc.startPage(PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNumber).create())
        var canvas = page.canvas

        val subtitle = buildList {
            if (summary.account.phone.isNotBlank()) add(summary.account.phone)
            if (summary.account.note.isNotBlank()) add(summary.account.note)
            add("${summary.transactions.size} entries • Generated ${formatDisplayDate(System.currentTimeMillis())}")
        }.joinToString("  •  ")

        fun drawHeader(c: Canvas, isFirstPage: Boolean): Float {
            if (isFirstPage) {
                c.drawRoundRect(
                    RectF(MARGIN, MARGIN, PAGE_WIDTH - MARGIN, MARGIN + 68f),
                    12f,
                    12f,
                    headerBgPaint
                )
                c.drawText("Dues Khata — ${summary.account.name}".take(46), MARGIN + 16f, MARGIN + 29f, headerTitlePaint)
                c.drawText(subtitle.take(80), MARGIN + 16f, MARGIN + 49f, headerSubPaint)

                val kpiTop = MARGIN + 80f
                val cardWidth = (PAGE_WIDTH - 2 * MARGIN - 16f) / 3f
                val netLabel = when {
                    summary.netBalance > 0L -> "You'll Get"
                    summary.netBalance < 0L -> "You'll Give"
                    else -> "Settled"
                }
                val netVal = formatNeondraAmount(kotlin.math.abs(summary.netBalance))
                val kpis = listOf(
                    "Total Gave" to formatNeondraAmount(summary.totalGave),
                    "Total Got" to formatNeondraAmount(summary.totalGot),
                    netLabel to netVal
                )
                kpis.forEachIndexed { idx, (lbl, valText) ->
                    val left = MARGIN + idx * (cardWidth + 8f)
                    c.drawRoundRect(RectF(left, kpiTop, left + cardWidth, kpiTop + 44f), 8f, 8f, kpiCardPaint)
                    c.drawText(lbl, left + 10f, kpiTop + 16f, kpiLabelPaint)
                    c.drawText(valText, left + 10f, kpiTop + 34f, kpiValuePaint)
                }
                return kpiTop + 58f
            } else {
                c.drawText("${summary.account.name} Dues (Page $pageNumber)", MARGIN, MARGIN + 16f, cellBoldPaint)
                return MARGIN + 28f
            }
        }

        fun drawTableHeader(c: Canvas, topY: Float): Float {
            c.drawRect(MARGIN, topY, PAGE_WIDTH - MARGIN, topY + 22f, rowHeaderPaint)
            c.drawText("Date & Time", MARGIN + 6f, topY + 14.5f, cellBoldPaint)
            c.drawText("Details / Note", MARGIN + 132f, topY + 14.5f, cellBoldPaint)
            c.drawText("Type", MARGIN + 390f, topY + 14.5f, cellBoldPaint)
            c.drawText("Amount", PAGE_WIDTH - MARGIN - 68f, topY + 14.5f, cellBoldPaint)
            return topY + 26f
        }

        var y = drawHeader(canvas, isFirstPage = true)
        y = drawTableHeader(canvas, y)

        summary.transactions.forEach { tx ->
            val rowHeight = 26f
            if (y + rowHeight > PAGE_HEIGHT - MARGIN - 24f) {
                doc.finishPage(page)
                pageNumber++
                page = doc.startPage(PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNumber).create())
                canvas = page.canvas
                y = drawHeader(canvas, isFirstPage = false)
                y = drawTableHeader(canvas, y)
            }

            val txTimeMillis = tx.createdAtMillis.takeIf { it > 0L } ?: tx.dateMillis
            canvas.drawText(
                "${formatDisplayDate(tx.dateMillis)} ${formatDisplayTime(txTimeMillis)}",
                MARGIN + 6f,
                y + 14f,
                cellTextPaint
            )
            canvas.drawText(tx.note.ifBlank { "—" }.take(38), MARGIN + 132f, y + 14f, cellTextPaint)
            val isGave = tx.type == DueTransactionType.YOU_GAVE
            canvas.drawText(if (isGave) "GAVE" else "GOT", MARGIN + 390f, y + 14f, if (isGave) gavePaint else gotPaint)
            canvas.drawText(
                formatNeondraAmount(tx.amount),
                PAGE_WIDTH - MARGIN - 68f,
                y + 14f,
                if (isGave) gavePaint else gotPaint
            )
            canvas.drawLine(MARGIN, y + rowHeight - 2f, PAGE_WIDTH - MARGIN, y + rowHeight - 2f, rowBorderPaint)
            y += rowHeight
        }

        doc.finishPage(page)
        FileOutputStream(file).use { out ->
            doc.writeTo(out)
        }
        doc.close()
    }

    private fun formatDisplayDateTimeShortSafe(millis: Long): String =
        formatDisplayDateTimeShort(millis)

    private fun writeNotesPdf(
        file: File,
        reportTitle: String,
        reportSubtitle: String,
        notes: List<NoteItem>,
        language: AppLanguage
    ) {
        val doc = PdfDocument()
        val headerBgPaint = Paint().apply { color = Color.rgb(79, 55, 139) }
        val headerTitlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 18f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val headerSubPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(230, 255, 255, 255)
            textSize = 10.5f
        }
        val noteTitlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(22, 28, 38)
            textSize = 12f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val metaPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(98, 108, 124)
            textSize = 9f
        }
        val bodyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(42, 50, 62)
            textSize = 10f
        }
        val borderPaint = Paint().apply {
            color = Color.rgb(218, 224, 234)
            strokeWidth = 0.9f
        }

        var pageNumber = 1
        var page = doc.startPage(PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNumber).create())
        var canvas = page.canvas

        fun drawTopHeader(c: Canvas, firstPage: Boolean): Float {
            return if (firstPage) {
                c.drawRoundRect(
                    RectF(MARGIN, MARGIN, PAGE_WIDTH - MARGIN, MARGIN + 66f),
                    12f,
                    12f,
                    headerBgPaint
                )
                c.drawText(reportTitle.take(46), MARGIN + 16f, MARGIN + 28f, headerTitlePaint)
                c.drawText(reportSubtitle.take(78), MARGIN + 16f, MARGIN + 48f, headerSubPaint)
                MARGIN + 82f
            } else {
                c.drawText("$reportTitle (Page $pageNumber)", MARGIN, MARGIN + 16f, noteTitlePaint)
                MARGIN + 32f
            }
        }

        fun ensureSpace(neededHeight: Float, curY: Float): Float {
            if (curY + neededHeight <= PAGE_HEIGHT - MARGIN) return curY
            doc.finishPage(page)
            pageNumber++
            page = doc.startPage(PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNumber).create())
            canvas = page.canvas
            return drawTopHeader(canvas, false)
        }

        fun wrapLine(text: String, maxChars: Int = 82): List<String> {
            val out = mutableListOf<String>()
            text.split('\n').forEach { para ->
                if (para.length <= maxChars) {
                    out.add(para)
                } else {
                    var start = 0
                    while (start < para.length) {
                        val end = (start + maxChars).coerceAtMost(para.length)
                        out.add(para.substring(start, end))
                        start = end
                    }
                }
            }
            return out
        }

        var y = drawTopHeader(canvas, true)
        notes.forEachIndexed { idx, note ->
            y = ensureSpace(46f, y)
            val titleText = note.title.ifBlank { language.pick("Untitled Note", "بغیر عنوان نوٹ", "बिना शीर्षक नोट") }
            val pinMark = if (note.isPinned) "[Pinned] " else ""
            canvas.drawText("$pinMark$titleText".take(70), MARGIN, y + 12f, noteTitlePaint)
            y += 16f

            val meta = "${note.category.localizedLabel(language)}  •  Updated ${formatDisplayDateTimeShort(note.updatedAtMillis)}"
            canvas.drawText(meta, MARGIN, y + 10f, metaPaint)
            y += 16f

            if (note.content.isNotBlank()) {
                wrapLine(note.content).forEach { line ->
                    y = ensureSpace(16f, y)
                    canvas.drawText(line, MARGIN, y + 11f, bodyPaint)
                    y += 14f
                }
            }
            if (note.checklist.isNotEmpty()) {
                note.checklist.forEach { item ->
                    val prefix = if (item.isChecked) "[x] " else "[ ] "
                    wrapLine("$prefix${item.text}", maxChars = 78).forEach { line ->
                        y = ensureSpace(16f, y)
                        canvas.drawText(line, MARGIN + 8f, y + 11f, bodyPaint)
                        y += 14f
                    }
                }
            }
            if (note.attachments.isNotEmpty()) {
                val names = note.attachments.joinToString(", ") { it.name.ifBlank { it.type.wireValue } }
                val attLabel = language.pick("Attachments", "منسلک فائلیں", "अटैचमेंट")
                wrapLine("$attLabel (${note.attachments.size}): $names", maxChars = 78).forEach { line ->
                    y = ensureSpace(16f, y)
                    canvas.drawText(line, MARGIN, y + 11f, metaPaint)
                    y += 14f
                }
            }

            if (idx < notes.lastIndex) {
                y = ensureSpace(14f, y)
                canvas.drawLine(MARGIN, y + 4f, PAGE_WIDTH - MARGIN, y + 4f, borderPaint)
                y += 14f
            }
        }

        doc.finishPage(page)
        FileOutputStream(file).use { out ->
            doc.writeTo(out)
        }
        doc.close()
    }
}
