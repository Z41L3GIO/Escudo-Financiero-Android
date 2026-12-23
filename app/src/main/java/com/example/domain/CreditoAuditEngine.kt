package com.example.domain

import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow

enum class CreditProductType(
    val key: String,
    val label: String,
    val teppRef: Double,
    val catUmbralAlto: Double,
    val catUmbralUsura: Double,
    val plazoTipico: String
) {
    TDC_CLASICA("tdc_clasica", "Tarjeta de Crédito Clásica", 38.5, 85.0, 115.0, "Revolvente"),
    TDC_BASICA("tdc_nomina_basica", "Tarjeta Básica / Nómina", 28.0, 65.0, 95.0, "Revolvente"),
    CREDITO_PERSONAL("credito_personal", "Crédito Personal / Nómina", 36.0, 75.0, 105.0, "12–48 meses"),
    MICROCREDITO_SOFIPO("microcredito_sofipo", "Microcrédito / SOFIPO / Fintech", 68.0, 115.0, 155.0, "Corto plazo"),
    AUTOMOTRIZ("automotriz", "Crédito Automotriz", 16.5, 32.0, 50.0, "24–60 meses"),
    HIPOTECARIO("hipotecario", "Crédito Hipotecario (Vivienda)", 10.8, 17.0, 26.0, "10–20 años")
}

enum class IvaRegimen(val key: String, val label: String, val rate: Double, val fundamento: String) {
    GRAVADO_16("gravado_16", "16% IVA General", 0.16, "Art. 15 fracc. X LIVA (crédito al consumo / comercial)"),
    FRONTERA_8("frontera_8", "8% Estímulo Fronterizo", 0.08, "Decreto de Estímulos Fiscales Región Fronteriza (8% IVA)"),
    EXENTO_HIPOTECARIO("exento_hipotecario", "0% Exento (Hipotecario)", 0.0, "Art. 15 fracc. X inc. b) LIVA: intereses hipotecarios exentos de IVA")
}

enum class PaymentFrequency(val periodsPerYear: Int, val label: String, val plural: String) {
    MENSUAL(12, "Mensual", "mensuales"),
    QUINCENAL(24, "Quincenal", "quincenales"),
    SEMANAL(52, "Semanal", "semanales")
}

enum class UsuryLevel { ORDINARY, ELEVATED, HIGH_USURY_RISK }
enum class AuditAlertLevel { VERDE, AMARILLO, ROJO, FRAUDE }
enum class LenderVerificationStatus(val label: String) {
    REGULADA_SIPRES("Verificada en SIPRES"),
    NO_VERIFICADA("Sin registro SIPRES"),
    APP_MONTADEUDAS("App no regulada / Montadeudas")
}

data class UsuryEvaluation(
    val level: UsuryLevel,
    val label: String,
    val summary: String,
    val product: CreditProductType
)

data class LegalFinding(
    val severity: AuditAlertLevel,
    val title: String,
    val detail: String
)

data class IncomeProfile(
    val pagoMensual: Double,
    val minIngreso: Double,
    val idealIngreso: Double,
    val perfil: String
)

data class CreditAuditResult(
    val monto: Double,
    val comisionEfectiva: Double,
    val pctRetenido: Double,
    val netoRecibido: Double,
    val totalCuotas: Double,
    val anticipoMonto: Double,
    val totalPagar: Double,
    val costoFinanciero: Double,
    val multiplo: Double,
    val catReal: Double,
    val catDisplay: String,
    val tasaPeriodicaPct: Double,
    val discrepanciaCat: Double,
    val usuryEval: UsuryEvaluation,
    val alertLevel: AuditAlertLevel,
    val incomeProfile: IncomeProfile,
    val cuotaBanco: Double,
    val totalBanco: Double,
    val cuotaSofipo: Double,
    val totalSofipo: Double,
    val cuotaUsura: Double,
    val totalUsura: Double,
    val findings: List<LegalFinding>
)

data class MoratoriosResult(
    val capitalVencido: Double,
    val diasMora: Int,
    val ordinarioDevengado: Double,
    val moratorioSimple: Double,
    val montoAnatocismoEstimado: Double,
    val ivaMoratorio: Double,
    val moratorioConIva: Double,
    val ratioMoratorioVsOrdinario: Double,
    val alertaUsuraMoratoria: Boolean,
    val fundamentos: List<String>
)

object CreditoAuditEngine {

