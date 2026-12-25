package com.example.domain

import java.net.URI
import java.nio.charset.Charset
import java.nio.charset.StandardCharsets
import java.text.Normalizer
import java.util.Base64
import java.util.Locale
import kotlin.math.min
import kotlin.math.roundToInt

data class EmlAddress(
    val raw: String = "",
    val displayName: String = "",
    val email: String = "",
    val domain: String = "",
    val regDomain: String = ""
)

data class EmlAuthResults(
    val spf: String = "unknown",
    val dkim: String = "unknown",
    val dmarc: String = "unknown",
    val evidence: String = ""
)

data class EmlSpoofingFlags(
    val displayNameSpoofing: Boolean = false,
    val spoofedBrand: String? = null,
    val spoofedCategory: String = "phishing_bancario",
    val fromIsFreeWebmail: Boolean = false,
    val fromVsReplyToMismatch: Boolean = false,
    val fromVsReturnPathMismatch: Boolean = false
)

data class EmlLink(
    val href: String,
    val text: String,
    val hrefDomain: String
)

data class EmlDisguisedLink(
    val visibleText: String,
    val claimedDomain: String,
    val actualUrl: String,
    val actualDomain: String
)

data class EmlAttachment(
    val filename: String,
    val ext: String,
    val contentType: String,
    val isDangerous: Boolean,
    val isDoubleExt: Boolean,
    val reason: String
)

data class EmlHeadersSummary(
    val from: String,
    val fromEmail: String,
    val fromDomain: String,
    val replyTo: String,
    val replyToEmail: String,
    val returnPath: String,
    val returnPathEmail: String,
    val to: String,
    val subject: String,
    val date: String,
    val receivedCount: Int
)

data class EmlAuditSummary(
    val headers: EmlHeadersSummary,
    val auth: EmlAuthResults,
    val spoofing: EmlSpoofingFlags,
    val disguisedLinks: List<EmlDisguisedLink>,
    val attachments: List<EmlAttachment>,
    val dangerousAttachments: List<EmlAttachment>,
    val linksCount: Int
)

data class ParsedEml(
    val from: EmlAddress,
    val replyTo: EmlAddress,
    val returnPath: EmlAddress,
    val to: String,
    val subject: String,
    val date: String,
    val receivedCount: Int,
    val auth: EmlAuthResults,
    val spoofing: EmlSpoofingFlags,
    val links: List<EmlLink>,
    val disguisedLinks: List<EmlDisguisedLink>,
    val attachments: List<EmlAttachment>,
    val dangerousAttachments: List<EmlAttachment>,
    val plainText: String,
    val combinedText: String
)

/**
 * EscudoEmlParser — Analizador RFC 2822 / MIME puro Kotlin JVM para correos .eml.
 * Paridad exacta con assets/js/escudo_eml_parser.js.
 */
object EscudoEmlParser {

    const val VERSION = "1.0.0"

    private val MULTI_PART_TLDS = setOf(
        "gob.mx", "com.mx", "org.mx", "net.mx", "edu.mx",
        "co.uk", "com.br", "com.ar", "com.co", "com.es", "org.es"
    )

    private val FREE_WEBMAIL_DOMAINS = setOf(
        "gmail.com", "googlemail.com", "hotmail.com", "outlook.com", "live.com", "live.com.mx",
        "yahoo.com", "yahoo.com.mx", "icloud.com", "me.com", "proton.me", "protonmail.com",
        "mail.com", "gmx.com", "yandex.com", "zoho.com", "aol.com", "msn.com", "terra.com.mx",
        "prodigy.net.mx"
    )

    private val DANGEROUS_EXTENSIONS = setOf(
        "apk", "zip", "rar", "7z", "tar", "gz", "exe", "msi", "scr", "bat", "cmd",
        "iso", "img", "vhd", "html", "htm", "shtml", "svg", "js", "jse", "mjs",
        "vbs", "vbe", "ps1", "psm1", "docm", "xlsm", "pptm", "dotm", "lnk", "hta",
        "jar", "wsf", "wsh", "reg", "pif", "cpl", "dll", "dmg", "pkg"
    )

    private val DOUBLE_EXT_BAIT = Regex(
        "\\.(?:pdf|docx?|xlsx?|pptx?|jpe?g|png|txt|csv|xml)\\.(?:exe|scr|zip|rar|7z|apk|bat|cmd|js|vbs|ps1|html?|svg|msi|iso|lnk|hta|docm|xlsm)$",
        RegexOption.IGNORE_CASE
    )

    private data class EmlBrand(
        val key: String,
        val name: String,
        val cat: String,
        val re: Regex,
        val domains: List<String>
    )

