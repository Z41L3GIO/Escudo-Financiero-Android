package com.example.domain

import com.example.data.model.FraudArchetype
import com.example.data.model.FraudCatalogData
import com.example.data.model.FraudCatalogStats
import com.example.data.model.FraudCategorySpec
import com.example.data.model.LoanAppRecord
import com.example.data.model.SipresEntity
import java.net.IDN
import java.net.URI
import java.text.Normalizer
import java.util.Locale
import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sqrt

data class HeuristicRedFlag(
    val badge: String,
    val desc: String,
    val severity: String, // critica, alta, media
    val category: String = "general",
    val evidence: String = ""
)

data class UrlIoc(
    val value: String,
    val hostname: String,
    val regDomain: String,
    val isOfficial: Boolean,
    val isSuspicious: Boolean,
    val score: Int = 0
)

data class ClabeIoc(
    val value: String,
    val bankCode: String,
    val bankName: String,
    val isMappedBank: Boolean,
    val isValidCheckDigit: Boolean,
    val isFintechOrAggregator: Boolean
)

data class CardIoc(
    val value: String,
    val last4: String
)

data class PhoneIoc(
    val raw: String,
    val digits: String,
    val last10: String,
    val isForeignHighRisk: Boolean,
    val country: String,
    val contextualOnly: Boolean = false
)

data class EmailIoc(
    val value: String,
    val domain: String,
    val isFreeWebmail: Boolean
)

data class AppIoc(
    val num: Int,
    val app: String,
    val condusef: String,
    val reportes: Int
)

data class CryptoWalletIoc(
    val value: String,
    val network: String
)

data class HeuristicIocs(
    val urls: List<UrlIoc> = emptyList(),
    val clabes: List<ClabeIoc> = emptyList(),
    val cards: List<CardIoc> = emptyList(),
    val phones: List<PhoneIoc> = emptyList(),
    val emails: List<EmailIoc> = emptyList(),
    val apps: List<AppIoc> = emptyList(),
    val cryptoWallets: List<CryptoWalletIoc> = emptyList(),
    val amounts: List<Double> = emptyList()
)

data class CatalogMatch(
    val id: String,
    val cat: String,
    val title: String,
    val channel: String,
    val severity: String,
    val source: String,
    val tactics: List<String>,
    val explanation: String,
    val example: String,
    val similarity: Int
)

data class OcrMeta(
    val autoExtracted: Boolean = false,
    val confidence: Int = 0,
    val elapsedMs: Long = 0L,
    val engine: String = "ML Kit On-Device (100% offline)"
)

data class ImageEvidenceMeta(
    val name: String = "captura.png",
    val size: Long = 0L,
    val type: String = "image/png",
    val width: Int = 0,
    val height: Int = 0,
    val exifSanitized: Boolean = false
)

data class RadarCommunityReport(
    val id: String = "REP",
    val tipo: String = "phishing",
    val nombre: String = "",
    val telefono: String = "",
    val clabe: String = "",
    val confirmaciones: Int = 1
)

data class HeuristicOptions(
    val sipresDb: List<SipresEntity> = emptyList(),
    val appsDb: List<LoanAppRecord> = emptyList(),
    val fraudCatalog: FraudCatalogData? = null,
    val radarReports: List<RadarCommunityReport> = emptyList(),
    val clabeBanksMap: Map<String, String>? = null,
    val hasSensitiveContext: Boolean = false,
    val ocrMeta: OcrMeta? = null,
    val qrAudit: QrAuditResult? = null
)

data class HeuristicAnalysisResult(
    val engineVersion: String = EscudoHeuristicsEngine.VERSION,
    val score: Int,
    val ruleScore: Int,
    val mlScore: Int?,
    val mlConfidence: String?,
    val mlTopTokens: List<String>,
    val mlCategory: String?,
    val catalogMatches: List<CatalogMatch>,
    val catalogStats: FraudCatalogStats?,
    val riskLevel: String, // critico, moderado, precaucion, bajo, sin_indicios
    val dominantCategory: String,
    val verdictTitle: String,
    val verdictSummary: String,
    val redFlags: List<HeuristicRedFlag>,
    val legalBasis: String,
    val actions: List<String>,
    val tipologia: String,
    val entidad: String,
    val accionInmediata: String,
    val iocs: HeuristicIocs,
    val primaryClabe: String?,
    val evidenceExcerpt: String,
    val matchedEnt: SipresEntity?,
    val matchedApp: LoanAppRecord?,
    val isOfficial: Boolean,
    val ocrMeta: OcrMeta? = null,
    val qrAudit: QrAuditResult? = null,
    val emlAudit: EmlAuditSummary? = null
)

data class ChatScamDerivation(
    val type: String, // "url" or "text"
    val text: String,
    val explicit: Boolean,
    val score: Int,
    val hasWallet: Boolean = false,
    val hasSuspiciousUrl: Boolean = false,
    val category: String = "general"
)

data class CatalogSearchResult(
    val categories: List<FraudCategorySpec>,
    val items: List<FraudArchetype>,
    val stats: FraudCatalogStats?
)

data class DeobfuscationResult(
    val original: String,
    val cleaned: String,
    val norm: String,
    val deobf: String,
    val invisibleCount: Int,
    val hasHomoglyphs: Boolean,
    val hasFancyUnicode: Boolean,
    val spacedMatches: List<String>,
    val leetMatches: List<String>
)

data class ExtractedArtifacts(
    val urls: List<String>,
    val clabes: List<ClabeIoc>,
    val cards: List<CardIoc>,
    val phones: List<PhoneIoc>,
    val emails: List<EmailIoc>,
    val amounts: List<Double>,
    val cryptoWallets: List<CryptoWalletIoc>
)

/**
 * EscudoHeuristicsEngine — Motor Heurístico Híbrido Local v3.5.0 (100% Offline / Zero-Server).
 * Paridad exacta con assets/js/escudo_heuristics_engine.js (24 tipologías MX + Naive Bayes + Arquetipos).
 */
object EscudoHeuristicsEngine {

    const val VERSION = "3.5.0"

    val DEFAULT_CLABE_BANKS_MAP: Map<String, String> = mapOf(
        "002" to "Banamex (Banco Nacional de México)",
        "006" to "Bancomext",
        "009" to "Banobras",
        "012" to "BBVA México",
        "014" to "Banco Santander México",
        "019" to "Banjército",
        "021" to "HSBC México",
        "030" to "Banco del Bajío",
        "036" to "Banco Inbursa",
        "042" to "Banca Mifel",
        "044" to "Scotiabank Inverlat",
        "058" to "Banregio",
        "059" to "Banco Invex",
        "060" to "Bansi",
        "062" to "Banca Afirme",
        "072" to "Banorte (Banco Mercantil del Norte)",
        "106" to "Bank of America México",
        "112" to "Banco Monex",
        "113" to "Banco Ve Por Más",
        "127" to "Banco Azteca",
        "130" to "Banco Compartamos",
        "132" to "Banco Multiva",
        "133" to "Banco Actinver",
        "136" to "Intercam Banco",
        "137" to "BanCoppel",
        "138" to "Ualá (ABC Capital)",
        "140" to "Consubanco",
        "143" to "CIBanco",
        "145" to "Banco Base",
        "147" to "Bankaool",
        "148" to "Pagatodo",
        "166" to "Banco del Bienestar",
        "167" to "Hey Banco",
        "638" to "Nu México (Nubank — Banca Múltiple)",
        "646" to "STP (Sistema de Transferencias y Pagos)",
        "659" to "ASP Integra Opciones",
        "661" to "Klar",
        "670" to "Stori (SOFIPO)",
        "684" to "Transfer (OXXO / Saldazo)",
        "706" to "Arcus (Arcus FI — IFPE)",
        "710" to "NVIO Pagos México (IFPE)",
        "722" to "Mercado Pago W (Mercado Pago — IFPE)",
        "728" to "Spin by OXXO (IFPE)"
    )

    private val FINTECH_AGGREGATOR_CODES = setOf("646", "659", "661", "670", "684", "706", "710", "722", "728")

    private val HOMOGLYPH_MAP: Map<Char, Char> = mapOf(
        '\u0430' to 'a', '\u0410' to 'A', '\u03b1' to 'a', '\u0391' to 'A',
        '\u0432' to 'b', '\u0412' to 'B', '\u03b2' to 'b', '\u0392' to 'B',
        '\u0441' to 'c', '\u0421' to 'C', '\u03f2' to 'c', '\u03f9' to 'C',
        '\u0435' to 'e', '\u0415' to 'E', '\u03b5' to 'e', '\u0395' to 'E',
        '\u0455' to 's', '\u0405' to 'S',
        '\u0456' to 'i', '\u0406' to 'I', '\u03b9' to 'i', '\u0399' to 'I',
        '\u0458' to 'j', '\u0408' to 'J',
        '\u043a' to 'k', '\u041a' to 'K', '\u03ba' to 'k', '\u039a' to 'K',
        '\u043c' to 'm', '\u041c' to 'M', '\u03bc' to 'm', '\u039c' to 'M',
        '\u043d' to 'h', '\u041d' to 'H', '\u03b7' to 'n', '\u0397' to 'H',
        '\u043e' to 'o', '\u041e' to 'O', '\u03bf' to 'o', '\u039f' to 'O',
        '\u0440' to 'p', '\u0420' to 'P', '\u03c1' to 'p', '\u03a1' to 'P',
        '\u0442' to 't', '\u0422' to 'T', '\u03c4' to 't', '\u03a4' to 'T',
        '\u0443' to 'y', '\u0423' to 'Y', '\u03c5' to 'u', '\u03a5' to 'Y',
        '\u0445' to 'x', '\u0425' to 'X', '\u03c7' to 'x', '\u03a7' to 'X',
        '\u0454' to 'e', '\u04bb' to 'h', '\u0433' to 'r', '\u044f' to 'r',
        '\u0501' to 'd', '\u051b' to 'q', '\u051d' to 'w'
    )

    private val COMBINING_MARKS_RE = Regex("[\\u0300-\\u036f]+")
    private val WS_RE = Regex("\\s+")
    private val INVISIBLE_CHAR_RE = Regex("[\\u200B-\\u200F\\u202A-\\u202E\\u2060\\uFEFF\\u00AD]")
    private val CONFUSABLE_SCRIPT_RE = Regex("[\\u0400-\\u04FF\\u0370-\\u03FF\\u0500-\\u052F]")
    private val PLAIN_SAFE_CHARS_RE = Regex("^[a-zA-Z0-9\\s.,;:¡!¿?'\"()\\[\\]{}\\-$%/@#&*+=_áéíóúÁÉÍÓÚñÑüÜ°•·—–…\\n\\r\\t]+$")
    private val SPACED_WORD_RE = Regex("(^|[^a-z0-9])((?:[a-z][\\s.\\-_]+){2,}[a-z])(?=$|[^a-z0-9])")
    private val LEET_TOKEN_RE = Regex("[a-z0-9@$]{3,}", RegexOption.IGNORE_CASE)
    private val FOLIO_LIKE_RE = Regex("^[a-z]{2,8}\\d{4,}$", RegexOption.IGNORE_CASE)
    private val HAS_LATIN_RE = Regex("[a-zA-Z]")
    private val HAS_DIGIT_RE = Regex("[0-9]")
    private val HAS_ALNUM_RE = Regex("[a-zA-Z0-9]")
    private val IPV4_RE = Regex("^\\d{1,3}(?:\\.\\d{1,3}){3}$")

    private val MULTI_PART_TLDS = setOf(
        "com.mx", "gob.mx", "org.mx", "edu.mx", "net.mx",
        "co.uk", "org.uk", "gov.uk",
        "com.br", "com.ar", "com.co", "com.es", "gob.es",
        "com.pe", "com.cl", "com.uy", "com.ec", "com.gt"
    )

    private val HIGH_RISK_TLDS = setOf(
        "xyz", "top", "info", "site", "online", "icu", "vip", "shop", "buzz",
        "click", "link", "club", "live", "cc", "cfd", "sbs", "cyou", "monster",
        "work", "tk", "ml", "ga", "cf", "gq", "pw", "ru", "cn", "rest", "bid",
        "loan", "win", "lat", "bond", "cam", "lol", "fun", "uno", "space",
        "website", "host", "press", "store", "pro", "zip", "mov", "quest",
        "beauty", "hair", "makeup", "autos", "boats", "homes", "yachts"
    )

    private val KNOWN_BARE_TLDS = setOf(
        "com", "mx", "org", "net", "gob", "edu", "info", "biz", "me", "co", "io", "ly",
        "gy", "gd", "gs", "gg", "tv", "ai", "app", "dev", "page", "pages", "site",
        "online", "xyz", "top", "icu", "vip", "shop", "buzz", "click", "link", "club",
        "live", "cc", "cfd", "sbs", "cyou", "monster", "work", "tk", "ml", "ga", "cf",
        "gq", "pw", "ru", "cn", "rest", "bid", "loan", "win", "lat", "bond", "cam",
        "lol", "fun", "uno", "space", "website", "host", "press", "store", "pro", "at",
        "gl", "ee", "sh", "fr", "id", "ws", "us", "uk", "es", "br", "ar", "cl", "pe",
        "is", "ow", "to", "in", "la", "so", "it", "be", "de", "eu", "nu", "re", "tc",
        "vc", "vg", "ac", "ag", "as", "bz", "cd", "ch", "cx", "cz", "dk", "fi", "fm",
        "hn", "hu", "im", "ir", "jp", "kr", "kz", "lc", "li", "lt", "lu", "lv", "md",
        "ms", "nl", "no", "nz", "pl", "pt", "ro", "rs", "se", "sg", "si", "sk", "st",
        "su", "sx", "tf", "th", "tl", "tr", "ua", "uy", "uz", "vu", "za", "zip", "mov"
    )

    private val URL_ABBREVIATIONS = setOf(
        "lic", "art", "s", "a", "c", "v", "no", "tel", "sr", "sra", "dr", "dra",
        "ing", "hrs", "hr", "p", "m", "ej", "etc", "num", "ext", "col", "av", "esq",
        "prof", "arq", "cp", "cdmx", "edomex", "vs", "inc", "ltd", "dept", "depto",
        "pag", "pags", "cap", "frac", "fracc", "inciso", "obs", "ref", "folio"
    )

    private val SHORTENER_DOMAINS = setOf(
        "bit.ly", "tinyurl.com", "t.co", "cutt.ly", "cut.ly", "rb.gy", "is.gd", "rebrand.ly",
        "ow.ly", "shorturl.at", "t.ly", "s.id", "v.gd", "tiny.cc", "clck.ru",
        "goo.gl", "linktr.ee", "forms.gle", "short.gy", "dub.sh", "urlz.fr",
        "wa.me", "wa.link", "t.me", "chat.whatsapp.com", "api.whatsapp.com", "acortar.link",
        "n9.cl", "bl.ink", "buff.ly", "soo.gd", "x.co", "bc.vc", "adf.ly",
        "lnkd.in", "q.me", "u.to", "short.io", "ink.mx", "bit.do", "short.link"
    )

    private val FREE_HOSTING_SUFFIXES = listOf(
        "ngrok-free.app", "ngrok.io", "ngrok.app", "trycloudflare.com",
        "pages.dev", "workers.dev", "vercel.app", "netlify.app", "web.app",
        "firebaseapp.com", "herokuapp.com", "github.io", "blogspot.com",
        "wordpress.com", "wixsite.com", "sites.google.com", "duckdns.org",
        "ddns.net", "000webhostapp.com", "carrd.co", "canva.site",
        "godaddysites.com", "replit.app", "glitch.me", "weebly.com",
        "mystrikingly.com", "surge.sh", "onrender.com", "railway.app",
        "fly.dev", "myshopify.com", "notion.site", "webflow.io", "azurewebsites.net"
    )

    private val FREE_WEBMAIL_DOMAINS = setOf(
        "gmail.com", "googlemail.com", "hotmail.com", "hotmail.es", "hotmail.com.mx",
        "outlook.com", "outlook.es", "outlook.com.mx", "live.com", "live.com.mx",
        "msn.com", "yahoo.com", "yahoo.com.mx", "yahoo.es", "protonmail.com",
        "proton.me", "icloud.com", "me.com", "aol.com", "mail.com", "yandex.com",
        "yandex.ru", "gmx.com", "zoho.com", "tutanota.com"
    )

    private data class ForeignLada(val prefix: String, val country: String, val contextualOnly: Boolean = false)

    private val FOREIGN_HIGH_RISK_LADAS = listOf(
        ForeignLada("855", "Camboya (+855)"),
        ForeignLada("856", "Laos (+856)"),
        ForeignLada("234", "Nigeria (+234)"),
        ForeignLada("254", "Kenia (+254)"),
        ForeignLada("212", "Marruecos (+212)"),
        ForeignLada("233", "Ghana (+233)"),
        ForeignLada("237", "Camerún (+237)"),
        ForeignLada("225", "Costa de Marfil (+225)"),
        ForeignLada("380", "Ucrania (+380)"),
        ForeignLada("62", "Indonesia (+62)"),
        ForeignLada("91", "India (+91)"),
        ForeignLada("92", "Pakistán (+92)"),
        ForeignLada("27", "Sudáfrica (+27)"),
        ForeignLada("63", "Filipinas (+63)"),
        ForeignLada("84", "Vietnam (+84)"),
        ForeignLada("95", "Myanmar (+95)"),
        ForeignLada("44", "Reino Unido (+44)", contextualOnly = true)
    )

    private val BRAND_OFFICIAL_DOMAINS: Map<String, List<String>> = mapOf(
        "bbva" to listOf("bbva.mx", "bbva.com"),
        "banamex" to listOf("banamex.com", "citibanamex.com", "banamex.com.mx"),
        "citibanamex" to listOf("banamex.com", "citibanamex.com", "banamex.com.mx"),
        "santander" to listOf("santander.com.mx", "santander.com", "openbank.mx"),
        "banorte" to listOf("banorte.com", "banorte.com.mx"),
        "hsbc" to listOf("hsbc.com.mx", "hsbc.com"),
        "scotiabank" to listOf("scotiabank.com.mx", "scotiabank.com"),
        "azteca" to listOf("bancoazteca.com.mx"),
        "bancoazteca" to listOf("bancoazteca.com.mx"),
        "bancoppel" to listOf("bancoppel.com", "coppel.com"),
        "coppel" to listOf("coppel.com", "bancoppel.com"),
        "inbursa" to listOf("inbursa.com", "inbursa.com.mx"),
        "nu" to listOf("nu.com.mx", "nubank.com.br", "nu.com"),
        "nubank" to listOf("nu.com.mx", "nubank.com.br", "nu.com"),
        "mercadopago" to listOf("mercadopago.com.mx", "mercadopago.com"),
        "mercadolibre" to listOf("mercadolibre.com.mx", "mercadolibre.com", "meli.la"),
        "stori" to listOf("storicard.com"),
        "storicard" to listOf("storicard.com"),
        "kueski" to listOf("kueski.com", "kueskipay.com"),
        "klar" to listOf("klar.mx"),
        "uala" to listOf("uala.mx"),
        "heybanco" to listOf("hey.inc", "heybanco.com"),
        "banregio" to listOf("banregio.com"),
        "afirme" to listOf("afirme.com"),
        "bajio" to listOf("bb.com.mx"),
        "banbajio" to listOf("bb.com.mx"),
        "compartamos" to listOf("compartamos.com.mx", "compartamos.com"),
        "invex" to listOf("invex.com", "invexbanco.com"),
        "mifel" to listOf("mifel.com.mx"),
        "openbank" to listOf("openbank.mx"),
        "platacard" to listOf("platacard.mx"),
        "oxxo" to listOf("oxxo.com", "spinbyoxxo.com.mx", "spino.com.mx"),
        "spinbyoxxo" to listOf("spinbyoxxo.com.mx"),
        "sat" to listOf("sat.gob.mx", "gob.mx"),
        "imss" to listOf("imss.gob.mx", "gob.mx"),
        "issste" to listOf("issste.gob.mx", "gob.mx"),
        "infonavit" to listOf("infonavit.org.mx", "gob.mx"),
        "mejoravit" to listOf("infonavit.org.mx", "gob.mx"),
        "fonacot" to listOf("fonacot.gob.mx", "gob.mx"),
        "cfe" to listOf("cfe.mx", "cfe.gob.mx", "gob.mx"),
        "condusef" to listOf("condusef.gob.mx", "gob.mx"),
        "banxico" to listOf("banxico.org.mx", "gob.mx"),
        "bienestar" to listOf("bancodelbienestar.com.mx", "gob.mx", "programasparaelbienestar.gob.mx"),
        "inapam" to listOf("gob.mx"),
        "sre" to listOf("sre.gob.mx", "citas.sre.gob.mx", "gob.mx"),
        "profeco" to listOf("profeco.gob.mx", "gob.mx"),
        "fgr" to listOf("fgr.org.mx", "gob.mx"),
        "afore" to listOf("consar.gob.mx", "gob.mx"),
        "correosdemexico" to listOf("correosdemexico.gob.mx", "gob.mx"),
        "sepomex" to listOf("correosdemexico.gob.mx", "gob.mx"),
        "semovi" to listOf("semovi.cdmx.gob.mx", "gob.mx"),
        "fotomulta" to listOf("cdmx.gob.mx", "edomex.gob.mx", "puebla.gob.mx", "jalisco.gob.mx", "gob.mx"),
        "fotoinfraccion" to listOf("puebla.gob.mx", "cdmx.gob.mx", "edomex.gob.mx", "gob.mx"),
        "pemex" to listOf("pemex.com", "gob.mx"),
        "estafeta" to listOf("estafeta.com"),
        "dhl" to listOf("dhl.com", "dhl.com.mx"),
        "fedex" to listOf("fedex.com"),
        "ups" to listOf("ups.com"),
        "paquetexpress" to listOf("paquetexpress.com.mx"),
        "redpack" to listOf("redpack.com.mx"),
        "amazon" to listOf("amazon.com.mx", "amazon.com", "amzn.to"),
        "netflix" to listOf("netflix.com"),
        "paypal" to listOf("paypal.com", "paypal.com.mx"),
        "apple" to listOf("apple.com", "icloud.com"),
        "icloud" to listOf("icloud.com", "apple.com"),
        "google" to listOf("google.com", "google.com.mx"),
        "disney" to listOf("disneyplus.com", "disney.com"),
        "spotify" to listOf("spotify.com"),
        "telcel" to listOf("telcel.com"),
        "telmex" to listOf("telmex.com"),
        "izzi" to listOf("izzi.mx"),
        "totalplay" to listOf("totalplay.com.mx"),
        "att" to listOf("att.com.mx", "att.com"),
        "movistar" to listOf("movistar.com.mx"),
        "shein" to listOf("shein.com", "shein.com.mx"),
        "temu" to listOf("temu.com"),
        "liverpool" to listOf("liverpool.com.mx"),
        "walmart" to listOf("walmart.com.mx"),
        "ticketmaster" to listOf("ticketmaster.com.mx", "ticketmaster.com"),
        "whatsapp" to listOf("whatsapp.com", "wa.me"),
        "meta" to listOf("meta.com", "facebook.com", "instagram.com"),
        "facebook" to listOf("facebook.com", "fb.com", "meta.com"),
        "instagram" to listOf("instagram.com"),
        "tiktok" to listOf("tiktok.com"),
        "youtube" to listOf("youtube.com", "youtu.be"),
        "uber" to listOf("uber.com"),
        "didi" to listOf("didiglobal.com", "didi.com.mx"),
        "amex" to listOf("americanexpress.com"),
        "buro" to listOf("burodecredito.com.mx"),
        "burodecredito" to listOf("burodecredito.com.mx")
    )

    private val SHORT_BRAND_TOKENS = setOf("nu", "sat", "cfe", "dhl", "ups", "imss", "sre", "fgr", "att", "max", "bb", "jt")

    private val LONG_BRAND_TOKENS = listOf(
        "bbva", "bancomer", "banamex", "citibanamex", "santander", "banorte", "hsbc",
        "scotiabank", "bancoazteca", "azteca", "bancoppel", "coppel", "inbursa",
        "mercadopago", "mercadolibre", "nubank", "storicard", "stori", "kueski",
        "banregio", "afirme", "banbajio", "compartamos", "bienestar", "infonavit",
        "mejoravit", "fonacot", "issste", "condusef", "banxico", "profeco", "inapam",
        "afore", "fotomulta", "fotoinfraccion", "correosdemexico", "sepomex",
        "estafeta", "fedex", "paquetexpress", "redpack", "netflix", "paypal",
        "amazon", "telcel", "telmex", "izzi", "totalplay", "movistar", "shein",
        "temu", "liverpool", "walmart", "ticketmaster", "oxxo", "spinbyoxxo", "pemex",
        "icloud", "apple", "google", "disney", "spotify", "whatsapp", "facebook", "meta",
        "instagram", "tiktok", "burodecredito", "openbank", "platacard", "heybanco", "uala", "klar"
    )

    private data class SipresAlias(val pattern: Regex, val keywords: List<String>, val brandKey: String, val abmCode: String?)

    private val SIPRES_ALIASES = listOf(
        SipresAlias(Regex("\\b(bancomer|bbva)\\b"), listOf("bbva"), "bbva", "012"),
        SipresAlias(Regex("\\b(banamex|citibanamex|citi\\s*mexico)\\b"), listOf("banamex", "citibanamex"), "banamex", "002"),
        SipresAlias(Regex("\\b(santander)\\b"), listOf("santander"), "santander", "014"),
        SipresAlias(Regex("\\b(banorte|ixe)\\b"), listOf("banorte"), "banorte", "072"),
        SipresAlias(Regex("\\b(hsbc)\\b"), listOf("hsbc"), "hsbc", "021"),
        SipresAlias(Regex("\\b(scotiabank|scotia)\\b"), listOf("scotiabank"), "scotiabank", "044"),
        SipresAlias(Regex("\\b(banco\\s*azteca|azteca)\\b"), listOf("azteca"), "azteca", "127"),
        SipresAlias(Regex("\\b(bancoppel)\\b"), listOf("bancoppel", "coppel"), "bancoppel", "137"),
        SipresAlias(Regex("\\b(inbursa)\\b"), listOf("inbursa"), "inbursa", "036"),
        SipresAlias(Regex("\\b(nu\\s*mexico|nu\\s*bank|nubank|tarjeta\\s*nu|cuenta\\s*nu|banco\\s*nu)\\b"), listOf("nubank", "nu mexico", "nu"), "nu", "638"),
        SipresAlias(Regex("\\b(mercado\\s*pago|mercadopago)\\b"), listOf("mercado pago"), "mercadopago", "722"),
        SipresAlias(Regex("\\b(stori|storicard)\\b"), listOf("stori"), "stori", "670"),
        SipresAlias(Regex("\\b(kueski)\\b"), listOf("kueski"), "kueski", null),
        SipresAlias(Regex("\\b(klar)\\b"), listOf("klar"), "klar", "661"),
        SipresAlias(Regex("\\b(uala)\\b"), listOf("uala"), "uala", "138"),
        SipresAlias(Regex("\\b(hey\\s*banco|heybanco)\\b"), listOf("hey", "hey banco"), "heybanco", "167"),
        SipresAlias(Regex("\\b(spin\\s*by\\s*oxxo|spin\\s*oxxo)\\b"), listOf("spin"), "spinbyoxxo", "728"),
        SipresAlias(Regex("\\b(banco\\s*del\\s*bienestar|tarjeta\\s*bienestar|bienestar)\\b"), listOf("bienestar"), "bienestar", "166"),
        SipresAlias(Regex("\\b(compartamos)\\b"), listOf("compartamos"), "compartamos", "130"),
        SipresAlias(Regex("\\b(afirme)\\b"), listOf("afirme"), "afirme", "062"),
        SipresAlias(Regex("\\b(banregio)\\b"), listOf("banregio"), "banregio", "058"),
        SipresAlias(Regex("\\b(banbajio|banco\\s*del\\s*bajio|bajio)\\b"), listOf("bajio"), "bajio", "030"),
        SipresAlias(Regex("\\b(invex)\\b"), listOf("invex"), "invex", "059"),
        SipresAlias(Regex("\\b(mifel|banca\\s*mifel)\\b"), listOf("mifel"), "mifel", "042"),
        SipresAlias(Regex("\\b(multiva)\\b"), listOf("multiva"), "multiva", "132"),
        SipresAlias(Regex("\\b(openbank)\\b"), listOf("openbank"), "openbank", null),
        SipresAlias(Regex("\\b(banco\\s*plata|plata\\s*card|platacard)\\b"), listOf("banco plata", "plata"), "platacard", null),
        SipresAlias(Regex("\\b(rappicard)\\b"), listOf("rappi"), "rappi", null),
        SipresAlias(Regex("\\b(american\\s*express|amex)\\b"), listOf("american express"), "amex", null)
    )

