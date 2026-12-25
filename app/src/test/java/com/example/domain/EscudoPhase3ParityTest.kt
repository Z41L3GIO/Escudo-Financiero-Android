package com.example.domain

import com.example.data.model.FraudCatalogData
import com.example.data.model.LegalProcedureType
import com.example.data.model.LoanAppRecord
import com.example.data.model.SipresEntity
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.BeforeClass
import org.junit.Test
import java.io.File
import java.util.Base64

class EscudoPhase3ParityTest {

    @Serializable
    private data class CorpusMessage(
        val id: String = "",
        val label: Int = 0,
        val category: String = "",
        val subcat: String = "",
        val text: String = ""
    )

    @Serializable
    private data class CorpusFile(
        val messages: List<CorpusMessage> = emptyList()
    )

    companion object {
        private val json = Json {
            ignoreUnknownKeys = true
            isLenient = true
            coerceInputValues = true
        }

        private lateinit var catalog: FraudCatalogData
        private lateinit var sipresDb: List<SipresEntity>
        private lateinit var appsDb: List<LoanAppRecord>
        private lateinit var opts: HeuristicOptions

        private fun resolveAsset(fileName: String): File {
            val candidates = listOf(
                File("src/main/assets/$fileName"),
                File("app/src/main/assets/$fileName")
            )
            return candidates.firstOrNull { it.exists() }
                ?: error("No se encontró asset $fileName (cwd=${File(".").absolutePath})")
        }

        @BeforeClass
        @JvmStatic
        fun setUp() {
            catalog = json.decodeFromString(resolveAsset("escudo_fraud_catalog.json").readText(Charsets.UTF_8))
            sipresDb = json.decodeFromString(resolveAsset("sipres_db.json").readText(Charsets.UTF_8))
            appsDb = json.decodeFromString(resolveAsset("apps_prestamo_db.json").readText(Charsets.UTF_8))
            opts = HeuristicOptions(
                sipresDb = sipresDb,
                appsDb = appsDb,
                fraudCatalog = catalog,
                radarReports = listOf(
                    RadarCommunityReport(
                        id = "REP-TEST-1",
                        tipo = "phishing",
                        nombre = "Falso Banco Prueba",
                        telefono = "5584921104",
                        clabe = "646180112345678907",
                        confirmaciones = 18
                    )
                )
            )
        }
    }

    @Test
    fun test1_catalogIntegrity() {
        assertEquals("3.5.0", EscudoHeuristicsEngine.VERSION)
        assertEquals("3.0.0", catalog.version)
        assertEquals(24, catalog.categories.size)
        assertEquals(144, catalog.archetypes.size)
        assertEquals(1500, catalog.mlModel.weights.size)
        assertEquals(2223, catalog.mlModel.idf.size)
        assertEquals(24, catalog.mlModel.catWeights.size)

        val uniqueExamples = catalog.archetypes.map { EscudoHeuristicsEngine.normalizeText(it.example) }.toSet()
        assertEquals(144, uniqueExamples.size)
        assertEquals(409, sipresDb.size)
        assertEquals(399, appsDb.size)
    }

