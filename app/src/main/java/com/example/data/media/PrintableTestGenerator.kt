package com.example.data.media

import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.DashPathEffect
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import androidx.core.content.FileProvider
import com.example.data.model.ExerciseItem
import com.example.data.model.ExerciseType
import com.example.data.model.StudyWorld
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream

/**
 * Generates a beautifully designed, child-friendly A4 Italian elementary-school worksheet PDF:
 * - Colorful rounded banner header + Student Info Box (Nome, Data, Voto)
 * - Numbered colored circular badges & neat rounded question cards
 * - Wide 26pt ruled writing lines calibrated for elementary-school handwriting
 * - Large clear checkboxes for Vero/Falso & Scelta Multipla
 * - Balanced across ALL pages + friendly self-evaluation box at the end!
 */
object PrintableTestGenerator {
    private const val PAGE_WIDTH = 595  // A4 at 72 dpi
    private const val PAGE_HEIGHT = 842
    private const val MARGIN_X = 38f
    private const val CONTENT_WIDTH = (PAGE_WIDTH - 76)

    suspend fun generatePrintableTestPdf(
        context: Context,
        world: StudyWorld,
        studentName: String,
        questions: List<ExerciseItem>
    ): File = withContext(Dispatchers.IO) {
        val doc = PdfDocument()

        val primaryBlue = Color.rgb(21, 87, 229)
        val softBlueBg = Color.rgb(238, 244, 255)
        val borderBlue = Color.rgb(184, 206, 245)
        val emerald = Color.rgb(10, 143, 78)
        val amber = Color.rgb(218, 102, 0)
        val violet = Color.rgb(100, 50, 223)
        val inkDark = Color.rgb(20, 30, 50)
        val slateMuted = Color.rgb(82, 99, 125)

        val bannerFill = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = primaryBlue }
        val bannerTitle = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 18f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val bannerSub = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(220, 234, 255)
            textSize = 11.5f
        }
        val infoBoxFill = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = softBlueBg }
        val infoBoxStroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = borderBlue
            style = Paint.Style.STROKE
            strokeWidth = 1.2f
        }
        val infoTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = inkDark
            textSize = 11.5f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val cardFill = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(252, 253, 255) }
        val cardStroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(210, 222, 240)
            style = Paint.Style.STROKE
            strokeWidth = 1f
        }
        val badgeTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 11f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
        }
        val qTagPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = primaryBlue
            textSize = 9.5f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val bodyPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = inkDark
            textSize = 12f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
        }
        val hintBoxFill = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(255, 248, 225) }
        val hintTextPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(138, 78, 0)
            textSize = 10.5f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val ruledLinePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(180, 194, 216)
            strokeWidth = 0.9f
            pathEffect = DashPathEffect(floatArrayOf(4f, 3f), 0f)
        }
        val footerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = slateMuted
            textSize = 9.5f
        }

        val badgeColors = listOf(primaryBlue, emerald, amber, violet)

        var pageNum = 1
        var pageInfo = PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNum).create()
        var page = doc.startPage(pageInfo)
        var canvas = page.canvas
        var y = 34f

        fun drawPageFooter() {
            canvas.drawLine(MARGIN_X, PAGE_HEIGHT - 36f, PAGE_WIDTH - MARGIN_X, PAGE_HEIGHT - 36f, cardStroke)
            canvas.drawText("Scheda di Verifica · ${world.title} (${world.subject})", MARGIN_X, PAGE_HEIGHT - 22f, footerPaint)
            canvas.drawText("Pagina $pageNum", PAGE_WIDTH - MARGIN_X - 46f, PAGE_HEIGHT - 22f, footerPaint)
        }

        fun drawFirstPageHeader() {
            // Rounded colorful header banner
            val bannerRect = RectF(MARGIN_X, y, PAGE_WIDTH - MARGIN_X, y + 66f)
            canvas.drawRoundRect(bannerRect, 14f, 14f, bannerFill)
            canvas.drawText("VERIFICA DI ${world.subject.uppercase()}", MARGIN_X + 16f, y + 28f, bannerTitle)
            canvas.drawText(world.title.take(64), MARGIN_X + 16f, y + 48f, bannerSub)
            y += 76f

            // Student Info Box
            val infoRect = RectF(MARGIN_X, y, PAGE_WIDTH - MARGIN_X, y + 36f)
            canvas.drawRoundRect(infoRect, 10f, 10f, infoBoxFill)
            canvas.drawRoundRect(infoRect, 10f, 10f, infoBoxStroke)
            canvas.drawText("Nome: $studentName", MARGIN_X + 14f, y + 22f, infoTextPaint)
            canvas.drawText("Data: ____ / ____ / ________", MARGIN_X + 210f, y + 22f, infoTextPaint)
            canvas.drawText("Voto: _____ / 10", PAGE_WIDTH - MARGIN_X - 102f, y + 22f, infoTextPaint)
            y += 50f
        }

        fun startNextPage() {
            drawPageFooter()
            doc.finishPage(page)
            pageNum++
            pageInfo = PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNum).create()
            page = doc.startPage(pageInfo)
            canvas = page.canvas
            y = 40f
        }

        drawFirstPageHeader()

        val selectedQuestions = questions.ifEmpty { world.exercises.take(9) }

        selectedQuestions.forEachIndexed { idx, ex ->
            val cardInnerWidth = CONTENT_WIDTH - 28
            val promptLayout = StaticLayout.Builder
                .obtain(ex.prompt, 0, ex.prompt.length, bodyPaint, cardInnerWidth)
                .setAlignment(Layout.Alignment.ALIGN_NORMAL)
                .setLineSpacing(3.5f, 1.0f)
                .build()

            val extraText = when (ex.type) {
                ExerciseType.MULTIPLE_CHOICE ->
                    ex.options.take(4).mapIndexed { i, o -> "☐   ${('A' + i)})  $o" }.joinToString("\n")
                ExerciseType.TRUE_FALSE ->
                    "☐   VERO          ☐   FALSO"
                ExerciseType.SEQUENCE_ORDER ->
                    "Numera da 1 a ${ex.options.size} nell'ordine giusto:\n" +
                        ex.options.shuffled().joinToString("\n") { "( ___ )  $it" }
                else -> ""
            }
            val extraLayout = if (extraText.isNotBlank()) {
                StaticLayout.Builder
                    .obtain(extraText, 0, extraText.length, bodyPaint, cardInnerWidth)
                    .setAlignment(Layout.Alignment.ALIGN_NORMAL)
                    .setLineSpacing(6f, 1.0f)
                    .build()
            } else null

            val wordBankText = if ((ex.type == ExerciseType.GUIDED_WRITING || ex.type == ExerciseType.FILL_BLANK) && ex.options.isNotEmpty()) {
                "Parole chiave utili:  ${ex.options.joinToString("   •   ")}"
            } else ""
            val wordBankLayout = if (wordBankText.isNotBlank()) {
                StaticLayout.Builder
                    .obtain(wordBankText, 0, wordBankText.length, hintTextPaint, cardInnerWidth - 16)
                    .setAlignment(Layout.Alignment.ALIGN_NORMAL)
                    .build()
            } else null

            val linesToDraw = when (ex.type) {
                ExerciseType.MULTIPLE_CHOICE, ExerciseType.SEQUENCE_ORDER, ExerciseType.TRUE_FALSE -> 0
                ExerciseType.FILL_BLANK -> 2
                else -> 3
            }

            val cardHeight = 32f +
                promptLayout.height +
                (if (wordBankLayout != null) wordBankLayout.height + 18f else 0f) +
                (if (extraLayout != null) extraLayout.height + 14f else 0f) +
                (linesToDraw * 26f) +
                16f

            if (y + cardHeight > PAGE_HEIGHT - 50f) {
                startNextPage()
            }

            // Rounded Question Card
            val cardRect = RectF(MARGIN_X, y, PAGE_WIDTH - MARGIN_X, y + cardHeight)
            canvas.drawRoundRect(cardRect, 12f, 12f, cardFill)
            canvas.drawRoundRect(cardRect, 12f, 12f, cardStroke)

            // Numbered Colored Circle Badge
            val accentColor = badgeColors[idx % badgeColors.size]
            val badgePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = accentColor }
            val cx = MARGIN_X + 20f
            val cy = y + 20f
            canvas.drawCircle(cx, cy, 11f, badgePaint)
            canvas.drawText("${idx + 1}", cx, cy + 4f, badgeTextPaint)

            qTagPaint.color = accentColor
            val tagHeader = "${ex.type.labelIt.uppercase()}  ·  ${ex.topicTag.take(42)}"
            canvas.drawText(tagHeader, MARGIN_X + 38f, y + 24f, qTagPaint)

            var innerY = y + 36f
            canvas.save()
            canvas.translate(MARGIN_X + 14f, innerY)
            promptLayout.draw(canvas)
            canvas.restore()
            innerY += promptLayout.height + 10f

            if (wordBankLayout != null) {
                val wbRect = RectF(MARGIN_X + 14f, innerY, PAGE_WIDTH - MARGIN_X - 14f, innerY + wordBankLayout.height + 10f)
                canvas.drawRoundRect(wbRect, 8f, 8f, hintBoxFill)
                canvas.save()
                canvas.translate(MARGIN_X + 22f, innerY + 5f)
                wordBankLayout.draw(canvas)
                canvas.restore()
                innerY += wordBankLayout.height + 18f
            }

            if (extraLayout != null) {
                canvas.save()
                canvas.translate(MARGIN_X + 18f, innerY)
                extraLayout.draw(canvas)
                canvas.restore()
                innerY += extraLayout.height + 10f
            }

            repeat(linesToDraw) {
                innerY += 22f
                canvas.drawLine(MARGIN_X + 16f, innerY, PAGE_WIDTH - MARGIN_X - 16f, innerY, ruledLinePaint)
                innerY += 4f
            }

            y += cardHeight + 12f
        }

        // Friendly Elementary Self-Evaluation Box at the bottom
        val evalHeight = 64f
        if (y + evalHeight > PAGE_HEIGHT - 46f) {
            startNextPage()
        }
        val evalRect = RectF(MARGIN_X, y, PAGE_WIDTH - MARGIN_X, y + evalHeight)
        canvas.drawRoundRect(evalRect, 12f, 12f, infoBoxFill)
        canvas.drawRoundRect(evalRect, 12f, 12f, infoBoxStroke)
        canvas.drawText("Come ti è sembrata questa verifica, $studentName?", MARGIN_X + 14f, y + 22f, infoTextPaint)
        canvas.drawText("☐  Facile        ☐  Giusta        ☐  Un po' difficile", MARGIN_X + 14f, y + 46f, bodyPaint)

        drawPageFooter()
        doc.finishPage(page)

        val dir = File(context.cacheDir, "verifiche_pdf").apply { mkdirs() }
        val safeTitle = world.title.replace(Regex("[^a-zA-Z0-9_\\-]"), "_").take(36).ifBlank { "Verifica" }
        val outFile = File(dir, "Verifica_${safeTitle}.pdf")
        FileOutputStream(outFile).use { fos ->
            doc.writeTo(fos)
        }
        doc.close()
        outFile
    }

    fun shareOrPrintPdf(context: Context, pdfFile: File, title: String) {
        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            pdfFile
        )
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "application/pdf"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, "Verifica scritta: $title")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        val chooser = Intent.createChooser(intent, "Stampa o condividi Verifica PDF").apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(chooser)
    }
}