    private data class NonFinancialBrand(val key: String, val name: String, val type: String, val pattern: Regex)

    private val NON_FINANCIAL_BRANDS = listOf(
        NonFinancialBrand("sat", "SAT (Servicio de Administración Tributaria)", "gov", Regex("\\b(sat|buzon tributario|devolucion de impuestos|saldo a favor.*impuestos)\\b")),
        NonFinancialBrand("imss", "IMSS", "gov", Regex("\\b(imss|seguro social)\\b")),
        NonFinancialBrand("issste", "ISSSTE", "gov", Regex("\\b(issste)\\b")),
        NonFinancialBrand("infonavit", "INFONAVIT", "gov", Regex("\\b(infonavit|mejoravit)\\b")),
        NonFinancialBrand("afore", "AFORE / CONSAR", "gov", Regex("\\b(afore|consar|aforemovil)\\b")),
        NonFinancialBrand("fonacot", "FONACOT", "gov", Regex("\\b(fonacot)\\b")),
        NonFinancialBrand("cfe", "CFE (Comisión Federal de Electricidad)", "gov", Regex("\\b(cfe|comision federal de electricidad)\\b")),
        NonFinancialBrand("bienestar", "Programas del Bienestar", "gov", Regex("\\b(becas? bienestar|pension bienestar|mujeres con bienestar|bono mujer bienestar|tarjeta bienestar|apoyo del bienestar|bono bienestar|rita cetina|benito juarez|inapam)\\b")),
        NonFinancialBrand("sre", "SRE (Pasaportes y Relaciones Exteriores)", "gov", Regex("\\b(sre|secretaria de relaciones exteriores|pasaporte mexicano)\\b")),
        NonFinancialBrand("profeco", "PROFECO", "gov", Regex("\\b(profeco)\\b")),
        NonFinancialBrand("fgr", "Fiscalía / FGR / Policía Cibernética", "gov", Regex("\\b(fgr|fiscalia general|interpol|policia cibernetica)\\b")),
        NonFinancialBrand("condusef", "CONDUSEF", "gov", Regex("\\b(condusef)\\b")),
        NonFinancialBrand("banxico", "Banco de México (Banxico)", "gov", Regex("\\b(banxico|banco de mexico)\\b")),
        NonFinancialBrand("fotomulta", "Tránsito / Fotomultas / SEMOVI", "gov", Regex("\\b(fotomulta|fotomultas|fotoinfraccion|multa por camara|semovi|secretaria de movilidad|infraccion vehicular|infraccion de transito)\\b")),
        NonFinancialBrand("correosdemexico", "Correos de México (SEPOMEX)", "delivery", Regex("\\b(correos de mexico|sepomex|correo de mexico)\\b")),
        NonFinancialBrand("estafeta", "Estafeta", "delivery", Regex("\\b(estafeta)\\b")),
        NonFinancialBrand("dhl", "DHL", "delivery", Regex("\\b(dhl)\\b")),
        NonFinancialBrand("fedex", "FedEx", "delivery", Regex("\\b(fedex)\\b")),
        NonFinancialBrand("ups", "UPS", "delivery", Regex("\\b(ups)\\b")),
        NonFinancialBrand("paquetexpress", "Paquetexpress", "delivery", Regex("\\b(paquetexpress|paquete express)\\b")),
        NonFinancialBrand("jt", "J&T Express", "delivery", Regex("\\b(j\\s*&\\s*t|jt express)\\b")),
        NonFinancialBrand("redpack", "Redpack", "delivery", Regex("\\b(redpack)\\b")),
        NonFinancialBrand("amazon", "Amazon", "commerce", Regex("\\b(amazon)\\b")),
        NonFinancialBrand("mercadolibre", "Mercado Libre", "commerce", Regex("\\b(mercado\\s*libre|mercadolibre)\\b")),
        NonFinancialBrand("shein", "SHEIN", "commerce", Regex("\\b(shein)\\b")),
        NonFinancialBrand("temu", "Temu", "commerce", Regex("\\b(temu)\\b")),
        NonFinancialBrand("liverpool", "Liverpool", "commerce", Regex("\\b(liverpool)\\b")),
        NonFinancialBrand("walmart", "Walmart", "commerce", Regex("\\b(walmart)\\b")),
        NonFinancialBrand("ticketmaster", "Ticketmaster", "commerce", Regex("\\b(ticketmaster)\\b")),
        NonFinancialBrand("oxxo", "OXXO", "commerce", Regex("\\b(oxxo)\\b")),
        NonFinancialBrand("netflix", "Netflix", "streaming", Regex("\\b(netflix)\\b")),
        NonFinancialBrand("disney", "Disney+", "streaming", Regex("\\b(disney\\s*\\+|disney plus)\\b")),
        NonFinancialBrand("spotify", "Spotify", "streaming", Regex("\\b(spotify)\\b")),
        NonFinancialBrand("apple", "Apple / iCloud", "tech", Regex("\\b(apple\\s*id|apple\\s*pay|icloud|iphone)\\b")),
        NonFinancialBrand("google", "Google", "tech", Regex("\\b(google\\s*one|google\\s*pay|google\\s*play)\\b")),
        NonFinancialBrand("paypal", "PayPal", "tech", Regex("\\b(paypal)\\b")),
        NonFinancialBrand("telcel", "Telcel", "telecom", Regex("\\b(telcel)\\b")),
        NonFinancialBrand("telmex", "Telmex", "telecom", Regex("\\b(telmex|infinitum)\\b")),
        NonFinancialBrand("izzi", "Izzi", "telecom", Regex("\\b(izzi)\\b")),
        NonFinancialBrand("totalplay", "Totalplay", "telecom", Regex("\\b(totalplay)\\b")),
        NonFinancialBrand("att", "AT&T", "telecom", Regex("\\b(at\\s*&\\s*t|att mexico)\\b")),
        NonFinancialBrand("movistar", "Movistar", "telecom", Regex("\\b(movistar)\\b")),
        NonFinancialBrand("whatsapp", "WhatsApp", "social", Regex("\\b(whatsapp)\\b")),
        NonFinancialBrand("facebook", "Facebook / Meta", "social", Regex("\\b(facebook|meta pay|aviso.*meta|soporte.*meta|derechos de autor.*meta)\\b")),
        NonFinancialBrand("instagram", "Instagram", "social", Regex("\\b(instagram)\\b")),
        NonFinancialBrand("tiktok", "TikTok", "social", Regex("\\b(tiktok|tik tok)\\b")),
        NonFinancialBrand("youtube", "YouTube", "social", Regex("\\b(youtube)\\b")),
        NonFinancialBrand("telegram", "Telegram", "social", Regex("\\b(telegram)\\b")),
        NonFinancialBrand("pemex", "PEMEX", "gov", Regex("\\b(pemex)\\b")),
        NonFinancialBrand("uber", "Uber", "commerce", Regex("\\b(uber)\\b")),
        NonFinancialBrand("didi", "DiDi", "commerce", Regex("\\b(didi)\\b"))
    )

    private val AMBIGUOUS_APP_NAMES = setOf(
        "ala", "alas", "nu", "claro", "luz", "money", "easy", "confiar", "quincena",
        "si sale", "para mia", "enviar dinero", "relampago", "conveniente", "mi caja",
        "mi credito", "mi prestamo", "mi peso", "pago facil", "dinero rapido",
        "efectivo hoy", "dinero hoy", "apoyo economico", "tarjeta amiga", "kueski",
        "stori", "plata card", "didi prestamos", "apple cash", "cash app", "numi",
        "contigo", "buen credito", "rapido credito", "credito ya", "prestamo feliz",
        "dinero listo", "credito hoy", "todo credito", "mejor dinero", "apoyo credito",
        "operadora credito", "buen prestamo", "mi riqueza", "mi ruiqieza", "mi ruiqueza",
        "cash", "peso x", "varos", "ok dinero", "ok prestamos", "go cash", "fast credit"
    )

    private val GENERIC_SIPRES_NAMES = setOf(
        "banco", "credito", "financiera", "caja", "seguros", "unidos", "mexico", "nacional",
        "global", "capital", "unete", "sumate", "impulso", "libertad", "consigo", "define",
        "multi", "valora", "accesa", "cuenca", "pagando", "expansive", "snowball"
    )

    private val PHISHING_KEYWORDS_URL = listOf(
        "verify", "verificar", "verificacion", "acceso", "login", "signin", "seguridad",
        "desbloqueo", "desbloquear", "suspendid", "bloquead", "cancelar", "aclaracion",
        "reembolso", "devolucion", "paquete", "entrega", "aduana", "rastreo", "multa",
        "adeudo", "reclamar", "premio", "bono", "credito", "prestamo", "token", "nip",
        "otp", "kyc", "actualiza", "actualizar", "confirmar", "soporte", "banca",
        "wallet", "pago", "cobro", "cuenta", "tarjeta", "fianza", "resguardo", "folio",
        "apk", "descarga", "download", "validacion", "activar", "activacion", "alerta"
    )

    private val SCAM_TOKENS_FOR_OBFUSCATION = listOf(
        "bbva", "banamex", "citibanamex", "santander", "banorte", "hsbc", "azteca",
        "bancoppel", "inbursa", "nubank", "sat", "cfe", "imss", "infonavit", "dhl",
        "estafeta", "fedex", "netflix", "paypal", "amazon", "fianza", "anticipo",
        "prestamo", "credito", "urgente", "bloqueada", "suspendida", "embargo",
        "deposito", "transferencia", "verificacion", "codigo", "token", "oxxo",
        "whatsapp", "telegram", "dinero", "premio", "ganaste", "paquete", "aduana",
        "multa", "devolucion", "trabajo", "salario", "inversion", "bitcoin", "crypto",
        "fotomulta", "fotoinfraccion", "bienestar", "patrona", "sobre", "alhajas",
        "pasaporte", "mejoravit", "afore", "usdt", "cartel", "plaza", "ticketmaster",
        "apelacion", "copyright", "devolver", "spei", "factura", "citatorio", "curp",
        "recuperacion", "apartado", "llaves", "regalo", "junta", "banco"
    )

    private val STOPWORDS_ML = setOf(
        "de", "la", "el", "en", "y", "a", "los", "del", "se", "las", "por", "un",
        "para", "con", "no", "una", "su", "al", "lo", "como", "mas", "pero", "sus",
        "le", "ya", "o", "este", "si", "porque", "esta", "entre", "cuando", "muy",
        "sin", "sobre", "tambien", "me", "hasta", "hay", "donde", "quien", "desde",
        "todo", "nos", "durante", "todos", "uno", "les", "ni", "contra", "otros",
        "ese", "eso", "ante", "ellos", "e", "esto", "mi", "antes", "algunos", "que",
        "tu", "te", "ti", "es", "son", "fue", "era", "ser", "ha", "han", "he",
        "the", "and", "for", "you", "to", "of", "in", "is", "on"
    )

    private val LEGAL_BASIS_BY_CATEGORY = mapOf(
        "phishing_bancario" to "Art. 386 Código Penal Federal (Fraude patrimonial); Art. 103 Ley de Instituciones de Crédito; Art. 23 LTOSF.",
        "robo_credenciales_otp" to "Art. 211 Bis 1 al 211 Bis 7 CPF (Acceso ilícito a sistemas y equipos informáticos); Art. 386 CPF (Fraude).",
        "anticipo_credito_falso" to "Art. 386 Código Penal Federal (Fraude por anticipo); Art. 103 Ley de Instituciones de Crédito (Captación irregular).",
        "montadeudas_extorsion" to "Art. 284 Bis Código Penal Federal (Cobranza extrajudicial ilegal); Art. 390 CPF (Extorsión); LFPDPPP (uso indebido de datos personales).",
        "paqueteria_aduana" to "Art. 386 Código Penal Federal (Fraude cibernético / Smishing de paquetería); Art. 211 Bis 1 CPF.",
        "empleo_tareas_falso" to "Art. 386 Código Penal Federal (Fraude por oferta laboral engañosa); Art. 390 CPF si exige depósitos sucesivos.",
        "gobierno_multas_apoyos" to "Art. 386 CPF (Fraude); Art. 250 CPF (Usurpación de funciones públicas / suplantación de autoridad).",
        "tramites_citas_falsas" to "Art. 386 CPF (Fraude); Art. 250 CPF (Usurpación de funciones); Ley de los SAR / Ley del INFONAVIT.",
        "suplantacion_familiar" to "Art. 386 Código Penal Federal (Fraude mediante ingeniería social y suplantación de identidad).",
        "la_patrona_sobre_amarillo" to "Art. 386 CPF (Fraude por engaño); Art. 390 CPF (Extorsión telefónica/digital).",
        "transferencia_por_error" to "Art. 386 CPF (Fraude mediante engaño o simulación de pago); Procedimiento de devolución Banxico SPEI.",
        "falso_jefe_bec" to "Art. 386 CPF (Fraude patrimonial); Art. 211 Bis 1 CPF (si hubo compromiso de correo corporativo).",
        "inversion_cripto_milagro" to "Art. 386 CPF (Fraude / esquema Ponzi); Art. 103 Ley de Instituciones de Crédito (Captación ilegal de recursos del público).",
        "pig_butchering_romance" to "Art. 386 CPF (Fraude financiero mediante manipulación afectiva / ingeniería social).",
        "agencia_recuperacion_falsa" to "Art. 386 CPF (Fraude secundario / revictimización); Art. 250 CPF (Usurpación de funciones).",
        "extorsion_derecho_piso" to "Art. 390 Código Penal Federal (Extorsión); Art. 386 CPF; Protocolo Nacional Antiextorsión 089/088.",
        "soporte_redes_baneo" to "Art. 211 Bis 1 CPF (Acceso ilícito a sistemas y cuentas); Art. 386 CPF (Fraude).",
        "premio_sorteo_falso" to "Art. 386 CPF (Fraude); Ley Federal de Protección al Consumidor (publicidad y promociones engañosas).",
        "suscripcion_streaming_falsa" to "Art. 386 CPF (Fraude / Phishing de medios de pago); Art. 211 Bis 1 CPF.",
        "compraventa_falsa" to "Art. 386 y 387 Código Penal Federal (Fraude específico por simulación de pago o cheque sin fondos).",
        "rentas_viajes_boletos_falsos" to "Art. 386 CPF (Fraude por oferta simulada); LFPC (servicios turísticos y comercio electrónico).",
        "sextorsion_chantaje" to "Art. 390 CPF (Extorsión); Art. 199 Octies CPF (Violación a la intimidad sexual / Ley Olimpia).",
        "malware_apk_factura" to "Art. 211 Bis 1 al 211 Bis 7 CPF (Acceso ilícito e intrusión de software malicioso); Art. 386 CPF.",
        "url_phishing" to "Art. 386 Código Penal Federal (Fraude cibernético); Art. 103 Ley de Instituciones de Crédito; Art. 211 Bis 1 CPF.",
        "general" to "Art. 386 Código Penal Federal (Fraude); Ley para la Transparencia y Ordenamiento de los Servicios Financieros (LTOSF)."
    )

    private data class CategoryMeta(
        val title: String,
        val tipologia: String,
        val accion: String,
        val actions: List<String>
    )

    private val META_BY_CATEGORY = mapOf(
        "phishing_bancario" to CategoryMeta(
            "¡Alerta de Phishing / Suplantación Bancaria!",
            "Phishing / Smishing Bancario",
            "No Abrir Enlace / Llamar al Banco",
            listOf(
                "NO hagas clic en el enlace ni marques teléfonos incluidos en el mensaje.",
                "Abre directamente tu app bancaria oficial o llama al número impreso al reverso de tu tarjeta.",
                "Si ya ingresaste claves, bloquea tus tarjetas y cambia tus contraseñas de inmediato.",
                "Reporta el número y el enlace ante la Policía Cibernética (088)."
            )
        ),
        "robo_credenciales_otp" to CategoryMeta(
            "¡Alerta Crítica de Robo de Códigos / Credenciales!",
            "Robo de Credenciales / Secuestro OTP",
            "NO Compartir Códigos ni Instalar Apps",
            listOf(
                "NUNCA compartas códigos de 6 dígitos (SMS/WhatsApp), NIP, CVV, contraseñas ni fotos de tu INE.",
                "Si te piden instalar AnyDesk, TeamViewer o transferir a una \"cuenta segura/espejo\", cuelga de inmediato.",
                "Activa la verificación en dos pasos en WhatsApp y banca móvil.",
                "Si ya diste acceso, avisa a tu banco de inmediato y denuncia al 088."
            )
        ),
        "anticipo_credito_falso" to CategoryMeta(
            "¡Alerta de Fraude por Anticipo de Préstamo!",
            "Fraude por Anticipo / Falso Crédito",
            "¡No Depositar! Bloquear",
            listOf(
                "Ninguna institución regulada cobra fianza, seguro o gastos de gestión por adelantado para liberar un crédito.",
                "NO deposites en OXXO, Spin, STP ni cuentas de personas físicas.",
                "Verifica la razón social y folio en el Directorio SIPRES de este portal.",
                "Conserva capturas y genera denuncia ante la Policía Cibernética (088)."
            )
        ),
        "montadeudas_extorsion" to CategoryMeta(
            "¡Alerta de Cobranza Extorsiva / Montadeudas!",
            "Montadeudas / Cobranza Ilegítima",
            "No Ceder / Bloquear y Denunciar 088",
            listOf(
                "NO pagues bajo amenazas ni entregues más datos; los montadeudas suelen seguir extorsionando.",
                "Desinstala la app, revoca permisos de contactos/fotos y avisa preventivamente a tus contactos.",
                "La cobranza con amenazas o difamación es un delito (Art. 284 Bis CPF).",
                "Conserva las capturas como prueba y presenta denuncia al 088 o Fiscalía."
            )
        ),
        "paqueteria_aduana" to CategoryMeta(
            "¡Alerta de Smishing de Paquetería / Aduana!",
            "Smishing de Paquetería Falsa",
            "No Abrir Enlace ni Pagar Tarifas",
            listOf(
                "NO ingreses al enlace ni pagues tarifas de \"reenvío\" o \"aduana\" desde un SMS.",
                "Rastrea tu compra únicamente desde el sitio oficial de la tienda o paquetería.",
                "Bloquea y reporta el remitente como spam.",
                "Si diste datos de tarjeta, apágala y solicita reposición a tu banco."
            )
        ),
        "empleo_tareas_falso" to CategoryMeta(
            "¡Alerta de Estafa de Empleo / Tareas Falsas!",
            "Fraude de Empleo / Montalikes",
            "No Responder ni Depositar",
            listOf(
                "Ninguna empresa legítima paga cientos o miles de pesos diarios por dar \"likes\" o suscripciones en WhatsApp/Telegram.",
                "Al principio pueden depositar cantidades pequeñas para ganar confianza y luego exigir \"recargas\" o depósitos grandes.",
                "Bloquea el número (especialmente si proviene de ladas extranjeras).",
                "No compartas tu INE, selfie ni datos bancarios."
            )
        ),
        "gobierno_multas_apoyos" to CategoryMeta(
            "¡Alerta de Suplantación de Gobierno / Multa o Apoyo Falso!",
            "Suplantación Institucional / Gobierno",
            "Verificar Solo en .gob.mx",
            listOf(
                "Los trámites reales del SAT, CFE, IMSS, INFONAVIT, Fotomultas y Bienestar solo se realizan en dominios oficiales \".gob.mx\" o \"cfe.mx\".",
                "NO pagues multas, adeudos ni \"liberación de apoyos\" por enlaces cortos o WhatsApp.",
                "Desconfía de cadenas que piden compartir en 5 grupos para \"activar\" un bono o llenar una barra azul.",
                "Reporta el fraude ante la Policía Cibernética (088)."
            )
        ),
        "tramites_citas_falsas" to CategoryMeta(
            "¡Alerta de Fraude en Trámites, Citas o Retiro AFORE/INFONAVIT!",
            "Citas Falsas SRE / AFORE o INFONAVIT",
            "Usar Solo Portales .gob.mx",
            listOf(
                "La SRE jamás cobra citas de pasaporte por referencias OXXO enviadas por SMS ni WhatsApp.",
                "Retirar tu subcuenta INFONAVIT/Mejoravit mediante gestores informales conlleva comisiones abusivas y riesgos legales.",
                "Agenda únicamente en citas.sre.gob.mx, infonavit.org.mx o directamente en tu AFORE oficial.",
                "No envíes fotos de tu INE, CURP ni NSS a desconocidos."
            )
        ),
        "suplantacion_familiar" to CategoryMeta(
            "¡Alerta de Estafa \"Hola Mamá\" / Familiar Suplantado!",
            "Suplantación Familiar / Aduana EUA",
            "Verificar por Llamada Directa",
            listOf(
                "NO transfieras dinero todavía; llama directamente al número anterior o habitual de tu familiar.",
                "Haz una pregunta personal que solo tu familiar pueda responder (no des nombres ante un \"adivina quién\").",
                "Los estafadores explotan la urgencia emocional para impedir que verifiques.",
                "Reporta y bloquea el nuevo número si se confirma la estafa."
            )
        ),
        "la_patrona_sobre_amarillo" to CategoryMeta(
            "¡Alerta de Estafa \"La Patrona\" / Sobre Amarillo!",
            "La Patrona / Sobre Amarillo",
            "Cuelga y Confirma con tu Jefe",
            listOf(
                "NO busques sobres, efectivo, escrituras ni alhajas ni realices depósitos en OXXO o bancos.",
                "Cuelga inmediatamente y llama directamente al número habitual de tu empleador o patrona.",
                "Los estafadores fingen emergencias legales o bancarias (incluso con voz clonada con IA) para aislarte.",
                "Reporta el número al 088 o SSC-CDMX (55 5242 5100 ext. 5086)."
            )
        ),
        "transferencia_por_error" to CategoryMeta(
            "¡Alerta de Engaño por \"Transferencia por Error\"!",
            "Transferencia por Error SPEI",
            "No Devolver a Terceros / Ir al Banco",
            listOf(
                "NO transfieras ni devuelvas dinero a una cuenta o CLABE distinta a la de origen.",
                "Verifica en el portal oficial CEP de Banxico (banxico.org.mx/cep) si el depósito realmente existe.",
                "Si llegó un depósito desconocido real, pide a tu banco que gestione la devolución oficial.",
                "Evita triangular dinero o confiar únicamente en capturas de comprobantes editadas."
            )
        ),
        "falso_jefe_bec" to CategoryMeta(
            "¡Alerta de Suplantación de Jefe / Fraude BEC!",
            "Falso Jefe / Gift Cards / BEC",
            "Confirmar por Voz / NO Comprar Códigos",
            listOf(
                "NO compres tarjetas de regalo ni envíes códigos o transferencias urgentes sin confirmar por llamada real.",
                "Verifica cualquier cambio de CLABE de proveedor llamando al teléfono registrado previamente.",
                "Revisa el dominio exacto del correo remitente (suelen imitar letras o usar correos gratuitos).",
                "Alerta de inmediato a tu área de seguridad o finanzas."
            )
        ),
        "inversion_cripto_milagro" to CategoryMeta(
            "¡Alerta de Inversión Milagro / Esquema Ponzi!",
            "Fraude de Inversión / Cripto Milagro",
            "No Invertir ni Transferir",
            listOf(
                "Las inversiones con \"rendimientos garantizados\", \"sin riesgo\" o ganancias diarias irreales son fraudes financieros.",
                "PEMEX, CFE y figuras públicas no ofrecen inversiones rápidas por WhatsApp o Telegram.",
                "Verifica en SIPRES si el intermediario está regulado por CNBV/CONDUSEF.",
                "No envíes criptomonedas (USDT/BTC) ni transfieras a \"bots de trading\"."
            )
        ),
        "pig_butchering_romance" to CategoryMeta(
            "¡Alerta de Fraude \"Pig Butchering\" / Estafa Romántica!",
            "Pig Butchering / Romance Cripto",
            "Cortar Contacto / No Enviar Cripto",
            listOf(
                "Corta comunicación si un desconocido \"por error\" te induce a invertir en plataformas de USDT, oro o acciones.",
                "No pagues impuestos ni tarifas aduanales por supuestos paquetes diplomáticos.",
                "Nunca deposites en apps recomendadas por personas conocidas únicamente en redes o apps de citas.",
                "Conserva chats, URLs y wallets para denunciar ante el 088."
            )
        ),
        "agencia_recuperacion_falsa" to CategoryMeta(
            "¡Alerta de Falsa Agencia de Recuperación (Recovery Scam)!",
            "Recovery Scam (Falsa Recuperación)",
            "No Pagar Cuotas ni Dar Datos",
            listOf(
                "Ningún despacho ni \"hacker ético\" puede garantizar recuperar dinero perdido mediante pago previo.",
                "CONDUSEF, Guardia Nacional y Fiscalía jamás cobran cuotas de expediente por recuperar fondos.",
                "Esta estafa revictimiza a quienes ya sufrieron un fraude (alerta oficial CERT-MX).",
                "Denuncia directamente ante el Ministerio Público o al 088."
            )
        ),
        "extorsion_derecho_piso" to CategoryMeta(
            "¡Alerta Crítica de Extorsión / Derecho de Piso!",
            "Extorsión / Derecho de Piso",
            "NO Pagar, Colgar y Llamar al 089 / 911",
            listOf(
                "Mantén la calma, NO pagues ninguna \"cuota\" ni proporciones datos de tu negocio o familia.",
                "En la gran mayoría de casos son llamadas o mensajes masivos sin vigilancia física real.",
                "Si mencionan a un familiar retenido o detenido, intenta contactarlo desde otro teléfono.",
                "Denuncia de forma anónima al 089 o en emergencia llama al 911 / 088."
            )
        ),
        "soporte_redes_baneo" to CategoryMeta(
            "¡Alerta de Phishing de Soporte / Falso Baneo de Redes!",
            "Phishing Meta / Copyright / Baneo",
            "No Apelar en Enlaces Externos",
            listOf(
                "NO abras enlaces de \"apelación\" ni ingreses tu contraseña de Facebook, Instagram o Business Manager.",
                "Revisa avisos reales únicamente dentro del Buzón de Soporte de la app oficial.",
                "Activa verificación en dos pasos con app autenticadora en todas tus redes.",
                "Si ya ingresaste claves, cámbialas y cierra sesiones activas de inmediato."
            )
        ),
        "premio_sorteo_falso" to CategoryMeta(
            "¡Alerta de Premio / Sorteo Falso!",
            "Fraude de Premio o Sorteo Falso",
            "Ignorar y No Pagar Envío",
            listOf(
                "No puedes ganar un sorteo en el que no participaste; nunca pagues \"gastos de envío\" o \"impuestos\" para reclamar un premio.",
                "NO ingreses datos de tarjeta ni compartas el mensaje con tus contactos.",
                "Bloquea el remitente y reporta el enlace."
            )
        ),
        "suscripcion_streaming_falsa" to CategoryMeta(
            "¡Alerta de Phishing de Suscripción / Servicio!",
            "Phishing de Suscripción / Cobro",
            "Verificar Directo en la App Oficial",
            listOf(
                "NO actualices tu tarjeta desde el enlace del mensaje.",
                "Abre directamente la aplicación oficial (Netflix, Apple, PayPal, tu operadora) para confirmar el estado de tu pago.",
                "Si ingresaste tu tarjeta, repórtala y solicita reposición bancaria."
            )
        ),
        "compraventa_falsa" to CategoryMeta(
            "¡Alerta de Estafa en Compraventa / Falso Pago!",
            "Fraude en Compraventa / Cheque Falso",
            "No Entregar sin Saldo Disponible",
            listOf(
                "NO entregues artículos hasta confirmar saldo FIRME y disponible en tu propia app bancaria (no solo captura ni \"salvo buen cobro\").",
                "Desconfía si el comprador dice mandar un Uber/DiDi/chofer sin ver el producto.",
                "Nunca deposites \"apartados\" anticipados sin verificar vendedor y domicilio."
            )
        ),
        "rentas_viajes_boletos_falsos" to CategoryMeta(
            "¡Alerta de Fraude en Renta, Viaje o Boletos Fantasma!",
            "Rentas / Viajes / Boletos Fantasma",
            "No Apartar sin Verificar",
            listOf(
                "NUNCA deposites \"apartado\" para ver un inmueble ni creas en dueños que \"envían llaves por paquetería\".",
                "Compra boletos únicamente en plataformas oficiales (Ticketmaster/Transfer verificado).",
                "Verifica agencias de viajes en el Registro Nacional de Turismo (RNT) antes de transferir.",
                "Desconfía de remates bancarios que exigen anticipos urgentes en OXXO o Spin."
            )
        ),
        "sextorsion_chantaje" to CategoryMeta(
            "¡Alerta de Extorsión / Chantaje Digital!",
            "Sextorsión / Chantaje Digital",
            "NO Pagar y Denunciar al 088",
            listOf(
                "NO pagues ni envíes criptomonedas; es un mensaje masivo de miedo que suele carecer de videos reales.",
                "Cambia tus contraseñas de correo y redes sociales y activa verificación en dos pasos.",
                "Conserva el mensaje/correo como evidencia y denuncia ante la Policía Cibernética (088)."
            )
        ),
        "malware_apk_factura" to CategoryMeta(
            "¡Alerta Crítica de Malware / Archivo Peligroso!",
            "Malware / APK / Factura o Citatorio Falso",
            "NO Descargar ni Instalar",
            listOf(
                "NO descargues ni abras archivos .apk, .exe, .zip, .scr o .bat recibidos por SMS, WhatsApp o correo.",
                "Ni el SAT, ni bancos ni juzgados envían instaladores APK ni ZIP ejecutables por mensajería.",
                "Si instalaste un APK sospechoso, activa modo avión, desinstálalo y cambia tus claves bancarias desde otro equipo.",
                "Reporta el incidente ante la Policía Cibernética (088)."
            )
        ),
        "url_phishing" to CategoryMeta(
            "¡Enlace de Phishing / Alto Riesgo Detectado!",
            "Phishing y Enlace Malicioso",
            "No Abrir Enlace",
            listOf(
                "NUNCA ingreses contraseñas, tokens OTP ni números de tarjeta en este sitio.",
                "No descargues ningún archivo ejecutable (.apk, .exe, .zip).",
                "Si quieres entrar a una institución oficial, escribe la dirección manualmente o usa la app oficial.",
                "Reporta la URL a la Policía Cibernética (088 / Guardia Nacional)."
            )
        ),
        "general" to CategoryMeta(
            "¡Patrones de Riesgo / Posible Estafa Detectada!",
            "Posible Fraude / Ingeniería Social",
            "No Depositar ni Compartir Datos",
            listOf(
                "NO hagas clic en enlaces desconocidos ni realices transferencias bajo presión.",
                "Verifica la identidad del remitente por un canal oficial independiente.",
                "No compartas códigos SMS, contraseñas ni fotografías de tus documentos.",
                "Si sospechas un intento de fraude, bloquea el contacto y reporta al 088."
            )
        )
    )

