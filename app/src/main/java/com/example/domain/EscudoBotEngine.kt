package com.example.domain

import com.example.data.model.FraudCatalogData
import com.example.data.model.LegalProcedureType
import com.example.data.model.LoanAppRecord
import com.example.data.model.SipresEntity
import com.example.data.repository.EscudoRepository
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap

data class ForenseAnalysisResult(
    val scenarioId: String,
    val title: String,
    val severity: String, // critica, alta, media, baja
    val recommendedProcedure: LegalProcedureType,
    val suggestedCausa: String,
    val legalBasis: String,
    val summary: String,
    val actionSteps: List<String>,
    val detectedSipres: SipresEntity?,
    val detectedLoanApp: LoanAppRecord?,
    val extractedAmount: String?,
    val heuristicResult: HeuristicAnalysisResult? = null
)

/**
 * EscudoBotEngine v4 — Fusiona el motor heurístico híbrido v3.5.0 (24 tipologías MX + ML Naive Bayes +
 * Arquetipos + IOCs) con los 9 escenarios procesales clásicos de defensa financiera (CONDUSEF / UNE / REDECO / REUS / 088).
 */
object EscudoBotEngine {

    const val VERSION = "4.0.0"

    private data class ScenarioSpec(
        val id: String,
        val title: String,
        val severity: String,
        val procedure: LegalProcedureType,
        val causa: String,
        val legalBasis: String,
        val summary: String,
        val steps: List<String>,
        val weightedPatterns: List<Pair<Regex, Int>>
    )

