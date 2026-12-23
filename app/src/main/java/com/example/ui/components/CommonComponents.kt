package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Gavel
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.theme.AlertCrimson
import com.example.ui.theme.LegalEmerald
import com.example.ui.theme.LegalGold
import com.example.ui.theme.LegalGoldAccent
import com.example.ui.theme.ShieldGoldStroke
import com.example.ui.theme.ShieldNavy
import java.text.NumberFormat
import java.util.Locale

private val MX_LOCALE = Locale.Builder().setLanguage("es").setRegion("MX").build()

fun formatMxn(amount: Double): String {
    val nf = NumberFormat.getCurrencyInstance(MX_LOCALE)
    return nf.format(amount)
}

fun formatNumber(value: Int): String = NumberFormat.getIntegerInstance(MX_LOCALE).format(value)

/**
 * Exact Compose Canvas replica of the Escudo Financiero Pro SVG shield logo
 * from index.html (commit ed81dbe).
 */
@Composable
fun EscudoShieldLogo(modifier: Modifier = Modifier.size(32.dp)) {
    Canvas(modifier = modifier) {
        val sx = size.width / 24f
        val sy = size.height / 24f
        val strokeScale = minOf(sx, sy)

        val shieldPath = Path().apply {
            moveTo(12f * sx, 2.8f * sy)
            lineTo(19.8f * sx, 5.9f * sy)
            lineTo(19.8f * sx, 11.8f * sy)
            cubicTo(19.8f * sx, 16.5f * sy, 16.4f * sx, 20.3f * sy, 12f * sx, 21.8f * sy)
            cubicTo(7.6f * sx, 20.3f * sy, 4.2f * sx, 16.5f * sy, 4.2f * sx, 11.8f * sy)
            lineTo(4.2f * sx, 5.9f * sy)
            close()
        }
        drawPath(path = shieldPath, color = ShieldNavy)
        drawPath(
            path = shieldPath,
            color = ShieldGoldStroke,
            style = Stroke(width = 1.5f * strokeScale, join = StrokeJoin.Round)
        )

        val leftLaurel = Path().apply {
            moveTo(6.3f * sx, 6.9f * sy)
            cubicTo(4.8f * sx, 9.3f * sy, 4.8f * sx, 13.7f * sy, 7.5f * sx, 16.9f * sy)
        }
        val rightLaurel = Path().apply {
            moveTo(17.7f * sx, 6.9f * sy)
            cubicTo(19.2f * sx, 9.3f * sy, 19.2f * sx, 13.7f * sy, 16.5f * sx, 16.9f * sy)
        }
        val laurelStroke = Stroke(width = 1.2f * strokeScale, cap = StrokeCap.Round)
        drawPath(leftLaurel, color = LegalGoldAccent, style = laurelStroke)
        drawPath(rightLaurel, color = LegalGoldAccent, style = laurelStroke)

        val capDiamond = Path().apply {
            moveTo(12f * sx, 5.7f * sy)
            lineTo(16.9f * sx, 8.0f * sy)
            lineTo(12f * sx, 10.3f * sy)
            lineTo(7.1f * sx, 8.0f * sy)
            close()
        }
        drawPath(capDiamond, color = LegalGoldAccent)

        val capBand = Path().apply {
            moveTo(9.4f * sx, 9.3f * sy)
            lineTo(9.4f * sx, 11.6f * sy)
            cubicTo(9.4f * sx, 12.5f * sy, 10.6f * sx, 13.1f * sy, 12f * sx, 13.1f * sy)
            cubicTo(13.4f * sx, 13.1f * sy, 14.6f * sx, 12.5f * sy, 14.6f * sx, 11.6f * sy)
            lineTo(14.6f * sx, 9.3f * sy)
        }
        drawPath(
            capBand,
            color = LegalGoldAccent,
            style = Stroke(width = 1.3f * strokeScale, cap = StrokeCap.Round)
        )

        drawLine(
            color = LegalGoldAccent,
            start = Offset(16.2f * sx, 8.4f * sy),
            end = Offset(16.2f * sx, 12.1f * sy),
            strokeWidth = 1.2f * strokeScale,
            cap = StrokeCap.Round
        )

        drawCircle(
            color = ShieldGoldStroke,
            radius = 1.25f * strokeScale,
            center = Offset(12f * sx, 16.3f * sy)
        )
    }
}

/**
 * Standard editorial module header replicated across all 6 tool modules in web app.
 */
@Composable
fun WebModuleHeader(
    eyebrow: String,
    title: String,
    description: String,
    icon: ImageVector,
    modifier: Modifier = Modifier,
    trailingContent: (@Composable () -> Unit)? = null
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = LegalGold,
                modifier = Modifier.size(14.dp)
            )
            Text(
                text = eyebrow.uppercase(),
                style = MaterialTheme.typography.labelSmall.copy(
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.8.sp
                ),
                color = LegalGold,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
        Text(
            text = title,
            style = MaterialTheme.typography.headlineMedium,
            color = MaterialTheme.colorScheme.onBackground
        )
        Text(
            text = description,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        if (trailingContent != null) {
            Spacer(Modifier.height(2.dp))
            trailingContent()
        }
        Spacer(Modifier.height(2.dp))
        HorizontalDivider(color = MaterialTheme.colorScheme.outline)
    }
}