    // Precompiled regexes for disclaimers, artifacts, ML, and 24 fraud typologies
    private val DISC_1 = Regex("(?:recuerda que\\s+)?[^.!?\\n]{0,40}\\b(?:nunca|jamas)\\s+(?:te\\s+)?(?:pedira|pediremos|solicitara|solicitaremos|requerira|llamara\\s+para\\s+pedir)[^.!?\\n]*", RegexOption.IGNORE_CASE)
    private val DISC_2 = Regex("\\bno\\s+(?:lo\\s+|la\\s+)?compartas\\s+(?:este\\s+|tu\\s+)?(?:codigo|clave|token|nip|otp|contrasena)?\\s*(?:con\\s+nadie|ni\\s+siquiera)[^.!?\\n]*", RegexOption.IGNORE_CASE)
    private val DISC_3 = Regex("\\bni\\s+siquiera\\s+con\\s+(?:personal|ejecutivos|empleados|asesores)[^.!?\\n]*", RegexOption.IGNORE_CASE)
    private val DISC_4 = Regex("\\bsi\\s+no\\s+(?:la\\s+|lo\\s+)?reconoces,\\s*(?:apaga|bloquea|comunicate|llama)[^.!?\\n]{0,90}", RegexOption.IGNORE_CASE)
    private val DISC_5 = Regex("\\bsi\\s+no\\s+(?:la\\s+|lo\\s+)?reconoces(?:\\s+(?:este\\s+|esta\\s+)?(?:movimiento|compra|cargo|retiro|operacion))?[,]?\\s*(?:apaga|bloquea|comunicate(?:\\s+unicamente)?\\s+(?:desde|en|por)\\s+(?:tu\\s+)?app\\s+oficial|llama\\s+al\\s+numero\\s+(?:al\\s+reverso|de\\s+tu\\s+tarjeta))[^.!?\\n]{0,100}", RegexOption.IGNORE_CASE)
    private val DISC_6 = Regex("\\bno\\s+se\\s+(?:solicita|requiere|cobra|pide|necesita)\\s+(?:ningun|ninguna)\\s+(?:pago|deposito|anticipo|cuota|comision)[^.!?\\n]*", RegexOption.IGNORE_CASE)
    private val DISC_7 = Regex("\\bsin\\s+(?:ningun\\s+)?(?:pago|deposito|anticipo)\\s+previo\\b", RegexOption.IGNORE_CASE)

    private val DEFANG_HXXPS = Regex("hxxps://", RegexOption.IGNORE_CASE)
    private val DEFANG_HXXP = Regex("hxxp://", RegexOption.IGNORE_CASE)
    private val DEFANG_DOT_BRACKET = Regex("\\[\\.\\]")
    private val DEFANG_DOT_PAREN = Regex("\\(\\.\\)")
    private val DEFANG_DOT_SLASH = Regex("\\b([a-z0-9\\-]+)\\.\\s*/\\s*([a-z]{2,8})\\b", RegexOption.IGNORE_CASE)
    private val DEFANG_COLON = Regex("\\s*\\[\\s*:\\s*\\]\\s*")

    private val EMAIL_RE = Regex("([a-zA-Z0-9._%+\\-]+@[a-zA-Z0-9.\\-]+\\.[a-zA-Z]{2,24})")
    private val FULL_URL_RE = Regex("\\b((?:https?://|www\\.)[^\\s<>\"'`]+)", RegexOption.IGNORE_CASE)
    private val BARE_URL_RE = Regex("(^|[\\s(\\[{\"'¿¡:])([a-zA-Z0-9](?:[a-zA-Z0-9\\-]{0,61}[a-zA-Z0-9])?(?:\\.[a-zA-Z0-9](?:[a-zA-Z0-9\\-]{0,61}[a-zA-Z0-9])?)*\\.([a-zA-Z]{2,12})(?:/[^\\s<>\"'`)\\]]*)?)")
    private val CLABE_RE = Regex("(?<!\\d)((?:\\d[\\s\\-]?){17}\\d)(?!\\d)")
    private val CARD_RE = Regex("(?<!\\d)((?:\\d{4}[\\s\\-]?){3}\\d{4})(?!\\d)")
    private val WA_PHONE_RE = Regex("wa\\.me/(\\d{10,15})", RegexOption.IGNORE_CASE)
    private val INTL_PHONE_RE = Regex("\\+(\\d{1,3})[\\s\\-().]?(\\d[\\d\\s\\-().]{6,14}\\d)")
    private val MX_PHONE_RE = Regex("(?<!\\d)(?:\\(?(\\d{2,3})\\)?[\\s\\-.]?(\\d{3,4})[\\s\\-.]?(\\d{4}))(?!\\d)")
    private val AMOUNT_RE = Regex("(?:\\$|mxn|usd|pesos)\\s*([0-9]{1,3}(?:,[0-9]{3})+(?:\\.[0-9]{1,2})?|[0-9]{2,7}(?:\\.[0-9]{1,2})?)|([0-9]{1,3}(?:,[0-9]{3})+(?:\\.[0-9]{1,2})?|[0-9]{2,7}(?:\\.[0-9]{1,2})?)\\s*(?:mxn|usd|pesos)", RegexOption.IGNORE_CASE)
    private val CRYPTO_CONTEXT_RE = Regex("\\b(?:usdt|btc|bitcoin|eth|ethereum|wallet|billetera|cripto|trc20|erc20|binance|pago|paga|envia|transfiere|deposita)\\b", RegexOption.IGNORE_CASE)
    private val BTC_BECH32_RE = Regex("\\b(bc1[qpzry9x8gf2tvdw0s3jn54khce6mua7l]{25,59})\\b", RegexOption.IGNORE_CASE)
    private val EVM_WALLET_RE = Regex("\\b(0x[a-fA-F0-9]{40})\\b")
    private val TRC20_RE = Regex("\\b(T[1-9A-HJ-NP-Za-km-z]{33})\\b")
    private val BTC_LEGACY_RE = Regex("\\b([13][1-9A-HJ-NP-Za-km-z]{25,33})\\b")

    private val URL_TRIM_END_RE = Regex("[.,;:!?'\"\\)\\]}>]+$")
    private val URL_APK_EXEC_RE = Regex("\\.(apk|exe|msi|scr|bat|cmd|zip|rar|7z)(?:$|[?#])", RegexOption.IGNORE_CASE)
    private val URL_PHISH_KW_STRONG_RE = Regex("cancelar|desbloque|verify|verificar|login|signin|otp|nip|token|kyc|aduana|multa|fianza|suspendid|bloquead|reembolso|devolucion")
    private val URL_CANDIDATE_TEXT_RE = Regex("^(?:hxxps?|https?)://|^www\\.|^[a-z0-9][a-z0-9\\-]*(?:\\.[a-z0-9\\-]+)+/?", RegexOption.IGNORE_CASE)

    // ML tokenizer regexes
    private val ML_URL_RE = Regex("https?://([a-z0-9.\\-]+)")
    private val ML_RISKTLD_RE = Regex("\\.(?:xyz|top|sbs|site|online|info|cfd|icu|vip|click|link|lat|club|live|cc|shop|buzz)\\b")
    private val ML_SHORTURL_RE = Regex("\\b(?:bit\\.ly|tinyurl\\.com|cutt\\.ly|rb\\.gy|is\\.gd|t\\.ly|shorturl\\.at|ink\\.mx|wa\\.link|acortar\\.link)\\b")
    private val ML_WALLET_RE = Regex("\\b(?:bc1q[a-z0-9]{15,}|0x[a-f0-9]{20,}|t[a-z0-9]{28,})\\b")
    private val ML_CLABE_RE = Regex("\\b\\d{18}\\b")
    private val ML_FOREIGN_LADA_RE = Regex("\\+\\s*(?:62|91|234|855|856|212|254|233|237|225|380|92|27|63|84|95|44)\\b")
    private val ML_MONTO_RE = Regex("\\$\\s*\\d[\\d,.]*")
    private val ML_PLAZO_RE = Regex("\\b\\d+\\s*(?:hrs?|horas?|minutos?|min|dias)\\b")
    private val ML_NON_WORD_RE = Regex("[^a-z0-9_\\s]")

    // Layer 4 typology regexes
    private val MONEY_MENTION_RE = Regex("\\$\\s*\\d|\\b(?:pesos|mxn|usd|dolares|deposito|pago|transferencia|tarifa|cuota|fianza|anticipo|comision|recarga|inversion|multa|adeudo|arancel|impuesto)\\b")
    private val URGENCY_RE_1 = Regex("\\b(?:urgente|de inmediato|inmediatamente|ahora mismo|hoy mismo|en menos de \\d+|ultimas? \\d+ horas?|ultimos? \\d+ minutos?|(?:en|dentro de|antes de|proximas?|ultimas?|solo|quedan|tienes?|damos|plazo de)\\s+(?:menos de\\s+)?\\d+\\s*(?:hrs?|horas?|minutos?|min)|ultimo aviso|ultima oportunidad|fecha limite|antes de que|expira hoy|vence hoy|quedara bloquead|sera suspendid|corte definitivo|en 24\\s*h|en 48\\s*h)\\b")
    private val URGENCY_RE_2 = Regex("(?:^|[^:\\d])\\d+\\s*(?:hrs?|horas?|minutos?)\\s+para\\s+(?:pagar|depositar|confirmar|validar|cancelar|reclamar|evitar|actualizar|responder|liquidar|desbloquear|activar|entregar|completar)\\b")
    private val SECRECY_RE = Regex("\\b(?:no le digas a nadie|no comentes|mantener en secreto|sin avisar|confidencial|exclusivamente por este medio|no cuelgues|no cierres la llamada)\\b")
    private val CTA_SCRUB_1 = Regex("\\bcomunicate\\s+(?:unicamente\\s+)?(?:desde|en|por)\\s+(?:tu\\s+)?app\\s+oficial\\b")
    private val CTA_SCRUB_2 = Regex("\\b(?:apaga|bloquea)\\s+(?:tu\\s+)?tarjeta\\s+(?:desde|en)\\s+(?:tu\\s+)?app\\s+oficial\\b")
    private val ACTION_CTA_RE = Regex("\\b(?:da clic|haz clic|haga clic|click aqui|ingresa aqui|entra aqui|entra a|accede aqui|ingresa a|cancela aqui|actualiza aqui|verifica aqui|revisa aqui|descarga|responde|comunicate|escribe(?:me|nos)? al?|mandame mensaje|envia mensaje|contacta(?:me|nos)|solicitalo|reclama|confirma aqui|paga aqui|link|enlace|siguiente enlace|este enlace)\\b")
    private val WA_TG_CHANNEL_RE = Regex("\\b(?:whatsapp|telegram|por este medio|por este numero|por inbox|por dm|wa\\.me|t\\.me)\\b")
    private val IMPERSONAL_GREETING_RE = Regex("\\b(?:estimado usuario|estimado cliente|apreciable cliente|querido cliente|usuario distinguido|atencion cliente|estimado contribuyente|estimado beneficiario|estimado titular)\\b")
    private val SENSITIVE_URL_CTX_RE = Regex("paquete|envio|aduana|credito|prestamo|multa|sat|cuenta|tarjeta|premio|trabajo|vacante")
    private val COBRANZA_CTX_RE = Regex("prestamo|credito|deuda|adeudo|pago|cobranza|aval|contactos|agenda|embargo|intereses|app|aplicacion|apk|descarga|7 dias|siete dias")
    private val FOREIGN_CTX_ONLY_RE = Regex("trabajo|vacante|reclut|rh|salario|sueldo|likes|tareas|inversion|cripto|bitcoin|usdt|banco|credito|prestamo|premio|sorteo")
    private val FOREIGN_JOB_RE = Regex("trabajo|vacante|reclut|rh|tareas|likes|video|resena")
    private val FREE_EMAIL_CTX_RE = Regex("sat|cfe|banco|credito|prestamo|reclut|rh|rrhh|recursos humanos|notificacion|soporte|juridico|despacho|multa|gobierno|premio")
    private val CASH_CHANNEL_RE = Regex("\\b(?:oxxo|spin|stp|seven eleven|7-?eleven|walmart|farmacia|cuenta personal|cuenta de tercero|a nombre del?\\s+(?:lic|ing|dr|sr|sra|c\\.)|lic\\.|foto del ticket|comprobante del deposito|ticket de pago|spei a nombre de|tarjeta saldazo|transfer\\s*oxxo)\\b")
    private val CASH_TRIGGER_RE = Regex("\\b(?:credito|prestamo|liberar|deposita|transfiere|apartado|cuota|seguro|comision|garantia|multa|fotomulta|aduana|premio|pasaporte|patrona|sobre)\\b")

    private val BANK_ALERT_1 = Regex("\\b(?:cuenta (?:ha sido |fue |esta |sera |quedara )?(?:bloqueada|suspendida|restringida|cancelada|congelada|desactivada|inhabilitada)|tarjeta (?:ha sido |fue |esta )?(?:bloqueada|suspendida|retenida|desactivada)|cuenta empresa|banca empresarial|acceso (?:no autorizado|inusual|sospechoso|restringido)|actividad inusual|movimiento inusual|intento de (?:acceso|inicio de sesion|compra|cargo|transferencia)|cargo (?:no reconocido|sospechoso|por aprobar|retenido|en proceso|de \\$?\\s*\\d)|retiro sin tarjeta|compra (?:no reconocida|retenida|en proceso|de riesgo)|nuevo dispositivo|dispositivo no reconocido|puntos por vencer|bono por vencer|recompensa por vencer|beneficio por vencer|cancelacion de (?:cargo|compra|seguro|tarjeta)|token movil venci|actualizar? (?:tu |tus |la |sus )?(?:app|datos|token|cuenta|informacion bancaria|clave)|banca en linea (?:suspendida|bloqueada))\\b")
    private val BANK_ALERT_2 = Regex("\\b(?:cuenta|tarjeta|banca)\\b[^.!?\\n]{0,35}\\b(?:bloquead|suspendid|restringid|cancelad|congelad)\\w*")
    private val LEGIT_PASSIVE_ALERT_RE = Regex("\\b(?:se realizo una compra|compra aprobada|compra realizada|retiro en cajero|spei recibido|deposito recibido|abono recibido|tu codigo de un solo uso|tu codigo de verificacion|estado de cuenta disponible)\\b")
    private val LEGIT_ACTIVE_DENY_RE = Regex("\\b(?:cancelar|cancela|da clic|haz clic|ingresa aqui|verifica aqui|actualiza|llama al \\d|comunicate al)\\b")
    private val BANK_STRONG_RE = Regex("no reconocid|retiro sin tarjeta|bloquead|suspendid|puntos por vencer|cancelacion|actualizar|cuenta empresa|banca empresarial")
    private val CANCEL_CARGO_1 = Regex("\\b(?:compra|cargo|transferencia|retiro)\\b")
    private val CANCEL_CARGO_2 = Regex("\\b(?:si no la reconoc|no reconoces|para cancelar|cancelar (?:el cargo|la compra|aqui)|rechazar|revertir|evitar el cargo|anular|impugnar)\\b")

    private val OTP_REQ_1 = Regex("\\b(?:enviame|envies|envie|envianos|mandame|mandes|mande|mandanos|pasame|pases|pase|pasanos|comparteme|compartas|comparta|compartenos|dictame|dictes|dicte|dictanos|proporcioname|proporciones|proporcione|proporcionanos|brindanos|dame|des|ingresa|ingreses|introduce|introduzcas|escribe|escribas|captura|teclea|teclees|repite|repitas|confirma|confirmes|confirme|confirmanos|dime|digas|reenvia|reenviame|reenvianos|regresame|regresanos|responde con)\\b[^.!?\\n]{0,55}\\b(?:codigo(?: de verificacion| sms| de 6 digitos| de seguridad| otp| temporal)?|clave(?: dinamica| interbancaria| de acceso| token)?|token|nip|cvv|pin|contrasena|password|firma electronica|e\\.?firma|fiel)\\b")
    private val OTP_REQ_2 = Regex("\\b(?:te\\s+(?:mande|envie)|se\\s+me\\s+(?:mando|envio|fue)|me\\s+equivoque\\s+de\\s+numero|por\\s+(?:error|equivocacion)|llego)\\b[^.!?\\n]{0,65}\\b(?:codigo(?:\\s+de\\s+6\\s+(?:digitos|cifras)|\\s+de\\s+verificacion|\\s+sms|\\s+whatsapp)?|(?:numero|numerito|clave|pin)\\s+de\\s+6\\s+(?:digitos|cifras))\\b")
    private val OTP_REQ_3 = Regex("\\b(?:(?:codigo|numero|numerito|clave|pin)\\s+de\\s+6\\s+(?:digitos|cifras))\\b[^.!?\\n]{0,90}\\b(?:pasamelo|me\\s+lo\\s+pasas|me\\s+la\\s+pasas|enviamelo|me\\s+lo\\s+envias|mandamelo|me\\s+lo\\s+mandas|reenviamelo|regresamelo|compartelo|dictamelo|porfa|por favor|urgente)\\b")
    private val OTP_REQ_4 = Regex("\\b(?:foto(?:grafia)? de tu (?:ine|ife|tarjeta|credencial|pasaporte))\\b")
    private val OTP_REQ_5 = Regex("\\b(?:necesitamos tu (?:nip|cvv|token|otp|codigo|contrasena)|para validar tu identidad.*(?:nip|cvv|token|otp|codigo|contrasena|ine))\\b")
    private val WA_HIJACK_RE = Regex("\\b(?:por error|por equivocacion|me equivoque|grupo de la colonia|grupo vecinal|zoom|whatsapp|6 digitos|6 cifras|pasamelo|me lo pasas|reenviar)\\b")
    private val REMOTE_ACCESS_RE = Regex("\\b(?:anydesk|teamviewer|rustdesk|quicksupport|supremo|alpemix|acceso remoto|comparte(?:me)? tu pantalla|cuenta espejo|cuenta segura|cuenta de resguardo|boveda de resguardo|traslada(?:r)? (?:tus|los) fondos|resguardar tu dinero)\\b")

    private val ADVANCE_FEE_RE = Regex("\\b(?:fianza|anticipo|deposito (?:previo|en garantia|de garantia|reembolsable|inicial|para liberar|por apertura|de validacion|de activacion)|comision (?:por apertura|de apertura|de liberacion|de gestion|administrativa|anticipada)|pago (?:unico|previo|inicial|anticipado|por adelantado|de seguro|de fianza|de poliza|de validacion|de activacion|de gestoria)|gastos (?:de gestion|administrativos|notariales|de apertura|de escrituracion|legales|de envio de cheque)|cuota de (?:activacion|liberacion|apertura|seguro|validacion|gestion)|seguro (?:de credito|de vida obligatorio|de prestamo|del prestamo)|validacion de cuenta|liberar (?:los |el |tu |sus )?(?:fondos|cheque|credito|prestamo|monto|capital|dinero)|para (?:liberar|desembolsar|entregar|depositar) (?:tu|el|su) (?:credito|prestamo|dinero|cheque|fondo)|garantia reembolsable|enganche para liberar)\\b")
    private val NON_LOAN_ADVANCE_RE = Regex("\\b(?:remate bancario|departamento|renta|concierto|boletos?|viaje|paquete vacacional|sobre amarillo|patrona|recuperar tu dinero|expediente|pasaporte|sre|cita)\\b")
    private val MIRACLE_LOAN_RE = Regex("\\b(?:sin (?:revisar |consultar |checar )?buro|buro no importa|no revisamos buro|sin aval|sin comprobante(?:s)? de ingresos|100%\\s*garantizado|aprobacion (?:garantizada|inmediata|en minutos|sin requisitos)|(?:prestamo|credito)(?:s)?\\s+(?:inmediato|express|rapido|pre-?aprobado|autorizado)|(?:prestamo|credito)[^.!?\\n]{0,30}\\b(?:ya fue|ha sido|esta|quedo)\\s+(?:pre-?)?(?:aprobado|autorizado)|tasa del? [012](?:\\.\\d+)?%\\s*(?:mensual|fija)|dinero rapido|en menos de \\d+ minutos.*(?:deposito|credito|prestamo))\\b")

    private val MONTADEUDAS_THREAT_RE = Regex("\\b(?:(?:tu|tus|la|los)\\s+(?:agenda|contactos|lista de contactos|directorio|familiares|referencias|companeros de trabajo)|enviar(?:emos|an)? (?:tu |su |las )?fotos?|fotos? (?:editadas|alteradas|intimas|comprometedoras)|difamacion|boletinar|quemar(?:te|lo|la)? en redes|exhibir(?:te|lo|la)?|deudor (?:fraudulento|moroso|peligroso)|estafador.*contactos|te dejo como aval|como aval de su adeudo|grupo de cobranza)\\b")
    private val MONTADEUDAS_20_A = Regex("\\b(?:ya te depositamos|te depositaron sin pedirlo|deposito automatico|sin papeleo)\\b")
    private val MONTADEUDAS_20_B = Regex("\\b(?:en\\s+\\d+\\s+dias|liquidar|doble|intereses|contactos|estafador|notificaremos)\\b")
    private val FAKE_LEGAL_THREAT_RE = Regex("\\b(?:aviso (?:urgente )?extrajudicial|orden de (?:aprehension|arresto|detencion|embargo)|embargo (?:inmediato|precautorio|domiciliario|manana|en \\d+ horas?)|con (?:la )?fuerza publica|cerrajero|vamos a (?:tu|su) domicilio|acudir(?:emos)? a (?:tu|su) (?:domicilio|trabajo)|carcel|prision|denuncia penal por fraude|proceso penal|demanda penal|despacho juridico extrajudicial|bloqueo de cuentas bancarias por adeudo|ultimo aviso antes de embargo|notificacion de embargo)\\b")
    private val ABUSIVE_DEMAND_1 = Regex("\\b(?:paga(?:me)? (?:ya|perro|rata|estafador|muerto de hambre|hijo de|pend\\w+|cabr\\w+)|maldit\\w+|ratero|ladron|basura|te vamos a romper|te vamos a buscar|ya sabemos donde vives|cuida a tu familia)\\b")
    private val ABUSIVE_DEMAND_2 = Regex("\\b(?:paga|deuda|adeudo|dinero|deposita|liquida|transfer|prestamo|vencid|hoy)\\b")

    private val PACKAGE_TERMS_RE = Regex("\\b(?:paquete|envio|guia(?: de rastreo)?|numero de guia|aduana|almacen|centro de distribucion|mensajeria|paqueteria|parcel|correos de mexico|sepomex|estafeta|dhl|fedex|ups|paquetexpress|j&t|redpack)\\b")
    private val PACKAGE_ISSUE_RE = Regex("\\b(?:entrega (?:fallida|suspendida|pendiente|detenida|no completada|pausada)|no (?:se )?pudo (?:entregar|realizar la entrega)|direccion (?:incompleta|incorrecta|erronea|no valida|invalida|faltante)|falta (?:el )?numero exterior|datos de entrega|retenid[oa] en (?:aduana|almacen)|paquete (?:retenido|bloqueado|detenido|suspendido|en espera)|tarifa de (?:reenvio|aduana|envio|entrega|liberacion)|arancel(?:es)?|impuesto aduanal|sera devuelt[oa]|regresado al remitente|actualizar? (?:tu |la )?direccion|reprogramar (?:la )?entrega|confirmar (?:tu |la )?direccion)\\b")
    private val DIPLOMATIC_ROMANCE_RE = Regex("\\b(?:paquete diplomatico|capitan|mision de paz|plataforma petrolera|mi amor|querida)\\b")
    private val FAMILY_AIRPORT_RE = Regex("\\b(?:hola\\s+(?:tio|tia|mama|papa|abue|abuela|prima|primo)|adivina quien|vengo (?:viajando )?de estados unidos|maletas (?:de|con) regalos)\\b")