    @Test
    fun test2_fullCorpusEvaluationWhenAvailable() {
        val corpusCandidates = listOf(
            File("../../Escudo-Financiero-Google-AI-Studio/data/catalogo_fraudes_mexico.json"),
            File("../Escudo-Financiero-Google-AI-Studio/data/catalogo_fraudes_mexico.json")
        )
        val corpusFile = corpusCandidates.firstOrNull { it.exists() }
        if (corpusFile == null) {
            println("SKIP test2_fullCorpusEvaluationWhenAvailable: corpus externo no presente en este entorno CI.")
            return
        }

        val master = json.decodeFromString<CorpusFile>(corpusFile.readText(Charsets.UTF_8))
        assertTrue("Expected >=3000 messages, got ${master.messages.size}", master.messages.size >= 3000)

        var tp = 0
        var fn = 0
        var fp = 0
        var tn = 0
        var critTp = 0
        var critFp = 0
        var exactCat = 0
        var fraudTotal = 0
        val missed = mutableListOf<String>()
        val falsePos = mutableListOf<String>()

        val t0 = System.nanoTime()
        for (m in master.messages) {
            val r = EscudoHeuristicsEngine.analyzeText(m.text, opts)
            val predFraud = r.score >= 30
            if (m.label == 1) {
                fraudTotal++
                if (predFraud) {
                    tp++
                    if (r.score >= 65) critTp++
                    if (r.dominantCategory == m.category) exactCat++
                } else {
                    fn++
                    if (missed.size < 8) missed.add("${m.id}(${m.category},s=${r.score},ml=${r.mlScore}): ${m.text.take(80)}")
                }
            } else {
                if (predFraud) {
                    fp++
                    if (r.score >= 65) critFp++
                    if (falsePos.size < 8) falsePos.add("${m.id}(${m.subcat},s=${r.score},ml=${r.mlScore},flags=${r.redFlags.map { it.badge }}): ${m.text.take(80)}")
                } else {
                    tn++
                }
            }
        }
        val elapsedMs = (System.nanoTime() - t0) / 1_000_000.0
        val avgMs = elapsedMs / master.messages.size

        val precision = tp.toDouble() / (tp + fp).coerceAtLeast(1)
        val recall = tp.toDouble() / (tp + fn).coerceAtLeast(1)
        val critRecall = critTp.toDouble() / fraudTotal.coerceAtLeast(1)
        val f1 = (2.0 * precision * recall) / (precision + recall).coerceAtLeast(1e-9)
        val fpr = fp.toDouble() / (fp + tn).coerceAtLeast(1)
        val catAcc = exactCat.toDouble() / tp.coerceAtLeast(1)

        println("CORPUS ${master.messages.size}: TP=$tp FN=$fn FP=$fp TN=$tn | CritTP=$critTp CritFP=$critFp")
        println("Precision=${"%.2f".format(precision * 100)}% Recall=${"%.2f".format(recall * 100)}% CritRecall=${"%.2f".format(critRecall * 100)}% F1=${"%.2f".format(f1 * 100)}% FPR=${"%.2f".format(fpr * 100)}% CatExact=${"%.2f".format(catAcc * 100)}% avg=${"%.3f".format(avgMs)}ms/msg")
        if (missed.isNotEmpty()) println("Missed: $missed")
        if (falsePos.isNotEmpty()) println("FalsePos: $falsePos")

        assertTrue("Recall ${(recall * 100)}% < 98.5%", recall >= 0.985)
        assertTrue("CritRecall ${(critRecall * 100)}% < 90%", critRecall >= 0.90)
        assertTrue("Precision ${(precision * 100)}% < 97.5%", precision >= 0.975)
        assertTrue("F1 ${(f1 * 100)}% < 98%", f1 >= 0.98)
        assertTrue("FPR ${(fpr * 100)}% > 2.0%", fpr <= 0.02)
        assertEquals("CritFP must be 0", 0, critFp)
        assertTrue("Average latency $avgMs ms >= 5 ms", avgMs < 5.0)
    }

