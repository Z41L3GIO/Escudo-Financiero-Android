package com.example.domain

import java.time.DayOfWeek
import java.time.LocalDate
import java.time.format.DateTimeFormatter

enum class DeadlinePreset(val rawKey: String, val label: String, val legalBasis: String, val isNatural: Boolean, val days: Int) {
    LTOSF_48H("2", "48 h Abono Provisional", "Art. 23 LTOSF", false, 2),
    REDECO_5D("5", "REDECO Cobranza (5d)", "Disposiciones REDECO", false, 5),
    CONDUSEF_20D("20", "CONDUSEF Conciliación (20d)", "Art. 68 LPDUSF", false, 20),
    UNE_30D("30", "UNE Aclaración (30d)", "Art. 50 Bis LPDUSF", false, 30),
    NATURAL_45D("45n", "Dictamen LTOSF / REUS (45 nat.)", "Art. 23 LTOSF / REUS", true, 45)
}

data class RoadmapMilestone(
    val date: LocalDate,
    val formattedDate: String,
    val dayNumber: Int?,
    val type: String, // acuse, business, holiday, deadline
    val title: String,
    val description: String
)

data class CalendarPhase(
    val title: String,
    val description: String,
    val colorKey: String
)

data class RoadmapResult(
    val startDate: LocalDate,
    val deadlineDate: LocalDate,
    val preset: DeadlinePreset,
    val entityName: String,
    val holidaysSkipped: List<RoadmapMilestone>,
    val keyMilestones: List<RoadmapMilestone>,
    val phases: List<CalendarPhase>,
    val outOfCoverageYears: List<Int>
)

object CalendarioCnbvEngine {

    private val ISO_FMT = DateTimeFormatter.ISO_LOCAL_DATE

    private val CNBV_HOLIDAYS: Map<String, String> = mapOf(
        // 2026
        "2026-01-01" to "Año Nuevo",
        "2026-02-02" to "Constitución Mexicana (1er lunes de febrero)",
        "2026-03-16" to "Natalicio de Benito Juárez (3er lunes de marzo)",
        "2026-04-02" to "Jueves Santo (CNBV/DOF 2026)",
        "2026-04-03" to "Viernes Santo (CNBV/DOF 2026)",
        "2026-05-01" to "Día del Trabajo",
        "2026-09-16" to "Independencia de México",
        "2026-11-02" to "Día de Muertos (Inhábil bancario CNBV/DOF)",
        "2026-11-16" to "Revolución Mexicana (3er lunes de noviembre)",
        "2026-12-12" to "Día del Empleado Bancario",
        "2026-12-25" to "Navidad",
        // 2027
        "2027-01-01" to "Año Nuevo (CNBV/DOF 2027)",
        "2027-02-01" to "Constitución Mexicana (1er lunes de febrero 2027)",
        "2027-03-15" to "Natalicio de Benito Juárez (3er lunes de marzo 2027)",
        "2027-03-25" to "Jueves Santo (CNBV 2027)",
        "2027-03-26" to "Viernes Santo (CNBV 2027)",
        "2027-05-01" to "Día del Trabajo (CNBV 2027)",
        "2027-09-16" to "Independencia de México (CNBV 2027)",
        "2027-11-02" to "Día de Muertos (Inhábil bancario CNBV/DOF 2027)",
        "2027-11-15" to "Revolución Mexicana (3er lunes de noviembre 2027)",
        "2027-12-12" to "Día del Empleado Bancario (CNBV 2027)",
        "2027-12-25" to "Navidad (CNBV 2027)",
        // 2028
        "2028-01-01" to "Año Nuevo (CNBV/DOF 2028)",
        "2028-02-07" to "Constitución Mexicana (1er lunes de febrero 2028)",
        "2028-03-20" to "Natalicio de Benito Juárez (3er lunes de marzo 2028)",
        "2028-04-13" to "Jueves Santo (CNBV 2028)",
        "2028-04-14" to "Viernes Santo (CNBV 2028)",
        "2028-05-01" to "Día del Trabajo (CNBV 2028)",
        "2028-09-16" to "Independencia de México (CNBV 2028)",
        "2028-11-02" to "Día de Muertos (Inhábil bancario CNBV/DOF 2028)",
        "2028-11-20" to "Revolución Mexicana (3er lunes de noviembre 2028)",
        "2028-12-12" to "Día del Empleado Bancario (CNBV 2028)",
        "2028-12-25" to "Navidad (CNBV 2028)"
    )

    private val COVERED_YEARS = setOf(2026, 2027, 2028)

    private val DAYS_ES = listOf("Lunes", "Martes", "Miércoles", "Jueves", "Viernes", "Sábado", "Domingo")
    private val MONTHS_ES = listOf(
        "Enero", "Febrero", "Marzo", "Abril", "Mayo", "Junio",
        "Julio", "Agosto", "Septiembre", "Octubre", "Noviembre", "Diciembre"
    )