@Composable
fun WebMonoBadge(
    text: String,
    containerColor: Color,
    contentColor: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        color = containerColor,
        contentColor = contentColor,
        shape = RoundedCornerShape(6.dp),
        modifier = modifier
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall.copy(
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 0.4.sp
            ),
            maxLines = 1,
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
        )
    }
}

@Composable
fun WebBlockHeader(
    label: String,
    dotColor: Color,
    modifier: Modifier = Modifier
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(7.dp),
        modifier = modifier
    ) {
        Box(
            modifier = Modifier
                .size(7.dp)
                .background(dotColor, CircleShape)
        )
        Text(
            text = label.uppercase(),
            style = MaterialTheme.typography.labelSmall.copy(
                fontWeight = FontWeight.Bold,
                letterSpacing = 0.8.sp
            ),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
fun WebKpiCard(
    label: String,
    value: String,
    subtitle: String,
    accent: Color,
    icon: ImageVector,
    modifier: Modifier = Modifier
) {
    Surface(
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = label.uppercase(),
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.5.sp, fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = accent,
                    modifier = Modifier.size(16.dp)
                )
            }
            Text(
                text = value,
                style = MaterialTheme.typography.headlineSmall,
                color = accent,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.sp),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun StatusPill(
    text: String,
    containerColor: Color,
    contentColor: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        color = containerColor,
        contentColor = contentColor,
        shape = RoundedCornerShape(999.dp),
        border = BorderStroke(1.dp, contentColor.copy(alpha = 0.25f)),
        modifier = modifier
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
        )
    }
}

@Composable
fun EscudoSearchField(
    query: String,
    onQueryChange: (String) -> Unit,
    placeholder: String,
    testTag: String,
    modifier: Modifier = Modifier
) {
    OutlinedTextField(
        value = query,
        onValueChange = onQueryChange,
        placeholder = {
            Text(
                text = placeholder,
                style = MaterialTheme.typography.bodyMedium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        },
        leadingIcon = {
            Icon(
                imageVector = Icons.Rounded.Search,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
        },
        trailingIcon = {
            if (query.isNotEmpty()) {
                IconButton(
                    onClick = { onQueryChange("") },
                    modifier = Modifier.testTag("${testTag}_clear")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = stringResource(R.string.cd_clear_search)
                    )
                }
            }
        },
        singleLine = true,
        shape = RoundedCornerShape(12.dp),
        colors = OutlinedTextFieldDefaults.colors(
            focusedContainerColor = MaterialTheme.colorScheme.surface,
            unfocusedContainerColor = MaterialTheme.colorScheme.surface,
            focusedBorderColor = LegalGold,
            unfocusedBorderColor = MaterialTheme.colorScheme.outline
        ),
        modifier = modifier
            .fillMaxWidth()
            .testTag(testTag)
    )
}

@Composable
fun SectionHeader(
    title: String,
    subtitle: String? = null,
    icon: ImageVector? = null,
    modifier: Modifier = Modifier
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier.fillMaxWidth()
    ) {
        if (icon != null) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(34.dp)
                    .background(LegalGold.copy(alpha = 0.14f), RoundedCornerShape(10.dp))
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = LegalGold,
                    modifier = Modifier.size(19.dp)
                )
            }
            Spacer(Modifier.width(10.dp))
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onBackground
            )
            if (!subtitle.isNullOrBlank()) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