    private val JOB_TERMS_RE = Regex("\\b(?:reclutador\\w*|recursos humanos|\\brh\\b|\\brrhh\\b|departamento de rh|vacante|oportunidad laboral|oferta de (?:trabajo|empleo)|trabajo (?:desde casa|remoto|en linea|de medio tiempo|por internet|desde tu celular)|medio tiempo|tiempo parcial|ingresos? extra|sin experiencia|gana(?:r)? dinero desde)\\b")
    private val TASK_TERMS_RE = Regex("\\b(?:(?:da|dar(?:le)?|dando|dejar|dejando|hacer|haciendo)\\s+(?:likes?|me gusta|resenas?)|resenas?|califica(?:r|ndo) (?:productos|hoteles|tiendas|restaurantes)|(?:ver|viendo) videos|seguir cuentas|suscribirte|tareas? (?:diarias|sencillas|faciles|online|en linea|vip)|comisiones diarias|likes? en (?:tiktok|youtube|instagram|facebook)|valorar productos|pedidos en linea.*comision|recarga(?:s)?.*comision|montalikes)\\b")
    private val UNREAL_PAY_RE = Regex("\\b(?:\\$?\\s*(?:[5-9]\\d{2}|[1-9],?\\d{3,})\\s*(?:pesos|mxn)?\\s*(?:al dia|diarios?|por dia|por hora|a la semana|semanales?)|(?:pago|sueldo|ganancia(?:s)?)\\s+(?:diario|diaria|diarios|diarias|semanal|por dia)\\s+(?:de|desde|entre)\\s+\\$?\\s*(?:[5-9]\\d{2}|[1-9],?\\d{3,})|(?:hasta|entre)\\s*\\$?\\s*(?:[5-9]\\d{2}|[1-9],?\\d{3,})\\s*(?:a\\s*\\$?\\s*\\d{1,2},?\\d{3})?\\s*(?:pesos|mxn)?\\s*(?:diarios?|al dia))\\b")

    private val GOV_ISSUE_RE = Regex("\\b(?:saldo a favor|devolucion (?:de impuestos|fiscal|sat|aprobada|pendiente)|reembolso fiscal|buzon tributario|adeudo fiscal|credito fiscal|multa(?:s)? (?:pendiente|por pagar|de transito|no pagada|por camara)|fotomulta(?:s)?|fotoinfraccion(?:es)?|sobrepaso el limite de velocidad|infraccion(?:es)? (?:pendiente|no pagada|vehicular)|suspension de licencia|embargo fiscal|corte (?:de luz|de servicio|de energia|programado)|servicio (?:sera )?cortado|recibo vencido|tarjeta (?:de )?bienestar|bono (?:de |mujer )?(?:bienestar|gobierno|apoyo)|mujeres con bienestar|apoyo economico (?:de|del) gobierno|beca (?:rita cetina|benito juarez)|registro abierto.*(?:beca|bono)|pension.*actualiza|deposito del? bienestar|inapam|comparte este enlace en \\d+ grupos|barra (?:se ponga )?azul)\\b")
    private val GOV_FALLBACK_RE = Regex("\\b(?:fotomulta|fotoinfraccion|multa por camara|limite de velocidad|devolucion de impuestos|saldo a favor|buzon tributario|corte de luz|bono mujer bienestar|bono bienestar|tarjeta bienestar|apoyo del gobierno|rita cetina|benito juarez|barra se ponga azul)\\b")

    private val SRE_VISA_1 = Regex("\\b(?:pasaporte(?: mexicano)?|secretaria de relaciones exteriores|\\bsre\\b|visa americana|licencia(?:s)? permanente(?:s)?|placas|verificacion vehicular)\\b")
    private val SRE_VISA_2 = Regex("\\b(?:cita|pre-?reservada|adelantamos|pago de derechos|oxxo|referencia|deposita|gestoria|sin filas|sin examen|envio a domicilio|apartar tu lugar|whatsapp)\\b")
    private val AFORE_1 = Regex("\\b(?:infonavit|mejoravit|subcuenta|afore|desempleo imss)\\b")
    private val AFORE_2 = Regex("\\b(?:en efectivo|retir[ao](?:r)? (?:tu|el|en)|saca el dinero|libera(?:r)? tu credito|100%|sin comprar casa|en 24 horas|whatsapp|comision baja|manda(?:nos)? tu nss)\\b")
    private val AFORE_URG_RE = Regex("en efectivo|sin filas|sin examen")

    private val FAMILY_GREETING_RE = Regex("\\b(?:hola\\s+(?:mama|papa|mami|papi|tia|tio|abuela|abuelo|abue|prima|primo|hermano|hermana|ma|pa)|soy tu (?:hijo|hija|sobrino|sobrina|primo|prima|hermano|hermana))\\b")
    private val PHONE_CHANGE_RE = Regex("\\b(?:cambie de numero|nuevo numero|se me (?:rompio|cay[oó]|mojo|descompuso|perdio|robo) el (?:cel|celular|telefono)|me quede sin telefono|este es mi numero (?:nuevo|temporal)|no puedo (?:entrar|acceder) a mi (?:banca|app)|bloqueada mi cuenta|estoy en el hospital|tuve un accidente|me detuvieron)\\b")
    private val US_ADUANA_RE = Regex("\\b(?:adivina quien|vengo (?:viajando )?de estados unidos|del norte|maletas (?:de|con) regalos|me detuvieron en (?:la )?aduana|me agarro migracion|liberar el equipaje)\\b")
    private val MONEY_ASK_RE = Regex("\\b(?:prestam\\w*|transfier\\w*|deposit\\w*|necesito \\$?\\d|me puedes (?:prestar|transferir|depositar|apoyar|hacer un paro|mandar)|me piden \\$?\\d|urgencia|emergencia|manana te lo (?:regreso|pago|devuelvo)|al rato te lo pago|no le digas a)\\b")

    private val PATRONA_PERSONA_RE = Regex("\\b(?:tu patrona|la patrona|la senora tu patrona|tu jefe|el patron|el licenciado de tu jefe|la doctora/patrona|tu jefa)\\b")
    private val PATRONA_ACTION_RE = Regex("\\b(?:sobre amarillo|sobre cafe|sobre escondido|recamara principal|closet|caja fuerte|alhajas|joyas|relojes|escrituras|emergencia legal|problema fiscal|no le avises al senor|no le llames a mi esposo|no le comentes a ningun vecino)\\b")
    private val SOBRE_AMARILLO_RE = Regex("\\bsobre amarillo\\b")
    private val SOBRE_CTX_RE = Regex("\\b(?:alhajas|deposita|banco|recamara|embargar|patrona|jefe)\\b")

    private val WRONG_TRANSFER_RE = Regex("\\b(?:por error te (?:transferi|deposite|mande)|te (?:transferi|deposite|mande)[^.!?\\n]{0,30}por error|transferencia por error|me equivoque al (?:teclear|transferir)|me confundi de contacto.*(?:mande|deposite|transferi)|deposito mio.*no era para ti|devolucion spei erroneo)\\b")
    private val REDIRECT_RETURN_RE = Regex("\\b(?:devolver|regresame|regresar(?:los|me)?|reintegre|otra cuenta|esta cuenta|esta clabe|clabe alternativa|no puedo cancelar el spei|medicina de mi mama|operacion de mi hijo|emergencia en el hospital|comprobante)\\b")

    private val BOSS_PERSONA_RE = Regex("\\b(?:soy el director|director general|soy tu jefe|soy el gerente|direccion de compras|requerimiento ejecutivo)\\b")
    private val BOSS_LURE_RE = Regex("\\b(?:junta importante|no puedo hablar|reunion con socios|no puedo contestar|tarjetas? de regalo|gift cards?|codigos raspa|cambio.*cuenta bancaria de proveedor|cambiamos nuestra cuenta|nueva cuenta|no le comentes a contabilidad|manten esto en secreto|no digas nada en administracion)\\b")
    private val GIFT_CARD_RE = Regex("\\b(?:tarjetas? de regalo|gift cards?)\\b")
    private val GIFT_CARD_CTX_RE = Regex("\\b(?:foto de los codigos|pines atras|no le comentes|junta|director|jefe|gerente|urgente|ahora mismo)\\b")

    private val INVEST_TERMS_RE = Regex("\\b(?:duplica|triplica|multiplica)\\s+(?:tu dinero|tu capital|tu inversion)|rendimientos?\\s+(?:garantizados?|seguros?|fijos?|diarios?)|sin riesgo|100%\\s*seguro|ganancias?\\s+(?:diarias?|semanales?|garantizadas?|aseguradas?)|bot de trading|grupo vip (?:de )?(?:telegram|whatsapp|senales|inversion)|senales de trading|trading automatico|plataforma de inversion|acciones de (?:pemex|cfe|carlos slim|amazon|tesla|mercadolibre)|invierte \\$?\\d+.*gana(?:s|ras)? \\$?\\d+|flor de la abundancia|telar de la abundancia|tanda digital|sistema ponzi|libertad financiera.*(?:whatsapp|telegram)\\b")
    private val CRYPTO_COMBO_1 = Regex("\\b(?:usdt|bitcoin|btc|ethereum|cripto(?:moneda|s)?|binance|wallet|billetera)\\b")
    private val CRYPTO_COMBO_2 = Regex("\\b(?:ganancia|rendimiento|duplica|triplica|garantizad|grupo vip|inversion|retira|deposito|bot|trading|asesor|telegram|whatsapp)\\b")

    private val PIG_OPENER_1 = Regex("\\b(?:me equivoque de numero|guarde mal el contacto|te conozco de la conferencia|eres el arquitecto|eres el doctor)\\b")
    private val PIG_OPENER_2 = Regex("\\b(?:que amable eres|que buena persona|que simpatico|manejo inversiones|usdt|oro|acciones extranjeras|futuros de oro|app privada|te enseno mi app)\\b")
    private val PIG_WITHDRAW_RE = Regex("\\b(?:retirar tus.*ganancias.*(?:oro|cripto|usdt)|impuesto fiscal en.*(?:usdt|wallet|t[a-z0-9]{25}))\\b")

    private val RECOVERY_CLAIM_RE = Regex("\\b(?:recuperacion de activos|recuperar tu dinero|recuperamos dinero estafado|recuperan tu saldo|devolucion de capital defraudado|hackers? eticos?|fuiste victima de fraude|perdiste dinero con montadeudas|carpeta tecnica de rastreo|dinero congelado por fraude)\\b")
    private val RECOVERY_FEE_RE = Regex("\\b(?:expediente|honorarios|cuota de tramite|impuesto|respaldo de|avalada por|avalado por|condusef|fiscalia|interpol|policia cibernetica|guardia nacional|cubre \\$?\\d|deposita \\$?\\d)\\b")

    private val CARTEL_THREAT_RE = Regex("\\b(?:comandante del cartel|cartel de la plaza|jefe de plaza|grupo operativo de la plaza|derecho de piso|cuota de proteccion|cuota de seguridad|tenemos ubicados tu negocio|sabemos donde trabajas|horario de tus hijos|te tenemos vigilado|habra consecuencias|no cuelgues ni avises a la policia)\\b")
    private val VIRTUAL_KIDNAP_1 = Regex("\\b(?:tenemos a tu hijo|tenemos detenido a tu familiar|encerrado en la camioneta|no llames al 911|manten la linea abierta)\\b")
    private val VIRTUAL_KIDNAP_2 = Regex("\\b(?:deposita|manda|oxxo|clabe|dinero|consignarlo|soltemos|cuenta)\\b")

    private val META_PLATFORM_RE = Regex("\\b(?:meta|facebook|instagram|tiktok|whatsapp business|business manager)\\b")
    private val META_THREAT_RE = Regex("\\b(?:derechos de autor|copyright|propiedad intelectual|normas comunitarias|sera eliminada permanentemente|cierre definitivo|cuenta sera restringida|solicite una apelacion|apelacion inmediata|insignia de verificacion azul|copyright strike)\\b")

    private val PRIZE_TERMS_RE = Regex("\\b(?:felicidades[,!\\s]+(?:has )?ganaste|eres (?:el |la |uno de los )?(?:afortunado )?ganador|fuiste seleccionad[oa]|haz ganado|has resultado ganador|ganaste un(?:a)?\\s+(?:iphone|samsung|macbook|auto|coche|moto|viaje|tarjeta de regalo|bono|premio)|tarjeta de regalo.*(?:sorteo|aniversario|ganaste|encuesta)|aniversario\\s+(?:de\\s+)?(?:walmart|liverpool|amazon|soriana|oxxo|shein|coca|pemex|coppel|costco)|reclama(?:r)? tu (?:premio|recompensa|regalo|bono)|paga(?:r)? solo el envio|cubre solo el envio|sorteo oficial|loteria internacional)\\b")
    private val SUB_ISSUE_RE = Regex("\\b(?:pago (?:fue )?rechazado|no (?:se )?pudo (?:procesar|renovar|cobrar) (?:tu|el) (?:pago|suscripcion|membresia)|membresia (?:ha sido )?(?:suspendida|cancelada|pausada|bloqueada)|suscripcion (?:suspendida|vencida|cancelada|pausada|por vencer)|cuenta (?:de )?(?:netflix|disney|spotify|prime|apple|icloud|google one|paypal|telcel|telmex|izzi|totalplay)\\s*(?:ha sido )?(?:suspendida|bloqueada|restringida)|almacenamiento (?:de |en la nube )?(?:icloud|google|nube)?\\s*(?:esta )?(?:lleno|al limite)|actualiza(?:r)? (?:tu |el )?(?:metodo de pago|tarjeta|facturacion)|renueva tu (?:cuenta|plan)|evita la suspension|factura vencida)\\b")
    private val SUB_FALLBACK_RE = Regex("suscripcion|membresia|almacenamiento|streaming")

    private val RESALE_SCAM_RE = Regex("\\b(?:salvo buen cobro|cheque (?:de caja|certificado|ya depositado)|te mando (?:un |al )?(?:uber|didi|chofer|repartidor|mensajero|encomienda)|mando a recoger(?:lo)?|ya te (?:deposite|hice la transferencia).*(?:aparece|refleja|retenido|liber)|captura de(?:l)? (?:comprobante|spei|deposito).*(?:entrega|entreg)|deposito de apartado|apartar el (?:auto|coche|articulo)|pago en garantia por (?:mercado libre|segunda mano|marketplace)|(?:auto|camioneta|moto).*seminuevo.*apartado|solo apartamos con deposito anticipado)\\b")

    private val RENTAL_1 = Regex("\\b(?:departamento|casa|loft|cuarto|inmueble)\\b")
    private val RENTAL_2 = Regex("\\b(?:enviarte las llaves|llaves por paqueteria|vivo fuera de la ciudad|deposito de apartado|apartado reembolsable|apartalo hoy|agendar visita necesito primero)\\b")
    private val FORECLOSURE_1 = Regex("\\bremate bancario\\b")
    private val FORECLOSURE_2 = Regex("\\b(?:anticipo|apartado|aparta(?:la|lo)?|deposita|60%\\s*abajo|oxxo|spin)\\b")
    private val TICKETS_1 = Regex("\\b(?:boletos?|entradas?)\\b")
    private val TICKETS_2 = Regex("\\b(?:ticketmaster transfer|estadio gnp|foro sol|auditorio nacional|corona capital|vive latino|formula 1|reventa garantizada|me sobraron)\\b")
    private val TICKETS_3 = Regex("\\b(?:apartado|aparta|deposita|50%|spin|oxxo|transferencia|muchos interesados)\\b")
    private val TRAVEL_1 = Regex("\\b(?:paquete vacacional|todo incluido|vuelos y hotel)\\b")
    private val TRAVEL_2 = Regex("\\b(?:ultimos lugares|anticipo urgente|deposita|oxxo|clabe|spin|cancun|los cabos|acapulco|mazatlan)\\b")

    private val SEXTORTION_RE = Regex("\\b(?:he hackeado (?:tu|su) (?:dispositivo|correo|telefono|pc|computadora|camara)|tengo (?:acceso a tu camara|videos? (?:intimos|tuyos|privados)|fotos? (?:intimas|privadas))|spyware|pegasus|malware.*(?:camara|video)|grabado(?:s)? con tu camara|enviar(?:e|emos) (?:el video|las fotos) a (?:todos )?tus contactos|paga(?:r)?.*(?:bitcoin|btc|usdt).*(?:48 horas|24 horas|borrar)|tu contrasena (?:es|era)|difunda tus fotos privadas)\\b")

    private val MALWARE_EXT_RE = Regex("\\.(?:apk|zip|exe|msi|scr|bat|cmd|rar)(?:$|[?#\\s,.;])", RegexOption.IGNORE_CASE)
    private val MALWARE_LURE_RE = Regex("\\b(?:factura|cfdi|comprobante|spei|citatorio|juzgado|ministerio publico|foto.*multa|infraccion|actualizacion.*banca|app de seguridad|instala(?:la)? en tu android|descargue y ejecute)\\b")
    private val MALWARE_ACTION_RE = Regex("\\b(?:descarg|instal|abr[ae]|ejecut)\\w*")

    private val PASSIVE_TXN_RE = Regex("\\b(?:se realizo una compra|compra aprobada|compra realizada|compra por|retiro en cajero|retiro por|spei recibido|deposito recibido|abono recibido|estado de cuenta disponible|tu pedido (?:ha sido enviado|fue entregado|va en camino)|en camino.*amazon|tu codigo de (?:un solo uso|verificacion)|si reconoces esta operacion no necesitas hacer nada|gracias por tu pago|recibimos tu cargo domiciliado|confirmacion oficial de cita|no se solicita ningun pago)\\b")
    private val LEGIT_MARKERS_RE = Regex("\\b(?:terminacion\\s*\\d{4}|clave de rastreo|no necesitas hacer nada|nunca te pedira|jamas te solicitara|no (?:lo )?compartas con nadie|apaga tu tarjeta.*app|desde tu app oficial|no se solicita ningun pago|saludos cordiales|tramites son gratuitos|ya recibi la transferencia|ya llegue bien|fui al oxxo a comprar)\\b")
    private val HARD_LEGIT_RE = Regex("\\b(?:ya recibi la transferencia|recibo firmado|ventanilla del banco|declaracion del sat.*orden|revis.*boletos.*app de ticketmaster|aforemovil|cooperacion del regalo|numero de factura|reservacion de hotel)\\b")
    private val IMG_RISK_NAME_RE = Regex("fianza|anticipo|deposito|embargo|extorsion|amenaza|montadeudas|apk|deudor|phishing|estafa|fraude")

    private val CHAT_URL_ONLY_RE = Regex("^(?:(?:analiza|analizame|revisa|revisame|checa|verifica|es\\s+seguro|es\\s+confiable)\\s*:?\\s*)?((?:hxxps?://|https?://|www\\.)\\S+|[a-z0-9][a-z0-9\\-]*(?:\\.[a-z0-9\\-]+)+/\\S*)$", RegexOption.IGNORE_CASE)
    private val CHAT_EXPLICIT_RE = Regex("^(?:analiza|analizame|revisa|revisame|checa|me\\s+lleg[oó]\\s+(?:este|el)\\s+(?:mensaje|sms|texto|correo|whatsapp)|me\\s+mandaron|me\\s+enviaron|recib[ií]\\s+(?:este|un)\\s+(?:mensaje|sms|correo))[^:]{0,45}:\\s*([\\s\\S]{15,})$", RegexOption.IGNORE_CASE)
    private val CHAT_BROAD_KW_RE = Regex("(fianza|anticipo|deposit|oxxo|spin|stp|pre-?aprobad|felicidades|liberar|gastos de gestion|sin buro|garantizad|deudor|embargo|urgente|clic|enlace|link|apk|codigo|otp|nip|cuenta suspendida|cuenta bloqueada|cuenta empresa|tarjeta terminacion|transferencia|clabe|aval|contactos|agenda|ultimo aviso|demanda|ganaste|premio|paquete|aduana|correos de mexico|estafeta|dhl|fedex|fotomulta|fotoinfraccion|multa por camara|bono mujer bienestar|rita cetina|saldo a favor|buzon tributario|netflix|hola mama|hola papa|cambie de numero|adivina quien|sobre amarillo|patrona|transferencia por error|por error te|tarjetas? de regalo|gift card|junta importante|likes|resenas|tareas|usdt|bitcoin|anydesk|cuenta espejo|recuperacion de activos|hackers? eticos?|derecho de piso|cartel|cuota de proteccion|derechos de autor|copyright|apelacion|pasaporte|sre|mejoravit|afore|ticketmaster|llaves por paqueteria|remate bancario|apartado|pegasus|citatorio|factura_sat|ink\\.mx)")

    fun normalizeText(str: String?): String {
        val raw = str ?: ""
        return Normalizer.normalize(raw, Normalizer.Form.NFD)
            .replace(COMBINING_MARKS_RE, "")
            .lowercase(Locale.ROOT)
            .replace(WS_RE, " ")
            .trim()
    }

    private fun mapConfusables(str: String): String {
        val sb = StringBuilder(str.length)
        for (ch in str) {
            sb.append(HOMOGLYPH_MAP[ch] ?: ch)
        }
        return sb.toString()
    }

    private fun deobfuscateToken(token: String): String {
        if (!HAS_LATIN_RE.containsMatchIn(token) || !HAS_DIGIT_RE.containsMatchIn(token)) return token
        return token
            .replace('0', 'o')
            .replace('1', 'i')
            .replace('3', 'e')
            .replace('4', 'a')
            .replace('5', 's')
            .replace('7', 't')
            .replace('8', 'b')
            .replace('@', 'a')
            .replace('$', 's')
    }

    fun deobfuscateText(raw: String?): DeobfuscationResult {
        val original = raw ?: ""
        val invisibleCount = INVISIBLE_CHAR_RE.findAll(original).count()
        val stripped = original.replace(INVISIBLE_CHAR_RE, "")

        val hasLatin = HAS_LATIN_RE.containsMatchIn(stripped)
        val hasConfusable = CONFUSABLE_SCRIPT_RE.containsMatchIn(stripped)
        val hasHomoglyphs = hasLatin && hasConfusable

        val nfkc = Normalizer.normalize(stripped, Normalizer.Form.NFKC)
        val hasFancyUnicode = nfkc != stripped && HAS_ALNUM_RE.containsMatchIn(nfkc) && !PLAIN_SAFE_CHARS_RE.matches(stripped)

        val unhomoglyphed = mapConfusables(nfkc)
        val norm = normalizeText(unhomoglyphed)

        val spacedMatches = linkedSetOf<String>()
        val collapsedSpaced = SPACED_WORD_RE.replace(norm) { m ->
            val lead = m.groupValues[1]
            val seq = m.groupValues[2]
            val compact = seq.replace(Regex("[\\s.\\-_]+"), "")
            if (compact.length >= 3 && SCAM_TOKENS_FOR_OBFUSCATION.any { tok -> compact == tok || compact.contains(tok) }) {
                spacedMatches.add(compact)
                lead + compact
            } else {
                m.value
            }
        }

        val leetMatches = linkedSetOf<String>()
        val deobf = LEET_TOKEN_RE.replace(collapsedSpaced) { m ->
            val tok = m.value
            if (FOLIO_LIKE_RE.matches(tok)) return@replace tok
            val candidate = deobfuscateToken(tok)
            if (candidate != tok) {
                val lowerCand = candidate.lowercase(Locale.ROOT)
                val lowerTok = tok.lowercase(Locale.ROOT)
                if (SCAM_TOKENS_FOR_OBFUSCATION.any { st -> lowerCand == st || (st.length >= 5 && lowerCand.contains(st) && !lowerTok.contains(st)) }) {
                    leetMatches.add("$tok→$lowerCand")
                    return@replace lowerCand
                }
            }
            tok
        }

        return DeobfuscationResult(
            original = original,
            cleaned = unhomoglyphed,
            norm = norm,
            deobf = deobf,
            invisibleCount = invisibleCount,
            hasHomoglyphs = hasHomoglyphs,
            hasFancyUnicode = hasFancyUnicode,
            spacedMatches = spacedMatches.toList(),
            leetMatches = leetMatches.toList()
        )
    }

    fun scrubAntiPhishingDisclaimers(text: String): String {
        return text
            .replace(DISC_1, " ")
            .replace(DISC_2, " ")
            .replace(DISC_3, " ")
            .replace(DISC_4, " ")
            .replace(DISC_5, " ")
            .replace(DISC_6, " ")
            .replace(DISC_7, " ")
            .replace(WS_RE, " ")
            .trim()
    }

    fun validateClabeCheckDigit(digits: String?): Boolean {
        val clean = (digits ?: "").filter { it.isDigit() }
        if (clean.length != 18) return false
        val weights = intArrayOf(3, 7, 1)
        var sum = 0
        for (i in 0 until 17) {
            val d = clean[i].digitToIntOrNull() ?: return false
            sum += (d * weights[i % 3]) % 10
        }
        val expected = (10 - (sum % 10)) % 10
        return expected == clean[17].digitToIntOrNull()
    }

    private fun levenshtein(a: String, b: String): Int {
        if (a == b) return 0
        if (a.isEmpty()) return b.length
        if (b.isEmpty()) return a.length
        if (abs(a.length - b.length) > 2) return 99
        val prev = IntArray(b.length + 1) { it }
        val curr = IntArray(b.length + 1)
        for (i in 1..a.length) {
            curr[0] = i
            for (j in 1..b.length) {
                val cost = if (a[i - 1] == b[j - 1]) 0 else 1
                curr[j] = min(min(curr[j - 1] + 1, prev[j] + 1), prev[j - 1] + cost)
            }
            curr.copyInto(prev)
        }
        return prev[b.length]
    }

    fun getRegistrableDomain(hostname: String?): String {
        val host = (hostname ?: "").lowercase(Locale.ROOT).trimEnd('.')
        if (host.isEmpty()) return ""
        if (IPV4_RE.matches(host) || host.contains(':')) return host
        val parts = host.split('.').filter { it.isNotEmpty() }
        if (parts.size <= 2) return parts.joinToString(".")
        val lastTwo = parts.takeLast(2).joinToString(".")
        return if (lastTwo in MULTI_PART_TLDS && parts.size >= 3) {
            parts.takeLast(3).joinToString(".")
        } else {
            lastTwo
        }
    }

    private data class IndexedSipresEntity(
        val entity: SipresEntity,
        val normName: String,
        val normSocial: String,
        val nameWordRe: Regex?
    )

    private class SipresIndexCache(
        val source: List<SipresEntity>,
        val size: Int,
        val entities: List<IndexedSipresEntity>,
        val allOfficialDomains: Set<String>
    )

    private data class IndexedLoanApp(
        val app: LoanAppRecord,
        val candidates: List<Pair<String, Regex>>
    )

    private class AppsIndexCache(
        val source: List<LoanAppRecord>,
        val size: Int,
        val apps: List<IndexedLoanApp>
    )

    private data class IndexedArchetype(
        val archetype: FraudArchetype,
        val normChannel: String,
        val normHaystack: String
    )

    private class CatalogSearchCache(
        val source: List<FraudArchetype>,
        val size: Int,
        val items: List<IndexedArchetype>
    )

    @Volatile
    private var sipresCache: SipresIndexCache? = null

    @Volatile
    private var appsCache: AppsIndexCache? = null

    @Volatile
    private var catalogSearchCache: CatalogSearchCache? = null

    private fun getCatalogSearchIndex(archetypes: List<FraudArchetype>): CatalogSearchCache {
        val current = catalogSearchCache
        if (current != null && current.source === archetypes && current.size == archetypes.size) {
            return current
        }
        return synchronized(this) {
            val recheck = catalogSearchCache
            if (recheck != null && recheck.source === archetypes && recheck.size == archetypes.size) {
                return@synchronized recheck
            }
            val indexed = archetypes.map { a ->
                IndexedArchetype(
                    archetype = a,
                    normChannel = normalizeText(a.channel),
                    normHaystack = normalizeText(
                        "${a.title} ${a.cat} ${a.channel} ${a.source} ${a.tactics.joinToString(" ")} ${a.explanation} ${a.example}"
                    )
                )
            }
            CatalogSearchCache(archetypes, archetypes.size, indexed).also {
                catalogSearchCache = it
            }
        }
    }