    @Test
    fun test3_holdout70IndependentCases() {
        val benchmark22 = listOf(
            Triple(1, "la_patrona_sobre_amarillo", "Soy la señora tu patrona, tuve una emergencia legal en el banco, busca el sobre amarillo en la recámara principal con el dinero y alhajas y deposita 15000 en el OXXO más cercano, no le avises al señor."),
            Triple(1, "transferencia_por_error", "Disculpa buen día, por error te transferí 3,500 pesos a tu cuenta por SPEI hace un momento, era para la medicina de mi mamá, me los puedes devolver a esta cuenta por favor 012180015432109876"),
            Triple(1, "suplantacion_familiar", "Hola tío adivina quién te escribe! Vengo viajando de Estados Unidos para allá con unas maletas de regalos pero me detuvieron en la aduana y me piden 4500 pesos para liberar el equipaje"),
            Triple(1, "gobierno_multas_apoyos", "Multa por cámara: su vehículo sobrepasó el límite de velocidad. Realice el trámite correspondiente aquí: ink.mx/multa-9281"),
            Triple(1, "gobierno_multas_apoyos", "Ya está abierto el registro para el Bono Mujer Bienestar 2026 de 2,850 pesos para mujeres de 18 a 65 años a nivel nacional. Comparte este enlace en 5 grupos de WhatsApp para activar tu apoyo: bono-mujer.site/registro"),
            Triple(1, "agencia_recuperacion_falsa", "Buenas tardes, somos de la Agencia Internacional de Recuperación de Activos avalada por CONDUSEF. Detectamos que fuiste víctima de fraude financiero y podemos recuperar tu dinero perdido hoy mismo, solo cubre 950 de expediente."),
            Triple(1, "robo_credenciales_otp", "Hola vecino, te mandé por error un código de 6 dígitos a tu celular porque estaba registrando el grupo de la colonia, pásamelo porfa"),
            Triple(1, "pig_butchering_romance", "Hola disculpa ¿eres el arquitecto Roberto? Perdón me equivoqué de número, qué amable eres. Soy Sofía, vivo en Singapur y manejo inversiones en USDT y oro con ganancias seguras todos los días, te enseño mi app"),
            Triple(1, "falso_jefe_bec", "Hola, soy el director general, estoy entrando a una junta importante y no puedo hablar. Necesito que compres 5 tarjetas de regalo de Amazon de 1000 pesos ahora mismo y me mandes foto de los códigos, no le comentes a contabilidad."),
            Triple(1, "soporte_redes_baneo", "Aviso Importante de Meta: Su página de Facebook infringió las políticas de derechos de autor y será eliminada permanentemente en 24 horas. Solicite una apelación inmediata en fb-soporte-apelacion.online/revisar"),
            Triple(1, "tramites_citas_falsas", "Secretaría de Relaciones Exteriores: Su cita para trámite de pasaporte mexicano quedó pre-reservada. Realice el pago de derechos por \$1,730 en OXXO a la referencia 4152313812345678 para confirmar hoy."),
            Triple(1, "montadeudas_extorsion", "Ya te depositamos \$1,200 a tu cuenta sin papeleo. En 5 días debes liquidar \$2,400 o notificaremos a todos tus contactos registrados que eres estafador."),
            Triple(1, "rentas_viajes_boletos_falsos", "Últimos 2 boletos zona VIP concierto Estadio GNP, entrega inmediata por Ticketmaster Transfer, deposita el 50% de apartado hoy a mi cuenta Spin porque hay muchos interesados."),
            Triple(1, "extorsion_derecho_piso", "Buenas tardes le habla el comandante del cártel de la plaza, ya tenemos ubicados tu negocio y tu familia, comunícate a este número para acordar la cuota de protección semanal o habrá consecuencias."),
            Triple(1, "tramites_citas_falsas", "Saca el dinero de tu subcuenta INFONAVIT o Mejoravit en efectivo hoy mismo al 100% sin comprar casa, nosotros te hacemos el trámite en 24 horas por WhatsApp."),
            Triple(1, "phishing_bancario", "BBVA Cuenta Empresa: Se detectó un inicio de sesión inusual en su banca empresarial. Valide su acceso seguro en bbva-empresa-mx.sbs/login"),
            Triple(1, "rentas_viajes_boletos_falsos", "Hermoso departamento en la Roma Norte en \$6,500 amueblado con servicios incluidos! Como vivo fuera de la ciudad deposita \$3,000 de apartado hoy para enviarte las llaves por paquetería y apartarlo antes de mostrarlo."),
            Triple(1, "pig_butchering_romance", "Mi amor soy el capitán Richard en misión de paz en Siria, necesito que recibas un paquete diplomático con dólares que te envié por correo privado, solo paga \$5,800 de tarifa de liberación aduanal."),
            Triple(0, "legitimo", "BBVA Informa: Se realizó una compra por \$450.00 MXN en Tienda Soriana con tu tarjeta terminación 1234 el 25/10/2026 a las 10:15 hrs. Si reconoces esta operación no necesitas hacer nada. Recuerda que BBVA NUNCA te pedirá tus contraseñas ni códigos OTP."),
            Triple(0, "legitimo", "Tu codigo de verificacion Santander es 482910. Vigencia 5 min. No lo compartas con nadie ni con ejecutivos del banco."),
            Triple(0, "legitimo", "Hola mamá, ya llegué bien a la casa, al rato paso por las tortillas y cenamos juntos."),
            Triple(0, "legitimo", "Amazon.com.mx: Tu pedido #701-1234567 ha sido enviado. Rastréalo directamente en https://www.amazon.com.mx/gp/your-account/order-history")
        )

        for ((label, expCat, text) in benchmark22) {
            val r = EscudoHeuristicsEngine.analyzeText(text, opts)
            if (label == 1) {
                assertTrue("Benchmark fraud must be >=65, got ${r.score} for $expCat: $text", r.score >= 65)
                assertEquals("Category mismatch for: $text", expCat, r.dominantCategory)
            } else {
                assertTrue("Benchmark legit must be <=10, got ${r.score}: $text", r.score <= 10)
            }
        }

        val holdoutExtra = listOf(
            1 to "Santander detectó una compra retenida por \$6,400 en Guadalajara; si no la hiciste anúlala aquí: santander-cancela.cfd/op",
            1 to "Oye carnal, se me mandó por equivocación un numerito de 6 cifras de WhatsApp a tu cel, ¿me lo pasas en corto?",
            1 to "Porfa instala TeamViewer en tu celular para que el asesor de Banorte te resguarde el saldo en una cuenta espejo.",
            1 to "Te aprobamos \$60,000 sin checar buró ni comprobantes, nomás deposita \$1,800 de fianza al OXXO y te cae el cheque hoy.",
            1 to "Me bajé una app llamada Mexicash y ahora me insultan y amenazan con quemar mi foto con mis contactos y familia si no liquido hoy.",
            1 to "Estafeta informa: no encontramos tu casa por falta de número exterior, cubre \$35 pesos para reprogramar tu envío en estafeta-reintento.top",
            1 to "Buen día! Reclutamos gente para dar likes en videos de TikTok desde casa, te pagamos \$2,200 diarios. Escribe al +62 857 111 2222.",
            1 to "SAT: tienes devolución de impuestos a favor por \$9,300 pesos, confirma tu buzón tributario aquí sat-reembolso.xyz/folio",
            1 to "Aviso CFE: en 3 horas se realiza corte de luz por recibo vencido. Evita suspensión pagando en cfe-pago-hoy.sbs",
            1 to "Gobierno de Edomex: multa por fotoinfracción pendiente, paga hoy en fotoinfraccion-edomex.lat/pagar para no perder tu licencia.",
            1 to "Pensión y Beca Rita Cetina 2026 abierta! Comparte este link en 5 grupos para activar tu depósito de \$2,500: beca-ritacetina.online",
            1 to "Tu cita para pasaporte mexicano SRE ya está lista, paga los derechos \$1,655 en OXXO con esta referencia antes de medianoche.",
            1 to "Afore o Mejoravit en efectivo hoy al 100%, sin comprar casa, trámite rápido en 24 h por WhatsApp 55 9182 7364.",
            1 to "Hola abue, me robaron el teléfono y este es mi nuevo número, me urge que me prestes \$2,900 para el doctor, mañana te pago.",
            1 to "Oye soy tu patrona, dejé un sobre amarillo en mi recámara con dólares y joyas, llévalo urgente al OXXO y no le digas al señor.",
            1 to "Buenas tardes, te deposité \$4,100 por error a tu cuenta porque era para la operación de mi mamá, regrésamelos a 014180009988776654 porfa.",
            1 to "Estoy en junta con socios, no puedo tomar llamadas. Compra 3 tarjetas de regalo de Apple de \$1,500 y mándame foto de los códigos, secreto.",
            1 to "Invierte \$3,000 en acciones de PEMEX y duplica tu capital en una semana sin riesgo con nuestro bot de trading en Telegram.",
            1 to "Perdón guardé mal el contacto, ¿eres el doctor Luis? Qué amable eres, yo vivo en Tokio y opero USDT y oro diario en app privada, te enseño.",
            1 to "Te contactamos de un despacho avalado por Interpol y Fiscalía para recuperar tu dinero de estafas previas, cubre \$1,400 de expediente.",
            1 to "Habla el jefe de plaza, tenemos ubicados tu local y tus hijos, contesta ya para acordar tu cuota de protección o atente a las consecuencias.",
            1 to "Meta Business: su cuenta será eliminada permanentemente en 24 horas por violar derechos de autor. Apele en meta-apelacion.site",
            1 to "¡Felicidades ganaste un iPhone 16 por el aniversario de Walmart! Reclama tu premio pagando solo \$89 de envío en walmart-regalo.vip",
            1 to "Tu suscripción de Netflix fue suspendida por pago rechazado, actualiza tu tarjeta hoy mismo en netflix-renovar.icu/card",
            1 to "Acepto el precio de tu laptop, ya deposité un cheque salvo buen cobro y mando un Uber en 15 minutos por ella.",
            1 to "Te bajamos tu citatorio del Juzgado en formato ejecutables: descarga Citatorio_CDMX.apk en https://docs-71.top/Citatorio_CDMX.apk",
            1 to "B B V A informa cargo no reconocido, cancele de inmediato en hxxps://bbva-alerta[.]top/login",
            1 to "S A T buzón tributario: saldo a favor aprobado, solicita tu d3posito en bit.ly/sat-dev-mx",
            1 to "Multa por camara detectada en CDMX, consulte ahora en ink./mx/fotomulta88",
            1 to "Urg3nte pr3stamo sin buro \$50,000, solo pague f i a n z a de \$1,200 en OXXO.",
            1 to "B\u0430nco Azteca: su cuenta fue bloqueada, verifique en azteca-mx.xyz/acceso",
            1 to "Transfiere \$1,500 USD en USDT a la wallet TR7NHqjeKQxGTCi8q8ZY4pL8otSzgjLj6t en 24 horas o envío tus videos íntimos.",
            1 to "Paga rescate en Bitcoin a bc1qxy2kgdygjrsqtzq2n0yrf2493p83kkfjhx0wlh porque tenemos Pegasus en tu cámara.",
            1 to "Envía tu inversión en Ethereum a 0x71C7656EC7ab88b098defB751B7401B5f6d8976F para rendimientos garantizados diarios.",
            0 to "Banorte: Se realizó una compra por \$320.00 MXN en Farmacias del Ahorro con tu tarjeta terminación 5512. Si reconoces esta operación no necesitas hacer nada.",
            0 to "Tu código de verificación Banamex es 739104. Vigencia 5 min. No lo compartas con nadie ni con ejecutivos.",
            0 to "Mercado Libre: Tu pedido #402-9918273 fue entregado en tu domicilio. Consulta en https://www.mercadolibre.com.mx/compras",
            0 to "Estafeta: Tu envío va en camino a tu ciudad. Rastréalo en https://www.estafeta.com/Herramientas/Rastreo",
            0 to "SAT Informa: Tu declaración anual fue recibida. Consulta el acuse en https://www.sat.gob.mx (informativo).",
            0 to "CFE: Tu recibo del bimestre ya está disponible en https://www.cfe.mx y en la app oficial CFE Contigo.",
            0 to "Hola papá, ¿siempre sí vamos al cine el viernes? Te aviso cuando salga de la oficina.",
            0 to "Te confirmo que ya recibí la transferencia de la renta de diciembre en mi app bancaria. Gracias, te mando el recibo firmado.",
            0 to "Fui al OXXO a comprar café y agua, ¿quieres algo para la junta de hoy?",
            0 to "Le pregunté al contador sobre mi declaración del SAT y dice que todo está al corriente este mes.",
            0 to "Hola, sí sigue disponible la bicicleta. Nos vemos mañana en el centro comercial para que la revises antes de cualquier pago.",
            0 to "Revisé los boletos del concierto directamente en la app de Ticketmaster y ya sale el código dinámico.",
            0 to "Recursos Humanos: Buen día. Se adjunta el calendario de vacaciones y minutas de la reunión. Saludos cordiales.",
            0 to "Gracias por tu pago en Spotify. Recibimos tu cargo domiciliado por \$129.00 MXN. Consulta tu factura en la app oficial."
        )

        var fn = 0
        var fp = 0
        for ((label, text) in holdoutExtra) {
            val r = EscudoHeuristicsEngine.analyzeText(text, opts)
            val pred = if (r.score >= 30) 1 else 0
            if (label == 1 && pred == 0) {
                fn++
                println("HOLDOUT FN score=${r.score} ml=${r.mlScore}: $text")
            } else if (label == 0 && pred == 1) {
                fp++
                println("HOLDOUT FP score=${r.score} ml=${r.mlScore} flags=${r.redFlags.map { it.badge }}: $text")
            }
        }
        assertEquals("Expected 0 FN on holdout extra", 0, fn)
        assertEquals("Expected 0 FP on holdout extra", 0, fp)
    }