    fun solvePeriodicIRR(neto: Double, pago: Double, plazo: Int): Double {
        if (neto <= 0.0 || pago <= 0.0 || plazo <= 0) return 0.0
        if (pago * plazo <= neto) return 0.0
        var low = 0.0
        var high = 10.0
        repeat(80) {
            val mid = (low + high) / 2.0
            val pv = if (mid == 0.0) {
                pago * plazo
            } else {
                pago * (1.0 - (1.0 + mid).pow(-plazo)) / mid
            }
            if (pv > neto) low = mid else high = mid
        }
        return (low + high) / 2.0
    }

    fun calcAnnuityPayment(principal: Double, annualPct: Double, frequency: Int, plazo: Int): Double {
        val r = (annualPct / 100.0) / frequency
        if (r <= 0.0) return principal / max(1, plazo)
        return (principal * r) / (1.0 - (1.0 + r).pow(-plazo))
    }

    fun computeIncomeProfile(pago: Double, frequency: Int): IncomeProfile {
        val pagoMensual = pago * (frequency / 12.0)
        val minIngreso = pagoMensual / 0.30
        val idealIngreso = pagoMensual / 0.20
        val perfil = when {
            minIngreso >= 70000.0 -> "Perfil Muy Alto"
            minIngreso >= 35000.0 -> "Perfil Alto"
            minIngreso >= 18000.0 -> "Perfil Medio-Alto"
            minIngreso >= 9000.0 -> "Perfil Medio"
            else -> "Perfil Base / Accesible"
        }
        return IncomeProfile(pagoMensual, minIngreso, idealIngreso, perfil)
    }

    fun evaluateUsurySCJN(catPct: Double, product: CreditProductType): UsuryEvaluation {
        return when {
            catPct >= product.catUmbralUsura -> UsuryEvaluation(
                level = UsuryLevel.HIGH_USURY_RISK,
                label = "Indicio de Usura Notoriamente Excesiva (SCJN)",
                summary = "El CAT calculado (${"%.1f".format(catPct)}%) supera el umbral de referencia para ${product.label} (${product.catUmbralUsura.toInt()}% vs. TEPP ~${product.teppRef}%). Conforme a las jurisprudencias 1a./J. 46/2014 (10a.) y 1a./J. 47/2014 (10a.) SCJN, un interés notoriamente excesivo puede ser reducido prudencialmente por un juez.",
                product = product
            )
            catPct >= product.catUmbralAlto -> UsuryEvaluation(
                level = UsuryLevel.ELEVATED,
                label = "Costo Financiero Elevado respecto al Segmento",
                summary = "El CAT (${"%.1f".format(catPct)}%) rebasa el promedio competitivo para ${product.label} (${product.catUmbralAlto.toInt()}%), requiriendo análisis integral conforme a la tesis 1a./J. 47/2014 (10a.).",
                product = product
            )
            else -> UsuryEvaluation(
                level = UsuryLevel.ORDINARY,
                label = "Dentro de parámetros ordinarios de mercado",
                summary = "Para ${product.label} (referencia ~${product.teppRef}% TEPP/CAT), un costo de ${"%.1f".format(catPct)}% no muestra indicios notorios de desproporción.",
                product = product
            )
        }
    }

