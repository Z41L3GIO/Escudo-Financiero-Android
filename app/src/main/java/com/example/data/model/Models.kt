package com.example.data.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class GarantiaDepositos(
    @SerialName("aplica_ipab") val aplicaIpab: Boolean = false,
    @SerialName("fondo_alterno") val fondoAlterno: String = "",
    val nivel: String = ""
)

@Serializable
data class UneContacto(
    val email: String = "",
    val telefono: String = "",
    val web: String = "",
    val verificado: Boolean = false,
    @SerialName("portal_sipres") val portalSipres: String = "https://webapps.condusef.gob.mx/SIPRES/jsp/pub/index.jsp"
)

@Serializable
data class SipresEntity(
    val f: String = "",
    val s: String = "",
    val n: String = "",
    val t: String = "",
    val e: String = "",
    val d: String = "",
    val r: String = "",
    val a: Boolean = false,
    @SerialName("sector_codigo") val sectorCodigo: String = "",
    val activa: Boolean = true,
    @SerialName("garantia_depositos") val garantiaDepositos: GarantiaDepositos? = null,
    val une: UneContacto? = null,
    @SerialName("queja_electronica_habilitada") val quejaElectronicaHabilitada: Boolean = false,
    @SerialName("redeco_sujeto") val redecoSujeto: Boolean = false,
    @SerialName("reus_aplica") val reusAplica: Boolean = false,
    @SerialName("entidad_sucesora_folio") val entidadSucesoraFolio: String? = null,
    @SerialName("entidad_sucesora_nombre") val entidadSucesoraNombre: String? = null,
    @SerialName("nota_regulatoria") val notaRegulatoria: String? = null
) {
    val displayName: String get() = n.ifBlank { s }
    val isRegulated: Boolean get() = r.equals("REGULADA", ignoreCase = true)
}

@Serializable
data class LoanAppRecord(
    val num: Int = 0,
    val app: String = "",
    val condusef: String = "NO",
    val reportes: Int = 0,
    val googlePlay: String = "",
    val apk: String = ""
) {
    val isRegisteredCondusef: Boolean get() = condusef.equals("SÍ", ignoreCase = true) || condusef.equals("SI", ignoreCase = true)
    val isHighRisk: Boolean get() = !isRegisteredCondusef || reportes >= 100
    val riskLabel: String
        get() = when {
            !isRegisteredCondusef && reportes >= 200 -> "Riesgo Crítico"
            !isRegisteredCondusef -> "No Regulada"
            reportes >= 100 -> "Alta Incidencia"
            else -> "Con Reportes"
        }
}

enum class LegalProcedureType(
    val id: String,
    val shortTitle: String,
    val badge: String,
    val subtitle: String,
    val addressee: String,
    val legalBasis: String,
    val defaultDaysKey: String
) {
    CONDUSEF(
        id = "condusef",
        shortTitle = "Queja CONDUSEF",
        badge = "Art. 68 LPDUSF",
        subtitle = "Reclamación formal y audiencia de conciliación (20 días hábiles).",
        addressee = "COMISIÓN NACIONAL PARA LA PROTECCIÓN Y DEFENSA DE LOS USUARIOS DE SERVICIOS FINANCIEROS (CONDUSEF)",
        legalBasis = "Artículos 11, 60, 63, 68 y 68 Bis de la Ley de Protección y Defensa al Usuario de Servicios Financieros (LPDUSF).",
        defaultDaysKey = "20"
    ),
    UNE(
        id = "une",
        shortTitle = "Aclaración UNE",
        badge = "Art. 50 Bis LPDUSF",
        subtitle = "Instancia directa ante Unidad Especializada (30 días hábiles).",
        addressee = "TITULAR DE LA UNIDAD ESPECIALIZADA DE ATENCIÓN A USUARIOS (UNE)",
        legalBasis = "Artículo 50 Bis de la Ley de Protección y Defensa al Usuario de Servicios Financieros (LPDUSF).",
        defaultDaysKey = "30"
    ),
    ACLARACION_LTOSF(
        id = "aclaracion_ltosf",
        shortTitle = "Cargo No Reconocido",
        badge = "Art. 23 LTOSF",
        subtitle = "Objeción de cargos y abono provisional en 48 h (2 días hábiles).",
        addressee = "INSTITUCIÓN FINANCIERA / ÁREA DE ACLARACIONES DE TARJETA Y CUENTA",
        legalBasis = "Artículo 23 de la Ley para la Transparencia y Ordenamiento de los Servicios Financieros (LTOSF) y Disposiciones Banxico.",
        defaultDaysKey = "2"
    ),
    REDECO(
        id = "redeco",
        shortTitle = "Queja REDECO",
        badge = "Cobranza 5d",
        subtitle = "Cese de cobranza intimidatoria o fuera de horario (5 días hábiles).",
        addressee = "REGISTRO DE DESPACHOS DE COBRANZA (REDECO — CONDUSEF) Y UNE DE LA ENTIDAD",
        legalBasis = "Disposiciones de Carácter General aplicables a las Entidades Financieras en materia de Despachos de Cobranza (REDECO).",
        defaultDaysKey = "5"
    ),
    REUS(
        id = "reus",
        shortTitle = "Bloqueo REUS",
        badge = "45d Naturales",
        subtitle = "Oposición a llamadas publicitarias y telemarketing financiero.",
        addressee = "REGISTRO PÚBLICO DE USUARIOS (REUS — CONDUSEF)",
        legalBasis = "Artículo 8° de la LPDUSF y Reglas del Registro Público de Usuarios que no desean información publicitaria (REUS).",
        defaultDaysKey = "45n"
    ),
    MP_088(
        id = "mp_088",
        shortTitle = "Denuncia 088 / MP",
        badge = "Art. 284 Bis CPF",
        subtitle = "Acta de hechos por cobranza ilegítima, extorsión o app montadeudas.",
        addressee = "AGENTE DEL MINISTERIO PÚBLICO / POLICÍA CIBERNÉTICA (LÍNEA 088)",
        legalBasis = "Artículos 284 Bis (cobranza extrajudicial ilegal), 386 (fraude) y 390 (extorsión) del Código Penal Federal.",
        defaultDaysKey = "5"
    )
}

@Serializable
data class ComplaintDraft(
    val procedureId: String = LegalProcedureType.CONDUSEF.id,
    val nombre: String = "",
    val curp: String = "",
    val email: String = "",
    val telefono: String = "",
    val domicilio: String = "",
    val entidadNombre: String = "",
    val entidadFolio: String = "",
    val numeroCuenta: String = "",
    val causa: String = "Cargos no reconocidos en cuenta o tarjeta",
    val fechaHechos: String = "",
    val montoReclamado: String = "",
    val narrativaHechos: String = "",
    val pretension: String = "Restitución íntegra del monto reclamado, cancelación de intereses o comisiones improcedentes y emisión de dictamen fundado y motivado."
)

@Serializable
data class VaultMetadata(
    val id: String,
    val label: String,
    val kind: String,
    val createdAt: Long,
    val expiresAt: Long
)