    private fun getSipresIndex(sipresDb: List<SipresEntity>): SipresIndexCache {
        val current = sipresCache
        if (current != null && current.source === sipresDb && current.size == sipresDb.size) {
            return current
        }
        return synchronized(this) {
            val recheck = sipresCache
            if (recheck != null && recheck.source === sipresDb && recheck.size == sipresDb.size) {
                return@synchronized recheck
            }
            val allOfficial = mutableSetOf<String>()
            BRAND_OFFICIAL_DOMAINS.values.forEach { list ->
                list.forEach { allOfficial.add(it.lowercase(Locale.ROOT)) }
            }
            val indexed = ArrayList<IndexedSipresEntity>(sipresDb.size)
            for (ent in sipresDb) {
                val nn = normalizeText(ent.n)
                val ns = normalizeText(ent.s)
                val re = if (ent.activa && nn.length >= 5 && nn !in GENERIC_SIPRES_NAMES) {
                    Regex("\\b${Regex.escape(nn)}\\b")
                } else null
                indexed.add(IndexedSipresEntity(ent, nn, ns, re))

                val une = ent.une ?: continue
                if (!une.verificado || une.web.isBlank()) continue
                val cleanHost = une.web.trim().lowercase(Locale.ROOT)
                    .removePrefix("https://")
                    .removePrefix("http://")
                    .removePrefix("www.")
                    .substringBefore('/')
                    .trim()
                if (cleanHost.contains('.')) {
                    val reg = getRegistrableDomain(cleanHost)
                    if (reg.isNotEmpty()) allOfficial.add(reg)
                }
            }
            SipresIndexCache(sipresDb, sipresDb.size, indexed, allOfficial).also {
                sipresCache = it
            }
        }
    }

    private fun getAppsIndex(appsDb: List<LoanAppRecord>): AppsIndexCache {
        val current = appsCache
        if (current != null && current.source === appsDb && current.size == appsDb.size) {
            return current
        }
        return synchronized(this) {
            val recheck = appsCache
            if (recheck != null && recheck.source === appsDb && recheck.size == appsDb.size) {
                return@synchronized recheck
            }
            val splitHeadRe = Regex("\\s*[-:(]\\s*")
            val indexed = ArrayList<IndexedLoanApp>()
            for (app in appsDb) {
                val appNorm = normalizeText(app.app)
                if (appNorm.length < 4 || appNorm in AMBIGUOUS_APP_NAMES) continue
                val shortHead = appNorm.split(splitHeadRe)[0].trim()
                val candStrings = if (shortHead.length >= 6 && shortHead != appNorm && shortHead !in AMBIGUOUS_APP_NAMES) {
                    listOf(appNorm, shortHead)
                } else {
                    listOf(appNorm)
                }
                val candPairs = candStrings.map { cand ->
                    cand to Regex("(?:^|[^a-z0-9])${Regex.escape(cand)}(?=$|[^a-z0-9])")
                }
                indexed.add(IndexedLoanApp(app, candPairs))
            }
            AppsIndexCache(appsDb, appsDb.size, indexed).also {
                appsCache = it
            }
        }
    }

    private fun buildOfficialDomainsMap(sipresDb: List<SipresEntity>): Pair<Map<String, List<String>>, Set<String>> {
        return BRAND_OFFICIAL_DOMAINS to getSipresIndex(sipresDb).allOfficialDomains
    }

    private fun isHostOfficialForBrand(host: String, domainsList: List<String>?): Boolean {
        if (domainsList == null) return false
        return domainsList.any { dom -> host == dom || host.endsWith(".$dom") }
    }

    private fun isHostAnyOfficial(host: String, allOfficial: Set<String>): Boolean {
        return allOfficial.any { dom -> host == dom || host.endsWith(".$dom") }
    }

    private fun insideSpan(idx: Int, spans: List<IntRange>): Boolean {
        return spans.any { idx in it }
    }

    fun extractArtifacts(rawText: String?, options: HeuristicOptions = HeuristicOptions()): ExtractedArtifacts {
        val banksMap = options.clabeBanksMap ?: DEFAULT_CLABE_BANKS_MAP
        val text = rawText ?: ""

        val defangNorm = text
            .replace(DEFANG_HXXPS, "https://")
            .replace(DEFANG_HXXP, "http://")
            .replace(DEFANG_DOT_BRACKET, ".")
            .replace(DEFANG_DOT_PAREN, ".")
            .replace(DEFANG_DOT_SLASH, "$1.$2")
            .replace(DEFANG_COLON, ":")

        // 1. Emails
        val emails = mutableListOf<EmailIoc>()
        val emailSeen = mutableSetOf<String>()
        val emailSpans = mutableListOf<IntRange>()
        for (m in EMAIL_RE.findAll(defangNorm)) {
            val valClean = m.groupValues[1].lowercase(Locale.ROOT).replace(Regex("[.,;:!?)\\]]+$"), "")
            val domain = valClean.substringAfter('@', "")
            emailSpans.add(m.range)
            if (emailSeen.add(valClean)) {
                emails.add(EmailIoc(valClean, domain, domain in FREE_WEBMAIL_DOMAINS))
            }
        }

        // 2. URLs
        val urls = mutableListOf<String>()
        val urlSeen = mutableSetOf<String>()
        val urlSpans = mutableListOf<IntRange>()

        fun addUrl(rawMatch: String, startIdx: Int, endExclusive: Int) {
            val cleaned = rawMatch.replace(URL_TRIM_END_RE, "").trim()
            if (cleaned.isEmpty()) return
            if (insideSpan(startIdx, emailSpans)) return
            if (startIdx > 0 && defangNorm[startIdx - 1] == '@') return
            val key = cleaned.lowercase(Locale.ROOT)
            urlSpans.add(startIdx until endExclusive)
            if (urlSeen.add(key)) {
                urls.add(cleaned)
            }
        }

        for (m in FULL_URL_RE.findAll(defangNorm)) {
            addUrl(m.groupValues[1], m.range.first, m.range.last + 1)
        }

        val mixedCaseHostRe = Regex("[A-Z][a-z]{2,}\\.[A-Z][a-z]{1,}")
        val simpleTwoCharHostRe = Regex("^[a-z]\\.[a-z]$", RegexOption.IGNORE_CASE)
        for (m in BARE_URL_RE.findAll(defangNorm)) {
            val lead = m.groupValues[1]
            val candidate = m.groupValues[2]
            val tld = m.groupValues[3].lowercase(Locale.ROOT)
            val startIdx = m.range.first + lead.length
            val endExclusive = startIdx + candidate.length

            if (insideSpan(startIdx, urlSpans) || insideSpan(startIdx, emailSpans)) continue
            if (startIdx > 0 && (defangNorm[startIdx - 1] == '@' || defangNorm[startIdx - 1] == '/')) continue
            if (tld !in KNOWN_BARE_TLDS) continue

            val hostPart = candidate.substringBefore('/').lowercase(Locale.ROOT)
            val labels = hostPart.split('.')
            if (labels.size == 2 && labels[0] in URL_ABBREVIATIONS) continue
            if (labels.all { it.length <= 2 } && hostPart !in SHORTENER_DOMAINS && hostPart != "t.co" && hostPart != "nu.mx") continue
            if (simpleTwoCharHostRe.matches(hostPart)) continue

            val isShortener = hostPart in SHORTENER_DOMAINS
            val isRiskTld = tld in HIGH_RISK_TLDS
            val hasPath = candidate.contains('/')
            val isLikelyDomain = isShortener || isRiskTld || hasPath || labels.size >= 3 ||
                tld in setOf("com", "mx", "net", "org", "gob", "me", "ly", "gy", "gd", "co", "io", "app", "dev", "es")
            if (!isLikelyDomain) continue
            if (!hasPath && !isShortener && !isRiskTld && tld == "me" && labels.size == 2) continue
            if (!hasPath && !isShortener && !isRiskTld && tld == "es" && labels.size == 2 && !Regex("[-0-9]").containsMatchIn(labels[0])) continue
            if (mixedCaseHostRe.containsMatchIn(candidate.substringBefore('/'))) continue
            if (!hasPath && !isShortener && !isRiskTld && tld == "com" && labels.size == 2 && labels[0].length < 3) continue

            addUrl(candidate, startIdx, endExclusive)
        }

        // 3. CLABEs (18 digits)
        val clabes = mutableListOf<ClabeIoc>()
        val clabeSeen = mutableSetOf<String>()
        val clabeSpans = mutableListOf<IntRange>()
        for (m in CLABE_RE.findAll(text)) {
            val digits = m.groupValues[1].filter { it.isDigit() }
            if (digits.length != 18) continue
            if (digits.all { it == digits[0] }) continue
            clabeSpans.add(m.range)
            if (clabeSeen.add(digits)) {
                val bankCode = digits.substring(0, 3)
                val mapped = banksMap[bankCode]
                clabes.add(
                    ClabeIoc(
                        value = digits,
                        bankCode = bankCode,
                        bankName = mapped ?: "Entidad no catalogada (ABM $bankCode)",
                        isMappedBank = mapped != null,
                        isValidCheckDigit = validateClabeCheckDigit(digits),
                        isFintechOrAggregator = bankCode in FINTECH_AGGREGATOR_CODES
                    )
                )
            }
        }

        // 4. Cards (16 digits, non-overlapping with CLABE)
        val cards = mutableListOf<CardIoc>()
        val cardSeen = mutableSetOf<String>()
        val cardSpans = mutableListOf<IntRange>()
        for (m in CARD_RE.findAll(text)) {
            cardSpans.add(m.range)
            if (insideSpan(m.range.first, clabeSpans)) continue
            val digits = m.groupValues[1].filter { it.isDigit() }
            if (digits.length != 16) continue
            if (digits.all { it == digits[0] }) continue
            if (cardSeen.add(digits)) {
                cards.add(CardIoc(digits, digits.takeLast(4)))
            }
        }

        // 5. Phones
        val phones = mutableListOf<PhoneIoc>()
        val phoneSeen = mutableSetOf<String>()

        fun matchForeignPrefix(digits: String): ForeignLada? {
            if (digits.startsWith("52") && (digits.length == 12 || digits.length == 13)) return null
            if (digits.startsWith("1") && digits.length == 11) return null
            return FOREIGN_HIGH_RISK_LADAS.firstOrNull { entry ->
                digits.startsWith(entry.prefix) &&
                    digits.length >= entry.prefix.length + 7 &&
                    digits.length <= entry.prefix.length + 12
            }
        }

        fun addPhone(rawDisp: String, digits: String, foreignInfo: ForeignLada?) {
            if (digits.length < 10) return
            val last10 = digits.takeLast(10)
            val key = if (foreignInfo != null) "intl:$digits" else "mx:$last10"
            if (phoneSeen.add(key)) {
                phones.add(
                    PhoneIoc(
                        raw = rawDisp,
                        digits = digits,
                        last10 = last10,
                        isForeignHighRisk = foreignInfo != null,
                        country = foreignInfo?.country ?: "México / Desconocido",
                        contextualOnly = foreignInfo?.contextualOnly == true
                    )
                )
            }
        }

        for (m in WA_PHONE_RE.findAll(defangNorm)) {
            val digits = m.groupValues[1]
            addPhone("+$digits", digits, matchForeignPrefix(digits))
        }
        for (m in INTL_PHONE_RE.findAll(text)) {
            if (insideSpan(m.range.first, clabeSpans)) continue
            val digits = (m.groupValues[1] + m.groupValues[2]).filter { it.isDigit() }
            if (digits.length !in 10..15) continue
            addPhone(m.value.trim(), digits, matchForeignPrefix(digits))
        }
        for (m in MX_PHONE_RE.findAll(text)) {
            if (insideSpan(m.range.first, clabeSpans) || insideSpan(m.range.first, cardSpans)) continue
            val digits = (m.groupValues[1] + m.groupValues[2] + m.groupValues[3]).filter { it.isDigit() }
            if (digits.length != 10) continue
            if (digits.startsWith("20") && m.value.contains(' ')) continue
            addPhone(m.value.trim(), digits, null)
        }

        // 6. Amounts
        val amounts = mutableListOf<Double>()
        val amountSeen = mutableSetOf<Double>()
        for (m in AMOUNT_RE.findAll(text)) {
            val numStr = (m.groupValues[1].ifEmpty { m.groupValues[2] }).replace(",", "")
            val valNum = numStr.toDoubleOrNull()
            if (valNum != null && valNum > 0.0 && amountSeen.add(valNum)) {
                amounts.add(valNum)
            }
        }

        // 7. Crypto wallets
        val cryptoWallets = mutableListOf<CryptoWalletIoc>()
        val walletSeen = mutableSetOf<String>()
        val hasCryptoContext = CRYPTO_CONTEXT_RE.containsMatchIn(text)
        fun addWallet(v: String, network: String) {
            if (v.isNotEmpty() && walletSeen.add(v)) {
                cryptoWallets.add(CryptoWalletIoc(v, network))
            }
        }
        for (m in BTC_BECH32_RE.findAll(text)) addWallet(m.groupValues[1], "BTC")
        for (m in EVM_WALLET_RE.findAll(text)) addWallet(m.groupValues[1], "ETH/EVM")
        if (hasCryptoContext) {
            for (m in TRC20_RE.findAll(text)) addWallet(m.groupValues[1], "USDT-TRC20")
            for (m in BTC_LEGACY_RE.findAll(text)) {
                val cand = m.groupValues[1]
                if (cand.any { it.isLowerCase() } && cand.any { it.isUpperCase() }) {
                    addWallet(cand, "BTC")
                }
            }
        }

        return ExtractedArtifacts(urls, clabes, cards, phones, emails, amounts, cryptoWallets)
    }

    private fun hasShortTokenInLabels(labels: List<String>, token: String): Boolean {
        return labels.any { lbl ->
            lbl == token || lbl.startsWith("$token-") || lbl.endsWith("-$token") || lbl.contains("-$token-")
        }
    }

    private data class VerdictMeta(
        val riskLevel: String,
        val verdictTitle: String,
        val tipologia: String,
        val accionInmediata: String,
        val legalBasis: String,
        val actions: List<String>
    )

    private fun buildVerdictMeta(category: String, score: Int, flagsCount: Int, isUrlMode: Boolean): VerdictMeta {
        val meta = META_BY_CATEGORY[category] ?: META_BY_CATEGORY.getValue("general")
        val legalBasis = LEGAL_BASIS_BY_CATEGORY[category] ?: LEGAL_BASIS_BY_CATEGORY.getValue("general")
        return when {
            score >= 65 -> VerdictMeta("critico", meta.title, meta.tipologia, meta.accion, legalBasis, meta.actions)
            score >= 30 -> VerdictMeta(
                "moderado",
                if (isUrlMode) "Enlace Sospechoso — No Ingreses Datos Personales"
                else "Mensaje Sospechoso — Indicios de ${meta.tipologia}",
                meta.tipologia,
                "Verificar en Canal Oficial",
                legalBasis,
                listOf(
                    "NO hagas clic en enlaces ni respondas con datos personales o bancarios.",
                    "Confirma directamente en la aplicación o sitio oficial antes de realizar cualquier pago."
                ) + meta.actions.take(2)
            )
            score >= 15 -> VerdictMeta(
                "precaucion",
                if (isUrlMode) "Enlace No Catalogado — Verifica Antes de Ingresar Datos"
                else "Precaución Preventiva — Verifica el Remitente",
                if (flagsCount > 0) meta.tipologia else "Sin Clasificación Definitiva",
                "Verificar Remitente",
                "Recomendación preventiva de ciberseguridad ciudadana y protección de datos personales (LFPDPPP).",
                listOf(
                    "Aunque no se detectaron patrones críticos de fraude, verifica el remitente antes de actuar.",
                    "No compartas contraseñas, códigos OTP ni datos bancarios por mensaje.",
                    "Si tienes dudas, contacta a la institución únicamente por canales oficiales."
                )
            )
            else -> VerdictMeta(
                "bajo",
                if (isUrlMode) "Dominio Oficial Verificado"
                else "Sin Indicios de Fraude (Formato Transaccional Estándar)",
                if (isUrlMode) "Sitio Web Oficial" else "Notificación Bancaria / Estándar",
                if (isUrlMode) "Sitio Oficial Verificado" else "Comunicación Estándar",
                "Ley para la Transparencia y Ordenamiento de los Servicios Financieros (LTOSF).",
                listOf(
                    "No compartas códigos SMS, NIP ni contraseñas con terceros.",
                    "Si no reconoces una operación mencionada, entra manualmente a tu app bancaria oficial."
                )
            )
        }
    }

    private fun dedupeAndSortFlags(flags: List<HeuristicRedFlag>): List<HeuristicRedFlag> {
        val order = mapOf("critica" to 0, "alta" to 1, "media" to 2)
        val seen = mutableSetOf<String>()
        val out = mutableListOf<HeuristicRedFlag>()
        for (f in flags) {
            if (f.badge.isBlank()) continue
            val key = "${normalizeText(f.badge)}|${normalizeText(f.evidence)}"
            if (seen.add(key)) out.add(f)
        }
        return out.sortedBy { order[it.severity] ?: 3 }
    }

    internal fun finalizeResult(
        score: Int,
        ruleScore: Int = score,
        mlScore: Int? = null,
        mlConfidence: String? = null,
        mlTopTokens: List<String> = emptyList(),
        mlCategory: String? = null,
        catalogMatches: List<CatalogMatch> = emptyList(),
        catalogStats: FraudCatalogStats? = null,
        riskLevel: String,
        dominantCategory: String = "general",
        verdictTitle: String,
        verdictSummary: String,
        redFlags: List<HeuristicRedFlag> = emptyList(),
        legalBasis: String,
        actions: List<String> = emptyList(),
        tipologia: String,
        entidad: String = "Sin entidad identificada",
        accionInmediata: String,
        iocs: HeuristicIocs = HeuristicIocs(),
        primaryClabe: String? = null,
        evidenceExcerpt: String = "",
        matchedEnt: SipresEntity? = null,
        matchedApp: LoanAppRecord? = null,
        isOfficial: Boolean = false,
        ocrMeta: OcrMeta? = null,
        qrAudit: QrAuditResult? = null,
        emlAudit: EmlAuditSummary? = null
    ): HeuristicAnalysisResult {
        return HeuristicAnalysisResult(
            engineVersion = VERSION,
            score = score.coerceIn(0, 100),
            ruleScore = ruleScore.coerceIn(0, 100),
            mlScore = mlScore?.coerceIn(0, 100),
            mlConfidence = mlConfidence,
            mlTopTokens = mlTopTokens,
            mlCategory = mlCategory,
            catalogMatches = catalogMatches,
            catalogStats = catalogStats,
            riskLevel = riskLevel,
            dominantCategory = dominantCategory,
            verdictTitle = verdictTitle,
            verdictSummary = verdictSummary,
            redFlags = dedupeAndSortFlags(redFlags),
            legalBasis = legalBasis,
            actions = actions,
            tipologia = tipologia,
            entidad = entidad.ifBlank { "Sin entidad identificada" },
            accionInmediata = accionInmediata,
            iocs = iocs,
            primaryClabe = primaryClabe,
            evidenceExcerpt = evidenceExcerpt.take(600),
            matchedEnt = matchedEnt,
            matchedApp = matchedApp,
            isOfficial = isOfficial,
            ocrMeta = ocrMeta,
            qrAudit = qrAudit,
            emlAudit = emlAudit
        )
    }

    private data class UrlInspection(
        val raw: String,
        val normalized: String,
        val hostname: String,
        val regDomain: String,
        val tld: String,
        val score: Int,
        val redFlags: List<HeuristicRedFlag>,
        val isOfficial: Boolean,
        val isShortener: Boolean,
        val isRiskTld: Boolean,
        val isFreeHosting: Boolean,
        val isApkOrExec: Boolean,
        val impersonatedBrand: String?
    )

    private fun parseUrlParts(toParse: String): Triple<String, String, String>? {
        val uri = runCatching { URI(toParse) }.getOrNull()
        val hostRaw = uri?.host?.lowercase(Locale.ROOT)?.trimEnd('.')
            ?: Regex("^[a-z][a-z0-9+.\\-]*://(?:[^/@\\s]+@)?(\\[[^\\]]+\\]|[^/:?#\\s]+)", RegexOption.IGNORE_CASE)
                .find(toParse)?.groupValues?.getOrNull(1)?.lowercase(Locale.ROOT)?.trimEnd('.')
            ?: return null
        if (hostRaw.isEmpty()) return null
        val host = if (!hostRaw.startsWith("[") && hostRaw.any { it.code > 127 }) {
            runCatching { IDN.toASCII(hostRaw).lowercase(Locale.ROOT) }.getOrDefault(hostRaw)
        } else hostRaw
        val path = uri?.rawPath ?: Regex("^[a-z][a-z0-9+.\\-]*://[^/?#]+(/[^?#]*)", RegexOption.IGNORE_CASE).find(toParse)?.groupValues?.getOrNull(1) ?: ""
        val query = uri?.rawQuery?.let { "?$it" } ?: Regex("\\?([^#]*)").find(toParse)?.value ?: ""
        return Triple(host, path, query)
    }