    fun auditCredit(
        montoInput: Double,
        frequency: PaymentFrequency,
        plazoInput: Int,
        pagoInput: Double,
        comisionInput: Double,
        catPrometido: Double?,
        exigeAnticipo: Boolean,
        anticipoInput: Double,
        verificationStatus: LenderVerificationStatus,
        product: CreditProductType,
        ivaRegimen: IvaRegimen
    ): CreditAuditResult {
        val monto = max(100.0, montoInput)
        val plazo = max(1, plazoInput)
        val pago = max(1.0, pagoInput)
        val comisionEfectiva = min(max(0.0, comisionInput), monto * 0.92)
        val anticipoMonto = if (exigeAnticipo) max(0.0, anticipoInput) else 0.0

        val netoRecibido = max(1.0, monto - comisionEfectiva)
        val totalCuotas = pago * plazo
        val totalPagar = totalCuotas + anticipoMonto
        val costoFinanciero = max(0.0, totalPagar - netoRecibido)
        val multiplo = totalPagar / netoRecibido
        val pctRetenido = if (monto > 0) (comisionEfectiva / monto) * 100.0 else 0.0

        val rPeriodica = solvePeriodicIRR(netoRecibido, pago, plazo)
        val catReal = ((1.0 + rPeriodica).pow(frequency.periodsPerYear) - 1.0) * 100.0
        val catDisplay = if (!catReal.isFinite() || catReal > 99999.0) ">99,999%" else "${"%.1f".format(catReal)}%"
        val discrepanciaCat = if (catPrometido != null && catPrometido >= 0.0) catReal - catPrometido else 0.0

        val usuryEval = evaluateUsurySCJN(catReal.coerceAtMost(99999.0), product)
        val alertLevel = when {
            exigeAnticipo -> AuditAlertLevel.FRAUDE
            verificationStatus == LenderVerificationStatus.APP_MONTADEUDAS ||
                usuryEval.level == UsuryLevel.HIGH_USURY_RISK ||
                (verificationStatus == LenderVerificationStatus.NO_VERIFICADA && catReal > 85.0) -> AuditAlertLevel.ROJO
            verificationStatus == LenderVerificationStatus.NO_VERIFICADA ||
                usuryEval.level == UsuryLevel.ELEVATED ||
                discrepanciaCat > 15.0 ||
                pctRetenido >= 5.0 -> AuditAlertLevel.AMARILLO
            else -> AuditAlertLevel.VERDE
        }

        val findings = mutableListOf<LegalFinding>()
        if (exigeAnticipo) {
            findings += LegalFinding(
                AuditAlertLevel.FRAUDE,
                "Fraude por Falso Gestor (Art. 386 CPF)",
                "Exigir depósitos previos por seguro, fianza o gestión antes de liberar el crédito es el modus operandi clásico de estafa financiera. Nunca deposites anticipos."
            )
        }
        when (verificationStatus) {
            LenderVerificationStatus.APP_MONTADEUDAS -> findings += LegalFinding(
                AuditAlertLevel.ROJO,
                "App No Regulada / Esquema Montadeudas (Art. 103 LIC)",
                "Opera fuera de supervisión CNBV/CONDUSEF. No instales APKs ni otorgues permisos a contactos o galería."
            )
            LenderVerificationStatus.NO_VERIFICADA -> findings += LegalFinding(
                AuditAlertLevel.AMARILLO,
                "Oferente sin Registro SIPRES Verificado",
                "Al no ser entidad financiera supervisada, CONDUSEF carece de competencia conciliatoria directa."
            )
            LenderVerificationStatus.REGULADA_SIPRES -> findings += LegalFinding(
                AuditAlertLevel.VERDE,
                "Entidad Supervisada en SIPRES",
                "Sujeta a supervisión y conciliación gratuita ante CONDUSEF (Art. 68 LPDUSF)."
            )
        }
        if (comisionEfectiva > 0.0) {
            findings += LegalFinding(
                AuditAlertLevel.AMARILLO,
                "Retención Previa al Desembolso (${"%.1f".format(pctRetenido)}%)",
                "Recibes menos capital en mano, elevando el CAT real conforme a la Circular 21/2009 de Banxico."
            )
        }
        if (catPrometido != null && discrepanciaCat > 15.0) {
            findings += LegalFinding(
                AuditAlertLevel.ROJO,
                "Posible Publicidad Engañosa (Art. 43 LTOSF)",
                "El CAT real ($catDisplay) excede sustancialmente el CAT informado (${"%.1f".format(catPrometido)}%)."
            )
        }
        when (usuryEval.level) {
            UsuryLevel.HIGH_USURY_RISK -> findings += LegalFinding(
                AuditAlertLevel.ROJO,
                "Indicio Objetivo de Usura (Tesis 1a./J. 46/2014 y 47/2014 SCJN)",
                usuryEval.summary
            )
            UsuryLevel.ELEVATED -> findings += LegalFinding(
                AuditAlertLevel.AMARILLO,
                "Costo Financiero Elevado ($catDisplay CAT)",
                usuryEval.summary
            )
            UsuryLevel.ORDINARY -> if (alertLevel == AuditAlertLevel.VERDE) {
                findings += LegalFinding(
                    AuditAlertLevel.VERDE,
                    "Equilibrio Actuarial Sano",
                    usuryEval.summary
                )
            }
        }
        if (ivaRegimen == IvaRegimen.EXENTO_HIPOTECARIO) {
            findings += LegalFinding(
                AuditAlertLevel.VERDE,
                "Exención Fiscal Art. 15 fracc. X inc. b) LIVA",
                ivaRegimen.fundamento
            )
        }

        val cuotaBanco = calcAnnuityPayment(netoRecibido, 38.0, frequency.periodsPerYear, plazo)
        val cuotaSofipo = calcAnnuityPayment(netoRecibido, 90.0, frequency.periodsPerYear, plazo)
        val cuotaUsura = calcAnnuityPayment(netoRecibido, 260.0, frequency.periodsPerYear, plazo)

        return CreditAuditResult(
            monto = monto,
            comisionEfectiva = comisionEfectiva,
            pctRetenido = pctRetenido,
            netoRecibido = netoRecibido,
            totalCuotas = totalCuotas,
            anticipoMonto = anticipoMonto,
            totalPagar = totalPagar,
            costoFinanciero = costoFinanciero,
            multiplo = multiplo,
            catReal = catReal,
            catDisplay = catDisplay,
            tasaPeriodicaPct = rPeriodica * 100.0,
            discrepanciaCat = discrepanciaCat,
            usuryEval = usuryEval,
            alertLevel = alertLevel,
            incomeProfile = computeIncomeProfile(pago, frequency.periodsPerYear),
            cuotaBanco = cuotaBanco,
            totalBanco = cuotaBanco * plazo,
            cuotaSofipo = cuotaSofipo,
            totalSofipo = cuotaSofipo * plazo,
            cuotaUsura = cuotaUsura,
            totalUsura = cuotaUsura * plazo,
            findings = findings
        )
    }

