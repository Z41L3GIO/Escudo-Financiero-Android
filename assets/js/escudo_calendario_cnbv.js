/**
 * EscudoCalendarioCNBV — Calendario Legal y Plazos Bancarios (CNBV / DOF 2026–2028)
 * Módulo puro sin dependencias DOM. Incluye aviso para fechas fuera de cobertura (>= 2029).
 * 100% offline / client-side.
 */
(function (global) {
  'use strict';

  const CNBV_HOLIDAYS_BY_YEAR = {
    2026: {
      '2026-01-01': 'Año Nuevo',
      '2026-02-02': 'Constitución Mexicana (1er lunes de febrero)',
      '2026-03-16': 'Natalicio de Benito Juárez (3er lunes de marzo)',
      '2026-04-02': 'Jueves Santo (CNBV/DOF 2026)',
      '2026-04-03': 'Viernes Santo (CNBV/DOF 2026)',
      '2026-05-01': 'Día del Trabajo',
      '2026-09-16': 'Independencia de México',
      '2026-11-02': 'Día de Muertos (Inhábil bancario oficial CNBV/DOF)',
      '2026-11-16': 'Revolución Mexicana (3er lunes de noviembre)',
      '2026-12-12': 'Día del Empleado Bancario',
      '2026-12-25': 'Navidad'
    },
    2027: {
      '2027-01-01': 'Año Nuevo (CNBV/DOF 2027)',
      '2027-02-01': 'Constitución Mexicana (1er lunes de febrero 2027)',
      '2027-03-15': 'Natalicio de Benito Juárez (3er lunes de marzo 2027)',
      '2027-03-25': 'Jueves Santo (CNBV 2027)',
      '2027-03-26': 'Viernes Santo (CNBV 2027)',
      '2027-05-01': 'Día del Trabajo (CNBV 2027)',
      '2027-09-16': 'Independencia de México (CNBV 2027)',
      '2027-11-02': 'Día de Muertos (Inhábil bancario oficial CNBV/DOF 2027)',
      '2027-11-15': 'Revolución Mexicana (3er lunes de noviembre 2027)',
      '2027-12-12': 'Día del Empleado Bancario (CNBV 2027)',
      '2027-12-25': 'Navidad (CNBV 2027)'
    },
    2028: {
      '2028-01-01': 'Año Nuevo (CNBV/DOF 2028)',
      '2028-02-07': 'Constitución Mexicana (1er lunes de febrero 2028)',
      '2028-03-20': 'Natalicio de Benito Juárez (3er lunes de marzo 2028)',
      '2028-04-13': 'Jueves Santo (CNBV 2028)',
      '2028-04-14': 'Viernes Santo (CNBV 2028)',
      '2028-05-01': 'Día del Trabajo (CNBV 2028)',
      '2028-09-16': 'Independencia de México (CNBV 2028)',
      '2028-11-02': 'Día de Muertos (Inhábil bancario oficial CNBV/DOF 2028)',
      '2028-11-20': 'Revolución Mexicana (3er lunes de noviembre 2028)',
      '2028-12-12': 'Día del Empleado Bancario (CNBV 2028)',
      '2028-12-25': 'Navidad (CNBV 2028)'
    }
  };

  const ALL_HOLIDAYS = Object.assign(
    {},
    CNBV_HOLIDAYS_BY_YEAR[2026],
    CNBV_HOLIDAYS_BY_YEAR[2027],
    CNBV_HOLIDAYS_BY_YEAR[2028]
  );

  const COVERED_YEARS = Object.keys(CNBV_HOLIDAYS_BY_YEAR).map(Number).sort((a, b) => a - b);
  const MIN_COVERED_YEAR = COVERED_YEARS[0];
  const MAX_COVERED_YEAR = COVERED_YEARS[COVERED_YEARS.length - 1];

  function hasYearCoverage(year) {
    return Object.prototype.hasOwnProperty.call(CNBV_HOLIDAYS_BY_YEAR, Number(year));
  }

  function formatDateKey(dateObj) {
    const y = dateObj.getFullYear();
    const m = String(dateObj.getMonth() + 1).padStart(2, '0');
    const d = String(dateObj.getDate()).padStart(2, '0');
    return `${y}-${m}-${d}`;
  }

  function formatPrettyDate(dateStr) {
    if (!dateStr) return '';
    const parts = String(dateStr).split('-');
    const y = parseInt(parts[0], 10);
    const m = parseInt(parts[1], 10) - 1;
    const d = parseInt(parts[2], 10);
    const dt = new Date(y, m, d, 12, 0, 0);
    const days = ['Domingo', 'Lunes', 'Martes', 'Miércoles', 'Jueves', 'Viernes', 'Sábado'];
    const months = ['Enero', 'Febrero', 'Marzo', 'Abril', 'Mayo', 'Junio', 'Julio', 'Agosto', 'Septiembre', 'Octubre', 'Noviembre', 'Diciembre'];
    return `${days[dt.getDay()]} ${d} de ${months[m]}, ${y}`;
  }

  function buildBusinessMilestone(targetBusinessDays, businessDayCount, entityName) {
    let milestoneTitle = `Día Hábil #${businessDayCount}`;
    let milestoneDesc = `Transcurso del plazo procesal legal (${businessDayCount} de ${targetBusinessDays} días hábiles).`;

    if (targetBusinessDays === 2) {
      milestoneTitle = businessDayCount === 1
        ? 'Día Hábil #1 (24 h) — Revisión Inicial de Cargo No Reconocido'
        : 'DÍA HÁBIL #2 (48 h) — ABONO PROVISIONAL OBLIGATORIO (Art. 23 LTOSF)';
      milestoneDesc = businessDayCount === 1
        ? `${entityName} debe procesar tu aviso de cargo no reconocido sin retener línea o condicionar el trámite.`
        : 'Plazo máximo de 48 horas / 2 días hábiles bancarios para abono provisional cuando no medió segundo factor / NIP.';
    } else if (targetBusinessDays === 20) {
      if (businessDayCount === 1) {
        milestoneTitle = 'Día Hábil #1 - Notificación y Turno a UNE';
        milestoneDesc = `${entityName} recibe el expediente y debe turnarlo a su Unidad Especializada (UNE). Prohibido reportarte con clave de cartera vencida en Buró por este saldo.`;
      } else if (businessDayCount === 5) {
        milestoneTitle = 'Día Hábil #5 - Vencimiento Límite REDECO';
        milestoneDesc = 'Si tu reclamación versa sobre cobranza extrajudicial intimidatoria (REDECO), el plazo máximo vence hoy. En reclamaciones ordinarias, continúa la fase preliminar.';
      } else if (businessDayCount === 10) {
        milestoneTitle = 'Día Hábil #10 - Cierre Fase 1 (Requerimiento Técnico)';
        milestoneDesc = `${entityName} debió requerir bitácoras IP, certificados de transferencias SPEI (CEP) y grabaciones telefónicas. Se cumple el 50% del plazo legal.`;
      } else if (businessDayCount === 15) {
        milestoneTitle = 'Día Hábil #15 - Dictamen Técnico Preliminar';
        milestoneDesc = 'La entidad concluye su peritaje técnico interno. Si te contactan para ofrecer convenios parciales o quitas con condiciones dudosas, mantén tu reclamo al 100%.';
      } else if (businessDayCount === 19) {
        milestoneTitle = 'Día Hábil #19 - Víspera de Vencimiento Legal';
        milestoneDesc = 'Últimas 24 horas hábiles para que la UNE emita respuesta formal motivada con estados de cuenta auditados y factores de autenticación.';
      } else if (businessDayCount === 20) {
        milestoneTitle = 'DÍA HÁBIL #20 - VENCIMIENTO LEGAL DEFINITIVO (Art. 68)';
        milestoneDesc = `Vence el plazo legal improrrogable del Art. 68 LPDUSF. Si ${entityName} no te entregó dictamen fundado, incurre en mora procesal y CONDUSEF presumirá ciertos tus hechos en audiencia.`;
      }
    } else if (targetBusinessDays === 30) {
      if (businessDayCount === 1) {
        milestoneTitle = 'Día Hábil #1 - Radicación y Folio UNE (Art. 50 Bis)';
        milestoneDesc = `${entityName} acusa de recibo tu aclaración en su Unidad Especializada (UNE) y debe asignar folio interno de seguimiento.`;
      } else if (businessDayCount === 10) {
        milestoneTitle = 'Día Hábil #10 - Cierre Fase 1 (Compulsa Documental)';
        milestoneDesc = 'La UNE concluye la recepción inicial de expediente y solicita bitácoras internas, vouchers o registros de operación.';
      } else if (businessDayCount === 22) {
        milestoneTitle = 'Día Hábil #22 - Dictamen Técnico Preliminar UNE';
        milestoneDesc = 'Fase avanzada de análisis técnico-jurídico. No aceptes quitas parciales sin desglose formal por escrito.';
      } else if (businessDayCount === 29) {
        milestoneTitle = 'Día Hábil #29 - Víspera de Vencimiento UNE';
        milestoneDesc = `Últimas 24 horas hábiles para que la UNE de ${entityName} notifique su respuesta fundada y motivada conforme al Art. 50 Bis LPDUSF.`;
      } else if (businessDayCount === 30) {
        milestoneTitle = 'DÍA HÁBIL #30 - VENCIMIENTO LEGAL UNE (Art. 50 Bis)';
        milestoneDesc = 'Vence el plazo máximo de 30 días hábiles del Art. 50 Bis LPDUSF. Si no hay resolución favorable, procede escalar inmediatamente a CONDUSEF.';
      }
    } else if (targetBusinessDays === 5) {
      if (businessDayCount === 1) {
        milestoneTitle = 'Día Hábil #1 - Notificación REDECO';
        milestoneDesc = 'Despacho de cobranza notificado formalmente. Deben cesar llamadas intimidatorias a referencias o en horarios inhábiles.';
      } else if (businessDayCount === 5) {
        milestoneTitle = 'DÍA HÁBIL #5 - VENCIMIENTO REDECO (Cobranza)';
        milestoneDesc = 'Vence el plazo legal para que la entidad y el despacho rindan informe de cese de cobranza o resolución del folio.';
      }
    }

    return { milestoneTitle, milestoneDesc };
  }

  function computeRoadmap(params = {}) {
    const startDateStr = params.startDateStr || formatDateKey(new Date());
    const entityName = (params.entityName && params.entityName.trim()) ? params.entityName.trim() : 'Institución Financiera';
    const rawProcVal = params.rawProcVal !== undefined ? String(params.rawProcVal) : '20';
    const isNaturalMode = rawProcVal.endsWith('n');
    const targetBusinessDays = parseInt(rawProcVal, 10) || 20;
    const holidays = params.holidays || ALL_HOLIDAYS;

    const parts = startDateStr.split('-');
    const startYear = parseInt(parts[0], 10);
    const startMonth = parseInt(parts[1], 10) - 1;
    const startDay = parseInt(parts[2], 10);

    const current = new Date(startYear, startMonth, startDay, 12, 0, 0);
    const roadmapDays = {};
    const businessDates = [];
    const uncoveredYears = new Set();
    let businessDayCount = 0;

    if (!hasYearCoverage(startYear)) uncoveredYears.add(startYear);

    const dateKey0 = formatDateKey(current);
    roadmapDays[dateKey0] = {
      type: 'acuse',
      businessDay: 0,
      title: 'Fecha de Acuse / Radicación Formal',
      description: `Radicación ante ${entityName}. Guarda tu acuse sellado o comprobante de recepción.`
    };

    let safetyLoop = 0;
    let lastBusinessDate = null;

    while (businessDayCount < targetBusinessDays && safetyLoop < 180) {
      safetyLoop++;
      current.setDate(current.getDate() + 1);
      const yr = current.getFullYear();
      if (!isNaturalMode && !hasYearCoverage(yr)) uncoveredYears.add(yr);

      const dayOfWeek = current.getDay();
      const dKey = formatDateKey(current);
      const isWeekend = (dayOfWeek === 0 || dayOfWeek === 6);
      const isHoliday = Boolean(holidays[dKey]);

      if (isNaturalMode) {
        businessDayCount++;
        businessDates.push(dKey);
        lastBusinessDate = dKey;
        roadmapDays[dKey] = {
          type: businessDayCount === targetBusinessDays ? 'deadline' : 'business',
          businessDay: businessDayCount,
          title: businessDayCount === targetBusinessDays
            ? `DÍA NATURAL #${targetBusinessDays} — VENCIMIENTO DICTAMEN LTOSF / ACTIVACIÓN REUS`
            : `Día Natural #${businessDayCount} de ${targetBusinessDays}`,
          description: businessDayCount === targetBusinessDays
            ? `Vencimiento de ${targetBusinessDays} días naturales (Art. 23 LTOSF para dictamen de aclaración o activación plena REUS).`
            : `Transcurso del plazo de ${targetBusinessDays} días naturales.`
        };
      } else if (!isWeekend && !isHoliday) {
        businessDayCount++;
        businessDates.push(dKey);
        lastBusinessDate = dKey;
        const { milestoneTitle, milestoneDesc } = buildBusinessMilestone(targetBusinessDays, businessDayCount, entityName);
        roadmapDays[dKey] = {
          type: businessDayCount === targetBusinessDays ? 'deadline' : 'business',
          businessDay: businessDayCount,
          title: milestoneTitle,
          description: milestoneDesc
        };
      } else if (isHoliday) {
        roadmapDays[dKey] = {
          type: 'holiday',
          holidayName: holidays[dKey],
          title: `Inhábil Oficial CNBV: ${holidays[dKey]}`,
          description: `Día festivo bancario oficial publicado en el DOF. Los bancos y CONDUSEF suspenden operaciones. NO descuenta de los ${targetBusinessDays} días hábiles.`
        };
      }
    }

    const outOfCoverageYears = Array.from(uncoveredYears).sort((a, b) => a - b);

    return {
      startDate: startDateStr,
      startYear,
      startMonth,
      deadlineDate: lastBusinessDate,
      targetDays: targetBusinessDays,
      entityName,
      roadmapDays,
      businessDates,
      isNaturalMode,
      outOfCoverageYears,
      hasOutOfCoverageWarning: outOfCoverageYears.length > 0
    };
  }

  function getCalendarPhasesConfig(targetDays, entityName) {
    const safeEntity = (entityName || 'la institución').trim();
    if (targetDays === 30) {
      return {
        procShort: 'UNE 30d',
        legalBasis: 'Art. 50 Bis LPDUSF',
        phases: [
          { minDay: 1, maxDay: 10, color: 'emerald', title: 'Días 1 al 10: Radicación y Folio UNE (Art. 50 Bis)', desc: `${safeEntity} acusa de recibo ante su Unidad Especializada, asigna folio formal y suspende gestiones de cobro sobre el monto objetado.` },
          { minDay: 11, maxDay: 22, color: 'amber', title: 'Días 11 al 22: Compulsa Documental y Peritaje', desc: 'Revisión de bitácoras IP, autenticaciones, contratos y estados de cuenta. Rechaza convenios verbales o quitas sin dictamen escrito.' },
          { minDay: 23, maxDay: 30, color: 'red', title: 'Días 23 al 30: Resolución Motivada UNE', desc: 'Plazo final improrrogable de 30 días hábiles para emitir respuesta fundada y motivada por escrito (Art. 50 Bis LPDUSF).' },
          { minDay: 31, maxDay: Infinity, color: 'indigo', title: 'Día 31+: Escalamiento a CONDUSEF (Art. 68)', desc: 'Ante silencio o negativa de la UNE, radica tu queja formal ante CONDUSEF para iniciar audiencia de conciliación (20 días hábiles).' }
        ]
      };
    }
    if (targetDays === 5) {
      return {
        procShort: 'REDECO 5d',
        legalBasis: 'Disposiciones REDECO',
        phases: [
          { minDay: 1, maxDay: 1, color: 'emerald', title: 'Día 1: Registro y Notificación REDECO', desc: `Se turna el folio REDECO a ${safeEntity} y al despacho registrado. Deben detenerse de inmediato llamadas a terceros o amenazas.` },
          { minDay: 2, maxDay: 3, color: 'amber', title: 'Días 2 y 3: Requerimiento al Despacho de Cobranza', desc: 'La entidad recaba grabaciones, registros telefónicos y exige al despacho acreditar respeto a horarios y trato digno.' },
          { minDay: 4, maxDay: 5, color: 'red', title: 'Días 4 y 5: Informe de Cese y Resolución REDECO', desc: 'Límite legal de 5 días hábiles para rendir informe de aclaración y confirmar la suspensión de cobranza indebida.' },
          { minDay: 6, maxDay: Infinity, color: 'indigo', title: 'Día 6+: Sanción CONDUSEF / Denuncia Penal', desc: 'Si persiste el hostigamiento o la entidad es app no regulada, presenta denuncia por cobranza ilegítima (Art. 284 Bis CPF) y ante 088.' }
        ]
      };
    }
    return {
      procShort: 'CONDUSEF 20d',
      legalBasis: 'Art. 68 LPDUSF',
      phases: [
        { minDay: 1, maxDay: 10, color: 'emerald', title: 'Días 1 al 10: Recepción y Turno a UNE', desc: `${safeEntity} acusa de recibo el requerimiento de CONDUSEF y turna el expediente. No pueden reportarte negativamente a Buró por el saldo disputado.` },
        { minDay: 11, maxDay: 18, color: 'amber', title: 'Días 11 al 18: Investigación Técnica e Informe', desc: 'Auditoría de bitácoras IP, CEP de SPEI y factores de autenticación. Si ofrecen quitas parciales, exige el reembolso total.' },
        { minDay: 19, maxDay: 20, color: 'red', title: 'Días 19 y 20: Dictamen Definitivo (Art. 68)', desc: 'Límite legal de 20 días hábiles para responder por escrito con fundamentos. Si no responden, incurren en mora procesal.' },
        { minDay: 21, maxDay: Infinity, color: 'indigo', title: 'Día 21+: Audiencia en Rebeldía (CONDUSEF)', desc: 'Si hay silencio o negativa, solicita cita para audiencia de conciliación. La ley presume ciertos tus hechos salvo prueba en contrario.' }
      ]
    };
  }

  global.EscudoCalendarioCNBV = {
    CNBV_HOLIDAYS_BY_YEAR,
    ALL_HOLIDAYS,
    MIN_COVERED_YEAR,
    MAX_COVERED_YEAR,
    hasYearCoverage,
    formatDateKey,
    formatPrettyDate,
    computeRoadmap,
    getCalendarPhasesConfig
  };
})(window);