    private fun inspectUrlInternal(rawUrl: String, options: HeuristicOptions): UrlInspection {
        val (officialMap, allOfficial) = buildOfficialDomainsMap(options.sipresDb)
        val input = rawUrl.trim()
        val cleaned = input
            .replace(Regex("^hxxps://", RegexOption.IGNORE_CASE), "https://")
            .replace(Regex("^hxxp://", RegexOption.IGNORE_CASE), "http://")
            .replace(DEFANG_DOT_BRACKET, ".")
            .replace(DEFANG_DOT_PAREN, ".")
            .replace(URL_TRIM_END_RE, "")
            .trim()

        val hadExplicitHttp = cleaned.startsWith("http://", ignoreCase = true)
        val toParse = if (Regex("^https?://", RegexOption.IGNORE_CASE).containsMatchIn(cleaned)) cleaned else "https://$cleaned"

        val parsedParts = parseUrlParts(toParse)
        val redFlags = mutableListOf<HeuristicRedFlag>()
        var score = 0

        val slashAfterScheme = cleaned.indexOf('/', 8)
        val authorityEnd = if (slashAfterScheme == -1) cleaned.length else slashAfterScheme
        val hasAtSpoof = cleaned.indexOf('@').let { it in 0 until authorityEnd }

        if (parsedParts == null) {
            return UrlInspection(
                raw = input,
                normalized = cleaned,
                hostname = "",
                regDomain = "",
                tld = "",
                score = 35,
                redFlags = listOf(
                    HeuristicRedFlag(
                        badge = "Enlace Malformado o Sospechoso",
                        desc = "La dirección no tiene un formato URL válido y puede intentar ocultar su destino real.",
                        severity = "alta",
                        category = "url_phishing",
                        evidence = input.take(120)
                    )
                ),
                isOfficial = false,
                isShortener = false,
                isRiskTld = false,
                isFreeHosting = false,
                isApkOrExec = false,
                impersonatedBrand = null
            )
        }

        val (host, path, query) = parsedParts
        val regDomain = getRegistrableDomain(host)
        val tld = if (regDomain.contains('.')) regDomain.substringAfterLast('.') else ""
        val labels = host.split('.').filter { it.isNotEmpty() }
        val nonWwwLabels = if (labels.firstOrNull() == "www") labels.drop(1) else labels
        val pathAndQuery = (path + query).lowercase(Locale.ROOT)

        if (hasAtSpoof) {
            score += 55
            redFlags.add(
                HeuristicRedFlag(
                    "Suplantación de URL con Símbolo \"@\"",
                    "La dirección usa \"@\" para engañar visualmente; el navegador ignora la parte anterior y te envía a otro servidor.",
                    "critica",
                    "url_phishing",
                    input.take(120)
                )
            )
        }

        val isIpHost = IPV4_RE.matches(host) || (host.startsWith("[") && host.endsWith("]"))
        if (isIpHost) {
            score += 50
            redFlags.add(
                HeuristicRedFlag(
                    "Servidor por Dirección IP Directa",
                    "Ningún banco, tienda ni dependencia usa direcciones IP numéricas para atender clientes.",
                    "critica",
                    "url_phishing",
                    host
                )
            )
        }

        if (host.contains("xn--")) {
            score += 50
            redFlags.add(
                HeuristicRedFlag(
                    "Dominio Internacionalizado / Punycode (xn--)",
                    "Utiliza caracteres codificados frecuentemente empleados para imitar visualmente letras de bancos o marcas.",
                    "critica",
                    "url_phishing",
                    host
                )
            )
        }

        val isApkOrExec = URL_APK_EXEC_RE.containsMatchIn(pathAndQuery)
        if (isApkOrExec) {
            score += 55
            redFlags.add(
                HeuristicRedFlag(
                    "Descarga Directa de Archivo Peligroso (.apk / .exe)",
                    "Instalar apps APK o ejecutables fuera de tiendas oficiales expone tu teléfono a robo de SMS, contactos y banca móvil.",
                    "critica",
                    "url_phishing",
                    cleaned.take(120)
                )
            )
        }

        val isOfficial = !isIpHost && !host.contains("xn--") && !hasAtSpoof && isHostAnyOfficial(host, allOfficial)
        val isShortener = host in SHORTENER_DOMAINS || regDomain in SHORTENER_DOMAINS
        val isRiskTld = !isOfficial && tld in HIGH_RISK_TLDS
        val isFreeHosting = !isOfficial && (
            FREE_HOSTING_SUFFIXES.any { sfx -> host == sfx || host.endsWith(".$sfx") } ||
                (host == "docs.google.com" && pathAndQuery.startsWith("/forms"))
            )

        if (!regDomain.endsWith(".gob.mx") && regDomain != "gob.mx" &&
            (host.contains("gob-mx") || host.contains("gobmx") || host.contains(".gob.mx.") || host.contains("gob.mx-"))
        ) {
            score += 55
            redFlags.add(
                HeuristicRedFlag(
                    "Suplantación de Dominio Oficial \".gob.mx\"",
                    "El enlace imita un portal gubernamental, pero el dominio real es \"$regDomain\" (no es \".gob.mx\").",
                    "critica",
                    "gobierno_multas_apoyos",
                    host
                )
            )
        }

        var impersonatedBrand: String? = null
        val regMainLabel = regDomain.substringBefore('.')
        val subAndPathText = (nonWwwLabels.joinToString(".") + " " + pathAndQuery).lowercase(Locale.ROOT)

        for (tok in SHORT_BRAND_TOKENS) {
            if (tok == "max" || tok == "bb") continue
            if (hasShortTokenInLabels(nonWwwLabels, tok)) {
                val officialList = officialMap[tok]
                if (officialList != null && !isHostOfficialForBrand(host, officialList)) {
                    impersonatedBrand = tok.uppercase(Locale.ROOT)
                    score += 55
                    val cat = when (tok) {
                        "sat", "cfe", "imss", "sre", "fgr" -> "gobierno_multas_apoyos"
                        "dhl", "ups", "jt" -> "paqueteria_aduana"
                        else -> "phishing_bancario"
                    }
                    redFlags.add(
                        HeuristicRedFlag(
                            "Suplantación de Marca en URL (${tok.uppercase(Locale.ROOT)})",
                            "El enlace contiene \"${tok.uppercase(Locale.ROOT)}\" pero dirige al dominio no oficial \"$regDomain\".",
                            "critica",
                            cat,
                            host
                        )
                    )
                    break
                }
            }
        }

        if (impersonatedBrand == null) {
            val normalizedMain = regMainLabel
                .replace('0', 'o').replace('1', 'i').replace('3', 'e')
                .replace('4', 'a').replace('5', 's').replace('7', 't').replace('8', 'b')
            val mainParts = normalizedMain.split('-').filter { it.isNotEmpty() }

            for (brand in LONG_BRAND_TOKENS) {
                val officialList = officialMap[brand]
                if (officialList != null && isHostOfficialForBrand(host, officialList)) continue

                val hostContainsBrand = host.contains(brand)
                val pathImpersonates = pathAndQuery.contains(brand) && !isOfficial
                val typoMatch = !isOfficial && mainParts.any { mp ->
                    if (mp == brand) true
                    else if (mp.length >= 4 && brand.length >= 4 && abs(mp.length - brand.length) <= 1) {
                        if (brand in setOf("temu", "izzi", "stori", "meta")) mp == brand
                        else levenshtein(mp, brand) <= 1 && mp[0] == brand[0]
                    } else false
                }

                if ((hostContainsBrand || typoMatch) && !isOfficial) {
                    impersonatedBrand = brand
                    score += 55
                    val cat = when (brand) {
                        "bienestar", "infonavit", "fonacot", "issste", "condusef", "banxico", "fotomulta", "fotoinfraccion", "pemex", "profeco", "inapam" -> "gobierno_multas_apoyos"
                        "mejoravit", "afore" -> "tramites_citas_falsas"
                        "estafeta", "fedex", "paquetexpress", "redpack", "correosdemexico", "sepomex" -> "paqueteria_aduana"
                        "meta", "facebook", "instagram", "tiktok" -> "soporte_redes_baneo"
                        "netflix", "disney", "spotify", "icloud", "apple" -> "suscripcion_streaming_falsa"
                        else -> "phishing_bancario"
                    }
                    redFlags.add(
                        HeuristicRedFlag(
                            if (typoMatch && !hostContainsBrand) "Typosquatting / Dominio Clon (${brand.uppercase(Locale.ROOT)})"
                            else "Suplantación de Marca en URL (${brand.uppercase(Locale.ROOT)})",
                            "La dirección imita a \"${brand.uppercase(Locale.ROOT)}\" pero pertenece realmente a \"$regDomain\", un servidor no autorizado.",
                            "critica",
                            cat,
                            host
                        )
                    )
                    break
                }
                if (pathImpersonates && (isRiskTld || isFreeHosting || isShortener || PHISHING_KEYWORDS_URL.any { subAndPathText.contains(it) })) {
                    impersonatedBrand = brand
                    score += 45
                    redFlags.add(
                        HeuristicRedFlag(
                            "Posible Suplantación de Marca en Ruta (${brand.uppercase(Locale.ROOT)})",
                            "El enlace no oficial \"$regDomain\" menciona \"${brand.uppercase(Locale.ROOT)}\" en su ruta para aparentar legitimidad.",
                            "critica",
                            "url_phishing",
                            cleaned.take(120)
                        )
                    )
                    break
                }
            }
        }

        if (isRiskTld) {
            score += 40
            redFlags.add(
                HeuristicRedFlag(
                    "Dominio de Alto Riesgo (.$tld)",
                    "La extensión \".$tld\" se usa con altísima frecuencia en campañas desechables de phishing, paquetería falsa y fraude.",
                    "critica",
                    "url_phishing",
                    regDomain
                )
            )
        }

        if (isShortener) {
            val inContext = options.hasSensitiveContext
            val isChatRedirect = host in setOf("wa.me", "t.me", "chat.whatsapp.com", "api.whatsapp.com") ||
                regDomain in setOf("wa.me", "t.me", "chat.whatsapp.com", "api.whatsapp.com")
            score += if (inContext) 45 else 35
            redFlags.add(
                HeuristicRedFlag(
                    if (isChatRedirect) "Redirección a Mensajería Externa ($host)" else "Enlace Acortado que Oculta el Destino ($host)",
                    if (isChatRedirect) "Te desvía a un chat directo en WhatsApp o Telegram, una táctica habitual para evadir controles institucionales."
                    else "Los acortadores enmascaran la dirección real del sitio web. Las entidades legítimas rara vez los usan para alertas sensibles.",
                    if (inContext) "critica" else "alta",
                    "url_phishing",
                    cleaned.take(120)
                )
            )
        }

        if (isFreeHosting) {
            score += 35
            redFlags.add(
                HeuristicRedFlag(
                    "Alojamiento Gratuito / Túnel Temporal Sospechoso",
                    "El enlace está alojado en infraestructura gratuita o temporal ($regDomain), muy usada para clonar bancos o formularios falsos.",
                    "alta",
                    "url_phishing",
                    host
                )
            )
        }

        if (!isOfficial && !isShortener) {
            val subHostJoined = nonWwwLabels.dropLast(1).joinToString(".")
            val matchedKws = PHISHING_KEYWORDS_URL.filter { kw ->
                kw != "nu" && (subHostJoined.contains(kw) || pathAndQuery.contains(kw) || regMainLabel.contains(kw))
            }
            if (matchedKws.isNotEmpty() && (score > 0 || matchedKws.size >= 2 || URL_PHISH_KW_STRONG_RE.containsMatchIn(matchedKws.joinToString(" ")))) {
                score += 25
                redFlags.add(
                    HeuristicRedFlag(
                        "Términos de Phishing en Subdominio o Ruta",
                        "La URL no oficial incluye palabras de urgencia o captura de datos: ${matchedKws.take(4).joinToString(", ")}.",
                        "alta",
                        "url_phishing",
                        cleaned.take(120)
                    )
                )
            }
        }

        if (!isOfficial) {
            val hyphenCount = host.count { it == '-' }
            if (nonWwwLabels.size >= 4 || hyphenCount >= 3) {
                score += 20
                redFlags.add(
                    HeuristicRedFlag(
                        "Estructura de Dominio Sospechosa (Subdominios/Guiones)",
                        "Combina demasiados subdominios o guiones para confundir al usuario y ocultar el dominio real.",
                        "media",
                        "url_phishing",
                        host
                    )
                )
            }
        }

        if (hadExplicitHttp && !isOfficial) {
            score += 20
            redFlags.add(
                HeuristicRedFlag(
                    "Conexión Insegura (HTTP sin Certificado SSL)",
                    "La dirección usa HTTP sin cifrado; cualquier contraseña o dato ingresado puede ser interceptado.",
                    "alta",
                    "url_phishing",
                    cleaned.take(120)
                )
            )
        } else if (hadExplicitHttp && isOfficial) {
            score = max(score, 15)
            redFlags.add(
                HeuristicRedFlag(
                    "Enlace HTTP sin Cifrado (Aunque el Dominio sea Oficial)",
                    "Aunque el dominio corresponde a una entidad oficial, el enlace no inicia con \"https://\". Escríbelo manualmente.",
                    "media",
                    "url_phishing",
                    cleaned.take(120)
                )
            )
        }

        if (isOfficial && redFlags.isEmpty()) {
            score = 5
        }

        return UrlInspection(
            raw = input,
            normalized = cleaned,
            hostname = host,
            regDomain = regDomain,
            tld = tld,
            score = min(100, score),
            redFlags = redFlags,
            isOfficial = isOfficial,
            isShortener = isShortener,
            isRiskTld = isRiskTld,
            isFreeHosting = isFreeHosting,
            isApkOrExec = isApkOrExec,
            impersonatedBrand = impersonatedBrand
        )
    }

    fun analyzeUrl(rawUrl: String?, options: HeuristicOptions = HeuristicOptions()): HeuristicAnalysisResult {
        val trimmed = (rawUrl ?: "").trim()
        val res = inspectUrlInternal(trimmed, options)
        val redFlags = res.redFlags
        val dominantCategory = redFlags.firstOrNull()?.category?.takeIf { it.isNotEmpty() } ?: "url_phishing"
        val urlIoc = UrlIoc(
            value = res.normalized,
            hostname = res.hostname,
            regDomain = res.regDomain,
            isOfficial = res.isOfficial,
            isSuspicious = res.score >= 30,
            score = res.score
        )

        if (res.isOfficial && redFlags.isEmpty()) {
            return finalizeResult(
                score = 5,
                riskLevel = "bajo",
                dominantCategory = "url_oficial",
                verdictTitle = "Dominio Oficial Verificado",
                verdictSummary = "El enlace pertenece al dominio oficial verificado \"${res.regDomain}\". Aun así, confirma el candado HTTPS antes de ingresar credenciales.",
                redFlags = emptyList(),
                legalBasis = "Canal digital listado en el catálogo de dominios oficiales verificados / SIPRES.",
                actions = listOf(
                    "Verifica en la barra del navegador que el dominio exacto siga siendo el oficial.",
                    "Nunca compartas códigos OTP ni NIP fuera de la app o portal oficial."
                ),
                tipologia = "Sitio Web Oficial",
                entidad = res.regDomain,
                accionInmediata = "Sitio Oficial Verificado",
                iocs = HeuristicIocs(urls = listOf(urlIoc)),
                evidenceExcerpt = trimmed,
                isOfficial = true
            )
        }

        if (redFlags.isEmpty() && !res.isOfficial) {
            return finalizeResult(
                score = 20,
                riskLevel = "precaucion",
                dominantCategory = "url_phishing",
                verdictTitle = "Enlace No Catalogado — Verifica Antes de Ingresar Datos",
                verdictSummary = "El dominio \"${res.regDomain.ifEmpty { trimmed }}\" no está en la lista de entidades oficiales verificadas ni presenta señales críticas conocidas.",
                redFlags = emptyList(),
                legalBasis = "Prevención ciudadana de phishing y protección de datos personales (LFPDPPP).",
                actions = listOf(
                    "No ingreses contraseñas ni datos bancarios si no conoces al propietario del sitio.",
                    "Si el enlace dice ser de un banco o dependencia, entra manualmente al portal oficial."
                ),
                tipologia = "Dominio Externo No Verificado",
                entidad = res.regDomain.ifEmpty { "Enlace Web Externo" },
                accionInmediata = "Verificar Propietario",
                iocs = HeuristicIocs(urls = listOf(urlIoc)),
                evidenceExcerpt = trimmed,
                isOfficial = false
            )
        }

        val finalScore = min(100, res.score)
        val meta = buildVerdictMeta(dominantCategory, finalScore, redFlags.size, isUrlMode = true)
        return finalizeResult(
            score = finalScore,
            riskLevel = meta.riskLevel,
            dominantCategory = dominantCategory,
            verdictTitle = meta.verdictTitle,
            verdictSummary = "Inspección técnica del enlace \"${res.regDomain.ifEmpty { trimmed }}\" (${redFlags.size} ${if (redFlags.size == 1) "alerta detectada" else "alertas detectadas"}).",
            redFlags = redFlags,
            legalBasis = meta.legalBasis,
            actions = meta.actions,
            tipologia = meta.tipologia,
            entidad = res.impersonatedBrand?.let { "Suplantación de ${it.uppercase(Locale.ROOT)}" }
                ?: res.regDomain.ifEmpty { "Enlace Web No Oficial" },
            accionInmediata = meta.accionInmediata,
            iocs = HeuristicIocs(urls = listOf(urlIoc)),
            evidenceExcerpt = trimmed,
            isOfficial = false
        )
    }

    private data class BrandMatchBundle(
        val matchedEnt: SipresEntity?,
        val matchedAlias: SipresAlias?,
        val nonFinancialMatches: List<NonFinancialBrand>
    )

    private fun matchSipresAndBrands(norm: String, sipresDb: List<SipresEntity>): BrandMatchBundle {
        var matchedEnt: SipresEntity? = null
        var matchedAlias: SipresAlias? = null
        val sipresIndex = if (sipresDb.isNotEmpty()) getSipresIndex(sipresDb) else null

        for (alias in SIPRES_ALIASES) {
            if (alias.pattern.containsMatchIn(norm)) {
                matchedAlias = alias
                if (sipresIndex != null) {
                    matchedEnt = sipresIndex.entities.firstOrNull { e ->
                        e.entity.activa && alias.keywords.any { kw -> e.normName.contains(kw) || e.normSocial.contains(kw) }
                    }?.entity ?: sipresIndex.entities.firstOrNull { e ->
                        alias.keywords.any { kw -> e.normName.contains(kw) || e.normSocial.contains(kw) }
                    }?.entity
                }
                break
            }
        }

        if (matchedEnt == null && sipresIndex != null) {
            matchedEnt = sipresIndex.entities.firstOrNull { e ->
                e.nameWordRe != null && norm.contains(e.normName) && e.nameWordRe.containsMatchIn(norm)
            }?.entity
        }

        val nonFinancial = NON_FINANCIAL_BRANDS.filter { it.pattern.containsMatchIn(norm) }
        return BrandMatchBundle(matchedEnt, matchedAlias, nonFinancial)
    }

    private fun matchLoanApps(norm: String, appsDb: List<LoanAppRecord>): List<LoanAppRecord> {
        if (appsDb.isEmpty()) return emptyList()
        val idx = getAppsIndex(appsDb)
        val matches = mutableListOf<LoanAppRecord>()
        for (entry in idx.apps) {
            val hit = entry.candidates.any { (cand, re) ->
                norm.contains(cand) && re.containsMatchIn(norm)
            }
            if (hit) matches.add(entry.app)
        }
        return matches
    }

    fun tokenizeForMl(rawText: String): Pair<List<String>, List<String>> {
        val scrubbed = scrubAntiPhishingDisclaimers(rawText)
        val norm = normalizeText(scrubbed)
            .replace(ML_URL_RE, " _url_ $1 ")
            .replace(ML_RISKTLD_RE, " _risktld_ ")
            .replace(ML_SHORTURL_RE, " _shorturl_ ")
            .replace(ML_WALLET_RE, " _wallet_ ")
            .replace(ML_CLABE_RE, " _clabe_ ")
            .replace(ML_FOREIGN_LADA_RE, " _foreignlada_ ")
            .replace(ML_MONTO_RE, " _monto_ ")
            .replace(ML_PLAZO_RE, " _plazo_ ")
            .replace(ML_NON_WORD_RE, " ")

        val rawWords = norm.split(WS_RE).filter { it.isNotEmpty() }
        val words = rawWords.filter { w ->
            w.length >= 2 && !w.all { it.isDigit() } && w !in STOPWORDS_ML
        }
        val features = ArrayList<String>(words.size * 2)
        for (i in words.indices) {
            features.add(words[i])
            if (i < words.size - 1) {
                features.add("${words[i]}_${words[i + 1]}")
            }
        }
        return words to features
    }

    private data class CatalogEvalResult(
        val available: Boolean,
        val mlScore: Int?,
        val mlConfidence: String?,
        val mlTopTokens: List<String>,
        val mlCategory: String?,
        val catalogMatches: List<CatalogMatch>,
        val meaningfulTokens: Int,
        val catalogStats: FraudCatalogStats?
    )

    private fun evaluateWithCatalog(rawText: String, options: HeuristicOptions): CatalogEvalResult {
        val catalog = options.fraudCatalog ?: return CatalogEvalResult(
            available = false,
            mlScore = null,
            mlConfidence = null,
            mlTopTokens = emptyList(),
            mlCategory = null,
            catalogMatches = emptyList(),
            meaningfulTokens = 0,
            catalogStats = null
        )

        val model = catalog.mlModel
        val weights = model.weights
        val idf = model.idf
        val catWeights = model.catWeights
        val (words, features) = tokenizeForMl(rawText)
        val uniqFeatures = features.distinct()

        var z = model.bias
        var hits = 0
        val contribs = mutableListOf<Pair<String, Double>>()
        for (f in uniqFeatures) {
            val w = weights[f] ?: continue
            z += w
            hits++
            if (w > 0.35 && !f.startsWith("_")) {
                contribs.add(f.replace("_", " ") to w)
            }
        }
        val scaled = if (hits > 0) z / max(1.0, sqrt(hits / 6.0)) else -2.5
        val prob = 1.0 / (1.0 + exp(-scaled))
        val mlScore = (prob * 100.0).roundToInt().coerceIn(0, 100)
        val mlTopTokens = contribs.sortedByDescending { it.second }.take(6).map { it.first }

        var mlCategory: String? = null
        var bestCatVal = 0.0
        for ((cid, map) in catWeights) {
            var s = 0.0
            for (f in uniqFeatures) {
                val cw = map[f]
                if (cw != null) s += cw
            }
            if (s > bestCatVal) {
                bestCatVal = s
                mlCategory = cid
            }
        }

        val matches = mutableListOf<CatalogMatch>()
        if (uniqFeatures.size >= 2 && catalog.archetypes.isNotEmpty()) {
            val qSet = uniqFeatures.toSet()
            var qNormSq = 0.0
            for (f in uniqFeatures) {
                val w = idf[f] ?: 1.0
                qNormSq += w * w
            }
            val qNorm = sqrt(qNormSq).takeIf { it > 0.0 } ?: 1.0

            for (arch in catalog.archetypes) {
                if (arch.tokens.isEmpty()) continue
                var dot = 0.0
                var aNormSq = 0.0
                for (t in arch.tokens) {
                    val w = idf[t] ?: 1.0
                    aNormSq += w * w
                    if (t in qSet) dot += w * w
                }
                if (dot <= 0.0) continue
                val aNorm = sqrt(aNormSq).takeIf { it > 0.0 } ?: 1.0
                val sim = ((dot / (qNorm * aNorm)) * 100.0).roundToInt()
                if (sim >= 28) {
                    matches.add(
                        CatalogMatch(
                            id = arch.id,
                            cat = arch.cat,
                            title = arch.title,
                            channel = arch.channel,
                            severity = arch.severity,
                            source = arch.source,
                            tactics = arch.tactics,
                            explanation = arch.explanation,
                            example = arch.example,
                            similarity = min(99, sim)
                        )
                    )
                }
            }
            matches.sortByDescending { it.similarity }
        }

        val mlConfidence = when {
            mlScore >= 80 -> "alta"
            mlScore >= 55 -> "media"
            else -> "baja"
        }
        return CatalogEvalResult(
            available = true,
            mlScore = mlScore,
            mlConfidence = mlConfidence,
            mlTopTokens = mlTopTokens,
            mlCategory = mlCategory,
            catalogMatches = matches.take(3),
            meaningfulTokens = words.size,
            catalogStats = catalog.stats
        )
    }

    fun getCatalogStats(options: HeuristicOptions = HeuristicOptions()): FraudCatalogStats? {
        return options.fraudCatalog?.stats
    }

    fun searchCatalog(
        query: String,
        category: String? = null,
        channel: String? = null,
        options: HeuristicOptions = HeuristicOptions()
    ): CatalogSearchResult {
        val catalog = options.fraudCatalog ?: return CatalogSearchResult(emptyList(), emptyList(), null)
        val qNorm = normalizeText(query)
        val catFilter = category?.takeIf { it.isNotBlank() && it != "todas" } ?: ""
        val chFilter = channel?.takeIf { it.isNotBlank() && it != "todos" }?.let { normalizeText(it) } ?: ""

        val indexed = getCatalogSearchIndex(catalog.archetypes).items
        val items = indexed.mapNotNull { entry ->
            if (catFilter.isNotEmpty() && entry.archetype.cat != catFilter) return@mapNotNull null
            if (chFilter.isNotEmpty() && !entry.normChannel.contains(chFilter)) return@mapNotNull null
            if (qNorm.isNotEmpty() && !entry.normHaystack.contains(qNorm)) return@mapNotNull null
            entry.archetype
        }
        return CatalogSearchResult(catalog.categories.values.toList(), items, catalog.stats)
    }

    fun findSimilarCatalogCases(
        rawText: String,
        topK: Int = 3,
        options: HeuristicOptions = HeuristicOptions()
    ): List<CatalogMatch> {
        val limit = if (topK > 0) topK else 3
        return evaluateWithCatalog(rawText, options).catalogMatches.take(limit)
    }