    private val BRAND_OFFICIAL_DOMAINS = listOf(
        EmlBrand("bbva", "BBVA México", "phishing_bancario", Regex("\\bbbva\\b|\\bbancomer\\b"), listOf("bbva.mx", "bbva.com", "bancomer.com")),
        EmlBrand("banamex", "Banamex / Citibanamex", "phishing_bancario", Regex("\\bciti?banamex\\b|\\bbanamex\\b"), listOf("banamex.com", "citibanamex.com", "citi.com")),
        EmlBrand("banorte", "Banorte", "phishing_bancario", Regex("\\bbanorte\\b"), listOf("banorte.com", "banorte.com.mx")),
        EmlBrand("santander", "Santander", "phishing_bancario", Regex("\\bsantander\\b"), listOf("santander.com.mx", "santander.com")),
        EmlBrand("hsbc", "HSBC", "phishing_bancario", Regex("\\bhsbc\\b"), listOf("hsbc.com.mx", "hsbc.com")),
        EmlBrand("scotiabank", "Scotiabank", "phishing_bancario", Regex("\\bscotiabank\\b"), listOf("scotiabank.com.mx", "scotiabank.com")),
        EmlBrand("bancoazteca", "Banco Azteca", "phishing_bancario", Regex("\\bbanco\\s*azteca\\b"), listOf("bancoazteca.com.mx")),
        EmlBrand("bancoppel", "BanCoppel", "phishing_bancario", Regex("\\bbancoppel\\b"), listOf("bancoppel.com", "coppel.com")),
        EmlBrand("nu", "Nu México", "phishing_bancario", Regex("\\bnu\\s+mexico\\b|\\bnubank\\b|\\bcuenta\\s+nu\\b"), listOf("nu.com.mx", "nubank.com.br")),
        EmlBrand("inbursa", "Inbursa", "phishing_bancario", Regex("\\binbursa\\b"), listOf("inbursa.com")),
        EmlBrand("amex", "American Express", "phishing_bancario", Regex("\\bamerican\\s+express\\b|\\bamex\\b"), listOf("americanexpress.com", "aexp.com")),
        EmlBrand("sat", "SAT", "gobierno_multas_apoyos", Regex("\\bsat\\b|\\bbuzon\\s+tributario\\b|\\bservicio\\s+de\\s+administracion\\s+tributaria\\b"), listOf("sat.gob.mx", "gob.mx")),
        EmlBrand("cfe", "CFE", "gobierno_multas_apoyos", Regex("\\bcfe\\b|\\bcomision\\s+federal\\s+de\\s+electricidad\\b"), listOf("cfe.mx", "cfe.gob.mx", "gob.mx")),
        EmlBrand("infonavit", "INFONAVIT", "gobierno_multas_apoyos", Regex("\\binfonavit\\b"), listOf("infonavit.org.mx", "gob.mx")),
        EmlBrand("imss", "IMSS", "gobierno_multas_apoyos", Regex("\\bimss\\b"), listOf("imss.gob.mx", "gob.mx")),
        EmlBrand("bienestar", "Secretaría de Bienestar", "gobierno_multas_apoyos", Regex("\\bbienestar\\b|\\bbeca\\s+rita\\s+cetina\\b"), listOf("gob.mx", "bienestar.gob.mx")),
        EmlBrand("condusef", "CONDUSEF", "gobierno_multas_apoyos", Regex("\\bcondusef\\b"), listOf("condusef.gob.mx", "gob.mx")),
        EmlBrand("banxico", "Banco de México", "gobierno_multas_apoyos", Regex("\\bbanxico\\b|\\bbanco\\s+de\\s+mexico\\b"), listOf("banxico.org.mx")),
        EmlBrand("sre", "SRE / Pasaportes", "gobierno_multas_apoyos", Regex("\\bsecretaria\\s+de\\s+relaciones\\s+exteriores\\b|\\bsre\\b"), listOf("sre.gob.mx", "gob.mx")),
        EmlBrand("correos", "Correos de México", "paqueteria_aduana", Regex("\\bcorreos\\s+de\\s+mexico\\b|\\bsepomex\\b"), listOf("correosdemexico.gob.mx", "gob.mx")),
        EmlBrand("estafeta", "Estafeta", "paqueteria_aduana", Regex("\\bestafeta\\b"), listOf("estafeta.com")),
        EmlBrand("dhl", "DHL", "paqueteria_aduana", Regex("\\bdhl\\b"), listOf("dhl.com", "dhl.com.mx")),
        EmlBrand("fedex", "FedEx", "paqueteria_aduana", Regex("\\bfedex\\b"), listOf("fedex.com")),
        EmlBrand("mercadolibre", "Mercado Libre / Pago", "compraventa_falsa", Regex("\\bmercado\\s*libre\\b|\\bmercado\\s*pago\\b"), listOf("mercadolibre.com.mx", "mercadolibre.com", "mercadopago.com.mx", "mercadopago.com")),
        EmlBrand("amazon", "Amazon", "suscripcion_streaming_falsa", Regex("\\bamazon\\b"), listOf("amazon.com.mx", "amazon.com")),
        EmlBrand("netflix", "Netflix", "suscripcion_streaming_falsa", Regex("\\bnetflix\\b"), listOf("netflix.com")),
        EmlBrand("paypal", "PayPal", "suscripcion_streaming_falsa", Regex("\\bpaypal\\b"), listOf("paypal.com", "paypal.com.mx")),
        EmlBrand("apple", "Apple / iCloud", "suscripcion_streaming_falsa", Regex("\\bapple\\b|\\bicloud\\b"), listOf("apple.com", "icloud.com")),
        EmlBrand("telcel", "Telcel", "suscripcion_streaming_falsa", Regex("\\btelcel\\b"), listOf("telcel.com"))
    )

    private val COMBINING_MARKS_RE = Regex("[\\u0300-\\u036f]+")
    private val WS_RE = Regex("\\s+")
    private val IPV4_RE = Regex("^\\d{1,3}(?:\\.\\d{1,3}){3}$")
    private val HAS_SCHEME_RE = Regex("^[a-z][a-z0-9+.\\-]*://", RegexOption.IGNORE_CASE)
    private val FALLBACK_HOST_RE = Regex("^(?:[a-z][a-z0-9+.\\-]*://)?([^/?#:]+)", RegexOption.IGNORE_CASE)
    private val NON_BASE64_RE = Regex("[^A-Za-z0-9+/=]")
    private val QP_SOFT_BREAK_RE = Regex("=\\r?\\n")
    private val HEX_PAIR_RE = Regex("^[0-9a-fA-F]{2}$")
    private val RFC2047_GAP_RE = Regex("(\\?=)\\s+(=\\?)")
    private val RFC2047_WORD_RE = Regex("=\\?([^?]+)\\?([bBqQ])\\?([^?]*)\\?=")
    private val HTML_NBSP_RE = Regex("&nbsp;", RegexOption.IGNORE_CASE)
    private val HTML_AMP_RE = Regex("&amp;", RegexOption.IGNORE_CASE)
    private val HTML_LT_RE = Regex("&lt;", RegexOption.IGNORE_CASE)
    private val HTML_GT_RE = Regex("&gt;", RegexOption.IGNORE_CASE)
    private val HTML_QUOT_RE = Regex("&quot;", RegexOption.IGNORE_CASE)
    private val HTML_APOS_RE = Regex("&#39;|&apos;", RegexOption.IGNORE_CASE)
    private val HTML_DEC_ENTITY_RE = Regex("&#(\\d+);")
    private val HTML_HEX_ENTITY_RE = Regex("&#x([0-9a-f]+);", RegexOption.IGNORE_CASE)
    private val HTML_STYLE_RE = Regex("<style[\\s\\S]*?</style>", RegexOption.IGNORE_CASE)
    private val HTML_SCRIPT_RE = Regex("<script[\\s\\S]*?</script>", RegexOption.IGNORE_CASE)
    private val HTML_COMMENT_RE = Regex("<!--[\\s\\S]*?-->")
    private val HTML_BLOCK_TAG_RE = Regex("<\\s*(?:br|/p|/div|/tr|/li|/h[1-6])\\s*/?>", RegexOption.IGNORE_CASE)
    private val HTML_TAG_RE = Regex("<[^>]+>")
    private val HORIZ_WS_RE = Regex("[ \\t]+")
    private val MULTI_NEWLINE_RE = Regex("\\n\\s*\\n+")
    private val CRLF_OR_LF_RE = Regex("\\r?\\n")
    private val ANGLE_ADDR_RE = Regex("^(.*?)<\\s*([^>\\s]+@[^>\\s]+)\\s*>")
    private val BARE_EMAIL_RE = Regex("([a-zA-Z0-9._%+\\-]+@[a-zA-Z0-9.\\-]+\\.[a-zA-Z]{2,})")
    private val STRIP_ANGLE_QUOTES_RE = Regex("[<>\"]")
    private val ANCHOR_RE = Regex("<a\\b[^>]*\\bhref\\s*=\\s*(?:\"([^\"]*)\"|'([^']*)'|([^\\s>]+))[^>]*>([\\s\\S]*?)</a>", RegexOption.IGNORE_CASE)
    private val VIS_DOMAIN_RE = Regex("(?:https?://|www\\.)?[a-z0-9][a-z0-9\\-]*(?:\\.[a-z0-9\\-]+)+", RegexOption.IGNORE_CASE)
    private val LOOKS_LIKE_DOMAIN_RE = Regex("\\.(?:mx|com|org|net|gob|edu|info|xyz|top|site|vip|app|io|ly|co|me|cc|lat|shop|online|link|click|club|store|life|live|tech|pro|es|us|br|ar)\\b", RegexOption.IGNORE_CASE)
    private val NON_HTTP_SCHEME_RE = Regex("^(?:mailto:|tel:|#|javascript:)", RegexOption.IGNORE_CASE)
    private val RECV_SPF_SPLIT_RE = Regex("[\\s(]")
    private val FILE_EXT_RE = Regex("\\.([a-z0-9]{1,8})$", RegexOption.IGNORE_CASE)
    private val RISKY_MIME_RE = Regex("application/(?:vnd\\.android\\.package-archive|x-msdownload|x-sh|x-zip-compressed|zip|x-rar-compressed|x-7z-compressed|javascript|x-iso9660-image)|text/html|image/svg\\+xml")
    private val ATTACHMENT_DISP_RE = Regex("\\battachment\\b", RegexOption.IGNORE_CASE)
    private val HTML_FALLBACK_RE = Regex("<(?:html|body|div|table|a\\b|p\\b)[^>]*>", RegexOption.IGNORE_CASE)