    private val SCENARIOS = listOf(
        ScenarioSpec(
            id = "cobranza_extorsion",
            title = "Cobranza Ilícita, Amenazas o Acoso a Contactos",
            severity = "critica",
            procedure = LegalProcedureType.MP_088,
            causa = "Cobranza amenazante, ilícita o acoso a contactos",
            legalBasis = "Art. 284 Bis Código Penal Federal (Cobranza Extrajudicial Ilegal) y Disposiciones REDECO.",
            summary = "Ninguna deuda civil amerita cárcel ni embargos sin orden de un juez. Amenazar, insultar o contactar a tus familiares o trabajo es delito.",
            steps = listOf(
                "No realices pagos por miedo ni negocies bajo amenaza por WhatsApp.",
                "Guarda capturas de pantalla con número visible, fecha y hora (sin recortar).",
                "Si es entidad regulada en SIPRES, radica queja en REDECO (plazo 5 días hábiles).",
                "Si es app no regulada o hay extorsión, reporta al 088 (Policía Cibernética) y presenta denuncia ante el Ministerio Público."
            ),
            weightedPatterns = listOf(
                Regex("(amenaz|extors|hostig|acos|chantaj|difam|humill|intimid)") to 4,
                Regex("(mis contactos|familiares|mi trabajo|galeria|fotos|boletinar|quemar)") to 5,
                Regex("(cobranza|embargar|embargo|carcel|policia|orden de aprehension|van a venir)") to 4,
                Regex("(madrugada|insult|no me dejan en paz|mensajes feos)") to 3
            )
        ),
        ScenarioSpec(
            id = "app_montadeudas",
            title = "Alerta de App Montadeudas / Préstamo No Regulado",
            severity = "critica",
            procedure = LegalProcedureType.MP_088,
            causa = "Cobranza amenazante, ilícita o acoso a contactos",
            legalBasis = "Art. 103 Ley de Instituciones de Crédito y Art. 284 Bis Código Penal Federal.",
            summary = "Las aplicaciones montadeudas operan fuera del sistema financiero mexicano con plazos de 7 días y permisos invasivos sobre tus contactos.",
            steps = listOf(
                "Revoca inmediatamente permisos de Contactos, Almacenamiento y Teléfono en Ajustes de Android y desinstala la app.",
                "Avisa preventivamente a tus contactos cercanos para que bloqueen y no respondan mensajes de desconocidos.",
                "Verifica el nombre en el Radar de Apps de Escudo Financiero Pro.",
                "Levanta reporte ante Policía Cibernética (088) adjuntando comprobantes SPEI y capturas."
            ),
            weightedPatterns = listOf(
                Regex("(montadeudas|app de prestamo|aplicacion de prestamo|baje una app|instale una app|apk)") to 5,
                Regex("(7 dias|siete dias|intereses impagables|depositaron sin pedirlo|prestamo automatico|depositaron menos)") to 4,
                Regex("(acceso a mis contactos|permisos de la app|play store)") to 3
            )
        ),
        ScenarioSpec(
            id = "spei_vishing",
            title = "Transferencia SPEI No Autorizada / Vishing Bancario",
            severity = "critica",
            procedure = LegalProcedureType.CONDUSEF,
            causa = "Transferencia SPEI no autorizada / Fraude cibernético",
            legalBasis = "Art. 23 LTOSF, Art. 68 LPDUSF y Jurisprudencia 1a./J. 16/2021 (11a.) SCJN (carga probatoria del banco).",
            summary = "La institución financiera debe demostrar que la operación fue autenticada legítimamente y que sus sistemas contaban con alertas antifraude.",
            steps = listOf(
                "Reporta de inmediato al banco, solicita bloqueo de banca móvil y exige tu número de folio.",
                "Descarga el Comprobante Electrónico de Pago (CEP) en Banxico con la clave de rastreo SPEI.",
                "Presenta aclaración por escrito ante la UNE y escala a CONDUSEF (20 días hábiles).",
                "Exige bitácoras de dirección IP, dispositivo y factores de autenticación utilizados."
            ),
            weightedPatterns = listOf(
                Regex("(spei|transferencia.*no (autorice|reconozco|hice)|vaciaron.*cuenta|sacaron.*dinero|desaparecio.*dinero)") to 5,
                Regex("(llamaron del banco|supuesto ejecutivo|area de fraudes|movimiento inusual|token|otp|di mi nip)") to 5,
                Regex("(transferi por engano|robo de banca|entraron a mi app)") to 4
            )
        ),
        ScenarioSpec(
            id = "falso_prestamo_anticipo",
            title = "Fraude por Falso Préstamo con Anticipo",
            severity = "alta",
            procedure = LegalProcedureType.MP_088,
            causa = "Cobro abusivo de comisiones o intereses excesivos",
            legalBasis = "Art. 386 Código Penal Federal (Delito de Fraude).",
            summary = "Ninguna financiera legal cobra dinero por adelantado (seguro, fianza, comisión por apertura o gestoría) antes de depositarte el crédito.",
            steps = listOf(
                "Detén cualquier depósito adicional en OXXO, Spin o transferencias SPEI a cuentas de personas físicas.",
                "Verifica en el Directorio SIPRES si el supuesto prestamista existe realmente o está siendo suplantado.",
                "Conserva comprobantes de pago, conversaciones y cuentas CLABE destino.",
                "Presenta denuncia penal por fraude (Art. 386 CPF) y reporta ante 088."
            ),
            weightedPatterns = listOf(
                Regex("(anticipo|fianza|gastos de gestion|comision por apertura|deposito previo|liberar el prestamo|desbloquear el credito)") to 5,
                Regex("(depositar antes|depositar en oxxo|gestor|sin buro|preaprobado.*deposita|dinero para prestarme)") to 5,
                Regex("(estafaron con un prestamo|pague para que me prestaran|no me depositaron el prestamo)") to 4
            )
        ),
        ScenarioSpec(
            id = "cargo_no_reconocido",
            title = "Cargos No Reconocidos en Tarjeta o Cuenta",
            severity = "alta",
            procedure = LegalProcedureType.ACLARACION_LTOSF,
            causa = "Cargos no reconocidos en cuenta o tarjeta",
            legalBasis = "Art. 23 LTOSF (abono provisional en 48 h hábiles y dictamen máximo en 45 días naturales).",
            summary = "Tienes hasta 90 días naturales desde el corte para objetar cargos no reconocidos. Sin NIP o 2FA, el banco debe hacer abono provisional en 2 días hábiles.",
            steps = listOf(
                "Apaga temporalmente tu tarjeta física/digital desde la app bancaria y reporta el cargo.",
                "Genera el escrito de Aclaración Art. 23 LTOSF exigiendo abono provisional en 48 horas hábiles.",
                "Solicita copia de vouchers firmados o bitácora electrónica de autenticación.",
                "Monitorea el plazo de 2 días hábiles y 45 días naturales en el Calendario CNBV."
            ),
            weightedPatterns = listOf(
                Regex("(cargo no reconocido|cargos no reconocidos|cobro no reconocido|compra que no hice|no reconozco)") to 5,
                Regex("(clonaron mi tarjeta|tarjeta clonada|cobraron doble|suscripcion que no pedi|descuento indebido)") to 4,
                Regex("(quitaron.*tarjeta|descontaron.*sin permiso|no autorice ese cobro|cobraron de mas)") to 3
            )
        ),
        ScenarioSpec(
            id = "phishing_suplantacion",
            title = "Phishing, Smishing o Robo de Identidad",
            severity = "alta",
            procedure = LegalProcedureType.CONDUSEF,
            causa = "Suplantación de identidad / Crédito no solicitado",
            legalBasis = "Art. 68 LPDUSF y Lineamientos de Protección de Datos Personales (LFPDPPP).",
            summary = "Los mensajes SMS con enlaces urgentes de 'cuenta bloqueada' buscan robar credenciales. Si abrieron un crédito a tu nombre, exige cancelación inmediata.",
            steps = listOf(
                "No ingreses a enlaces recibidos por SMS/WhatsApp ni compartas códigos de verificación.",
                "Consulta tu Reporte de Crédito Especial (Buró / Círculo de Crédito) y activa alertas.",
                "Presenta reclamación ante la UNE/CONDUSEF desconociendo el contrato y exigiendo peritaje biométrico/documental."
            ),
            weightedPatterns = listOf(
                Regex("(phishing|smishing|enlace sospechoso|link raro|sms|cuenta suspendida|cuenta bloqueada)") to 5,
                Regex("(suplantacion|robaron mi identidad|credito a mi nombre|cuenta a mi nombre|hackearon|clonaron)") to 5,
                Regex("https?://\\S+") to 3
            )
        ),
        ScenarioSpec(
            id = "retencion_bloqueo",
            title = "Retención o Bloqueo Injustificado de Fondos",
            severity = "alta",
            procedure = LegalProcedureType.UNE,
            causa = "Retención o bloqueo injustificado de fondos",
            legalBasis = "Art. 50 Bis y Art. 68 LPDUSF; Circular Única de Bancos.",
            summary = "La entidad debe fundamentar por escrito cualquier bloqueo de cuenta o falla de cajero automático (ATM) y reintegrar fondos no entregados.",
            steps = listOf(
                "Anota fecha, hora exacta, número de cajero/sucursal y monto retenido.",
                "Presenta aclaración formal ante la UNE exigiendo conciliación de arqueo de cajero o motivo legal de bloqueo.",
                "Si en 30 días hábiles no resuelven, escala directamente a CONDUSEF."
            ),
            weightedPatterns = listOf(
                Regex("(retuvieron mi nomina|cobraron a lo chino|bloquearon mi cuenta|congelaron mi cuenta|no me dejan sacar)") to 5,
                Regex("(retencion de fondos|saldo retenido|cajero.*no me dio|no entrego el dinero)") to 4
            )
        ),
        ScenarioSpec(
            id = "credito_usura",
            title = "Intereses Excesivos, CAT Engañoso o Anatocismo",
            severity = "media",
            procedure = LegalProcedureType.CONDUSEF,
            causa = "Cobro abusivo de comisiones o intereses excesivos",
            legalBasis = "Art. 43 LTOSF, Art. 363 Código de Comercio y Tesis 1a./J. 46/2014 (10a.) SCJN.",
            summary = "Puedes auditar el CAT real y detectar intereses moratorios desproporcionados o capitalización ilegal de intereses sobre intereses.",
            steps = listOf(
                "Usa el módulo Auditor de Crédito para calcular el CAT real conforme a Circular 21/2009 Banxico.",
                "Solicita a la UNE el estado de cuenta histórico desglosado (capital, interés ordinario, moratorio e IVA).",
                "Si existe publicidad engañosa o cobro no pactado, presenta queja formal en CONDUSEF."
            ),
            weightedPatterns = listOf(
                Regex("(usura|cat.*alto|intereses.*excesiv|moratorio|anatocismo|interes sobre interes|comision.*abusiv)") to 5,
                Regex("(publicidad enganosa|tasa.*alta|deuda se duplico|no baja el capital)") to 4
            )
        ),
        ScenarioSpec(
            id = "reus_publicidad",
            title = "Acoso Publicitario / Telemarketing Financiero",
            severity = "media",
            procedure = LegalProcedureType.REUS,
            causa = "Cancelación de producto no atendida",
            legalBasis = "Art. 8° LPDUSF — Registro Público de Usuarios (REUS).",
            summary = "Tienes derecho a inscribir tus teléfonos y correos en el REUS para prohibir que bancos, aseguradoras y financieras te llamen con ofertas.",
            steps = listOf(
                "Genera tu solicitud de inscripción al REUS (vigencia de 2 años).",
                "El bloqueo surte efectos plenos a los 45 días naturales.",
                "Si continúan llamando después del plazo, reporta infracción ante CONDUSEF."
            ),
            weightedPatterns = listOf(
                Regex("(reus|publicidad|telemarketing|llaman para ofrecer|ofreciendo tarjetas|promociones|spam bancario)") to 5
            )
        )
    )

