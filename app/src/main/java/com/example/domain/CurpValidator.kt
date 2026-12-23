package com.example.domain

import java.time.LocalDate
import java.time.Period

data class CurpValidationResult(
    val valid: Boolean,
    val empty: Boolean = false,
    val isDemo: Boolean = false,
    val code: String,
    val error: String? = null,
    val curp: String = "",
    val birthDate: String? = null,
    val age: Int? = null,
    val gender: String? = null,
    val stateCode: String? = null,
    val stateName: String? = null,
    val expectedDigit: Int? = null,
    val warning: String? = null
)

object CurpValidator {

    val ENTIDADES_RENAPO: Map<String, String> = mapOf(
        "AS" to "Aguascalientes",
        "BC" to "Baja California",
        "BS" to "Baja California Sur",
        "CC" to "Campeche",
        "CL" to "Coahuila",
        "CM" to "Colima",
        "CS" to "Chiapas",
        "CH" to "Chihuahua",
        "DF" to "Ciudad de México",
        "DG" to "Durango",
        "GT" to "Guanajuato",
        "GR" to "Guerrero",
        "HG" to "Hidalgo",
        "JC" to "Jalisco",
        "MC" to "Estado de México",
        "MN" to "Michoacán",
        "MS" to "Morelos",
        "NT" to "Nayarit",
        "NL" to "Nuevo León",
        "OC" to "Oaxaca",
        "PL" to "Puebla",
        "QT" to "Querétaro",
        "QR" to "Quintana Roo",
        "SP" to "San Luis Potosí",
        "SL" to "Sinaloa",
        "SR" to "Sonora",
        "TC" to "Tabasco",
        "TS" to "Tamaulipas",
        "TL" to "Tlaxcala",
        "VZ" to "Veracruz",
        "YN" to "Yucatán",
        "ZS" to "Zacatecas",
        "NE" to "Nacido en el Extranjero"
    )

    private val PALABRAS_INCONVENIENTES: Set<String> = setOf(
        "BACA", "BAKA", "BUEI", "BUEY", "CACA", "CACO", "CAGA", "CAGO", "CAKA", "CAKO",
        "COGE", "COGI", "COJA", "COJE", "COJI", "COJO", "COLA", "CULO", "FALO", "FETO",
        "GETA", "GUEI", "GUEY", "JETA", "JOTO", "KACA", "KACO", "KAGA", "KAGO", "KAKA",
        "KAKO", "KOGE", "KOGI", "KOJA", "KOJE", "KOJI", "KOJO", "KOLA", "KULO", "LILO",
        "LOCA", "LOCO", "LOKA", "LOKO", "MAME", "MAMO", "MEAR", "MEAS", "MEON", "MIAR",
        "MION", "MOCO", "MOKO", "MULA", "MULO", "NACA", "NACO", "PEDA", "PEDO", "PENE",
        "PIPI", "PISO", "POPO", "PUTA", "PUTO", "QULO", "RATA", "ROBA", "ROBE", "ROBO",
        "RUIN", "SENO", "TETA", "VACA", "VAGA", "VAGO", "VAKA", "VUEI", "VUEY", "WUEI",
        "WUEY"
    )

    private const val DICCIONARIO_RENAPO = "0123456789ABCDEFGHIJKLMNÑOPQRSTUVWXYZ"
    private val BASE_REGEX = Regex("^[A-Z][AEIOUX][A-Z]{2}\\d{6}[HMX][A-Z]{2}[B-DF-HJ-NP-TV-Z]{3}[A-Z0-9]\\d$")
    private val DEMO_CURPS = setOf("PEHJ850412HDFRRN09")

    fun computeCheckDigit(curp17: String): Int? {
        if (curp17.length != 17) return null
        var sum = 0
        for (i in 0 until 17) {
            val idx = DICCIONARIO_RENAPO.indexOf(curp17[i])
            if (idx == -1) return null
            sum += idx * (18 - i)
        }
        return (10 - (sum % 10)) % 10
    }