    private fun buildHeaderParamRegex(paramName: String): Regex =
        Regex("(?:^|;)\\s*${Regex.escape(paramName)}\\s*=\\s*(?:\"([^\"]*)\"|'([^']*)'|([^;\\s]+))", RegexOption.IGNORE_CASE)

    private val HEADER_PARAM_REGEXES: Map<String, Regex> = mapOf(
        "charset" to buildHeaderParamRegex("charset"),
        "boundary" to buildHeaderParamRegex("boundary"),
        "filename" to buildHeaderParamRegex("filename"),
        "name" to buildHeaderParamRegex("name")
    )

    private fun buildAuthStatusRegex(token: String): Regex =
        Regex("\\b$token\\s*=\\s*(pass|fail|softfail|permerror|temperror|neutral|none|bestguesspass)\\b", RegexOption.IGNORE_CASE)

    private val AUTH_STATUS_REGEXES: Map<String, Regex> = mapOf(
        "spf" to buildAuthStatusRegex("spf"),
        "dkim" to buildAuthStatusRegex("dkim"),
        "dmarc" to buildAuthStatusRegex("dmarc")
    )

    private fun normalizeBasic(str: String): String {
        return Normalizer.normalize(str.lowercase(Locale.ROOT), Normalizer.Form.NFD)
            .replace(COMBINING_MARKS_RE, "")
            .replace(WS_RE, " ")
            .trim()
    }

    private fun getRegDomain(hostname: String): String {
        val clean = hostname.lowercase(Locale.ROOT).trim().trimEnd('.')
        if (clean.isEmpty()) return ""
        if (IPV4_RE.matches(clean)) return clean
        val parts = clean.split('.').filter { it.isNotEmpty() }
        if (parts.size <= 2) return parts.joinToString(".")
        val lastTwo = parts.takeLast(2).joinToString(".")
        return if (lastTwo in MULTI_PART_TLDS && parts.size >= 3) {
            parts.takeLast(3).joinToString(".")
        } else lastTwo
    }

    private fun extractHostname(urlStr: String): String {
        val raw = urlStr.trim()
        if (raw.isEmpty()) return ""
        val withProto = if (HAS_SCHEME_RE.containsMatchIn(raw)) raw else "http://$raw"
        return runCatching { URI(withProto).host?.lowercase(Locale.ROOT)?.removePrefix("www.") }.getOrNull()
            ?: FALLBACK_HOST_RE
                .find(raw)?.groupValues?.getOrNull(1)?.lowercase(Locale.ROOT)?.removePrefix("www.")
            ?: ""
    }

    private fun resolveCharset(charset: String?): Charset {
        val csRaw = (charset ?: "utf-8").trim().lowercase(Locale.ROOT).replace("'", "").replace("\"", "")
        return when (csRaw) {
            "iso-8859-1", "latin1", "latin-1" -> StandardCharsets.ISO_8859_1
            "windows-1252", "cp1252" -> runCatching { Charset.forName("windows-1252") }.getOrDefault(StandardCharsets.ISO_8859_1)
            "us-ascii", "ascii" -> StandardCharsets.UTF_8
            else -> runCatching { Charset.forName(csRaw) }.getOrDefault(StandardCharsets.UTF_8)
        }
    }

    fun decodeBase64Text(str: String, charset: String? = "utf-8"): String {
        val clean = str.replace(NON_BASE64_RE, "")
        if (clean.isEmpty()) return ""
        val bytes = runCatching { Base64.getMimeDecoder().decode(clean) }.getOrDefault(ByteArray(0))
        return String(bytes, resolveCharset(charset))
    }

    fun decodeQuotedPrintable(str: String, charset: String? = "utf-8"): String {
        val unfolded = str.replace(QP_SOFT_BREAK_RE, "")
        val out = ArrayList<Byte>(unfolded.length)
        var i = 0
        while (i < unfolded.length) {
            val ch = unfolded[i]
            if (ch == '=' && i + 2 < unfolded.length) {
                val hex = unfolded.substring(i + 1, i + 3)
                if (HEX_PAIR_RE.matches(hex)) {
                    out.add(hex.toInt(16).toByte())
                    i += 3
                    continue
                }
            }
            if (ch.code < 128) {
                out.add(ch.code.toByte())
            } else {
                val utf8Bytes = ch.toString().toByteArray(StandardCharsets.UTF_8)
                utf8Bytes.forEach { out.add(it) }
            }
            i++
        }
        return String(out.toByteArray(), resolveCharset(charset))
    }

    fun decodeRfc2047(str: String): String {
        val collapsed = str.replace(RFC2047_GAP_RE, "$1$2")
        return RFC2047_WORD_RE.replace(collapsed) { m ->
            val charset = m.groupValues[1]
            val enc = m.groupValues[2].uppercase(Locale.ROOT)
            val text = m.groupValues[3]
            runCatching {
                if (enc == "B") decodeBase64Text(text, charset)
                else decodeQuotedPrintable(text.replace('_', ' '), charset)
            }.getOrDefault(text)
        }
    }

