package com.example.domain

import android.content.Context
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.net.Uri
import androidx.core.content.FileProvider
import com.example.data.model.ComplaintDraft
import com.example.data.model.LegalProcedureType
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.time.LocalDate
import java.time.format.DateTimeFormatter

data class GeneratedPdfInfo(
    val file: File,
    val uri: Uri,
    val fileName: String,
    val pageCount: Int
)

object LegalPdfGenerator {

    private const val PAGE_W = 612 // 8.5 in * 72 pt (US Letter)
    private const val PAGE_H = 792 // 11 in * 72 pt
    private const val MARGIN_X = 52f
    private const val MARGIN_TOP = 54f
    private const val MARGIN_BOTTOM = 58f
    private const val CONTENT_W = PAGE_W - (MARGIN_X * 2)

    suspend fun generateComplaintPdf(
        context: Context,
        draft: ComplaintDraft,
        procedure: LegalProcedureType
    ): GeneratedPdfInfo = withContext(Dispatchers.IO) {
        val pdfDir = File(context.cacheDir, "pdfs").apply { if (!exists()) mkdirs() }
        val stamp = LocalDate.now().format(DateTimeFormatter.BASIC_ISO_DATE)
        val safeProc = procedure.id.lowercase()
        val fileName = "EscudoPro_${safeProc}_$stamp.pdf"
        val outFile = File(pdfDir, fileName)

        val document = PdfDocument()

        val navyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#0F172A") }
        val goldPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#B8892B") }
        val dividerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#CBD5E1")
            strokeWidth = 0.8f
        }
        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#0F172A")
            textSize = 14f
            typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD)
        }
        val subtitlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#475569")
            textSize = 9.5f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
        }
        val sectionPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#0F172A")
            textSize = 11f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        val bodyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#1E293B")
            textSize = 10f
            typeface = Typeface.create(Typeface.SERIF, Typeface.NORMAL)
        }
        val boldBodyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#0F172A")
            textSize = 10f
            typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD)
        }
        val footerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#64748B")
            textSize = 8f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
        }

        var pageNum = 1
        var page = document.startPage(PdfDocument.PageInfo.Builder(PAGE_W, PAGE_H, pageNum).create())
        var canvas = page.canvas
        var y = MARGIN_TOP

        fun drawFooter(c: android.graphics.Canvas, num: Int) {
            c.drawLine(MARGIN_X, PAGE_H - 42f, PAGE_W - MARGIN_X, PAGE_H - 42f, dividerPaint)
            c.drawText(
                "Documento generado 100% offline con Escudo Financiero Pro (Herramienta cívica independiente — No oficial).",
                MARGIN_X,
                PAGE_H - 28f,
                footerPaint
            )
            val pg = "Página $num"
            c.drawText(pg, PAGE_W - MARGIN_X - footerPaint.measureText(pg), PAGE_H - 28f, footerPaint)
        }

        fun ensureSpace(neededHeight: Float) {
            if (y + neededHeight > PAGE_H - MARGIN_BOTTOM) {
                drawFooter(canvas, pageNum)
                document.finishPage(page)
                pageNum++
                page = document.startPage(PdfDocument.PageInfo.Builder(PAGE_W, PAGE_H, pageNum).create())
                canvas = page.canvas
                y = MARGIN_TOP
            }
        }

        fun drawWrapped(text: String, paint: Paint, lineHeight: Float = 14.5f, indent: Float = 0f) {
            val maxW = CONTENT_W - indent
            val paragraphs = text.replace("\r\n", "\n").split("\n")
            for (para in paragraphs) {
                if (para.isBlank()) {
                    y += lineHeight * 0.6f
                    continue
                }
                val words = para.split(Regex("\\s+"))
                var line = StringBuilder()
                for (word in words) {
                    val candidate = if (line.isEmpty()) word else "$line $word"
                    if (paint.measureText(candidate) <= maxW) {
                        line = StringBuilder(candidate)
                    } else {
                        if (line.isNotEmpty()) {
                            ensureSpace(lineHeight)
                            canvas.drawText(line.toString(), MARGIN_X + indent, y, paint)
                            y += lineHeight
                        }
                        line = StringBuilder(word)
                    }
                }
                if (line.isNotEmpty()) {
                    ensureSpace(lineHeight)
                    canvas.drawText(line.toString(), MARGIN_X + indent, y, paint)
                    y += lineHeight
                }
            }
        }

        // Top executive header bar
        canvas.drawRect(MARGIN_X, y - 14f, PAGE_W - MARGIN_X, y - 10f, navyPaint)
        canvas.drawRect(MARGIN_X, y - 10f, MARGIN_X + 110f, y - 7f, goldPaint)
        y += 8f

        val todayPretty = CalendarioCnbvEngine.formatPrettyDate(LocalDate.now())
        canvas.drawText(procedure.shortTitle.uppercase(), MARGIN_X, y, titlePaint)
        y += 16f
        canvas.drawText("Vía procesal: ${procedure.badge}  •  Fecha de emisión: $todayPretty", MARGIN_X, y, subtitlePaint)
        y += 14f
        canvas.drawLine(MARGIN_X, y, PAGE_W - MARGIN_X, y, dividerPaint)
        y += 20f

        // Addressee
        drawWrapped("A: ${procedure.addressee}", boldBodyPaint, 15f)
        drawWrapped("PRESENTE.", boldBodyPaint, 16f)
        y += 6f

        val nombre = draft.nombre.trim().ifBlank { "[NOMBRE COMPLETO DEL PROMOVENTE]" }
        val curp = draft.curp.trim().uppercase().ifBlank { "[CURP 18 CARACTERES]" }
        val email = draft.email.trim().ifBlank { "[CORREO ELECTRÓNICO]" }
        val tel = draft.telefono.trim().ifBlank { "[TELÉFONO]" }
        val dom = draft.domicilio.trim().ifBlank { "[DOMICILIO PARA OÍR Y RECIBIR NOTIFICACIONES]" }
        val entidad = draft.entidadNombre.trim().ifBlank { "[NOMBRE DE LA INSTITUCIÓN FINANCIERA]" }
        val folioSipres = draft.entidadFolio.trim().takeIf { it.isNotBlank() }?.let { " (Folio SIPRES #$it)" } ?: ""
        val cuenta = draft.numeroCuenta.trim().ifBlank { "No especificado / Ver anexos" }
        val fechaHechos = draft.fechaHechos.trim().ifBlank { todayPretty }
        val monto = draft.montoReclamado.trim().ifBlank { "Por cuantificar según estado de cuenta" }
        val narrativa = draft.narrativaHechos.trim().ifBlank {
            "Se hace constar inconformidad formal respecto de las operaciones, cargos o conductas atribuidas a la entidad financiera señalada, solicitando la revisión integral y exhibición de bitácoras y comprobantes correspondientes."
        }

        drawWrapped(
            "$nombre, por mi propio derecho, con CURP $curp, señalando como domicilio para oír y recibir notificaciones el ubicado en $dom, correo electrónico $email y teléfono $tel, ante Usted respetuosamente comparezco y expongo:",
            bodyPaint
        )
        y += 10f

        // Section I: Datos de identificación
        ensureSpace(26f)
        canvas.drawText("I. DATOS DE LA ENTIDAD Y OPERACIÓN OBJETADA", MARGIN_X, y, sectionPaint)
        y += 16f
        drawWrapped("• Institución / Sujeto reclamado: $entidad$folioSipres", bodyPaint, 14.5f, 8f)
        drawWrapped("• Motivo / Causa principal: ${draft.causa}", bodyPaint, 14.5f, 8f)
        drawWrapped("• Cuenta, tarjeta o contrato: $cuenta", bodyPaint, 14.5f, 8f)
        drawWrapped("• Fecha aproximada de los hechos: $fechaHechos", bodyPaint, 14.5f, 8f)
        drawWrapped("• Monto reclamado (MXN): $$monto", bodyPaint, 14.5f, 8f)
        y += 10f

        // Section II: Hechos
        ensureSpace(26f)
        canvas.drawText("II. RELACIÓN DE HECHOS", MARGIN_X, y, sectionPaint)
        y += 16f
        drawWrapped(narrativa, bodyPaint)
        y += 10f

        // Section III: Fundamento Legal
        ensureSpace(26f)
        canvas.drawText("III. FUNDAMENTO LEGAL APLICABLE", MARGIN_X, y, sectionPaint)
        y += 16f
        drawWrapped(procedure.legalBasis, bodyPaint)
        drawWrapped(
            "Asimismo, se invoca el principio de carga dinámica de la prueba respecto de los sistemas electrónicos, bitácoras de autenticación y comprobantes de operación bajo resguardo exclusivo de la entidad financiera.",
            bodyPaint
        )
        y += 10f

        // Section IV: Petitorios
        ensureSpace(26f)
        canvas.drawText("IV. PETITORIOS", MARGIN_X, y, sectionPaint)
        y += 16f
        drawWrapped("PRIMERO.- Tenerme por presentado en tiempo y forma promoviendo el presente escrito de ${procedure.shortTitle}.", bodyPaint, 14.5f, 8f)
        drawWrapped("SEGUNDO.- Requerir a $entidad informe detallado, estados de cuenta, bitácoras de autenticación y respaldo documental completo.", bodyPaint, 14.5f, 8f)
        drawWrapped("TERCERO.- Resolver favorablemente la pretensión solicitada: ${draft.pretension}", bodyPaint, 14.5f, 8f)
        y += 28f

        // Signature block
        ensureSpace(64f)
        canvas.drawText("PROTESTO LO NECESARIO", MARGIN_X, y, boldBodyPaint)
        y += 38f
        canvas.drawLine(MARGIN_X, y, MARGIN_X + 240f, y, navyPaint)
        y += 14f
        canvas.drawText(nombre, MARGIN_X, y, boldBodyPaint)
        y += 13f
        canvas.drawText("CURP: $curp", MARGIN_X, y, subtitlePaint)

        drawFooter(canvas, pageNum)
        document.finishPage(page)

        FileOutputStream(outFile).use { fos ->
            document.writeTo(fos)
        }
        document.close()

        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", outFile)
        GeneratedPdfInfo(file = outFile, uri = uri, fileName = fileName, pageCount = pageNum)
    }
}