fun MetricMiniCard(
    label: String,
    value: String,
    accent: Color = MaterialTheme.colorScheme.primary,
    modifier: Modifier = Modifier
) {
    Surface(
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = accent,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

/**
 * Offline Banxico / ABM CLABE 18-digit decoder & checksum validator
 * matching the web app's Decodificador Bancario Oficial ABM / Banxico.
 */
data class ClabeDecodeResult(
    val digits: String,
    val bankCode: String,
    val bankName: String,
    val isKnownBank: Boolean,
    val isChecksumValid: Boolean,
    val isFintechOrAggregator: Boolean,
    val warning: String?
)

object AbmClabeDecoder {
    private val BANK_MAP = mapOf(
        "002" to "Citibanamex (Banco Nacional de México)",
        "012" to "BBVA México",
        "014" to "Santander México",
        "021" to "HSBC México",
        "030" to "Banco del Bajío (BanBajío)",
        "036" to "Inbursa",
        "042" to "Mifel",
        "044" to "Scotiabank Inverlat",
        "058" to "Banregio / Hey Banco",
        "059" to "Invex",
        "062" to "Afirme",
        "072" to "Banorte",
        "106" to "Bank of America México",
        "127" to "Banco Azteca",
        "128" to "Autofin",
        "130" to "Compartamos Banco",
        "132" to "Multiva",
        "133" to "Actinver",
        "137" to "BanCoppel",
        "138" to "ABC Capital / Ualá",
        "140" to "Consubanco",
        "143" to "CIBanco",
        "145" to "BBase",
        "156" to "Sabadell",
        "166" to "Banco del Bienestar",
        "600" to "Monex",
        "638" to "Nu México Financiera (SOFIPO)",
        "646" to "STP (Sistema de Transferencias y Pagos — Agregador SPEI)",
        "659" to "Opciones Empresariales del Noreste (Klar / SOFIPO)",
        "661" to "Alternativos / Albo",
        "670" to "Libertad Servicios Financieros",
        "680" to "Cristóbal Colón",
        "699" to "Fondeadora / Apoyo Económico",
        "706" to "Arcus / Cuenca",
        "710" to "NVIO Pagos México (IFPE / Bitso)",
        "722" to "Mercado Pago W (IFPE)",
        "723" to "Cuenca (IFPE)",
        "728" to "Spin by OXXO (Compropago / IFPE)"
    )

    private val AGGREGATOR_CODES = setOf("646", "706", "710", "722", "728")

    fun decode(rawInput: String): ClabeDecodeResult? {
        val digits = rawInput.filter { it.isDigit() }
        if (digits.length < 3) return null
        val code = digits.take(3)
        val bankName = BANK_MAP[code]
        val isAggregator = code in AGGREGATOR_CODES
        val checksumOk = if (digits.length == 18) verifyClabeChecksum(digits) else false
        val warning = when {
            digits.length != 18 -> "Se requieren 18 dígitos exactos para validar el dígito verificador Banxico (actual: ${digits.length})."
            !checksumOk -> "Dígito verificador CLABE inválido: la cuenta tiene error de captura o es ficticia."
            isAggregator -> "Cuenta operada vía agregador/fintech ($bankName). Frecuentemente usada por apps montadeudas o cuentas concentradoras; exige contrato y valida al titular antes de transferir."
            bankName == null -> "Código ABM $code no aparece en el catálogo rápido; valida la entidad en SIPRES antes de enviar dinero."
            else -> null
        }
        return ClabeDecodeResult(
            digits = digits,
            bankCode = code,
            bankName = bankName ?: "Institución ABM código $code",
            isKnownBank = bankName != null,
            isChecksumValid = checksumOk,
            isFintechOrAggregator = isAggregator,
            warning = warning
        )
    }

    private fun verifyClabeChecksum(clabe: String): Boolean {
        if (clabe.length != 18) return false
        val weights = intArrayOf(3, 7, 1)
        var sum = 0
        for (i in 0 until 17) {
            val d = clabe[i].digitToIntOrNull() ?: return false
            sum += (d * weights[i % 3]) % 10
        }
        val expected = (10 - (sum % 10)) % 10
        return expected == clabe[17].digitToIntOrNull()
    }
}

@Composable
fun SafeHarborLegalDialog(onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        icon = {
            Icon(
                imageVector = Icons.Rounded.Gavel,
                contentDescription = null,
                tint = LegalGold
            )
        },
        title = {
            Text(
                text = "Aviso Legal, Safe Harbor & Privacidad",
                style = MaterialTheme.typography.titleLarge
            )
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "1. Iniciativa Universitaria Independiente (Sin Afiliación Oficial)",
                    style = MaterialTheme.typography.titleSmall,
                    color = LegalGold
                )
                Text(
                    text = "Escudo Financiero Pro es una plataforma cívica y educativa gratuita (UNAM - FES Acatlán). No pertenece ni está afiliada a CONDUSEF, CNBV, Banxico, RENAPO ni a ninguna autoridad gubernamental.",
                    style = MaterialTheme.typography.bodySmall
                )
                Text(
                    text = "2. No Constituye Asesoría Legal Formal",
                    style = MaterialTheme.typography.titleSmall,
                    color = LegalGold
                )
                Text(
                    text = "Los escritos PDF, cálculos de CAT/usura y calendarios son auxiliares informativos. La presentación formal ante UNE, CONDUSEF o Ministerio Público corresponde exclusivamente al usuario.",
                    style = MaterialTheme.typography.bodySmall
                )
                Text(
                    text = "3. Privacidad 100% Local Zero-Knowledge (LFPDPPP)",
                    style = MaterialTheme.typography.titleSmall,
                    color = LegalEmerald
                )
                Text(
                    text = "Todo el procesamiento (validación CURP, búsqueda SIPRES/Radar, análisis EscudoBot, PDF y Bóveda AES-256-GCM) ocurre exclusivamente en tu dispositivo, sin servidores externos ni telemetría.",
                    style = MaterialTheme.typography.bodySmall
                )
                Surface(
                    color = AlertCrimson.copy(alpha = 0.08f),
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, AlertCrimson.copy(alpha = 0.25f))
                ) {
                    Row(
                        modifier = Modifier.padding(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Shield,
                            contentDescription = null,
                            tint = AlertCrimson,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = "En caso de extorsión o amenazas por montadeudas, comunícate a la Policía Cibernética (088) o al 911.",
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.testTag("close_legal_dialog_btn")
            ) {
                Text("Entendido")
            }
        }
    )
}