    private fun decodeHtmlEntities(str: String): String {
        var s = str
            .replace(HTML_NBSP_RE, " ")
            .replace(HTML_AMP_RE, "&")
            .replace(HTML_LT_RE, "<")
            .replace(HTML_GT_RE, ">")
            .replace(HTML_QUOT_RE, "\"")
            .replace(HTML_APOS_RE, "'")
        s = HTML_DEC_ENTITY_RE.replace(s) { m ->
            val code = m.groupValues[1].toIntOrNull() ?: -1
            if (code in 0..0x10ffff) String(Character.toChars(code)) else " "
        }
        s = HTML_HEX_ENTITY_RE.replace(s) { m ->
            val code = m.groupValues[1].toIntOrNull(16) ?: -1
            if (code in 0..0x10ffff) String(Character.toChars(code)) else " "
        }
        return s
    }

    private fun stripHtmlToText(html: String): String {
        val stripped = html
            .replace(HTML_STYLE_RE, " ")
            .replace(HTML_SCRIPT_RE, " ")
            .replace(HTML_COMMENT_RE, " ")
            .replace(HTML_BLOCK_TAG_RE, "\n")
            .replace(HTML_TAG_RE, " ")
        return decodeHtmlEntities(stripped)
            .replace(HORIZ_WS_RE, " ")
            .replace(MULTI_NEWLINE_RE, "\n\n")
            .trim()
    }

    private fun parseHeaderBlock(rawHeaders: String): Map<String, List<String>> {
        val lines = rawHeaders.split(CRLF_OR_LF_RE)
        val unfolded = mutableListOf<String>()
        for (line in lines) {
            if (line.startsWith(" ") || line.startsWith("\t")) {
                if (unfolded.isNotEmpty()) {
                    unfolded[unfolded.lastIndex] = "${unfolded.last()} ${line.trim()}"
                }
            } else if (line.isNotBlank()) {
                unfolded.add(line)
            }
        }
        val map = mutableMapOf<String, MutableList<String>>()
        for (entry in unfolded) {
            val idx = entry.indexOf(':')
            if (idx <= 0) continue
            val name = entry.substring(0, idx).trim().lowercase(Locale.ROOT)
            val value = entry.substring(idx + 1).trim()
            map.getOrPut(name) { mutableListOf() }.add(value)
        }
        return map
    }

    private fun getHeaderParam(headerVal: String, paramName: String): String {
        val re = HEADER_PARAM_REGEXES[paramName.lowercase(Locale.ROOT)] ?: buildHeaderParamRegex(paramName)
        val m = re.find(headerVal) ?: return ""
        val raw = when {
            m.groups[1] != null -> m.groupValues[1]
            m.groups[2] != null -> m.groupValues[2]
            else -> m.groupValues[3]
        }
        return decodeRfc2047(raw.trim())
    }

    fun parseAddressHeader(raw: String?): EmlAddress {
        val decoded = decodeRfc2047((raw ?: "").trim())
        if (decoded.isEmpty()) return EmlAddress()
        val angleMatch = ANGLE_ADDR_RE.find(decoded)
        val displayName: String
        val email: String
        if (angleMatch != null) {
            displayName = angleMatch.groupValues[1].trim().trim('"', '\'').trim()
            email = angleMatch.groupValues[2].trim().lowercase(Locale.ROOT)
        } else {
            val bareEmail = BARE_EMAIL_RE.find(decoded)
            email = bareEmail?.groupValues?.get(1)?.lowercase(Locale.ROOT) ?: ""
            displayName = if (email.isNotEmpty()) {
                decoded.replace(email, "", ignoreCase = true).replace(STRIP_ANGLE_QUOTES_RE, "").trim()
            } else decoded
        }
        val domain = if (email.contains('@')) email.substringAfter('@').lowercase(Locale.ROOT) else ""
        return EmlAddress(decoded, displayName, email, domain, getRegDomain(domain))
    }

    fun extractLinksFromHtml(html: String): Pair<List<EmlLink>, List<EmlDisguisedLink>> {
        val links = mutableListOf<EmlLink>()
        val disguisedLinks = mutableListOf<EmlDisguisedLink>()
        val seen = mutableSetOf<String>()

        for (m in ANCHOR_RE.findAll(html)) {
            val rawHref = when {
                m.groups[1] != null -> m.groupValues[1]
                m.groups[2] != null -> m.groupValues[2]
                else -> m.groupValues[3]
            }
            val href = decodeHtmlEntities(rawHref.trim())
            if (href.isEmpty() || NON_HTTP_SCHEME_RE.containsMatchIn(href)) continue
            val visibleText = stripHtmlToText(m.groupValues[4]).replace(WS_RE, " ").trim()
            val hrefReg = getRegDomain(extractHostname(href))
            if (seen.add("$href|$visibleText")) {
                links.add(EmlLink(href, visibleText, hrefReg))
            }
            val visMatch = VIS_DOMAIN_RE.find(visibleText)
            if (visMatch != null && LOOKS_LIKE_DOMAIN_RE.containsMatchIn(visMatch.value)) {
                val textReg = getRegDomain(extractHostname(visMatch.value))
                if (textReg.isNotEmpty() && hrefReg.isNotEmpty() && textReg != hrefReg) {
                    disguisedLinks.add(
                        EmlDisguisedLink(
                            visibleText = visibleText.take(120),
                            claimedDomain = textReg,
                            actualUrl = href.take(240),
                            actualDomain = hrefReg
                        )
                    )
                }
            }
        }
        return links to disguisedLinks
    }

    fun parseAuthResults(headers: Map<String, List<String>>): EmlAuthResults {
        val authLines = (headers["authentication-results"] ?: emptyList()) + (headers["arc-authentication-results"] ?: emptyList())
        val recvSpfLines = headers["received-spf"] ?: emptyList()
        val combinedAuth = authLines.joinToString(" ; ")

        fun pickStatus(token: String): String {
            val re = AUTH_STATUS_REGEXES[token] ?: buildAuthStatusRegex(token)
            val m = re.find(combinedAuth) ?: return "unknown"
            return when (val v = m.groupValues[1].lowercase(Locale.ROOT)) {
                "bestguesspass" -> "pass"
                "permerror", "temperror" -> "fail"
                else -> v
            }
        }

        var spf = pickStatus("spf")
        if (spf == "unknown" && recvSpfLines.isNotEmpty()) {
            val firstWord = recvSpfLines[0].trim().split(RECV_SPF_SPLIT_RE).firstOrNull()?.lowercase(Locale.ROOT) ?: ""
            if (firstWord in setOf("pass", "fail", "softfail", "neutral", "none", "permerror", "temperror")) {
                spf = if (firstWord == "permerror" || firstWord == "temperror") "fail" else firstWord
            }
        }
        val dkim = pickStatus("dkim")
        val dmarc = pickStatus("dmarc")
        val evidence = combinedAuth.take(320).ifEmpty { recvSpfLines.firstOrNull()?.take(240) ?: "" }
        return EmlAuthResults(spf, dkim, dmarc, evidence)
    }

