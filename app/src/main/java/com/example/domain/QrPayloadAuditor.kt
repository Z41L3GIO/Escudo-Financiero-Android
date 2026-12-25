package com.example.domain

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull
import java.net.URLDecoder
import java.nio.charset.StandardCharsets
import java.util.Locale
import kotlin.math.max
import kotlin.math.min

data class QrAuditResult(
    val payloadType: String, // codi_spei, crypto_uri, tel_or_sms, mailto, wifi, url, text
    val payloadLabel: String,
    val rawPayload: String,
    val parsedMeta: Map<String, String>,
    val urlAudit: HeuristicAnalysisResult?,
    val textAudit: HeuristicAnalysisResult?,
    val extraRedFlags: List<HeuristicRedFlag>,
    val riskScore: Int,
    val summary: String
)

/**
 * QrPayloadAuditor — Auditor puro Kotlin JVM de payloads QR (CoDi/SPEI, QRishing, cripto, SMS/tel, Wi-Fi).
 * Paridad exacta con EscudoOcrQr.inspectQrPayload de assets/js/escudo_ocr_qr.js.
 */
object QrPayloadAuditor {

    private val CRYPTO_URI_RE = Regex("^(?:bitcoin|ethereum|tron|usdt|solana|litecoin):", RegexOption.IGNORE_CASE)
    private val CRYPTO_BARE_RE = Regex("^(?:bc1[a-z0-9]{25,62}|0x[a-fA-F0-9]{40}|T[1-9A-HJ-NP-Za-km-z]{33}|[13][a-km-zA-HJ-NP-Z1-9]{25,34})$")
    private val TEL_SMS_RE = Regex("^(?:smsto:|sms:|tel:)", RegexOption.IGNORE_CASE)
    private val FULL_URL_RE = Regex("^(?:hxxps?://|https?://|www\\.)\\S+$", RegexOption.IGNORE_CASE)
    private val BARE_URL_RE = Regex("^[a-z0-9][a-z0-9\\-]*(?:\\.[a-z0-9\\-]+)+(?:/\\S*)?$", RegexOption.IGNORE_CASE)

    private fun decodeQueryValue(raw: String): String {
        return runCatching {
            URLDecoder.decode(raw.replace("+", "%20"), StandardCharsets.UTF_8.name())
        }.getOrDefault(raw)
    }

    private fun JsonObject.str(key: String): String? {
        val el = this[key] ?: return null
        return (el as? JsonPrimitive)?.contentOrNull?.trim()
    }