    fun analyzeText(rawText: String?, options: HeuristicOptions = HeuristicOptions()): HeuristicAnalysisResult {
        val text = (rawText ?: "").trim()
        if (text.isEmpty()) {
            return finalizeResult(
                score = 0,
                riskLevel = "sin_indicios",
                dominantCategory = "general",
                verdictTitle = "Sin Evidencia Ingresada",
                verdictSummary = "Pega un mensaje sospechoso, enlace o nota de captura para ejecutar la evaluación heurística.",
                redFlags = emptyList(),
                legalBasis = "Motor Heurístico Local 100% Offline (LFPDPPP Zero-Knowledge).",
                actions = listOf("Pega el texto completo recibido por WhatsApp, SMS o correo electrónico."),
                tipologia = "Pendiente de análisis",
                entidad = "Ninguna detectada",
                accionInmediata = "Ingresar mensaje",
                evidenceExcerpt = ""
            )
        }

        // Delegate standalone URL to URL auditor
        val trimmedUrlCandidate = text.trim('"', '\'', '`').trim()
        if (!trimmedUrlCandidate.any { it.isWhitespace() } && URL_CANDIDATE_TEXT_RE.containsMatchIn(trimmedUrlCandidate)) {
            val quickArtifacts = extractArtifacts(trimmedUrlCandidate, options)
            if (quickArtifacts.urls.size == 1 && quickArtifacts.emails.isEmpty()) {
                return analyzeUrl(quickArtifacts.urls[0], options)
            }
        }

        val prep = deobfuscateText(text)
        val norm = prep.deobf
        val normRaw = prep.norm
        val normNoDisclaimers = scrubAntiPhishingDisclaimers(norm)
        val artifacts = extractArtifacts(prep.cleaned, options)
        val (matchedEnt, matchedAlias, nonFinancialMatches) = matchSipresAndBrands(norm, options.sipresDb)
        val matchedApps = matchLoanApps(norm, options.appsDb)

        val redFlags = mutableListOf<HeuristicRedFlag>()
        val categoryScores = mutableMapOf<String, Int>()
        var totalScore = 0

        fun addSignal(pts: Int, category: String, badge: String, desc: String, severity: String? = null, evidence: String = "") {
            totalScore += pts
            categoryScores[category] = (categoryScores[category] ?: 0) + pts
            val sev = severity ?: when {
                pts >= 35 -> "critica"
                pts >= 20 -> "alta"
                else -> "media"
            }
            redFlags.add(HeuristicRedFlag(badge, desc, sev, category, evidence))
        }

        val hasAnyUrl = artifacts.urls.isNotEmpty()
        val hasMoneyMention = artifacts.amounts.isNotEmpty() || MONEY_MENTION_RE.containsMatchIn(norm)
        val hasUrgency = URGENCY_RE_1.containsMatchIn(norm) || URGENCY_RE_2.containsMatchIn(norm)
        val hasSecrecy = SECRECY_RE.containsMatchIn(norm)
        val normForCta = norm.replace(CTA_SCRUB_1, " ").replace(CTA_SCRUB_2, " ")
        val hasActionCta = ACTION_CTA_RE.containsMatchIn(normForCta)
        val hasWhatsappOrTelegramChannel = WA_TG_CHANNEL_RE.containsMatchIn(norm)
        val hasImpersonalGreeting = IMPERSONAL_GREETING_RE.containsMatchIn(norm)

        val hasGovBrand = nonFinancialMatches.any { it.type == "gov" }
        val hasDeliveryBrand = nonFinancialMatches.any { it.type == "delivery" }
        val hasStreamingOrTechBrand = nonFinancialMatches.any { it.type == "streaming" || it.type == "tech" || it.type == "telecom" }
        val hasInstitution = matchedEnt != null || matchedAlias != null || hasGovBrand || hasDeliveryBrand || hasStreamingOrTechBrand || nonFinancialMatches.any { it.type == "commerce" }

        // LAYER 0: Obfuscation
        if (prep.hasHomoglyphs || prep.invisibleCount >= 2 || prep.spacedMatches.isNotEmpty() || prep.leetMatches.isNotEmpty() || prep.hasFancyUnicode) {
            val reasons = mutableListOf<String>()
            if (prep.hasHomoglyphs) reasons.add("letras de alfabetos distintos (cirílico/griego)")
            if (prep.invisibleCount >= 2) reasons.add("${prep.invisibleCount} caracteres invisibles")
            if (prep.spacedMatches.isNotEmpty()) reasons.add("palabras espaciadas (${prep.spacedMatches.take(3).joinToString(", ")})")
            if (prep.leetMatches.isNotEmpty()) reasons.add("sustitución de letras por números (${prep.leetMatches.take(3).joinToString(", ")})")
            if (prep.hasFancyUnicode && reasons.isEmpty()) reasons.add("tipografía Unicode alterada")
            addSignal(
                if (prep.hasHomoglyphs || prep.leetMatches.isNotEmpty()) 30 else 25,
                "phishing_bancario",
                "Texto Ofuscado para Evadir Filtros Antispam",
                "Se detectó manipulación intencional del texto (${reasons.joinToString("; ")}), técnica clásica de estafadores.",
                if (prep.hasHomoglyphs) "critica" else "alta",
                prep.leetMatches.firstOrNull() ?: prep.spacedMatches.firstOrNull() ?: ""
            )
        }

        // LAYER 2: Embedded URLs
        val urlIocs = mutableListOf<UrlIoc>()
        var hasUnofficialUrl = false
        var hasShortenerUrl = false
        val sensitiveCtxForUrl = hasInstitution || hasMoneyMention || hasUrgency || SENSITIVE_URL_CTX_RE.containsMatchIn(norm)

        for (rawUrl in artifacts.urls) {
            val uRes = inspectUrlInternal(rawUrl, options.copy(hasSensitiveContext = sensitiveCtxForUrl))
            urlIocs.add(
                UrlIoc(
                    value = uRes.normalized,
                    hostname = uRes.hostname,
                    regDomain = uRes.regDomain,
                    isOfficial = uRes.isOfficial,
                    isSuspicious = uRes.score >= 30,
                    score = uRes.score
                )
            )
            if (!uRes.isOfficial) hasUnofficialUrl = true
            if (uRes.isShortener) hasShortenerUrl = true

            for (rf in uRes.redFlags) {
                if (redFlags.none { it.badge == rf.badge }) {
                    val pts = when (rf.severity) {
                        "critica" -> 40
                        "alta" -> 25
                        else -> 15
                    }
                    addSignal(pts, rf.category.ifEmpty { "url_phishing" }, rf.badge, rf.desc, rf.severity, rf.evidence.ifEmpty { uRes.normalized })
                }
            }
        }

        // LAYER 3: Radar reports, CLABE mismatch, Apps, Foreign phone, Free email
        var matchedRadarReport: RadarCommunityReport? = null
        if (options.radarReports.isNotEmpty()) {
            val textPhones = artifacts.phones.map { it.last10 }.toSet()
            val textClabes = artifacts.clabes.map { it.value }.toSet()
            matchedRadarReport = options.radarReports.firstOrNull { rep ->
                val rPhone = rep.telefono.filter { it.isDigit() }.takeLast(10)
                val rClabe = rep.clabe.filter { it.isDigit() }
                (rPhone.length == 10 && rPhone in textPhones) || (rClabe.length == 18 && rClabe in textClabes)
            }
            if (matchedRadarReport != null) {
                val cat = when (matchedRadarReport.tipo) {
                    "montadeudas" -> "montadeudas_extorsion"
                    "phishing" -> "phishing_bancario"
                    else -> "anticipo_credito_falso"
                }
                addSignal(
                    60,
                    cat,
                    "Coincidencia en Radar Comunitario (${matchedRadarReport.id.ifBlank { "Reporte" }})",
                    "El número o CLABE coincide con el reporte ciudadano \"${matchedRadarReport.nombre}\" (${matchedRadarReport.confirmaciones} confirmaciones).",
                    "critica",
                    matchedRadarReport.telefono.ifBlank { matchedRadarReport.clabe }
                )
            }
        }

        var bankMismatchFound = false
        if (matchedAlias?.abmCode != null && artifacts.clabes.isNotEmpty()) {
            val mismatch = artifacts.clabes.firstOrNull { it.bankCode != matchedAlias.abmCode }
            if (mismatch != null) {
                bankMismatchFound = true
                addSignal(
                    35,
                    "anticipo_credito_falso",
                    "Inconsistencia Bancaria: Marca vs. CLABE Receptora",
                    "El mensaje menciona a ${matchedEnt?.n ?: matchedAlias.brandKey.uppercase(Locale.ROOT)} (ABM ${matchedAlias.abmCode}), pero la cuenta CLABE pertenece a ${mismatch.bankName} (ABM ${mismatch.bankCode}).",
                    "critica",
                    mismatch.value
                )
            }
        }

        val invalidClabe = artifacts.clabes.firstOrNull { !it.isValidCheckDigit }
        if (invalidClabe != null) {
            addSignal(
                15,
                "anticipo_credito_falso",
                "CLABE con Dígito Verificador Inválido",
                "La cuenta ${invalidClabe.value} no supera la validación matemática Módulo 10 de Banxico.",
                "media",
                invalidClabe.value
            )
        }

        var primaryMatchedApp: LoanAppRecord? = null
        if (matchedApps.isNotEmpty()) {
            val unregApp = matchedApps.firstOrNull { it.condusef.equals("NO", ignoreCase = true) }
            val hasCobranzaCtx = COBRANZA_CTX_RE.containsMatchIn(norm)
            if (unregApp != null) {
                primaryMatchedApp = unregApp
                addSignal(
                    40,
                    "montadeudas_extorsion",
                    "App No Regulada en Radar (${unregApp.app})",
                    "Coincide con la app #${unregApp.num} del Radar Comunitario (${unregApp.reportes} reportes ciudadanos, sin registro CONDUSEF).",
                    "critica",
                    unregApp.app
                )
            } else if (hasCobranzaCtx) {
                primaryMatchedApp = matchedApps[0]
                addSignal(
                    20,
                    "montadeudas_extorsion",
                    "App con Reportes en Radar (${primaryMatchedApp.app})",
                    "Mencionada en contexto de préstamo/cobranza; registra ${primaryMatchedApp.reportes} reportes en el Radar Comunitario.",
                    "alta",
                    primaryMatchedApp.app
                )
            }
        }

        val highRiskForeignPhone = artifacts.phones.firstOrNull { p ->
            if (!p.isForeignHighRisk) false
            else if (p.contextualOnly) FOREIGN_CTX_ONLY_RE.containsMatchIn(norm)
            else true
        }
        if (highRiskForeignPhone != null) {
            addSignal(
                35,
                if (FOREIGN_JOB_RE.containsMatchIn(norm)) "empleo_tareas_falso" else "general",
                "Teléfono con Lada Extranjera de Alto Riesgo (${highRiskForeignPhone.country})",
                "Los mensajes financieros, laborales o de premios enviados desde ${highRiskForeignPhone.country} son uno de los principales vectores de fraude en México.",
                "critica",
                highRiskForeignPhone.raw
            )
        }

        val freeEmail = artifacts.emails.firstOrNull { it.isFreeWebmail }
        if (freeEmail != null && (hasInstitution || FREE_EMAIL_CTX_RE.containsMatchIn(norm))) {
            addSignal(
                30,
                when {
                    hasGovBrand -> "gobierno_multas_apoyos"
                    matchedEnt != null || matchedAlias != null -> "phishing_bancario"
                    else -> "general"
                },
                "Correo Gratuito Suplantando Institución (${freeEmail.domain})",
                "Las entidades financieras, tiendas y dependencias públicas nunca operan con cuentas \"@${freeEmail.domain}\".",
                "alta",
                freeEmail.value
            )
        }

        // LAYER 4: 24 Mexican fraud typologies
        val hasCryptoWallet = artifacts.cryptoWallets.isNotEmpty()
        val hasCashChannel = CASH_CHANNEL_RE.containsMatchIn(norm)
        val effectiveNoDisclaimers = if (hasUnofficialUrl || hasShortenerUrl || hasCryptoWallet) norm else normNoDisclaimers

        if (hasCryptoWallet) {
            addSignal(
                35,
                "inversion_cripto_milagro",
                "Dirección de Wallet Criptográfica Detectada (${artifacts.cryptoWallets[0].network})",
                "Las transferencias a carteras cripto (BTC/ETH/USDT) son irreversibles y frecuentes en estafas de inversión, pig butchering y sextorsión.",
                "critica",
                artifacts.cryptoWallets[0].value
            )
        }

        // 1. Phishing bancario
        val bankAlertThreat = BANK_ALERT_1.containsMatchIn(normRaw) || BANK_ALERT_2.containsMatchIn(norm)
        val isLegitPassivePurchaseAlert = LEGIT_PASSIVE_ALERT_RE.containsMatchIn(normRaw) &&
            !hasUnofficialUrl && !highRiskForeignPhone.let { it != null } && freeEmail == null && !hasCryptoWallet &&
            !LEGIT_ACTIVE_DENY_RE.containsMatchIn(normNoDisclaimers)
        if (bankAlertThreat && !isLegitPassivePurchaseAlert && (hasUnofficialUrl || hasActionCta || hasUrgency || artifacts.phones.isNotEmpty() || matchedEnt != null || matchedAlias != null || freeEmail != null)) {
            val strong = hasUnofficialUrl || hasShortenerUrl || BANK_STRONG_RE.containsMatchIn(norm)
            addSignal(
                if (strong) 35 else 22,
                "phishing_bancario",
                "Alerta Falsa de Bloqueo, Cargo o \"Cuenta Empresa\"",
                "Utiliza el miedo a un cargo no reconocido, bloqueo de cuenta o acceso empresarial para presionarte a entrar a un enlace o llamar a estafadores.",
                if (strong) "critica" else "alta"
            )
        }
        if (!isLegitPassivePurchaseAlert && CANCEL_CARGO_1.containsMatchIn(norm) && CANCEL_CARGO_2.containsMatchIn(norm) && (hasUnofficialUrl || hasShortenerUrl || hasActionCta)) {
            addSignal(
                40,
                "phishing_bancario",
                "Trampa de \"Cancela tu Compra / Cargo\" con Enlace Externo",
                "Los bancos reales no envían enlaces acortados o externos para cancelar cargos no reconocidos.",
                "critica"
            )
        }

        // 2. Robo de credenciales / OTP
        val otpRequest = OTP_REQ_1.containsMatchIn(effectiveNoDisclaimers) ||
            OTP_REQ_2.containsMatchIn(effectiveNoDisclaimers) ||
            OTP_REQ_3.containsMatchIn(effectiveNoDisclaimers) ||
            OTP_REQ_4.containsMatchIn(effectiveNoDisclaimers) ||
            OTP_REQ_5.containsMatchIn(effectiveNoDisclaimers)
        if (otpRequest) {
            val isWaHijack = WA_HIJACK_RE.containsMatchIn(effectiveNoDisclaimers)
            addSignal(
                if (isWaHijack) 70 else 50,
                "robo_credenciales_otp",
                if (isWaHijack) "Intento de Secuestro de WhatsApp / Código de 6 Dígitos" else "Solicitud Directa de Código OTP, Claves o INE",
                "Intenta obtener tu código de un solo uso de 6 dígitos, NIP, CVV, contraseña o identificación para tomar control de tus cuentas (alerta SSC-CDMX).",
                "critica"
            )
        }
        if (REMOTE_ACCESS_RE.containsMatchIn(effectiveNoDisclaimers)) {
            addSignal(
                55,
                "robo_credenciales_otp",
                "Engaño de Acceso Remoto o \"Cuenta Segura / Espejo\"",
                "Pide instalar software de control remoto o transferir dinero a una supuesta \"cuenta segura\", táctica típica de vishing bancario.",
                "critica"
            )
        }

        // 3. Anticipo / falso préstamo
        val hasAdvanceFee = ADVANCE_FEE_RE.containsMatchIn(effectiveNoDisclaimers)
        val hasNonLoanAdvance = NON_LOAN_ADVANCE_RE.containsMatchIn(norm)
        if (hasAdvanceFee) {
            addSignal(
                if (hasNonLoanAdvance) 25 else 45,
                "anticipo_credito_falso",
                "Exigencia Ilegal de Pago Previo (Anticipo / Fianza)",
                "Cobro de dinero como supuesta condición para liberar un préstamo, trámite o beneficio. Modus operandi de fraude (Art. 386 CPF).",
                "critica"
            )
        }
        if (hasCashChannel && (hasAdvanceFee || CASH_TRIGGER_RE.containsMatchIn(norm))) {
            addSignal(
                if (hasNonLoanAdvance) 20 else 30,
                if (hasNonLoanAdvance) "general" else "anticipo_credito_falso",
                "Depósito a Tienda de Conveniencia / Cuenta Personal / Ticket",
                "Las entidades reguladas jamás piden depositar fianzas, derechos, seguros ni pagos en OXXO, Spin/STP o cuentas de particulares.",
                "critica"
            )
        }
        if (MIRACLE_LOAN_RE.containsMatchIn(norm)) {
            addSignal(
                25,
                "anticipo_credito_falso",
                "Oferta de Crédito Milagro sin Validación Crediticia",
                "Promete préstamos inmediatos sin buró ni requisitos, gancho clásico de falsas financieras y apps montadeudas.",
                "alta"
            )
        }

        // 4. Montadeudas / cobranza extorsiva
        if (MONTADEUDAS_THREAT_RE.containsMatchIn(norm)) {
            addSignal(
                45,
                "montadeudas_extorsion",
                "Hostigamiento y Amenaza de Difamación a Contactos (Montadeudas)",
                "Amenaza con exhibir o contactar familiares/agenda telefónica. Delito de cobranza extrajudicial ilegal (Art. 284 Bis CPF).",
                "critica"
            )
        }
        if (MONTADEUDAS_20_A.containsMatchIn(norm) && MONTADEUDAS_20_B.containsMatchIn(norm)) {
            addSignal(
                45,
                "montadeudas_extorsion",
                "Esquema \"Montadeudas 2.0\" (Depósito No Solicitado)",
                "Depositan dinero sin tu consentimiento para exigir el doble en 5–7 días bajo amenazas a tus contactos.",
                "critica"
            )
        }
        if (FAKE_LEGAL_THREAT_RE.containsMatchIn(norm)) {
            addSignal(
                35,
                "montadeudas_extorsion",
                "Intimidación con Embargo, Cárcel o Fuerza Pública Falsa",
                "Una deuda civil o préstamo móvil no amerita cárcel ni embargo sin sentencia judicial. Táctica prohibida por el Art. 284 Bis CPF.",
                "critica"
            )
        }
        if (ABUSIVE_DEMAND_1.containsMatchIn(norm) && ABUSIVE_DEMAND_2.containsMatchIn(norm)) {
            addSignal(
                40,
                "montadeudas_extorsion",
                "Amenazas Directas o Insultos en Gestión de Cobro",
                "El uso de insultos o amenazas para exigir un pago constituye cobranza ilícita y posible extorsión (Arts. 284 Bis y 390 CPF).",
                "critica"
            )
        }

        // 5. Paquetería / aduana
        val isDiplomaticRomance = DIPLOMATIC_ROMANCE_RE.containsMatchIn(norm)
        val isFamilyAirport = FAMILY_AIRPORT_RE.containsMatchIn(norm)
        val hasAnyOfficialUrl = artifacts.urls.any { inspectUrlInternal(it, options).isOfficial }
        if (PACKAGE_TERMS_RE.containsMatchIn(norm) && PACKAGE_ISSUE_RE.containsMatchIn(norm) &&
            !isDiplomaticRomance && !isFamilyAirport &&
            (hasUnofficialUrl || hasMoneyMention || hasUrgency || hasActionCta || !hasAnyOfficialUrl)
        ) {
            addSignal(
                if (hasUnofficialUrl || hasMoneyMention) 45 else 30,
                "paqueteria_aduana",
                "Smishing de Paquetería / Entrega Fallida o Aduana",
                "Pretexto clásico para robar datos de tarjeta pidiendo \"actualizar dirección\" o pagar una supuesta tarifa de reenvío/aduana.",
                if (hasUnofficialUrl || hasMoneyMention) "critica" else "alta"
            )
        }

        // 6. Empleo / montalikes
        val jobTerms = JOB_TERMS_RE.containsMatchIn(norm)
        val taskTerms = TASK_TERMS_RE.containsMatchIn(norm)
        val unrealPay = UNREAL_PAY_RE.containsMatchIn(norm)
        if ((jobTerms && taskTerms) || (taskTerms && (unrealPay || hasWhatsappOrTelegramChannel || highRiskForeignPhone != null)) || (jobTerms && unrealPay && (hasWhatsappOrTelegramChannel || highRiskForeignPhone != null || hasUnofficialUrl))) {
            addSignal(
                45,
                "empleo_tareas_falso",
                "Oferta Fraudulenta de Empleo o \"Montalikes\"",
                "Promete ganancias irreales desde el celular por dar likes, reseñas o completar tareas. Suelen enganchar con pagos chicos para luego exigir depósitos.",
                "critica"
            )
            if (unrealPay && (hasWhatsappOrTelegramChannel || hasUnofficialUrl || highRiskForeignPhone != null)) {
                addSignal(
                    25,
                    "empleo_tareas_falso",
                    "Reclutamiento con Pago Diario Irreal vía Mensajería",
                    "Exige contactar por WhatsApp o Telegram para tareas sencillas con pagos diarios fuera de mercado.",
                    "critica"
                )
            }
        } else if (jobTerms && (hasWhatsappOrTelegramChannel || unrealPay)) {
            addSignal(
                25,
                "empleo_tareas_falso",
                "Oferta Laboral No Solicitada con Señales de Riesgo",
                "Reclutamiento no solicitado con pagos diarios elevados o contacto exclusivo por mensajería.",
                "alta"
            )
        }

        // 7. Gobierno / multas / bienestar
        val govIssue = GOV_ISSUE_RE.containsMatchIn(norm)
        val hasOfficialGovUrl = urlIocs.any { it.regDomain == "gob.mx" || it.regDomain.endsWith(".gob.mx") || it.regDomain == "cfe.mx" }
        if ((hasGovBrand || GOV_FALLBACK_RE.containsMatchIn(norm)) && govIssue &&
            (hasUnofficialUrl || hasWhatsappOrTelegramChannel || hasMoneyMention || hasUrgency || freeEmail != null || highRiskForeignPhone != null || norm.contains("comparte este enlace"))
        ) {
            if (!hasOfficialGovUrl || hasUnofficialUrl || hasWhatsappOrTelegramChannel || freeEmail != null) {
                addSignal(
                    70,
                    "gobierno_multas_apoyos",
                    "Suplantación de Trámite Gubernamental, Fotomulta o Bono Bienestar",
                    "Usa el nombre de dependencias públicas (SAT, CFE, Fotomultas, Bienestar, Becas) mediante canales o dominios no oficiales (.gob.mx).",
                    "critica"
                )
            }
        }

        // 8. Citas falsas SRE / AFORE / INFONAVIT
        val sreOrVisaFake = SRE_VISA_1.containsMatchIn(norm) && SRE_VISA_2.containsMatchIn(norm)
        val aforeCashout = AFORE_1.containsMatchIn(norm) && AFORE_2.containsMatchIn(norm)
        if ((sreOrVisaFake || aforeCashout) && (!hasOfficialGovUrl || hasUnofficialUrl || hasCashChannel || hasWhatsappOrTelegramChannel || AFORE_URG_RE.containsMatchIn(norm))) {
            addSignal(
                70,
                "tramites_citas_falsas",
                if (sreOrVisaFake) "Fraude de Cita Falsa (Pasaporte SRE / Visa / Licencia)" else "Gestoría Engañosa de Retiro INFONAVIT / Mejoravit / AFORE",
                "Los trámites oficiales nunca se pagan en referencias OXXO enviadas por SMS ni prometen sacar el 100% de tu subcuenta en efectivo por WhatsApp.",
                "critica"
            )
        }

        // 9. Suplantación familiar
        val familyGreeting = FAMILY_GREETING_RE.containsMatchIn(norm)
        val phoneChangeExcuse = PHONE_CHANGE_RE.containsMatchIn(norm)
        val usAduanaExcuse = US_ADUANA_RE.containsMatchIn(norm)
        val moneyAsk = MONEY_ASK_RE.containsMatchIn(norm)
        if (familyGreeting && (phoneChangeExcuse || usAduanaExcuse || moneyAsk)) {
            val criticalFam = (phoneChangeExcuse && moneyAsk) || (usAduanaExcuse && moneyAsk) || usAduanaExcuse
            addSignal(
                if (criticalFam) 70 else 40,
                "suplantacion_familiar",
                if (usAduanaExcuse) "Estafa \"Pariente de EUA Detenido en Aduana\"" else "Estafa de Suplantación Familiar (\"Hola Mamá / Nuevo Número\")",
                "Un estafador finge ser un familiar que cambió de número, tuvo una emergencia o fue detenido en aduana para pedir dinero urgente.",
                if (criticalFam) "critica" else "alta"
            )
        }

        // 10. La Patrona / Sobre Amarillo
        if ((PATRONA_PERSONA_RE.containsMatchIn(norm) && PATRONA_ACTION_RE.containsMatchIn(norm)) ||
            (SOBRE_AMARILLO_RE.containsMatchIn(norm) && (hasCashChannel || hasMoneyMention || SOBRE_CTX_RE.containsMatchIn(norm)))
        ) {
            addSignal(
                80,
                "la_patrona_sobre_amarillo",
                "Estafa \"La Patrona\" / El Sobre Amarillo (Alerta SSC-CDMX)",
                "Suplantación de empleadores (incluyendo audios con IA) para inducirte a entregar dinero, alhajas o sobres y depositar en OXXO/banco.",
                "critica"
            )
        }

        // 11. Transferencia por error SPEI
        if (WRONG_TRANSFER_RE.containsMatchIn(norm) && (REDIRECT_RETURN_RE.containsMatchIn(norm) || artifacts.clabes.isNotEmpty() || hasMoneyMention)) {
            addSignal(
                70,
                "transferencia_por_error",
                "Estafa de \"Transferencia por Error\" SPEI",
                "Solicita devolver un supuesto depósito erróneo a otra cuenta o CLABE diferente. Verifica en el CEP de Banxico y no triangules dinero.",
                "critica"
            )
        }

        // 12. Falso jefe / BEC
        if ((BOSS_PERSONA_RE.containsMatchIn(norm) && BOSS_LURE_RE.containsMatchIn(norm)) ||
            (GIFT_CARD_RE.containsMatchIn(norm) && GIFT_CARD_CTX_RE.containsMatchIn(norm))
        ) {
            addSignal(
                75,
                "falso_jefe_bec",
                "Suplantación de Jefe / Fraude de Gift Cards (BEC)",
                "Finge ser un directivo en junta para exigir la compra de tarjetas de regalo (Amazon/Apple/OXXO) o cambiar cuentas de proveedores.",
                "critica"
            )
        }

        // 13. Inversión milagro / cripto / Ponzi
        val investTerms = INVEST_TERMS_RE.containsMatchIn(norm)
        val cryptoCombo = CRYPTO_COMBO_1.containsMatchIn(norm) && CRYPTO_COMBO_2.containsMatchIn(norm)
        if (investTerms || cryptoCombo) {
            addSignal(
                45,
                "inversion_cripto_milagro",
                "Promesa de Inversión Milagro / Esquema Ponzi o Cripto",
                "Ofrece ganancias extraordinarias garantizadas o sin riesgo, suplantando empresas como PEMEX/CFE o captando vía Telegram/WhatsApp.",
                "critica"
            )
            if (hasWhatsappOrTelegramChannel || hasUnofficialUrl || hasGovBrand || cryptoCombo || hasCryptoWallet) {
                addSignal(
                    25,
                    "inversion_cripto_milagro",
                    "Captación de Inversión por Canal No Regulado",
                    "Combina promesas de rendimiento irreal con contacto por WhatsApp/Telegram, criptomonedas o suplantación estatal.",
                    "critica"
                )
            }
        }

        // 14. Pig butchering / romance
        val pigOpener = PIG_OPENER_1.containsMatchIn(norm) && PIG_OPENER_2.containsMatchIn(norm)
        val pigWithdraw = PIG_WITHDRAW_RE.containsMatchIn(norm)
        if (pigOpener || isDiplomaticRomance || pigWithdraw) {
            addSignal(
                75,
                "pig_butchering_romance",
                if (isDiplomaticRomance) "Estafa Romántica / Paquete Diplomático Falso" else "Fraude \"Pig Butchering\" (Inversión / Número Equivocado)",
                "Combina manipulación afectiva o falsa simpatía por \"error de número\" para llevarte a plataformas falsas de USDT/oro o pagos aduanales.",
                "critica"
            )
        }

        // 15. Recovery scam
        val recoveryClaim = RECOVERY_CLAIM_RE.containsMatchIn(norm)
        if (recoveryClaim && RECOVERY_FEE_RE.containsMatchIn(norm)) {
            addSignal(
                75,
                "agencia_recuperacion_falsa",
                "Falsa Agencia de Recuperación de Fondos (Recovery Scam)",
                "Promete recuperar dinero perdido en fraudes previos fingiendo respaldo oficial y cobrando cuota previa de expediente (alerta CERT-MX).",
                "critica"
            )
        }

        // 16. Extorsión directa / secuestro virtual
        val cartelThreat = CARTEL_THREAT_RE.containsMatchIn(norm)
        val virtualKidnap = VIRTUAL_KIDNAP_1.containsMatchIn(norm) && VIRTUAL_KIDNAP_2.containsMatchIn(norm)
        if (cartelThreat || virtualKidnap) {
            addSignal(
                85,
                "extorsion_derecho_piso",
                if (virtualKidnap) "Intento de Secuestro Virtual / Extorsión Telefónica" else "Extorsión Directa / Derecho de Piso",
                "Usa miedo extremo o amenazas de supuesto grupo armado para exigir cuotas inmediatas. NO pagues, cuelga y reporta al 089 / 911.",
                "critica"
            )
        }

        // 17. Phishing Meta / soporte redes
        val metaThreat = META_THREAT_RE.containsMatchIn(norm)
        if (META_PLATFORM_RE.containsMatchIn(norm) && metaThreat && (hasUnofficialUrl || hasUrgency || hasActionCta)) {
            addSignal(
                70,
                "soporte_redes_baneo",
                "Phishing de Soporte de Redes / Falso Copyright Meta",
                "Simula infracciones de derechos de autor o suspensión de página para robar tus credenciales mediante un formulario falso de apelación.",
                "critica"
            )
        }

        // 18. Premio / sorteo falso
        val prizeTerms = PRIZE_TERMS_RE.containsMatchIn(norm)
        if (prizeTerms) {
            addSignal(
                if (hasUnofficialUrl || hasMoneyMention || hasActionCta) 45 else 30,
                "premio_sorteo_falso",
                "Premio o Sorteo Falso (Gancho de Phishing)",
                "Promete premios, tarjetas de regalo o aniversario de marcas sin haber participado para robar datos o cobrar un falso envío.",
                if (hasUnofficialUrl || hasMoneyMention) "critica" else "alta"
            )
        }

        // 19. Suscripción / streaming / telecom
        if (SUB_ISSUE_RE.containsMatchIn(norm) && (hasStreamingOrTechBrand || SUB_FALLBACK_RE.containsMatchIn(norm)) &&
            (hasUnofficialUrl || hasActionCta || hasUrgency || freeEmail != null)
        ) {
            addSignal(
                if (hasUnofficialUrl) 45 else 30,
                "suscripcion_streaming_falsa",
                "Phishing de Suscripción o Pago Rechazado",
                "Simula un problema de facturación en streaming, nube o telefonía para capturar los datos de tu tarjeta bancaria.",
                if (hasUnofficialUrl) "critica" else "alta"
            )
        }

        // 20. Compraventa falsa
        if (RESALE_SCAM_RE.containsMatchIn(norm)) {
            addSignal(
                50,
                "compraventa_falsa",
                "Patrón de Estafa en Compraventa / Falso Comprobante",
                "Tácticas clásicas de fraude en Marketplace: cheques salvo buen cobro, envío de Uber/chofer o exigencia de apartado previo.",
                "critica"
            )
        }

        // 21. Rentas / remates / boletos / viajes
        val fakeRental = RENTAL_1.containsMatchIn(norm) && RENTAL_2.containsMatchIn(norm)
        val fakeForeclosure = FORECLOSURE_1.containsMatchIn(norm) && FORECLOSURE_2.containsMatchIn(norm)
        val fakeTickets = TICKETS_1.containsMatchIn(norm) && TICKETS_2.containsMatchIn(norm) && TICKETS_3.containsMatchIn(norm)
        val fakeTravel = TRAVEL_1.containsMatchIn(norm) && TRAVEL_2.containsMatchIn(norm)
        if (fakeRental || fakeForeclosure || fakeTickets || fakeTravel) {
            addSignal(
                70,
                "rentas_viajes_boletos_falsos",
                when {
                    fakeRental -> "Renta Fantasma / Apartado Previo sin Visita"
                    fakeTickets -> "Reventa Fraudulenta de Boletos"
                    fakeTravel -> "Paquete Vacacional / Agencia Fantasma"
                    else -> "Remate Bancario con Anticipo Riesgoso"
                },
                "Exige depósito de apartado por inmuebles, remates, viajes o boletos bajo presión y sin garantías verificables (alerta CERT-MX).",
                "critica"
            )
        }

        // 22. Sextorsión
        if (SEXTORTION_RE.containsMatchIn(norm)) {
            addSignal(
                70,
                "sextorsion_chantaje",
                "Sextorsión / Chantaje Digital Masivo",
                "Amenaza con difundir supuesto material íntimo salvo que pagues en criptomonedas. En la enorme mayoría de los casos es un engaño masivo.",
                "critica"
            )
        }

        // 23. Malware / APK / factura
        val hasMalwareExt = MALWARE_EXT_RE.containsMatchIn(text) || urlIocs.any { Regex("\\.(?:apk|zip|exe|msi|scr|bat)", RegexOption.IGNORE_CASE).containsMatchIn(it.value) }
        if (hasMalwareExt && (MALWARE_LURE_RE.containsMatchIn(norm) || hasUnofficialUrl || MALWARE_ACTION_RE.containsMatchIn(norm))) {
            addSignal(
                65,
                "malware_apk_factura",
                "Alerta de Malware Disfrazado de Factura / APK / Citatorio",
                "Distribuye archivos ejecutables (.apk, .zip, .exe, .scr) haciéndose pasar por facturas SAT, comprobantes SPEI o citatorios (CONDUSEF Com. 114).",
                "critica"
            )
        }

        // Transversal social engineering modifiers
        if (hasUrgency && (hasMoneyMention || hasAnyUrl || hasActionCta || hasWhatsappOrTelegramChannel)) {
            addSignal(15, "general", "Urgencia Artificial / Presión de Tiempo", "Impone plazos cortos para impedir que pienses o verifiques por canales oficiales.", "media")
        }
        if (hasSecrecy) {
            addSignal(20, "general", "Inducción al Secreto o Aislamiento", "Pide no comentar la operación con nadie, señal clásica para evitar que te adviertan del fraude.", "alta")
        }
        if (hasImpersonalGreeting && (matchedEnt != null || matchedAlias != null || hasGovBrand || Regex("premio|ganaste|banco|cuenta|tarjeta|credito").containsMatchIn(norm))) {
            addSignal(10, "general", "Saludo Genérico en Aviso Sensible", "Los bancos y dependencias oficiales suelen dirigirse a ti por tu nombre completo o últimos dígitos.", "media")
        }

        // LAYER 5: Synergies
        if (hasInstitution && hasUnofficialUrl) {
            val synCat = when {
                hasGovBrand -> "gobierno_multas_apoyos"
                hasDeliveryBrand -> "paqueteria_aduana"
                nonFinancialMatches.any { it.type == "social" } && metaThreat -> "soporte_redes_baneo"
                hasStreamingOrTechBrand -> "suscripcion_streaming_falsa"
                else -> "phishing_bancario"
            }
            addSignal(30, synCat, "Marca/Institución + Enlace No Oficial", "Combina el nombre de una marca o dependencia conocida con un dominio externo no autorizado.", "critica")
        }
        if (hasDeliveryBrand && hasUnofficialUrl) {
            addSignal(25, "paqueteria_aduana", "Paquetería + Dominio No Oficial", "Las paqueterías no gestionan direcciones ni pagos desde enlaces ajenos a su dominio oficial.", "critica")
        }
        if (hasUrgency && hasMoneyMention && (hasUnofficialUrl || hasWhatsappOrTelegramChannel || hasCashChannel || artifacts.clabes.isNotEmpty())) {
            addSignal(25, "general", "Tríada de Fraude: Urgencia + Dinero + Canal Externo", "Presiona con urgencia para enviar dinero o actuar mediante canales no institucionales.", "critica")
        }
        if (hasInstitution && freeEmail != null) {
            addSignal(25, "general", "Entidad Oficial Asociada a Correo Gratuito", "Combina una marca reconocida con una cuenta de correo público gratuito.", "alta")
        }
        if (highRiskForeignPhone != null && (jobTerms || taskTerms || matchedEnt != null || matchedAlias != null || investTerms || prizeTerms)) {
            addSignal(30, if (jobTerms || taskTerms) "empleo_tareas_falso" else "general", "Lada Extranjera + Propuesta Financiera o Laboral", "Combinación de altísima probabilidad de fraude organizado internacional.", "critica")
        }
        if (hasShortenerUrl && hasActionCta) {
            addSignal(25, "url_phishing", "Enlace Acortado + Llamado Directo a la Acción", "Pide hacer clic o ingresar datos a través de un enlace que oculta su dirección real.", "alta")
        }

        val distinctCategories = redFlags.mapNotNull { it.category.takeIf { c -> c.isNotEmpty() } }.toSet()
        if (distinctCategories.size >= 3) {
            totalScore += 15
        }

        if (matchedEnt != null && totalScore >= 35 && !recoveryClaim) {
            totalScore = min(100, totalScore + 15)
            redFlags.add(
                0,
                HeuristicRedFlag(
                    "Suplantación de Identidad contra ${matchedEnt.n} (Folio SIPRES #${matchedEnt.f})",
                    "El mensaje utiliza el nombre de la entidad regulada \"${matchedEnt.s}\" dentro de un patrón de riesgo o canal no oficial.",
                    "critica",
                    if ((categoryScores["anticipo_credito_falso"] ?: 0) > 0) "anticipo_credito_falso" else "phishing_bancario",
                    matchedEnt.n
                )
            )
        }

        val ruleScore = min(100, totalScore)

        // LAYER 3B: MX Fraud Catalog ML + Archetype Similarity
        val catEval = evaluateWithCatalog(prep.cleaned, options)
        val topMatch = catEval.catalogMatches.firstOrNull()
        val allUrlsOfficial = artifacts.urls.isEmpty() || urlIocs.all { it.isOfficial }
        val hasLegitSender = matchedEnt != null || matchedAlias != null || nonFinancialMatches.any { it.type in setOf("delivery", "commerce", "gov", "streaming", "telecom") }
        val hasPassiveTransactional = PASSIVE_TXN_RE.containsMatchIn(normRaw)
        val hasLegitMarkers = LEGIT_MARKERS_RE.containsMatchIn(normRaw)
        val hasNoDangerSignals = !hasUnofficialUrl && !hasShortenerUrl && !hasCryptoWallet &&
            highRiskForeignPhone == null && freeEmail == null && primaryMatchedApp == null &&
            matchedRadarReport == null && !bankMismatchFound && !hasMalwareExt && !hasActionCta
        val isClearlyBenign = ruleScore == 0 && hasNoDangerSignals && (
            (hasLegitSender && (hasPassiveTransactional || hasLegitMarkers) && allUrlsOfficial) ||
                (!hasMoneyMention && !hasUrgency && !hasSecrecy && catEval.meaningfulTokens <= 14) ||
                (HARD_LEGIT_RE.containsMatchIn(normRaw) && allUrlsOfficial)
            )

        if (catEval.available && !isClearlyBenign) {
            if (ruleScore >= 30 && ((topMatch != null && topMatch.similarity >= 42) || (catEval.mlScore != null && catEval.mlScore >= 75))) {
                val boost = if (topMatch != null && topMatch.similarity >= 55) 15 else 10
                totalScore = min(100, totalScore + boost)
                val catTotalMsgs = catEval.catalogStats?.totalMessages ?: 3000
                redFlags.add(
                    HeuristicRedFlag(
                        badge = if (topMatch != null && topMatch.similarity >= 42) "Patrón Confirmado en Catálogo MX (${topMatch.similarity}% similitud)"
                        else "Confirmado por Modelo Estadístico MX (${catEval.mlScore}% riesgo)",
                        desc = if (topMatch != null && topMatch.similarity >= 42) "Coincide estrechamente con \"${topMatch.title}\" (${topMatch.source})."
                        else "El clasificador entrenado con $catTotalMsgs+ mensajes mexicanos confirma alta probabilidad de fraude.",
                        severity = if (totalScore >= 65) "critica" else "alta",
                        category = topMatch?.cat ?: catEval.mlCategory ?: "general",
                        evidence = topMatch?.id ?: "ML ${catEval.mlScore}%"
                    )
                )
            } else if (ruleScore < 30 && (
                    (catEval.mlScore != null && catEval.mlScore >= 82 && catEval.meaningfulTokens >= 5) ||
                        (catEval.mlScore != null && catEval.mlScore >= 70 && topMatch != null && topMatch.similarity >= 45)
                    )
            ) {
                val mlScoreVal = catEval.mlScore ?: 0
                val rescuePts = when {
                    mlScoreVal >= 90 -> 55
                    mlScoreVal >= 82 -> 45
                    else -> 38
                }
                totalScore = min(100, totalScore + rescuePts)
                val rescueCat = (if (topMatch != null && topMatch.similarity >= 40) topMatch.cat else catEval.mlCategory) ?: "general"
                categoryScores[rescueCat] = (categoryScores[rescueCat] ?: 0) + rescuePts
                val catTotalMsgs = catEval.catalogStats?.totalMessages ?: 3000
                redFlags.add(
                    HeuristicRedFlag(
                        badge = "Detección Inteligente por Modelo Estadístico MX ($mlScoreVal%)",
                        desc = "Aunque usa redacción atípica o parafraseada, el vocabulario coincide con patrones maliciosos del corpus de $catTotalMsgs+ mensajes mexicanos.",
                        severity = "alta",
                        category = rescueCat,
                        evidence = catEval.mlTopTokens.take(4).joinToString(", ")
                    )
                )
            }
        }

        // LAYER 6: Dominant category & final verdict
        var dominantCategory = "general"
        var bestCatScore = 0
        for ((cat, s) in categoryScores) {
            if (cat == "general" || cat == "url_phishing") continue
            if (s > bestCatScore) {
                bestCatScore = s
                dominantCategory = cat
            }
        }
        val urlCatScore = categoryScores["url_phishing"] ?: 0
        if (bestCatScore < 30 && urlCatScore > bestCatScore) {
            dominantCategory = "url_phishing"
        }
        if (dominantCategory == "general" && redFlags.isNotEmpty() && redFlags[0].category.isNotEmpty()) {
            dominantCategory = redFlags[0].category
        }

        val iocs = HeuristicIocs(
            urls = urlIocs,
            clabes = artifacts.clabes,
            cards = artifacts.cards,
            phones = artifacts.phones,
            emails = artifacts.emails,
            apps = matchedApps.map { AppIoc(it.num, it.app, it.condusef, it.reportes) },
            cryptoWallets = artifacts.cryptoWallets,
            amounts = artifacts.amounts
        )
        val primaryClabe = artifacts.clabes.firstOrNull()?.value
        val entidadLabel = when {
            matchedEnt != null -> "${matchedEnt.n} (Folio #${matchedEnt.f})"
            primaryMatchedApp != null -> "${primaryMatchedApp.app} (Radar #${primaryMatchedApp.num})"
            nonFinancialMatches.isNotEmpty() -> nonFinancialMatches[0].name
            matchedAlias != null -> matchedAlias.brandKey.uppercase(Locale.ROOT)
            else -> "Sin entidad identificada"
        }

        val mlScoreFinal = if (isClearlyBenign && catEval.mlScore != null) min(catEval.mlScore, 15) else catEval.mlScore
        val mlConfFinal = if (isClearlyBenign) "baja" else catEval.mlConfidence
        val mlTokensFinal = if (isClearlyBenign) emptyList() else catEval.mlTopTokens
        val mlCatFinal = if (isClearlyBenign) null else catEval.mlCategory
        val catalogMatchesFinal = if (isClearlyBenign) emptyList() else catEval.catalogMatches

        if (totalScore == 0 && redFlags.isEmpty()) {
            if (hasLegitSender && (hasPassiveTransactional || hasLegitMarkers) && allUrlsOfficial &&
                highRiskForeignPhone == null && freeEmail == null && !hasCryptoWallet
            ) {
                return finalizeResult(
                    score = 5,
                    ruleScore = ruleScore,
                    mlScore = mlScoreFinal,
                    mlConfidence = mlConfFinal,
                    mlTopTokens = mlTokensFinal,
                    mlCategory = mlCatFinal,
                    catalogMatches = catalogMatchesFinal,
                    catalogStats = catEval.catalogStats,
                    riskLevel = "bajo",
                    dominantCategory = "legitimo",
                    verdictTitle = "Sin Indicios de Fraude (Formato Transaccional Estándar)",
                    verdictSummary = "No se detectaron enlaces sospechosos, exigencias de pago, robo de claves ni patrones de intimidación.",
                    redFlags = emptyList(),
                    legalBasis = "Ley para la Transparencia y Ordenamiento de los Servicios Financieros (LTOSF).",
                    actions = listOf(
                        "Aun con formato estándar, nunca compartas códigos OTP, NIP ni contraseñas por teléfono o SMS.",
                        "Si no reconoces una operación mencionada, verifica directamente dentro de tu app bancaria oficial."
                    ),
                    tipologia = "Notificación Informativa Estándar",
                    entidad = entidadLabel,
                    accionInmediata = "Comunicación Estándar",
                    iocs = iocs,
                    primaryClabe = primaryClabe,
                    evidenceExcerpt = text,
                    matchedEnt = matchedEnt,
                    matchedApp = primaryMatchedApp
                )
            }

            return finalizeResult(
                score = 10,
                ruleScore = ruleScore,
                mlScore = mlScoreFinal,
                mlConfidence = mlConfFinal,
                mlTopTokens = mlTokensFinal,
                mlCategory = mlCatFinal,
                catalogMatches = catalogMatchesFinal,
                catalogStats = catEval.catalogStats,
                riskLevel = "sin_indicios",
                dominantCategory = "general",
                verdictTitle = "Sin Señales Conocidas de Fraude — Verifica el Remitente",
                verdictSummary = "El texto no coincide con patrones conocidos de estafa, pero esto NO garantiza al 100% que sea legítimo. Verifica el remitente si pide alguna acción.",
                redFlags = emptyList(),
                legalBasis = "Evaluación heurística híbrida local de carácter preventivo (LFPDPPP Zero-Knowledge).",
                actions = listOf(
                    "Si el mensaje te pide dinero, datos personales o entrar a un enlace posterior, no confíes sin verificar.",
                    "Puedes copiar el enlace exacto o cuenta CLABE en sus pestañas de verificación para un análisis puntual.",
                    "Nunca compartas códigos SMS, NIP ni contraseñas."
                ),
                tipologia = "Sin Señales Conocidas",
                entidad = entidadLabel,
                accionInmediata = "Verificar Remitente",
                iocs = iocs,
                primaryClabe = primaryClabe,
                evidenceExcerpt = text,
                matchedEnt = matchedEnt,
                matchedApp = primaryMatchedApp
            )
        }

        val finalScore = min(100, totalScore)
        val meta = buildVerdictMeta(dominantCategory, finalScore, redFlags.size, isUrlMode = false)
        val summaryParts = mutableListOf<String>()
        when {
            finalScore >= 65 -> {
                summaryParts.add("Se detectaron ${redFlags.size} indicadores de alto riesgo asociados a ${meta.tipologia.lowercase(Locale.ROOT)}.")
                if (bankMismatchFound) summaryParts.add("Además, la CLABE receptora no coincide con el banco mencionado.")
                if (hasUnofficialUrl) summaryParts.add("Incluye al menos un enlace no oficial o de riesgo.")
                if (hasCryptoWallet) summaryParts.add("Incluye una dirección de wallet criptográfica.")
            }
            finalScore >= 30 -> summaryParts.add("Presenta ${redFlags.size} señales de alerta; no compartas datos ni realices depósitos sin verificar en canales oficiales.")
            else -> summaryParts.add("Presenta indicadores leves o un elemento no catalogado; verifica el remitente antes de actuar.")
        }

        return finalizeResult(
            score = finalScore,
            ruleScore = ruleScore,
            mlScore = mlScoreFinal,
            mlConfidence = mlConfFinal,
            mlTopTokens = mlTokensFinal,
            mlCategory = mlCatFinal,
            catalogMatches = catalogMatchesFinal,
            catalogStats = catEval.catalogStats,
            riskLevel = meta.riskLevel,
            dominantCategory = dominantCategory,
            verdictTitle = meta.verdictTitle,
            verdictSummary = summaryParts.joinToString(" "),
            redFlags = redFlags,
            legalBasis = meta.legalBasis,
            actions = meta.actions,
            tipologia = meta.tipologia,
            entidad = entidadLabel,
            accionInmediata = meta.accionInmediata,
            iocs = iocs,
            primaryClabe = primaryClabe,
            evidenceExcerpt = text,
            matchedEnt = matchedEnt,
            matchedApp = primaryMatchedApp
        )
    }