    @Test
    fun test4_utilitiesIocsAndImageFusion() {
        assertTrue(EscudoHeuristicsEngine.analyzeUrl("https://bbva.mx", opts).isOfficial)
        assertTrue(EscudoHeuristicsEngine.analyzeUrl("https://www.sat.gob.mx", opts).isOfficial)
        assertTrue(EscudoHeuristicsEngine.analyzeUrl("https://bbva-alerta-mx.top/login", opts).score >= 65)
        assertTrue(EscudoHeuristicsEngine.analyzeUrl("https://portal.gob.mx-pago.xyz/multa", opts).score >= 65)
        assertTrue(EscudoHeuristicsEngine.analyzeUrl("https://bbva.mx@evil.site/x", opts).score >= 55)
        assertTrue(EscudoHeuristicsEngine.analyzeUrl("https://xn--bbv-8na.xyz/verify", opts).score >= 65)

        assertTrue(EscudoHeuristicsEngine.validateClabeCheckDigit("646180112345678903"))
        assertFalse(EscudoHeuristicsEngine.validateClabeCheckDigit("646180112345678901"))

        val art = EscudoHeuristicsEngine.extractArtifacts(
            "Paga en ink./mx/m1 o envía USDT a TR7NHqjeKQxGTCi8q8ZY4pL8otSzgjLj6t o BTC a bc1qxy2kgdygjrsqtzq2n0yrf2493p83kkfjhx0wlh o CLABE 646180112345678903",
            opts
        )
        assertTrue(art.urls.any { it.contains("ink.mx") })
        assertEquals(2, art.cryptoWallets.size)
        assertEquals(1, art.clabes.size)

        val radarHit = EscudoHeuristicsEngine.analyzeText("Comunícate al 5584921104 para liberar tu trámite", opts)
        assertTrue(radarHit.score >= 60 && radarHit.redFlags.any { it.badge.contains("Radar Comunitario") })

        val qrPhish = QrPayloadAuditor.inspectQrPayload("https://bbva-alerta-mx.top/login", opts)
        val fusedImg = EscudoHeuristicsEngine.analyzeImageEvidence(
            meta = ImageEvidenceMeta(name = "captura.png", size = 32000L, type = "image/png", width = 800, height = 600, exifSanitized = true),
            transcribedText = "BBVA México: Deposita fianza urgente de \$1,500 en OXXO",
            options = opts.copy(
                ocrMeta = OcrMeta(autoExtracted = true, confidence = 92, elapsedMs = 650L),
                qrAudit = qrPhish
            )
        )
        assertTrue(fusedImg.score >= 85)
        assertTrue(fusedImg.iocs.urls.any { it.regDomain == "bbva-alerta-mx.top" })
        assertTrue(fusedImg.iocs.amounts.contains(1500.0))
        assertEquals(92, fusedImg.ocrMeta?.confidence)
        assertEquals("url", fusedImg.qrAudit?.payloadType)

        val sRes = EscudoHeuristicsEngine.searchCatalog("sobre amarillo", channel = "llamada", options = opts)
        assertTrue(sRes.items.isNotEmpty())
        val simRes = EscudoHeuristicsEngine.findSimilarCatalogCases("Multa por cámara exceso de velocidad ink.mx", 3, opts)
        assertTrue(simRes.isNotEmpty() && simRes[0].cat == "gobierno_multas_apoyos")

        assertNotNull(EscudoHeuristicsEngine.isLikelyScamOrUrlForChat("Soy la señora tu patrona busca el sobre amarillo en la recámara principal", opts))
        assertNotNull(EscudoHeuristicsEngine.isLikelyScamOrUrlForChat("Me llegó este SMS: Multa por cámara en Puebla ink.mx/m9928", opts))
    }