    private val ENTITY_ALIASES: List<Pair<Regex, List<String>>> = listOf(
        Regex("\\b(bancomer|bbva)\\b") to listOf("bbva"),
        Regex("\\b(banamex|citibanamex|citi)\\b") to listOf("banamex"),
        Regex("\\b(santander)\\b") to listOf("santander"),
        Regex("\\b(banorte|ixe)\\b") to listOf("banorte"),
        Regex("\\b(hsbc)\\b") to listOf("hsbc"),
        Regex("\\b(scotiabank|scotia)\\b") to listOf("scotiabank"),
        Regex("\\b(inbursa)\\b") to listOf("inbursa"),
        Regex("\\b(azteca)\\b") to listOf("azteca"),
        Regex("\\b(bancoppel|coppel)\\b") to listOf("bancoppel"),
        Regex("\\b(nubank|nu mexico|tarjeta nu|cuenta nu|banco nu)\\b") to listOf("nubank", "nu mexico"),
        Regex("\\b(mercado pago|mercadopago)\\b") to listOf("mercado pago"),
        Regex("\\b(stori)\\b") to listOf("stori"),
        Regex("\\b(kueski)\\b") to listOf("kueski"),
        Regex("\\b(klar)\\b") to listOf("klar"),
        Regex("\\b(uala)\\b") to listOf("uala"),
        Regex("\\b(hey banco|heybanco)\\b") to listOf("hey banco"),
        Regex("\\b(banregio)\\b") to listOf("banregio"),
        Regex("\\b(afirme)\\b") to listOf("afirme"),
        Regex("\\b(banbajio|bajio)\\b") to listOf("bajio"),
        Regex("\\b(compartamos)\\b") to listOf("compartamos"),
        Regex("\\b(openbank)\\b") to listOf("openbank"),
        Regex("\\b(plata|platacard)\\b") to listOf("banco plata")
    )

