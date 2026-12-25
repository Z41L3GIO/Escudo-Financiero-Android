package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.AccountBalance
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteForever
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.Gavel
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.PhonelinkErase
import androidx.compose.material.icons.rounded.Psychology
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.model.LoanAppRecord
import com.example.data.model.SipresEntity
import com.example.data.repository.EscudoRepository
import com.example.ui.components.EscudoSearchField
import com.example.ui.components.EscudoShieldLogo
import com.example.ui.components.StatusPill
import com.example.ui.components.WebMonoBadge
import com.example.ui.components.formatNumber
import com.example.ui.theme.AlertCrimson
import com.example.ui.theme.AlertRose
import com.example.ui.theme.AlertRoseSoft
import com.example.ui.theme.InfoIndigo
import com.example.ui.theme.LegalEmerald
import com.example.ui.theme.LegalGold
import com.example.ui.theme.LegalGoldBadgeText
import com.example.ui.theme.LegalNavy
import com.example.ui.theme.ObsidianBase
import com.example.ui.theme.PureWhite
import com.example.ui.theme.ShieldNavy
import com.example.ui.theme.SlateInk
import com.example.ui.viewmodel.AppDestination
import kotlinx.coroutines.launch

@Composable
fun HomeScreen(
    sipresList: List<SipresEntity>,
    loanApps: List<LoanAppRecord>,
    vaultCount: Int,
    onNavigate: (AppDestination, Int?) -> Unit,
    onOpenSipresSearch: (String) -> Unit,
    onOpenRadarSearch: (String) -> Unit,
    onShowLegalDialog: () -> Unit,
    onRequestPanicWipe: () -> Unit,
    onOpenVaultModal: () -> Unit = { onNavigate(AppDestination.ESCRITOS, 2) },
    onShowToast: (String) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val listState = rememberLazyListState()
    val scope = rememberCoroutineScope()
    var quickQuery by remember { mutableStateOf("") }
    var showQuickGuide by remember { mutableStateOf(true) }
    val expandedGuide = remember { mutableStateMapOf<Int, Boolean>() }

    val quickMatches = remember(quickQuery, sipresList, loanApps) {
        val norm = EscudoRepository.normalizeText(quickQuery)
        if (norm.length < 2) {
            Pair(emptyList<SipresEntity>(), emptyList<LoanAppRecord>())
        } else {
            val sMatches = sipresList.filter {
                EscudoRepository.normalizeText(it.displayName).contains(norm) ||
                    EscudoRepository.normalizeText(it.s).contains(norm) ||
                    it.f.contains(norm)
            }.take(3)
            val aMatches = loanApps.filter {
                EscudoRepository.normalizeText(it.app).contains(norm)
            }.take(3)
            Pair(sMatches, aMatches)
        }
    }

    val guideItems = remember {
        listOf(
            GuideEntry(
                0,
                "Antes de empezar: tu privacidad, buscador rápido y salida de emergencia",
                "Todo lo que escribas o generes se procesa localmente en tu dispositivo (modelo Zero-Knowledge). Usa el botón Buscar en la barra superior para consultar bancos o apps al instante, o Salida Rápida para borrar todo rastro en emergencias.",
                null,
                null,
                null
            ),
            GuideEntry(
                1,
                "1. Cómo saber si un banco, fintech o financiera es real (Consultar Institución)",
                "Escribe el nombre comercial, razón social o folio SIPRES. Verifica si aparece como En Operación, revisa si cuenta con garantía IPAB o fondo alterno y consulta el contacto oficial de su UNE antes de entregar dinero o documentos.",
                "Ir a Consultar Institución",
                AppDestination.SIPRES,
                null
            ),
            GuideEntry(
                2,
                "2. Qué hacer si descargaste una app de préstamos o te amenazan (Radar Comunitario)",
                "Busca la aplicación en el catálogo de 399 apps, decodifica la CLABE receptora en el Decodificador ABM y sigue paso a paso el Kit de Blindaje Anti-Montadeudas (4 pasos + aviso preventivo por WhatsApp).",
                "Ir a Radar Comunitario",
                AppDestination.RADAR,
                null
            ),
            GuideEntry(
                3,
                "3. Cómo calcular cuánto pagarás realmente por un préstamo (Medidor de Crédito)",
                "Captura el monto, plazo y pago periódico para descubrir el CAT real (Circular 21/2009 Banxico), detectar alertas de usura SCJN, auditar intereses moratorios y comparar dos ofertas A vs B.",
                "Ir a Medidor de Crédito",
                AppDestination.AUDITOR,
                0
            ),
            GuideEntry(
                4,
                "4. Cómo detectar si un mensaje, captura, QR, enlace o correo .eml es estafa",
                "Comparte o pega SMS, WhatsApp, capturas (OCR ML Kit), códigos QR/CoDi, URLs, correos .eml o CLABEs en el Laboratorio Heurístico v3.5 con catálogo MX de 3,132 mensajes 100% offline.",
                "Ir a Laboratorio Heurístico",
                AppDestination.ESCRITOS,
                1
            ),
            GuideEntry(
                5,
                "5. Cómo redactar y descargar tu carta formal de reclamación en PDF",
                "Usa el Modo Asistente para elegir tu problema en 1 clic, validar tu CURP RENAPO offline, revisar la Vista Previa PDF con tu Escudo Score Cívico y exportar el escrito oficial listo para CONDUSEF, UNE, REDECO, REUS o 088.",
                "Ir a Crear Reclamación PDF",
                AppDestination.ESCRITOS,
                0
            ),
            GuideEntry(
                6,
                "6. Cómo controlar tus plazos, Semáforo de Fases y prescripción (Calendario Legal)",
                "Registra tu fecha de acuse y tipo de trámite para calcular automáticamente la fecha límite excluyendo fines de semana y días inhábiles oficiales del DOF CNBV 2026–2028.",
                "Ir a Plazos & Calendario",
                AppDestination.AUDITOR,
                2
            )
        )
    }

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            state = listState,
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 820.dp),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            // 1. HERO MANIFIESTO: QUIÉNES SOMOS (exact replica of module-nosotros hero)
            item {
                Surface(
                    shape = RoundedCornerShape(24.dp),
                    border = BorderStroke(1.dp, LegalGold.copy(alpha = 0.35f)),
                    color = Color.Transparent,
                    shadowElevation = 6.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(24.dp))
                            .background(
                                Brush.linearGradient(
                                    listOf(SlateInk, LegalNavy, ObsidianBase)
                                )
                            )
                            .padding(20.dp)
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                            // Top pill
                            Surface(
                                color = LegalGold.copy(alpha = 0.20f),
                                shape = RoundedCornerShape(999.dp),
                                border = BorderStroke(1.dp, LegalGold.copy(alpha = 0.35f))
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(
                                        Icons.Rounded.School,
                                        contentDescription = null,
                                        tint = LegalGoldBadgeText,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Text(
                                        text = "INICIATIVA CÍVICA & TECNOLÓGICA UNIVERSITARIA • 100% GRATUITA",
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontSize = 9.5.sp,
                                            fontWeight = FontWeight.Bold,
                                            letterSpacing = 0.5.sp
                                        ),
                                        color = LegalGoldBadgeText
                                    )
                                }
                            }

                            Text(
                                text = "Quiénes Somos",
                                style = MaterialTheme.typography.displaySmall,
                                color = PureWhite
                            )

                            Text(
                                text = "Escudo Financiero Pro nace como una iniciativa universitaria interdisciplinaria de innovación cívica, jurídica y de ciberseguridad. Nuestro propósito es poner al alcance de cualquier persona en México herramientas gratuitas, confiables y privadas para verificar entidades financieras, detectar fraudes antes de pagar un peso y ejercer su derecho de reclamación formal sin barreras técnicas.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = Color(0xFFCBD5E1)
                            )

                            // CTAs
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Button(
                                    onClick = { scope.launch { listState.animateScrollToItem(3) } },
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = LegalGold,
                                        contentColor = PureWhite
                                    ),
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(Icons.Rounded.Explore, null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Explorar Herramientas", maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                                OutlinedButton(
                                    onClick = { onNavigate(AppDestination.ESCRITOS, 0) },
                                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.22f)),
                                    colors = ButtonDefaults.outlinedButtonColors(
                                        containerColor = Color.White.copy(alpha = 0.08f),
                                        contentColor = PureWhite
                                    ),
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(Icons.Rounded.Description, null, modifier = Modifier.size(16.dp), tint = LegalGoldBadgeText)
                                    Spacer(Modifier.width(6.dp))
                                    Text("Reclamación PDF", maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                            }

                            // Inline KPIs matching web
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "${sipresList.size.takeIf { it > 0 } ?: 409} Entidades SIPRES",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = LegalGoldBadgeText
                                )
                                Text("•", color = Color(0xFF64748B))
                                Text(
                                    text = "${loanApps.size.takeIf { it > 0 } ?: 399} Apps Radar",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = AlertRoseSoft
                                )
                                Text("•", color = Color(0xFF64748B))
                                Text(
                                    text = "100% Local",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = Color(0xFF6EE7B7)
                                )
                            }

                            // Tarjeta de Identidad Universitaria / Autores (exact match to web right card)
                            Surface(
                                color = Color.White.copy(alpha = 0.06f),
                                shape = RoundedCornerShape(18.dp),
                                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.14f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                                    ) {
                                        Box(
                                            contentAlignment = Alignment.Center,
                                            modifier = Modifier
                                                .size(50.dp)
                                                .clip(RoundedCornerShape(14.dp))
                                                .background(ShieldNavy)
                                        ) {
                                            EscudoShieldLogo(modifier = Modifier.size(40.dp))
                                        }
                                        Column {
                                            Text(
                                                text = "RESPALDO ACADÉMICO Y SOCIAL",
                                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                                color = LegalGoldBadgeText
                                            )
                                            Text(
                                                text = "Proyecto Sin Fines de Lucro",
                                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                                color = PureWhite
                                            )
                                        }
                                    }
                                    HorizontalDivider(color = Color.White.copy(alpha = 0.10f))
                                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                        IdentityMetaRow(
                                            label = "INSTITUCIÓN / FACULTAD:",
                                            value = "Universidad Nacional Autónoma de México - Facultad de Estudios Superiores Acatlán"
                                        )
                                        IdentityMetaRow(
                                            label = "DESARROLLADOR:",
                                            value = "Josue Elias Portillo Crescencio"
                                        )
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Icon(Icons.Rounded.Lock, null, tint = Color(0xFF6EE7B7), modifier = Modifier.size(13.dp))
                                            Text(
                                                text = "100% Local (Zero-Knowledge)",
                                                style = MaterialTheme.typography.labelMedium,
                                                color = Color(0xFF6EE7B7)
                                            )
                                        }
                                    }
                                    OutlinedButton(
                                        onClick = {
                                            val apa = "Portillo Crescencio, J. E. (2026). Escudo Financiero Pro: Plataforma Cívica de Defensa Financiera y Ciberseguridad. Universidad Nacional Autónoma de México, FES Acatlán."
                                            copyToClipboard(context, "Cita APA", apa)
                                            onShowToast("Cita académica (APA) copiada al portapapeles.")
                                        },
                                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.18f)),
                                        colors = ButtonDefaults.outlinedButtonColors(contentColor = Color(0xFFE2E8F0)),
                                        shape = RoundedCornerShape(10.dp),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Icon(Icons.Rounded.ContentCopy, null, modifier = Modifier.size(15.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text("Copiar cita académica (APA)", style = MaterialTheme.typography.labelLarge.copy(fontSize = 12.sp))
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // 2. QUICK START: ¿QUÉ NECESITAS HACER HOY? + Quick Search
            item {
                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    shape = RoundedCornerShape(20.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "¿Qué necesitas hacer hoy?",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                TextButton(onClick = { scope.launch { listState.animateScrollToItem(4) } }) {
                                    Text("Ver instructivo", color = LegalGold, style = MaterialTheme.typography.labelMedium)
                                }
                                TextButton(onClick = { showQuickGuide = !showQuickGuide }) {
                                    Text(if (showQuickGuide) "Ocultar" else "Mostrar", style = MaterialTheme.typography.labelMedium)
                                }
                            }
                        }

                        EscudoSearchField(
                            query = quickQuery,
                            onQueryChange = { quickQuery = it },
                            placeholder = "Buscar banco, SOFIPO o app de préstamo...",
                            testTag = "home_global_search"
                        )

                        if (quickQuery.trim().length >= 2) {
                            QuickSearchResultsCard(
                                query = quickQuery,
                                sipresMatches = quickMatches.first,
                                appMatches = quickMatches.second,
                                onOpenSipresSearch = onOpenSipresSearch,
                                onOpenRadarSearch = onOpenRadarSearch
                            )
                        }

                        AnimatedVisibility(visible = showQuickGuide) {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    QuickIntentTile(
                                        title = "Verificar una entidad",
                                        subtitle = "Valida 409 bancos, SOFIPOs y fintechs en SIPRES.",
                                        icon = Icons.Rounded.AccountBalance,
                                        accent = LegalEmerald,
                                        onClick = { onNavigate(AppDestination.SIPRES, null) },
                                        modifier = Modifier.weight(1f)
                                    )
                                    QuickIntentTile(
                                        title = "Me amenazan por una app",
                                        subtitle = "Kit anti-montadeudas y catálogo de 399 apps.",
                                        icon = Icons.Rounded.PhonelinkErase,
                                        accent = AlertRose,
                                        onClick = { onNavigate(AppDestination.RADAR, null) },
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    QuickIntentTile(
                                        title = "Revisar SMS, link o CLABE",
                                        subtitle = "Detecta phishing, estafas y cuentas receptoras.",
                                        icon = Icons.Rounded.Psychology,
                                        accent = InfoIndigo,
                                        onClick = { onNavigate(AppDestination.ESCRITOS, 1) },
                                        modifier = Modifier.weight(1f)
                                    )
                                    QuickIntentTile(
                                        title = "Levantar queja oficial PDF",
                                        subtitle = "Asistente paso a paso CONDUSEF y REDECO.",
                                        icon = Icons.Rounded.Description,
                                        accent = LegalGold,
                                        onClick = { onNavigate(AppDestination.ESCRITOS, 0) },
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // 3. LA PROBLEMÁTICA QUE SOLUCIONAMOS + MISIÓN Y VISIÓN
            item {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(
                        text = "La Problemática que Solucionamos",
                        style = MaterialTheme.typography.headlineSmall,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    ProblemSolutionCard(
                        title = "Fraudes Digitales y Montadeudas",
                        description = "Apps no reguladas, suplantación de identidad bancaria y cobranza extrajudicial que amenaza a contactos y familiares.",
                        solutionLabel = "Solución: Radar 399 Apps + Laboratorio Heurístico + SIPRES 409",
                        accent = AlertRose,
                        onClick = { onNavigate(AppDestination.RADAR, null) }
                    )
                    ProblemSolutionCard(
                        title = "Opacidad Financiera y Usura",
                        description = "Comisiones retenidas, créditos semanales engañosos y tasas efectivas ocultas que multiplican la deuda original.",
                        solutionLabel = "Solución: Medidor de Crédito Banxico + Comparador A vs B",
                        accent = LegalGold,
                        onClick = { onNavigate(AppDestination.AUDITOR, 0) }
                    )
                    ProblemSolutionCard(
                        title = "Complejidad Jurídica al Reclamar",
                        description = "Desconocimiento de plazos hábiles, fundamentos legales (LPDUSF/LTOSF) y formatos formales ante CONDUSEF o UNE.",
                        solutionLabel = "Solución: Asistente de Quejas PDF + Calendario CNBV 2026–2028",
                        accent = InfoIndigo,
                        onClick = { onNavigate(AppDestination.ESCRITOS, 0) }
                    )

                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        MissionVisionCard(
                            eyebrow = "MISIÓN",
                            title = "Democratizar la autodefensa financiera",
                            body = "Convertir normas técnicas y bases oficiales en herramientas simples, gratuitas y 100% privadas.",
                            icon = Icons.Rounded.Shield,
                            accent = LegalGold,
                            modifier = Modifier.weight(1f)
                        )
                        MissionVisionCard(
                            eyebrow = "VISIÓN",
                            title = "Un ecosistema más transparente y justo",
                            body = "Empoderar a usuarios en México con evidencia documental y cálculos auditables.",
                            icon = Icons.Rounded.Visibility,
                            accent = LegalEmerald,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            // 4. CÓMO NUESTROS 6 MÓDULOS RESUELVEN EL PROBLEMA (exact numbered cards + time chips)
            item {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(
                        text = "Cómo Nuestros 6 Módulos Resuelven el Problema",
                        style = MaterialTheme.typography.headlineSmall,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            NumberedModuleCard(
                                number = "1",
                                title = "Consultar Institución",
                                timeLabel = "~30 seg",
                                subtitle = "Valida 409 bancos, fintechs y SOFIPOs en el padrón SIPRES.",
                                icon = Icons.Rounded.AccountBalance,
                                accent = LegalEmerald,
                                testTag = "home_card_sipres",
                                onClick = { onNavigate(AppDestination.SIPRES, null) },
                                modifier = Modifier.weight(1f)
                            )
                            NumberedModuleCard(
                                number = "2",
                                title = "Radar Comunitario",
                                timeLabel = "~1 min",
                                subtitle = "Catálogo de 399 apps, decodificador ABM y kit anti-extorsión.",
                                icon = Icons.Rounded.PhonelinkErase,
                                accent = AlertRose,
                                testTag = "home_card_radar",
                                onClick = { onNavigate(AppDestination.RADAR, null) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            NumberedModuleCard(
                                number = "3",
                                title = "Medidor de Crédito",
                                timeLabel = "~2 min",
                                subtitle = "Calcula el CAT real en México (Banxico) y compara ofertas A vs B.",
                                icon = Icons.Rounded.Speed,
                                accent = LegalEmerald,
                                testTag = "home_card_auditor",
                                onClick = { onNavigate(AppDestination.AUDITOR, 0) },
                                modifier = Modifier.weight(1f)
                            )
                            NumberedModuleCard(
                                number = "4",
                                title = "Laboratorio Heurístico",
                                timeLabel = "~1 min",
                                subtitle = "SMS, OCR/QR ML Kit, URLs, correos .eml y catálogo MX 3,132.",
                                icon = Icons.Rounded.Psychology,
                                accent = InfoIndigo,
                                testTag = "home_card_forense",
                                onClick = { onNavigate(AppDestination.ESCRITOS, 1) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            NumberedModuleCard(
                                number = "5",
                                title = "Crear Reclamación",
                                timeLabel = "~3 min",
                                subtitle = "Redacta tu escrito formal CONDUSEF o REDECO en PDF vectorial.",
                                icon = Icons.Rounded.Description,
                                accent = LegalGold,
                                testTag = "home_card_pdf",
                                onClick = { onNavigate(AppDestination.ESCRITOS, 0) },
                                modifier = Modifier.weight(1f)
                            )
                            NumberedModuleCard(
                                number = "6",
                                title = "Plazos & Calendario",
                                timeLabel = "~1 min",
                                subtitle = "Plazos DOF 2026–2028, Semáforo de Fases y prescripción.",
                                icon = Icons.Rounded.CalendarMonth,
                                accent = LegalEmerald,
                                testTag = "home_card_calendario",
                                onClick = { onNavigate(AppDestination.AUDITOR, 2) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }

            // 5. INSTRUCTIVO: ¿CÓMO USAR ESCUDO FINANCIERO PRO? (Accordion)
            item {
                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    shape = RoundedCornerShape(20.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Instructivo: ¿Cómo usar Escudo?",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                modifier = Modifier.weight(1f)
                            )
                            Row {
                                TextButton(onClick = { guideItems.forEach { expandedGuide[it.id] = true } }) {
                                    Text("Abrir todo", style = MaterialTheme.typography.labelSmall, color = LegalGold)
                                }
                                TextButton(onClick = { expandedGuide.clear() }) {
                                    Text("Cerrar", style = MaterialTheme.typography.labelSmall)
                                }
                            }
                        }

                        guideItems.forEach { entry ->
                            val isOpen = expandedGuide[entry.id] == true
                            Surface(
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable { expandedGuide[entry.id] = !isOpen }
                            ) {
                                Column(modifier = Modifier.padding(12.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(
                                            text = entry.title,
                                            style = MaterialTheme.typography.titleSmall,
                                            modifier = Modifier.weight(1f)
                                        )
                                        Icon(
                                            imageVector = if (isOpen) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                                            contentDescription = null,
                                            tint = LegalGold
                                        )
                                    }
                                    AnimatedVisibility(visible = isOpen) {
                                        Column(
                                            modifier = Modifier.padding(top = 8.dp),
                                            verticalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Text(
                                                text = entry.body,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                            if (entry.ctaLabel != null && entry.dest != null) {
                                                TextButton(
                                                    onClick = { onNavigate(entry.dest, entry.subTab) },
                                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                                                ) {
                                                    Text(entry.ctaLabel, color = LegalGold, style = MaterialTheme.typography.labelLarge)
                                                    Spacer(Modifier.width(4.dp))
                                                    Icon(Icons.AutoMirrored.Rounded.ArrowForward, null, tint = LegalGold, modifier = Modifier.size(14.dp))
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // 6. BÓVEDA CIFRADA Y SALIDA SEGURA
            item {
                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    shape = RoundedCornerShape(18.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.Lock, contentDescription = null, tint = LegalGold)
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = "Bóveda Cifrada AES-256 y Salida Segura",
                                style = MaterialTheme.typography.titleMedium
                            )
                        }
                        Text(
                            text = "Tus borradores se cifran localmente con AES-256-GCM y expiran automáticamente en 7 días. Puedes eliminar todo rastro local al instante.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            OutlinedButton(
                                onClick = onOpenVaultModal,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("home_open_vault_btn")
                            ) {
                                Icon(Icons.Rounded.VerifiedUser, null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Bóveda ($vaultCount)")
                            }
                            Button(
                                onClick = onRequestPanicWipe,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = AlertCrimson,
                                    contentColor = Color.White
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("home_panic_wipe_btn")
                            ) {
                                Icon(Icons.Rounded.DeleteForever, null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Salida Rápida")
                            }
                        }
                    }
                }
            }

            // 7. SAFE HARBOR DISCLAIMER
            item {
                Surface(
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .clickable(onClick = onShowLegalDialog)
                        .testTag("home_legal_disclaimer_card")
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Gavel,
                            contentDescription = null,
                            tint = LegalGold,
                            modifier = Modifier.size(22.dp)
                        )
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            Text(
                                text = "Aviso Legal & Deslinde Safe Harbor",
                                style = MaterialTheme.typography.titleSmall
                            )
                            Text(
                                text = stringResource(R.string.disclaimer_short),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            item { Spacer(Modifier.height(12.dp)) }
        }
    }
}

private data class GuideEntry(
    val id: Int,
    val title: String,
    val body: String,
    val ctaLabel: String?,
    val dest: AppDestination?,
    val subTab: Int?
)

@Composable
private fun IdentityMetaRow(label: String, value: String) {
    Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.5.sp),
            color = Color(0xFF94A3B8)
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
            color = PureWhite
        )
    }
}

@Composable
private fun QuickSearchResultsCard(
    query: String,
    sipresMatches: List<SipresEntity>,
    appMatches: List<LoanAppRecord>,
    onOpenSipresSearch: (String) -> Unit,
    onOpenRadarSearch: (String) -> Unit
) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (sipresMatches.isEmpty() && appMatches.isEmpty()) {
                Text(
                    text = "Sin coincidencias directas para \"$query\". Precaución si te ofrecen un préstamo con anticipo.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                if (sipresMatches.isNotEmpty()) {
                    Text("DIRECTORIO SIPRES", style = MaterialTheme.typography.labelSmall, color = LegalEmerald)
                    sipresMatches.forEach { ent ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { onOpenSipresSearch(ent.displayName) }
                                .padding(vertical = 6.dp, horizontal = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(Modifier.weight(1f)) {
                                Text(ent.displayName, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text("Folio #${ent.f} • ${ent.t}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
                            }
                            StatusPill(
                                text = if (ent.isRegulated) "REGULADA" else ent.r,
                                containerColor = LegalEmerald.copy(alpha = 0.14f),
                                contentColor = LegalEmerald
                            )
                        }
                    }
                }
                if (appMatches.isNotEmpty()) {
                    Text("RADAR APPS DE PRÉSTAMO", style = MaterialTheme.typography.labelSmall, color = AlertCrimson)
                    appMatches.forEach { app ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { onOpenRadarSearch(app.app) }
                                .padding(vertical = 6.dp, horizontal = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(Modifier.weight(1f)) {
                                Text(app.app, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text("${formatNumber(app.reportes)} reportes • CONDUSEF: ${app.condusef}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            StatusPill(
                                text = app.riskLabel,
                                containerColor = AlertCrimson.copy(alpha = 0.12f),
                                contentColor = AlertCrimson
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun QuickIntentTile(
    title: String,
    subtitle: String,
    icon: ImageVector,
    accent: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        color = MaterialTheme.colorScheme.background,
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(18.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.sp),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                minLines = 2,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun ProblemSolutionCard(
    title: String,
    description: String,
    solutionLabel: String,
    accent: Color,
    onClick: () -> Unit
) {
    Surface(
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .background(accent, CircleShape)
                )
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                )
            }
            Text(
                text = description,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Surface(
                color = accent.copy(alpha = 0.10f),
                shape = RoundedCornerShape(8.dp),
                border = BorderStroke(1.dp, accent.copy(alpha = 0.25f))
            ) {
                Text(
                    text = solutionLabel,
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = accent,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                )
            }
        }
    }
}

@Composable
private fun MissionVisionCard(
    eyebrow: String,
    title: String,
    body: String,
    icon: ImageVector,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.30f)),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Icon(icon, null, tint = accent, modifier = Modifier.size(16.dp))
                Text(eyebrow, style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = accent)
            }
            Text(title, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
            Text(body, style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.5.sp), color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun NumberedModuleCard(
    number: String,
    title: String,
    timeLabel: String,
    subtitle: String,
    icon: ImageVector,
    accent: Color,
    testTag: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .testTag(testTag)
    ) {
        Column(
            modifier = Modifier.padding(13.dp),
            verticalArrangement = Arrangement.spacedBy(7.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(34.dp)
                        .background(accent.copy(alpha = 0.14f), RoundedCornerShape(10.dp))
                ) {
                    Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(18.dp))
                }
                WebMonoBadge(
                    text = timeLabel,
                    containerColor = accent.copy(alpha = 0.12f),
                    contentColor = accent
                )
            }
            Text(
                text = "$number. $title",
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.5.sp),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                minLines = 3,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

private fun copyToClipboard(context: Context, label: String, text: String) {
    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
    cm?.setPrimaryClip(ClipData.newPlainText(label, text))
}