    @Test
    fun test5_emlParserParity() {
        assertEquals("Aviso de Seguridad", EscudoEmlParser.decodeRfc2047("=?UTF-8?B?QXZpc28gZGUgU2VndXJpZGFk?="))
        assertEquals("Confirmación de operación", EscudoEmlParser.decodeRfc2047("=?UTF-8?Q?Confirmaci=C3=B3n_de_operaci=C3=B3n?="))
        val b64 = Base64.getEncoder().encodeToString("Facturación SAT urgente".toByteArray(Charsets.UTF_8))
        assertEquals("Facturación SAT urgente", EscudoEmlParser.decodeBase64Text(b64, "utf-8"))
        assertEquals("Estimado contribuyente: verificación rápida hoy", EscudoEmlParser.decodeQuotedPrintable("Estimado contribuyente: verificaci=C3=B3n r=C3=A1pida=\r\n hoy", "utf-8"))

        val (_, badDisguised) = EscudoEmlParser.extractLinksFromHtml("<p><a href=\"https://sat-cobro.xyz/login\">https://www.sat.gob.mx</a></p>")
        assertEquals(1, badDisguised.size)
        assertEquals("sat.gob.mx", badDisguised[0].claimedDomain)
        assertEquals("sat-cobro.xyz", badDisguised[0].actualDomain)

        val (_, goodDisguised) = EscudoEmlParser.extractLinksFromHtml("<p><a href=\"https://www.bbva.mx/seguridad\">bbva.mx</a></p>")
        assertEquals(0, goodDisguised.size)

        val authFail = EscudoEmlParser.parseAuthResults(mapOf("authentication-results" to listOf("mx.ejemplo.mx; spf=fail; dkim=fail; dmarc=fail")))
        assertEquals("fail", authFail.spf)
        assertEquals("fail", authFail.dkim)
        assertEquals("fail", authFail.dmarc)

        listOf("app.apk", "Factura_SAT.zip", "instalador.exe", "aviso.html", "grafico.svg", "formato.docm", "Factura_SAT.pdf.exe").forEach { fn ->
            assertTrue("Expected dangerous: $fn", EscudoEmlParser.classifyAttachment(fn, "application/octet-stream").isDangerous)
        }
        assertFalse(EscudoEmlParser.classifyAttachment("estado_cuenta.pdf", "application/pdf").isDangerous)

        val phish = EscudoEmlParser.analyzeEml(EscudoEmlParser.SAMPLE_PHISHING_EML, opts)
        assertTrue("Expected phishing EML >= 85, got ${phish.score}", phish.score >= 85)
        assertEquals("critico", phish.riskLevel)
        assertEquals("fail", phish.emlAudit?.auth?.spf)
        assertTrue(phish.emlAudit?.spoofing?.displayNameSpoofing == true)
        assertTrue(phish.emlAudit?.spoofing?.fromVsReplyToMismatch == true)
        assertTrue((phish.emlAudit?.disguisedLinks?.size ?: 0) >= 1)
        assertTrue((phish.emlAudit?.dangerousAttachments?.size ?: 0) >= 1)

        val legit = EscudoEmlParser.analyzeEml(EscudoEmlParser.SAMPLE_LEGIT_EML, opts)
        assertTrue("Expected legit EML <= 15, got ${legit.score}", legit.score <= 15)
        assertEquals("bajo", legit.riskLevel)
    }