    fun classifyAttachment(filename: String?, contentType: String?): EmlAttachment {
        val cleanName = decodeRfc2047((filename ?: "adjunto").trim())
        val ext = FILE_EXT_RE.find(cleanName)?.groupValues?.get(1)?.lowercase(Locale.ROOT) ?: ""
        val isDoubleExt = DOUBLE_EXT_BAIT.containsMatchIn(cleanName)
        val ctLow = (contentType ?: "").lowercase(Locale.ROOT)
        val isRiskyMime = RISKY_MIME_RE.containsMatchIn(ctLow)
        val isDangerous = isDoubleExt || ext in DANGEROUS_EXTENSIONS || isRiskyMime
        val reason = when {
            isDoubleExt -> "Doble extensión engañosa (técnica de evasión de malware)"
            ext == "apk" -> "Instalador Android (.apk) — alto riesgo de troyano bancario"
            ext in setOf("exe", "msi", "scr", "bat", "cmd", "vbs", "ps1", "js", "jse", "lnk", "hta") -> "Ejecutable/script peligroso (.$ext)"
            ext in setOf("zip", "rar", "7z", "iso", "img", "vhd") -> "Archivo comprimido/imagen (.$ext) frecuente para ocultar malware"
            ext in setOf("html", "htm", "shtml", "svg") -> "Documento activo (.$ext) usado para formularios de phishing offline"
            ext in setOf("docm", "xlsm", "pptm", "dotm") -> "Documento Office con macros (.$ext)"
            isRiskyMime -> "Tipo MIME riesgoso ($ctLow)"
            else -> "Archivo documental estándar"
        }
        return EmlAttachment(cleanName, ext, ctLow.ifEmpty { "application/octet-stream" }, isDangerous, isDoubleExt, reason)
    }

    private fun decodeBodyContent(rawBody: String, transferEnc: String, charset: String): String {
        return when (transferEnc.trim().lowercase(Locale.ROOT)) {
            "base64" -> decodeBase64Text(rawBody, charset)
            "quoted-printable" -> decodeQuotedPrintable(rawBody, charset)
            else -> rawBody
        }
    }

    private class MimeAccumulator {
        val plainParts = mutableListOf<String>()
        val htmlParts = mutableListOf<String>()
        val attachments = mutableListOf<EmlAttachment>()
    }

    private fun parseMimePart(rawPart: String, depth: Int, acc: MimeAccumulator) {
        if (depth > 6) return
        val normalized = rawPart.replace("\r\n", "\n")
        val sepIdx = normalized.indexOf("\n\n")
        if (sepIdx < 0) {
            if (normalized.isNotBlank()) acc.plainParts.add(normalized.trim())
            return
        }
        val headerRaw = normalized.substring(0, sepIdx)
        val bodyRaw = normalized.substring(sepIdx + 2)
        val headers = parseHeaderBlock(headerRaw)
        val ctHeader = headers["content-type"]?.firstOrNull() ?: "text/plain; charset=utf-8"
        val cdHeader = headers["content-disposition"]?.firstOrNull() ?: ""
        val cteHeader = headers["content-transfer-encoding"]?.firstOrNull() ?: ""
        val mimeType = ctHeader.substringBefore(';').trim().lowercase(Locale.ROOT)
        val charset = getHeaderParam(ctHeader, "charset").ifEmpty { "utf-8" }
        val boundary = getHeaderParam(ctHeader, "boundary")

        val dispFilename = getHeaderParam(cdHeader, "filename").ifEmpty { getHeaderParam(ctHeader, "name") }
        val isAttachment = ATTACHMENT_DISP_RE.containsMatchIn(cdHeader) ||
            (dispFilename.isNotEmpty() && !mimeType.startsWith("multipart/"))

        if (mimeType.startsWith("multipart/") && boundary.isNotEmpty()) {
            val marker = "--$boundary"
            val segments = bodyRaw.split(marker)
            for (i in 1 until segments.size) {
                val seg = segments[i]
                if (seg.startsWith("--")) break
                val trimmed = seg.removePrefix("\n").removeSuffix("\n")
                if (trimmed.isNotEmpty()) parseMimePart(trimmed, depth + 1, acc)
            }
            return
        }

        if (isAttachment) {
            val fname = dispFilename.ifEmpty { "adjunto_${acc.attachments.size + 1}" }
            acc.attachments.add(classifyAttachment(fname, mimeType))
            return
        }

        when (mimeType) {
            "text/plain" -> acc.plainParts.add(decodeBodyContent(bodyRaw, cteHeader, charset))
            "text/html" -> acc.htmlParts.add(decodeBodyContent(bodyRaw, cteHeader, charset))
        }
    }

    private fun detectDisplayNameSpoof(fromAddr: EmlAddress): Triple<Boolean, String?, String> {
        if (fromAddr.displayName.isEmpty() || fromAddr.regDomain.isEmpty()) {
            return Triple(false, null, "phishing_bancario")
        }
        val normName = normalizeBasic(fromAddr.displayName)
        for (brand in BRAND_OFFICIAL_DOMAINS) {
            if (!brand.re.containsMatchIn(normName)) continue
            val isOfficial = brand.domains.any { d -> fromAddr.domain == d || fromAddr.domain.endsWith(".$d") }
            return if (!isOfficial) Triple(true, brand.name, brand.cat)
            else Triple(false, brand.name, brand.cat)
        }
        return Triple(false, null, "phishing_bancario")
    }