    private val AMOUNT_RE = Regex("\\$?\\s*([0-9]{1,3}(?:,[0-9]{3})+(?:\\.[0-9]{1,2})?|[0-9]{3,7}(?:\\.[0-9]{1,2})?)")
    private val WORD_BOUNDARY_CACHE = ConcurrentHashMap<String, Regex>()
    private const val MAX_BOUNDARY_CACHE_SIZE = 2048

    private fun wordBoundaryRegex(normTerm: String): Regex {
        WORD_BOUNDARY_CACHE[normTerm]?.let { return it }
        val compiled = Regex("\\b${Regex.escape(normTerm)}\\b")
        if (WORD_BOUNDARY_CACHE.size < MAX_BOUNDARY_CACHE_SIZE) {
            WORD_BOUNDARY_CACHE.putIfAbsent(normTerm, compiled)
        }
        return compiled
    }

    private val AMBIGUOUS_LEGACY_APPS = setOf(
        "dinero hoy", "efectivo hoy", "mi credito", "mi prestamo", "mi peso", "pago facil",
        "dinero rapido", "apoyo economico", "si sale", "para mia", "claro", "ala", "alas", "nu",
        "money", "easy", "confiar", "quincena", "conveniente", "contigo", "cash", "varos"
    )

    private fun mapCategoryToProcedure(res: HeuristicAnalysisResult): LegalProcedureType {
        val hasSipres = res.matchedEnt != null
        return when (res.dominantCategory) {
            "phishing_bancario", "robo_credenciales_otp", "url_phishing" ->
                if (hasSipres) LegalProcedureType.CONDUSEF else LegalProcedureType.MP_088
            "montadeudas_extorsion" ->
                if (hasSipres && res.matchedApp == null) LegalProcedureType.REDECO else LegalProcedureType.MP_088
            else -> LegalProcedureType.MP_088
        }
    }

    private fun mapRiskLevelToSeverity(riskLevel: String): String = when (riskLevel) {
        "critico" -> "critica"
        "moderado" -> "alta"
        "precaucion" -> "media"
        else -> "baja"
    }

    private fun formatAmountForDraft(amount: Double): String {
        return if (amount % 1.0 == 0.0) amount.toLong().toString()
        else String.format(Locale.US, "%.2f", amount)
    }