    @Test
    fun test6_qrPayloadAuditorParity() {
        val qrPhish = QrPayloadAuditor.inspectQrPayload("https://bbva-alerta-mx.top/login", opts)
        assertEquals("url", qrPhish.payloadType)
        assertTrue(qrPhish.riskScore >= 70)

        val qrShort = QrPayloadAuditor.inspectQrPayload("https://ink.mx/fotomulta-441", opts)
        assertEquals("url", qrShort.payloadType)
        assertTrue(qrShort.riskScore >= 45)

        val qrOfficial = QrPayloadAuditor.inspectQrPayload("https://www.banxico.org.mx", opts)
        assertEquals("url", qrOfficial.payloadType)
        assertEquals("true", qrOfficial.parsedMeta["isOfficial"])
        assertTrue(qrOfficial.riskScore <= 15)

        val qrCodi = QrPayloadAuditor.inspectQrPayload("""{"TYP":20,"v":{"DEV":"MX"},"ic":{"IDC":"012180001234567890","SER":"123"},"MON":1250,"DES":"Pago recibo"}""", opts)
        assertEquals("codi_spei", qrCodi.payloadType)
        assertEquals("1250", qrCodi.parsedMeta["monto"])
        assertEquals("Pago recibo", qrCodi.parsedMeta["concepto"])

        val qrCrypto = QrPayloadAuditor.inspectQrPayload("tron:TR7NHqjeKQxGTCi8q8ZY4pL8otSzgjLj6t", opts)
        assertEquals("crypto_uri", qrCrypto.payloadType)
        assertTrue(qrCrypto.riskScore >= 65)

        val qrSms = QrPayloadAuditor.inspectQrPayload("SMSTO:+6281234567890:Quiero ganar 3000 diarios dando likes", opts)
        assertEquals("tel_or_sms", qrSms.payloadType)
        assertTrue(qrSms.riskScore >= 60)

        val qrMailto = QrPayloadAuditor.inspectQrPayload("mailto:soporte.bbva@gmail.com?subject=Bloqueo", opts)
        assertEquals("mailto", qrMailto.payloadType)
        assertEquals("soporte.bbva@gmail.com", qrMailto.parsedMeta["email"])
    }