    fun analyzeImageEvidence(
        meta: ImageEvidenceMeta,
        transcribedText: String?,
        options: HeuristicOptions = HeuristicOptions()
    ): HeuristicAnalysisResult {
        val fileName = meta.name.ifBlank { "captura.png" }
        val sizeKb = if (meta.size > 0) String.format(Locale.US, "%.1f KB", meta.size / 1024.0) else "tamaño desconocido"
        val dims = if (meta.width > 0 && meta.height > 0) "${meta.width}×${meta.height} px" else "dimensiones no legibles"
        val exifStatus = if (meta.exifSanitized) "metadatos EXIF/GPS depurados en memoria local"
        else "sin recodificación canvas (formato no procesado)"

        val redFlags = mutableListOf<HeuristicRedFlag>()
        var score = 0
        var dominantCategory = "general"

        val normFileName = normalizeText(fileName.replace(Regex("\\.[^/.]+$"), "").replace(Regex("[_-]+"), " "))
        if (IMG_RISK_NAME_RE.containsMatchIn(normFileName)) {
            score += 30
            redFlags.add(
                HeuristicRedFlag(
                    "Palabra clave de riesgo en nombre de archivo",
                    "El nombre del archivo (\"$fileName\") contiene términos frecuentemente asociados a cobranza agresiva o solicitudes de depósito.",
                    "alta",
                    "general",
                    fileName
                )
            )
        }

        val appsFromFile = matchLoanApps(normFileName, options.appsDb)
        val matchedApp = appsFromFile.firstOrNull { it.condusef.equals("NO", ignoreCase = true) } ?: appsFromFile.firstOrNull()
        if (matchedApp != null) {
            score += 35
            dominantCategory = "montadeudas_extorsion"
            redFlags.add(
                HeuristicRedFlag(
                    "Nombre coincide con app en Radar (${matchedApp.app})",
                    "Se detectó coincidencia con la aplicación #${matchedApp.num} (${matchedApp.reportes} reportes ciudadanos en el Radar Comunitario).",
                    "critica",
                    "montadeudas_extorsion",
                    matchedApp.app
                )
            )
        }

        val ocrText = (transcribedText ?: "").trim()
        val ocrMeta = options.ocrMeta
        val qrAudit = options.qrAudit

        var textEval: HeuristicAnalysisResult? = null
        if (ocrText.isNotEmpty()) {
            textEval = analyzeText(ocrText, options)
            score += textEval.score
            if (textEval.dominantCategory.isNotEmpty() && textEval.dominantCategory != "general") {
                dominantCategory = textEval.dominantCategory
            }
            redFlags.addAll(textEval.redFlags)
        }

        val seenBadges = redFlags.map { it.badge }.toMutableSet()
        fun pushUnique(rf: HeuristicRedFlag) {
            if (rf.badge.isNotBlank() && seenBadges.add(rf.badge)) redFlags.add(rf)
        }

        if (qrAudit != null) {
            val qrScore = qrAudit.riskScore.coerceIn(0, 100)
            score = max(score, qrScore) + if (score > 0 && qrScore >= 30) min(20, (min(score, qrScore) * 0.25).roundToInt()) else 0
            qrAudit.extraRedFlags.forEach(::pushUnique)
            qrAudit.urlAudit?.redFlags?.forEach(::pushUnique)
            qrAudit.textAudit?.redFlags?.forEach(::pushUnique)
            when {
                qrAudit.payloadType == "crypto_uri" -> dominantCategory = "inversion_cripto_milagro"
                qrAudit.urlAudit != null && qrAudit.urlAudit.score >= 30 && (textEval == null || textEval.score < qrAudit.riskScore) ->
                    dominantCategory = "url_phishing"
                qrAudit.textAudit != null && qrAudit.textAudit.dominantCategory != "general" && (textEval == null || textEval.score < qrAudit.textAudit.score) ->
                    dominantCategory = qrAudit.textAudit.dominantCategory
            }
        }

        val finalScore = min(100, score)
        val hasSignals = redFlags.isNotEmpty()
        val hasContent = ocrText.isNotEmpty() || qrAudit != null
        val metaVerdict = buildVerdictMeta(dominantCategory, finalScore, redFlags.size, isUrlMode = qrAudit?.urlAudit != null && ocrText.isEmpty())

        val verdictTitle = when {
            ocrMeta?.autoExtracted == true && ocrText.isEmpty() && qrAudit == null && !hasSignals ->
                "Captura procesada con OCR local — no se detectó texto legible"
            qrAudit != null && finalScore >= 65 -> when (qrAudit.payloadType) {
                "url" -> "¡Alerta de QRishing (Enlace Malicioso en Código QR)!"
                "crypto_uri" -> "¡Alerta de QR de Pago Cripto Irreversible!"
                else -> metaVerdict.verdictTitle
            }
            hasContent && finalScore < 15 && (textEval == null || textEval.riskLevel == "sin_indicios") && (qrAudit == null || qrAudit.riskScore < 15) ->
                if (qrAudit?.urlAudit?.isOfficial == true) "Código QR hacia Dominio Oficial Verificado"
                else "Captura Sin Señales Conocidas — Verifica el Remitente"
            finalScore >= 65 -> metaVerdict.verdictTitle
            finalScore >= 30 -> if (qrAudit != null) "Código QR / Captura con Indicadores de Riesgo" else "Captura con Indicadores de Riesgo"
            hasSignals -> if (qrAudit != null) "Código QR / Captura con Indicios Preliminares" else "Captura con Indicios Preliminares"
            ocrText.isNotEmpty() && textEval?.riskLevel == "bajo" -> textEval.verdictTitle
            else -> "Captura depurada sin OCR automático — pega el texto visible para análisis completo"
        }

        val summaryParts = mutableListOf("Archivo: $fileName ($sizeKb, $dims, ${meta.type}, $exifStatus).")
        if (qrAudit != null && qrAudit.summary.isNotBlank()) summaryParts.add(qrAudit.summary)
        when {
            ocrMeta?.autoExtracted == true && ocrText.isNotEmpty() ->
                summaryParts.add("Texto extraído automáticamente mediante ${ocrMeta.engine} (confianza ${ocrMeta.confidence}%).")
            ocrText.isNotEmpty() ->
                summaryParts.add("Se evaluó junto con el texto visible proporcionado.")
            !hasSignals && qrAudit == null && ocrMeta?.autoExtracted != true ->
                summaryParts.add("Usa el escáner ML Kit o pega el texto visible para analizar amenazas, URLs o CLABEs.")
        }

        val urls = (textEval?.iocs?.urls ?: emptyList()).toMutableList()
        val clabes = (textEval?.iocs?.clabes ?: emptyList()).toMutableList()
        val cards = textEval?.iocs?.cards ?: emptyList()
        val phones = (textEval?.iocs?.phones ?: emptyList()).toMutableList()
        val emails = (textEval?.iocs?.emails ?: emptyList()).toMutableList()
        val apps = (textEval?.iocs?.apps ?: matchedApp?.let { listOf(AppIoc(it.num, it.app, it.condusef, it.reportes)) } ?: emptyList())
        val wallets = (textEval?.iocs?.cryptoWallets ?: emptyList()).toMutableList()
        val amounts = (textEval?.iocs?.amounts ?: emptyList()).toMutableList()

        if (qrAudit != null) {
            val qrUrlInfo = qrAudit.urlAudit?.iocs?.urls?.firstOrNull()
            if (qrUrlInfo != null && urls.none { it.value == qrUrlInfo.value }) {
                urls.add(qrUrlInfo)
            }
            val cryptoAddr = qrAudit.parsedMeta["address"]
            if (qrAudit.payloadType == "crypto_uri" && !cryptoAddr.isNullOrBlank() && wallets.none { it.value == cryptoAddr }) {
                wallets.add(CryptoWalletIoc(cryptoAddr, qrAudit.parsedMeta["network"] ?: "CRYPTO"))
            }
            qrAudit.textAudit?.iocs?.let { ti ->
                ti.urls.forEach { u -> if (urls.none { it.value == u.value }) urls.add(u) }
                ti.clabes.forEach { c -> if (clabes.none { it.value == c.value }) clabes.add(c) }
                ti.phones.forEach { p -> if (phones.none { it.raw == p.raw }) phones.add(p) }
                ti.emails.forEach { e -> if (emails.none { it.value == e.value }) emails.add(e) }
                ti.cryptoWallets.forEach { w -> if (wallets.none { it.value == w.value }) wallets.add(w) }
                ti.amounts.forEach { a -> if (a !in amounts) amounts.add(a) }
            }
        }

        val mergedIocs = HeuristicIocs(urls, clabes, cards, phones, emails, apps, wallets, amounts)
        val qrExcerpt = qrAudit?.let { "[QR ${it.payloadType}] ${it.rawPayload}" } ?: ""
        val combinedExcerpt = listOf(qrExcerpt, ocrText).filter { it.isNotBlank() }.joinToString("\n\n")
            .ifBlank { "Captura de pantalla: $fileName ($sizeKb, $dims)" }
        val bestMlEval = if (textEval?.mlScore != null) textEval else qrAudit?.textAudit?.takeIf { it.mlScore != null }

        val riskLevel = when {
            !hasContent && !hasSignals -> "sin_indicios"
            qrAudit?.urlAudit?.isOfficial == true && finalScore < 15 -> "bajo"
            textEval != null && !hasSignals && qrAudit == null -> textEval.riskLevel
            else -> metaVerdict.riskLevel
        }

        val actions = when {
            hasSignals -> metaVerdict.actions
            qrAudit?.urlAudit?.isOfficial == true -> listOf(
                "Aun cuando el QR apunta a un dominio oficial, verifica la barra de direcciones al abrirlo.",
                "Nunca compartas contraseñas ni códigos OTP desde enlaces externos."
            )
            else -> listOf(
                "Pega o revisa el texto visible de la captura para obtener puntuación heurística completa.",
                "Si aparece una CLABE de 18 dígitos o enlace web, verifícalo en la pestaña URL o CLABE ABM.",
                "Conserva la captura original fuera de línea en caso de requerirla ante CONDUSEF o MP."
            )
        }

        val entidad = when {
            textEval != null && textEval.entidad != "Sin entidad identificada" -> textEval.entidad
            matchedApp != null -> "${matchedApp.app} (Radar #${matchedApp.num})"
            qrAudit?.textAudit != null && qrAudit.textAudit.entidad != "Sin entidad identificada" -> qrAudit.textAudit.entidad
            else -> "No determinada (requiere texto visible)"
        }

        return finalizeResult(
            score = finalScore,
            ruleScore = bestMlEval?.let { max(it.ruleScore, qrAudit?.riskScore ?: 0) } ?: score,
            mlScore = bestMlEval?.mlScore,
            mlConfidence = bestMlEval?.mlConfidence,
            mlTopTokens = bestMlEval?.mlTopTokens ?: emptyList(),
            mlCategory = bestMlEval?.mlCategory,
            catalogMatches = bestMlEval?.catalogMatches ?: emptyList(),
            catalogStats = bestMlEval?.catalogStats ?: getCatalogStats(options),
            riskLevel = riskLevel,
            dominantCategory = dominantCategory,
            verdictTitle = verdictTitle,
            verdictSummary = summaryParts.joinToString(" "),
            redFlags = redFlags,
            legalBasis = if (hasSignals) metaVerdict.legalBasis else "Protección de privacidad EXIF/GPS (LFPDPPP Zero-Knowledge).",
            actions = actions,
            tipologia = when {
                hasSignals -> metaVerdict.tipologia
                qrAudit != null -> qrAudit.payloadLabel
                ocrText.isNotEmpty() -> textEval?.tipologia ?: "Sin Señales Conocidas"
                else -> "Inspección de Metadatos"
            },
            entidad = entidad,
            accionInmediata = when {
                finalScore >= 65 -> metaVerdict.accionInmediata
                hasSignals -> "Verificar Datos y Preservar"
                qrAudit != null -> "Revisar Destino QR"
                else -> "Pegar Texto Visible"
            },
            iocs = mergedIocs,
            primaryClabe = textEval?.primaryClabe ?: clabes.firstOrNull()?.value,
            evidenceExcerpt = combinedExcerpt,
            matchedEnt = textEval?.matchedEnt ?: qrAudit?.textAudit?.matchedEnt,
            matchedApp = matchedApp ?: textEval?.matchedApp,
            ocrMeta = ocrMeta,
            qrAudit = qrAudit
        )
    }

    fun isLikelyScamOrUrlForChat(msg: String?, options: HeuristicOptions = HeuristicOptions()): ChatScamDerivation? {
        val trimmed = (msg ?: "").trim()
        if (trimmed.isEmpty()) return null

        val urlOnly = CHAT_URL_ONLY_RE.find(trimmed)
        if (urlOnly != null) {
            return ChatScamDerivation(type = "url", text = urlOnly.groupValues[1], explicit = true, score = 100)
        }
        val explicit = CHAT_EXPLICIT_RE.find(trimmed)
        if (explicit != null) {
            return ChatScamDerivation(type = "text", text = explicit.groupValues[1].trim(), explicit = true, score = 100)
        }
        if (trimmed.length >= 25) {
            val quickEval = analyzeText(trimmed, options)
            if (quickEval.score >= 30) {
                return ChatScamDerivation(
                    type = "text",
                    text = trimmed,
                    explicit = false,
                    score = quickEval.score,
                    hasWallet = quickEval.iocs.cryptoWallets.isNotEmpty(),
                    hasSuspiciousUrl = quickEval.iocs.urls.any { !it.isOfficial },
                    category = quickEval.dominantCategory
                )
            }
        }
        val prep = deobfuscateText(trimmed)
        if (trimmed.length >= 30 && CHAT_BROAD_KW_RE.containsMatchIn(prep.deobf)) {
            return ChatScamDerivation(type = "text", text = trimmed, explicit = false, score = 35)
        }
        return null
    }
}