    fun formatPrettyDate(date: LocalDate): String {
        val dayName = DAYS_ES[date.dayOfWeek.value - 1]
        val monthName = MONTHS_ES[date.monthValue - 1]
        return "$dayName ${date.dayOfMonth} de $monthName, ${date.year}"
    }

    fun computeRoadmap(
        startDate: LocalDate,
        preset: DeadlinePreset,
        entityNameRaw: String
    ): RoadmapResult {
        val entityName = entityNameRaw.trim().ifBlank { "Institución Financiera" }
        val keyMilestones = mutableListOf<RoadmapMilestone>()
        val holidaysSkipped = mutableListOf<RoadmapMilestone>()
        val uncoveredYears = mutableSetOf<Int>()

        if (!preset.isNatural && startDate.year !in COVERED_YEARS) {
            uncoveredYears.add(startDate.year)
        }

        keyMilestones += RoadmapMilestone(
            date = startDate,
            formattedDate = formatPrettyDate(startDate),
            dayNumber = 0,
            type = "acuse",
            title = "Día 0 — Fecha de Acuse / Radicación",
            description = "Radicación ante $entityName. Conserva tu folio o acuse sellado."
        )

        var current = startDate
        var count = 0
        var deadline = startDate
        var safety = 0

        while (count < preset.days && safety < 180) {
            safety++
            current = current.plusDays(1)
            if (!preset.isNatural && current.year !in COVERED_YEARS) {
                uncoveredYears.add(current.year)
            }
            val iso = current.format(ISO_FMT)
            val isWeekend = current.dayOfWeek == DayOfWeek.SATURDAY || current.dayOfWeek == DayOfWeek.SUNDAY
            val holidayName = CNBV_HOLIDAYS[iso]

            if (preset.isNatural) {
                count++
                deadline = current
                if (count == 1 || count == 15 || count == 30 || count == preset.days) {
                    val isEnd = count == preset.days
                    keyMilestones += RoadmapMilestone(
                        date = current,
                        formattedDate = formatPrettyDate(current),
                        dayNumber = count,
                        type = if (isEnd) "deadline" else "business",
                        title = if (isEnd) "Día Natural #$count — Vencimiento Legal" else "Día Natural #$count de ${preset.days}",
                        description = if (isEnd) {
                            "Vencimiento de ${preset.days} días naturales (${preset.legalBasis})."
                        } else {
                            "Seguimiento del plazo natural ante $entityName."
                        }
                    )
                }
            } else if (!isWeekend && holidayName == null) {
                count++
                deadline = current
                val milestone = buildMilestoneIfKey(preset.days, count, entityName)
                if (milestone != null) {
                    keyMilestones += RoadmapMilestone(
                        date = current,
                        formattedDate = formatPrettyDate(current),
                        dayNumber = count,
                        type = if (count == preset.days) "deadline" else "business",
                        title = milestone.first,
                        description = milestone.second
                    )
                }
            } else if (holidayName != null) {
                holidaysSkipped += RoadmapMilestone(
                    date = current,
                    formattedDate = formatPrettyDate(current),
                    dayNumber = null,
                    type = "holiday",
                    title = "Inhábil CNBV: $holidayName",
                    description = "Día inhábil bancario oficial (DOF). No descuenta del plazo hábil."
                )
            }
        }

        return RoadmapResult(
            startDate = startDate,
            deadlineDate = deadline,
            preset = preset,
            entityName = entityName,
            holidaysSkipped = holidaysSkipped,
            keyMilestones = keyMilestones,
            phases = buildPhases(preset, entityName),
            outOfCoverageYears = uncoveredYears.sorted()
        )
    }