    fun fromHeuristicResult(res: HeuristicAnalysisResult): ForenseAnalysisResult {
        val proc = mapCategoryToProcedure(res)
        val extractedAmount = res.iocs.amounts.firstOrNull()?.let(::formatAmountForDraft)
        return ForenseAnalysisResult(
            scenarioId = res.dominantCategory,
            title = res.verdictTitle,
            severity = mapRiskLevelToSeverity(res.riskLevel),
            recommendedProcedure = proc,
            suggestedCausa = res.tipologia,
            legalBasis = res.legalBasis,
            summary = res.verdictSummary,
            actionSteps = res.actions,
            detectedSipres = res.matchedEnt,
            detectedLoanApp = res.matchedApp,
            extractedAmount = extractedAmount,
            heuristicResult = res
        )
    }

    fun analyze(
        rawText: String,
        sipresList: List<SipresEntity>,
        loanApps: List<LoanAppRecord>,
        fraudCatalog: FraudCatalogData? = null
    ): ForenseAnalysisResult {
        val opts = HeuristicOptions(
            sipresDb = sipresList,
            appsDb = loanApps,
            fraudCatalog = fraudCatalog
        )
        val hRes = EscudoHeuristicsEngine.analyzeText(rawText, opts)
        val chatDerivation = EscudoHeuristicsEngine.isLikelyScamOrUrlForChat(rawText, opts)

        // Prioritize hybrid heuristics v3.5.0 when fraud/risk or explicit scam/URL derivation is detected
        if (hRes.score >= 30 || (chatDerivation != null && hRes.score >= 15)) {
            return fromHeuristicResult(hRes)
        }

        // Classic legal orientation routing for non-scam inquiries (REUS, usura, retención, cargo no reconocido, etc.)
        val norm = EscudoRepository.normalizeText(rawText)

        val matchedApp = hRes.matchedApp ?: loanApps.firstOrNull { app ->
            val appNorm = EscudoRepository.normalizeText(app.app)
            appNorm.length >= 4 && appNorm !in AMBIGUOUS_LEGACY_APPS &&
                wordBoundaryRegex(appNorm).containsMatchIn(norm)
        }

        var matchedSipres: SipresEntity? = hRes.matchedEnt
        if (matchedSipres == null) {
            for ((pattern, keywords) in ENTITY_ALIASES) {
                if (pattern.containsMatchIn(norm)) {
                    matchedSipres = sipresList.firstOrNull { entity ->
                        entity.activa && keywords.any { kw ->
                            EscudoRepository.normalizeText(entity.displayName).contains(kw) ||
                                EscudoRepository.normalizeText(entity.s).contains(kw)
                        }
                    }
                    if (matchedSipres != null) break
                }
            }
        }
        if (matchedSipres == null) {
            matchedSipres = sipresList.firstOrNull { entity ->
                val shortNorm = EscudoRepository.normalizeText(entity.n)
                shortNorm.length >= 4 && entity.activa && wordBoundaryRegex(shortNorm).containsMatchIn(norm)
            }
        }

        var bestScenario: ScenarioSpec? = null
        var bestScore = 0
        for (spec in SCENARIOS) {
            var score = 0
            for ((regex, weight) in spec.weightedPatterns) {
                if (regex.containsMatchIn(norm)) score += weight
            }
            if (spec.id == "app_montadeudas" && matchedApp != null && !matchedApp.isRegisteredCondusef) {
                score += 6
            }
            if (score > bestScore) {
                bestScore = score
                bestScenario = spec
            }
        }

        val amountFromIoc = hRes.iocs.amounts.firstOrNull()?.let(::formatAmountForDraft)
        val amountMatch = AMOUNT_RE.find(rawText)
        val extractedAmount = amountFromIoc ?: amountMatch?.groupValues?.getOrNull(1)?.replace(",", "")

        if (bestScenario == null) {
            return fromHeuristicResult(hRes).copy(
                detectedSipres = matchedSipres,
                detectedLoanApp = matchedApp,
                extractedAmount = extractedAmount
            )
        }

        return ForenseAnalysisResult(
            scenarioId = bestScenario.id,
            title = bestScenario.title,
            severity = bestScenario.severity,
            recommendedProcedure = bestScenario.procedure,
            suggestedCausa = bestScenario.causa,
            legalBasis = bestScenario.legalBasis,
            summary = bestScenario.summary,
            actionSteps = bestScenario.steps,
            detectedSipres = matchedSipres,
            detectedLoanApp = matchedApp,
            extractedAmount = extractedAmount,
            heuristicResult = hRes
        )
    }
}