    fun parseEml(rawEml: String?): ParsedEml {
        val raw = (rawEml ?: "").removePrefix("\uFEFF")
        val normalized = raw.replace("\r\n", "\n")
        val sepIdx = normalized.indexOf("\n\n")
        val rawHeaders = if (sepIdx >= 0) normalized.substring(0, sepIdx) else normalized
        val rawBody = if (sepIdx >= 0) normalized.substring(sepIdx + 2) else ""

        val headers = parseHeaderBlock(rawHeaders)
        val from = parseAddressHeader(headers["from"]?.firstOrNull())
        val replyTo = parseAddressHeader(headers["reply-to"]?.firstOrNull())
        val returnPath = parseAddressHeader(headers["return-path"]?.firstOrNull())
        val to = decodeRfc2047(headers["to"]?.firstOrNull() ?: "")
        val subject = decodeRfc2047(headers["subject"]?.firstOrNull() ?: "")
        val date = headers["date"]?.firstOrNull() ?: ""
        val receivedCount = headers["received"]?.size ?: 0

        val auth = parseAuthResults(headers)
        val acc = MimeAccumulator()
        parseMimePart(raw, 0, acc)

        if (acc.plainParts.isEmpty() && acc.htmlParts.isEmpty() && rawBody.isNotBlank()) {
            if (HTML_FALLBACK_RE.containsMatchIn(rawBody)) {
                acc.htmlParts.add(rawBody)
            } else {
                acc.plainParts.add(rawBody)
            }
        }

        val htmlJoined = acc.htmlParts.joinToString("\n")
        val (links, disguisedLinks) = extractLinksFromHtml(htmlJoined)
        val plainFromText = acc.plainParts.joinToString("\n\n").trim()
        val plainFromHtml = stripHtmlToText(htmlJoined)
        val combinedText = listOf(
            plainFromText,
            plainFromHtml.takeIf { it.isNotEmpty() && it != plainFromText } ?: ""
        ).filter { it.isNotEmpty() }.joinToString("\n\n").trim()

        val fromVsReplyToMismatch = from.regDomain.isNotEmpty() && replyTo.regDomain.isNotEmpty() && from.regDomain != replyTo.regDomain
        val fromVsReturnPathMismatch = from.regDomain.isNotEmpty() && returnPath.regDomain.isNotEmpty() &&
            from.regDomain != returnPath.regDomain && !returnPath.domain.endsWith(".${from.regDomain}")
        val (spoofed, spoofedBrand, spoofedCategory) = detectDisplayNameSpoof(from)
        val dangerousAttachments = acc.attachments.filter { it.isDangerous }

        return ParsedEml(
            from = from,
            replyTo = replyTo,
            returnPath = returnPath,
            to = to,
            subject = subject,
            date = date,
            receivedCount = receivedCount,
            auth = auth,
            spoofing = EmlSpoofingFlags(
                displayNameSpoofing = spoofed,
                spoofedBrand = if (spoofed) spoofedBrand else null,
                spoofedCategory = spoofedCategory,
                fromIsFreeWebmail = from.domain in FREE_WEBMAIL_DOMAINS,
                fromVsReplyToMismatch = fromVsReplyToMismatch,
                fromVsReturnPathMismatch = fromVsReturnPathMismatch
            ),
            links = links,
            disguisedLinks = disguisedLinks,
            attachments = acc.attachments,
            dangerousAttachments = dangerousAttachments,
            plainText = plainFromText.ifEmpty { plainFromHtml },
            combinedText = combinedText
        )
    }