    fun inspectQrPayload(rawPayload: String?, options: HeuristicOptions = HeuristicOptions()): QrAuditResult {
        val raw = (rawPayload ?: "").trim()
        val extraRedFlags = mutableListOf<HeuristicRedFlag>()
        var urlAudit: HeuristicAnalysisResult? = null
        var textAudit: HeuristicAnalysisResult? = null
        val parsedMeta = mutableMapOf<String, String>()
        val payloadType: String
        val payloadLabel: String
        var riskScore = 0
        val summary: String

        // 1. Banxico CoDi / SPEI JSON payload
        val jsonObj: JsonObject? = if (raw.startsWith("{") && raw.endsWith("}")) {
            runCatching { Json.parseToJsonElement(raw) as? JsonObject }.getOrNull()
        } else null

        val isCodiJson = jsonObj != null && (
            jsonObj.containsKey("TYP") ||
                (jsonObj.containsKey("v") && jsonObj.containsKey("ic")) ||
                (jsonObj.containsKey("CRY") && (jsonObj.containsKey("MON") || jsonObj.containsKey("AMO") || jsonObj.containsKey("DES")))
            )

        if (isCodiJson && jsonObj != null) {
            payloadType = "codi_spei"
            payloadLabel = "Solicitud de Cobro CoDi / SPEI (Banxico)"
            val monto = jsonObj.str("AMO") ?: jsonObj.str("MON") ?: jsonObj.str("monto")
            val concepto = jsonObj.str("DES") ?: jsonObj.str("concepto") ?: ""
            val ref = jsonObj.str("REF") ?: jsonObj.str("ref") ?: ""
            val icObj = jsonObj["ic"] as? JsonObject
            val cuentaBenef = icObj?.str("IDC") ?: jsonObj.str("clabe") ?: jsonObj.str("cuenta") ?: ""
            val tipoOp = jsonObj.str("TYP") ?: jsonObj.str("tipo") ?: ""

            if (!monto.isNullOrBlank()) parsedMeta["monto"] = monto
            if (concepto.isNotBlank()) parsedMeta["concepto"] = concepto
            if (ref.isNotBlank()) parsedMeta["referencia"] = ref
            if (cuentaBenef.isNotBlank()) parsedMeta["cuentaBeneficiario"] = cuentaBenef
            if (tipoOp.isNotBlank()) parsedMeta["tipoOperacion"] = tipoOp

            val textToAudit = listOf(concepto, ref, cuentaBenef).filter { it.isNotBlank() }.joinToString(" ").trim()
            if (textToAudit.isNotEmpty()) {
                textAudit = EscudoHeuristicsEngine.analyzeText(textToAudit, options)
            }
            val textScore = textAudit?.score ?: 0
            extraRedFlags.add(
                HeuristicRedFlag(
                    badge = "QR de Cobro CoDi / SPEI — Verifica Antes de Aprobar",
                    desc = "Este QR solicita un cobro${monto?.let { " por $$it" } ?: ""}${if (concepto.isNotBlank()) " (\"$concepto\")" else ""}. Confirma el nombre del beneficiario y el monto exacto dentro de tu app bancaria antes de autorizar.",
                    severity = if (textScore >= 30) "critica" else "media",
                    category = if (textScore >= 30) (textAudit?.dominantCategory ?: "anticipo_credito_falso") else "general",
                    evidence = raw.take(140)
                )
            )
            riskScore = max(20, textScore)
            summary = "Payload CoDi/SPEI detectado${monto?.let { " ($$it)" } ?: ""}${if (concepto.isNotBlank()) " · Concepto: $concepto" else ""}."
        }
        // 2. Crypto payment URI or standalone wallet
        else if (CRYPTO_URI_RE.containsMatchIn(raw) || CRYPTO_BARE_RE.matches(raw)) {
            payloadType = "crypto_uri"
            payloadLabel = "Pago en Criptomonedas (Wallet QR)"
            val schemeMatch = Regex("^([a-z]+):", RegexOption.IGNORE_CASE).find(raw)
            val network = schemeMatch?.groupValues?.get(1)?.uppercase(Locale.ROOT) ?: when {
                raw.startsWith("0x") -> "ETH/EVM"
                raw.startsWith("T") -> "USDT-TRC20"
                else -> "BTC"
            }
            val addrClean = raw.replace(Regex("^[a-z]+:", RegexOption.IGNORE_CASE), "")
                .split(Regex("[?&#]"))[0].trim()
            parsedMeta["network"] = network
            parsedMeta["address"] = addrClean
            riskScore = 70
            extraRedFlags.add(
                HeuristicRedFlag(
                    badge = "QR de Pago Cripto Irreversible ($network)",
                    desc = "Los códigos QR de criptomonedas no tienen reverso ni protección bancaria. Frecuentes en estafas de inversión, soporte falso y sextorsión.",
                    severity = "critica",
                    category = "inversion_cripto_milagro",
                    evidence = addrClean
                )
            )
            textAudit = EscudoHeuristicsEngine.analyzeText("Pago cripto $network wallet $addrClean", options)
            val shortAddr = if (addrClean.length > 26) "${addrClean.take(26)}…" else addrClean
            summary = "Solicitud de pago cripto ($network) hacia $shortAddr."
        }
        // 3. tel: / SMSTO: / sms:
        else if (TEL_SMS_RE.containsMatchIn(raw)) {
            payloadType = "tel_or_sms"
            val isTel = raw.startsWith("tel:", ignoreCase = true)
            payloadLabel = if (isTel) "Marcación Telefónica desde QR (tel:)" else "Envío de SMS desde QR (SMSTO:)"
            val stripped = raw.replace(TEL_SMS_RE, "")
            val parts = stripped.split(":")
            val phone = parts.getOrNull(0)?.substringBefore('?')?.trim() ?: ""
            var smsBody = if (parts.size > 1) parts.drop(1).joinToString(":").trim() else ""
            if (smsBody.isEmpty() && raw.contains("?")) {
                val bm = Regex("[?&]body=([^&]+)", RegexOption.IGNORE_CASE).find(raw)
                if (bm != null) smsBody = decodeQueryValue(bm.groupValues[1])
            }
            parsedMeta["phone"] = phone
            parsedMeta["body"] = smsBody
            textAudit = EscudoHeuristicsEngine.analyzeText("$phone $smsBody".trim(), options)
            riskScore = max(textAudit?.score ?: 0, 20)
            extraRedFlags.add(
                HeuristicRedFlag(
                    badge = "Acción Automática de Teléfono/SMS en QR",
                    desc = if (smsBody.isNotBlank()) "Al escanear este QR tu equipo prepararía un SMS a \"$phone\" con el texto: \"${smsBody.take(100)}\"."
                    else "Al escanear este QR se abriría una llamada o mensaje directo hacia \"$phone\".",
                    severity = when {
                        riskScore >= 65 -> "critica"
                        riskScore >= 30 -> "alta"
                        else -> "media"
                    },
                    category = textAudit?.dominantCategory ?: "general",
                    evidence = raw.take(140)
                )
            )
            summary = "QR con acción ${if (isTel) "telefónica" else "SMS"} dirigida a $phone."
        }
        // 4. mailto:
        else if (raw.startsWith("mailto:", ignoreCase = true)) {
            payloadType = "mailto"
            payloadLabel = "Correo Prellenado desde QR (mailto:)"
            val rest = raw.substring(7)
            val qIdx = rest.indexOf('?')
            val email = (if (qIdx >= 0) rest.substring(0, qIdx) else rest).trim()
            var subject = ""
            var body = ""
            if (qIdx >= 0) {
                val params = rest.substring(qIdx + 1)
                Regex("(?:^|&)subject=([^&]+)", RegexOption.IGNORE_CASE).find(params)?.let {
                    subject = decodeQueryValue(it.groupValues[1])
                }
                Regex("(?:^|&)body=([^&]+)", RegexOption.IGNORE_CASE).find(params)?.let {
                    body = decodeQueryValue(it.groupValues[1])
                }
            }
            parsedMeta["email"] = email
            if (subject.isNotBlank()) parsedMeta["subject"] = subject
            if (body.isNotBlank()) parsedMeta["body"] = body
            textAudit = EscudoHeuristicsEngine.analyzeText("$email $subject $body".trim(), options)
            riskScore = textAudit?.score ?: 15
            summary = "QR dirigido al correo $email${if (subject.isNotBlank()) " · Asunto: $subject" else ""}."
        }
        // 5. Wi-Fi QR
        else if (raw.startsWith("WIFI:", ignoreCase = true)) {
            payloadType = "wifi"
            payloadLabel = "Configuración de Red Wi-Fi en QR"
            val ssid = Regex("S:([^;]*)", RegexOption.IGNORE_CASE).find(raw)?.groupValues?.get(1) ?: "desconocida"
            val security = Regex("T:([^;]*)", RegexOption.IGNORE_CASE).find(raw)?.groupValues?.get(1) ?: "OPEN"
            parsedMeta["ssid"] = ssid
            parsedMeta["security"] = security
            val isOpen = security.equals("nopass", ignoreCase = true) || security.isBlank()
            riskScore = if (isOpen) 45 else 20
            extraRedFlags.add(
                HeuristicRedFlag(
                    badge = "QR de Conexión Wi-Fi ($ssid)",
                    desc = if (isOpen) "Red Wi-Fi abierta sin cifrado. Riesgo de red gemela maliciosa (Evil Twin) para interceptar tráfico."
                    else "Conéctate únicamente a redes Wi-Fi confiables y evita usar banca en línea en redes públicas.",
                    severity = if (isOpen) "alta" else "media",
                    category = "general",
                    evidence = "SSID: $ssid ($security)"
                )
            )
            summary = "QR para conectar a la red Wi-Fi \"$ssid\" (seguridad: $security)."
        }
        // 6. URL / shortener (QRishing)
        else if (FULL_URL_RE.matches(raw) || BARE_URL_RE.matches(raw)) {
            payloadType = "url"
            payloadLabel = "Enlace Web Oculto en QR (QRishing Check)"
            urlAudit = EscudoHeuristicsEngine.analyzeUrl(raw, options)
            val urlInfo = urlAudit.iocs.urls.firstOrNull()
            val normUrl = urlInfo?.value ?: raw
            val hostName = urlInfo?.hostname ?: ""
            val isOff = urlInfo?.isOfficial ?: urlAudit.isOfficial
            parsedMeta["url"] = normUrl
            parsedMeta["hostname"] = hostName
            parsedMeta["isOfficial"] = isOff.toString()
            riskScore = urlAudit.score
            if (urlAudit.score >= 30) {
                riskScore = min(100, urlAudit.score + 15)
                extraRedFlags.add(
                    HeuristicRedFlag(
                        badge = "Alerta de QRishing (Enlace Sospechoso Oculto en QR)",
                        desc = "El código QR oculta el dominio no oficial \"${hostName.ifBlank { raw }}\". Los códigos QR en volantes, multas o correos ocultan la URL real para engañarte.",
                        severity = if (riskScore >= 65) "critica" else "alta",
                        category = "url_phishing",
                        evidence = normUrl
                    )
                )
            }
            summary = if (isOff) "El QR dirige al dominio oficial verificado: ${hostName.ifBlank { normUrl }}."
            else "El QR oculta el enlace: $normUrl"
        }
        // 7. Plain text fallback
        else {
            payloadType = "text"
            payloadLabel = "Texto Plano en Código QR"
            textAudit = EscudoHeuristicsEngine.analyzeText(raw, options)
            riskScore = textAudit.score
            summary = if (textAudit.score >= 30) "El texto contenido en el QR presenta patrones de riesgo."
            else "Texto plano extraído del código QR."
        }

        return QrAuditResult(
            payloadType = payloadType,
            payloadLabel = payloadLabel,
            rawPayload = raw,
            parsedMeta = parsedMeta,
            urlAudit = urlAudit,
            textAudit = textAudit,
            extraRedFlags = extraRedFlags,
            riskScore = riskScore.coerceIn(0, 100),
            summary = summary
        )
    }
}