    fun calcMoratoriosYAnatocismo(
        capitalVencidoInput: Double,
        tasaOrdinariaAnualInput: Double,
        tasaMoratoriaAnualInput: Double,
        diasMoraInput: Int,
        capitalizaIntereses: Boolean,
        frecuenciaCapitalizacion: String,
        ivaRegimen: IvaRegimen
    ): MoratoriosResult {
        val capitalVencido = max(0.0, capitalVencidoInput)
        val tasaOrd = max(0.0, tasaOrdinariaAnualInput)
        val tasaMor = max(0.0, tasaMoratoriaAnualInput)
        val diasMora = max(0, diasMoraInput)

        val moratorioSimple = capitalVencido * (tasaMor / 100.0) * (diasMora / 360.0)
        val ordinarioDevengado = capitalVencido * (tasaOrd / 100.0) * (diasMora / 360.0)

        var montoAnatocismo = 0.0
        val minDias = when (frecuenciaCapitalizacion) {
            "diaria" -> 1
            "semanal" -> 7
            else -> 30
        }
        if (capitalizaIntereses && capitalVencido > 0.0 && tasaMor > 0.0 && diasMora > minDias) {
            val periodsPerYear = when (frecuenciaCapitalizacion) {
                "diaria" -> 360.0
                "semanal" -> 52.0
                else -> 12.0
            }
            val periodsElapsed = diasMora / (360.0 / periodsPerYear)
            val compuesto = capitalVencido * ((1.0 + (tasaMor / 100.0) / periodsPerYear).pow(periodsElapsed) - 1.0)
            montoAnatocismo = max(0.0, compuesto - moratorioSimple)
        }

        val totalSinIva = moratorioSimple + montoAnatocismo
        val ivaMoratorio = totalSinIva * ivaRegimen.rate
        val moratorioConIva = totalSinIva + ivaMoratorio
        val ratio = if (tasaOrd > 0.0) tasaMor / tasaOrd else 0.0
        val alerta = ratio > 2.0 || tasaMor > 120.0

        return MoratoriosResult(
            capitalVencido = capitalVencido,
            diasMora = diasMora,
            ordinarioDevengado = ordinarioDevengado,
            moratorioSimple = moratorioSimple,
            montoAnatocismoEstimado = montoAnatocismo,
            ivaMoratorio = ivaMoratorio,
            moratorioConIva = moratorioConIva,
            ratioMoratorioVsOrdinario = ratio,
            alertaUsuraMoratoria = alerta,
            fundamentos = listOf(
                "Art. 363 del Código de Comercio (prohibición de capitalización anticipada de intereses / anatocismo)",
                "Art. 2397 del Código Civil Federal (nulidad de convenio previo de intereses sobre intereses)",
                "Tesis 1a./J. 54/2016 (10a.) y 1a./J. 55/2016 (10a.) SCJN (control de usura en intereses moratorios)"
            )
        )
    }
}