    fun analyzeEml(rawEml: String?, options: HeuristicOptions = HeuristicOptions()): HeuristicAnalysisResult {
        val parsed = parseEml(rawEml)
        val headerFlags = mutableListOf<HeuristicRedFlag>()
        var headerScore = 0
        var headerCategory = "general"

        fun addHeaderFlag(pts: Int, cat: String, badge: String, desc: String, severity: String, evidence: String = "") {
            headerScore += pts
            if (headerCategory == "general" && cat.isNotEmpty() && cat != "general") headerCategory = cat
            headerFlags.add(HeuristicRedFlag(badge, desc, severity, cat, evidence))
        }

        if (parsed.auth.dmarc == "fail") {
            addHeaderFlag(30, "phishing_bancario", "DMARC Falló — Dominio Remitente No Autenticado", "La política DMARC del dominio oficial rechazó este correo, señal fuerte de suplantación.", "critica", "dmarc=fail (${parsed.from.domain.ifEmpty { "desconocido" }})")
        }
        when (parsed.auth.spf) {
            "fail" -> addHeaderFlag(25, "phishing_bancario", "SPF Falló — Servidor de Envío No Autorizado", "El servidor que envió el correo no tiene permiso para remitir en nombre del dominio declarado.", "critica", "spf=fail")
            "softfail" -> addHeaderFlag(15, "phishing_bancario", "SPF Softfail — Remitente Sospechoso", "La verificación SPF arrojó advertencia (~all); el servidor emisor no está plenamente autorizado.", "alta", "spf=softfail")
        }
        if (parsed.auth.dkim == "fail") {
            addHeaderFlag(25, "phishing_bancario", "DKIM Falló — Firma Digital Inválida o Alterada", "La firma criptográfica DKIM no coincide; el contenido o los encabezados pudieron haber sido manipulados.", "critica", "dkim=fail")
        }
        if (parsed.spoofing.displayNameSpoofing) {
            addHeaderFlag(
                40,
                parsed.spoofing.spoofedCategory,
                "Suplantación de Nombre Visible (${parsed.spoofing.spoofedBrand})",
                "El correo se muestra como \"${parsed.from.displayName}\", pero la dirección real pertenece al dominio externo \"${parsed.from.domain}\".",
                "critica",
                parsed.from.raw
            )
        }
        if (parsed.spoofing.fromVsReplyToMismatch) {
            addHeaderFlag(
                25,
                "phishing_bancario",
                "Discrepancia de Dominio: From vs. Reply-To",
                "Si respondes, tu correo irá a \"${parsed.replyTo.email}\" en lugar de \"${parsed.from.domain}\".",
                "alta",
                "Reply-To: ${parsed.replyTo.email}"
            )
        }
        if (parsed.spoofing.fromVsReturnPathMismatch) {
            addHeaderFlag(
                15,
                "phishing_bancario",
                "Discrepancia de Ruta: From vs. Return-Path",
                "El dominio de retorno técnico (\"${parsed.returnPath.domain}\") no coincide con el remitente visible (\"${parsed.from.domain}\").",
                "media",
                "Return-Path: ${parsed.returnPath.email}"
            )
        }
        if (parsed.disguisedLinks.isNotEmpty()) {
            val dl = parsed.disguisedLinks[0]
            addHeaderFlag(
                45,
                "url_phishing",
                "Enlace HTML Disfrazado (${dl.claimedDomain} → ${dl.actualDomain})",
                "El texto visible aparenta llevar a \"${dl.claimedDomain}\", pero el enlace oculto redirige realmente a \"${dl.actualDomain}\".",
                "critica",
                "${dl.visibleText} -> ${dl.actualUrl}"
            )
        }
        parsed.dangerousAttachments.take(3).forEach { att ->
            val pts = if (att.isDoubleExt || att.ext in setOf("apk", "exe", "msi", "scr", "bat", "cmd", "vbs", "ps1", "js", "lnk", "hta")) 55 else 45
            addHeaderFlag(
                pts,
                "malware_apk_factura",
                "Adjunto Peligroso Detectado (${att.filename})",
                att.reason,
                "critica",
                "${att.filename} (${att.contentType})"
            )
        }

        val uniqueHrefs = parsed.links.map { it.href }.distinct().take(12)
        val analysisCorpus = listOf(parsed.subject, parsed.combinedText, uniqueHrefs.joinToString(" "))
            .filter { it.isNotBlank() }.joinToString("\n\n")

        val textEval = if (analysisCorpus.isNotBlank()) {
            EscudoHeuristicsEngine.analyzeText(analysisCorpus, options)
        } else {
            EscudoHeuristicsEngine.finalizeResult(
                score = 0,
                riskLevel = "sin_indicios",
                dominantCategory = "general",
                verdictTitle = "Correo Analizado",
                verdictSummary = "",
                legalBasis = "Art. 386 Código Penal Federal (Fraude); LFPDPPP.",
                tipologia = "Análisis de Correo .eml",
                accionInmediata = "Verificar remitente"
            )
        }

        val extraUrlIocs = mutableListOf<UrlIoc>()
        for (href in uniqueHrefs) {
            val alreadyIn = textEval.iocs.urls.any { it.value == href || (it.hostname.isNotEmpty() && href.contains(it.hostname)) }
            if (!alreadyIn) {
                val uRes = EscudoHeuristicsEngine.analyzeUrl(href, options)
                val uInfo = uRes.iocs.urls.firstOrNull()
                val uHost = uInfo?.hostname ?: extractHostname(href)
                val uReg = uInfo?.regDomain ?: getRegDomain(uHost)
                extraUrlIocs.add(
                    UrlIoc(
                        value = uInfo?.value ?: href,
                        hostname = uHost,
                        regDomain = uReg,
                        isOfficial = uInfo?.isOfficial ?: uRes.isOfficial,
                        isSuspicious = uRes.score >= 30,
                        score = uRes.score
                    )
                )
                if (uRes.score >= 45) {
                    addHeaderFlag(25, "url_phishing", "Enlace Oculto de Riesgo en HTML", "Se encontró un hipervínculo oculto sospechoso ($uHost).", "alta", href)
                }
            }
        }

        val mergedEmails = textEval.iocs.emails.toMutableList()
        fun pushEmail(addr: EmlAddress) {
            if (addr.email.isNotEmpty() && mergedEmails.none { it.value == addr.email }) {
                mergedEmails.add(EmailIoc(addr.email, addr.domain, addr.domain in FREE_WEBMAIL_DOMAINS))
            }
        }
        pushEmail(parsed.from)
        pushEmail(parsed.replyTo)

        val mergedIocs = textEval.iocs.copy(
            urls = textEval.iocs.urls + extraUrlIocs,
            emails = mergedEmails
        )

        val authAllPass = parsed.auth.spf == "pass" && parsed.auth.dkim == "pass" && parsed.auth.dmarc == "pass"
        val noHeaderIssues = headerFlags.isEmpty() && !parsed.spoofing.displayNameSpoofing &&
            !parsed.spoofing.fromVsReplyToMismatch && !parsed.spoofing.fromVsReturnPathMismatch &&
            parsed.disguisedLinks.isEmpty() && parsed.dangerousAttachments.isEmpty()

        val finalScore = when {
            noHeaderIssues && authAllPass && textEval.score <= 15 -> min(textEval.score, 10)
            noHeaderIssues && textEval.score <= 15 -> textEval.score
            textEval.score == 0 && headerScore > 0 -> min(100, headerScore)
            else -> min(
                100,
                maxOf(textEval.score, headerScore) +
                    if (textEval.score >= 30 && headerScore >= 20) min(25, (headerScore * 0.4).roundToInt()) else 0
            )
        }

        val dominantCategory = when {
            parsed.dangerousAttachments.isNotEmpty() -> "malware_apk_factura"
            parsed.spoofing.displayNameSpoofing -> parsed.spoofing.spoofedCategory
            textEval.dominantCategory.isNotEmpty() && textEval.dominantCategory != "general" -> textEval.dominantCategory
            else -> headerCategory
        }

        val riskLevel = when {
            finalScore >= 65 -> "critico"
            finalScore >= 30 -> "moderado"
            finalScore >= 15 -> "precaucion"
            noHeaderIssues && (authAllPass || textEval.riskLevel == "bajo") -> "bajo"
            else -> "sin_indicios"
        }

        val verdictTitle = when {
            finalScore >= 65 && parsed.dangerousAttachments.isNotEmpty() -> "¡Correo Malicioso con Adjunto Peligroso / Malware!"
            finalScore >= 65 && parsed.disguisedLinks.isNotEmpty() -> "¡Phishing por Correo con Enlaces HTML Disfrazados!"
            finalScore >= 65 && parsed.spoofing.displayNameSpoofing -> "¡Suplantación de Correo (${parsed.spoofing.spoofedBrand})!"
            finalScore >= 65 -> "¡Correo Electrónico de Alto Riesgo / Probable Phishing!"
            finalScore >= 30 -> "Correo Sospechoso — Verifica Encabezados y Remitente"
            riskLevel == "bajo" -> "Correo Autenticado sin Indicios de Phishing"
            else -> textEval.verdictTitle
        }

        val summaryParts = mutableListOf<String>()
        if (parsed.from.email.isNotEmpty()) summaryParts.add("Remitente real: ${parsed.from.email}.")
        summaryParts.add("SPF: ${parsed.auth.spf.uppercase(Locale.ROOT)} · DKIM: ${parsed.auth.dkim.uppercase(Locale.ROOT)} · DMARC: ${parsed.auth.dmarc.uppercase(Locale.ROOT)}.")
        if (parsed.disguisedLinks.isNotEmpty()) summaryParts.add("${parsed.disguisedLinks.size} enlace(s) HTML disfrazado(s).")
        if (parsed.dangerousAttachments.isNotEmpty()) summaryParts.add("${parsed.dangerousAttachments.size} adjunto(s) peligroso(s).")

        val entidadFinal = if (parsed.spoofing.spoofedBrand != null && (textEval.entidad == "Sin entidad identificada" || textEval.entidad.isBlank())) {
            parsed.spoofing.spoofedBrand
        } else textEval.entidad

        val tipologiaFinal = when {
            parsed.dangerousAttachments.isNotEmpty() -> "Malware / Factura o Adjunto Peligroso (.eml)"
            finalScore >= 30 && headerFlags.isNotEmpty() -> "Phishing por Correo (.eml) · ${textEval.tipologia}"
            else -> textEval.tipologia
        }

        val emlAudit = EmlAuditSummary(
            headers = EmlHeadersSummary(
                from = parsed.from.raw,
                fromEmail = parsed.from.email,
                fromDomain = parsed.from.domain,
                replyTo = parsed.replyTo.raw,
                replyToEmail = parsed.replyTo.email,
                returnPath = parsed.returnPath.raw,
                returnPathEmail = parsed.returnPath.email,
                to = parsed.to,
                subject = parsed.subject,
                date = parsed.date,
                receivedCount = parsed.receivedCount
            ),
            auth = parsed.auth,
            spoofing = parsed.spoofing,
            disguisedLinks = parsed.disguisedLinks,
            attachments = parsed.attachments,
            dangerousAttachments = parsed.dangerousAttachments,
            linksCount = parsed.links.size
        )

        return EscudoHeuristicsEngine.finalizeResult(
            score = finalScore,
            ruleScore = min(100, textEval.ruleScore + headerScore),
            mlScore = textEval.mlScore,
            mlConfidence = textEval.mlConfidence,
            mlTopTokens = textEval.mlTopTokens,
            mlCategory = textEval.mlCategory,
            catalogMatches = textEval.catalogMatches,
            catalogStats = textEval.catalogStats,
            riskLevel = riskLevel,
            dominantCategory = dominantCategory,
            verdictTitle = verdictTitle,
            verdictSummary = summaryParts.joinToString(" "),
            redFlags = headerFlags + textEval.redFlags,
            legalBasis = if (parsed.dangerousAttachments.isNotEmpty()) {
                "Art. 211 Bis 1 y Art. 386 Código Penal Federal (Acceso ilícito / malware y fraude); CONDUSEF Com. 114."
            } else textEval.legalBasis,
            actions = if (finalScore >= 30) {
                listOf(
                    "No hagas clic en los enlaces ni descargues/abras los archivos adjuntos de este correo.",
                    "No respondas al mensaje (especialmente si Reply-To apunta a otro dominio).",
                    "Verifica el supuesto aviso entrando manualmente desde el navegador o la app oficial.",
                    "Reporta el correo como phishing/spam y, si entregaste datos o abriste el adjunto, llama al 088."
                )
            } else {
                listOf(
                    "Aun con SPF/DKIM/DMARC válidos, nunca compartas contraseñas ni códigos OTP por correo.",
                    "Confirma movimientos financieros directamente en tu app oficial."
                )
            },
            tipologia = tipologiaFinal,
            entidad = entidadFinal,
            accionInmediata = when {
                finalScore >= 65 -> "No abrir enlaces ni adjuntos; marcar como phishing"
                finalScore >= 30 -> "Verificar remitente por canal oficial"
                else -> "Correo sin alertas críticas"
            },
            iocs = mergedIocs,
            primaryClabe = textEval.primaryClabe,
            evidenceExcerpt = "Asunto: ${parsed.subject.ifEmpty { "(sin asunto)" }}\nDe: ${parsed.from.raw.ifEmpty { "(desconocido)" }}\n\n${parsed.plainText.take(500)}",
            matchedEnt = textEval.matchedEnt,
            matchedApp = textEval.matchedApp,
            emlAudit = emlAudit
        )
    }