    fun validate(rawCurp: String): CurpValidationResult {
        val curp = rawCurp.trim().uppercase()
        val isDemo = curp in DEMO_CURPS

        if (curp.isEmpty()) {
            return CurpValidationResult(
                valid = false,
                empty = true,
                code = "EMPTY",
                error = "Ingresa tu CURP de 18 caracteres."
            )
        }

        if (curp.length != 18) {
            return CurpValidationResult(
                valid = false,
                isDemo = isDemo,
                code = "LENGTH",
                curp = curp,
                error = "Longitud incompleta (${curp.length}/18 caracteres)."
            )
        }

        if (!BASE_REGEX.matches(curp)) {
            return CurpValidationResult(
                valid = false,
                isDemo = isDemo,
                code = "FORMAT",
                curp = curp,
                error = "Estructura alfanumérica inválida (verifica letras, fecha AAMMDD, sexo H/M/X y consonantes)."
            )
        }

        val prefix4 = curp.substring(0, 4)
        if (prefix4 in PALABRAS_INCONVENIENTES) {
            return CurpValidationResult(
                valid = false,
                isDemo = isDemo,
                code = "INCONVENIENT_WORD",
                curp = curp,
                error = "Los primeros 4 caracteres forman una palabra inconveniente; RENAPO sustituye la 2.ª letra por 'X'."
            )
        }

        val stateCode = curp.substring(11, 13)
        val stateName = ENTIDADES_RENAPO[stateCode]
            ?: return CurpValidationResult(
                valid = false,
                isDemo = isDemo,
                code = "STATE",
                curp = curp,
                error = "Clave de entidad federativa \"$stateCode\" inexistente en catálogo RENAPO."
            )

        val yy = curp.substring(4, 6).toInt()
        val mm = curp.substring(6, 8).toInt()
        val dd = curp.substring(8, 10).toInt()
        val centuryChar = curp[16]
        val year = if (centuryChar.isDigit()) 1900 + yy else 2000 + yy

        val birthDate = try {
            LocalDate.of(year, mm, dd)
        } catch (_: Exception) {
            return CurpValidationResult(
                valid = false,
                isDemo = isDemo,
                code = "DATE",
                curp = curp,
                error = "Fecha de nacimiento inexistente (${"%02d/%02d/%04d".format(dd, mm, year)})."
            )
        }

        val today = LocalDate.now()
        if (birthDate.isAfter(today)) {
            return CurpValidationResult(
                valid = false,
                isDemo = isDemo,
                code = "FUTURE_DATE",
                curp = curp,
                error = "La fecha de nacimiento codificada es posterior a hoy."
            )
        }

        val age = Period.between(birthDate, today).years
        if (age > 120) {
            return CurpValidationResult(
                valid = false,
                isDemo = isDemo,
                code = "AGE_RANGE",
                curp = curp,
                error = "Año de nacimiento fuera de rango plausible."
            )
        }

        val expectedDigit = computeCheckDigit(curp.substring(0, 17))
        val actualDigit = curp[17].digitToIntOrNull()
        if (expectedDigit == null || actualDigit == null || expectedDigit != actualDigit) {
            return CurpValidationResult(
                valid = false,
                isDemo = isDemo,
                code = "CHECK_DIGIT",
                curp = curp,
                expectedDigit = expectedDigit,
                error = "Dígito verificador incorrecto (esperado \"$expectedDigit\" según algoritmo RENAPO)."
            )
        }

        val genderLabel = when (curp[10]) {
            'H' -> "Hombre"
            'M' -> "Mujer"
            else -> "No binario (X)"
        }
        val warning = if (age < 18) {
            "Persona menor de 18 años: ante CONDUSEF debe comparecer por conducto de padre/tutor legal."
        } else null

        return CurpValidationResult(
            valid = true,
            isDemo = isDemo,
            code = "OK",
            curp = curp,
            birthDate = "%04d-%02d-%02d".format(year, mm, dd),
            age = age,
            gender = genderLabel,
            stateCode = stateCode,
            stateName = stateName,
            expectedDigit = expectedDigit,
            warning = warning
        )
    }
}