    private fun buildMilestoneIfKey(target: Int, day: Int, entityName: String): Pair<String, String>? {
        return when (target) {
            2 -> if (day == 1) {
                "Día Hábil #1 (24 h) — Revisión Inicial" to "$entityName procesa tu aviso de cargo no reconocido sin condicionar el trámite."
            } else {
                "DÍA HÁBIL #2 (48 h) — ABONO PROVISIONAL OBLIGATORIO" to "Plazo máximo de 48 horas (Art. 23 LTOSF) para abono provisional cuando no medió segundo factor / NIP."
            }
            5 -> when (day) {
                1 -> "Día Hábil #1 — Notificación REDECO" to "Despacho notificado formalmente; deben cesar llamadas a terceros o en horario inhábil."
                5 -> "DÍA HÁBIL #5 — VENCIMIENTO REDECO" to "Plazo límite para que $entityName rinda informe de cese de cobranza abusiva."
                else -> null
            }
            20 -> when (day) {
                1 -> "Día Hábil #1 — Turno a UNE" to "$entityName recibe el expediente. Prohibido reportar cartera vencida en Buró por el saldo disputado."
                5 -> "Día Hábil #5 — Revisión Preliminar" to "Verificación de folio asignado y suspensión de cobros improcedentes."
                10 -> "Día Hábil #10 — Cierre Fase 1 (50%)" to "$entityName debe recabar bitácoras IP, certificados SPEI (CEP) y grabaciones."
                15 -> "Día Hábil #15 — Dictamen Técnico Preliminar" to "No aceptes quitas parciales verbales; exige resolución escrita fundada."
                20 -> "DÍA HÁBIL #20 — VENCIMIENTO LEGAL (Art. 68)" to "Plazo improrrogable Art. 68 LPDUSF. Si $entityName no responde, incurre en mora procesal."
                else -> null
            }
            30 -> when (day) {
                1 -> "Día Hábil #1 — Radicación UNE (Art. 50 Bis)" to "$entityName acusa recibo en su Unidad Especializada y asigna folio."
                10 -> "Día Hábil #10 — Compulsa Documental" to "Solicitud interna de vouchers, contratos y registros de autenticación."
                22 -> "Día Hábil #22 — Análisis Técnico-Jurídico" to "Etapa final de dictaminación interna de la UNE."
                30 -> "DÍA HÁBIL #30 — VENCIMIENTO UNE (Art. 50 Bis)" to "Si no hay respuesta favorable, procede escalar de inmediato a CONDUSEF."
                else -> null
            }
            else -> if (day == target) "DÍA #$day — Vencimiento" to "Conclusión del plazo." else null
        }
    }

    private fun buildPhases(preset: DeadlinePreset, entityName: String): List<CalendarPhase> {
        return when (preset) {
            DeadlinePreset.UNE_30D -> listOf(
                CalendarPhase("Días 1–10: Radicación y Folio UNE", "$entityName acusa recibo ante su Unidad Especializada y suspende gestiones de cobro sobre el monto objetado.", "emerald"),
                CalendarPhase("Días 11–22: Compulsa y Peritaje", "Revisión de bitácoras IP, autenticaciones, contratos y estados de cuenta.", "gold"),
                CalendarPhase("Días 23–30: Resolución Motivada", "Plazo improrrogable de 30 días hábiles para respuesta escrita fundada (Art. 50 Bis LPDUSF).", "crimson"),
                CalendarPhase("Día 31+: Escalamiento a CONDUSEF", "Ante silencio o negativa, radica queja formal para conciliación (20 días hábiles).", "indigo")
            )
            DeadlinePreset.REDECO_5D -> listOf(
                CalendarPhase("Día 1: Registro REDECO", "Notificación formal a $entityName y al despacho registrado.", "emerald"),
                CalendarPhase("Días 2–3: Requerimiento al Despacho", "La entidad exige grabaciones y cumplimiento de trato digno.", "gold"),
                CalendarPhase("Días 4–5: Informe de Cese", "Plazo límite de 5 días hábiles para confirmar cese de cobranza indebida.", "crimson"),
                CalendarPhase("Día 6+: Sanción / Denuncia 088", "Si persiste acoso, presenta denuncia por Art. 284 Bis CPF y ante 088.", "indigo")
            )
            DeadlinePreset.LTOSF_48H -> listOf(
                CalendarPhase("Día 1 (24 h): Aviso y Bloqueo", "Reporte inmediato de cargo no reconocido y bloqueo preventivo de medio de pago.", "emerald"),
                CalendarPhase("Día 2 (48 h): Abono Provisional", "Obligación de abonar el monto objetado en 48 h hábiles si no hubo segundo factor (Art. 23 LTOSF).", "crimson")
            )
            DeadlinePreset.NATURAL_45D -> listOf(
                CalendarPhase("Días 1–15: Activación / Registro", "Recepción del aviso de aclaración LTOSF o solicitud de bloqueo REUS.", "emerald"),
                CalendarPhase("Días 16–45: Dictamen o Activación Plena", "Al día 45 natural vence el dictamen definitivo Art. 23 LTOSF o entra en vigor total el bloqueo REUS.", "crimson")
            )
            DeadlinePreset.CONDUSEF_20D -> listOf(
                CalendarPhase("Días 1–10: Recepción y Turno", "$entityName recibe requerimiento CONDUSEF; prohibido reportar cartera vencida por el saldo disputado.", "emerald"),
                CalendarPhase("Días 11–18: Investigación Técnica", "Auditoría de bitácoras IP, CEP de SPEI y factores de autenticación.", "gold"),
                CalendarPhase("Días 19–20: Dictamen Definitivo", "Límite legal Art. 68 LPDUSF para emitir respuesta fundada y motivada.", "crimson"),
                CalendarPhase("Día 21+: Audiencia de Conciliación", "Ante silencio o negativa, solicita audiencia; se presumen ciertos tus hechos salvo prueba en contrario.", "indigo")
            )
        }
    }
}