    val SAMPLE_PHISHING_EML: String = listOf(
        "From: \"SAT Buzon Tributario\" <notificaciones@sat-alertas-mx.xyz>",
        "Reply-To: \"Soporte Fiscal\" <aclaraciones.sat2026@gmail.com>",
        "Return-Path: <bounce@mailer-bulk-91.top>",
        "To: contribuyente@ejemplo.mx",
        "Subject: =?UTF-8?B?VVJHRU5URTogQXZpc28gZGUgQ2l0YXRvcmlvIHkgRmFjdHVyYSBDRkRJIHBlbmRpZW50ZQ==?=",
        "Date: Thu, 24 Dec 2026 14:30:00 -0600",
        "MIME-Version: 1.0",
        "Authentication-Results: mx.ejemplo.mx; spf=fail (sender IP unauthorized); dkim=fail; dmarc=fail action=reject",
        "Content-Type: multipart/mixed; boundary=\"ESCUDO_SAMPLE_BOUNDARY\"",
        "",
        "--ESCUDO_SAMPLE_BOUNDARY",
        "Content-Type: multipart/alternative; boundary=\"ESCUDO_ALT_BOUNDARY\"",
        "",
        "--ESCUDO_ALT_BOUNDARY",
        "Content-Type: text/plain; charset=\"utf-8\"",
        "Content-Transfer-Encoding: quoted-printable",
        "",
        "Estimado contribuyente: se detect=C3=B3 un adeudo fiscal y una multa de $4,850 MXN=",
        " en su Buz=C3=B3n Tributario. Para evitar el bloqueo de cuentas en menos de 24 hor=",
        "as, descargue el archivo adjunto Factura_SAT_CFDI.zip o ingrese en https://sat.go=",
        "b.mx (verifique su firma electr=C3=B3nica e.firma).",
        "",
        "--ESCUDO_ALT_BOUNDARY",
        "Content-Type: text/html; charset=\"utf-8\"",
        "Content-Transfer-Encoding: quoted-printable",
        "",
        "<html><body>",
        "<p>Estimado contribuyente:</p>",
        "<p>Se detect=C3=B3 un adeudo fiscal urgente de <strong>$4,850 MXN</strong>. Ingrese antes de 24 horas en:</p>",
        "<p><a href=\"https://sat-buzon-verificacion.top/efirma\">https://www.sat.gob.mx/buzon</a></p>",
        "<p>Tambi=C3=A9n adjuntamos su comprobante fiscal en <b>Factura_SAT_CFDI.zip</b>.</p>",
        "</body></html>",
        "",
        "--ESCUDO_ALT_BOUNDARY--",
        "",
        "--ESCUDO_SAMPLE_BOUNDARY",
        "Content-Type: application/zip; name=\"Factura_SAT_CFDI.zip\"",
        "Content-Disposition: attachment; filename=\"Factura_SAT_CFDI.zip\"",
        "Content-Transfer-Encoding: base64",
        "",
        "UEsFBgAAAAAAAAAAAAAAAAAAAAAAAA==",
        "",
        "--ESCUDO_SAMPLE_BOUNDARY--"
    ).joinToString("\r\n")

    val SAMPLE_LEGIT_EML: String = listOf(
        "From: \"BBVA México\" <avisos@bbva.mx>",
        "Reply-To: \"BBVA México\" <avisos@bbva.mx>",
        "Return-Path: <bounces@mail.bbva.mx>",
        "To: cliente@ejemplo.mx",
        "Subject: Estado de cuenta disponible",
        "Date: Thu, 24 Dec 2026 10:00:00 -0600",
        "MIME-Version: 1.0",
        "Authentication-Results: mx.ejemplo.mx; spf=pass; dkim=pass; dmarc=pass",
        "Content-Type: text/plain; charset=\"utf-8\"",
        "",
        "BBVA Informa: Tu estado de cuenta de noviembre está disponible dentro de tu app oficial. Si reconoces esta operación no necesitas hacer nada. Recuerda que BBVA nunca te pedirá tus contraseñas ni códigos OTP por teléfono."
    ).joinToString("\r\n")
}