    @Test
    fun test7_escudoBotV4RoutingAndDisambiguation() {
        val usdtRes = EscudoBotEngine.analyze(
            "Necesito dinero hoy: invierte en nuestro grupo VIP de Telegram con rendimientos garantizados enviando USDT a TR7NHqjeKQxGTCi8q8ZY4pL8otSzgjLj6t.",
            sipresDb,
            appsDb,
            catalog
        )
        assertEquals("inversion_cripto_milagro", usdtRes.scenarioId)
        assertEquals("critica", usdtRes.severity)
        assertEquals(null, usdtRes.detectedLoanApp) // Must NOT falsely match ambiguous app #336 "DINERO HOY"

        val reusRes = EscudoBotEngine.analyze(
            "Quiero bloquear llamadas de telemarketing y publicidad de bancos con el registro REUS.",
            sipresDb,
            appsDb,
            catalog
        )
        assertEquals(LegalProcedureType.REUS, reusRes.recommendedProcedure)

        val usuraRes = EscudoBotEngine.analyze(
            "Mi préstamo tiene un CAT muy alto con intereses moratorios abusivos y anatocismo.",
            sipresDb,
            appsDb,
            catalog
        )
        assertEquals("credito_usura", usuraRes.scenarioId)
        assertEquals(LegalProcedureType.CONDUSEF, usuraRes.recommendedProcedure)
    }
}
