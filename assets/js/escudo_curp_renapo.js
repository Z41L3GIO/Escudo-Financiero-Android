/**
 * EscudoCURP — Validador Offline RENAPO (6 Capas) & Guardia Anti-Placeholder
 * Procesamiento 100% local sin consultas externas ni envío de PII.
 */
(function (global) {
  'use strict';

  const ENTIDADES_RENAPO = {
    AS: 'Aguascalientes',
    BC: 'Baja California',
    BS: 'Baja California Sur',
    CC: 'Campeche',
    CL: 'Coahuila',
    CM: 'Colima',
    CS: 'Chiapas',
    CH: 'Chihuahua',
    DF: 'Ciudad de México',
    DG: 'Durango',
    GT: 'Guanajuato',
    GR: 'Guerrero',
    HG: 'Hidalgo',
    JC: 'Jalisco',
    MC: 'Estado de México',
    MN: 'Michoacán',
    MS: 'Morelos',
    NT: 'Nayarit',
    NL: 'Nuevo León',
    OC: 'Oaxaca',
    PL: 'Puebla',
    QT: 'Querétaro',
    QR: 'Quintana Roo',
    SP: 'San Luis Potosí',
    SL: 'Sinaloa',
    SR: 'Sonora',
    TC: 'Tabasco',
    TS: 'Tamaulipas',
    TL: 'Tlaxcala',
    VZ: 'Veracruz',
    YN: 'Yucatán',
    ZS: 'Zacatecas',
    NE: 'Nacido en el Extranjero'
  };

  // Catálogo oficial de 81 palabras inconvenientes sustituidas por 'X' en posición 2 por RENAPO
  const PALABRAS_INCONVENIENTES = new Set([
    'BACA', 'BAKA', 'BUEI', 'BUEY', 'CACA', 'CACO', 'CAGA', 'CAGO', 'CAKA', 'CAKO',
    'COGE', 'COGI', 'COJA', 'COJE', 'COJI', 'COJO', 'COLA', 'CULO', 'FALO', 'FETO',
    'GETA', 'GUEI', 'GUEY', 'JETA', 'JOTO', 'KACA', 'KACO', 'KAGA', 'KAGO', 'KAKA',
    'KAKO', 'KOGE', 'KOGI', 'KOJA', 'KOJE', 'KOJI', 'KOJO', 'KOLA', 'KULO', 'LILO',
    'LOCA', 'LOCO', 'LOKA', 'LOKO', 'MAME', 'MAMO', 'MEAR', 'MEAS', 'MEON', 'MIAR',
    'MION', 'MOCO', 'MOKO', 'MULA', 'MULO', 'NACA', 'NACO', 'PEDA', 'PEDO', 'PENE',
    'PIPI', 'PISO', 'POPO', 'PUTA', 'PUTO', 'QULO', 'RATA', 'ROBA', 'ROBE', 'ROBO',
    'RUIN', 'SENO', 'TETA', 'VACA', 'VAGA', 'VAGO', 'VAKA', 'VUEI', 'VUEY', 'WUEI',
    'WUEY'
  ]);

  // Diccionario oficial RENAPO para dígito verificador módulo 10
  const DICCIONARIO_RENAPO = '0123456789ABCDEFGHIJKLMNÑOPQRSTUVWXYZ';

  const DEMO_CURPS = new Set(['PEHJ850412HDFRRN09']);
  const DEMO_NAMES = new Set([
    'juan carlos perez hernandez',
    'juan carlos pérez hernández',
    'ciudadano promovente'
  ]);
  const DEMO_EMAILS = new Set(['jc.perez@correo.mx', 'usuario@correo.com']);
  const DEMO_PHONES = new Set(['5541928831', '5512345678']);

  function normalizeSimple(str) {
    return String(str || '')
      .trim()
      .toLowerCase()
      .normalize('NFD')
      .replace(/[\u0300-\u036f]/g, '');
  }

  function computeCheckDigit(curp17) {
    let sum = 0;
    for (let i = 0; i < 17; i++) {
      const ch = curp17.charAt(i);
      const idx = DICCIONARIO_RENAPO.indexOf(ch);
      if (idx === -1) return null;
      sum += idx * (18 - i);
    }
    return (10 - (sum % 10)) % 10;
  }

  function isValidCalendarDate(year, month, day) {
    if (month < 1 || month > 12 || day < 1 || day > 31) return false;
    const d = new Date(year, month - 1, day);
    return (
      d.getFullYear() === year &&
      d.getMonth() === month - 1 &&
      d.getDate() === day
    );
  }

  function validate(rawCurp) {
    const curp = String(rawCurp || '').trim().toUpperCase();
    const isDemo = DEMO_CURPS.has(curp);

    if (!curp) {
      return {
        valid: false,
        empty: true,
        isDemo: false,
        code: 'EMPTY',
        error: 'Ingresa tu CURP de 18 caracteres.'
      };
    }

    if (curp.length !== 18) {
      return {
        valid: false,
        isDemo,
        code: 'LENGTH',
        error: `Longitud incompleta (${curp.length}/18 caracteres).`
      };
    }

    const baseRegex = /^[A-Z][AEIOUX][A-Z]{2}\d{6}[HMX][A-Z]{2}[B-DF-HJ-NP-TV-Z]{3}[A-Z0-9]\d$/;
    if (!baseRegex.test(curp)) {
      return {
        valid: false,
        isDemo,
        code: 'FORMAT',
        error: 'Estructura alfanumérica inválida (verifica letras, fecha AAMMDD, sexo H/M/X y consonantes).'
      };
    }

    const prefix4 = curp.slice(0, 4);
    if (PALABRAS_INCONVENIENTES.has(prefix4)) {
      return {
        valid: false,
        isDemo,
        code: 'INCONVENIENT_WORD',
        error: 'Los primeros 4 caracteres forman una palabra inconveniente; RENAPO sustituye la 2.ª letra por "X".'
      };
    }

    const stateCode = curp.slice(11, 13);
    const stateName = ENTIDADES_RENAPO[stateCode];
    if (!stateName) {
      return {
        valid: false,
        isDemo,
        code: 'STATE',
        error: `Clave de entidad federativa "${stateCode}" inexistente en catálogo RENAPO.`
      };
    }

    const yy = parseInt(curp.slice(4, 6), 10);
    const mm = parseInt(curp.slice(6, 8), 10);
    const dd = parseInt(curp.slice(8, 10), 10);
    const centuryChar = curp.charAt(16);
    const year = /^\d$/.test(centuryChar) ? 1900 + yy : 2000 + yy;

    if (!isValidCalendarDate(year, mm, dd)) {
      return {
        valid: false,
        isDemo,
        code: 'DATE',
        error: `Fecha de nacimiento inexistente (${String(dd).padStart(2, '0')}/${String(mm).padStart(2, '0')}/${year}).`
      };
    }

    const birthDate = new Date(year, mm - 1, dd);
    const today = new Date();
    today.setHours(23, 59, 59, 999);
    if (birthDate > today) {
      return {
        valid: false,
        isDemo,
        code: 'FUTURE_DATE',
        error: 'La fecha de nacimiento codificada es posterior a hoy.'
      };
    }

    let age = today.getFullYear() - birthDate.getFullYear();
    const mDiff = today.getMonth() - birthDate.getMonth();
    if (mDiff < 0 || (mDiff === 0 && today.getDate() < birthDate.getDate())) {
      age -= 1;
    }

    if (age > 120) {
      return {
        valid: false,
        isDemo,
        code: 'AGE_RANGE',
        error: 'Año de nacimiento fuera de rango plausible.'
      };
    }

    const expectedDigit = computeCheckDigit(curp.slice(0, 17));
    const actualDigit = parseInt(curp.charAt(17), 10);
    if (expectedDigit === null || expectedDigit !== actualDigit) {
      return {
        valid: false,
        isDemo,
        code: 'CHECK_DIGIT',
        expectedDigit,
        error: `Dígito verificador incorrecto (esperado "${expectedDigit}" según algoritmo RENAPO).`
      };
    }

    const genderCode = curp.charAt(10);
    const genderLabel = genderCode === 'H' ? 'Hombre' : genderCode === 'M' ? 'Mujer' : 'No binario (X)';
    const warning = age < 18
      ? 'Persona menor de 18 años: ante CONDUSEF debe comparecer por conducto de padre/tutor legal.'
      : null;

    return {
      valid: true,
      isDemo,
      code: 'OK',
      curp,
      birthDate: `${year}-${String(mm).padStart(2, '0')}-${String(dd).padStart(2, '0')}`,
      age,
      gender: genderLabel,
      stateCode,
      stateName,
      expectedDigit,
      warning
    };
  }

  function isDemoData(fields) {
    const f = fields || {};
    const nameNorm = normalizeSimple(f.nombre);
    const curpUpper = String(f.curp || '').trim().toUpperCase();
    const emailNorm = String(f.email || '').trim().toLowerCase();
    const telDigits = String(f.telefono || f.tel || '').replace(/\D/g, '');
    return (
      DEMO_NAMES.has(nameNorm) ||
      DEMO_CURPS.has(curpUpper) ||
      DEMO_EMAILS.has(emailNorm) ||
      DEMO_PHONES.has(telDigits)
    );
  }

  global.EscudoCURP = {
    ENTIDADES_RENAPO,
    validate,
    computeCheckDigit,
    isDemoData
  };
})(window);
